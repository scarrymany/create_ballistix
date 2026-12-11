package com.scarrymany.createballistix.client.render;

import com.scarrymany.createballistix.content.launch.RadarDishBlockEntity;
import com.scarrymany.createballistix.registry.CBPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** The dish turns with the shaft driving it (fallback when Flywheel is off). */
public class RadarDishRenderer extends KineticBlockEntityRenderer<RadarDishBlockEntity> {
	public RadarDishRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected SuperByteBuffer getRotatedModel(RadarDishBlockEntity be, BlockState state) {
		return CachedBuffers.partial(CBPartialModels.RADAR_DISH, state);
	}
}
