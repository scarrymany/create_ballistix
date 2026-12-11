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
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * One leaf of an armoured silo hatch. Leaves are usually laid out 2x2; each one is hinged on its {@code FACING} side,
 * which faces away from the neighbouring leaves, so the hatch opens like double doors. Rotation (from a shaft at the
 * hinge, or passed between touching leaves) opens it when positive and closes it when negative. Stress is only drawn
 * while the leaves move. While open the leaf has no collision, so a rocket can pass through.
 */
public class SiloHatchBlock extends KineticBlock implements IBE<SiloHatchBlockEntity>, IWrenchable {
	public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
	public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

	public SiloHatchBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(OPEN, false));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING, OPEN));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		LevelReader level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction hinge = context.getHorizontalDirection();
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (level.getBlockState(pos.relative(d)).getBlock() == this) {
				hinge = d.getOpposite();
				break;
			}
		}
		return defaultBlockState().setValue(FACING, hinge);
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(FACING).getAxis();
	}

	@Override
	public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
		return face == state.getValue(FACING);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (!state.getValue(OPEN))
			return CBShapes.HATCH;
		return switch (state.getValue(FACING)) {
			case SOUTH -> Block.box(0, 0, 13, 16, 16, 16);
			case WEST -> Block.box(0, 0, 0, 3, 16, 16);
			case EAST -> Block.box(13, 0, 0, 16, 16, 16);
			default -> Block.box(0, 0, 0, 16, 16, 3);
		};
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return state.getValue(OPEN) ? Shapes.empty() : CBShapes.HATCH;
	}

	@Override
	protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
		return state.getValue(OPEN);
	}

	@Override
	public Class<SiloHatchBlockEntity> getBlockEntityClass() {
		return SiloHatchBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SiloHatchBlockEntity> getBlockEntityType() {
		return CBBlockEntities.SILO_HATCH.get();
	}
}
