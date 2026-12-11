package com.scarrymany.createballistix.content.defence;

import com.scarrymany.createballistix.registry.CBEntities;
import com.scarrymany.createballistix.registry.CBParticles;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * A decoy flare thrown by a rocket's decoy dispenser: a burning magnesium pellet that drifts down, slows in the air
 * and burns out. An interceptor that sees one may turn after it (see {@link InterceptorEntity}).
 */
public class DecoyFlareEntity extends Entity {
	public static final int LIFETIME = 80;

	public DecoyFlareEntity(EntityType<?> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public static DecoyFlareEntity create(ServerLevel level, Vec3 at, Vec3 velocity) {
		DecoyFlareEntity flare = new DecoyFlareEntity(CBEntities.DECOY_FLARE.get(), level);
		flare.setPos(at);
		flare.setDeltaMovement(velocity);
		return flare;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {}

	@Override
	public void tick() {
		super.tick();
		Vec3 v = getDeltaMovement().scale(0.94).add(0, -0.025, 0);
		setDeltaMovement(v);
		setPos(position().add(v));
		if (level().isClientSide) {
			Vec3 p = position();
			level().addAlwaysVisibleParticle(CBParticles.SPARK.get(), true, p.x, p.y, p.z,
				random.nextGaussian() * 0.05, random.nextGaussian() * 0.05, random.nextGaussian() * 0.05);
			if (tickCount % 2 == 0)
				level().addAlwaysVisibleParticle(CBParticles.PLUME_SMOKE.get(), true, p.x, p.y, p.z, 0, 0.02, 0);
			if (tickCount % 5 == 0)
				level().addAlwaysVisibleParticle(CBParticles.IGNITION_FLASH.get(), true, p.x, p.y, p.z, 0, 0, 0);
			return;
		}
		if (tickCount > LIFETIME || !level().getBlockState(blockPosition()).getCollisionShape(level(), blockPosition())
			.isEmpty())
			discard();
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 256 * 256;
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {}

	@Override
	public boolean isPickable() {
		return false;
	}
}
