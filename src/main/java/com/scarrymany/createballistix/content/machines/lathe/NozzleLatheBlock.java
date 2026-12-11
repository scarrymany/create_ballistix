package com.scarrymany.createballistix.content.machines.lathe;

import com.scarrymany.createballistix.registry.CBBlockEntities;
import com.scarrymany.createballistix.util.CBShapes;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Nozzle Lathe: turns tungsten and duralumin into motor casings. The spindle runs along the facing axis. */
public class NozzleLatheBlock extends HorizontalKineticBlock implements IBE<NozzleLatheBlockEntity> {
	public NozzleLatheBlock(Properties properties) {
		super(properties);
	}

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return CBShapes.LATHE;
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(HORIZONTAL_FACING).getAxis();
	}

	@Override
	public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
		return face == state.getValue(HORIZONTAL_FACING).getOpposite();
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
											  InteractionHand hand, BlockHitResult hit) {
		if (stack.isEmpty())
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		return onBlockEntityUseItemOn(level, pos, be -> {
			if (level.isClientSide)
				return ItemInteractionResult.SUCCESS;
			ItemStack rest = be.insertInput(stack.copy(), false);
			if (rest.getCount() == stack.getCount())
				return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			if (!player.isCreative())
				player.setItemInHand(hand, rest);
			return ItemInteractionResult.SUCCESS;
		});
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		return onBlockEntityUse(level, pos, be -> {
			if (level.isClientSide)
				return InteractionResult.SUCCESS;
			ItemStack out = be.takeAll();
			if (out.isEmpty())
				return InteractionResult.PASS;
			player.getInventory().placeItemBackInInventory(out);
			return InteractionResult.SUCCESS;
		});
	}

	@Override
	public Class<NozzleLatheBlockEntity> getBlockEntityClass() {
		return NozzleLatheBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends NozzleLatheBlockEntity> getBlockEntityType() {
		return CBBlockEntities.NOZZLE_LATHE.get();
	}
}
