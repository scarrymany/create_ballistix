package com.scarrymany.createballistix.client.render;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarrymany.createballistix.content.flight.RocketEntity;
import com.scarrymany.createballistix.content.rocket.RocketBlueprint;
import com.scarrymany.createballistix.content.rocket.SegmentRole;
import com.scarrymany.createballistix.registry.CBPartialModels;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws the rocket as its own segment blocks stacked along the heading, bottom first, with the engine glow under the
 * lowest still-attached engine while it burns.
 */
public class RocketRenderer extends EntityRenderer<RocketEntity> {
	public RocketRenderer(EntityRendererProvider.Context context) {
		super(context);
		shadowRadius = 0;
	}

	@Override
	public void render(RocketEntity rocket, float yaw, float partialTicks, PoseStack ms, MultiBufferSource buffer,
					   int light) {
		Vector3f heading = new Vector3f(rocket.prevHeading).lerp(rocket.getHeading(), partialTicks);
		if (heading.lengthSquared() < 1e-6)
			heading.set(0, 1, 0);
		heading.normalize();
		ms.pushPose();
		ms.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 1, 0), heading));
		renderStack(rocket.getBlueprint(), rocket.getStageStart(), ms, buffer, light);
		if (rocket.getThrust() > 0) {
			// the glow model fills the block just below the nozzle
			ms.translate(-0.5, -1, -0.5);
			CachedBuffers.partial(rocket.solidStage() ? CBPartialModels.MOTOR_GLOW : CBPartialModels.ENGINE_GLOW,
					rocket.getBlueprint().states.get(rocket.getStageStart()))
				.light(LightTexture.FULL_BRIGHT)
				.renderInto(ms, buffer.getBuffer(RenderType.translucent()));
		}
		ms.popPose();
		super.render(rocket, yaw, partialTicks, ms, buffer, light);
	}

	/** Renders blueprint blocks {@code from..top} upwards from the current origin, centred on the axis. */
	static void renderStack(RocketBlueprint blueprint, int from, PoseStack ms, MultiBufferSource buffer, int light) {
		BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
		for (int i = from; i < blueprint.height(); i++) {
			BlockState state = blueprint.states.get(i);
			ms.pushPose();
			ms.translate(-0.5, i - from, -0.5);
			int l = blueprint.role(i) == SegmentRole.LIQUID_ENGINE || blueprint.role(i) == SegmentRole.SOLID_MOTOR
				? Math.max(light, LightTexture.pack(10, 10)) : light;
			dispatcher.renderSingleBlock(state, ms, buffer, l, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
			ms.popPose();
		}
	}

	@Override
	public ResourceLocation getTextureLocation(RocketEntity entity) {
		return InventoryMenu.BLOCK_ATLAS;
	}
}
