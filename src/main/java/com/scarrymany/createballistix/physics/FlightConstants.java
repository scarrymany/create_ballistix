package com.scarrymany.createballistix.physics;

/**
 * Every tunable of the flight model in one record, built from the server config in game and from
 * {@link #defaults()} in unit tests.
 *
 * <p>Units: distance in blocks, time in ticks, mass in "segment mass units". One thrust unit accelerates one mass unit
 * by {@link #thrustAccel} blocks/tick². With the defaults a mass unit weighs ~3.4 thrust units, so a 20-mass rocket
 * with one 110-thrust engine has TWR 1.6.
 */
public record FlightConstants(
	double gravity,
	double thrustAccel,
	double dragK,
	double seaLevelDensity,
	double scaleHeight,
	double seaLevel,
	double spaceAltitude,
	double waterDensity,
	double maxSpeed,
	int substeps,
	double liquidThrust,
	int liquidBurnMbPerTick,
	double solidThrust,
	int solidBurnTicks,
	double solidPropellantMass,
	double fuelMassPerMb,
	double baseCd,
	double noseCdFactor,
	double finCdAdd,
	double tumbleCdFactor,
	double maxTurnRadPerTick,
	double pitchKickRadPerTick
) {
	public static FlightConstants defaults() {
		return new FlightConstants(
			0.08,         // gravity
			1 / 43d,      // thrustAccel
			0.0125,       // dragK
			1.0,          // seaLevelDensity
			80,           // scaleHeight
			63,           // seaLevel
			320,          // spaceAltitude
			50,           // waterDensity
			12,           // maxSpeed
			4,            // substeps
			110,          // liquidThrust
			20,           // liquidBurnMbPerTick
			160,          // solidThrust
			70,           // solidBurnTicks (3.5 s)
			4,            // solidPropellantMass (6 full - 2 empty)
			0.001,        // fuelMassPerMb
			0.6,          // baseCd
			0.65,         // noseCdFactor (-35%)
			0.1,          // finCdAdd
			2.5,          // tumbleCdFactor
			Math.toRadians(4),   // maxTurnRadPerTick
			Math.toRadians(1.5)  // pitchKickRadPerTick
		);
	}

	public double weightPerMass() {
		return gravity / thrustAccel;
	}

	/** Air density at a height; exponential falloff with a smooth cut to zero at {@link #spaceAltitude}. */
	public double airDensity(double y) {
		if (y >= spaceAltitude)
			return 0;
		double h = Math.max(0, y - seaLevel);
		double rho = seaLevelDensity * Math.exp(-h / scaleHeight);
		double fadeStart = spaceAltitude - 24;
		if (y > fadeStart)
			rho *= (spaceAltitude - y) / 24;
		return rho;
	}
}
