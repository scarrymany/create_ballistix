package com.scarrymany.createballistix.client.render;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarrymany.createballistix.content.flight.StageDebrisEntity;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** A spent stage tumbling end over end about its middle. */
public class StageDebrisRenderer extends EntityRenderer<StageDebrisEntity> {
	public StageDebrisRenderer(EntityRendererProvider.Context context) {
		super(context);
		shadowRadius = 0;
	}

	@Override
	public void render(StageDebrisEntity debris, float yaw, float partialTicks, PoseStack ms, MultiBufferSource buffer,
					   int light) {
		int height = debris.getBlueprint().height();
		if (height == 0)
			return;
		float spin = (debris.tickCount + partialTicks) * debris.spinSpeed;
		ms.pushPose();
		ms.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), debris.axis));
		ms.translate(0, height / 2f, 0);
		ms.mulPose(new Quaternionf().rotationAxis((float) Math.toRadians(spin), debris.spinAxis));
		ms.translate(0, -height / 2f, 0);
		RocketRenderer.renderStack(debris.getBlueprint(), 0, ms, buffer, light);
		ms.popPose();
	}

	@Override
	public ResourceLocation getTextureLocation(StageDebrisEntity entity) {
		return InventoryMenu.BLOCK_ATLAS;
	}
}
