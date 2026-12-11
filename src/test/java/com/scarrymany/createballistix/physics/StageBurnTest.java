package com.scarrymany.createballistix.physics;

import static com.scarrymany.createballistix.physics.Rockets.C;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class StageBurnTest {
	private static int burnTicks(StageBurn b) {
		int t = 0;
		while (!b.burnedOut() && t < 100_000) {
			b.tick();
			t++;
		}
		return t;
	}

	@Test
	void liquidBurnTimeFollowsFuelAndEngines() {
		assertEquals(8000 / C.liquidBurnMbPerTick(), burnTicks(new StageBurn(new StageSpec(7, 8000, 1, 0, false), C)));
		assertEquals(8000 / (2 * C.liquidBurnMbPerTick()),
			burnTicks(new StageBurn(new StageSpec(7, 8000, 2, 0, false), C)));
	}

	@Test
	void solidMotorsBurnForAFixedTime() {
		assertEquals(C.solidBurnTicks(), burnTicks(new StageBurn(new StageSpec(4, 0, 0, 3, false), C)));
	}

	@Test
	void massFallsToDryMass() {
		StageSpec spec = new StageSpec(5, 4000, 1, 2, true);
		StageBurn b = new StageBurn(spec, C);
		assertEquals(spec.totalMass(C), b.currentMass(), 1e-9);
		double last = b.currentMass();
		while (!b.burnedOut()) {
			b.tick();
			assertTrue(b.currentMass() <= last);
			last = b.currentMass();
		}
		assertEquals(spec.dryMass(), b.currentMass(), 1e-9);
		assertEquals(0, b.thrust());
	}

	@Test
	void throttleSavesFuelAndCutoffStopsLiquidOnly() {
		StageBurn half = new StageBurn(new StageSpec(7, 8000, 1, 0, false), C);
		half.tick(0.5);
		assertEquals(8000 - C.liquidBurnMbPerTick() / 2, half.fuelMb());

		StageBurn mixed = new StageBurn(new StageSpec(7, 8000, 1, 1, false), C);
		mixed.cutLiquid();
		assertFalse(mixed.liquidBurning());
		assertTrue(mixed.solidBurning(), "solid motors cannot be shut down");
		assertEquals(C.solidThrust(), mixed.thrust(), 1e-12);
	}

	@Test
	void lastDropsOfFuelGivePartialThrust() {
		StageBurn b = new StageBurn(new StageSpec(7, 10, 1, 0, false), C);
		assertEquals(C.liquidThrust() * 10 / C.liquidBurnMbPerTick(), b.thrust(), 1e-9);
	}
}
