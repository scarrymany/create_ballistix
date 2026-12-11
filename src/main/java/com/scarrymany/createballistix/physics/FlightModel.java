package com.scarrymany.createballistix.physics;

import java.util.Random;

import org.jetbrains.annotations.Nullable;

/**
 * The integrator and flight controller. One call to {@link #tick} advances one game tick using
 * {@link FlightConstants#substeps()} semi-implicit Euler substeps.
 *
 * <p>The same code drives the real rocket and the ballistic solver, so the solver's predictions match the flight.
 */
public final class FlightModel {
	public static final int EVENT_NONE = 0;
	public static final int EVENT_LIFTOFF = 1;
	public static final int EVENT_STAGE_SEPARATED = 1 << 1;
	public static final int EVENT_IGNITION = 1 << 2;
	public static final int EVENT_BURNOUT = 1 << 3;
	public static final int EVENT_HIT = 1 << 4;
	public static final int EVENT_TUMBLE_START = 1 << 5;

	/** Ticks of coasting between separation and the next stage's ignition. */
	public static final int COAST_TICKS = 10;

	private FlightModel() {}

	/**
	 * @param tumbleAfterBlocks distance after which a rocket without fins starts tumbling, or a negative value to disable
	 */
	public static int tick(FlightState s, RocketSpec spec, FlightPlan plan, FlightConstants c,
						   FlightEnvironment env, @Nullable Random random, double tumbleAfterBlocks) {
		int events = EVENT_NONE;
		s.tick++;
		s.phaseTicks++;

		// ---- phase transitions before forces ----
		switch (s.phase) {
			case HOLD -> {
				if (s.phaseTicks >= plan.holdTicks()) {
					s.setPhase(FlightPhase.RAIL);
					events |= EVENT_LIFTOFF;
				}
			}
			case RAIL -> {
				if (s.pos.y() - s.start.y() >= plan.railBlocks())
					s.setPhase(FlightPhase.PITCH);
			}
			case PITCH -> {
				if (s.heading.angle(plan.programDirection()) < 1e-3)
					s.setPhase(FlightPhase.POWERED);
			}
			case COAST -> {
				if (s.phaseTicks >= COAST_TICKS && s.burn != null) {
					s.burn.ignite();
					s.setPhase(FlightPhase.POWERED);
					events |= EVENT_IGNITION;
				}
			}
			case BALLISTIC -> {
				if (spec.hasGuidance() && plan.target() != null && s.vel.y() < 0)
					s.setPhase(FlightPhase.TERMINAL);
			}
			default -> {}
		}

		// ---- tumbling for rockets without fins ----
		if (!spec.hasFins() && tumbleAfterBlocks >= 0 && !s.tumbling && s.distanceFlown > tumbleAfterBlocks
			&& s.phase != FlightPhase.HOLD) {
			s.tumbling = true;
			events |= EVENT_TUMBLE_START;
		}

		// ---- attitude ----
		DVec program = plan.programDirection();
		switch (s.phase) {
			case HOLD, RAIL -> s.heading = DVec.UP;
			case PITCH -> s.heading = s.heading.rotateTowards(program, c.pitchKickRadPerTick());
			case POWERED -> s.heading = s.heading.rotateTowards(program, c.pitchKickRadPerTick());
			case COAST, BALLISTIC, TERMINAL -> {
				if (s.vel.lengthSqr() > 1e-6)
					s.heading = s.heading.rotateTowards(s.vel, c.maxTurnRadPerTick() * 2);
			}
		}
		if (s.tumbling && random != null) {
			double growth = Math.min(1, (s.distanceFlown - tumbleAfterBlocks) / 160);
			if (random.nextInt(20) == 0)
				s.tumbleAxis = new DVec(random.nextGaussian(), random.nextGaussian() * 0.3, random.nextGaussian()).normalize();
			DVec side = s.heading.cross(s.tumbleAxis).normalize();
			if (side != DVec.ZERO)
				s.heading = s.heading.rotateTowards(side, Math.toRadians(1 + 9 * growth));
		}

		// ---- terminal guidance: proportional correction of the velocity vector ----
		if (s.phase == FlightPhase.TERMINAL && plan.target() != null) {
			Prediction p = predictImpact(s, spec, c, plan.target().y(), 600);
			if (p != null) {
				DVec error = plan.target().sub(p.impact()).horizontal();
				if (error.length() > 0.1) {
					double speed = s.vel.length();
					DVec desired = s.vel.add(error.scale(1.0 / Math.max(2, p.ticks())));
					s.vel = s.vel.rotateTowards(desired, c.maxTurnRadPerTick()).withLength(speed);
				}
			}
		}

		// ---- forces ----
		boolean holding = s.phase == FlightPhase.HOLD;
		double thrust = 0;
		if (s.burn != null && s.burn.ignited() && s.phase.powered()) {
			double t = s.burn.thrust();
			double liquidShare = s.burn.liquidThrustFraction();
			double liquidThrottle = s.throttle;
			if (!s.cutOff && plan.cutoffTicks() >= 0 && s.burnTicks + 1 > plan.cutoffTicks())
				liquidThrottle *= Math.max(0, Math.min(1, plan.cutoffTicks() - s.burnTicks));
			thrust = t * (1 - liquidShare) + t * liquidShare * liquidThrottle;
		}
		double mass = s.mass(spec, c);
		double h = 1.0 / c.substeps();
		double cd = spec.dragCoefficient(c, s.tumbling);
		for (int i = 0; i < c.substeps() && !holding; i++) {
			DVec from = s.pos;
			double rho = env.density(s.pos);
			double speed = s.vel.length();
			DVec drag = speed < 1e-9 ? DVec.ZERO
				: s.vel.scale(-(0.5 * rho * speed * cd * c.dragK()) / mass);
			DVec accel = s.heading.scale(thrust * c.thrustAccel() / mass)
				.add(new DVec(0, -c.gravity(), 0))
				.add(drag);
			s.vel = s.vel.add(accel.scale(h));
			if (s.phase == FlightPhase.RAIL) // the rail keeps the rocket perfectly vertical
				s.vel = new DVec(0, Math.max(0, s.vel.y()), 0);
			if (s.vel.length() > c.maxSpeed())
				s.vel = s.vel.withLength(c.maxSpeed());
			s.pos = s.pos.add(s.vel.scale(h));
			s.distanceFlown += s.pos.sub(from).length();
			if (env.substep(from, s.pos)) {
				s.hit = true;
				s.hitPos = s.pos;
				events |= EVENT_HIT;
				return events;
			}
		}

		// ---- propellant and staging (nothing burns away while the clamps hold) ----
		if (s.burn != null && s.burn.ignited() && s.phase.powered() && !holding) {
			boolean wasBurning = !s.burn.burnedOut();
			s.burn.tick(s.throttle);
			s.burnTicks++;
			if (!s.cutOff && plan.cutoffTicks() >= 0 && s.burnTicks >= plan.cutoffTicks()) {
				s.cutOff = true;
				s.burn.cutLiquid();
			}
			if (wasBurning && s.burn.burnedOut()) {
				if (!s.cutOff && !s.lastStage(spec) && s.burn.spec().separated()) {
					s.stageIndex++;
					s.burn = new StageBurn(spec.stages().get(s.stageIndex), c);
					s.setPhase(FlightPhase.COAST);
					events |= EVENT_STAGE_SEPARATED;
				} else {
					s.setPhase(FlightPhase.BALLISTIC);
					events |= EVENT_BURNOUT;
				}
			}
		}
		return events;
	}

	public record Prediction(DVec impact, int ticks, double apex) {}

	/**
	 * Coarse prediction of where an unpowered body lands (first descending crossing of {@code groundY}).
	 */
	@Nullable
	public static Prediction predictImpact(FlightState s, RocketSpec spec, FlightConstants c, double groundY, int maxTicks) {
		DVec p = s.pos;
		DVec v = s.vel;
		double mass = s.mass(spec, c);
		double cd = spec.dragCoefficient(c, s.tumbling);
		double apex = p.y();
		for (int t = 1; t <= maxTicks; t++) {
			double rho = c.airDensity(p.y());
			double speed = v.length();
			DVec drag = speed < 1e-9 ? DVec.ZERO : v.scale(-(0.5 * rho * speed * cd * c.dragK()) / mass);
			v = v.add(new DVec(0, -c.gravity(), 0)).add(drag);
			DVec next = p.add(v);
			apex = Math.max(apex, next.y());
			if (v.y() < 0 && next.y() <= groundY) {
				double f = (p.y() - groundY) / Math.max(1e-9, p.y() - next.y());
				return new Prediction(p.add(next.sub(p).scale(f)), t, apex);
			}
			p = next;
		}
		return null;
	}
}
