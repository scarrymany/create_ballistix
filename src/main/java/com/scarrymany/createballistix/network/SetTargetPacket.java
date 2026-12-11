package com.scarrymany.createballistix.network;

import java.util.Optional;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.launch.TargetingComputerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Edits one slot of a targeting computer from its screen. An empty target clears the slot. */
public record SetTargetPacket(BlockPos pos, int slot, Optional<BlockPos> target, String name) implements CustomPacketPayload {
	public static final Type<SetTargetPacket> TYPE = new Type<>(CreateBallistix.asResource("set_target"));

	public static final StreamCodec<RegistryFriendlyByteBuf, SetTargetPacket> STREAM_CODEC = StreamCodec.composite(
		BlockPos.STREAM_CODEC, SetTargetPacket::pos,
		ByteBufCodecs.VAR_INT, SetTargetPacket::slot,
		ByteBufCodecs.optional(BlockPos.STREAM_CODEC), SetTargetPacket::target,
		ByteBufCodecs.stringUtf8(32), SetTargetPacket::name,
		SetTargetPacket::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(SetTargetPacket packet, IPayloadContext context) {
		if (!(context.player() instanceof ServerPlayer player))
			return;
		if (player.distanceToSqr(packet.pos.getCenter()) > 64 || !player.level().isLoaded(packet.pos))
			return;
		if (packet.slot < 0 || packet.slot >= TargetingComputerBlockEntity.SLOTS)
			return;
		if (player.level().getBlockEntity(packet.pos) instanceof TargetingComputerBlockEntity be)
			be.setTarget(packet.slot, packet.target.orElse(null), packet.name.isBlank() ? null : packet.name);
	}
}
