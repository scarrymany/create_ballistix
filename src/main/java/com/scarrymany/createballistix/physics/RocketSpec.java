package com.scarrymany.createballistix.physics;

import java.util.List;

/**
 * Immutable description of an assembled rocket used by the flight model, the ballistic solver and the
 * Launch Controller read-outs.
 *
 * @param stages      bottom stage first
 * @param payloadMass everything above the top stage: fins, warhead, guidance, nose
 * @param hasNose     nose cone present (-35% Cd)
 * @param hasFins     at least one fin section
 * @param hasGuidance guidance module present
 * @param height      number of segments
 */
public record RocketSpec(List<StageSpec> stages, double payloadMass, boolean hasNose, boolean hasFins,
						 boolean hasGuidance, int height) {

	public double totalMass(FlightConstants c) {
		double m = payloadMass;
		for (StageSpec s : stages)
			m += s.totalMass(c);
		return m;
	}

	public double dragCoefficient(FlightConstants c, boolean tumbling) {
		double cd = c.baseCd();
		if (hasNose)
			cd *= c.noseCdFactor();
		if (hasFins)
			cd += c.finCdAdd();
		if (tumbling)
			cd *= c.tumbleCdFactor();
		return cd;
	}

	/** Thrust of the bottom stage at full throttle. */
	public double liftoffThrust(FlightConstants c) {
		if (stages.isEmpty())
			return 0;
		StageSpec s = stages.get(0);
		double t = 0;
		if (s.liquidEngines() > 0 && s.liquidFuelMb() > 0)
			t += s.liquidEngines() * c.liquidThrust();
		t += s.solidMotors() * c.solidThrust();
		return t;
	}

	public double thrustToWeight(FlightConstants c) {
		double m = totalMass(c);
		return m <= 0 ? 0 : liftoffThrust(c) / (m * c.weightPerMass());
	}

	/**
	 * Ideal velocity change in blocks/tick (no gravity, no drag), integrated tick by tick with the same burn model as
	 * the flight.
	 */
	public double deltaV(FlightConstants c) {
		double dv = 0;
		double massAbove = payloadMass;
		for (int i = stages.size() - 1; i >= 0; i--) {
			// mass above stage i is the payload plus all upper stages (full)
			StageSpec s = stages.get(i);
			double upper = massAbove;
			StageBurn burn = new StageBurn(s, c);
			while (!burn.burnedOut()) {
				double mass = upper + burn.currentMass();
				double thrust = burn.thrust();
				if (thrust <= 0)
					break;
				dv += thrust * c.thrustAccel() / mass;
				burn.tick();
			}
			massAbove += s.totalMass(c);
		}
		return dv;
	}
}
