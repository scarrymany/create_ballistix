package com.scarrymany.createballistix.content.explosion;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.config.CBServerConfig;
import com.scarrymany.createballistix.content.flight.SubmunitionEntity;
import com.scarrymany.createballistix.content.rocket.WarheadType;
import com.scarrymany.createballistix.network.ExplosionFxPacket;
import com.scarrymany.createballistix.registry.CBGameRules;
import com.scarrymany.createballistix.registry.CBTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Ballistix detonations. Instead of a vanilla {@link Explosion} the crater is traced with many rays (energy absorbed by
 * blast resistance, slightly flattened), the blocks are removed over several ticks within a budget, and a separate
 * pressure front expands at the speed of sound, hurting and knocking back entities and breaking glass as it passes.
 * A vanilla explosion object is still built and passed through NeoForge's explosion events so protection mods can
 * veto blocks and entities.
 */
public final class BallistixExplosion {
	/** Crater radius per unit of warhead power. */
	public static final float RADIUS_PER_POWER = 1.1f;

	public enum Mode {
		/** Ordinary high explosive. */
		BLAST,
		/** Small crater, lots of fire. */
		INCENDIARY,
		/** Every broken block drops as an item; entities are not hurt. */
		MINING,
		/** No blocks broken (self-destruct, gamerule off). */
		HARMLESS
	}

	public static void detonate(ServerLevel level, Vec3 at, Vec3 velocity, @Nullable WarheadType warhead,
								@Nullable Entity source) {
		WarheadType type = warhead == null ? WarheadType.HIGH_EXPLOSIVE : warhead;
		float power = type.power();
		switch (type) {
			case INCENDIARY -> explode(level, at, power, Mode.INCENDIARY, source, type);
			case MINING_CHARGE -> explode(level, at, power, Mode.MINING, source, type);
			case CLUSTER -> {
				explode(level, at, power, Mode.BLAST, source, type);
				scatter(level, at, velocity, 14, 2.0f);
			}
			case BUNKER_BUSTER -> explode(level, penetrate(level, at, velocity, 14), power, Mode.BLAST, source, type);
			default -> explode(level, at, power, Mode.BLAST, source, type);
		}
	}

	public static void selfDestruct(ServerLevel level, Vec3 at) {
		explode(level, at, 2, Mode.HARMLESS, null, null);
	}

	public static void bomblet(ServerLevel level, Vec3 at, float power, @Nullable Entity source) {
		explode(level, at, power, Mode.BLAST, source, null);
	}

	/** Bunker busters bore through up to {@code depth} solid blocks before going off; tungsten stops them. */
	static Vec3 penetrate(ServerLevel level, Vec3 at, Vec3 velocity, int depth) {
		Vec3 dir = velocity.lengthSqr() < 1e-6 ? new Vec3(0, -1, 0) : velocity.normalize();
		Vec3 p = at;
		float budget = depth;
		for (int i = 0; i < depth * 4 && budget > 0; i++) {
			Vec3 next = p.add(dir.scale(0.25));
			BlockPos bp = BlockPos.containing(next);
			BlockState s = level.getBlockState(bp);
			if (s.is(CBTags.Blocks.BLAST_PROOF) || s.getBlock().getExplosionResistance() >= 1200)
				break;
			if (!s.isAir())
				budget -= 0.25f * Mth.clamp(s.getBlock().getExplosionResistance() / 6f, 0.5f, 4f);
			p = next;
		}
		return p;
	}

	static void scatter(ServerLevel level, Vec3 at, Vec3 velocity, int count, float power) {
		RandomSource r = level.random;
		Vec3 up = at.add(0, 2, 0);
		for (int i = 0; i < count; i++) {
			double a = r.nextDouble() * Math.PI * 2;
			double s = 0.4 + r.nextDouble() * 0.6;
			Vec3 v = new Vec3(Math.cos(a) * s, 0.5 + r.nextDouble() * 0.5, Math.sin(a) * s);
			level.addFreshEntity(SubmunitionEntity.create(level, up, v, power));
		}
	}

	public static void explode(ServerLevel level, Vec3 at, float power, Mode mode, @Nullable Entity source,
							   @Nullable WarheadType type) {
		CBServerConfig cfg = CBConfigs.server();
		float radius = power * RADIUS_PER_POWER;
		boolean breakBlocks = mode != Mode.HARMLESS && cfg.explosionsBreakBlocks.get()
			&& level.getGameRules().getBoolean(CBGameRules.BLOCK_DAMAGE)
			&& !cfg.protectedDimensions.get().contains(level.dimension().location().toString());

		Explosion vanilla = new Explosion(level, source, at.x, at.y, at.z, radius, mode == Mode.INCENDIARY,
			breakBlocks ? Explosion.BlockInteraction.DESTROY : Explosion.BlockInteraction.KEEP);
		if (EventHooks.onExplosionStart(level, vanilla))
			return;

		List<BlockPos> crater = new ArrayList<>();
		if (breakBlocks)
			crater = traceCrater(level, at, power, radius, cfg.explosionRays.get());
		vanilla.getToBlow().addAll(crater);
		List<Entity> victims = new ArrayList<>(level.getEntities(source, new net.minecraft.world.phys.AABB(at, at)
			.inflate(radius * 6)));
		EventHooks.onExplosionDetonate(level, vanilla, victims, radius * 2);
		Set<BlockPos> allowed = new HashSet<>(vanilla.getToBlow());
		crater.removeIf(p -> !allowed.contains(p));
		Set<Entity> allowedEntities = new HashSet<>(victims);

		ExplosionManager.add(level, new CraterJob(level, at, radius, crater, mode));
		if (mode == Mode.BLAST)
			Shrapnel.burst(level, at, radius, type, source, allowedEntities);
		ExplosionManager.add(level, new Shockwave(level, at, radius, power, mode, source, allowedEntities,
			breakBlocks));

		PacketDistributor.sendToPlayersNear(level, null, at.x, at.y, at.z, 768,
			new ExplosionFxPacket(at, power, mode.ordinal(), type == null ? -1 : type.ordinal()));
	}

	/** Ray-marched crater: each ray loses energy to blast resistance; downward rays are shortened a little. */
	static List<BlockPos> traceCrater(ServerLevel level, Vec3 at, float power, float radius, int rays) {
		Set<BlockPos> hit = new HashSet<>();
		RandomSource random = level.random;
		List<String> protectedIds = new ArrayList<>(CBConfigs.server().protectedBlocks.get());
		double golden = Math.PI * (3 - Math.sqrt(5));
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int i = 0; i < rays; i++) {
			double y = 1 - (i + 0.5) * 2.0 / rays;
			double r = Math.sqrt(1 - y * y);
			double theta = golden * i;
			double dx = Math.cos(theta) * r, dz = Math.sin(theta) * r, dy = y < 0 ? y * 1.3 : y;
			double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
			dx /= len;
			dy /= len;
			dz /= len;
			float energy = power * 1.6f * (0.75f + random.nextFloat() * 0.5f);
			double x = at.x, yy = at.y, z = at.z;
			while (energy > 0) {
				m.set(Mth.floor(x), Mth.floor(yy), Mth.floor(z));
				if (!level.isInWorldBounds(m))
					break;
				BlockState s = level.getBlockState(m);
				FluidState f = s.getFluidState();
				if (!s.isAir() || !f.isEmpty()) {
					float resistance = Math.max(s.getBlock().getExplosionResistance(), f.getExplosionResistance());
					energy -= (resistance + 0.3f) * 0.3f;
					if (energy > 0 && !s.isAir() && !isProtected(s, protectedIds))
						hit.add(m.immutable());
				}
				x += dx * 0.3;
				yy += dy * 0.3;
				z += dz * 0.3;
				energy -= 0.225f;
				if ((x - at.x) * (x - at.x) + (yy - at.y) * (yy - at.y) + (z - at.z) * (z - at.z) > radius * radius * 4)
					break;
			}
		}
		List<BlockPos> list = new ArrayList<>(hit);
		// remove from the centre outwards so the crater opens visibly
		list.sort((a, b) -> Double.compare(a.distToCenterSqr(at), b.distToCenterSqr(at)));
		return list;
	}

	static boolean isProtected(BlockState state, List<String> ids) {
		if (state.is(CBTags.Blocks.BLAST_PROOF) || state.getDestroySpeed(net.minecraft.world.level.EmptyBlockGetter.INSTANCE,
			BlockPos.ZERO) < 0)
			return true;
		ResourceLocation id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
		for (String entry : ids) {
			if (entry.startsWith("#")) {
				ResourceLocation tag = ResourceLocation.tryParse(entry.substring(1));
				if (tag != null && state.is(TagKey.create(net.minecraft.core.registries.Registries.BLOCK, tag)))
					return true;
			} else if (entry.equals(id.toString())) {
				return true;
			}
		}
		return state.is(Blocks.BEDROCK);
	}

	private BallistixExplosion() {}
}
