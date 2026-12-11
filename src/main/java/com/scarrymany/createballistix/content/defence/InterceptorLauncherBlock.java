package com.scarrymany.createballistix.content.defence;

import com.scarrymany.createballistix.registry.CBBlockEntities;
import com.scarrymany.createballistix.registry.CBItems;
import com.scarrymany.createballistix.util.CBShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A turret with a rail rack for four interceptors, turned by a shaft from below. An Air Defence Console nearby picks
 * its targets; the faster the shaft, the faster the turret slews onto them. Loaded by hand or from a funnel or chute.
 * A redstone signal puts it on safe.
 */
public class InterceptorLauncherBlock extends KineticBlock implements IBE<InterceptorLauncherBlockEntity>, IWrenchable {
	public InterceptorLauncherBlock(Properties properties) {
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
		return CBShapes.LAUNCHER;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
											  InteractionHand hand, BlockHitResult hit) {
		if (!CBItems.INTERCEPTOR.isIn(stack))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		InterceptorLauncherBlockEntity be = getBlockEntity(level, pos);
		if (be == null || be.getLoaded() >= InterceptorLauncherBlockEntity.CAPACITY)
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (!level.isClientSide) {
			be.load(1);
			if (!player.isCreative())
				stack.shrink(1);
			level.playSound(null, pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.6f, 1.4f);
		}
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	/** Shift-right-click with an empty hand takes one interceptor back out. */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
											   BlockHitResult hit) {
		if (!player.isShiftKeyDown())
			return InteractionResult.PASS;
		InterceptorLauncherBlockEntity be = getBlockEntity(level, pos);
		if (be == null || be.getLoaded() == 0)
			return InteractionResult.PASS;
		if (!level.isClientSide) {
			be.load(-1);
			player.getInventory().placeItemBackInInventory(CBItems.INTERCEPTOR.asStack());
			level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.6f, 1.4f);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos,
								   boolean isMoving) {
		withBlockEntityDo(level, pos, InterceptorLauncherBlockEntity::updateSafe);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	/** Comparators read how many interceptors are loaded (0-4 gives 0, 4, 8, 12, 15). */
	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return getBlockEntityOptional(level, pos).map(be -> (int) Math.ceil(be.getLoaded() * 15f
			/ InterceptorLauncherBlockEntity.CAPACITY)).orElse(0);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()))
			withBlockEntityDo(level, pos, be -> Block.popResource(level, pos,
				CBItems.INTERCEPTOR.asStack(be.getLoaded())));
		super.onRemove(state, level, pos, newState, movedByPiston);
	}

	@Override
	public Class<InterceptorLauncherBlockEntity> getBlockEntityClass() {
		return InterceptorLauncherBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends InterceptorLauncherBlockEntity> getBlockEntityType() {
		return CBBlockEntities.INTERCEPTOR_LAUNCHER.get();
	}
}
