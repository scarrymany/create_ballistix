package com.scarrymany.createballistix.content.rocket;

import java.util.ArrayList;
import java.util.List;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.registry.CBTags;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public class LiquidFuelTankBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	public static final int CAPACITY = 4000;
	/** Tanks above this many in one column are not merged (keeps the capability cheap). */
	public static final int MAX_COLUMN = 24;

	private SmartFluidTankBehaviour tank;

	public LiquidFuelTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		tank = SmartFluidTankBehaviour.single(this, CAPACITY);
		tank.getPrimaryHandler().setValidator(stack -> stack.is(CBTags.Fluids.ROCKET_FUEL));
		behaviours.add(tank);
	}

	public SmartFluidTankBehaviour getTank() {
		return tank;
	}

	public int getFuel() {
		return tank.getPrimaryHandler().getFluidAmount();
	}

	public void setFuel(FluidStack stack) {
		tank.getPrimaryHandler().setFluid(stack);
		notifyUpdate();
	}

	/** All tanks in the contiguous vertical column this tank belongs to, bottom first. */
	public List<LiquidFuelTankBlockEntity> column() {
		List<LiquidFuelTankBlockEntity> list = new ArrayList<>();
		if (level == null) {
			list.add(this);
			return list;
		}
		BlockPos bottom = worldPosition;
		for (int i = 0; i < MAX_COLUMN && level.getBlockEntity(bottom.below()) instanceof LiquidFuelTankBlockEntity; i++)
			bottom = bottom.below();
		BlockPos p = bottom;
		for (int i = 0; i < MAX_COLUMN && level.getBlockEntity(p) instanceof LiquidFuelTankBlockEntity be; i++) {
			list.add(be);
			p = p.above();
		}
		return list;
	}

	/** Capability exposed on every tank: one volume for the whole column, filled bottom-up and drained top-down. */
	public IFluidHandler getColumnHandler(Direction side) {
		return new ColumnHandler(column());
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		List<LiquidFuelTankBlockEntity> column = column();
		int total = 0;
		for (LiquidFuelTankBlockEntity be : column)
			total += be.getFuel();
		CreateBallistix.lang().translate("gui.goggles.fuel_tank").forGoggles(tooltip);
		CreateBallistix.lang().translate("gui.goggles.fuel", total, column.size() * CAPACITY)
			.style(net.minecraft.ChatFormatting.GOLD).forGoggles(tooltip, 1);
		if (column.size() > 1)
			CreateBallistix.lang().translate("gui.goggles.tank_column", column.size())
				.style(net.minecraft.ChatFormatting.GRAY).forGoggles(tooltip, 1);
		return true;
	}

	private record ColumnHandler(List<LiquidFuelTankBlockEntity> tanks) implements IFluidHandler {
		@Override
		public int getTanks() {
			return tanks.size();
		}

		@Override
		public FluidStack getFluidInTank(int i) {
			return tanks.get(i).tank.getPrimaryHandler().getFluid();
		}

		@Override
		public int getTankCapacity(int i) {
			return CAPACITY;
		}

		@Override
		public boolean isFluidValid(int i, FluidStack stack) {
			return stack.is(CBTags.Fluids.ROCKET_FUEL);
		}

		@Override
		public int fill(FluidStack resource, FluidAction action) {
			if (resource.isEmpty() || !resource.is(CBTags.Fluids.ROCKET_FUEL))
				return 0;
			FluidStack left = resource.copy();
			int filled = 0;
			for (LiquidFuelTankBlockEntity be : tanks) {
				int f = be.tank.getPrimaryHandler().fill(left, action);
				filled += f;
				left.shrink(f);
				if (left.isEmpty())
					break;
			}
			return filled;
		}

		@Override
		public FluidStack drain(FluidStack resource, FluidAction action) {
			if (resource.isEmpty())
				return FluidStack.EMPTY;
			FluidStack out = FluidStack.EMPTY;
			int want = resource.getAmount();
			for (int i = tanks.size() - 1; i >= 0 && want > 0; i--) {
				FluidStack d = tanks.get(i).tank.getPrimaryHandler().drain(resource.copyWithAmount(want), action);
				if (d.isEmpty())
					continue;
				if (out.isEmpty())
					out = d.copy();
				else
					out.grow(d.getAmount());
				want -= d.getAmount();
			}
			return out;
		}

		@Override
		public FluidStack drain(int maxDrain, FluidAction action) {
			for (int i = tanks.size() - 1; i >= 0; i--) {
				FluidStack f = tanks.get(i).tank.getPrimaryHandler().getFluid();
				if (!f.isEmpty())
					return drain(f.copyWithAmount(maxDrain), action);
			}
			return FluidStack.EMPTY;
		}
	}
}
