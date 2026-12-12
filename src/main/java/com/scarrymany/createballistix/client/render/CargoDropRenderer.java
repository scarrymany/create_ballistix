package com.scarrymany.createballistix.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.scarrymany.createballistix.content.drone.CargoDropEntity;
import com.scarrymany.createballistix.registry.CBPartialModels;
import com.simibubi.create.content.logistics.box.PackageItem;

import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The package with its red canopy (tools/res_drone.py, block/drone/parachute) on four shroud lines. The canopy unfolds
 * over the first ticks and the whole rig swings slowly under it.
 */
public class CargoDropRenderer extends EntityRenderer<CargoDropEntity> {
	/** Height of the canopy's skirt above the bottom of the package, in blocks. */
	private static final float CANOPY_Y = 2.6f;
	private static final float CANOPY_SCALE = 1.4f, PACKED_SCALE = 0.15f;
	/** Where the lines meet the skirt, as a fraction of the canopy's half-width. */
	private static final float LINE_REACH = 0.85f;
	private static final float SWAY_DEGREES = 7, SWAY_RATE = 0.07f;
	private static final float LINE_SHADE = 0.85f;
	private static final BlockState REFERENCE = Blocks.AIR.defaultBlockState();

	public CargoDropRenderer(EntityRendererProvider.Context context) {
		super(context);
		shadowRadius = 0.4f;
	}

	@Override
	public void render(CargoDropEntity crate, float entityYaw, float partialTicks, PoseStack ms,
					   MultiBufferSource buffer, int light) {
		float time = crate.tickCount + partialTicks;
		float open = crate.openness(partialTicks);
		ms.pushPose();
		ms.mulPose(Axis.YP.rotationDegrees(-crate.getYRot()));
		ms.translate(0, CANOPY_Y, 0);
		ms.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * SWAY_RATE) * SWAY_DEGREES * open));
		ms.mulPose(Axis.XP.rotationDegrees(Mth.cos(time * SWAY_RATE * 0.8f) * SWAY_DEGREES * 0.5f * open));
		ms.translate(0, -CANOPY_Y, 0);

		renderPackage(crate.getCargo(), crate.level(), ms, buffer, light);

		float scale = Mth.lerp(open, PACKED_SCALE, CANOPY_SCALE);
		float tieY = PackageItem.getHeight(crate.getCargo());
		float tieHalf = PackageItem.getWidth(crate.getCargo()) / 2;
		float skirtY = Mth.lerp(open, tieY, CANOPY_Y);
		if (open > 0)
			lines(ms, buffer.getBuffer(RenderType.lines()), scale, skirtY, tieY, tieHalf);
		ms.pushPose();
		ms.translate(0, skirtY, 0);
		ms.scale(scale, scale * Mth.lerp(open, 0.4f, 1), scale);
		ms.translate(-0.5, 0, -0.5);
		CachedBuffers.partial(CBPartialModels.PARACHUTE, REFERENCE).light(light)
			.renderInto(ms, buffer.getBuffer(RenderType.cutout()));
		ms.popPose();

		ms.popPose();
		super.render(crate, entityYaw, partialTicks, ms, buffer, light);
	}

	private static void lines(PoseStack ms, VertexConsumer consumer, float canopyScale,
							  float skirtY, float tieY, float tieHalf) {
		PoseStack.Pose pose = ms.last();
		float reach = canopyScale * LINE_REACH;
		for (int sx = -1; sx <= 1; sx += 2)
			for (int sz = -1; sz <= 1; sz += 2) {
				float x0 = sx * tieHalf, z0 = sz * tieHalf;
				float x1 = sx * reach, z1 = sz * reach;
				float dx = x1 - x0, dy = skirtY - tieY, dz = z1 - z0;
				float length = Mth.sqrt(dx * dx + dy * dy + dz * dz);
				consumer.addVertex(pose, x0, tieY, z0).setColor(LINE_SHADE, LINE_SHADE, LINE_SHADE, 1)
					.setNormal(pose, dx / length, dy / length, dz / length);
				consumer.addVertex(pose, x1, skirtY, z1).setColor(LINE_SHADE, LINE_SHADE, LINE_SHADE, 1)
					.setNormal(pose, dx / length, dy / length, dz / length);
			}
	}

	/** Draws a Create package (or any item) at its true size, standing on the current origin. */
	public static void renderPackage(ItemStack stack, Level level, PoseStack ms, MultiBufferSource buffer, int light) {
		if (stack.isEmpty())
			return;
		ms.pushPose();
		// ItemDisplayContext.NONE draws the model in block space, shifted half a block down and to the side
		ms.translate(0, 0.5, 0);
		Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light,
			OverlayTexture.NO_OVERLAY, ms, buffer, level, 0);
		ms.popPose();
	}

	@Override
	public ResourceLocation getTextureLocation(CargoDropEntity entity) {
		return InventoryMenu.BLOCK_ATLAS;
	}
}
