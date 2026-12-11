package com.scarrymany.createballistix.content.drone;

import com.scarrymany.createballistix.registry.CBEntities;
import com.simibubi.create.content.logistics.box.PackageEntity;
import com.simibubi.create.content.logistics.box.PackageItem;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A package let down from a delivering drone under a red parachute. It sinks slowly, drifts a little, and on touching
 * down turns back into Create's own package entity (any other item becomes a plain dropped item).
 */
public class CargoDropEntity extends Entity {
	private static final EntityDataAccessor<ItemStack> CARGO =
		SynchedEntityData.defineId(CargoDropEntity.class, EntityDataSerializers.ITEM_STACK);

	/** How far under the drone the package hangs, in blocks; the crate starts its fall there. */
	public static final double HANG = 0.6;
	/** Ticks the canopy takes to open; the renderer unfolds it over the same time. */
	public static final int OPEN_TICKS = 12;
	private static final double FREE_FALL_GRAVITY = 0.06, CANOPY_SINK_SPEED = 0.16, CANOPY_DRAG = 0.85;
	private static final double SWAY_SPEED = 0.006, SWAY_RATE = 0.07;
	/** A crate that has not landed by then (stuck on a ledge, fell into the void) is delivered where it is. */
	private static final int MAX_AGE = 20 * 120;

	public CargoDropEntity(EntityType<?> type, Level level) {
		super(type, level);
	}

	public static CargoDropEntity release(ServerLevel level, Vec3 at, ItemStack cargo) {
		CargoDropEntity crate = new CargoDropEntity(CBEntities.CARGO_DROP.get(), level);
		crate.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
		crate.entityData.set(CARGO, cargo.copy());
		level.addFreshEntity(crate);
		level.playSound(null, crate.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.NEUTRAL, 1.2f,
			0.7f);
		return crate;
	}

	public ItemStack getCargo() {
		return entityData.get(CARGO);
	}

	/** 0 while packed, 1 once the canopy is fully open. */
	public float openness(float partialTicks) {
		return Math.min(1, (tickCount + partialTicks) / OPEN_TICKS);
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(CARGO, ItemStack.EMPTY);
	}

	@Override
	public void tick() {
		super.tick();
		Vec3 v = getDeltaMovement();
		if (tickCount < OPEN_TICKS) {
			v = v.add(0, -FREE_FALL_GRAVITY, 0);
		} else {
			double sway = Math.sin(tickCount * SWAY_RATE) * SWAY_SPEED;
			v = new Vec3(v.x * CANOPY_DRAG + sway, Math.max(v.y - FREE_FALL_GRAVITY, -CANOPY_SINK_SPEED),
				v.z * CANOPY_DRAG + sway);
		}
		setDeltaMovement(v);
		move(MoverType.SELF, v);

		if (level() instanceof ServerLevel server
			&& (onGround() || isInWater() || isInLava() || tickCount > MAX_AGE || getY() < level().getMinBuildHeight()))
			land(server);
	}

	private void land(ServerLevel server) {
		ItemStack cargo = getCargo();
		Vec3 at = position().with(Direction.Axis.Y, Math.max(getY(), server.getMinBuildHeight() + 1));
		if (PackageItem.isPackage(cargo))
			server.addFreshEntity(PackageEntity.fromItemStack(server, at, cargo));
		else if (!cargo.isEmpty())
			server.addFreshEntity(new ItemEntity(server, at.x, at.y, at.z, cargo));
		server.playSound(null, blockPosition(), SoundEvents.WOOL_PLACE, SoundSource.NEUTRAL, 1, 0.8f);
		discard();
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		double d = 192;
		return distance < d * d;
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		if (!getCargo().isEmpty())
			tag.put("Cargo", getCargo().save(registryAccess()));
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		entityData.set(CARGO, ItemStack.parseOptional(registryAccess(), tag.getCompound("Cargo")));
	}
}
