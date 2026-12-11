package com.scarrymany.createballistix.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.scarrymany.createballistix.content.defence.InterceptorEntity;
import com.scarrymany.createballistix.registry.CBPartialModels;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The interceptor partial (authored along +Z, centred on the block), pointed along the missile's velocity. */
public class InterceptorRenderer extends EntityRenderer<InterceptorEntity> {
	private static final BlockState REFERENCE = Blocks.AIR.defaultBlockState();

	public InterceptorRenderer(EntityRendererProvider.Context context) {
		super(context);
		shadowRadius = 0;
	}

	@Override
	public void render(InterceptorEntity missile, float yaw, float partialTicks, PoseStack ms,
					   MultiBufferSource buffer, int light) {
		Vec3 v = missile.getDeltaMovement();
		if (v.lengthSqr() < 1e-6)
			return;
		float heading = (float) Math.toDegrees(Math.atan2(v.x, v.z));
		float climb = (float) Math.toDegrees(Math.atan2(v.y, Math.sqrt(v.x * v.x + v.z * v.z)));
		ms.pushPose();
		ms.mulPose(Axis.YP.rotationDegrees(heading));
		ms.mulPose(Axis.XP.rotationDegrees(-climb));
		ms.translate(-0.5, -0.5, -0.5);
		// the motor burns the whole flight, so the missile is lit by its own flame
		CachedBuffers.partial(CBPartialModels.INTERCEPTOR, REFERENCE)
			.light(LightTexture.FULL_BRIGHT)
			.renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
		ms.popPose();
		super.render(missile, yaw, partialTicks, ms, buffer, light);
	}

	@Override
	public ResourceLocation getTextureLocation(InterceptorEntity entity) {
		return InventoryMenu.BLOCK_ATLAS;
	}
}
