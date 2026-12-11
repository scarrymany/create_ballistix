package com.scarrymany.createballistix.content.launch;

import java.util.Locale;

import net.minecraft.core.BlockPos;
import net.minecraft.util.StringRepresentable;

/** The nine cells of a 3x3 launch pad; the centre cell is the anchor the rocket stands on. */
public enum PadPart implements StringRepresentable {
	NORTH_WEST(-1, -1), NORTH(0, -1), NORTH_EAST(1, -1),
	WEST(-1, 0), CENTER(0, 0), EAST(1, 0),
	SOUTH_WEST(-1, 1), SOUTH(0, 1), SOUTH_EAST(1, 1);

	public final int dx, dz;

	PadPart(int dx, int dz) {
		this.dx = dx;
		this.dz = dz;
	}

	public BlockPos center(BlockPos self) {
		return self.offset(-dx, 0, -dz);
	}

	public static PadPart at(int dx, int dz) {
		for (PadPart part : values())
			if (part.dx == dx && part.dz == dz)
				return part;
		return null;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}
}
