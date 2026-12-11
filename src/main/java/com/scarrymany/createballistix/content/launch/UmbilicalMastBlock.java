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
 * Service mast. Takes rocket fuel from Create pipes and pushes it into the liquid fuel tank in front of it
 * ({@code FACING}), up to 250 mB per tick. The arm swings away at T-3 of a countdown.
 */
public class UmbilicalMastBlock extends HorizontalDirectionalBlock implements IBE<UmbilicalMastBlockEntity>, IWrenchable {
	public static final MapCodec<UmbilicalMastBlock> CODEC = simpleCodec(UmbilicalMastBlock::new);

	public UmbilicalMastBlock(Properties properties) {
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
		return CBShapes.MAST.get(state.getValue(FACING));
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public Class<UmbilicalMastBlockEntity> getBlockEntityClass() {
		return UmbilicalMastBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends UmbilicalMastBlockEntity> getBlockEntityType() {
		return CBBlockEntities.UMBILICAL_MAST.get();
	}
}
