package com.scarrymany.createballistix.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarrymany.createballistix.content.launch.WarningSirenBlockEntity;
import com.scarrymany.createballistix.registry.CBPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** Spinning beacon head of the siren; the drive shaft below is drawn by Flywheel or the superclass. */
public class WarningSirenRenderer extends KineticBlockEntityRenderer<WarningSirenBlockEntity> {
	public WarningSirenRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected void renderSafe(WarningSirenBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							  int light, int overlay) {
		float angle = Mth.rotLerp(partialTicks, be.prevHeadAngle, be.headAngle);
		CachedBuffers.partial(CBPartialModels.SIREN_HEAD, be.getBlockState())
			.center()
			.rotateYDegrees(angle)
			.uncenter()
			.light(be.isSounding() ? 0xF000F0 : light)
			.renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
		super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
	}

	@Override
	protected BlockState getRenderedBlockState(WarningSirenBlockEntity be) {
		return shaft(Direction.Axis.Y);
	}
}
