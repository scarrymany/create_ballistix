package com.scarrymany.createballistix.content.launch;

import com.mojang.serialization.MapCodec;
import com.scarrymany.createballistix.registry.CBBlockEntities;
import com.scarrymany.createballistix.util.CBShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hold-down clamp placed beside the rocket's lowest segment, jaw facing the rocket. At ignition the clamps hold the
 * rocket for the configured time (1.5 s by default) while the engines come up to thrust, then swing open.
 */
public class LaunchClampBlock extends HorizontalDirectionalBlock implements IBE<LaunchClampBlockEntity>, IWrenchable {
	public static final MapCodec<LaunchClampBlock> CODEC = simpleCodec(LaunchClampBlock::new);

	public LaunchClampBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return CBShapes.CLAMP.get(state.getValue(FACING).getOpposite());
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public Class<LaunchClampBlockEntity> getBlockEntityClass() {
		return LaunchClampBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends LaunchClampBlockEntity> getBlockEntityType() {
		return CBBlockEntities.LAUNCH_CLAMP.get();
	}
}
