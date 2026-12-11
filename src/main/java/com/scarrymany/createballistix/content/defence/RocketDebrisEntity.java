package com.scarrymany.createballistix.content.defence;

import org.joml.Vector3f;

import com.scarrymany.createballistix.registry.CBEntities;
import com.scarrymany.createballistix.registry.CBGameRules;
import com.scarrymany.createballistix.registry.CBItems;
import com.scarrymany.createballistix.registry.CBParticles;
import com.scarrymany.createballistix.registry.CBSounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

/**
 * A burning piece of a rocket that was shot down: a shrunken copy of one of its segments that tumbles, trails smoke
 * and falls. Where it lands it can set dry ground alight, hurts whoever it hits, smokes for a while and leaves Rocket
 * Scrap that a Crushing Wheel takes back apart.
 */
public class RocketDebrisEntity extends Entity implements IEntityWithComplexSpawn {
	private static final int MAX_LIFETIME = 1200;
	/** Ticks a landed piece keeps smoking before it cools to scrap. */
	private static final int SMOULDER_TICKS = 100;
	private static final float FIRE_CHANCE = 0.35f;

	private BlockState piece = Blocks.IRON_BLOCK.defaultBlockState();
	public Vector3f spinAxis = new Vector3f(1, 0, 0);
	public float spinSpeed;
	private int landedTicks = -1;

	public RocketDebrisEntity(EntityType<?> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	public static RocketDebrisEntity create(ServerLevel level, BlockState piece, Vec3 at, Vec3 velocity) {
		RocketDebrisEntity e = new RocketDebrisEntity(CBEntities.ROCKET_DEBRIS.get(), level);
		e.piece = piece;
		e.setPos(at);
		e.setDeltaMovement(velocity);
		e.spinAxis = new Vector3f((float) level.random.nextGaussian(), (float) level.random.nextGaussian(),
			(float) level.random.nextGaussian());
		if (e.spinAxis.lengthSquared() < 1e-4)
			e.spinAxis.set(1, 0, 0);
		e.spinAxis.normalize();
		e.spinSpeed = 8 + level.random.nextFloat() * 14;
		return e;
	}

	public BlockState getPiece() {
		return piece;
	}

	public boolean landed() {
		return landedTicks >= 0;
	}

	/** Ticks since it came to rest, or -1 while it still falls. */
	public int landedTicks() {
		return landedTicks;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {}

	@Override
	public void tick() {
		super.tick();
		if (landed()) {
			landedTicks++;
			if (level().isClientSide) {
				if (random.nextFloat() < 1 - landedTicks / (float) SMOULDER_TICKS)
					level().addAlwaysVisibleParticle(CBParticles.COLUMN_SMOKE.get(), true, getX(), getY() + 0.3,
						getZ(), 0, 0.04, 0);
			} else if (landedTicks >= SMOULDER_TICKS) {
				cool((ServerLevel) level());
			}
			return;
		}
		Vec3 v = getDeltaMovement().add(0, -0.06, 0).scale(0.98);
		Vec3 from = position();
		Vec3 to = from.add(v);
		if (level().isClientSide) {
			level().addAlwaysVisibleParticle(CBParticles.PLUME_SMOKE.get(), true, from.x, from.y, from.z, 0, 0.01, 0);
			if (tickCount % 2 == 0)
				level().addAlwaysVisibleParticle(CBParticles.EMBER.get(), true, from.x, from.y, from.z,
					random.nextGaussian() * 0.03, 0.02, random.nextGaussian() * 0.03);
		} else {
			BlockHitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.ANY, this));
			hurtAlong(from, to);
			if (hit.getType() != HitResult.Type.MISS) {
				land((ServerLevel) level(), hit);
				return;
			}
			if (tickCount > MAX_LIFETIME) {
				discard();
				return;
			}
		}
		setDeltaMovement(v);
		setPos(to);
	}

	private void hurtAlong(Vec3 from, Vec3 to) {
		for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(0.4))) {
			if (e.hurt(damageSources().fallingBlock(this), 5))
				e.igniteForSeconds(3);
		}
	}

	private void land(ServerLevel level, BlockHitResult hit) {
		Vec3 at = hit.getLocation();
		setPos(at.x, at.y, at.z);
		setDeltaMovement(Vec3.ZERO);
		landedTicks = 0;
		level.playSound(null, BlockPos.containing(at), CBSounds.DEBRIS.get(), SoundSource.NEUTRAL, 1.5f,
			1.2f + random.nextFloat() * 0.3f);
		level.sendParticles(CBParticles.SPARK.get(), at.x, at.y, at.z, 8, 0.2, 0.2, 0.2, 0.2);
		// tell clients it came to rest (they stop the tumble and start the smoulder)
		level.broadcastEntityEvent(this, (byte) 60);
		if (level.getGameRules().getBoolean(CBGameRules.BLOCK_DAMAGE) && random.nextFloat() < FIRE_CHANCE) {
			BlockPos p = hit.getBlockPos().relative(hit.getDirection());
			BlockPos below = p.below();
			if (level.getBlockState(p).isAir() && BaseFireBlock.canBePlacedAt(level, p, Direction.UP)
				&& level.getBlockState(below).isFlammable(level, below, Direction.UP))
				level.setBlockAndUpdate(p, BaseFireBlock.getState(level, p));
		}
	}

	@Override
	public void handleEntityEvent(byte id) {
		if (id == 60) {
			landedTicks = 0;
			setDeltaMovement(Vec3.ZERO);
			return;
		}
		super.handleEntityEvent(id);
	}

	/** Cooled down: it is now a piece of scrap anyone can pick up. */
	private void cool(ServerLevel level) {
		ItemEntity item = new ItemEntity(level, getX(), getY() + 0.1, getZ(), new ItemStack(CBItems.ROCKET_SCRAP.get()));
		item.setDeltaMovement(Vec3.ZERO);
		level.addFreshEntity(item);
		discard();
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		return distance < 192 * 192;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public void writeSpawnData(RegistryFriendlyByteBuf buf) {
		buf.writeVarInt(net.minecraft.world.level.block.Block.getId(piece));
		buf.writeVector3f(spinAxis);
		buf.writeFloat(spinSpeed);
		buf.writeVarInt(landedTicks);
	}

	@Override
	public void readSpawnData(RegistryFriendlyByteBuf buf) {
		piece = net.minecraft.world.level.block.Block.stateById(buf.readVarInt());
		spinAxis = buf.readVector3f();
		spinSpeed = buf.readFloat();
		landedTicks = buf.readVarInt();
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.put("Piece", NbtUtils.writeBlockState(piece));
		tag.putInt("Landed", landedTicks);
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		piece = NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), tag.getCompound("Piece"));
		landedTicks = tag.contains("Landed") ? tag.getInt("Landed") : -1;
	}
}
