package com.scarrymany.createballistix.mixin.client;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.scarrymany.createballistix.client.drone.DroneFeed;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

/** The drone's thermal camera: every living thing in view is drawn with the glowing outline, white-hot. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
	private void create_ballistix$thermal(Entity entity, CallbackInfoReturnable<Boolean> cir) {
		if (DroneFeed.thermal() && entity instanceof LivingEntity && !(entity instanceof ArmorStand)
			&& entity != DroneFeed.drone())
			cir.setReturnValue(true);
	}
}
