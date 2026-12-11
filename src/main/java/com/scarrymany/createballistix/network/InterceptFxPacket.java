package com.scarrymany.createballistix.network;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.client.CBClientHooks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * An interceptor's warhead going off in the air: {@link #KILL} tore a rocket apart, {@link #CRIPPLED} stopped one low
 * over the ground (it is still falling), {@link #MISS} burst on its own (missed, lost its target or ran out).
 */
public record InterceptFxPacket(Vec3 at, int kind) implements CustomPacketPayload {
	public static final int KILL = 0, CRIPPLED = 1, MISS = 2;

	public static final Type<InterceptFxPacket> TYPE = new Type<>(CreateBallistix.asResource("intercept_fx"));

	public static final StreamCodec<RegistryFriendlyByteBuf, InterceptFxPacket> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.DOUBLE, p -> p.at.x,
		ByteBufCodecs.DOUBLE, p -> p.at.y,
		ByteBufCodecs.DOUBLE, p -> p.at.z,
		ByteBufCodecs.VAR_INT, InterceptFxPacket::kind,
		(x, y, z, kind) -> new InterceptFxPacket(new Vec3(x, y, z), kind));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(InterceptFxPacket packet, IPayloadContext context) {
		CBClientHooks.intercept(packet);
	}
}
