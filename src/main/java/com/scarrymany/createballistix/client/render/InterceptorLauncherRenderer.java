package com.scarrymany.createballistix.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.scarrymany.createballistix.content.defence.InterceptorLauncherBlockEntity;
import com.scarrymany.createballistix.registry.CBPartialModels;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The turret of an Interceptor Launcher: a yoke that turns on the base and a rack that tilts in it, carrying up to
 * four interceptors in two rows of two. The rack partial is authored pointing south with its pivot at (8, 11, 8);
 * the interceptor partial is authored along +Z, centred on the block. The drive shaft meets the closed base from
 * below, like a gearbox, so no shaft is drawn.
 */
public class InterceptorLauncherRenderer extends SafeBlockEntityRenderer<InterceptorLauncherBlockEntity> {
	private static final float PIVOT = 11 / 16f;

	public InterceptorLauncherRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(InterceptorLauncherBlockEntity be, float partialTicks, PoseStack ms,
							  MultiBufferSource buffer, int light, int overlay) {
		BlockState state = be.getBlockState();
		VertexConsumer vc = buffer.getBuffer(RenderType.cutoutMipped());
		float yaw = Mth.rotLerp(partialTicks, be.prevYaw, be.yaw);
		float pitch = Mth.lerp(partialTicks, be.prevPitch, be.pitch);

		CachedBuffers.partial(CBPartialModels.LAUNCHER_TURRET, state)
			.center()
			.rotateYDegrees(yaw)
			.uncenter()
			.light(light)
			.renderInto(ms, vc);

		rack(CachedBuffers.partial(CBPartialModels.LAUNCHER_RACK, state), yaw, pitch)
			.light(light)
			.renderInto(ms, vc);

		int loaded = be.getLoaded();
		for (int slot = InterceptorLauncherBlockEntity.CAPACITY - loaded; slot < InterceptorLauncherBlockEntity.CAPACITY; slot++) {
			float x = slot % 2 == 0 ? -3 / 16f : 3 / 16f;
			float y = slot < 2 ? 1.5f / 16 : -1.5f / 16;
			rack(CachedBuffers.partial(CBPartialModels.INTERCEPTOR, state), yaw, pitch)
				.translate(x, y + PIVOT - 0.5f, 0.12f)
				.light(light)
				.renderInto(ms, vc);
		}
	}

	/** Moves a partial authored around the pivot onto the turned and tilted rack. */
	private static SuperByteBuffer rack(SuperByteBuffer b, float yaw, float pitch) {
		return b.translate(0.5f, PIVOT, 0.5f)
			.rotateYDegrees(yaw)
			.rotateXDegrees(-pitch)
			.translate(-0.5f, -PIVOT, -0.5f);
	}
}
