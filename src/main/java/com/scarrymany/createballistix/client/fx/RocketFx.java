package com.scarrymany.createballistix.client.fx;

import java.util.Map;
import java.util.WeakHashMap;

import org.joml.Vector3f;

import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.flight.RocketEntity;
import com.scarrymany.createballistix.physics.FlightPhase;
import com.scarrymany.createballistix.registry.CBParticles;
import com.scarrymany.createballistix.registry.CBSounds;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Everything a rocket looks and sounds like from the ground.
 * <ul>
 * <li>Ignition: a flash at the nozzles, a burst of sparks and a hard shove of exhaust across the pad.</li>
 * <li>Hold and climb-out: the exhaust hits the pad and rolls out as a thick cloud that keeps billowing for several
 * seconds after the rocket has left; the ground shakes nearby.</li>
 * <li>Flight: a long flame with shock diamonds and a smoke trail laid down evenly along the path, so it stays one
 * unbroken line however fast the rocket goes. The trail hangs in the air and slowly spreads.</li>
 * <li>Sound: a near roar and a far rumble, crossfaded by distance and heard late (see {@link RocketSound}).</li>
 * <li>Descent: a whistle for players near the predicted impact.</li>
 * </ul>
 */
public final class RocketFx {
	/** Distance between trail puffs along the path, in blocks. */
	private static final double TRAIL_STEP = 0.7;

	private static final class State {
		Vec3 lastNozzle;
		boolean lit;
		boolean seen;
		boolean leftPad;
		Vec3 pad;
		boolean whistled;
		/** The near engine voice and whether it is the solid motor's. */
		RocketSound near;
		boolean nearSolid;
	}

	private static final Map<RocketEntity, State> STATES = new WeakHashMap<>();

	public static void appeared(RocketEntity rocket) {
		var sounds = Minecraft.getInstance().getSoundManager();
		State state = STATES.computeIfAbsent(rocket, k -> new State());
		state.nearSolid = rocket.solidStage();
		state.near = new RocketSound(rocket, engineLoop(state.nearSolid), false);
		sounds.play(state.near);
		sounds.play(new RocketSound(rocket, CBSounds.ENGINE_FAR.get(), true));
	}

	private static SoundEvent engineLoop(boolean solid) {
		return solid ? CBSounds.SOLID_MOTOR_LOOP.get() : CBSounds.ENGINE_LOOP.get();
	}

	public static void tick(RocketEntity rocket) {
		Minecraft mc = Minecraft.getInstance();
		ClientLevel level = mc.level;
		if (level == null || mc.player == null)
			return;
		State state = STATES.computeIfAbsent(rocket, k -> new State());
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
		FlightPhase phase = rocket.getPhase();
		boolean burning = rocket.getThrust() > 0;
		double distance = mc.player.position().distanceTo(rocket.position());

		// a rocket that comes into view already burning was lit long ago: no ignition flash for it
		if (burning && !state.lit && (state.seen || phase == FlightPhase.HOLD))
			ignition(level, r, rocket, nozzle, heading, distance, density, state);
		state.lit = burning;
		state.seen = true;

		// a later stage with the other kind of engine lit: its own voice takes over from the old one
		if (burning && state.near != null && solid != state.nearSolid) {
			RocketSound next = new RocketSound(state.near, engineLoop(solid));
			state.near.retire();
			state.near = next;
			state.nearSolid = solid;
			mc.getSoundManager().play(next);
		}

		if (burning) {
			flame(level, r, nozzle, heading, velocity, solid, density);
			if (!solid && CBConfigs.client().shockDiamonds.get() && rocket.tickCount % 2 == 0)
				for (int i = 1; i <= 3; i++)
					ClientFx.spawn(level, CBParticles.SHOCK_DIAMOND.get(), nozzle.subtract(heading.scale(i * 0.8)), velocity);
			trail(level, r, state, nozzle, heading, solid, density);

			if (phase == FlightPhase.HOLD || phase == FlightPhase.RAIL) {
				if (state.pad == null)
					state.pad = nozzle.add(0, -0.5, 0);
				padBlast(level, r, nozzle, density);
				// the ground shakes with the engines while the rocket is still low
				if (distance < 96)
					ClientFx.addShake((float) (0.6 * Math.pow(1 - distance / 96, 2)));
			} else if (!state.leftPad && state.pad != null) {
				// the rocket has cleared the rail: the cloud it made keeps rolling on its own
				state.leftPad = true;
				ClientFx.padCloud(state.pad, 180);
			}
			if ((phase == FlightPhase.PITCH || phase == FlightPhase.POWERED) && distance < 64
				&& nozzle.y - (state.pad == null ? nozzle.y : state.pad.y) < 40)
				ClientFx.addShake((float) (0.25 * (1 - distance / 64)));
		} else {
			state.lastNozzle = null;
		}

		// incoming whistle for players near the impact path
		if ((phase == FlightPhase.BALLISTIC || phase == FlightPhase.TERMINAL) && velocity.y < -1 && !state.whistled) {
			Vec3 impactGuess = rocket.position().add(velocity.scale(Math.max(1, -rocket.getY() / velocity.y)));
			Vec3 me = mc.player.position();
			double horizontal = Math.hypot(impactGuess.x - me.x, impactGuess.z - me.z);
			if (horizontal < 96 && distance < 200) {
				state.whistled = true;
				ClientFx.playLater(CBSounds.WHISTLE.get(), rocket.position(), 1, 1, distance);
			}
		}
	}

	/** The moment the engines light: a flash, sparks off the pad and a sharp ring of exhaust. */
	private static void ignition(ClientLevel level, RandomSource r, RocketEntity rocket, Vec3 nozzle, Vec3 heading,
								 double distance, double density, State state) {
		ClientFx.spawn(level, CBParticles.IGNITION_FLASH.get(), nozzle.subtract(heading.scale(0.5)), Vec3.ZERO);
		ClientFx.spawn(level, CBParticles.IGNITION_FLASH.get(), nozzle.subtract(heading.scale(1.2)), Vec3.ZERO);
		int sparks = (int) (24 * density);
		for (int i = 0; i < sparks; i++) {
			double a = r.nextDouble() * Mth.TWO_PI;
			ClientFx.spawn(level, CBParticles.SPARK.get(), nozzle,
				new Vec3(Math.cos(a) * (0.3 + r.nextDouble() * 0.5), 0.1 + r.nextDouble() * 0.4,
					Math.sin(a) * (0.3 + r.nextDouble() * 0.5)));
		}
		// on the pad the first blast of exhaust slams sideways across the ground; a stage lit in the sky skips this
		if (rocket.getPhase() == FlightPhase.HOLD || rocket.getPhase() == FlightPhase.RAIL) {
			int ring = (int) (20 * density);
			for (int i = 0; i < ring; i++) {
				double a = i * Mth.TWO_PI / Math.max(1, ring);
				ClientFx.spawn(level, CBParticles.SHOCK_DUST.get(), nozzle.add(0, -0.4, 0),
					new Vec3(Math.cos(a), 0.01, Math.sin(a)).scale(0.6 + r.nextDouble() * 0.3));
			}
			state.pad = nozzle.add(0, -0.5, 0);
			if (distance < 96)
				ClientFx.later(ClientFx.soundDelay(distance), () -> ClientFx.addShake((float) (1.2 * (1 - distance / 96))));
		}
	}

	/** A long flame: fast, bright puffs right behind the nozzle that stretch out with the rocket's speed. */
	private static void flame(ClientLevel level, RandomSource r, Vec3 nozzle, Vec3 heading, Vec3 velocity, boolean solid,
							  double density) {
		int fire = (int) Math.ceil((solid ? 8 : 6) * density);
		for (int i = 0; i < fire; i++) {
			Vec3 start = nozzle.subtract(heading.scale(r.nextDouble() * 1.2));
			Vec3 v = velocity.scale(0.4).subtract(heading.scale(0.7 + r.nextDouble() * 0.7))
				.add(r.nextGaussian() * 0.04, r.nextGaussian() * 0.04, r.nextGaussian() * 0.04);
			ClientFx.spawn(level, CBParticles.PLUME_FIRE.get(), start, v);
		}
	}

	/** Smoke laid along the path since the last tick, so the trail has no gaps at speed. */
	private static void trail(ClientLevel level, RandomSource r, State state, Vec3 nozzle, Vec3 heading, boolean solid,
							  double density) {
		Vec3 from = state.lastNozzle == null ? nozzle : state.lastNozzle;
		state.lastNozzle = nozzle;
		Vec3 path = nozzle.subtract(from);
		double length = path.length();
		int steps = Mth.clamp((int) Math.ceil(length / TRAIL_STEP * density), 1, 48);
		double spread = solid ? 0.35 : 0.25;
		for (int i = 0; i < steps; i++) {
			// puffs start a little behind the flame so the fire stays visible
			Vec3 at = from.add(path.scale((i + r.nextDouble()) / steps)).subtract(heading.scale(2 + r.nextDouble()));
			ClientFx.spawn(level, CBParticles.PLUME_SMOKE.get(),
				at.add(r.nextGaussian() * spread, r.nextGaussian() * spread, r.nextGaussian() * spread),
				new Vec3(r.nextGaussian() * 0.015, 0.004 + r.nextGaussian() * 0.01, r.nextGaussian() * 0.015));
		}
		// at night the hot gas right behind the flame glows, so the rocket draws a bright tail across the dark sky
		if (level.getSkyDarken(1) < 0.55f)
			for (int i = 0; i < steps; i += 2) {
				Vec3 at = from.add(path.scale((i + r.nextDouble()) / steps)).subtract(heading.scale(1.2 + r.nextDouble()));
				ClientFx.spawn(level, CBParticles.TRAIL_GLOW.get(), at, Vec3.ZERO);
			}
	}

	/** While the rocket sits on the pad the exhaust hits the ground and rolls out sideways. */
	private static void padBlast(ClientLevel level, RandomSource r, Vec3 nozzle, double density) {
		int count = (int) Math.ceil(8 * density);
		for (int i = 0; i < count; i++) {
			double a = r.nextDouble() * Mth.TWO_PI;
			Vec3 v = new Vec3(Math.cos(a), 0.02 + r.nextDouble() * 0.04, Math.sin(a)).scale(0.3 + r.nextDouble() * 0.45);
			ClientFx.spawn(level, CBParticles.IGNITION_SMOKE.get(), nozzle.add(0, -0.5, 0), v);
		}
		if (r.nextFloat() < 0.5f * density)
			ClientFx.spawn(level, CBParticles.FIREBALL.get(), nozzle.add(0, -0.3, 0),
				new Vec3(r.nextGaussian() * 0.15, 0.02, r.nextGaussian() * 0.15));
	}

	private RocketFx() {}
}
