package com.scarrymany.createballistix.registry;

import com.scarrymany.createballistix.CreateBallistix;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.CTType;

/** Connected texture sheets. Each {@code x} needs {@code block/x.png} and {@code block/x_connected.png}. */
public final class CBSpriteShifts {
	public static final CTSpriteShiftEntry DURALUMIN_CASING = omni("duralumin_casing"),
		TUNGSTEN_CASING = omni("tungsten_casing"),
		DURALUMIN_FRAMED_GLASS = omni("duralumin_framed_glass"),
		DURALUMIN_ENCASED_COGWHEEL_SIDE = ct(AllCTTypes.VERTICAL, "duralumin_encased_cogwheel_side"),
		DURALUMIN_ENCASED_COGWHEEL_OTHERSIDE = ct(AllCTTypes.HORIZONTAL, "duralumin_encased_cogwheel_side"),
		LAUNCH_PLATING_SIDE = ct(AllCTTypes.HORIZONTAL, "launch_plating_side"),
		LAUNCH_PLATING_TOP = omni("launch_plating_top"),
		LAUNCH_RAIL = ct(AllCTTypes.VERTICAL, "launch_rail"),
		CURING_WINDOW = ct(AllCTTypes.VERTICAL, "curing_chamber_window"),
		SILO_HATCH = omni("silo_hatch_top");

	private static CTSpriteShiftEntry omni(String name) {
		return ct(AllCTTypes.OMNIDIRECTIONAL, name);
	}

	private static CTSpriteShiftEntry ct(CTType type, String name) {
		return CTSpriteShifter.getCT(type, CreateBallistix.asResource("block/" + name),
			CreateBallistix.asResource("block/" + name + "_connected"));
	}

	public static void init() {}

	private CBSpriteShifts() {}
}
