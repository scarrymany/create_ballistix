package com.scarrymany.createballistix.content.defence;

import com.mojang.serialization.MapCodec;
import com.scarrymany.createballistix.client.CBClientHooks;
import com.scarrymany.createballistix.registry.CBBlockEntities;
import com.scarrymany.createballistix.util.CBShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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
 * Air Defence Console. Links to the radar dishes and interceptor launchers around it, shows what they see on a
 * scope, and sends launchers after rockets that would come down inside its zone. Right-click opens the big scope.
 * Gives a full redstone signal while a threat is tracked.
 */
public class AirDefenceConsoleBlock extends HorizontalDirectionalBlock implements IBE<AirDefenceConsoleBlockEntity>, IWrenchable {
	public static final MapCodec<AirDefenceConsoleBlock> CODEC = simpleCodec(AirDefenceConsoleBlock::new);

	public AirDefenceConsoleBlock(Properties properties) {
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
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
											   BlockHitResult hit) {
		if (level.isClientSide)
			withBlockEntityDo(level, pos, be -> CatnipServices.PLATFORM.executeOnClientOnly(
				() -> () -> CBClientHooks.openAirDefenceConsole(be)));
		return InteractionResult.sidedSuccess(level.isClientSide);
	}

	@Override
	protected boolean isSignalSource(BlockState state) {
		return true;
	}

	@Override
	protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
		return level.getBlockEntity(pos) instanceof AirDefenceConsoleBlockEntity be ? be.getSignal() : 0;
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return getBlockEntityOptional(level, pos).map(be -> Math.min(15, be.getThreats())).orElse(0);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public Class<AirDefenceConsoleBlockEntity> getBlockEntityClass() {
		return AirDefenceConsoleBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends AirDefenceConsoleBlockEntity> getBlockEntityType() {
		return CBBlockEntities.AIR_DEFENCE_CONSOLE.get();
	}
}
