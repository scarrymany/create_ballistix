package com.scarrymany.createballistix.network;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.drone.DroneEntity;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Stick input from the drone camera view, sent every tick while a key is held; each axis is -1, 0 or 1. */
public record DroneInputPacket(int drone, byte forward, byte strafe, byte vertical) implements CustomPacketPayload {
	public static final Type<DroneInputPacket> TYPE = new Type<>(CreateBallistix.asResource("drone_input"));

	public static final StreamCodec<RegistryFriendlyByteBuf, DroneInputPacket> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, DroneInputPacket::drone,
		ByteBufCodecs.BYTE, DroneInputPacket::forward,
		ByteBufCodecs.BYTE, DroneInputPacket::strafe,
		ByteBufCodecs.BYTE, DroneInputPacket::vertical,
		DroneInputPacket::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(DroneInputPacket packet, IPayloadContext context) {
		if (!(context.player() instanceof ServerPlayer player))
			return;
		DroneEntity drone = DroneCommandPacket.controlled(player, packet.drone);
		if (drone != null)
			drone.input(packet.forward, packet.strafe, packet.vertical);
	}
}
