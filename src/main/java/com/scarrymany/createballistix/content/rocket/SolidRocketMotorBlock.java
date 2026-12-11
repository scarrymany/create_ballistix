package com.scarrymany.createballistix.content.rocket;

import java.util.List;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.util.CBShapes;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.item.Item;

/**
 * Solid rocket motor. The same block (and item) is the empty casing straight off the Nozzle Lathe, the filled but
 * uncured motor from the Propellant Caster, and the cured motor from the Curing Chamber. The item keeps the stage in
 * the vanilla {@code block_state} component, so it stacks per stage and survives being placed and mined.
 */
public class SolidRocketMotorBlock extends RocketSegmentBlock {
	public static final EnumProperty<Fill> FILL = EnumProperty.create("fill", Fill.class);

	public SolidRocketMotorBlock(Properties properties) {
		super(properties, SegmentRole.SOLID_MOTOR, 2, CBShapes.MOTOR);
		registerDefaultState(defaultBlockState().setValue(FILL, Fill.EMPTY));
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FILL));
	}

	@Override
	public double getDryMass(BlockState state) {
		return state.getValue(FILL) == Fill.EMPTY ? 2 : 6;
	}

	public static Fill getFill(ItemStack stack) {
		BlockItemStateProperties props = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
		Fill fill = props.get(FILL);
		return fill == null ? Fill.EMPTY : fill;
	}

	public static ItemStack withFill(ItemStack stack, Fill fill) {
		ItemStack copy = stack.copy();
		if (fill == Fill.EMPTY)
			copy.remove(DataComponents.BLOCK_STATE);
		else
			copy.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(FILL, fill));
		return copy;
	}

	public static void appendFillTooltip(ItemStack stack, List<Component> tooltip) {
		Fill fill = getFill(stack);
		ChatFormatting color = switch (fill) {
			case EMPTY -> ChatFormatting.GRAY;
			case UNCURED -> ChatFormatting.GOLD;
			case CURED -> ChatFormatting.GREEN;
		};
		tooltip.add(CreateBallistix.lang().translate("motor.fill." + fill.getSerializedName()).style(color).component());
	}

	public enum Fill implements StringRepresentable {
		EMPTY,
		UNCURED,
		CURED;

		@Override
		public String getSerializedName() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** Block item that refuses to place a motor that is not cured and names the motor's stage in the tooltip. */
	public static class MotorItem extends net.minecraft.world.item.BlockItem {
		public MotorItem(Block block, Properties properties) {
			super(block, properties);
		}

		@Override
		public net.minecraft.world.InteractionResult place(net.minecraft.world.item.context.BlockPlaceContext context) {
			if (getFill(context.getItemInHand()) != Fill.CURED) {
				if (context.getPlayer() != null && !context.getLevel().isClientSide)
					context.getPlayer().displayClientMessage(CreateBallistix.lang().translate("motor.not_cured")
						.style(ChatFormatting.RED).component(), true);
				return net.minecraft.world.InteractionResult.FAIL;
			}
			return super.place(context);
		}

		@Override
		public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
			appendFillTooltip(stack, tooltip);
			super.appendHoverText(stack, context, tooltip, flag);
		}

		@Override
		public Component getName(ItemStack stack) {
			Fill fill = getFill(stack);
			if (fill == Fill.CURED)
				return super.getName(stack);
			return Component.translatable(getDescriptionId() + "." + fill.getSerializedName());
		}
	}
}
