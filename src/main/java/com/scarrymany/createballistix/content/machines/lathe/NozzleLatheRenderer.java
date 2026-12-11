package com.scarrymany.createballistix.content.machines.lathe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.scarrymany.createballistix.registry.CBPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** Spins the spindle (without Flywheel) and draws the workpiece on it. */
public class NozzleLatheRenderer extends KineticBlockEntityRenderer<NozzleLatheBlockEntity> {
	public NozzleLatheRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected void renderSafe(NozzleLatheBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
							  int light, int overlay) {
		ItemStack item = be.displayedItem();
		if (!item.isEmpty()) {
			Direction facing = be.getBlockState().getValue(NozzleLatheBlock.HORIZONTAL_FACING);
			float angle = getAngleForBe(be, be.getBlockPos(), facing.getAxis());
			ms.pushPose();
			ms.translate(0.5, 0.5, 0.5);
			ms.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
			ms.mulPose(Axis.ZP.rotation(angle));
			ms.scale(0.45f, 0.45f, 0.45f);
			Minecraft.getInstance().getItemRenderer().renderStatic(item, ItemDisplayContext.FIXED, light, overlay, ms,
				buffer, be.getLevel(), 0);
			ms.popPose();
		}
		super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
	}

	@Override
	protected BlockState getRenderedBlockState(NozzleLatheBlockEntity be) {
		return be.getBlockState();
	}

	@Override
	protected net.createmod.catnip.render.SuperByteBuffer getRotatedModel(NozzleLatheBlockEntity be, BlockState state) {
		return CachedBuffers.partialFacing(CBPartialModels.LATHE_SPINDLE, state,
			state.getValue(NozzleLatheBlock.HORIZONTAL_FACING));
	}
}
