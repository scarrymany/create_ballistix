package com.scarrymany.createballistix.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

/**
 * The arm pose for carrying a packed rocket over the head: both arms straight up under it.
 * <p>
 * Added to {@link HumanoidModel.ArmPose} through NeoForge's enum extension (META-INF/enumextensions.json) and
 * handed out by the packed rocket's {@code IClientItemExtensions#getArmPose}. The pose is two-handed, so the
 * holding arm is posed last and can raise the other arm with it, whichever hand the rocket is in. The item's
 * third-person display transform then lays the rocket level along the arms, nose forward, centred above the
 * head (see the packed_rocket item model).
 */
public final class OverheadCarry {
	/** About 160 degrees up from hanging: arms straight up, a little forward of vertical. */
	public static final float ARM_PITCH = -2.8f;

	public static final EnumProxy<HumanoidModel.ArmPose> OVERHEAD = new EnumProxy<>(
		HumanoidModel.ArmPose.class, true, (IArmPoseTransformer) OverheadCarry::pose);

	private OverheadCarry() {}

	private static void pose(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
		for (var part : new ModelPart[] {model.rightArm, model.leftArm}) {
			part.xRot = ARM_PITCH;
			part.yRot = 0;
			part.zRot = 0;
		}
	}

	public static HumanoidModel.ArmPose pose() {
		return OVERHEAD.getValue();
	}
}
