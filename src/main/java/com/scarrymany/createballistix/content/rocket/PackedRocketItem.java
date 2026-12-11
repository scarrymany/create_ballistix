package com.scarrymany.createballistix.content.rocket;

import java.util.ArrayList;
import java.util.List;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.launch.LaunchPadBlock;
import com.scarrymany.createballistix.registry.CBBlocks;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * A whole rocket taken off its pad in one piece. Sneak-wrenching any segment of a rocket that stands on a
 * Launch Pad packs the stack (block states and tank contents) into this item; using it on the centre of a
 * Launch Pad stands the rocket back up. It renders as the actual rocket, held like a launcher tube.
 */
public class PackedRocketItem extends Item {
	private static final String BLUEPRINT = "Blueprint", FLUIDS = "Fluids";

	public PackedRocketItem(Properties properties) {
		super(properties);
	}

	// ---- packing ----

	/** Lowest segment of the column through {@code pos}, or null if the column does not stand on a pad centre. */
	public static BlockPos padStandingBottom(Level level, BlockPos pos) {
		BlockPos p = pos;
		while (level.getBlockState(p.below()).getBlock() instanceof IRocketSegment)
			p = p.below();
		return LaunchPadBlock.isCenter(level.getBlockState(p.below())) ? p : null;
	}

	/** Removes the rocket that starts at {@code bottom} from the world and returns it as one item. */
	public static ItemStack pack(Level level, BlockPos bottom) {
		int max = CBConfigs.serverLoaded() ? CBConfigs.server().maxHeight.get() : 24;
		HolderLookup.Provider registries = level.registryAccess();
		List<BlockState> states = new ArrayList<>();
		List<Integer> amounts = new ArrayList<>();
		ListTag fluids = new ListTag();
		BlockPos p = bottom;
		for (int i = 0; i < max; i++, p = p.above()) {
			BlockState s = level.getBlockState(p);
			if (!(s.getBlock() instanceof IRocketSegment))
				break;
			FluidStack fluid = level.getBlockEntity(p) instanceof LiquidFuelTankBlockEntity tank
				? tank.getTank().getPrimaryHandler().getFluid().copy() : FluidStack.EMPTY;
			states.add(s);
			amounts.add(fluid.getAmount());
			fluids.add(fluid.isEmpty() ? new CompoundTag() : fluid.save(registries));
		}
		RocketBlueprint bp = RocketValidator.validate(
			new RocketBlueprint(states, amounts.stream().mapToInt(Integer::intValue).toArray()));

		// top down, so nothing is left hanging for a tick
		for (int i = states.size() - 1; i >= 0; i--) {
			BlockPos at = bottom.above(i);
			if (level.getBlockEntity(at) instanceof LiquidFuelTankBlockEntity tank)
				tank.setFuel(FluidStack.EMPTY);
			level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
		}

		CompoundTag tag = new CompoundTag();
		tag.put(BLUEPRINT, bp.write());
		tag.put(FLUIDS, fluids);
		ItemStack stack = new ItemStack(com.scarrymany.createballistix.registry.CBItems.PACKED_ROCKET.get());
		stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return stack;
	}

	// ---- reading ----

	public static RocketBlueprint blueprint(ItemStack stack) {
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		if (data == null)
			return null;
		CompoundTag tag = data.copyTag();
		if (!tag.contains(BLUEPRINT, Tag.TAG_COMPOUND))
			return null;
		RocketBlueprint bp = RocketBlueprint.read(tag.getCompound(BLUEPRINT), BuiltInRegistries.BLOCK.asLookup());
		return bp.height() == 0 ? null : bp;
	}

	private static List<FluidStack> fluids(ItemStack stack, HolderLookup.Provider registries, int n) {
		List<FluidStack> out = new ArrayList<>();
		CustomData data = stack.get(DataComponents.CUSTOM_DATA);
		ListTag list = data == null ? new ListTag() : data.copyTag().getList(FLUIDS, Tag.TAG_COMPOUND);
		for (int i = 0; i < n; i++)
			out.add(i < list.size() ? FluidStack.parseOptional(registries, list.getCompound(i)) : FluidStack.EMPTY);
		return out;
	}

	/** What the item shows when it carries no rocket: creative tab, recipe viewers. */
	public static RocketBlueprint sample() {
		List<BlockState> s = List.of(
			CBBlocks.LIQUID_ROCKET_ENGINE.getDefaultState(),
			CBBlocks.FIN_SECTION.getDefaultState(),
			CBBlocks.LIQUID_FUEL_TANK.getDefaultState(),
			CBBlocks.LIQUID_FUEL_TANK.getDefaultState(),
			CBBlocks.GUIDANCE_MODULE.getDefaultState(),
			CBBlocks.HE_WARHEAD.getDefaultState(),
			CBBlocks.NOSE_CONE.getDefaultState());
		return new RocketBlueprint(s, new int[s.size()]);
	}

	// ---- unpacking ----

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pad = context.getClickedPos();
		if (!LaunchPadBlock.isCenter(level.getBlockState(pad)))
			return InteractionResult.PASS;
		ItemStack stack = context.getItemInHand();
		RocketBlueprint bp = blueprint(stack);
		Player player = context.getPlayer();
		if (bp == null)
			return InteractionResult.FAIL;
		for (int i = 0; i < bp.height(); i++) {
			BlockPos at = pad.above(1 + i);
			if (!level.getBlockState(at).canBeReplaced() || level.isOutsideBuildHeight(at)) {
				if (player != null && !level.isClientSide)
					player.displayClientMessage(CreateBallistix.lang().translate("packed_rocket.no_room")
						.style(ChatFormatting.RED).component(), true);
				return InteractionResult.FAIL;
			}
		}
		if (level.isClientSide)
			return InteractionResult.SUCCESS;

		List<FluidStack> fluids = fluids(stack, level.registryAccess(), bp.height());
		for (int i = 0; i < bp.height(); i++) {
			BlockPos at = pad.above(1 + i);
			level.setBlock(at, bp.states.get(i), Block.UPDATE_ALL);
			if (!fluids.get(i).isEmpty() && level.getBlockEntity(at) instanceof LiquidFuelTankBlockEntity tank)
				tank.setFuel(fluids.get(i));
		}
		level.playSound(null, pad.above(), SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 1, 0.8f);
		if (player == null || !player.getAbilities().instabuild)
			stack.shrink(1);
		return InteractionResult.CONSUME;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		RocketBlueprint bp = blueprint(stack);
		if (bp == null) {
			tooltip.add(CreateBallistix.lang().translate("packed_rocket.empty").style(ChatFormatting.GRAY).component());
			return;
		}
		tooltip.add(CreateBallistix.lang().translate("packed_rocket.segments", bp.height(), Math.max(1, bp.stageStarts.size()))
			.style(ChatFormatting.GRAY).component());
		if (bp.warheadIndex >= 0)
			tooltip.add(CreateBallistix.lang().translate("packed_rocket.warhead")
				.add(Component.translatable(bp.states.get(bp.warheadIndex).getBlock().getDescriptionId()))
				.style(ChatFormatting.GOLD).component());
		if (bp.totalFuel() > 0)
			tooltip.add(CreateBallistix.lang().translate("packed_rocket.fuel", bp.totalFuel())
				.style(ChatFormatting.GOLD).component());
		tooltip.add(CreateBallistix.lang().translate("packed_rocket.how").style(ChatFormatting.DARK_GRAY).component());
	}
}
