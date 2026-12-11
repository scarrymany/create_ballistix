package com.scarrymany.createballistix.network;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.client.CBClientHooks;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Tells nearby clients to play the flash, fireball, shock ring, camera shake and delayed sound of a detonation. */
public record ExplosionFxPacket(Vec3 at, float power, int mode, int warhead) implements CustomPacketPayload {
	public static final Type<ExplosionFxPacket> TYPE = new Type<>(CreateBallistix.asResource("explosion_fx"));

	public static final StreamCodec<RegistryFriendlyByteBuf, ExplosionFxPacket> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.DOUBLE, p -> p.at.x,
		ByteBufCodecs.DOUBLE, p -> p.at.y,
		ByteBufCodecs.DOUBLE, p -> p.at.z,
		ByteBufCodecs.FLOAT, ExplosionFxPacket::power,
		ByteBufCodecs.VAR_INT, ExplosionFxPacket::mode,
		ByteBufCodecs.VAR_INT, p -> p.warhead + 1,
		(x, y, z, power, mode, warhead) -> new ExplosionFxPacket(new Vec3(x, y, z), power, mode, warhead - 1));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(ExplosionFxPacket packet, IPayloadContext context) {
		CBClientHooks.explosion(packet);
	}
}
