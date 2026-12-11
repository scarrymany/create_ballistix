package com.scarrymany.createballistix.physics;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class DVecTest {
	@Test
	void pitchAzimuthRoundTrip() {
		for (int p = -80; p <= 80; p += 20)
			for (int a = -170; a <= 170; a += 34) {
				DVec v = DVec.fromPitchAzimuth(Math.toRadians(p), Math.toRadians(a));
				assertEquals(1, v.length(), 1e-12);
				assertEquals(Math.toRadians(p), v.pitch(), 1e-9);
				assertEquals(Math.toRadians(a), v.azimuth(), 1e-9);
			}
	}

	@Test
	void azimuthZeroPointsAlongPositiveZ() {
		DVec v = DVec.fromPitchAzimuth(0, 0);
		assertEquals(0, v.x(), 1e-12);
		assertEquals(1, v.z(), 1e-12);
	}

	@Test
	void rotateTowardsIsLimitedPerCall() {
		DVec from = new DVec(1, 0, 0);
		DVec to = new DVec(0, 0, 1);
		DVec step = from.rotateTowards(to, Math.toRadians(10));
		assertEquals(Math.toRadians(10), from.angle(step), 1e-6);
		assertEquals(1, step.length(), 1e-9);
		DVec done = from.rotateTowards(to, Math.toRadians(120));
		assertEquals(0, done.angle(to), 1e-6);
	}

	@Test
	void horizontalDropsY() {
		DVec v = new DVec(3, 7, 4);
		assertEquals(5, v.horizontalLength(), 1e-12);
		assertEquals(0, v.horizontal().y(), 0);
	}
}
