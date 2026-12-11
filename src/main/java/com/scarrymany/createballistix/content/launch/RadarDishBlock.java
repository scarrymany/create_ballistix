package com.scarrymany.createballistix.content.launch;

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
 * Rotating search radar, driven by a shaft from below (at least 32 RPM). Detection range is 64 blocks plus 2 per RPM,
 * up to 512. Emits a redstone signal that grows as the nearest rocket closes in, and is a Display Link source.
 */
public class RadarDishBlock extends KineticBlock implements IBE<RadarDishBlockEntity>, IWrenchable {
	public RadarDishBlock(Properties properties) {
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
		return CBShapes.RADAR;
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return level.getBlockEntity(pos) instanceof RadarDishBlockEntity be ? be.getSignal() : 0;
	}

	@Override
	public Class<RadarDishBlockEntity> getBlockEntityClass() {
		return RadarDishBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends RadarDishBlockEntity> getBlockEntityType() {
		return CBBlockEntities.RADAR_DISH.get();
	}
}
