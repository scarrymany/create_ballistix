package com.scarrymany.createballistix.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarrymany.createballistix.content.flight.Telemetry;
import com.scarrymany.createballistix.content.launch.TelemetryReceiverBlockEntity;
import com.scarrymany.createballistix.registry.CBPartialModels;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** A status lamp: dark with no data, blinking green while a rocket flies, steady after the flight ends. */
public class TelemetryReceiverRenderer extends SafeBlockEntityRenderer<TelemetryReceiverBlockEntity> {
	public TelemetryReceiverRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(TelemetryReceiverBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							  int light, int overlay) {
		Telemetry t = be.getTelemetry();
		if (t == null || be.getLevel() == null)
			return;
		boolean flying = t.result() == Telemetry.Result.IN_FLIGHT;
		if (flying && (be.getLevel().getGameTime() / 8) % 2 == 0)
			return;
		CachedBuffers.partial(CBPartialModels.TELEMETRY_LIGHT, be.getBlockState())
			.light(0xF000F0)
			.renderInto(ms, buffer.getBuffer(RenderType.cutoutMipped()));
	}
}
