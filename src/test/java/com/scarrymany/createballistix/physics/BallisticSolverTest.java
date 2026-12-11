package com.scarrymany.createballistix.physics;

import static com.scarrymany.createballistix.physics.Rockets.C;
import static com.scarrymany.createballistix.physics.Rockets.PAD;
import static org.junit.jupiter.api.Assertions.*;

import java.util.stream.Stream;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.Test;

class BallisticSolverTest {
	private static final double RAIL = 4;

	static Stream<Arguments> rocketsAndFractions() {
		return Stream.of("liquid", "solid", "twoStage").flatMap(name ->
			Stream.of(0.15, 0.4, 0.7, 0.95).map(f -> Arguments.of(name, f)));
	}

	private static RocketSpec rocket(String name) {
		return switch (name) {
			case "liquid" -> Rockets.liquid();
			case "solid" -> Rockets.solid();
			default -> Rockets.twoStage();
		};
	}

	private static double maxRange(RocketSpec r) {
		return BallisticSolver.solve(r, C, PAD, PAD.add(new DVec(0, 0, 100_000)), RAIL).maxRange();
	}

	@ParameterizedTest(name = "{0} rocket at {1} of max range")
	@MethodSource("rocketsAndFractions")
	void solutionLandsOnTheTarget(String name, double fraction) {
		RocketSpec r = rocket(name);
		double max = maxRange(r);
		double distance = Math.max(BallisticSolver.MIN_DISTANCE + 8, max * fraction);
		double azimuth = Math.toRadians(37);
		DVec target = PAD.add(new DVec(Math.sin(azimuth) * distance, 0, Math.cos(azimuth) * distance));

		BallisticSolver.Solution sol = BallisticSolver.solve(r, C, PAD, target, RAIL);
		assertTrue(sol.ok(), name + " at " + distance + ": " + sol.status());
		assertEquals(azimuth, sol.azimuth(), 1e-9);
		assertTrue(sol.pitch() >= BallisticSolver.MIN_PITCH - 1e-9 && sol.pitch() <= BallisticSolver.MAX_PITCH + 1e-9);

		BallisticSolver.SimResult sim = BallisticSolver.simulate(r, C, PAD, target.y(), sol.pitch(), sol.azimuth(),
			RAIL, sol.cutoffTicks());
		double miss = sim.impact().sub(target).horizontalLength();
		assertTrue(miss < 1.0, name + " missed a " + Math.round(distance) + " block shot by " + miss);
		assertTrue(sol.apex() > PAD.y());
	}

	@Test
	void targetsAboveAndBelowThePad() {
		RocketSpec r = Rockets.liquid();
		for (double dy : new double[] {-40, 60}) {
			DVec target = PAD.add(new DVec(250, dy, 0));
			BallisticSolver.Solution sol = BallisticSolver.solve(r, C, PAD, target, RAIL);
			assertTrue(sol.ok(), "dy " + dy + ": " + sol.status());
			BallisticSolver.SimResult sim = BallisticSolver.simulate(r, C, PAD, target.y(), sol.pitch(), sol.azimuth(),
				RAIL, sol.cutoffTicks());
			assertTrue(sim.impact().sub(target).horizontalLength() < 1.0);
		}
	}

	@Test
	void stagingReachesFurther() {
		assertTrue(maxRange(Rockets.twoStage()) > maxRange(Rockets.liquid()));
		assertTrue(maxRange(Rockets.liquid()) > 100, "a standard rocket should reach a useful distance");
	}

	@Test
	void reportsWhatIsWrong() {
		RocketSpec r = Rockets.liquid();
		double max = maxRange(r);
		assertEquals(BallisticSolver.Status.OUT_OF_RANGE,
			BallisticSolver.solve(r, C, PAD, PAD.add(new DVec(max * 1.5, 0, 0)), RAIL).status());
		assertEquals(BallisticSolver.Status.TOO_CLOSE,
			BallisticSolver.solve(r, C, PAD, PAD.add(new DVec(10, 0, 0)), RAIL).status());
		assertEquals(BallisticSolver.Status.NO_THRUST,
			BallisticSolver.solve(Rockets.noEngine(), C, PAD, PAD.add(new DVec(200, 0, 0)), RAIL).status());
	}

	@Test
	void solverIsDeterministic() {
		DVec target = PAD.add(new DVec(-180, 0, 220));
		BallisticSolver.Solution a = BallisticSolver.solve(Rockets.twoStage(), C, PAD, target, RAIL);
		BallisticSolver.Solution b = BallisticSolver.solve(Rockets.twoStage(), C, PAD, target, RAIL);
		assertEquals(a, b);
	}
}
