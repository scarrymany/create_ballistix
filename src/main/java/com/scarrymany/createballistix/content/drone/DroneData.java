package com.scarrymany.createballistix.content.drone;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.scarrymany.createballistix.content.rocket.WarheadType;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/** What a drone keeps when it is picked up: its channel, its charge and the warhead hung under it. */
public record DroneData(int channel, float battery, Optional<WarheadType> warhead) {
	public static final DroneData NEW = new DroneData(DroneChannel.DEFAULT, 1, Optional.empty());

	private static final Codec<WarheadType> WARHEAD_CODEC = StringRepresentable.fromEnum(WarheadType::values);
	private static final StreamCodec<ByteBuf, WarheadType> WARHEAD_STREAM_CODEC =
		ByteBufCodecs.idMapper(i -> WarheadType.values()[i], WarheadType::ordinal);

	public static final Codec<DroneData> CODEC = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("channel").forGetter(DroneData::channel),
		Codec.FLOAT.fieldOf("battery").forGetter(DroneData::battery),
		WARHEAD_CODEC.optionalFieldOf("warhead").forGetter(DroneData::warhead)
	).apply(i, DroneData::new));

	public static final StreamCodec<ByteBuf, DroneData> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, DroneData::channel,
		ByteBufCodecs.FLOAT, DroneData::battery,
		ByteBufCodecs.optional(WARHEAD_STREAM_CODEC), DroneData::warhead,
		DroneData::new);
}
