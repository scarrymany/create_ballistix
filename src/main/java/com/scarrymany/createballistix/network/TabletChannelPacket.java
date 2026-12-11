package com.scarrymany.createballistix.network;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.drone.DroneChannel;
import com.scarrymany.createballistix.content.drone.DroneTabletItem;
import com.scarrymany.createballistix.registry.CBDataComponents;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Retunes the Drone Tablet in the given hand. */
public record TabletChannelPacket(InteractionHand hand, int channel) implements CustomPacketPayload {
	public static final Type<TabletChannelPacket> TYPE = new Type<>(CreateBallistix.asResource("tablet_channel"));

	public static final StreamCodec<RegistryFriendlyByteBuf, TabletChannelPacket> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.BOOL, p -> p.hand == InteractionHand.OFF_HAND,
		ByteBufCodecs.VAR_INT, TabletChannelPacket::channel,
		(off, channel) -> new TabletChannelPacket(off ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, channel));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(TabletChannelPacket packet, IPayloadContext context) {
		ItemStack stack = context.player().getItemInHand(packet.hand);
		if (stack.getItem() instanceof DroneTabletItem)
			stack.set(CBDataComponents.TABLET_CHANNEL.get(), DroneChannel.clamp(packet.channel));
	}
}
