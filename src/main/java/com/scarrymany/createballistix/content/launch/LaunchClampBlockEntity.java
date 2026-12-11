package com.scarrymany.createballistix.content.launch;

import java.util.List;

import com.scarrymany.createballistix.registry.CBSounds;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class LaunchClampBlockEntity extends SmartBlockEntity {
	/** Ticks the jaws stay open after a release before they close again. */
	private static final int RESET_TICKS = 200;

	private boolean open;
	private int openTicks;
	public final LerpedFloat jaw = LerpedFloat.linear().startWithValue(0);

	public LaunchClampBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		if (level.isClientSide) {
			jaw.chase(open ? 1 : 0, 0.25, Chaser.EXP);
			jaw.tickChaser();
			return;
		}
		if (open && ++openTicks > RESET_TICKS)
			setOpen(false);
	}

	public void release() {
		setOpen(true);
		if (level != null)
			level.playSound(null, worldPosition, CBSounds.CLAMP_RELEASE.get(), SoundSource.BLOCKS, 2, 1);
	}

	public void engage() {
		setOpen(false);
	}

	private void setOpen(boolean value) {
		if (open == value)
			return;
		open = value;
		openTicks = 0;
		notifyUpdate();
	}

	public boolean isOpen() {
		return open;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putBoolean("Open", open);
		tag.putInt("OpenTicks", openTicks);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		open = tag.getBoolean("Open");
		openTicks = tag.getInt("OpenTicks");
	}
}
