package com.scarrymany.createballistix.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarrymany.createballistix.content.launch.LaunchClampBlock;
import com.scarrymany.createballistix.content.launch.LaunchClampBlockEntity;
import com.scarrymany.createballistix.registry.CBPartialModels;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** The hold-down jaw, authored gripping north (towards the rocket); releasing flips it up 70 degrees. */
public class LaunchClampRenderer extends SafeBlockEntityRenderer<LaunchClampBlockEntity> {
	public LaunchClampRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(LaunchClampBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							  int light, int overlay) {
		Direction facing = be.getBlockState().getValue(LaunchClampBlock.FACING);
		float open = be.jaw.getValue(partialTicks);
		CachedBuffers.partial(CBPartialModels.CLAMP_JAW, be.getBlockState())
			.center()
			.rotateYDegrees(AngleHelper.horizontalAngle(facing) + 180)
			.uncenter()
			.translate(0, 4 / 16f, 12 / 16f)
			.rotateXDegrees(70 * open)
			.translate(0, -4 / 16f, -12 / 16f)
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
	}
}
