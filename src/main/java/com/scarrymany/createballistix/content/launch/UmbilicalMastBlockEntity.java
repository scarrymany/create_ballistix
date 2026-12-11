package com.scarrymany.createballistix.content.launch;

import java.util.List;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.rocket.IRocketSegment;
import com.scarrymany.createballistix.content.rocket.LiquidFuelTankBlockEntity;
import com.scarrymany.createballistix.registry.CBSounds;
import com.scarrymany.createballistix.registry.CBTags;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;

import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public class UmbilicalMastBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	public static final int CAPACITY = 8000;
	/** Ticks the arm stays away before it reconnects on its own once nothing stands in front of it. */
	private static final int RECONNECT_TICKS = 100;

	private SmartFluidTankBehaviour tank;
	private boolean retracted;
	private int retractedTicks;
	private int lastTransfer;
	public final LerpedFloat arm = LerpedFloat.linear().startWithValue(0);

	public UmbilicalMastBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		tank = SmartFluidTankBehaviour.single(this, CAPACITY);
		tank.getPrimaryHandler().setValidator(stack -> stack.is(CBTags.Fluids.ROCKET_FUEL));
		behaviours.add(tank);
	}

	public IFluidHandler getFluidHandler(Direction side) {
		return side == facing() ? null : tank.getCapability();
	}

	public Direction facing() {
		return getBlockState().getValue(HorizontalDirectionalBlock.FACING);
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide) {
			arm.chase(retracted ? 1 : 0, 0.12, Chaser.EXP);
			arm.tickChaser();
			return;
		}

		if (retracted) {
			retractedTicks++;
			if (retractedTicks > RECONNECT_TICKS && !(level.getBlockState(worldPosition.relative(facing()))
				.getBlock() instanceof IRocketSegment))
				setRetracted(false);
			return;
		}

		lastTransfer = 0;
		if (!(level.getBlockEntity(worldPosition.relative(facing())) instanceof LiquidFuelTankBlockEntity target))
			return;
		IFluidHandler into = target.getColumnHandler(facing().getOpposite());
		int rate = CBConfigs.server().umbilicalRate.get();
		FluidStack offered = tank.getPrimaryHandler().drain(rate, FluidAction.SIMULATE);
		if (offered.isEmpty())
			return;
		int filled = into.fill(offered, FluidAction.EXECUTE);
		if (filled > 0) {
			tank.getPrimaryHandler().drain(filled, FluidAction.EXECUTE);
			lastTransfer = filled;
		}
	}

	public boolean isRetracted() {
		return retracted;
	}

	public void setRetracted(boolean value) {
		if (retracted == value)
			return;
		retracted = value;
		retractedTicks = 0;
		if (value && level != null)
			level.playSound(null, worldPosition, CBSounds.UMBILICAL_DETACH.get(), SoundSource.BLOCKS, 1.5f, 1);
		notifyUpdate();
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putBoolean("Retracted", retracted);
		tag.putInt("RetractedTicks", retractedTicks);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		retracted = tag.getBoolean("Retracted");
		retractedTicks = tag.getInt("RetractedTicks");
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CreateBallistix.lang().translate("gui.goggles.umbilical_mast").forGoggles(tooltip);
		FluidStack fluid = tank.getPrimaryHandler().getFluid();
		CreateBallistix.lang().translate("gui.goggles.fuel", fluid.getAmount(), CAPACITY).style(net.minecraft.ChatFormatting.GRAY)
			.forGoggles(tooltip, 1);
		CreateBallistix.lang().translate(retracted ? "gui.goggles.mast_retracted" : lastTransfer > 0
				? "gui.goggles.mast_fuelling" : "gui.goggles.mast_connected")
			.style(retracted ? net.minecraft.ChatFormatting.GOLD : net.minecraft.ChatFormatting.GREEN)
			.forGoggles(tooltip, 1);
		return true;
	}
}
