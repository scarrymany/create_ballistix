package com.scarrymany.createballistix.content.rocket;

import com.scarrymany.createballistix.registry.CBBlockEntities;
import com.scarrymany.createballistix.util.CBShapes;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Liquid fuel tank segment. Mass 2 empty + 0.001 per mB. Stacked tanks share one volume. */
public class LiquidFuelTankBlock extends RocketSegmentBlock implements IBE<LiquidFuelTankBlockEntity> {
	public LiquidFuelTankBlock(Properties properties) {
		super(properties, SegmentRole.TANK, 2, CBShapes.HULL);
	}

	@Override
	public Class<LiquidFuelTankBlockEntity> getBlockEntityClass() {
		return LiquidFuelTankBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends LiquidFuelTankBlockEntity> getBlockEntityType() {
		return CBBlockEntities.LIQUID_FUEL_TANK.get();
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
		return getBlockEntityOptional(level, pos).map(be -> {
			int amount = be.getTank().getPrimaryHandler().getFluidAmount();
			return amount == 0 ? 0 : 1 + (int) (14f * amount / LiquidFuelTankBlockEntity.CAPACITY);
		}).orElse(0);
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		IBE.onRemove(state, level, pos, newState);
	}
}
