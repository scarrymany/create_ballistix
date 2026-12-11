package com.scarrymany.createballistix.content.drone;

import java.util.Locale;

import net.minecraft.util.Mth;

public enum DroneMode {
	/** On the ground, motors off, charging. */
	LANDED(false),
	/** Circles a point at a set radius and height. */
	SURVEIL(true),
	/** Cruises to the strike point, then dives into it. */
	STRIKE(true),
	/** Flies back over the take-off point and lands there. */
	RETURN(true),
	/** Descends straight down and switches the motors off. */
	LAND(true),
	/** Shot down or out of battery: falls until it hits something. */
	FALLING(false),
	/** Carries a package from a Drone Dock to a drop point, lets it down on a parachute and flies back. */
	DELIVER(true),
	/** Flown by hand from the tablet: WASD, space and sneak; hovers in place when the keys are let go. */
	MANUAL(true),
	/** Battery empty: the motors only just hold the fall, so it sinks slowly and lands wherever it is. */
	DESCENT(false);

	private final boolean powered;

	DroneMode(boolean powered) {
		this.powered = powered;
	}

	/** Whether the motors are spinning and the drone holds itself in the air. */
	public boolean powered() {
		return powered;
	}

	public String key() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static DroneMode byId(int id) {
		DroneMode[] values = values();
		return values[Mth.clamp(id, 0, values.length - 1)];
	}
}
