package com.scarrymany.createballistix.content.drone;

import com.mojang.serialization.MapCodec;
import com.scarrymany.createballistix.client.CBClientHooks;
import com.scarrymany.createballistix.registry.CBBlockEntities;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.foundation.block.IBE;

import net.createmod.catnip.platform.CatnipServices;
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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A landing pad for one drone with a cradle for one Create package. Set a drone on it, put a package in, enter the
 * drop point on its screen and send: the drone carries the package there, lets it down on a parachute and lands back
 * here. Sneak-use with an empty hand takes the package back out. A shaft turning it from below charges a landed drone
 * faster: the more RPM, the quicker the battery fills.
 */
public class DroneDockBlock extends KineticBlock implements IBE<DroneDockBlockEntity>, IWrenchable {
	public static final MapCodec<DroneDockBlock> CODEC = simpleCodec(DroneDockBlock::new);
	/** Solid to the top of the frame, so the drone lands on the rim above the package in the cradle. */
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);

	public DroneDockBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends Block> codec() {
		return CODEC;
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
		return SHAPE;
	}

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
											  InteractionHand hand, BlockHitResult hit) {
		// the drone and the tablet do their own thing on the pad: set the drone down, retune the drone
		if (stack.getItem() instanceof DroneItem || stack.getItem() instanceof DroneTabletItem)
			return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
		if (!PackageItem.isPackage(stack))
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		if (!level.isClientSide)
			withBlockEntityDo(level, pos, be -> be.insert(player, stack));
		return ItemInteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
											   BlockHitResult hit) {
		if (player.isShiftKeyDown()) {
			if (!level.isClientSide)
				withBlockEntityDo(level, pos, be -> be.takeOut(player));
			return InteractionResult.sidedSuccess(level.isClientSide);
		}
		if (level.isClientSide)
			withBlockEntityDo(level, pos, be -> CatnipServices.PLATFORM.executeOnClientOnly(
				() -> () -> CBClientHooks.openDroneDock(be)));
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		if (!state.is(newState.getBlock()))
			withBlockEntityDo(level, pos, DroneDockBlockEntity::dropCargo);
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public Class<DroneDockBlockEntity> getBlockEntityClass() {
		return DroneDockBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends DroneDockBlockEntity> getBlockEntityType() {
		return CBBlockEntities.DRONE_DOCK.get();
	}
}
