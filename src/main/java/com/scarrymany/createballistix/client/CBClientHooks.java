package com.scarrymany.createballistix.client;

import com.scarrymany.createballistix.client.fx.ClientFx;
import com.scarrymany.createballistix.client.fx.RocketFx;
import com.scarrymany.createballistix.client.screen.LaunchControllerScreen;
import com.scarrymany.createballistix.client.screen.TargetingComputerScreen;
import com.scarrymany.createballistix.content.flight.RocketEntity;
import com.scarrymany.createballistix.content.launch.LaunchControllerBlockEntity;
import com.scarrymany.createballistix.content.launch.TargetingComputerBlockEntity;
import com.scarrymany.createballistix.network.ExplosionFxPacket;

import net.minecraft.client.Minecraft;

/** Entry points called from common code; only ever invoked on the physical client. */
public final class CBClientHooks {
	public static void openLaunchController(LaunchControllerBlockEntity be) {
		Minecraft.getInstance().setScreen(new LaunchControllerScreen(be));
	}

	public static void openTargetingComputer(TargetingComputerBlockEntity be) {
		Minecraft.getInstance().setScreen(new TargetingComputerScreen(be));
	}

	public static void rocketAppeared(RocketEntity rocket) {
		RocketFx.appeared(rocket);
	}

	public static void rocketTick(RocketEntity rocket) {
		RocketFx.tick(rocket);
	}

	public static void explosion(ExplosionFxPacket packet) {
		ClientFx.explosion(packet);
	}

	private CBClientHooks() {}
}
