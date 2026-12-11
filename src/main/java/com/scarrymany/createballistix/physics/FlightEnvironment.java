package com.scarrymany.createballistix.physics;

/**
 * What the flight model needs to know about the world. The solver uses a flat, dry world; the rocket entity looks at
 * the real level (water, world border).
 */
public interface FlightEnvironment {
	/** Density of the medium at a point (air density curve, or water). */
	double density(DVec pos);

	/** Called for every integration substep; return true if the segment hit something and the flight must end. */
	default boolean substep(DVec from, DVec to) {
		return false;
	}

	static FlightEnvironment air(FlightConstants c) {
		return pos -> c.airDensity(pos.y());
	}
}
