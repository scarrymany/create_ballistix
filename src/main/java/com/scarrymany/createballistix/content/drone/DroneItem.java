package com.scarrymany.createballistix.content.drone;

import java.util.List;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.registry.CBDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A drone in item form; used on a block it is set down there, keeping its channel, charge and warhead. */
public class DroneItem extends Item {
	public DroneItem(Properties properties) {
		super(properties);
	}

	public static DroneData getData(ItemStack stack) {
		return stack.getOrDefault(CBDataComponents.DRONE.get(), DroneData.NEW);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
		Vec3 at = Vec3.atBottomCenterOf(pos);
		if (!level.noCollision(new AABB(at, at).inflate(0.45, 0, 0.45).expandTowards(0, 0.4, 0)))
			return InteractionResult.FAIL;
		if (!(level instanceof ServerLevel server))
			return InteractionResult.SUCCESS;
		ItemStack stack = context.getItemInHand();
		Player player = context.getPlayer();
		DroneEntity.place(server, at, player == null ? 0 : player.getYRot(), getData(stack));
		stack.consume(1, player);
		return InteractionResult.CONSUME;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		DroneData data = getData(stack);
		tooltip.add(CreateBallistix.lang().translate("drone.tooltip.channel", DroneChannel.label(data.channel()),
			DroneChannel.mhz(data.channel())).component().withStyle(ChatFormatting.GRAY));
		tooltip.add(CreateBallistix.lang().translate("drone.tooltip.battery", Math.round(data.battery() * 100))
			.component().withStyle(ChatFormatting.GRAY));
		data.warhead().ifPresent(w -> tooltip.add(CreateBallistix.lang().translate("drone.tooltip.warhead")
			.add(Component.translatable("block.create_ballistix." + w.getSerializedName() + "_warhead"))
			.component().withStyle(ChatFormatting.GOLD)));
	}
}
