package com.scarrymany.createballistix.network;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.defence.AirDefenceConsoleBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Zone radius and the hold-fire switch of an air defence console, from its screen. */
public record ConsoleSettingsPacket(BlockPos pos, int zone, boolean armed) implements CustomPacketPayload {
	public static final Type<ConsoleSettingsPacket> TYPE = new Type<>(CreateBallistix.asResource("console_settings"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ConsoleSettingsPacket> STREAM_CODEC = StreamCodec.composite(
		BlockPos.STREAM_CODEC, ConsoleSettingsPacket::pos,
		ByteBufCodecs.VAR_INT, ConsoleSettingsPacket::zone,
		ByteBufCodecs.BOOL, ConsoleSettingsPacket::armed,
		ConsoleSettingsPacket::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(ConsoleSettingsPacket packet, IPayloadContext context) {
		if (!(context.player() instanceof ServerPlayer player))
			return;
		if (player.distanceToSqr(packet.pos.getCenter()) > 64 || !player.level().isLoaded(packet.pos))
			return;
		if (player.level().getBlockEntity(packet.pos) instanceof AirDefenceConsoleBlockEntity be)
			be.applySettings(packet.zone, packet.armed);
	}
}
