package com.scarrymany.createballistix.content.defence;

import java.util.List;
import java.util.UUID;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.config.CBServerConfig;
import com.scarrymany.createballistix.content.flight.RocketEntity;
import com.scarrymany.createballistix.registry.CBItems;
import com.scarrymany.createballistix.registry.CBParticles;
import com.scarrymany.createballistix.registry.CBSounds;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Turret state of an Interceptor Launcher. The server sets a goal (yaw and elevation toward the lead point of the
 * target its console gave it); both sides slew toward the goal at a rate set by the shaft speed, so only the goal
 * and the load are synced. It fires once the rack points close enough, and only when its target is still a threat.
 */
public class InterceptorLauncherBlockEntity extends KineticBlockEntity {
	public static final int CAPACITY = 4;
	/** Height of the rack's pivot above the block's floor, in blocks (matches the turret partial). */
	public static final double PIVOT_Y = 11 / 16.0;
	/** Degrees per tick the turret slews per RPM on the shaft. */
	private static final float SLEW_PER_RPM = 0.1f;
	private static final float MAX_SLEW = 12;
	private static final float AIM_TOLERANCE = 4;
	private static final int RELOAD_TICKS = 30;
	private static final float MIN_ELEVATION = 10, MAX_ELEVATION = 85;
	/** Speed the aim is worked out for: what an interceptor averages over its first seconds. */
	private static final double AIM_SPEED = 2.6;
	/** Rest position: rack raised to 30 degrees. */
	private static final float PARK_ELEVATION = 30;

	private int loaded;
	private boolean safe;
	private int cooldown;
	@Nullable
	private UUID target;
	private int targetTimeout;
	private float goalYaw, goalPitch = PARK_ELEVATION;
	public float yaw, pitch = PARK_ELEVATION, prevYaw, prevPitch = PARK_ELEVATION;

	private final IItemHandler itemHandler = new LoadingHandler();

	public InterceptorLauncherBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void initialize() {
		super.initialize();
		updateSafe();
	}

	public int getLoaded() {
		return loaded;
	}

	public boolean isSafe() {
		return safe;
	}

	public IItemHandler getItemHandler() {
		return itemHandler;
	}

	public void load(int amount) {
		loaded = Mth.clamp(loaded + amount, 0, CAPACITY);
		setChanged();
		sendData();
		if (level != null)
			level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
	}

	public void updateSafe() {
		if (level == null || level.isClientSide)
			return;
		boolean powered = level.hasNeighborSignal(worldPosition);
		if (powered != safe) {
			safe = powered;
			sendData();
		}
	}

	/** Whether the turret turns at all: the shaft must be fast enough and not overstressed. */
	public boolean driven() {
		return !isOverStressed() && Math.abs(getSpeed()) >= minRpm();
	}

	private static int minRpm() {
		return CBConfigs.serverLoaded() ? CBConfigs.server().launcherMinRpm.get() : 16; // Ponder has no server config
	}

	/** Free to take a new target from a console. */
	public boolean ready() {
		return loaded > 0 && !safe && driven() && target == null && cooldown <= 0;
	}

	@Nullable
	public UUID getTarget() {
		return target;
	}

	/** The console hands over a rocket to shoot at. */
	public void assign(RocketEntity rocket) {
		target = rocket.getUUID();
		targetTimeout = 200;
		setChanged();
	}

	public Vec3 pivot() {
		return Vec3.atBottomCenterOf(worldPosition).add(0, PIVOT_Y, 0);
	}

	/** Unit vector the rack points along for a yaw (0 = south) and an elevation, both in degrees. */
	public static Vec3 direction(float yaw, float pitch) {
		double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
		return new Vec3(Math.sin(y) * Math.cos(p), Math.sin(p), Math.cos(y) * Math.cos(p));
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		prevYaw = yaw;
		prevPitch = pitch;
		if (driven()) {
			float rate = Math.min(MAX_SLEW, Math.abs(getSpeed()) * SLEW_PER_RPM);
			yaw += Mth.clamp(Mth.wrapDegrees(goalYaw - yaw), -rate, rate);
			pitch += Mth.clamp(goalPitch - pitch, -rate, rate);
			if (yaw > 180) {
				yaw -= 360;
				prevYaw -= 360;
			} else if (yaw < -180) {
				yaw += 360;
				prevYaw += 360;
			}
		}
		if (level.isClientSide)
			return;
		if (cooldown > 0)
			cooldown--;
		serverAim((ServerLevel) level);
	}

	private void serverAim(ServerLevel server) {
		if (target == null)
			return;
		Entity e = server.getEntity(target);
		CBServerConfig cfg = CBConfigs.server();
		if (!(e instanceof RocketEntity rocket) || !rocket.engageable() || --targetTimeout <= 0 || safe
			|| loaded == 0 || rocket.position().distanceTo(pivot()) > cfg.launcherReach.get()) {
			drop();
			return;
		}
		Vec3 rel = rocket.position().subtract(pivot());
		Vec3 aim = InterceptorEntity.lead(rel, rocket.getDeltaMovement(), AIM_SPEED);
		float wantYaw = (float) Math.toDegrees(Math.atan2(aim.x, aim.z));
		float wantPitch = Mth.clamp((float) Math.toDegrees(Math.atan2(aim.y, Math.sqrt(aim.x * aim.x
			+ aim.z * aim.z))), MIN_ELEVATION, MAX_ELEVATION);
		if (Math.abs(Mth.wrapDegrees(wantYaw - goalYaw)) > 0.5f || Math.abs(wantPitch - goalPitch) > 0.5f) {
			goalYaw = wantYaw;
			goalPitch = wantPitch;
			sendData();
		}
		boolean onTarget = Math.abs(Mth.wrapDegrees(yaw - wantYaw)) < AIM_TOLERANCE
			&& Math.abs(pitch - wantPitch) < AIM_TOLERANCE;
		if (onTarget && cooldown <= 0)
			fire(server, rocket);
	}

	private void fire(ServerLevel server, RocketEntity rocket) {
		Vec3 dir = direction(yaw, pitch);
		// the next missile on the rack: they leave left-top, right-top, left-bottom, right-bottom
		int slot = CAPACITY - loaded;
		Vec3 side = new Vec3(Math.cos(Math.toRadians(yaw)), 0, -Math.sin(Math.toRadians(yaw)));
		Vec3 at = pivot().add(dir.scale(0.9)).add(side.scale(slot % 2 == 0 ? -3 / 16.0 : 3 / 16.0))
			.add(0, slot < 2 ? 1.5 / 16 : -1.5 / 16, 0);
		InterceptorEntity.fire(server, at, dir, rocket);
		loaded--;
		cooldown = RELOAD_TICKS;
		target = null;
		server.playSound(null, worldPosition, CBSounds.INTERCEPTOR_LAUNCH.get(), SoundSource.BLOCKS, 4,
			0.95f + server.random.nextFloat() * 0.1f);
		Vec3 back = at.subtract(dir.scale(1.2));
		server.sendParticles(CBParticles.IGNITION_SMOKE.get(), back.x, back.y, back.z, 12, 0.4, 0.3, 0.4, 0.05);
		server.sendParticles(CBParticles.PLUME_FIRE.get(), back.x, back.y, back.z, 6, 0.1, 0.1, 0.1, 0.02);
		setChanged();
		sendData();
		server.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
	}

	private void drop() {
		target = null;
		goalPitch = PARK_ELEVATION;
		sendData();
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		CreateBallistix.lang().translate("gui.goggles.interceptor_launcher").forGoggles(tooltip);
		String state = safe ? "safe" : !driven() ? "too_slow" : loaded == 0 ? "empty" : target != null ? "tracking"
			: "ready";
		CreateBallistix.lang().translate("launcher.loaded", loaded, CAPACITY).style(ChatFormatting.GRAY)
			.forGoggles(tooltip, 1);
		(state.equals("too_slow")
			? CreateBallistix.lang().translate("gui.goggles.too_slow", minRpm())
			: CreateBallistix.lang().translate("launcher." + state))
			.style(state.equals("ready") || state.equals("tracking") ? ChatFormatting.GREEN : ChatFormatting.GOLD)
			.forGoggles(tooltip, 1);
		return true;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putInt("Loaded", loaded);
		tag.putBoolean("Safe", safe);
		tag.putFloat("GoalYaw", goalYaw);
		tag.putFloat("GoalPitch", goalPitch);
		if (!clientPacket) {
			tag.putFloat("Yaw", yaw);
			tag.putFloat("Pitch", pitch);
			tag.putInt("Cooldown", cooldown);
		}
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		loaded = Mth.clamp(tag.getInt("Loaded"), 0, CAPACITY);
		safe = tag.getBoolean("Safe");
		goalYaw = tag.getFloat("GoalYaw");
		goalPitch = tag.contains("GoalPitch") ? tag.getFloat("GoalPitch") : PARK_ELEVATION;
		if (!clientPacket) {
			yaw = prevYaw = tag.getFloat("Yaw");
			pitch = prevPitch = tag.contains("Pitch") ? tag.getFloat("Pitch") : PARK_ELEVATION;
			cooldown = tag.getInt("Cooldown");
		}
	}

	/** Funnels, chutes and hoppers load interceptors one at a time; nothing comes back out. */
	private class LoadingHandler implements IItemHandler {
		@Override
		public int getSlots() {
			return 1;
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return loaded == 0 ? ItemStack.EMPTY : CBItems.INTERCEPTOR.asStack(loaded);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (!CBItems.INTERCEPTOR.isIn(stack))
				return stack;
			int room = CAPACITY - loaded;
			int moved = Math.min(room, stack.getCount());
			if (moved <= 0)
				return stack;
			if (!simulate)
				load(moved);
			return stack.copyWithCount(stack.getCount() - moved);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot) {
			return CAPACITY;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return CBItems.INTERCEPTOR.isIn(stack);
		}
	}
}
