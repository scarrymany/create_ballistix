package com.scarrymany.createballistix.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.scarrymany.createballistix.content.drone.DroneEntity;
import com.scarrymany.createballistix.content.drone.DroneMode;
import com.scarrymany.createballistix.content.rocket.WarheadType;
import com.scarrymany.createballistix.registry.CBBlocks;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Draws the drone from its body and rotor block models (tools/res_drone.py), tilted into its direction of travel
 * the way a quadcopter leans to fly, with the props spinning and the warhead or package hung underneath.
 */
public class DroneRenderer extends EntityRenderer<DroneEntity> {
	private static final float SCALE = 0.75f;
	/** Motor positions in model pixels; must match the arms in tools/res_drone.py. */
	private static final float ARM_NEAR = 2.5f, ARM_FAR = 13.5f, ROTOR_Y = 8f;
	private static final float MAX_TILT = 28, TILT_PER_SPEED = 30;
	private static final float WARHEAD_SCALE = 0.32f;
	/** Both attachments meet the underside of the skids at local y = 0. */
	private static final float CARGO_SCALE = 0.9f;
	private static final BlockState REFERENCE = Blocks.AIR.defaultBlockState();

	public DroneRenderer(EntityRendererProvider.Context context) {
		super(context);
		shadowRadius = 0.35f;
	}

	@Override
	public void render(DroneEntity drone, float entityYaw, float partialTicks, PoseStack ms,
					   MultiBufferSource buffer, int light) {
		float yaw = Mth.rotLerp(partialTicks, drone.yRotO, drone.getYRot());
		ms.pushPose();
		ms.mulPose(Axis.YP.rotationDegrees(-yaw));
		ms.mulPose(Axis.XP.rotationDegrees(tilt(drone, yaw, partialTicks)));
		ms.scale(SCALE, SCALE, SCALE);
		ms.translate(-0.5, 0, -0.5);

		VertexConsumer solid = buffer.getBuffer(RenderType.cutout());
		CachedBuffers.partial(CBPartialModels.DRONE_BODY, REFERENCE).light(light).renderInto(ms, solid);

		float spin = drone.rotorAngleO + Mth.wrapDegrees(drone.rotorAngle - drone.rotorAngleO) * partialTicks;
		rotor(ms, solid, light, ARM_NEAR, ARM_NEAR, spin);
		rotor(ms, solid, light, ARM_FAR, ARM_FAR, spin);
		rotor(ms, solid, light, ARM_FAR, ARM_NEAR, -spin);
		rotor(ms, solid, light, ARM_NEAR, ARM_FAR, -spin);

		WarheadType warhead = drone.getWarhead();
		if (warhead != null) {
			ms.pushPose();
			ms.translate(0.5 - WARHEAD_SCALE / 2, -WARHEAD_SCALE, 0.5 - WARHEAD_SCALE / 2);
			ms.scale(WARHEAD_SCALE, WARHEAD_SCALE, WARHEAD_SCALE);
			Minecraft.getInstance().getBlockRenderer().renderSingleBlock(warheadState(warhead), ms, buffer, light,
				OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
			ms.popPose();
		}

		ItemStack cargo = drone.getCargo();
		if (!cargo.isEmpty()) {
			ms.pushPose();
			ms.translate(0.5, -PackageItem.getHeight(cargo) * CARGO_SCALE, 0.5);
			ms.scale(CARGO_SCALE, CARGO_SCALE, CARGO_SCALE);
			CargoDropRenderer.renderPackage(cargo, drone.level(), ms, buffer, light);
			ms.popPose();
		}
		ms.popPose();
		super.render(drone, entityYaw, partialTicks, ms, buffer, light);
	}

	/** Nose-down lean in degrees: grows with speed, and follows the flight path in a dive. */
	private static float tilt(DroneEntity drone, float yaw, float partialTicks) {
		if (!drone.getMode().powered())
			return 0;
		Vec3 v = drone.getDeltaMovement();
		Vec3 forward = Vec3.directionFromRotation(0, yaw);
		float lean = (float) Mth.clamp((v.x * forward.x + v.z * forward.z) * TILT_PER_SPEED, -MAX_TILT, MAX_TILT);
		if (drone.getMode() == DroneMode.STRIKE)
			lean = Math.max(lean, drone.getViewXRot(partialTicks));
		return lean;
	}

	private static void rotor(PoseStack ms, VertexConsumer consumer, int light, float x, float z, float angle) {
		ms.pushPose();
		ms.translate(x / 16f, ROTOR_Y / 16f, z / 16f);
		ms.mulPose(Axis.YP.rotationDegrees(angle));
		ms.translate(-0.5, 0, -0.5);
		CachedBuffers.partial(CBPartialModels.DRONE_ROTOR, REFERENCE).light(light).renderInto(ms, consumer);
		ms.popPose();
	}

	private static BlockState warheadState(WarheadType type) {
		return (switch (type) {
			case HIGH_EXPLOSIVE -> CBBlocks.HE_WARHEAD;
			case INCENDIARY -> CBBlocks.INCENDIARY_WARHEAD;
			case CLUSTER -> CBBlocks.CLUSTER_WARHEAD;
			case BUNKER_BUSTER -> CBBlocks.BUNKER_BUSTER_WARHEAD;
			case MINING_CHARGE -> CBBlocks.MINING_CHARGE_WARHEAD;
		}).getDefaultState();
	}

	@Override
	public ResourceLocation getTextureLocation(DroneEntity entity) {
		return InventoryMenu.BLOCK_ATLAS;
	}
}
