package com.scarrymany.createballistix.content.launch;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.content.rocket.RocketError;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;

/** What surrounds a launch pad: guide truss, clamps, masts, flame deflector and what is above the rocket. */
public record LaunchSite(BlockPos padCenter, int railBlocks, List<BlockPos> clamps, List<BlockPos> masts,
						 @Nullable Direction deflector) {
	/** How far above the nose the column must be clear (silo hatches count as clear only while open). */
	public static final int CLEARANCE = 48;
	/** How far a controller looks for its launch pad. */
	public static final int PAD_SEARCH_RADIUS = 6;

	public BlockPos rocketBottom() {
		return padCenter.above();
	}

	public static LaunchSite scan(Level level, BlockPos padCenter, int rocketHeight) {
		BlockPos bottom = padCenter.above();
		int rails = 0;
		List<BlockPos> clamps = new ArrayList<>();
		List<BlockPos> masts = new ArrayList<>();
		for (Direction d : Direction.Plane.HORIZONTAL) {
			int height = 0;
			while (height < 64) {
				BlockState s = level.getBlockState(bottom.above(height).relative(d));
				if (!(s.getBlock() instanceof LaunchRailBlock)
					|| s.getValue(HorizontalDirectionalBlock.FACING) != d.getOpposite())
					break;
				height++;
			}
			rails = Math.max(rails, height);

			BlockState clamp = level.getBlockState(bottom.relative(d));
			if (clamp.getBlock() instanceof LaunchClampBlock)
				clamps.add(bottom.relative(d));
			for (int y = 0; y < Math.max(rocketHeight, 1); y++)
				if (level.getBlockState(bottom.above(y).relative(d)).getBlock() instanceof UmbilicalMastBlock)
					masts.add(bottom.above(y).relative(d));
		}

		Direction deflector = null;
		search:
		for (int dy = 1; dy <= 3; dy++)
			for (int dx = -1; dx <= 1; dx++)
				for (int dz = -1; dz <= 1; dz++) {
					BlockState s = level.getBlockState(padCenter.offset(dx, -dy, dz));
					if (s.getBlock() instanceof BlastDeflectorBlock) {
						deflector = s.getValue(HorizontalDirectionalBlock.FACING);
						break search;
					}
				}
		return new LaunchSite(padCenter.immutable(), rails, clamps, masts, deflector);
	}

	/** Checks that the column above the rocket's nose is clear. */
	@Nullable
	public static RocketError checkSky(Level level, BlockPos padCenter, int rocketHeight) {
		BlockPos top = padCenter.above(rocketHeight);
		int limit = Math.min(level.getMaxBuildHeight() - 1, top.getY() + CLEARANCE);
		for (BlockPos p = top.above(); p.getY() <= limit; p = p.above()) {
			BlockState s = level.getBlockState(p);
			if (s.getBlock() instanceof SiloHatchBlock) {
				if (!s.getValue(SiloHatchBlock.OPEN))
					return RocketError.HATCH_CLOSED;
				continue;
			}
			if (!s.getCollisionShape(level, p).isEmpty() || !s.getFluidState().isEmpty() && !s.getFluidState().isSource())
				return RocketError.BLOCKED;
		}
		return null;
	}

	@Nullable
	public static BlockPos findPad(Level level, BlockPos around) {
		BlockPos best = null;
		double bestDist = Double.MAX_VALUE;
		int r = PAD_SEARCH_RADIUS;
		for (BlockPos p : BlockPos.betweenClosed(around.offset(-r, -2, -r), around.offset(r, 2, r))) {
			if (!LaunchPadBlock.isCenter(level.getBlockState(p)))
				continue;
			double d = p.distSqr(around);
			if (d < bestDist) {
				bestDist = d;
				best = p.immutable();
			}
		}
		return best;
	}
}
