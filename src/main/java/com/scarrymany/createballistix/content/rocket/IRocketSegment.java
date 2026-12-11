package com.scarrymany.createballistix.content.rocket;

import net.minecraft.world.level.block.state.BlockState;

/** Implemented by every block that can be part of a rocket. */
public interface IRocketSegment {
	SegmentRole getRole(BlockState state);

	/** Mass without liquid fuel (solid propellant of a cured motor counts as part of its dry mass here). */
	double getDryMass(BlockState state);
}
