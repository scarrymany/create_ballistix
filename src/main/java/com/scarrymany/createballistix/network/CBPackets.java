package com.scarrymany.createballistix.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class CBPackets {
	public static final String VERSION = "1";

	public static void register(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar r = event.registrar(VERSION);
		r.playToClient(ExplosionFxPacket.TYPE, ExplosionFxPacket.STREAM_CODEC, ExplosionFxPacket::handle);
		r.playToServer(ControllerActionPacket.TYPE, ControllerActionPacket.STREAM_CODEC, ControllerActionPacket::handle);
		r.playToServer(SetTargetPacket.TYPE, SetTargetPacket.STREAM_CODEC, SetTargetPacket::handle);
	}
}
