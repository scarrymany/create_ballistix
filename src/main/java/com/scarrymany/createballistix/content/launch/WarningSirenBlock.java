package com.scarrymany.createballistix.content.launch;

import com.scarrymany.createballistix.registry.CBBlockEntities;
import com.scarrymany.createballistix.util.CBShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Air-raid siren. Sounds while powered by redstone or while its linked (or touching) Launch Controller counts down.
 * A shaft from below is optional: with rotation the head spins faster and the siren is louder.
 */
public class WarningSirenBlock extends KineticBlock implements IBE<WarningSirenBlockEntity>, IWrenchable {
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public WarningSirenBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(POWERED, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(POWERED));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return defaultBlockState().setValue(POWERED, context.getLevel().hasNeighborSignal(context.getClickedPos()));
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos,
								   boolean isMoving) {
		boolean powered = level.hasNeighborSignal(pos);
		if (powered != state.getValue(POWERED))
			level.setBlock(pos, state.setValue(POWERED, powered), 2);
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
		return CBShapes.SIREN;
	}

	@Override
	public Class<WarningSirenBlockEntity> getBlockEntityClass() {
		return WarningSirenBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends WarningSirenBlockEntity> getBlockEntityType() {
		return CBBlockEntities.WARNING_SIREN.get();
	}
}
