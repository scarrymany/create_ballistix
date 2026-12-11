package com.scarrymany.createballistix.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class CBPackets {
	public static final String VERSION = "5";

	public static void register(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar r = event.registrar(VERSION);
		r.playToClient(ExplosionFxPacket.TYPE, ExplosionFxPacket.STREAM_CODEC, ExplosionFxPacket::handle);
		r.playToClient(InterceptFxPacket.TYPE, InterceptFxPacket.STREAM_CODEC, InterceptFxPacket::handle);
		r.playToServer(ControllerActionPacket.TYPE, ControllerActionPacket.STREAM_CODEC, ControllerActionPacket::handle);
		r.playToServer(SetTargetPacket.TYPE, SetTargetPacket.STREAM_CODEC, SetTargetPacket::handle);
		r.playToServer(TabletChannelPacket.TYPE, TabletChannelPacket.STREAM_CODEC, TabletChannelPacket::handle);
		r.playToServer(DroneCommandPacket.TYPE, DroneCommandPacket.STREAM_CODEC, DroneCommandPacket::handle);
		r.playToServer(DroneInputPacket.TYPE, DroneInputPacket.STREAM_CODEC, DroneInputPacket::handle);
		r.playToServer(DronePhotoPacket.TYPE, DronePhotoPacket.STREAM_CODEC, DronePhotoPacket::handle);
		r.playToServer(DockLaunchPacket.TYPE, DockLaunchPacket.STREAM_CODEC, DockLaunchPacket::handle);
		r.playToServer(ConsoleSettingsPacket.TYPE, ConsoleSettingsPacket.STREAM_CODEC, ConsoleSettingsPacket::handle);
	}
}
