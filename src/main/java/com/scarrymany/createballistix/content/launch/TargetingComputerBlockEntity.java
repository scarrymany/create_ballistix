package com.scarrymany.createballistix.content.launch;

import java.util.List;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.CreateBallistix;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class TargetingComputerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	public static final int SLOTS = 8;

	private final BlockPos[] targets = new BlockPos[SLOTS];
	private final String[] names = new String[SLOTS];
	private final ControllerLink link = new ControllerLink();
	private int selected;
	/** Last redstone level seen; a computer's {@link #select} holds until this changes. */
	private int lastSignal = -1;

	public TargetingComputerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		setLazyTickRate(20);
	}

	@Override
	public void initialize() {
		super.initialize();
		updateSignal();
	}

	@Override
	public void lazyTick() {
		super.lazyTick();
		if (level == null || level.isClientSide)
			return;
		LaunchControllerBlockEntity controller = link.resolve(level, worldPosition);
		if (controller != null)
			controller.attachComputer(worldPosition);
	}

	public void updateSignal() {
		if (level == null || level.isClientSide)
			return;
		int signal = level.getBestNeighborSignal(worldPosition);
		if (signal == lastSignal)
			return;
		lastSignal = signal;
		int next = Mth.clamp(signal, 0, SLOTS - 1);
		if (next != selected) {
			selected = next;
			notifyUpdate();
		}
	}

	/** Picks a slot directly (CC: Tweaked). Holds until the redstone level changes. */
	public void select(int slot) {
		if (slot < 0 || slot >= SLOTS || slot == selected)
			return;
		selected = slot;
		notifyUpdate();
		if (level != null)
			level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
	}

	public int getSelected() {
		return selected;
	}

	@Nullable
	public BlockPos getTarget(int slot) {
		return slot < 0 || slot >= SLOTS ? null : targets[slot];
	}

	@Nullable
	public BlockPos getActiveTarget() {
		return targets[selected];
	}

	public String getName(int slot) {
		return names[slot] == null ? "" : names[slot];
	}

	public void setTarget(int slot, @Nullable BlockPos target, @Nullable String name) {
		if (slot < 0 || slot >= SLOTS)
			return;
		targets[slot] = target == null ? null : target.immutable();
		if (name != null)
			names[slot] = name.length() > 32 ? name.substring(0, 32) : name;
		notifyUpdate();
		if (level != null)
			level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
	}

	public int comparatorOutput() {
		return targets[selected] == null ? 0 : selected + 1;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CreateBallistix.lang().translate("gui.goggles.targeting_computer").forGoggles(tooltip);
		BlockPos t = getActiveTarget();
		CreateBallistix.lang().translate("gui.goggles.active_target", selected + 1).style(ChatFormatting.GRAY)
			.forGoggles(tooltip, 1);
		if (t == null)
			CreateBallistix.lang().translate("gui.goggles.no_target").style(ChatFormatting.RED).forGoggles(tooltip, 1);
		else
			CreateBallistix.lang().text(t.getX() + " / " + t.getY() + " / " + t.getZ()).style(ChatFormatting.AQUA)
				.forGoggles(tooltip, 1);
		return true;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		link.write(tag);
		tag.putInt("Selected", selected);
		tag.putInt("LastSignal", lastSignal);
		for (int i = 0; i < SLOTS; i++) {
			if (targets[i] != null)
				tag.put("Target" + i, NbtUtils.writeBlockPos(targets[i]));
			if (names[i] != null && !names[i].isEmpty())
				tag.putString("Name" + i, names[i]);
		}
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		link.read(tag);
		selected = Mth.clamp(tag.getInt("Selected"), 0, SLOTS - 1);
		lastSignal = tag.contains("LastSignal") ? tag.getInt("LastSignal") : -1;
		for (int i = 0; i < SLOTS; i++) {
			targets[i] = NbtUtils.readBlockPos(tag, "Target" + i).orElse(null);
			names[i] = tag.contains("Name" + i) ? tag.getString("Name" + i) : null;
		}
	}
}
