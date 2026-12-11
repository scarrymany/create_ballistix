package com.scarrymany.createballistix.content.drone;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class DroneJammerBlockEntity extends KineticBlockEntity {
	/** Every loaded jammer, on both sides; the drone link asks it how much noise reaches a drone. */
	private static final Set<DroneJammerBlockEntity> ALL = Collections.newSetFromMap(new WeakHashMap<>());

	public DroneJammerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public static List<DroneJammerBlockEntity> in(Level level) {
		List<DroneJammerBlockEntity> list = new ArrayList<>();
		synchronized (ALL) {
			for (DroneJammerBlockEntity be : ALL)
				if (!be.isRemoved() && be.level == level)
					list.add(be);
		}
		return list;
	}

	/**
	 * Radius covered at {@code rpm}: nothing below the slowest speed, a quarter of the maximum there, growing to the
	 * full radius at 256 RPM.
	 */
	public static double range(float rpm, int minRpm, int maxRange) {
		rpm = Math.abs(rpm);
		if (rpm < minRpm)
			return 0;
		float t = minRpm >= 256 ? 1 : Mth.clamp((rpm - minRpm) / (256f - minRpm), 0, 1);
		return maxRange * (0.25 + 0.75 * t);
	}

	/** Radius this jammer covers now; 0 while it is too slow or switched off by redstone. */
	public double currentRange() {
		if (level == null || level.hasNeighborSignal(worldPosition))
			return 0;
		int min = CBConfigs.serverLoaded() ? CBConfigs.server().jammerMinRpm.get() : 32;
		int max = CBConfigs.serverLoaded() ? CBConfigs.server().jammerMaxRange.get() : 64;
		return range(getSpeed(), min, max);
	}

	public Vec3 center() {
		return Vec3.atCenterOf(worldPosition).add(0, 0.5, 0);
	}

	@Override
	public void initialize() {
		super.initialize();
		synchronized (ALL) {
			ALL.add(this);
		}
	}

	@Override
	public void invalidate() {
		super.invalidate();
		synchronized (ALL) {
			ALL.remove(this);
		}
	}

	@Override
	public void tick() {
		super.tick();
		// a faint crackle of sparks on the antenna tips while it transmits
		if (level != null && level.isClientSide && currentRange() > 0 && level.random.nextInt(6) == 0) {
			Vec3 tip = center().add((level.random.nextDouble() - 0.5) * 0.6, 0.35, (level.random.nextDouble() - 0.5) * 0.6);
			level.addParticle(ParticleTypes.ELECTRIC_SPARK, tip.x, tip.y, tip.z, 0, 0, 0);
		}
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		CreateBallistix.lang().translate("gui.goggles.drone_jammer").forGoggles(tooltip);
		double range = currentRange();
		if (level != null && level.hasNeighborSignal(worldPosition))
			CreateBallistix.lang().translate("jammer.off").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
		else if (range <= 0)
			CreateBallistix.lang().translate("gui.goggles.too_slow",
					CBConfigs.serverLoaded() ? CBConfigs.server().jammerMinRpm.get() : 32)
				.style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
		else
			CreateBallistix.lang().translate("jammer.range", (int) range).style(ChatFormatting.GREEN)
				.forGoggles(tooltip, 1);
		return true;
	}
}
