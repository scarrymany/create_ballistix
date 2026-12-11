package com.scarrymany.createballistix.content.rocket;

/** Reasons a rocket cannot launch. Each has a lang key {@code create_ballistix.rocket.error.<id>}. */
public enum RocketError {
	NO_PAD,
	NO_ROCKET,
	TOO_SHORT,
	TOO_TALL,
	NO_PROPULSION,
	BAD_ORDER,
	NO_WARHEAD,
	MULTIPLE_WARHEADS,
	TOO_MANY_STAGES,
	EMPTY_STAGE,
	NO_FUEL,
	UNCURED_MOTOR,
	LOW_TWR,
	HATCH_CLOSED,
	NO_TARGET,
	OUT_OF_RANGE,
	TOO_CLOSE,
	BLOCKED,
	TOO_MANY_ROCKETS;

	public String key() {
		return "rocket.error." + name().toLowerCase(java.util.Locale.ROOT);
	}
}
