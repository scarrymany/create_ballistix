package com.scarrymany.createballistix.content.explosion;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.explosion.BallistixExplosion.Mode;
import com.scarrymany.createballistix.registry.CBDamageTypes;
import com.scarrymany.createballistix.registry.CBTags;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The pressure front of a detonation, expanding at the speed of sound. Entities are hurt (falling off with the square of
 * distance, less behind cover) and pushed away as the front reaches them; glass and leaves break inside 2.5 crater
 * radii, torches and candles are knocked off a little further in.
 */
public class Shockwave implements ExplosionJob {
	private final ServerLevel level;
	private final Vec3 center;
	private final float radius;
	private final float power;
	private final Mode mode;
	@Nullable
	private final Entity source;
	private final List<Entity> pending;
	private final List<BlockPos> fragile = new ArrayList<>();
	private final double maxRadius;
	private final double speed;
	private double front;
	private int fragileCursor;

	public Shockwave(ServerLevel level, Vec3 center, float radius, float power, Mode mode, @Nullable Entity source,
					 Set<Entity> entities, boolean breakBlocks) {
		this.level = level;
		this.center = center;
		this.radius = radius;
		this.power = power;
		this.mode = mode;
		this.source = source;
		this.maxRadius = radius * 6;
		this.speed = CBConfigs.server().shockwaveSpeed.get();
		this.pending = new ArrayList<>(entities);
		pending.sort(Comparator.comparingDouble(e -> e.distanceToSqr(center)));
		if (breakBlocks && mode != Mode.MINING)
			collectFragile();
	}

	private void collectFragile() {
		double glass = radius * CBConfigs.server().glassBreakFactor.get();
		double knocked = radius * 2.5;
		int r = (int) Math.ceil(Math.max(glass, knocked));
		BlockPos c = BlockPos.containing(center);
		for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
			double d = Math.sqrt(p.distToCenterSqr(center));
			BlockState s = level.getBlockState(p);
			if (d <= glass && s.is(CBTags.Blocks.SHOCKWAVE_FRAGILE) || d <= knocked && s.is(CBTags.Blocks.SHOCKWAVE_KNOCKED))
				fragile.add(p.immutable());
		}
		fragile.sort(Comparator.comparingDouble(p -> p.distToCenterSqr(center)));
	}

	@Override
	public int tick(int budget) {
		front += speed;
		int used = 0;
		while (!pending.isEmpty() && pending.getFirst().distanceToSqr(center) <= front * front) {
			Entity e = pending.removeFirst();
			if (e.isAlive())
				hit(e);
		}
		while (fragileCursor < fragile.size() && used < budget
			&& fragile.get(fragileCursor).distToCenterSqr(center) <= front * front) {
			BlockPos p = fragile.get(fragileCursor++);
			BlockState s = level.getBlockState(p);
			if (s.is(CBTags.Blocks.SHOCKWAVE_FRAGILE) || s.is(CBTags.Blocks.SHOCKWAVE_KNOCKED)) {
				level.destroyBlock(p, s.is(CBTags.Blocks.SHOCKWAVE_KNOCKED));
				used++;
			}
		}
		return used;
	}

	private void hit(Entity e) {
		double d = Math.max(e.position().distanceTo(center), 0.5);
		if (d > maxRadius)
			return;
		boolean covered = level.clip(new ClipContext(center, e.getEyePosition(), ClipContext.Block.COLLIDER,
			ClipContext.Fluid.NONE, e)).getType() != HitResult.Type.MISS;
		double cover = covered ? CBConfigs.server().coverFactor.get() : 1;
		double falloff = Math.min(1, (radius * radius) / (d * d));

		if (mode != Mode.MINING && mode != Mode.HARMLESS) {
			float damage = (float) (power * 4 * falloff * cover);
			if (damage > 0.5f) {
				DamageSource ds = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
					.getHolderOrThrow(CBDamageTypes.BLAST), source, source);
				e.hurt(ds, damage);
			}
			if (mode == Mode.INCENDIARY && d < radius * 2.5)
				e.igniteForSeconds(8);
		}
		double push = power * 0.3 * (1 - d / maxRadius) * cover * (mode == Mode.HARMLESS ? 0.3 : 1);
		if (push > 0.02) {
			Vec3 dir = e.position().subtract(center).normalize();
			e.setDeltaMovement(e.getDeltaMovement().add(dir.x * push, Math.max(0.1, dir.y) * push * 0.6, dir.z * push));
			e.hurtMarked = true;
		}
	}

	@Override
	public boolean done() {
		return front > maxRadius && fragileCursor >= fragile.size();
	}
}
