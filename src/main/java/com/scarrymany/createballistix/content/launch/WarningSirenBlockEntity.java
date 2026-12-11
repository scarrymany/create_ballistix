package com.scarrymany.createballistix.content.launch;

import java.util.List;

import com.scarrymany.createballistix.registry.CBSounds;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class WarningSirenBlockEntity extends KineticBlockEntity {
	/** Length of one wail of the siren sound, in ticks. */
	private static final int WAIL_TICKS = 40;

	private final ControllerLink link = new ControllerLink();
	private boolean alarm;
	private int soundTimer;
	public float headAngle, prevHeadAngle;

	public WarningSirenBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		setLazyTickRate(10);
	}

	public boolean isSounding() {
		return getBlockState().getValue(WarningSirenBlock.POWERED) || alarm;
	}

	@Override
	public void lazyTick() {
		super.lazyTick();
		if (level == null || level.isClientSide)
			return;
		LaunchControllerBlockEntity controller = link.resolve(level, worldPosition);
		boolean value = controller != null && controller.isCountingDown();
		if (value != alarm) {
			alarm = value;
			sendData();
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		boolean on = isSounding();
		float boost = Mth.clamp(Math.abs(getSpeed()) / 256f, 0, 1);
		if (level.isClientSide) {
			prevHeadAngle = headAngle;
			if (on)
				headAngle = (headAngle + 9 + 27 * boost) % 360;
			return;
		}
		if (!on) {
			soundTimer = 0;
			return;
		}
		if (soundTimer-- <= 0) {
			soundTimer = WAIL_TICKS;
			// volume 6 is heard at 96 blocks; rotation adds up to 50% more
			level.playSound(null, worldPosition, CBSounds.SIREN.get(), SoundSource.BLOCKS, 6 * (1 + boost / 2),
				0.9f + boost * 0.2f);
		}
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		link.write(tag);
		tag.putBoolean("Alarm", alarm);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		link.read(tag);
		alarm = tag.getBoolean("Alarm");
	}
}
