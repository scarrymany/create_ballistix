package com.scarrymany.createballistix.network;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.drone.DroneEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * A still from the drone camera, already turned into the 128 by 128 map colours by the pilot's client. The server
 * makes a locked map of it from one sheet of paper, so the photo can be kept, copied and hung in an item frame.
 */
public record DronePhotoPacket(int drone, byte[] colors) implements CustomPacketPayload {
	public static final int SIZE = 128;
	public static final Type<DronePhotoPacket> TYPE = new Type<>(CreateBallistix.asResource("drone_photo"));
	/** Shortest time between two photos from one pilot, in ticks. */
	private static final int COOLDOWN = 20;
	private static final Map<UUID, Long> LAST = new WeakHashMap<>();

	public static final StreamCodec<RegistryFriendlyByteBuf, DronePhotoPacket> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.VAR_INT, DronePhotoPacket::drone,
		ByteBufCodecs.byteArray(SIZE * SIZE), DronePhotoPacket::colors,
		DronePhotoPacket::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	public static void handle(DronePhotoPacket packet, IPayloadContext context) {
		if (!(context.player() instanceof ServerPlayer player) || packet.colors.length != SIZE * SIZE)
			return;
		DroneEntity drone = DroneCommandPacket.controlled(player, packet.drone);
		if (drone == null)
			return;
		ServerLevel level = player.serverLevel();
		long now = level.getGameTime();
		Long last = LAST.get(player.getUUID());
		if (last != null && now - last < COOLDOWN && now >= last)
			return;
		LAST.put(player.getUUID(), now);

		boolean creative = player.getAbilities().instabuild;
		int paper = findPaper(player.getInventory());
		if (!creative && paper < 0) {
			player.displayClientMessage(CreateBallistix.lang().translate("drone.photo_no_paper").component()
				.withStyle(ChatFormatting.RED), true);
			return;
		}

		MapId id = level.getFreeMapId();
		MapItemSavedData data = MapItemSavedData.createFresh(drone.getX(), drone.getZ(), (byte) 0, false, false,
			level.dimension());
		for (int i = 0; i < packet.colors.length; i++)
			data.colors[i] = valid(packet.colors[i]) ? packet.colors[i] : 0;
		level.setMapData(id, data.locked());

		ItemStack photo = new ItemStack(Items.FILLED_MAP);
		photo.set(DataComponents.MAP_ID, id);
		photo.set(DataComponents.ITEM_NAME, Component.translatable("item.create_ballistix.drone_photo"));
		photo.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(
			"X " + drone.getBlockX() + "  Y " + drone.getBlockY() + "  Z " + drone.getBlockZ())
			.withStyle(ChatFormatting.GRAY))));
		if (!creative)
			player.getInventory().getItem(paper).shrink(1);
		player.getInventory().placeItemBackInInventory(photo);
		level.playSound(null, player.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS,
			0.8f, 1.2f);
		player.displayClientMessage(CreateBallistix.lang().translate("drone.photo_taken").component()
			.withStyle(ChatFormatting.GREEN), true);
	}

	private static int findPaper(Inventory inventory) {
		for (int i = 0; i < inventory.getContainerSize(); i++)
			if (inventory.getItem(i).is(Items.PAPER))
				return i;
		return -1;
	}

	/** A packed map colour the game knows how to draw; anything else from the client is blanked. */
	private static boolean valid(byte packed) {
		int colorId = (packed & 0xFF) >> 2;
		return colorId == 0 || MapColor.byId(colorId).id == colorId;
	}
}
