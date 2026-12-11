package com.scarrymany.createballistix.content.drone;

import java.util.List;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.client.CBClientHooks;
import com.scarrymany.createballistix.registry.CBDataComponents;

import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/**
 * Ground station for drones: tuned to one video channel, it shows whichever drone transmits strongest on it.
 * Used on a drone it moves that drone to its channel; used in the air it opens its screen.
 */
public class DroneTabletItem extends Item {
	public DroneTabletItem(Properties properties) {
		super(properties);
	}

	public static int getChannel(ItemStack stack) {
		return DroneChannel.clamp(stack.getOrDefault(CBDataComponents.TABLET_CHANNEL.get(), DroneChannel.DEFAULT));
	}

	/** Whether {@code player} holds a tablet tuned to {@code channel} in either hand. */
	public static boolean tunedTo(Player player, int channel) {
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack stack = player.getItemInHand(hand);
			if (stack.getItem() instanceof DroneTabletItem && getChannel(stack) == channel)
				return true;
		}
		return false;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (level.isClientSide)
			CatnipServices.PLATFORM.executeOnClientOnly(() -> () -> CBClientHooks.openDroneTablet(hand));
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		int channel = getChannel(stack);
		tooltip.add(CreateBallistix.lang().translate("drone.tooltip.channel", DroneChannel.label(channel),
			DroneChannel.mhz(channel)).component().withStyle(ChatFormatting.GRAY));
	}
}
