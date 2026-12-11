package com.scarrymany.createballistix.client.fx;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import org.joml.Vector3f;

import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.flight.RocketEntity;
import com.scarrymany.createballistix.physics.FlightPhase;
import com.scarrymany.createballistix.registry.CBParticles;
import com.scarrymany.createballistix.registry.CBSounds;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Exhaust plume, ground cloud at ignition, shock diamonds, engine sound and the falling whistle. */
public final class RocketFx {
	private static final Set<RocketEntity> WHISTLED = Collections.newSetFromMap(new WeakHashMap<>());

	public static void appeared(RocketEntity rocket) {
		Minecraft.getInstance().getSoundManager().play(new RocketSound(rocket,
			rocket.solidStage() ? CBSounds.SOLID_MOTOR_LOOP.get() : CBSounds.ENGINE_LOOP.get()));
	}

	public static void tick(RocketEntity rocket) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || mc.player == null)
			return;
		RandomSource r = level.random;
		Vector3f h = rocket.getHeading();
		Vec3 heading = new Vec3(h.x, h.y, h.z);
		if (heading.lengthSqr() < 1e-6)
			heading = new Vec3(0, 1, 0);
		heading = heading.normalize();
		Vec3 nozzle = rocket.position().subtract(heading.scale(0.6));
		Vec3 velocity = rocket.getDeltaMovement();
		double density = CBConfigs.client().particleDensity.get();
		boolean solid = rocket.solidStage();

		if (rocket.getThrust() > 0) {
			int fire = (int) Math.ceil((solid ? 6 : 4) * density);
			for (int i = 0; i < fire; i++) {
				Vec3 v = velocity.scale(0.3).subtract(heading.scale(0.6 + r.nextDouble() * 0.5))
					.add(r.nextGaussian() * 0.05, r.nextGaussian() * 0.05, r.nextGaussian() * 0.05);
				ClientFx.spawn(level, CBParticles.PLUME_FIRE.get(), nozzle, v);
			}
			int smoke = (int) Math.ceil((solid ? 4 : 2) * density);
			for (int i = 0; i < smoke; i++) {
				Vec3 back = nozzle.subtract(heading.scale(1.5 + r.nextDouble() * 2));
				ClientFx.spawn(level, CBParticles.PLUME_SMOKE.get(), back,
					new Vec3(r.nextGaussian() * 0.02, r.nextGaussian() * 0.02, r.nextGaussian() * 0.02));
			}
			if (!solid && CBConfigs.client().shockDiamonds.get() && rocket.tickCount % 2 == 0)
				for (int i = 1; i <= 3; i++)
					ClientFx.spawn(level, CBParticles.SHOCK_DIAMOND.get(), nozzle.subtract(heading.scale(i * 0.8)),
						velocity);
			FlightPhase phase = rocket.getPhase();
			if (phase == FlightPhase.HOLD || phase == FlightPhase.RAIL) {
				// exhaust hits the pad and rolls out sideways
				for (int i = 0; i < 6 * density; i++) {
					double a = r.nextDouble() * Math.PI * 2;
					Vec3 v = new Vec3(Math.cos(a), 0.02, Math.sin(a)).scale(0.25 + r.nextDouble() * 0.35);
					ClientFx.spawn(level, CBParticles.IGNITION_SMOKE.get(), nozzle.add(0, -0.5, 0), v);
				}
				double d = mc.player.position().distanceTo(rocket.position());
				if (d < 48)
					ClientFx.addShake((float) (0.4 * (1 - d / 48)));
			}
		}

		// incoming whistle for players near the impact path
		FlightPhase phase = rocket.getPhase();
		if ((phase == FlightPhase.BALLISTIC || phase == FlightPhase.TERMINAL) && velocity.y < -1
			&& !WHISTLED.contains(rocket)) {
			Vec3 impactGuess = rocket.position().add(velocity.scale(Math.max(1, -rocket.getY() / velocity.y)));
			Vec3 me = mc.player.position();
			double horizontal = Math.hypot(impactGuess.x - me.x, impactGuess.z - me.z);
			if (horizontal < 96 && rocket.position().distanceTo(me) < 200) {
				WHISTLED.add(rocket);
				ClientFx.playLater(CBSounds.WHISTLE.get(), rocket.position(), 4, 1, 0);
			}
		}
	}

	private RocketFx() {}
}
