package com.scarrymany.createballistix.physics;

import java.util.List;

/** Rocket specs shared by the physics tests. Masses roughly match the segment masses used in game. */
final class Rockets {
	static final FlightConstants C = FlightConstants.defaults();
	static final DVec PAD = new DVec(0, 64, 0);

	private Rockets() {}

	/** Engine + two full tanks, fins, HE warhead, nose. */
	static RocketSpec liquid() {
		return new RocketSpec(List.of(new StageSpec(7, 8000, 1, 0, false)), 5, true, true, false, 6);
	}

	/** Two solid motors, fins, warhead, nose. */
	static RocketSpec solid() {
		return new RocketSpec(List.of(new StageSpec(4, 0, 0, 2, false)), 5, true, true, false, 5);
	}

	/** Two stages: a solid booster below a liquid upper stage. */
	static RocketSpec twoStage() {
		return new RocketSpec(List.of(new StageSpec(5, 0, 0, 2, true), new StageSpec(7, 8000, 1, 0, false)), 6, true,
			true, true, 9);
	}

	/** Far too heavy for its single engine. */
	static RocketSpec heavy() {
		return new RocketSpec(List.of(new StageSpec(40, 8000, 1, 0, false)), 20, true, true, false, 12);
	}

	static RocketSpec noEngine() {
		return new RocketSpec(List.of(new StageSpec(4, 8000, 0, 0, false)), 5, true, true, false, 4);
	}
}
