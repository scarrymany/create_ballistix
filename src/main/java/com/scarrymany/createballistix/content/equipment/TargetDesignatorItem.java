package com.scarrymany.createballistix.content.equipment;

import java.util.List;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.launch.TargetingComputerBlockEntity;
import com.scarrymany.createballistix.registry.CBDataComponents;
import com.scarrymany.createballistix.registry.CBSounds;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Hold to look through it like a spyglass; let go to mark the block under the crosshair (up to
 * {@code designatorRange} blocks). Use it on a Targeting Computer to store the mark in the selected slot.
 */
public class TargetDesignatorItem extends Item {
	public static final int MIN_AIM_TICKS = 6;

	public TargetDesignatorItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		player.playSound(SoundEvents.SPYGLASS_USE, 1, 1);
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(player.getItemInHand(hand));
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		if (!(level.getBlockEntity(context.getClickedPos()) instanceof TargetingComputerBlockEntity computer))
			return InteractionResult.PASS;
		Player player = context.getPlayer();
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		GlobalPos target = context.getItemInHand().get(CBDataComponents.DESIGNATED_TARGET.get());
		if (target == null || !target.dimension().equals(level.dimension())) {
			if (player != null)
				player.displayClientMessage(CreateBallistix.lang().translate("designator.no_mark").component()
					.withStyle(ChatFormatting.RED), true);
			return InteractionResult.FAIL;
		}
		int slot = computer.getSelected();
		computer.setTarget(slot, target.pos(), null);
		level.playSound(null, context.getClickedPos(), CBSounds.DESIGNATOR_MARK.get(), SoundSource.BLOCKS, 1, 1.4f);
		if (player != null)
			player.displayClientMessage(CreateBallistix.lang().translate("designator.stored", slot + 1).component()
				.withStyle(ChatFormatting.GREEN), true);
		return InteractionResult.CONSUME;
	}

	@Override
	public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
		entity.playSound(SoundEvents.SPYGLASS_STOP_USING, 1, 1);
		if (level.isClientSide || !(entity instanceof Player player))
			return;
		if (getUseDuration(stack, entity) - timeLeft < MIN_AIM_TICKS)
			return;
		BlockPos hit = raycast(level, player.getEyePosition(), player.getLookAngle(),
			CBConfigs.server().designatorRange.get());
		if (hit == null) {
			player.displayClientMessage(CreateBallistix.lang().translate("designator.no_hit").component()
				.withStyle(ChatFormatting.RED), true);
			return;
		}
		stack.set(CBDataComponents.DESIGNATED_TARGET.get(), GlobalPos.of(level.dimension(), hit));
		level.playSound(null, player.blockPosition(), CBSounds.DESIGNATOR_MARK.get(), SoundSource.PLAYERS, 1, 1);
		int distance = (int) Math.round(Math.sqrt(hit.distToCenterSqr(player.position())));
		player.displayClientMessage(CreateBallistix.lang()
			.translate("designator.marked", hit.getX(), hit.getY(), hit.getZ(), distance).component()
			.withStyle(ChatFormatting.GOLD), true);
	}

	/**
	 * Walks the ray in half-block steps and returns the first solid or liquid block. Stops at unloaded chunks instead of
	 * loading them, so a mark beyond view distance simply misses.
	 */
	@Nullable
	public static BlockPos raycast(Level level, Vec3 from, Vec3 dir, double range) {
		Vec3 step = dir.normalize().scale(0.5);
		Vec3 p = from;
		BlockPos last = null;
		for (int i = 0; i < range * 2; i++) {
			p = p.add(step);
			BlockPos pos = BlockPos.containing(p);
			if (pos.equals(last))
				continue;
			last = pos;
			if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos))
				return null;
			BlockState state = level.getBlockState(pos);
			if (!state.getCollisionShape(level, pos).isEmpty() || !state.getFluidState().isEmpty())
				return pos.immutable();
		}
		return null;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return 1200;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.SPYGLASS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		GlobalPos target = stack.get(CBDataComponents.DESIGNATED_TARGET.get());
		if (target == null) {
			tooltip.add(CreateBallistix.lang().translate("designator.tooltip.empty").component()
				.withStyle(ChatFormatting.GRAY));
			return;
		}
		BlockPos p = target.pos();
		tooltip.add(CreateBallistix.lang().translate("designator.tooltip.target", p.getX(), p.getY(), p.getZ())
			.component().withStyle(ChatFormatting.GOLD));
		tooltip.add(Component.literal(target.dimension().location().toString()).withStyle(ChatFormatting.DARK_GRAY));
	}
}
