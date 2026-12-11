package com.scarrymany.createballistix.physics;

/**
 * Small immutable double vector so that the flight model and its unit tests do not need Minecraft classes.
 */
public record DVec(double x, double y, double z) {
	public static final DVec ZERO = new DVec(0, 0, 0);
	public static final DVec UP = new DVec(0, 1, 0);

	public DVec add(DVec o) {
		return new DVec(x + o.x, y + o.y, z + o.z);
	}

	public DVec sub(DVec o) {
		return new DVec(x - o.x, y - o.y, z - o.z);
	}

	public DVec scale(double s) {
		return new DVec(x * s, y * s, z * s);
	}

	public double dot(DVec o) {
		return x * o.x + y * o.y + z * o.z;
	}

	public DVec cross(DVec o) {
		return new DVec(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x);
	}

	public double lengthSqr() {
		return x * x + y * y + z * z;
	}

	public double length() {
		return Math.sqrt(lengthSqr());
	}

	public double horizontalLength() {
		return Math.sqrt(x * x + z * z);
	}

	public DVec horizontal() {
		return new DVec(x, 0, z);
	}

	public DVec normalize() {
		double l = length();
		return l < 1e-9 ? ZERO : scale(1 / l);
	}

	public DVec withLength(double len) {
		return normalize().scale(len);
	}

	/** Angle between two vectors in radians. */
	public double angle(DVec o) {
		double d = normalize().dot(o.normalize());
		return Math.acos(Math.max(-1, Math.min(1, d)));
	}

	/**
	 * Rotates this unit direction towards {@code target} by at most {@code maxRadians} (spherical interpolation).
	 */
	public DVec rotateTowards(DVec target, double maxRadians) {
		DVec a = normalize();
		DVec b = target.normalize();
		if (b == ZERO || a == ZERO)
			return a;
		double angle = a.angle(b);
		if (angle <= maxRadians || angle < 1e-9)
			return b;
		double t = maxRadians / angle;
		double sin = Math.sin(angle);
		double wa = Math.sin((1 - t) * angle) / sin;
		double wb = Math.sin(t * angle) / sin;
		return a.scale(wa).add(b.scale(wb)).normalize();
	}

	/** Unit direction from pitch above the horizon and azimuth (radians, 0 = +Z, counter-clockwise towards +X). */
	public static DVec fromPitchAzimuth(double pitch, double azimuth) {
		double c = Math.cos(pitch);
		return new DVec(Math.sin(azimuth) * c, Math.sin(pitch), Math.cos(azimuth) * c);
	}

	public double pitch() {
		return Math.atan2(y, horizontalLength());
	}

	public double azimuth() {
		return Math.atan2(x, z);
	}
}
