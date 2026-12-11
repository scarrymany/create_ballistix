package com.scarrymany.createballistix.content.launch;

import java.util.List;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.registry.CBSounds;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class SiloHatchBlockEntity extends KineticBlockEntity {
	/** Open fraction: 0 closed, 1 open. */
	private float progress;
	private float prevProgress;
	private boolean moving;

	public SiloHatchBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void tick() {
		super.tick();
		prevProgress = progress;
		float speed = getSpeed();
		// a full swing takes two seconds at 32 RPM
		float step = speed / 32f / 40f;
		float next = Mth.clamp(progress + step, 0, 1);
		boolean nowMoving = next != progress;
		progress = next;

		if (level == null || level.isClientSide)
			return;
		if (nowMoving != moving) {
			moving = nowMoving;
			if (hasNetwork())
				getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
			if (moving)
				level.playSound(null, worldPosition, CBSounds.HATCH_MOVE.get(), SoundSource.BLOCKS, 1.5f, 1);
			sendData();
		}
		boolean open = progress >= 0.999f;
		if (open != getBlockState().getValue(SiloHatchBlock.OPEN))
			level.setBlock(worldPosition, getBlockState().setValue(SiloHatchBlock.OPEN, open), 3);
	}

	@Override
	public float calculateStressApplied() {
		float impact = super.calculateStressApplied();
		return moving ? impact : 0;
	}

	@Override
	protected boolean isNoisy() {
		return false;
	}

	public float getProgress(float partialTicks) {
		return Mth.lerp(partialTicks, prevProgress, progress);
	}

	public Direction getHinge() {
		return getBlockState().getValue(SiloHatchBlock.FACING);
	}

	@Override
	public List<BlockPos> addPropagationLocations(com.simibubi.create.content.kinetics.base.IRotate block,
												  BlockState state, List<BlockPos> neighbours) {
		List<BlockPos> list = super.addPropagationLocations(block, state, neighbours);
		for (Direction d : Direction.Plane.HORIZONTAL)
			if (d != getHinge())
				list.add(worldPosition.relative(d));
		return list;
	}

	@Override
	public float propagateRotationTo(KineticBlockEntity target, BlockState stateFrom, BlockState stateTo, BlockPos diff,
									 boolean connectedViaAxes, boolean connectedViaCogs) {
		if (target instanceof SiloHatchBlockEntity && diff.getY() == 0 && diff.distManhattan(BlockPos.ZERO) == 1)
			return 1;
		return super.propagateRotationTo(target, stateFrom, stateTo, diff, connectedViaAxes, connectedViaCogs);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		CreateBallistix.lang().translate("gui.goggles.silo_hatch").forGoggles(tooltip);
		CreateBallistix.lang().translate("gui.goggles.hatch_open", Math.round(progress * 100))
			.style(progress >= 0.999f ? ChatFormatting.GREEN : ChatFormatting.GOLD).forGoggles(tooltip, 1);
		return true;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putFloat("Progress", progress);
		tag.putBoolean("Moving", moving);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		progress = tag.getFloat("Progress");
		moving = tag.getBoolean("Moving");
		if (!clientPacket)
			prevProgress = progress;
	}
}
