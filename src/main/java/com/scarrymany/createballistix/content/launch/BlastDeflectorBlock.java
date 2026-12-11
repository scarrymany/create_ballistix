package com.scarrymany.createballistix.content.launch;

import com.scarrymany.createballistix.util.CBShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Flame trench placed under the launch pad (up to three blocks below the centre). With one present the exhaust does
 * not set the surroundings alight and the ignition smoke is thrown out along {@code FACING}.
 */
public class BlastDeflectorBlock extends HorizontalDirectionalBlock implements IWrenchable {
	public static final MapCodec<BlastDeflectorBlock> CODEC = simpleCodec(BlastDeflectorBlock::new);

	public BlastDeflectorBlock(Properties properties) {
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
		return CBShapes.DEFLECTOR.get(state.getValue(FACING));
	}
}
