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
 * The rocket is centred in the item's unit cube. In the hands it is drawn at full size, like the placed rocket:
 * carried sideways over the head in third person (with {@code OverheadCarry} raising both arms) and across the
 * top of the view in first person. In slots, frames and on the ground it is fitted into {@link #LENGTH} blocks.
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
		// full size in the hands, as the placed rocket; fitted into LENGTH blocks in slots, frames and on the ground
		float k = inHand(context) ? 1 : Math.min(1, LENGTH / n);
		ms.pushPose();
		ms.translate(0.5, 0.5, 0.5);
		// In a 16 px slot a long stack would narrow to a single texel. Keep the end panels legible.
		float width = context == ItemDisplayContext.GUI ? Math.clamp(k, 0.54f, 0.67f) : k;
		ms.scale(width, k, width);
		ms.translate(0, -n / 2f, 0);
		RocketRenderer.renderStack(bp, 0, ms, buffer, light);
		ms.popPose();
	}

	private static boolean inHand(ItemDisplayContext context) {
		return context.firstPerson() || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
			|| context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
	}
}
