package com.scarrymany.createballistix.content.machines.caster;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarrymany.createballistix.registry.CBPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the lowering nozzle; the shaft is drawn by Flywheel (or by the superclass without it). */
public class PropellantCasterRenderer extends KineticBlockEntityRenderer<PropellantCasterBlockEntity> {
	public PropellantCasterRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected void renderSafe(PropellantCasterBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							  int light, int overlay) {
		float offset = be.getNozzleOffset(partialTicks) * 13 / 16f;
		CachedBuffers.partialFacing(CBPartialModels.CASTER_NOZZLE, be.getBlockState(),
				be.getBlockState().getValue(PropellantCasterBlock.HORIZONTAL_FACING))
			.translate(0, -offset, 0)
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
		super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
	}

	@Override
	protected BlockState getRenderedBlockState(PropellantCasterBlockEntity be) {
		return shaft(getRotationAxisOf(be));
	}
}
