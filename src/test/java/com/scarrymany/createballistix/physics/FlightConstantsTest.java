package com.scarrymany.createballistix.physics;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class FlightConstantsTest {
	private final FlightConstants c = FlightConstants.defaults();

	@Test
	void airIsDensestAtSeaLevelAndGoneInSpace() {
		assertEquals(c.seaLevelDensity(), c.airDensity(c.seaLevel()), 1e-12);
		assertEquals(c.seaLevelDensity(), c.airDensity(0), 1e-12, "below sea level density does not grow");
		assertEquals(0, c.airDensity(c.spaceAltitude()), 1e-12);
		assertEquals(0, c.airDensity(c.spaceAltitude() + 100), 1e-12);
	}

	@Test
	void densityFallsMonotonically() {
		double last = Double.MAX_VALUE;
		for (int y = (int) c.seaLevel(); y <= c.spaceAltitude(); y += 4) {
			double rho = c.airDensity(y);
			assertTrue(rho <= last, "density rose at y=" + y);
			assertTrue(rho >= 0);
			last = rho;
		}
	}

	@Test
	void documentedExampleRocketHasTwrAboutOnePointSix() {
		// "a 20-mass rocket with one 110-thrust engine has TWR 1.6"
		double twr = c.liquidThrust() / (20 * c.weightPerMass());
		assertEquals(1.6, twr, 0.02);
	}
}
