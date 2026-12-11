package com.scarrymany.createballistix.content.drone;

import com.scarrymany.createballistix.registry.CBBlockEntities;
import com.scarrymany.createballistix.util.CBShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Electronic warfare station. Driven by a shaft from below, it floods the drone channels around it with noise: a
 * drone inside its radius loses its pilot's link (and flies home), one near the edge sends a picture that breaks up.
 * A redstone signal switches it off.
 */
public class DroneJammerBlock extends KineticBlock implements IBE<DroneJammerBlockEntity>, IWrenchable {
	public DroneJammerBlock(Properties properties) {
		super(properties);
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return Axis.Y;
	}

	@Override
	public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
		return face == Direction.DOWN;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return CBShapes.JAMMER;
	}

	@Override
	public Class<DroneJammerBlockEntity> getBlockEntityClass() {
		return DroneJammerBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends DroneJammerBlockEntity> getBlockEntityType() {
		return CBBlockEntities.DRONE_JAMMER.get();
	}
}
