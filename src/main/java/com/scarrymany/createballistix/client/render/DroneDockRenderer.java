package com.scarrymany.createballistix.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarrymany.createballistix.content.drone.DroneDockBlockEntity;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** The package waiting in the dock's cradle. */
public class DroneDockRenderer extends SafeBlockEntityRenderer<DroneDockBlockEntity> {
	/** Floor of the cradle, in blocks; must match tools/res_drone.py. */
	private static final float CRADLE_FLOOR = 1 / 16f;

	public DroneDockRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(DroneDockBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							  int light, int overlay) {
		if (be.getLevel() == null || be.getCargo().isEmpty())
			return;
		ms.pushPose();
		ms.translate(0.5, CRADLE_FLOOR, 0.5);
		CargoDropRenderer.renderPackage(be.getCargo(), be.getLevel(), ms, buffer, light);
		ms.popPose();
	}
}
