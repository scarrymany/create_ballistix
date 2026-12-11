package com.scarrymany.createballistix.client.fx;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.scarrymany.createballistix.client.particle.CBParticle;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.explosion.BallistixExplosion;
import com.scarrymany.createballistix.network.ExplosionFxPacket;
import com.scarrymany.createballistix.network.InterceptFxPacket;
import com.scarrymany.createballistix.registry.CBParticles;
import com.scarrymany.createballistix.registry.CBSounds;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Client side of detonations and the shared effect clock.
 * <p>
 * Light is instant: the flash, the fireball, the block spray and the shock ring start the moment the packet arrives.
 * Sound and the ground shake travel at 17 blocks per tick and are queued by distance. What you hear depends on how far
 * you stand: a sharp crack and the full blast up close, a duller boom further out, and only a long low roll from far
 * away. After the blast a smoke column and (unless harmless) patches of fire keep burning for a while.
 */
public final class ClientFx {
	/** Speed of sound in blocks per tick. */
	public static final double SOUND_SPEED = 17;

	private record Pending(long at, Runnable action) {}

	private enum Kind {
		COLUMN, FIRE, PAD, AIRBURST
	}

	/** Something that keeps puffing after the event that started it: a smoke column, a fire, the cloud on a pad. */
	private static final class Emitter {
		final Vec3 at;
		final Kind kind;
		final float size;
		final int life;
		int age;

		Emitter(Vec3 at, Kind kind, float size, int life) {
			this.at = at;
			this.kind = kind;
			this.size = size;
			this.life = Math.max(1, life);
		}
	}

	private static final List<Pending> PENDING = new ArrayList<>();
	private static final List<Emitter> EMITTERS = new ArrayList<>();
	private static float flash, prevFlash;
	private static float shake;
	private static long ticks;

	public static void explosion(ExplosionFxPacket p) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || mc.player == null)
			return;
		RandomSource r = level.random;
		Vec3 at = p.at();
		float power = p.power();
		BallistixExplosion.Mode mode = BallistixExplosion.Mode.values()[Mth.clamp(p.mode(), 0, 3)];
		boolean harmless = mode == BallistixExplosion.Mode.HARMLESS;
		boolean incendiary = mode == BallistixExplosion.Mode.INCENDIARY;
		double density = CBConfigs.client().particleDensity.get();
		float radius = power * BallistixExplosion.RADIUS_PER_POWER;
		double distance = mc.player.getEyePosition().distanceTo(at);
		BlockState ground = groundAt(level, at);

		// --- light: everything you see happens now ---
		if (!harmless) {
			// a white-hot core that swells for a few ticks
			for (int i = 0; i < 4; i++)
				spawn(level, CBParticles.IGNITION_FLASH.get(), at.add(randomDir(r).scale(radius * 0.2)), Vec3.ZERO);
			int fire = (int) (power * 12 * density);
			for (int i = 0; i < fire; i++) {
				Vec3 v = randomDir(r).scale(0.12 + r.nextDouble() * 0.3 * Math.sqrt(power));
				spawn(level, incendiary ? CBParticles.EMBER.get() : CBParticles.FIREBALL.get(), at, v);
			}
			if (incendiary)
				for (int i = 0; i < fire / 2; i++)
					spawn(level, CBParticles.FIREBALL.get(), at, randomDir(r).scale(0.1 + r.nextDouble() * 0.2));
			int sparks = (int) (power * 10 * density);
			for (int i = 0; i < sparks; i++)
				spawn(level, CBParticles.SPARK.get(), at, randomDir(r).scale(0.6 + r.nextDouble() * 1.2));
			// glowing fragments on long arcs
			int embers = (int) (power * 4 * density);
			for (int i = 0; i < embers; i++) {
				Vec3 d = randomDir(r);
				spawn(level, CBParticles.EMBER.get(), at, new Vec3(d.x * 0.5, 0.4 + d.y * 0.7, d.z * 0.5));
			}
			blockSpray(mc, r, at, ground, power, density);
		}

		// smoke that rises with the fireball, then a cap that spreads at the top
		int column = (int) (power * 6 * density);
		for (int i = 0; i < column; i++) {
			double h = r.nextDouble();
			Vec3 pos = at.add(r.nextGaussian() * radius * 0.25, h * radius * 1.5, r.nextGaussian() * radius * 0.25);
			spawn(level, CBParticles.MUSHROOM_SMOKE.get(), pos, new Vec3(0, 0.05 + h * 0.25, 0));
		}
		if (!harmless) {
			int cap = (int) (power * 5 * density);
			for (int i = 0; i < cap; i++) {
				Vec3 d = randomDir(r);
				Vec3 pos = at.add(d.x * radius * 0.6, radius * 1.6 + d.y * radius * 0.3, d.z * radius * 0.6);
				spawn(level, CBParticles.MUSHROOM_SMOKE.get(), pos, new Vec3(d.x * 0.08, 0.06, d.z * 0.08));
			}
		}

		// two dust rings along the ground: the shock front races out, the slower cloud rolls after it
		Vec3 base = new Vec3(at.x, Math.floor(at.y) + 0.4, at.z);
		int fast = (int) (Math.max(12, power * 10) * density);
		for (int i = 0; i < fast; i++) {
			double a = (i + r.nextDouble() * 0.5) * Mth.TWO_PI / fast;
			Vec3 v = new Vec3(Math.cos(a), 0.01, Math.sin(a)).scale(0.9 + power * 0.18 + r.nextDouble() * 0.2);
			spawn(level, CBParticles.SHOCK_DUST.get(), base, v);
		}
		int slow = (int) (Math.max(8, power * 8) * density);
		for (int i = 0; i < slow; i++) {
			double a = r.nextDouble() * Mth.TWO_PI;
			Vec3 v = new Vec3(Math.cos(a), 0.03, Math.sin(a)).scale(0.25 + power * 0.05 + r.nextDouble() * 0.15);
			spawn(level, CBParticles.DUST_CLOUD.get(),
				base.add(Math.cos(a) * radius * 0.4, 0, Math.sin(a) * radius * 0.4), v);
		}

		// what stays: a dark column, and fire where the blast scorched the ground
		addEmitter(new Emitter(at.add(0, radius * 0.5, 0), Kind.COLUMN, radius, harmless ? 120 : 400 + (int) (power * 40)));
		if (!harmless) {
			int fires = incendiary ? 8 : 3;
			for (int i = 0; i < fires; i++) {
				Vec3 spot = new Vec3(at.x + r.nextGaussian() * radius * 0.6, at.y, at.z + r.nextGaussian() * radius * 0.6);
				addEmitter(new Emitter(spot, Kind.FIRE, 1 + r.nextFloat(), (incendiary ? 400 : 160) + r.nextInt(120)));
			}
		}

		float near = (float) Mth.clamp(1 - distance / (radius * 12 + 32), 0, 1);
		if (!harmless) {
			// the flash reaches far: dim at a distance, blinding up close
			float far = (float) Mth.clamp(1 - distance / 400, 0, 1) * 0.25f;
			flash = Math.max(flash, Math.max(near, far) * Math.min(1, power / 6f)
				* CBConfigs.client().flashStrength.get().floatValue());
		}

		// --- sound and shake: they arrive later the further away you are ---
		long delay = soundDelay(distance);
		float loud = Mth.clamp(0.55f + power / 12f, 0.6f, 1f);
		float shakeAmount = (float) (Math.min(3.5, power / 5f) * Math.pow(near, 1.5)
			+ Math.min(0.6, power / 20f) * Mth.clamp(1 - distance / 300, 0, 1));
		later(delay, () -> addShake(shakeAmount));

		float crack = band(distance, -1, 0, 24, 160);
		float body = band(distance, -1, 0, 48, 240);
		float boom = band(distance, 60, 140, 420, 768);
		float roll = band(distance, 180, 340, 2000, 3000);
		float jitter = 0.95f + r.nextFloat() * 0.1f;
		playAt(delay, CBSounds.EXPLOSION_CRACK.get(), at, crack * loud, jitter * 1.02f);
		playAt(delay, CBSounds.EXPLOSION_NEAR.get(), at, body * loud, jitter);
		playAt(delay, CBSounds.EXPLOSION_FAR.get(), at, boom * loud, jitter * 0.95f);
		playAt(delay, CBSounds.EXPLOSION_DISTANT.get(), at, roll * loud, jitter * 0.92f);
		if (power >= 5)
			playAt(delay, CBSounds.SHOCKWAVE.get(), at, band(distance, -1, 0, 64, 320) * loud * 0.8f, jitter);
		if (!harmless && distance < 64)
			playAt(delay + 14 + r.nextInt(10), CBSounds.DEBRIS.get(), at, band(distance, -1, 0, 16, 64) * 0.8f, jitter);
		// a close hit shakes the building you are in, and dust trickles down from the ceiling when the shock arrives
		if (!harmless && distance < radius * 8 + 24) {
			float strength = (float) Mth.clamp(1 - distance / (radius * 8 + 24), 0, 1);
			later(delay, () -> ceilingDust(strength, density));
		}
	}

	/** Dust falling from solid blocks above the player, only when there is a roof close overhead. */
	private static void ceilingDust(float strength, double density) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || mc.player == null)
			return;
		RandomSource r = level.random;
		BlockPos head = BlockPos.containing(mc.player.getEyePosition());
		int tries = (int) (40 * strength * density);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < tries; i++) {
			int x = head.getX() + r.nextInt(13) - 6, z = head.getZ() + r.nextInt(13) - 6;
			for (int y = head.getY(); y <= head.getY() + 6; y++) {
				pos.set(x, y, z);
				BlockState state = level.getBlockState(pos);
				if (state.isAir())
					continue;
				// a ceiling: a full solid block with open air right under it
				if (state.isCollisionShapeFullBlock(level, pos) && level.getBlockState(pos.below()).isAir()
					&& state.getRenderShape() != RenderShape.INVISIBLE)
					spawn(level, new BlockParticleOption(ParticleTypes.FALLING_DUST, state),
						new Vec3(x + r.nextDouble(), y - 0.05, z + r.nextDouble()), Vec3.ZERO);
				break;
			}
		}
	}

	/**
	 * An interceptor's warhead in the sky: a white flash, a short orange fireball inside a ball of dark smoke, sparks
	 * and glowing fragments thrown out, and a grey puff that hangs where it happened and slowly drifts apart. No dust
	 * rings or block spray: nothing here touches the ground. The sound is a sharp crack and a short boom, arriving late
	 * like any other, and only a light shake for someone standing close below.
	 */
	public static void intercept(InterceptFxPacket p) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || mc.player == null)
			return;
		RandomSource r = level.random;
		Vec3 at = p.at();
		boolean miss = p.kind() == InterceptFxPacket.MISS;
		double density = CBConfigs.client().particleDensity.get();
		double distance = mc.player.getEyePosition().distanceTo(at);

		for (int i = 0; i < (miss ? 1 : 3); i++)
			spawn(level, CBParticles.IGNITION_FLASH.get(), at.add(randomSphere(r).scale(0.6)), Vec3.ZERO);
		int fire = (int) ((miss ? 6 : 16) * density);
		for (int i = 0; i < fire; i++)
			spawn(level, CBParticles.FIREBALL.get(), at, randomSphere(r).scale(0.08 + r.nextDouble() * 0.18));
		int smoke = (int) ((miss ? 8 : 20) * density);
		for (int i = 0; i < smoke; i++) {
			Vec3 d = randomSphere(r);
			spawn(level, CBParticles.MUSHROOM_SMOKE.get(), at.add(d.scale(0.5 + r.nextDouble())), d.scale(0.06));
		}
		int sparks = (int) ((miss ? 16 : 40) * density);
		for (int i = 0; i < sparks; i++)
			spawn(level, CBParticles.SPARK.get(), at, randomSphere(r).scale(0.7 + r.nextDouble() * 1.1));
		int embers = (int) ((miss ? 4 : 14) * density);
		for (int i = 0; i < embers; i++) {
			Vec3 d = randomSphere(r);
			spawn(level, CBParticles.EMBER.get(), at, new Vec3(d.x * 0.5, d.y * 0.3, d.z * 0.5));
		}
		addEmitter(new Emitter(at, Kind.AIRBURST, miss ? 1.5f : 2.5f, miss ? 160 : 260));

		float near = (float) Mth.clamp(1 - distance / 64, 0, 1);
		float far = (float) Mth.clamp(1 - distance / 300, 0, 1) * 0.15f;
		flash = Math.max(flash, Math.max(near * 0.5f, far) * CBConfigs.client().flashStrength.get().floatValue());

		long delay = soundDelay(distance);
		float jitter = 0.95f + r.nextFloat() * 0.1f;
		later(delay, () -> addShake(0.6f * near * near));
		playAt(delay, CBSounds.INTERCEPT_BURST.get(), at, band(distance, -1, 0, 64, 320), jitter);
		playAt(delay, CBSounds.EXPLOSION_FAR.get(), at, band(distance, 48, 120, 400, 700) * 0.6f, jitter * 1.1f);
		if (!miss && distance < 96)
			playAt(delay + 10 + r.nextInt(8), CBSounds.DEBRIS.get(), at, band(distance, -1, 0, 24, 96) * 0.5f, jitter);
	}

	/** A random direction over the whole sphere (an airburst throws downward as much as up). */
	static Vec3 randomSphere(RandomSource r) {
		Vec3 v = new Vec3(r.nextGaussian(), r.nextGaussian(), r.nextGaussian());
		return v.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : v.normalize();
	}

	/**
	 * Smooth 0..1 weight for a sound layer that fades in between {@code in0} and {@code in1} and out between
	 * {@code out0} and {@code out1}. A negative {@code in0} gives a layer that is full from zero.
	 */
	static float band(double d, double in0, double in1, double out0, double out1) {
		double rise = in0 < 0 ? 1 : smooth((d - in0) / (in1 - in0));
		double fall = 1 - smooth((d - out0) / (out1 - out0));
		return (float) (rise * fall);
	}

	private static double smooth(double t) {
		t = Mth.clamp(t, 0, 1);
		return t * t * (3 - 2 * t);
	}

	/** Chunks of the ground the blast hit, thrown hard and falling back with gravity. */
	private static void blockSpray(Minecraft mc, RandomSource r, Vec3 at, BlockState ground, float power,
								   double density) {
		if (ground.getRenderShape() == RenderShape.INVISIBLE)
			return;
		BlockParticleOption chunk = new BlockParticleOption(ParticleTypes.BLOCK, ground);
		int count = (int) (power * 14 * density);
		for (int i = 0; i < count; i++) {
			Vec3 d = randomDir(r);
			double speed = 0.3 + r.nextDouble() * (0.25 + power * 0.08);
			Vec3 v = new Vec3(d.x * speed, 0.35 + d.y * speed * 1.4, d.z * speed);
			Particle particle = mc.particleEngine.createParticle(chunk, at.x, at.y + 0.3, at.z, v.x, v.y, v.z);
			if (particle == null)
				continue;
			// block particles randomise their speed on creation; put ours back and make the pieces chunky
			particle.setParticleSpeed(v.x, v.y, v.z);
			particle.scale(1.5f + r.nextFloat() * 1.5f);
			particle.setLifetime(40 + r.nextInt(40));
		}
	}

	private static BlockState groundAt(ClientLevel level, Vec3 at) {
		BlockPos pos = BlockPos.containing(at);
		for (int i = 0; i < 8; i++) {
			BlockState state = level.getBlockState(pos.below(i));
			if (!state.isAir() && state.getFluidState().isEmpty())
				return state;
		}
		return Blocks.DIRT.defaultBlockState();
	}

	/** The cloud the exhaust leaves around a pad, still billowing for a while after the rocket has gone. */
	public static void padCloud(Vec3 at, int ticks) {
		addEmitter(new Emitter(at, Kind.PAD, 1, ticks));
	}

	private static void addEmitter(Emitter e) {
		if (EMITTERS.size() < 64)
			EMITTERS.add(e);
	}

	private static void tickEmitters(Minecraft mc, ClientLevel level) {
		RandomSource r = level.random;
		double density = CBConfigs.client().particleDensity.get();
		for (Iterator<Emitter> it = EMITTERS.iterator(); it.hasNext(); ) {
			Emitter e = it.next();
			if (++e.age > e.life) {
				it.remove();
				continue;
			}
			float left = 1 - e.age / (float) e.life;
			switch (e.kind) {
				case COLUMN -> {
					if (r.nextFloat() < left * density * 0.8f) {
						Vec3 pos = e.at.add(r.nextGaussian() * e.size * 0.3, r.nextDouble() * e.size,
							r.nextGaussian() * e.size * 0.3);
						spawn(level, CBParticles.COLUMN_SMOKE.get(), pos,
							new Vec3(r.nextGaussian() * 0.01, 0.06 + r.nextDouble() * 0.08, r.nextGaussian() * 0.01));
					}
				}
				case FIRE -> {
					if (r.nextFloat() < (0.3f + left * 0.5f) * density)
						spawn(level, CBParticles.GROUND_FIRE.get(),
							e.at.add(r.nextGaussian() * 0.4 * e.size, 0.2, r.nextGaussian() * 0.4 * e.size),
							new Vec3(0, 0.03 + r.nextDouble() * 0.04, 0));
					if (r.nextFloat() < 0.15f * density)
						spawn(level, CBParticles.COLUMN_SMOKE.get(),
							e.at.add(r.nextGaussian() * 0.3, 1.2, r.nextGaussian() * 0.3),
							new Vec3(0, 0.05 + r.nextDouble() * 0.05, 0));
					if (e.age % 55 == 1 && mc.player != null && mc.player.distanceToSqr(e.at) < 32 * 32)
						mc.getSoundManager().play(new SimpleSoundInstance(CBSounds.FIRE_CRACKLE.get(), SoundSource.BLOCKS,
							0.6f + left * 0.4f, 0.9f + r.nextFloat() * 0.2f, SoundInstance.createUnseededRandom(),
							e.at.x, e.at.y, e.at.z));
				}
				case AIRBURST -> {
					// the puff spreads and thins, drifting a little with the wind
					if (r.nextFloat() < left * density * 0.7f) {
						float grow = 1 + 2 * (1 - left);
						Vec3 pos = e.at.add(r.nextGaussian() * e.size * grow * 0.4, r.nextGaussian() * e.size * 0.3
							+ e.age * 0.01, r.nextGaussian() * e.size * grow * 0.4);
						spawn(level, CBParticles.MUSHROOM_SMOKE.get(), pos,
							new Vec3(0.01 + r.nextGaussian() * 0.01, 0.005, r.nextGaussian() * 0.01));
					}
				}
				case PAD -> {
					int puffs = (int) Math.ceil(3 * left * left * density);
					for (int i = 0; i < puffs; i++) {
						double a = r.nextDouble() * Mth.TWO_PI;
						double out = 0.08 + r.nextDouble() * 0.2 * left;
						spawn(level, CBParticles.IGNITION_SMOKE.get(),
							e.at.add(Math.cos(a) * 2, 0.3 + r.nextDouble() * 1.5, Math.sin(a) * 2),
							new Vec3(Math.cos(a) * out, 0.02 + r.nextDouble() * 0.03, Math.sin(a) * out));
					}
				}
			}
		}
	}

	public static long soundDelay(double distance) {
		return CBConfigs.client().soundDelay.get() ? (long) (distance / SOUND_SPEED) : 0;
	}

	public static void later(long delay, Runnable action) {
		if (delay <= 0) {
			action.run();
			return;
		}
		PENDING.add(new Pending(ticks + delay, action));
	}

	/** Plays a sound when its wavefront would reach a listener {@code distance} blocks away. */
	public static void playLater(SoundEvent sound, Vec3 at, float volume, float pitch, double distance) {
		playAt(soundDelay(distance), sound, at, volume, pitch);
	}

	/**
	 * Plays a sound from {@code at} without the vanilla distance fade (the layers above do their own), so a boom stays
	 * audible hundreds of blocks away but still comes from the right direction.
	 */
	static void playAt(long delay, SoundEvent sound, Vec3 at, float volume, float pitch) {
		if (volume < 0.02f)
			return;
		later(delay, () -> Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(sound.getLocation(),
			SoundSource.BLOCKS, Math.min(1, volume), pitch, SoundInstance.createUnseededRandom(), false, 0,
			SoundInstance.Attenuation.NONE, at.x, at.y, at.z, false)));
	}

	static Vec3 randomDir(RandomSource r) {
		Vec3 v = new Vec3(r.nextGaussian(), Math.abs(r.nextGaussian()) * 0.8, r.nextGaussian());
		return v.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : v.normalize();
	}

	public static void spawn(ClientLevel level, ParticleOptions type, Vec3 pos, Vec3 v) {
		if (CBParticle.hasRoom())
			level.addAlwaysVisibleParticle(type, true, pos.x, pos.y, pos.z, v.x, v.y, v.z);
	}

	public static void tick() {
		ticks++;
		prevFlash = flash;
		flash = Math.max(0, flash * 0.8f - 0.02f);
		shake *= 0.86f;
		if (shake < 0.01f)
			shake = 0;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			PENDING.clear();
			EMITTERS.clear();
			return;
		}
		if (!PENDING.isEmpty()) {
			// collect first: an action may queue more
			List<Runnable> due = new ArrayList<>();
			for (Iterator<Pending> it = PENDING.iterator(); it.hasNext(); ) {
				Pending d = it.next();
				if (d.at > ticks)
					continue;
				it.remove();
				due.add(d.action);
			}
			due.forEach(Runnable::run);
		}
		tickEmitters(mc, mc.level);
	}

	public static float flash(float partialTicks) {
		return Mth.lerp(partialTicks, prevFlash, flash);
	}

	public static float shake() {
		return shake;
	}

	public static void addShake(float amount) {
		shake = Math.max(shake, amount * CBConfigs.client().cameraShake.get().floatValue());
	}

	private ClientFx() {}
}
