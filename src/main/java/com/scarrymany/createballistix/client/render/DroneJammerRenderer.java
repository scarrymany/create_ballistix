package com.scarrymany.createballistix.client.render;

import com.scarrymany.createballistix.content.drone.DroneJammerBlockEntity;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.OrientedRotatingVisual;

import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.model.Models;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** The jammer's only moving part is the half shaft that comes up into its plinth from below. */
public class DroneJammerRenderer extends KineticBlockEntityRenderer<DroneJammerBlockEntity> {
	public DroneJammerRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected SuperByteBuffer getRotatedModel(DroneJammerBlockEntity be, BlockState state) {
		return CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, Direction.DOWN);
	}

	/** Flywheel counterpart: the same half shaft, turned from Create's south-facing model to point down. */
	public static OrientedRotatingVisual<DroneJammerBlockEntity> visual(VisualizationContext context,
																		DroneJammerBlockEntity be, float partialTick) {
		return new OrientedRotatingVisual<>(context, be, partialTick, Direction.SOUTH, Direction.DOWN,
			Models.partial(AllPartialModels.SHAFT_HALF));
	}
}
