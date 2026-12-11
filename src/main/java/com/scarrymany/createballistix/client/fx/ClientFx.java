package com.scarrymany.createballistix.client.fx;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import com.scarrymany.createballistix.client.particle.CBParticle;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.explosion.BallistixExplosion;
import com.scarrymany.createballistix.network.ExplosionFxPacket;
import com.scarrymany.createballistix.registry.CBParticles;
import com.scarrymany.createballistix.registry.CBSounds;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Client side of detonations: the fireball and mushroom cloud, a ground dust ring, sparks, a white flash, camera shake
 * and the boom, which arrives late at the speed of sound (17 blocks per tick) when the client config asks for it.
 */
public final class ClientFx {
	private record Delayed(long at, SoundEvent sound, Vec3 pos, float volume, float pitch) {}

	private static final List<Delayed> SOUNDS = new ArrayList<>();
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
		double density = CBConfigs.client().particleDensity.get();
		float radius = power * BallistixExplosion.RADIUS_PER_POWER;

		if (mode != BallistixExplosion.Mode.HARMLESS) {
			int fire = (int) (power * 10 * density);
			for (int i = 0; i < fire; i++) {
				Vec3 v = randomDir(r).scale(0.15 + r.nextDouble() * 0.25 * Math.sqrt(power));
				spawn(level, mode == BallistixExplosion.Mode.INCENDIARY ? CBParticles.EMBER.get() : CBParticles.FIREBALL.get(),
					at, v);
			}
			int column = (int) (power * 6 * density);
			for (int i = 0; i < column; i++) {
				double h = r.nextDouble();
				Vec3 pos = at.add(r.nextGaussian() * radius * 0.25, h * radius * 1.5, r.nextGaussian() * radius * 0.25);
				spawn(level, CBParticles.MUSHROOM_SMOKE.get(), pos, new Vec3(0, 0.05 + h * 0.25, 0));
			}
			int cap = (int) (power * 5 * density);
			for (int i = 0; i < cap; i++) {
				Vec3 d = randomDir(r);
				Vec3 pos = at.add(d.x * radius * 0.6, radius * 1.6 + d.y * radius * 0.3, d.z * radius * 0.6);
				spawn(level, CBParticles.MUSHROOM_SMOKE.get(), pos, new Vec3(d.x * 0.08, 0.06, d.z * 0.08));
			}
			int sparks = (int) (power * 8 * density);
			for (int i = 0; i < sparks; i++)
				spawn(level, CBParticles.SPARK.get(), at, randomDir(r).scale(0.6 + r.nextDouble()));
		}
		int ring = (int) (Math.max(8, power * 8) * density);
		for (int i = 0; i < ring; i++) {
			double a = i * Mth.TWO_PI / ring;
			Vec3 v = new Vec3(Math.cos(a), 0.02, Math.sin(a)).scale(0.4 + power * 0.04);
			spawn(level, CBParticles.DUST_CLOUD.get(), at.add(0, 0.3, 0), v);
		}

		double distance = mc.player.position().distanceTo(at);
		float near = (float) Mth.clamp(1 - distance / (radius * 12 + 32), 0, 1);
		if (mode != BallistixExplosion.Mode.HARMLESS)
			flash = Math.max(flash, near * Math.min(1, power / 8f) * CBConfigs.client().flashStrength.get().floatValue());
		shake = Math.max(shake, near * Math.min(3, power / 6f) * CBConfigs.client().cameraShake.get().floatValue());

		float vol = Math.min(8, power / 2f);
		boolean far = distance > 96;
		playLater(far ? CBSounds.EXPLOSION_FAR.get() : CBSounds.EXPLOSION_NEAR.get(), at, vol, far ? 0.8f : 1, distance);
		if (power >= 6)
			playLater(CBSounds.SHOCKWAVE.get(), at, vol * 0.6f, 1, distance);
	}

	public static void playLater(SoundEvent sound, Vec3 at, float volume, float pitch, double distance) {
		long delay = CBConfigs.client().soundDelay.get() ? (long) (distance / 17) : 0;
		SOUNDS.add(new Delayed(ticks + delay, sound, at, volume, pitch));
	}

	private static Vec3 randomDir(RandomSource r) {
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
		flash = Math.max(0, flash - 0.06f);
		shake *= 0.86f;
		if (shake < 0.01f)
			shake = 0;
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null) {
			SOUNDS.clear();
			return;
		}
		for (Iterator<Delayed> it = SOUNDS.iterator(); it.hasNext(); ) {
			Delayed d = it.next();
			if (d.at > ticks)
				continue;
			it.remove();
			// distant booms are played as non-positional so they stay audible past 16 blocks
			mc.getSoundManager().play(new SimpleSoundInstance(d.sound.getLocation(), SoundSource.BLOCKS, d.volume, d.pitch,
				SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, d.pos.x, d.pos.y, d.pos.z,
				true));
		}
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
