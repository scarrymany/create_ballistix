package com.scarrymany.createballistix.content.launch;

import com.scarrymany.createballistix.util.CBShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.InteractionResult;

/**
 * A 3x3 launch pad placed as one piece (like a bed): the clicked block becomes the centre, the eight neighbours are
 * filled in, and breaking any cell removes the whole pad. The rocket stands on the centre cell.
 */
public class LaunchPadBlock extends Block implements IWrenchable {
	public static final EnumProperty<PadPart> PART = EnumProperty.create("part", PadPart.class);

	public LaunchPadBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(PART, PadPart.CENTER));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(PART));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos center = context.getClickedPos();
		for (PadPart part : PadPart.values()) {
			if (part == PadPart.CENTER)
				continue;
			BlockPos p = center.offset(part.dx, 0, part.dz);
			if (!level.getBlockState(p).canBeReplaced(context) || !level.getWorldBorder().isWithinBounds(p))
				return null;
		}
		return defaultBlockState();
	}

	@Override
	public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
		super.setPlacedBy(level, pos, state, placer, stack);
		if (level.isClientSide)
			return;
		for (PadPart part : PadPart.values())
			if (part != PadPart.CENTER)
				level.setBlock(pos.offset(part.dx, 0, part.dz), state.setValue(PART, part), 3);
		level.blockUpdated(pos, Blocks.AIR);
	}

	@Override
	protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbour, LevelAccessor level,
									 BlockPos pos, BlockPos neighbourPos) {
		if (dir.getAxis().isHorizontal()) {
			PadPart self = state.getValue(PART);
			PadPart expected = PadPart.at(self.dx + dir.getStepX(), self.dz + dir.getStepZ());
			if (expected != null && !(neighbour.is(this) && neighbour.getValue(PART) == expected))
				return Blocks.AIR.defaultBlockState();
		}
		return super.updateShape(state, dir, neighbour, level, pos, neighbourPos);
	}


	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return InteractionResult.PASS;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return CBShapes.PAD;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}

	public static boolean isCenter(BlockState state) {
		return state.getBlock() instanceof LaunchPadBlock && state.getValue(PART) == PadPart.CENTER;
	}
}
