package com.scarrymany.createballistix.client.render;

import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.RotatedPillarCTBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Keep Create's rotated UVs. Plating is a plain pillar with AXIS only, so its seams are
 * determined from the neighbouring material, not ConnectedPillarBlock's directional flags. */
public final class LaunchPlatingCTBehaviour extends RotatedPillarCTBehaviour {
	public LaunchPlatingCTBehaviour(CTSpriteShiftEntry side, CTSpriteShiftEntry end) {
		super(side, end);
	}

	@Override
	public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter level, BlockPos pos,
							  BlockPos otherPos, Direction face, Direction horizontal, Direction vertical) {
		return other.is(state.getBlock())
			&& state.getValue(RotatedPillarBlock.AXIS) == other.getValue(RotatedPillarBlock.AXIS)
			&& !isBeingBlocked(state, level, pos, otherPos, face);
	}
}
