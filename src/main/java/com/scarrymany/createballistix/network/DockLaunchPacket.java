package com.scarrymany.createballistix.network;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.drone.DroneDockBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** "Send" on a Drone Dock's screen: stores the drop point and launches the drone standing on the pad. */
public record DockLaunchPacket(BlockPos pos, int x, int z) implements CustomPacketPayload {
	public static final Type<DockLaunchPacket> TYPE = new Type<>(CreateBallistix.asResource("dock_launch"));
	private static final double MAX_REACH_SQR = 64;
	/** Inside the vanilla world border. */
	private static final int MAX_COORDINATE = 29_999_984;

	public static final StreamCodec<RegistryFriendlyByteBuf, DockLaunchPacket> STREAM_CODEC = StreamCodec.composite(
		BlockPos.STREAM_CODEC, DockLaunchPacket::pos,
		ByteBufCodecs.VAR_INT, DockLaunchPacket::x,
		ByteBufCodecs.VAR_INT, DockLaunchPacket::z,
		DockLaunchPacket::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(DockLaunchPacket packet, IPayloadContext context) {
		if (!(context.player() instanceof ServerPlayer player))
			return;
		if (player.distanceToSqr(packet.pos.getCenter()) > MAX_REACH_SQR || !player.level().isLoaded(packet.pos))
			return;
		if (Math.abs(packet.x) > MAX_COORDINATE || Math.abs(packet.z) > MAX_COORDINATE)
			return;
		if (player.level().getBlockEntity(packet.pos) instanceof DroneDockBlockEntity dock)
			dock.launch(player, packet.x, packet.z);
	}
}
