package com.scarrymany.createballistix.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scarrymany.createballistix.content.launch.SiloHatchBlock;
import com.scarrymany.createballistix.content.launch.SiloHatchBlockEntity;
import com.scarrymany.createballistix.registry.CBPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Swings the armoured leaf about its hinge. The leaf model is authored hinged on its south edge and lying flat
 * (y 10..16); opening lifts it 90 degrees about that edge.
 */
public class SiloHatchRenderer extends KineticBlockEntityRenderer<SiloHatchBlockEntity> {
	public SiloHatchRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected void renderSafe(SiloHatchBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							  int light, int overlay) {
		Direction hinge = be.getBlockState().getValue(SiloHatchBlock.FACING);
		float open = be.getProgress(partialTicks);
		CachedBuffers.partial(CBPartialModels.HATCH_LEAF, be.getBlockState())
			.center()
			.rotateYDegrees(AngleHelper.horizontalAngle(hinge))
			.uncenter()
			.translate(0, 13 / 16f, 1)
			.rotateXDegrees(90 * open)
			.translate(0, -13 / 16f, -1)
			.light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.solid()));
		super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
	}

	@Override
	protected BlockState getRenderedBlockState(SiloHatchBlockEntity be) {
		return shaft(getRotationAxisOf(be));
	}
}
