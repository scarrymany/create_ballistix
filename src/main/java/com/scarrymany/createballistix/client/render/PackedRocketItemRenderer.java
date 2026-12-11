package com.scarrymany.createballistix.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarrymany.createballistix.content.rocket.PackedRocketItem;
import com.scarrymany.createballistix.content.rocket.RocketBlueprint;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws a {@link PackedRocketItem} as the real rocket it carries, built from its own segment models.
 * The rocket is centred in the item's unit cube and scaled to at most {@link #LENGTH} blocks, so one set of
 * display transforms (in the item model) fits every rocket: it lies along the arm like a launcher tube in
 * the hands and stands diagonally in the slot.
 */
public class PackedRocketItemRenderer extends BlockEntityWithoutLevelRenderer {
	public static final float LENGTH = 3;
	private static RocketBlueprint sample;

	public PackedRocketItemRenderer() {
		super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
	}

	@Override
	public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack ms, MultiBufferSource buffer,
							 int light, int overlay) {
		RocketBlueprint bp = PackedRocketItem.blueprint(stack);
		if (bp == null) {
			if (sample == null)
				sample = PackedRocketItem.sample();
			bp = sample;
		}
		int n = bp.height();
		float k = Math.min(1, LENGTH / n);
		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		ms.scale(k, k, k);
		ms.translate(0, -n / 2f, 0);
		RocketRenderer.renderStack(bp, 0, ms, buffer, light);
		ms.popPose();
	}
}
