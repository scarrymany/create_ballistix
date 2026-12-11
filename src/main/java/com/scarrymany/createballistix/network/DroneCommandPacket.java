package com.scarrymany.createballistix.network;

import java.util.Optional;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.drone.DroneEntity;
import com.scarrymany.createballistix.content.drone.DroneLink;
import com.scarrymany.createballistix.content.drone.DroneTabletItem;

import io.netty.buffer.ByteBuf;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** A command from a Drone Tablet; {@code point} is the orbit centre or strike point for the commands that take one. */
public record DroneCommandPacket(int drone, DroneEntity.Command command, Optional<BlockPos> point)
	implements CustomPacketPayload {
	public static final Type<DroneCommandPacket> TYPE = new Type<>(CreateBallistix.asResource("drone_command"));

	private static final StreamCodec<ByteBuf, DroneEntity.Command> COMMAND_CODEC =
		ByteBufCodecs.idMapper(i -> DroneEntity.Command.values()[i], DroneEntity.Command::ordinal);

	public static final StreamCodec<RegistryFriendlyByteBuf, DroneCommandPacket> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, DroneCommandPacket::drone,
		COMMAND_CODEC, DroneCommandPacket::command,
		ByteBufCodecs.optional(BlockPos.STREAM_CODEC), DroneCommandPacket::point,
		DroneCommandPacket::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(DroneCommandPacket packet, IPayloadContext context) {
		if (!(context.player() instanceof ServerPlayer player))
			return;
		DroneEntity drone = controlled(player, packet.drone);
		if (drone == null)
			return;
		Vec3 point = packet.point.map(Vec3::atCenterOf).orElse(null);
		if (point != null && point.distanceTo(drone.position()) > DroneEntity.MAX_POINT_DISTANCE)
			return;
		drone.command(packet.command, point);
	}

	/**
	 * The drone {@code id} if {@code player} may fly it: they hold a tablet on its channel and it is within reach of
	 * the radio link.
	 */
	@Nullable
	static DroneEntity controlled(ServerPlayer player, int id) {
		if (!(player.level().getEntity(id) instanceof DroneEntity drone) || !drone.isAlive())
			return null;
		if (!DroneTabletItem.tunedTo(player, drone.getChannel()))
			return null;
		double range = CBConfigs.server().droneLinkRange.get();
		if (DroneLink.signal(player.level(), player.getEyePosition(), drone.position(), range) <= 0)
			return null;
		return drone;
	}
}
