package com.scarrymany.createballistix.content.defence;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.config.CBServerConfig;
import com.scarrymany.createballistix.content.flight.RocketEntity;
import com.scarrymany.createballistix.network.InterceptFxPacket;
import com.scarrymany.createballistix.registry.CBEntities;
import com.scarrymany.createballistix.registry.CBParticles;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A surface-to-air interceptor fired by an Interceptor Launcher. It flies straight out of the rail for a few ticks,
 * then steers toward the point where it will meet its target (lead pursuit, limited by how fast it can turn) and
 * speeds up to its top speed. A proximity fuse sets off its warhead at the closest point of approach; a rocket
 * caught in the burst is shot down ({@link RocketEntity#intercepted}). A decoy flare the interceptor sees may draw it
 * away. One that misses, loses its target or runs out of motor bursts harmlessly in the air.
 */
public class InterceptorEntity extends Entity {
	/** Ticks of straight flight off the rail before guidance starts. */
	private static final int BOOST_TICKS = 5;
	private static final double LAUNCH_SPEED = 1.2;
	private static final double ACCELERATION = 0.15;
	/** Range at which the target notices the interceptor and its decoy dispensers start. */
	private static final double WARNING_RANGE = 64;
	/** How far ahead the seeker looks for flares. */
	private static final double SEEKER_RANGE = 32;

	@Nullable
	private UUID targetId;
	private final Set<UUID> flaresSeen = new HashSet<>();

	public InterceptorEntity(EntityType<?> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public static InterceptorEntity fire(ServerLevel level, Vec3 at, Vec3 direction, Entity target) {
		InterceptorEntity e = new InterceptorEntity(CBEntities.INTERCEPTOR.get(), level);
		e.setPos(at);
		e.setDeltaMovement(direction.normalize().scale(LAUNCH_SPEED));
		e.targetId = target.getUUID();
		level.addFreshEntity(e);
		return e;
	}

	@Nullable
	public UUID getTargetId() {
		return targetId;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {}

	@Override
	public void tick() {
		super.tick();
		Vec3 v = getDeltaMovement();
		if (level().isClientSide) {
			clientTrail(v);
			return;
		}
		ServerLevel server = (ServerLevel) level();
		CBServerConfig cfg = CBConfigs.server();
		Entity target = targetId == null ? null : server.getEntity(targetId);
		if (target instanceof RocketEntity rocket && !rocket.engageable())
			target = null;
		if (target != null && target.isRemoved())
			target = null;

		double speed = Math.min(cfg.interceptorSpeed.get(), v.length() + ACCELERATION);
		Vec3 dir = v.lengthSqr() < 1e-6 ? new Vec3(0, 1, 0) : v.normalize();
		Vec3 aim = null, targetVel = Vec3.ZERO;
		if (target != null) {
			aim = aimPoint(target);
			targetVel = target.getDeltaMovement();
			if (target instanceof RocketEntity rocket) {
				if (aim.distanceToSqr(position()) < WARNING_RANGE * WARNING_RANGE)
					rocket.threatened();
				Entity flare = lookForFlares(server, dir, cfg.decoyChance.get());
				if (flare != null) {
					target = flare;
					targetId = flare.getUUID();
					aim = flare.position();
					targetVel = flare.getDeltaMovement();
				}
			}
			if (tickCount > BOOST_TICKS) {
				Vec3 lead = lead(aim.subtract(position()), targetVel, speed);
				dir = turn(dir, lead, Math.toRadians(cfg.interceptorTurnDeg.get()));
			}
		}
		Vec3 step = dir.scale(speed);
		Vec3 from = position();
		Vec3 to = from.add(step);

		// proximity fuse: closest approach to the target during this tick, both moving
		if (target != null) {
			Vec3 rel = aim.subtract(from);
			Vec3 relVel = targetVel.subtract(step);
			double t = relVel.lengthSqr() < 1e-9 ? 0 : Math.max(0, Math.min(1, -rel.dot(relVel) / relVel.lengthSqr()));
			double miss = rel.add(relVel.scale(t)).length();
			if (miss < cfg.interceptorFuse.get()) {
				Vec3 at = from.add(step.scale(t));
				if (target instanceof RocketEntity rocket)
					rocket.intercepted(server, at);
				else
					burst(server, at, InterceptFxPacket.MISS);
				if (target instanceof DecoyFlareEntity)
					target.discard();
				discard();
				return;
			}
		}

		BlockHitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
			this));
		if (hit.getType() != HitResult.Type.MISS) {
			burst(server, hit.getLocation(), InterceptFxPacket.MISS);
			discard();
			return;
		}
		if (tickCount > cfg.interceptorLifetime.get() || to.y > level().getMaxBuildHeight() + 512
			|| !level().isLoaded(BlockPos.containing(to))) {
			burst(server, from, InterceptFxPacket.MISS);
			discard();
			return;
		}
		setDeltaMovement(step);
		setPos(to);
	}

	/** The middle of a rocket's remaining stack; anything else is aimed at where it is. */
	private static Vec3 aimPoint(Entity target) {
		if (target instanceof RocketEntity rocket) {
			org.joml.Vector3f h = rocket.getHeading();
			double half = Math.max(1, rocket.visibleHeight()) * 0.5;
			return rocket.position().add(h.x() * half, h.y() * half, h.z() * half);
		}
		return target.position();
	}

	/**
	 * Direction to fly to meet a target at {@code rel} moving at {@code vel} when flying at {@code speed}: solves
	 * |rel + vel t| = speed t for the earliest t, or aims straight at it when it cannot be caught.
	 */
	public static Vec3 lead(Vec3 rel, Vec3 vel, double speed) {
		double a = vel.lengthSqr() - speed * speed;
		double b = 2 * rel.dot(vel);
		double c = rel.lengthSqr();
		double t;
		if (Math.abs(a) < 1e-9) {
			t = b < 0 ? -c / b : -1;
		} else {
			double disc = b * b - 4 * a * c;
			if (disc < 0)
				return rel;
			double sq = Math.sqrt(disc);
			double t1 = (-b - sq) / (2 * a), t2 = (-b + sq) / (2 * a);
			t = Math.min(t1, t2) > 0 ? Math.min(t1, t2) : Math.max(t1, t2);
		}
		return t > 0 ? rel.add(vel.scale(t)) : rel;
	}

	/** Turns the unit vector {@code dir} toward {@code want} by at most {@code max} radians. */
	public static Vec3 turn(Vec3 dir, Vec3 want, double max) {
		if (want.lengthSqr() < 1e-9)
			return dir;
		Vec3 w = want.normalize();
		double angle = Math.acos(Math.max(-1, Math.min(1, dir.dot(w))));
		if (angle <= max)
			return w;
		Vec3 axis = dir.cross(w);
		if (axis.lengthSqr() < 1e-9)
			axis = Math.abs(dir.y) < 0.9 ? dir.cross(new Vec3(0, 1, 0)) : dir.cross(new Vec3(1, 0, 0));
		axis = axis.normalize();
		// Rodrigues' rotation of dir about axis by max
		double cos = Math.cos(max), sin = Math.sin(max);
		return dir.scale(cos).add(axis.cross(dir).scale(sin)).add(axis.scale(axis.dot(dir) * (1 - cos))).normalize();
	}

	/** Each flare in front of the seeker is judged once; it wins the seeker over with {@code chance}. */
	@Nullable
	private Entity lookForFlares(ServerLevel level, Vec3 dir, double chance) {
		for (DecoyFlareEntity flare : level.getEntitiesOfClass(DecoyFlareEntity.class,
			getBoundingBox().inflate(SEEKER_RANGE))) {
			if (!flaresSeen.add(flare.getUUID()))
				continue;
			Vec3 to = flare.position().subtract(position());
			if (to.lengthSqr() > 1e-6 && to.normalize().dot(dir) > 0.3 && random.nextDouble() < chance)
				return flare;
		}
		return null;
	}

	private static void burst(ServerLevel level, Vec3 at, int kind) {
		PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 512, new InterceptFxPacket(at, kind));
	}

	private void clientTrail(Vec3 v) {
		Vec3 back = v.lengthSqr() < 1e-6 ? Vec3.ZERO : v.normalize().scale(-0.6);
		Vec3 p = position().add(back);
		level().addAlwaysVisibleParticle(CBParticles.PLUME_FIRE.get(), true, p.x, p.y, p.z, back.x * 0.2, back.y * 0.2,
			back.z * 0.2);
		// the white trail stays in the sky a while and marks the course
		for (int i = 0; i < 2; i++) {
			Vec3 q = p.subtract(v.scale(i * 0.5));
			level().addAlwaysVisibleParticle(CBParticles.PLUME_SMOKE.get(), true, q.x, q.y, q.z,
				random.nextGaussian() * 0.01, 0.01, random.nextGaussian() * 0.01);
		}
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 384 * 384;
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		return getBoundingBox().inflate(1.5);
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	/** Interceptors in the air when the world is saved are not kept: they would wake up with nothing to chase. */
	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {}
}
