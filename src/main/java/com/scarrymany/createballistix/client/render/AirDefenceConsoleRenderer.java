package com.scarrymany.createballistix.client.render;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.scarrymany.createballistix.content.defence.AirDefenceConsoleBlock;
import com.scarrymany.createballistix.content.defence.AirDefenceConsoleBlockEntity;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import net.createmod.catnip.math.AngleHelper;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

/**
 * The little scope on the console's cabinet. The model is authored facing south with the screen on the cabinet's
 * front at z 9, centred at x 8, y 12, seven pixels across.
 */
public class AirDefenceConsoleRenderer extends SafeBlockEntityRenderer<AirDefenceConsoleBlockEntity> {
	private static final float CANVAS = 48;
	private static final float SCREEN = 7 / 16f, CX = 8 / 16f, CY = 12 / 16f, Z = 9 / 16f + 0.002f;

	public AirDefenceConsoleRenderer(BlockEntityRendererProvider.Context context) {}

	@Override
	protected void renderSafe(AirDefenceConsoleBlockEntity be, float partialTicks, PoseStack ms,
							  MultiBufferSource buffer, int light, int overlay) {
		if (be.getLevel() == null)
			return;
		Direction facing = be.getBlockState().getValue(AirDefenceConsoleBlock.FACING);
		ms.pushPose();
		ms.translate(0.5, 0, 0.5);
		ms.mulPose(com.mojang.math.Axis.YP.rotationDegrees(AngleHelper.horizontalAngle(facing)));
		ms.translate(-0.5, 0, -0.5);
		Matrix4f pose = ms.last().pose();
		VertexConsumer vc = buffer.getBuffer(RenderType.textBackground());
		float px = SCREEN / CANVAS;
		float left = CX - SCREEN / 2, top = CY + SCREEN / 2;
		int bright = LightTexture.FULL_BRIGHT;
		float[] depth = {0};
		long time = be.getLevel().getGameTime();
		float sweep = ((time % 60) + partialTicks) / 60f * Mth.TWO_PI;
		ScopePainter.paint((x0, y0, x1, y1, argb) -> {
			// later squares sit a hair in front of earlier ones so nothing z-fights
			float z = Z + depth[0];
			depth[0] += 0.00001f;
			float ax = left + x0 * px, bx = left + x1 * px;
			float ay = top - y0 * px, by = top - y1 * px;
			vc.addVertex(pose, ax, by, z).setColor(argb).setLight(bright);
			vc.addVertex(pose, bx, by, z).setColor(argb).setLight(bright);
			vc.addVertex(pose, bx, ay, z).setColor(argb).setLight(bright);
			vc.addVertex(pose, ax, ay, z).setColor(argb).setLight(bright);
		}, CANVAS, 2, be.getTracks(), be.getRange(), be.getZone(), sweep, (time / 6) % 2 == 0);
		ms.popPose();
	}
}
