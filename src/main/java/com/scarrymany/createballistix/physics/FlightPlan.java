package com.scarrymany.createballistix.physics;

import org.jetbrains.annotations.Nullable;

/**
 * What the launch controller tells the rocket: programmed pitch and azimuth, the target, how long it stays on the
 * rail, and when liquid engines are shut down (thrust termination, like a real ballistic missile).
 *
 * @param cutoffTicks powered ticks (fractional) after which liquid engines are cut and no further stage is ignited; negative for a
 *                    full burn. Solid motors cannot be shut down and always burn out.
 */
public record FlightPlan(double pitch, double azimuth, @Nullable DVec target, double railBlocks, int holdTicks,
						 double cutoffTicks) {
	public static final double FULL_BURN = -1;

	public FlightPlan(double pitch, double azimuth, @Nullable DVec target, double railBlocks, int holdTicks) {
		this(pitch, azimuth, target, railBlocks, holdTicks, FULL_BURN);
	}

	public DVec programDirection() {
		return DVec.fromPitchAzimuth(pitch, azimuth);
	}

	public FlightPlan withAim(double pitch, double azimuth, double cutoffTicks) {
		return new FlightPlan(pitch, azimuth, target, railBlocks, holdTicks, cutoffTicks);
	}

	public FlightPlan withTarget(@Nullable DVec target) {
		return new FlightPlan(pitch, azimuth, target, railBlocks, holdTicks, cutoffTicks);
	}
}
