package com.scarrymany.createballistix.content.flight;

import java.util.List;

import javax.annotation.Nullable;

import org.joml.Vector3f;

import com.scarrymany.createballistix.content.rocket.RocketBlueprint;
import com.scarrymany.createballistix.physics.DVec;
import com.scarrymany.createballistix.registry.CBEntities;
import com.scarrymany.createballistix.registry.CBParticles;
import com.scarrymany.createballistix.registry.CBSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

/** A spent stage after separation: tumbles, falls and breaks up on impact without damaging blocks. */
public class StageDebrisEntity extends Entity implements IEntityWithComplexSpawn {
	private static final int MAX_LIFETIME = 1200;

	private RocketBlueprint blueprint = new RocketBlueprint(List.of(), new int[0]);
	/** Initial orientation (the rocket's heading at separation) and spin, sent with the spawn packet. */
	public Vector3f axis = new Vector3f(0, 1, 0);
	public Vector3f spinAxis = new Vector3f(1, 0, 0);
	public float spinSpeed;

	public StageDebrisEntity(EntityType<?> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public static StageDebrisEntity create(ServerLevel level, RocketBlueprint part, Vec3 pos, Vec3 velocity,
										   DVec heading) {
		StageDebrisEntity e = new StageDebrisEntity(CBEntities.STAGE_DEBRIS.get(), level);
		e.blueprint = part;
		e.setPos(pos);
		e.setDeltaMovement(velocity.scale(0.9));
		e.axis = new Vector3f((float) heading.x(), (float) heading.y(), (float) heading.z());
		Vector3f side = new Vector3f(e.axis).cross(0, 1, 0);
		if (side.lengthSquared() < 1e-4)
			side.set(1, 0, 0);
		e.spinAxis = side.normalize();
		e.spinSpeed = 4 + level.random.nextFloat() * 6;
		return e;
	}

	public RocketBlueprint getBlueprint() {
		return blueprint;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {}

	@Override
	public void tick() {
		super.tick();
		Vec3 v = getDeltaMovement().add(0, -0.08, 0).scale(0.985);
		Vec3 from = position();
		Vec3 to = from.add(v);
		if (!level().isClientSide) {
			BlockHitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.ANY, this));
			if (hit.getType() != HitResult.Type.MISS || tickCount > MAX_LIFETIME) {
				breakUp((ServerLevel) level(), hit.getType() == HitResult.Type.MISS ? to : hit.getLocation());
				return;
			}
		} else if (tickCount % 2 == 0) {
			level().addParticle(CBParticles.PLUME_SMOKE.get(), from.x, from.y, from.z, 0, 0.01, 0);
		}
		setDeltaMovement(v);
		setPos(to);
	}

	private void breakUp(ServerLevel level, Vec3 at) {
		level.sendParticles(CBParticles.DUST_CLOUD.get(), at.x, at.y, at.z, 20, 1, 0.3, 1, 0.05);
		level.sendParticles(CBParticles.SPARK.get(), at.x, at.y, at.z, 15, 0.5, 0.5, 0.5, 0.3);
		level.playSound(null, BlockPos.containing(at), CBSounds.DEBRIS.get(), SoundSource.NEUTRAL, 3, 1);
		discard();
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		double h = Math.max(1, blueprint.height());
		return getBoundingBox().inflate(h);
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 256 * 256;
	}

	@Override
	public void writeSpawnData(RegistryFriendlyByteBuf buf) {
		blueprint.write(buf);
		buf.writeVector3f(axis);
		buf.writeVector3f(spinAxis);
		buf.writeFloat(spinSpeed);
	}

	@Override
	public void readSpawnData(RegistryFriendlyByteBuf buf) {
		blueprint = RocketBlueprint.read(buf);
		axis = buf.readVector3f();
		spinAxis = buf.readVector3f();
		spinSpeed = buf.readFloat();
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.put("Blueprint", blueprint.write());
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		blueprint = RocketBlueprint.read(tag.getCompound("Blueprint"), level().holderLookup(Registries.BLOCK));
	}
}
