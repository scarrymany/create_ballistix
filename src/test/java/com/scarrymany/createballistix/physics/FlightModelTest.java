package com.scarrymany.createballistix.physics;

import static com.scarrymany.createballistix.physics.Rockets.C;
import static com.scarrymany.createballistix.physics.Rockets.PAD;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Random;

import org.junit.jupiter.api.Test;

class FlightModelTest {
	private static final FlightEnvironment AIR = FlightEnvironment.air(C);

	private static FlightPlan plan(int hold) {
		return new FlightPlan(Math.toRadians(60), 0, null, 4, hold);
	}

	@Test
	void clampsHoldTheRocketThenReleaseIt() {
		FlightState s = new FlightState(PAD, Rockets.liquid(), C);
		FlightPlan p = plan(20);
		int fuel = s.burn.fuelMb();
		for (int t = 1; t < 20; t++) {
			assertEquals(0, FlightModel.tick(s, Rockets.liquid(), p, C, AIR, null, -1) & FlightModel.EVENT_LIFTOFF);
			assertEquals(PAD, s.pos);
		}
		assertEquals(fuel, s.burn.fuelMb(), "no fuel burns while the clamps hold");
		int events = FlightModel.tick(s, Rockets.liquid(), p, C, AIR, null, -1);
		assertNotEquals(0, events & FlightModel.EVENT_LIFTOFF);
		assertEquals(FlightPhase.RAIL, s.phase);
	}

	@Test
	void railKeepsTheRocketVertical() {
		FlightState s = new FlightState(PAD, Rockets.liquid(), C);
		FlightPlan p = plan(0);
		DVec railTop = PAD;
		while (true) {
			FlightModel.tick(s, Rockets.liquid(), p, C, AIR, null, -1);
			assertTrue(s.tick < 200);
			// the phase switches at the start of a tick, so the tick that ends in PITCH already turned
			if (s.phase != FlightPhase.HOLD && s.phase != FlightPhase.RAIL)
				break;
			assertEquals(0, s.pos.x(), 1e-12);
			assertEquals(0, s.pos.z(), 1e-12);
			railTop = s.pos;
		}
		assertTrue(railTop.y() - PAD.y() >= 4 - C.maxSpeed(), "left the rail too early");
	}

	@Test
	void underpoweredRocketStaysOnThePad() {
		FlightState s = new FlightState(PAD, Rockets.heavy(), C);
		for (int t = 0; t < 100; t++)
			FlightModel.tick(s, Rockets.heavy(), plan(0), C, AIR, null, -1);
		assertEquals(PAD.y(), s.pos.y(), 1e-9);
	}

	@Test
	void stagesSeparateOnceThenTheUpperStageIgnites() {
		RocketSpec r = Rockets.twoStage();
		FlightState s = new FlightState(PAD, r, C);
		FlightPlan p = plan(0);
		int separations = 0;
		int separatedAt = -1;
		int ignitionAt = -1;
		for (int t = 0; t < 2000 && s.phase != FlightPhase.BALLISTIC; t++) {
			int e = FlightModel.tick(s, r, p, C, AIR, null, -1);
			if ((e & FlightModel.EVENT_STAGE_SEPARATED) != 0) {
				separations++;
				separatedAt = s.tick;
			}
			if ((e & FlightModel.EVENT_IGNITION) != 0)
				ignitionAt = s.tick;
		}
		assertEquals(1, separations);
		assertEquals(1, s.stageIndex);
		assertEquals(separatedAt + FlightModel.COAST_TICKS, ignitionAt);
		assertEquals(FlightPhase.BALLISTIC, s.phase);
	}

	@Test
	void speedIsCapped() {
		RocketSpec r = Rockets.twoStage();
		FlightState s = new FlightState(PAD, r, C);
		for (int t = 0; t < 1500 && s.pos.y() >= PAD.y(); t++) {
			FlightModel.tick(s, r, plan(0), C, AIR, null, -1);
			assertTrue(s.vel.length() <= C.maxSpeed() + 1e-9);
		}
	}

	@Test
	void onlyRocketsWithoutFinsTumble() {
		RocketSpec finned = Rockets.liquid();
		RocketSpec bare = new RocketSpec(finned.stages(), finned.payloadMass(), true, false, false, 5);
		assertFalse(tumbles(finned));
		assertTrue(tumbles(bare));
	}

	private static boolean tumbles(RocketSpec r) {
		FlightState s = new FlightState(PAD, r, C);
		Random random = new Random(1);
		for (int t = 0; t < 600; t++)
			if ((FlightModel.tick(s, r, plan(0), C, AIR, random, 40) & FlightModel.EVENT_TUMBLE_START) != 0)
				return true;
		return false;
	}

	@Test
	void guidanceCorrectsAnAimingError() {
		RocketSpec unguided = Rockets.liquid();
		RocketSpec guided = new RocketSpec(unguided.stages(), unguided.payloadMass() + 1, true, true, true, 7);
		DVec target = new DVec(30, 64, 400);
		double missUnguided = missWithAimError(unguided, target);
		double missGuided = missWithAimError(guided, target);
		assertTrue(missUnguided > 5, "a 3 degree error should miss by more than 5 blocks, missed by " + missUnguided);
		assertTrue(missGuided < missUnguided / 3, "guided miss " + missGuided + " vs unguided " + missUnguided);
	}

	private static double missWithAimError(RocketSpec r, DVec target) {
		BallisticSolver.Solution sol = BallisticSolver.solve(r, C, PAD, target, 4);
		assertTrue(sol.ok(), sol.status().name());
		FlightPlan p = new FlightPlan(sol.pitch(), sol.azimuth() + Math.toRadians(3), target, 4, 0, sol.cutoffTicks());
		FlightState s = new FlightState(PAD, r, C);
		for (int t = 0; t < BallisticSolver.MAX_FLIGHT_TICKS; t++) {
			DVec before = s.pos;
			FlightModel.tick(s, r, p, C, AIR, null, -1);
			if (s.vel.y() < 0 && s.pos.y() <= target.y()) {
				double f = (before.y() - target.y()) / Math.max(1e-9, before.y() - s.pos.y());
				DVec impact = before.add(s.pos.sub(before).scale(f));
				return impact.sub(target).horizontalLength();
			}
		}
		return Double.MAX_VALUE;
	}
}
