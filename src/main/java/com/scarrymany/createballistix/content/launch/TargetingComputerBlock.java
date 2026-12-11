package com.scarrymany.createballistix.content.launch;

import com.mojang.serialization.MapCodec;
import com.scarrymany.createballistix.client.CBClientHooks;
import com.scarrymany.createballistix.registry.CBBlockEntities;
import com.scarrymany.createballistix.registry.CBItems;
import com.scarrymany.createballistix.util.CBShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Stores up to eight targets. The redstone level on the computer (0-7) picks the active one. Works next to a Launch
 * Controller or linked to one like a Display Link. Shift-right-click with a Target Designator stores its mark.
 */
public class TargetingComputerBlock extends HorizontalDirectionalBlock implements IBE<TargetingComputerBlockEntity>, IWrenchable {
	public static final MapCodec<TargetingComputerBlock> CODEC = simpleCodec(TargetingComputerBlock::new);

	public TargetingComputerBlock(Properties properties) {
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
		return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return CBShapes.CONTROLLER.get(state.getValue(FACING));
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
											  InteractionHand hand, BlockHitResult hit) {
		if (CBItems.TARGET_DESIGNATOR.isIn(stack))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // handled by the designator's useOn
		return super.useItemOn(stack, state, level, pos, player, hand, hit);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
											   BlockHitResult hit) {
		if (level.isClientSide)
			withBlockEntityDo(level, pos, be -> CatnipServices.PLATFORM.executeOnClientOnly(
				() -> () -> CBClientHooks.openTargetingComputer(be)));
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos,
								   boolean isMoving) {
		withBlockEntityDo(level, pos, TargetingComputerBlockEntity::updateSignal);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return getBlockEntityOptional(level, pos).map(TargetingComputerBlockEntity::comparatorOutput).orElse(0);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public Class<TargetingComputerBlockEntity> getBlockEntityClass() {
		return TargetingComputerBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends TargetingComputerBlockEntity> getBlockEntityType() {
		return CBBlockEntities.TARGETING_COMPUTER.get();
	}
}
