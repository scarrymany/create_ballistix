package com.scarrymany.createballistix.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarrymany.createballistix.content.launch.UmbilicalMastBlock;
import com.scarrymany.createballistix.content.launch.UmbilicalMastBlockEntity;
import com.scarrymany.createballistix.registry.CBPartialModels;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** The fuel arm, authored reaching south at y 12; retracting swings it up 80 degrees. */
public class UmbilicalMastRenderer extends SafeBlockEntityRenderer<UmbilicalMastBlockEntity> {
	public UmbilicalMastRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(UmbilicalMastBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							  int light, int overlay) {
		Direction facing = be.getBlockState().getValue(UmbilicalMastBlock.FACING);
		float retract = be.arm.getValue(partialTicks);
		CachedBuffers.partial(CBPartialModels.MAST_ARM, be.getBlockState())
			.center()
			.rotateYDegrees(AngleHelper.horizontalAngle(facing))
			.uncenter()
			.translate(0.5, 12 / 16f, 0.5)
			.rotateXDegrees(-80 * retract)
			.translate(-0.5, -12 / 16f, -0.5)
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
	}
}
