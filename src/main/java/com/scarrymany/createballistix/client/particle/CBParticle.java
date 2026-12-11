package com.scarrymany.createballistix.client.particle;

import java.util.concurrent.atomic.AtomicInteger;

import com.scarrymany.createballistix.config.CBConfigs;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/**
 * One configurable particle class for every effect of the mod. Each type gets a {@link Style}: lifetime, size and
 * growth, gravity, drag, whether it glows and how it fades. A provider can tint the sprite, so the soft vanilla smoke
 * and blast sprites serve as dust, soot or fire. Glowing particles cool from their tint towards dull red as they age.
 * A global counter enforces the client's particle cap.
 */
public class CBParticle extends TextureSheetParticle {
	private static final AtomicInteger ALIVE = new AtomicInteger();

	public record Style(int minLife, int maxLife, float minSize, float maxSize, float grow, float gravity, float drag,
						boolean emissive, boolean translucent, boolean lingers) {
		public static Style fire(int life, float size) {
			return new Style(life / 2, life, size * 0.7f, size, 1.03f, -0.01f, 0.9f, true, true, false);
		}

		public static Style smoke(int life, float size, float grow) {
			return new Style(life / 2, life, size * 0.6f, size, grow, -0.004f, 0.94f, false, true, true);
		}
	}

	private final SpriteSet sprites;
	private final Style style;
	private final float startSize;
	private final float startAlpha;
	private final float r0, g0, b0;

	protected CBParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz,
						 SpriteSet sprites, Style style, int tint) {
		super(level, x, y, z, vx, vy, vz);
		this.sprites = sprites;
		this.style = style;
		xd = vx;
		yd = vy;
		zd = vz;
		int life = Mth.nextInt(random, style.minLife, Math.max(style.minLife, style.maxLife));
		if (style.lingers)
			life = (int) (life * CBConfigs.client().plumeLingerTicks.get() / 600f);
		lifetime = Math.max(2, life);
		startSize = Mth.nextFloat(random, style.minSize, style.maxSize);
		quadSize = startSize;
		gravity = style.gravity;
		friction = style.drag;
		hasPhysics = false;
		startAlpha = style.translucent ? 0.9f : 1f;
		alpha = startAlpha;
		roll = oRoll = random.nextFloat() * Mth.TWO_PI;
		// a little brightness jitter keeps a cloud of the same sprite from looking flat
		float shade = style.emissive ? 1 : Mth.nextFloat(random, 0.88f, 1.06f);
		r0 = Math.min(1, ((tint >> 16) & 0xFF) / 255f * shade);
		g0 = Math.min(1, ((tint >> 8) & 0xFF) / 255f * shade);
		b0 = Math.min(1, (tint & 0xFF) / 255f * shade);
		setColor(r0, g0, b0);
		setSpriteFromAge(sprites);
		ALIVE.incrementAndGet();
	}

	public static boolean hasRoom() {
		return ALIVE.get() < CBConfigs.client().maxEffectParticles.get();
	}

	@Override
	public void tick() {
		super.tick();
		if (!isAlive())
			return;
		setSpriteFromAge(sprites);
		quadSize *= style.grow;
		float t = age / (float) lifetime;
		alpha = startAlpha * (t < 0.6f ? 1 : 1 - (t - 0.6f) / 0.4f);
		if (style.emissive) {
			// white-hot core cools to orange and then dull red
			float cool = Mth.clamp(t * 1.4f, 0, 1);
			setColor(r0 * (1 - cool * 0.25f), g0 * (1 - cool * 0.75f), b0 * (1 - cool));
		}
		oRoll = roll;
		roll += 0.02f * (random.nextBoolean() ? 1 : -1);
	}

	@Override
	public void remove() {
		if (isAlive())
			ALIVE.decrementAndGet();
		super.remove();
	}

	@Override
	protected int getLightColor(float partialTick) {
		return style.emissive ? 0xF000F0 : super.getLightColor(partialTick);
	}

	@Override
	public ParticleRenderType getRenderType() {
		return style.translucent ? ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT : ParticleRenderType.PARTICLE_SHEET_OPAQUE;
	}

	public record Provider(SpriteSet sprites, Style style, int tint) implements ParticleProvider<SimpleParticleType> {
		public Provider(SpriteSet sprites, Style style) {
			this(sprites, style, 0xFFFFFF);
		}

		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
									   double vx, double vy, double vz) {
			return new CBParticle(level, x, y, z, vx, vy, vz, sprites, style, tint);
		}
	}
}
