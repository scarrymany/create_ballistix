package com.scarrymany.createballistix.physics;

import static com.scarrymany.createballistix.physics.Rockets.C;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

class RocketSpecTest {
	@Test
	void massAddsStagesFuelAndPayload() {
		RocketSpec r = Rockets.liquid();
		assertEquals(7 + 8000 * C.fuelMassPerMb() + 5, r.totalMass(C), 1e-9);
	}

	@Test
	void noseLowersAndFinsRaiseDrag() {
		StageSpec s = new StageSpec(7, 8000, 1, 0, false);
		double bare = new RocketSpec(List.of(s), 5, false, false, false, 4).dragCoefficient(C, false);
		double nose = new RocketSpec(List.of(s), 5, true, false, false, 5).dragCoefficient(C, false);
		double fins = new RocketSpec(List.of(s), 5, false, true, false, 5).dragCoefficient(C, false);
		assertEquals(bare * 0.65, nose, 1e-12);
		assertTrue(fins > bare);
		assertTrue(new RocketSpec(List.of(s), 5, false, false, false, 4).dragCoefficient(C, true) > bare);
	}

	@Test
	void liftoffThrustIgnoresDryLiquidEngines() {
		RocketSpec dry = new RocketSpec(List.of(new StageSpec(7, 0, 1, 0, false)), 5, true, true, false, 4);
		assertEquals(0, dry.liftoffThrust(C));
		assertEquals(0, Rockets.noEngine().liftoffThrust(C));
		assertEquals(2 * C.solidThrust(), Rockets.solid().liftoffThrust(C));
	}

	@Test
	void thrustToWeight() {
		assertTrue(Rockets.liquid().thrustToWeight(C) > 1.15, "standard rocket must be able to lift off");
		assertTrue(Rockets.heavy().thrustToWeight(C) < 1, "heavy rocket must not");
	}

	@Test
	void deltaVGrowsWithFuelAndStaging() {
		RocketSpec half = new RocketSpec(List.of(new StageSpec(7, 4000, 1, 0, false)), 5, true, true, false, 5);
		assertTrue(half.deltaV(C) > 0);
		assertTrue(Rockets.liquid().deltaV(C) > half.deltaV(C));
		assertTrue(Rockets.twoStage().deltaV(C) > Rockets.liquid().deltaV(C));
		assertEquals(0, Rockets.noEngine().deltaV(C), 1e-12);
	}
}
