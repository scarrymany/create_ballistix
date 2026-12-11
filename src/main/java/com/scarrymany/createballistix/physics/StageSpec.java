package com.scarrymany.createballistix.physics;

/**
 * One stage of a rocket for the flight model. Masses are in segment mass units, thrust in thrust units.
 *
 * @param dryMass          mass of the stage without propellant (engines, empty tanks, empty motor casings and the
 *                         separator directly above it, which leaves with the stage)
 * @param liquidFuelMb     rocket fuel loaded in this stage's tanks
 * @param liquidEngines    number of liquid engines
 * @param solidMotors      number of cured, filled solid motors
 * @param separated        true if a stage separator sits above this stage (so it can be dropped)
 */
public record StageSpec(double dryMass, int liquidFuelMb, int liquidEngines, int solidMotors, boolean separated) {

	public double fuelMass(FlightConstants c) {
		return liquidFuelMb * c.fuelMassPerMb() + solidMotors * c.solidPropellantMass();
	}

	public double totalMass(FlightConstants c) {
		return dryMass + fuelMass(c);
	}

	public boolean hasPropulsion() {
		return liquidEngines > 0 || solidMotors > 0;
	}
}
