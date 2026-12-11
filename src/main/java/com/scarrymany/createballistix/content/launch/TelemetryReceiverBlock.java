package com.scarrymany.createballistix.content.launch;

import com.scarrymany.createballistix.registry.CBBlockEntities;
import com.scarrymany.createballistix.util.CBShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Antenna linked to a Launch Controller; a Display Link source for the flight of the controller's last rocket. */
public class TelemetryReceiverBlock extends Block implements IBE<TelemetryReceiverBlockEntity>, IWrenchable {
	public TelemetryReceiverBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return CBShapes.TELEMETRY;
	}

	@Override
	protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
		IBE.onRemove(state, level, pos, newState);
	}

	@Override
	public Class<TelemetryReceiverBlockEntity> getBlockEntityClass() {
		return TelemetryReceiverBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends TelemetryReceiverBlockEntity> getBlockEntityType() {
		return CBBlockEntities.TELEMETRY_RECEIVER.get();
	}
}
