package com.scarrymany.createballistix.content.flight;

import com.scarrymany.createballistix.content.explosion.BallistixExplosion;
import com.scarrymany.createballistix.registry.CBEntities;
import com.scarrymany.createballistix.registry.CBParticles;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** A bomblet scattered by a cluster warhead. Falls ballistically and goes off on contact. */
public class SubmunitionEntity extends Entity {
	private float power = 2;

	public SubmunitionEntity(EntityType<?> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public static SubmunitionEntity create(ServerLevel level, Vec3 pos, Vec3 velocity, float power) {
		SubmunitionEntity e = new SubmunitionEntity(CBEntities.SUBMUNITION.get(), level);
		e.setPos(pos);
		e.setDeltaMovement(velocity);
		e.power = power;
		return e;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {}

	@Override
	public void tick() {
		super.tick();
		Vec3 v = getDeltaMovement().add(0, -0.06, 0).scale(0.98);
		Vec3 from = position();
		Vec3 to = from.add(v);
		if (level().isClientSide) {
			level().addParticle(CBParticles.SPARK.get(), from.x, from.y, from.z, 0, 0, 0);
		} else {
			BlockHitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.ANY, this));
			if (hit.getType() != HitResult.Type.MISS || tickCount > 400) {
				BallistixExplosion.bomblet((ServerLevel) level(), hit.getType() == HitResult.Type.MISS ? to
					: hit.getLocation(), power, this);
				discard();
				return;
			}
		}
		setDeltaMovement(v);
		setPos(to);
		setYRot((float) Math.toDegrees(Math.atan2(v.x, v.z)));
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.putFloat("Power", power);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		power = tag.getFloat("Power");
	}
}
