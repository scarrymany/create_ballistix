package com.scarrymany.createballistix.content.rocket;

/** What a block does in a rocket stack, used by the validator and the flight model. */
public enum SegmentRole {
	LIQUID_ENGINE(true),
	SOLID_MOTOR(true),
	TANK(false),
	SEPARATOR(false),
	FINS(false),
	/** Decoy dispenser: throws flares that can draw interceptors away. Sits where fins may sit. */
	DECOY(false),
	WARHEAD(false),
	GUIDANCE(false),
	NOSE(false);

	private final boolean propulsion;

	SegmentRole(boolean propulsion) {
		this.propulsion = propulsion;
	}

	public boolean isPropulsion() {
		return propulsion;
	}
}
