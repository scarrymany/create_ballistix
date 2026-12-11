package com.scarrymany.createballistix.network;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.launch.LaunchControllerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Buttons of the launch controller screen. */
public record ControllerActionPacket(BlockPos pos, Action action, int value) implements CustomPacketPayload {
	public enum Action {
		SET_COUNTDOWN, LAUNCH, ABORT
	}

	public static final Type<ControllerActionPacket> TYPE = new Type<>(CreateBallistix.asResource("controller_action"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ControllerActionPacket> STREAM_CODEC = StreamCodec.composite(
		BlockPos.STREAM_CODEC, ControllerActionPacket::pos,
		ByteBufCodecs.VAR_INT, p -> p.action.ordinal(),
		ByteBufCodecs.VAR_INT, ControllerActionPacket::value,
		(pos, action, value) -> new ControllerActionPacket(pos, Action.values()[Math.floorMod(action, Action.values().length)], value));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(ControllerActionPacket packet, IPayloadContext context) {
		if (!(context.player() instanceof ServerPlayer player))
			return;
		if (player.distanceToSqr(packet.pos.getCenter()) > 64 || !player.level().isLoaded(packet.pos))
			return;
		if (!(player.level().getBlockEntity(packet.pos) instanceof LaunchControllerBlockEntity be))
			return;
		switch (packet.action) {
			case SET_COUNTDOWN -> be.setCountdownSeconds(packet.value);
			case LAUNCH -> {
				String error = be.startCountdown(player);
				if (error != null)
					player.displayClientMessage(Component.translatable(CreateBallistix.MOD_ID + "." + error), true);
			}
			case ABORT -> be.abort();
		}
	}
}
