package com.scarrymany.createballistix.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarrymany.createballistix.content.defence.RocketDebrisEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;

import org.joml.Quaternionf;

/** A torn-off piece of a rocket: one of its segments, shrunk and tumbling, still once it lands. */
public class RocketDebrisRenderer extends EntityRenderer<RocketDebrisEntity> {
	private static final float SCALE = 0.45f;

	public RocketDebrisRenderer(EntityRendererProvider.Context context) {
		super(context);
		shadowRadius = 0.2f;
	}

	@Override
	public void render(RocketDebrisEntity debris, float yaw, float partialTicks, PoseStack ms,
					   MultiBufferSource buffer, int light) {
		BlockState piece = debris.getPiece();
		if (piece == null || piece.isAir())
			return;
		float t = debris.landed() ? debris.tickCount - debris.landedTicks() : debris.tickCount + partialTicks;
		ms.pushPose();
		ms.translate(0, SCALE / 2, 0);
		ms.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(t * debris.spinSpeed), debris.spinAxis));
		ms.scale(SCALE, SCALE, SCALE);
		ms.translate(-0.5, -0.5, -0.5);
		Minecraft.getInstance().getBlockRenderer().renderSingleBlock(piece, ms, buffer, light,
			OverlayTexture.NO_OVERLAY);
		ms.popPose();
		super.render(debris, yaw, partialTicks, ms, buffer, light);
	}

	@Override
	public ResourceLocation getTextureLocation(RocketDebrisEntity entity) {
		return InventoryMenu.BLOCK_ATLAS;
	}
}
