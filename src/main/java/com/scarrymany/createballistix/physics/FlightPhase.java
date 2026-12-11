package com.scarrymany.createballistix.physics;

public enum FlightPhase {
	/** Engines lit, clamps still holding. */
	HOLD,
	/** Climbing straight along the launch rail. */
	RAIL,
	/** Pitch kick from vertical towards the programmed angle. */
	PITCH,
	/** Powered flight at the programmed pitch. */
	POWERED,
	/** Short coast between stage separation and the next ignition. */
	COAST,
	/** Unpowered flight, nose follows the velocity vector. */
	BALLISTIC,
	/** Guided descent: proportional corrections towards the target. */
	TERMINAL;

	public boolean powered() {
		return this == HOLD || this == RAIL || this == PITCH || this == POWERED;
	}
}
