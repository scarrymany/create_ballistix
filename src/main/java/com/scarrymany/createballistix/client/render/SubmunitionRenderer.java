package com.scarrymany.createballistix.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.scarrymany.createballistix.content.flight.SubmunitionEntity;
import com.scarrymany.createballistix.registry.CBBlocks;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** A bomblet: a shrunken cluster warhead, nose down, wobbling as it falls. */
public class SubmunitionRenderer extends EntityRenderer<SubmunitionEntity> {
	public SubmunitionRenderer(EntityRendererProvider.Context context) {
		super(context);
		shadowRadius = 0.15f;
	}

	@Override
	public void render(SubmunitionEntity e, float yaw, float partialTicks, PoseStack ms, MultiBufferSource buffer,
					   int light) {
		float t = e.tickCount + partialTicks;
		ms.pushPose();
		ms.translate(0, 0.2, 0);
		ms.mulPose(Axis.YP.rotationDegrees(t * 25));
		ms.mulPose(Axis.XP.rotationDegrees(180 + (float) Math.sin(t * 0.7) * 12));
		ms.scale(0.35f, 0.35f, 0.35f);
		ms.translate(-0.5, -0.5, -0.5);
		Minecraft.getInstance().getBlockRenderer().renderSingleBlock(CBBlocks.CLUSTER_WARHEAD.getDefaultState(), ms,
			buffer, light, OverlayTexture.NO_OVERLAY);
		ms.popPose();
		super.render(e, yaw, partialTicks, ms, buffer, light);
	}

	@Override
	public ResourceLocation getTextureLocation(SubmunitionEntity entity) {
		return InventoryMenu.BLOCK_ATLAS;
	}
}
