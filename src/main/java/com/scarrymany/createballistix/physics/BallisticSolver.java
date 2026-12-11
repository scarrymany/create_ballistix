package com.scarrymany.createballistix.physics;

/**
 * Finds how to drop the rocket on a target by simulating the real flight model over a flat, dry world.
 *
 * <p>Strategy, in order:
 * <ol>
 *   <li>Scan pitch with a full burn to find the best pitch and the maximum range. Further than that is out of range.</li>
 *   <li>If the target is beyond what a full burn at the preferred pitch reaches, bisect pitch between the best pitch
 *   and the preferred pitch (range falls as pitch rises on that side).</li>
 *   <li>If it is closer and the rocket has liquid engines, keep the preferred pitch and bisect the engine cutoff time
 *   (thrust termination). Range grows with burn time.</li>
 *   <li>Otherwise (solid motors cannot be shut down) loft the trajectory: bisect pitch between the preferred pitch and
 *   vertical.</li>
 * </ol>
 */
public final class BallisticSolver {
	public static final double MIN_PITCH = Math.toRadians(15);
	public static final double MAX_PITCH = Math.toRadians(89.5);
	public static final double PREFERRED_PITCH = Math.toRadians(60);
	public static final double MIN_CUTOFF_TICKS = 40;
	public static final double MIN_DISTANCE = 32;
	public static final int MAX_FLIGHT_TICKS = 3000;

	public enum Status {
		OK,
		OUT_OF_RANGE,
		TOO_CLOSE,
		NO_THRUST
	}

	/**
	 * @param pitch       programmed pitch (radians above horizon)
	 * @param azimuth     launch azimuth (radians, 0 = +Z)
	 * @param cutoffTicks liquid engine cutoff in powered ticks, or {@link FlightPlan#FULL_BURN}
	 * @param range       predicted horizontal range for that plan
	 * @param maxRange    best range this rocket can reach
	 * @param flightTicks predicted time from liftoff to impact
	 * @param apex        predicted highest Y
	 */
	public record Solution(Status status, double pitch, double azimuth, double cutoffTicks, double range,
						   double maxRange, int flightTicks, double apex) {
		public boolean ok() {
			return status == Status.OK;
		}
	}

	public record SimResult(double range, int ticks, double apex, DVec impact) {}

	private BallisticSolver() {}

	public static Solution solve(RocketSpec spec, FlightConstants c, DVec start, DVec target, double railBlocks) {
		DVec delta = target.sub(start);
		double distance = delta.horizontalLength();
		double azimuth = distance < 1e-6 ? 0 : Math.atan2(delta.x(), delta.z());
		double ty = target.y();
		if (spec.liftoffThrust(c) <= 0)
			return new Solution(Status.NO_THRUST, MAX_PITCH, azimuth, FlightPlan.FULL_BURN, 0, 0, 0, start.y());

		// 1. maximum range with a full burn
		double bestPitch = MAX_PITCH;
		SimResult best = simulate(spec, c, start, ty, MAX_PITCH, azimuth, railBlocks, FlightPlan.FULL_BURN);
		for (double deg = 87; deg >= Math.toDegrees(MIN_PITCH) - 1e-9; deg -= 3) {
			double p = Math.toRadians(deg);
			SimResult r = simulate(spec, c, start, ty, p, azimuth, railBlocks, FlightPlan.FULL_BURN);
			if (r.range() > best.range()) {
				best = r;
				bestPitch = p;
			}
		}
		// refine the optimum a little (golden-section on +-3 degrees)
		double a = Math.max(MIN_PITCH, bestPitch - Math.toRadians(3));
		double b = Math.min(MAX_PITCH, bestPitch + Math.toRadians(3));
		for (int i = 0; i < 12; i++) {
			double m1 = b - (b - a) * 0.618;
			double m2 = a + (b - a) * 0.618;
			double r1 = simulate(spec, c, start, ty, m1, azimuth, railBlocks, FlightPlan.FULL_BURN).range();
			double r2 = simulate(spec, c, start, ty, m2, azimuth, railBlocks, FlightPlan.FULL_BURN).range();
			if (r1 > r2)
				b = m2;
			else
				a = m1;
		}
		SimResult refined = simulate(spec, c, start, ty, (a + b) / 2, azimuth, railBlocks, FlightPlan.FULL_BURN);
		if (refined.range() > best.range()) {
			best = refined;
			bestPitch = (a + b) / 2;
		}
		double maxRange = best.range();
		if (distance > maxRange)
			return new Solution(Status.OUT_OF_RANGE, bestPitch, azimuth, FlightPlan.FULL_BURN, maxRange, maxRange,
				best.ticks(), best.apex());
		if (distance < MIN_DISTANCE)
			return new Solution(Status.TOO_CLOSE, MAX_PITCH, azimuth, FlightPlan.FULL_BURN, 0, maxRange, 0, start.y());

		double preferred = Math.max(PREFERRED_PITCH, bestPitch);
		SimResult atPreferred = simulate(spec, c, start, ty, preferred, azimuth, railBlocks, FlightPlan.FULL_BURN);

		// 2. far target: flatten the trajectory towards the best pitch
		if (distance >= atPreferred.range())
			return bisectPitch(spec, c, start, ty, azimuth, railBlocks, FlightPlan.FULL_BURN, bestPitch, preferred,
				distance, maxRange);

		// 3. near target with liquid engines: thrust termination at the preferred pitch
		double fullBurn = fullBurnTicks(spec, c);
		if (hasLiquid(spec) && fullBurn > MIN_CUTOFF_TICKS) {
			SimResult shortest = simulate(spec, c, start, ty, preferred, azimuth, railBlocks, MIN_CUTOFF_TICKS);
			if (distance >= shortest.range()) {
				double lo = MIN_CUTOFF_TICKS;
				double hi = fullBurn;
				double cut = hi;
				SimResult r = atPreferred;
				for (int i = 0; i < 40; i++) {
					cut = (lo + hi) / 2;
					r = simulate(spec, c, start, ty, preferred, azimuth, railBlocks, cut);
					if (r.range() < distance)
						lo = cut;
					else
						hi = cut;
					if (Math.abs(r.range() - distance) < 0.05)
						break;
				}
				return new Solution(Status.OK, preferred, azimuth, cut, r.range(), maxRange, r.ticks(), r.apex());
			}
			// still too far even with the shortest burn: loft the short burn
			return bisectPitch(spec, c, start, ty, azimuth, railBlocks, MIN_CUTOFF_TICKS, preferred, MAX_PITCH,
				distance, maxRange);
		}

		// 4. solids only: loft the trajectory
		return bisectPitch(spec, c, start, ty, azimuth, railBlocks, FlightPlan.FULL_BURN, preferred, MAX_PITCH, distance,
			maxRange);
	}

	/** Bisects pitch on [lo, hi] where range falls as pitch rises. */
	private static Solution bisectPitch(RocketSpec spec, FlightConstants c, DVec start, double ty, double azimuth,
									   double railBlocks, double cutoff, double lo, double hi, double distance,
									   double maxRange) {
		SimResult top = simulate(spec, c, start, ty, hi, azimuth, railBlocks, cutoff);
		if (distance < top.range())
			return new Solution(Status.TOO_CLOSE, hi, azimuth, cutoff, top.range(), maxRange, top.ticks(), top.apex());
		double pitch = lo;
		SimResult r = top;
		for (int i = 0; i < 40; i++) {
			pitch = (lo + hi) / 2;
			r = simulate(spec, c, start, ty, pitch, azimuth, railBlocks, cutoff);
			if (r.range() > distance)
				lo = pitch;
			else
				hi = pitch;
			if (Math.abs(r.range() - distance) < 0.05)
				break;
		}
		return new Solution(Status.OK, pitch, azimuth, cutoff, r.range(), maxRange, r.ticks(), r.apex());
	}

	public static boolean hasLiquid(RocketSpec spec) {
		for (StageSpec s : spec.stages())
			if (s.liquidEngines() > 0 && s.liquidFuelMb() > 0)
				return true;
		return false;
	}

	/** Powered ticks of a full burn of all stages. */
	public static double fullBurnTicks(RocketSpec spec, FlightConstants c) {
		int ticks = 0;
		for (StageSpec s : spec.stages()) {
			StageBurn burn = new StageBurn(s, c);
			while (!burn.burnedOut() && ticks < 100_000) {
				burn.tick();
				ticks++;
			}
		}
		return ticks;
	}

	public static SimResult simulate(RocketSpec spec, FlightConstants c, DVec start, double targetY, double pitch,
									 double azimuth, double railBlocks) {
		return simulate(spec, c, start, targetY, pitch, azimuth, railBlocks, FlightPlan.FULL_BURN);
	}

	/** Full flight simulation without guidance or tumbling; range is measured along the launch azimuth. */
	public static SimResult simulate(RocketSpec spec, FlightConstants c, DVec start, double targetY, double pitch,
									 double azimuth, double railBlocks, double cutoff) {
		FlightState s = new FlightState(start, spec, c);
		FlightPlan plan = new FlightPlan(pitch, azimuth, null, railBlocks, 0, cutoff);
		FlightEnvironment env = FlightEnvironment.air(c);
		double apex = start.y();
		DVec dir = DVec.fromPitchAzimuth(0, azimuth);
		for (int t = 0; t < MAX_FLIGHT_TICKS; t++) {
			DVec before = s.pos;
			FlightModel.tick(s, spec, plan, c, env, null, -1);
			apex = Math.max(apex, s.pos.y());
			boolean descending = s.vel.y() < 0;
			if (descending && s.pos.y() <= targetY && t > 2) {
				double f = (before.y() - targetY) / Math.max(1e-9, before.y() - s.pos.y());
				DVec impact = before.add(s.pos.sub(before).scale(f));
				return new SimResult(impact.sub(start).dot(dir), t, apex, impact);
			}
			if (s.pos.y() < Math.min(start.y(), targetY) - 64)
				break;
		}
		return new SimResult(s.pos.sub(start).dot(dir), MAX_FLIGHT_TICKS, apex, s.pos);
	}
}
