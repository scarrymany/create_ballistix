package com.scarrymany.createballistix.content.rocket;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Plain rocket segment: nose cone, guidance module, fin section, stage separator, liquid engine. */
public class RocketSegmentBlock extends Block implements IRocketSegment, IWrenchable {
	private final SegmentRole role;
	private final double mass;
	private final VoxelShape shape;

	public RocketSegmentBlock(Properties properties, SegmentRole role, double mass, VoxelShape shape) {
		super(properties);
		this.role = role;
		this.mass = mass;
		this.shape = shape;
	}

	@Override
	public SegmentRole getRole(BlockState state) {
		return role;
	}

	@Override
	public double getDryMass(BlockState state) {
		return mass;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
