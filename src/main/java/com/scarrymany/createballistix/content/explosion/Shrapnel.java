package com.scarrymany.createballistix.content.explosion;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.rocket.WarheadType;
import com.scarrymany.createballistix.registry.CBDamageTypes;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * Fragments of the warhead casing. Each fragment flies in a straight line from the blast until a block stops it or it
 * strikes the first living thing in its way, so cover works and a crowd shields the ones behind it. Hits on one target
 * add up and land as one blow (separate blows inside one tick would be eaten by the hurt cooldown). How many fragments
 * and how far they fly depends on the warhead: high explosive throws the most, incendiary and mining charges none.
 */
public final class Shrapnel {
	/** Damage of one fragment, before the server's scale. */
	private static final float FRAGMENT_DAMAGE = 3;
	/** Most damage one blast's fragments do to one target. */
	private static final float MAX_DAMAGE = 24;

	/** Fragment count for a warhead; {@code null} is a cluster bomblet. */
	public static int fragments(@Nullable WarheadType type) {
		if (type == null)
			return 10;
		return switch (type) {
			case HIGH_EXPLOSIVE -> 40;
			case CLUSTER -> 20;
			case BUNKER_BUSTER -> 16;
			case INCENDIARY, MINING_CHARGE -> 0;
		};
	}

	/** How far fragments fly, in blocks: a few crater radii, but never less than 8 or more than 40. */
	public static double reach(float radius) {
		return Mth.clamp(radius * 5, 8, 40);
	}

	public static void burst(ServerLevel level, Vec3 at, float radius, @Nullable WarheadType type,
							 @Nullable Entity source, Set<Entity> allowed) {
		double scale = CBConfigs.server().shrapnelScale.get();
		int count = (int) Math.round(fragments(type) * scale);
		if (count <= 0 || allowed.isEmpty())
			return;
		double reach = reach(radius);
		RandomSource random = level.random;
		Vec3 from = at.add(0, 0.3, 0);
		Map<LivingEntity, Float> damage = new HashMap<>();
		for (int i = 0; i < count; i++) {
			// mostly sideways and upward: the ground under the blast takes the rest
			Vec3 dir = new Vec3(random.nextGaussian(), Math.abs(random.nextGaussian()) * 0.6 - 0.1,
				random.nextGaussian());
			if (dir.lengthSqr() < 1e-6)
				continue;
			Vec3 to = from.add(dir.normalize().scale(reach * (0.7 + random.nextDouble() * 0.3)));
			Vec3 end = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
				CollisionContext.empty())).getLocation();
			LivingEntity struck = null;
			double best = Double.MAX_VALUE;
			for (Entity e : allowed) {
				if (!(e instanceof LivingEntity living) || !e.isAlive() || e == source)
					continue;
				Optional<Vec3> hit = e.getBoundingBox().inflate(0.15).clip(from, end);
				if (hit.isPresent()) {
					double d = hit.get().distanceToSqr(from);
					if (d < best) {
						best = d;
						struck = living;
					}
				}
			}
			if (struck != null)
				damage.merge(struck, FRAGMENT_DAMAGE, Float::sum);
		}
		if (damage.isEmpty())
			return;
		DamageSource ds = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
			.getHolderOrThrow(CBDamageTypes.SHRAPNEL), source, source);
		damage.forEach((e, d) -> e.hurt(ds, Math.min(MAX_DAMAGE, d)));
	}

	private Shrapnel() {}
}
