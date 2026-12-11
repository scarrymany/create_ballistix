package com.scarrymany.createballistix.content.explosion;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.explosion.BallistixExplosion.Mode;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Removes the traced crater over several ticks. Phase 1 removes blocks (a few become flying debris, some drop items),
 * phase 2 sends the neighbour updates the quiet removals skipped and chars the rim, then incendiary charges start fires.
 */
public class CraterJob implements ExplosionJob {
	private final ServerLevel level;
	private final Vec3 center;
	private final float radius;
	private final List<BlockPos> blocks;
	private final Mode mode;
	private final Set<BlockPos> removed = new HashSet<>();
	private final List<BlockPos> rim = new ArrayList<>();
	private int cursor;
	private int rimCursor;
	private int debris;
	private boolean rimBuilt;
	private boolean finished;

	public CraterJob(ServerLevel level, Vec3 center, float radius, List<BlockPos> blocks, Mode mode) {
		this.level = level;
		this.center = center;
		this.radius = radius;
		this.blocks = blocks;
		this.mode = mode;
	}

	@Override
	public int tick(int budget) {
		if (finished)
			return 0;
		int used = 0;
		RandomSource random = level.random;
		double debrisChance = mode == Mode.MINING ? 0 : CBConfigs.server().fallingDebrisChance.get();
		int maxDebris = CBConfigs.server().maxFallingDebris.get();

		while (cursor < blocks.size() && used < budget) {
			BlockPos pos = blocks.get(cursor++);
			BlockState state = level.getBlockState(pos);
			if (state.isAir())
				continue;
			used++;
			removed.add(pos);
			if (state.getBlock() instanceof TntBlock) {
				level.removeBlock(pos, false);
				TntBlock.explode(level, pos);
				continue;
			}
			if (debris < maxDebris && random.nextDouble() < debrisChance && state.getFluidState().isEmpty()
				&& !state.hasBlockEntity() && !state.getCollisionShape(level, pos).isEmpty()) {
				FallingBlockEntity falling = FallingBlockEntity.fall(level, pos, state);
				Vec3 out = Vec3.atCenterOf(pos).subtract(center).normalize();
				// bigger warheads throw their debris further; blocks near the centre fly highest
				double near = 1 - Math.min(1, Vec3.atCenterOf(pos).distanceTo(center) / Math.max(1, radius));
				double push = 0.35 + radius * 0.06;
				falling.setDeltaMovement(out.x * push + random.nextGaussian() * 0.1,
					0.45 + radius * 0.05 + near * 0.4 + random.nextDouble() * 0.5, out.z * push + random.nextGaussian() * 0.1);
				falling.dropItem = false;
				debris++;
				continue;
			}
			boolean drop = mode == Mode.MINING || random.nextFloat() < 0.04f;
			if (drop)
				Block.dropResources(state, level, pos, level.getBlockEntity(pos));
			level.setBlock(pos, state.getFluidState().createLegacyBlock(),
				Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
		if (cursor < blocks.size())
			return used;

		if (!rimBuilt) {
			rimBuilt = true;
			Set<BlockPos> seen = new HashSet<>();
			for (BlockPos p : removed)
				for (Direction d : Direction.values()) {
					BlockPos n = p.relative(d);
					if (!removed.contains(n) && seen.add(n))
						rim.add(n);
				}
		}
		while (rimCursor < rim.size() && used < budget) {
			BlockPos p = rim.get(rimCursor++);
			used++;
			BlockState s = level.getBlockState(p);
			if (mode != Mode.MINING && !s.isAir() && random.nextFloat() < 0.35f)
				s = char_(s, random);
			if (s != level.getBlockState(p))
				level.setBlock(p, s, Block.UPDATE_ALL);
			else
				level.neighborChanged(p, s.getBlock(), p);
			level.updateNeighborsAt(p, s.getBlock());
		}
		if (rimCursor < rim.size())
			return used;

		if (mode == Mode.INCENDIARY)
			spreadFire(random);
		finished = true;
		return used;
	}

	private static BlockState char_(BlockState s, RandomSource random) {
		if (s.is(Blocks.GRASS_BLOCK) || s.is(Blocks.DIRT) || s.is(Blocks.PODZOL) || s.is(Blocks.MYCELIUM))
			return Blocks.COARSE_DIRT.defaultBlockState();
		if (s.is(Blocks.STONE))
			return random.nextBoolean() ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
		if (s.is(Blocks.SAND))
			return Blocks.GRAVEL.defaultBlockState();
		if (s.is(BlockTags.LEAVES))
			return Blocks.AIR.defaultBlockState();
		return s;
	}

	private void spreadFire(RandomSource random) {
		int attempts = (int) (radius * radius * 8);
		double spread = radius * 3;
		for (int i = 0; i < attempts; i++) {
			BlockPos p = BlockPos.containing(center.x + random.nextGaussian() * spread / 2,
				center.y + random.nextInt(5) - 2, center.z + random.nextGaussian() * spread / 2);
			for (int dy = 0; dy < 4; dy++) {
				BlockPos q = p.below(dy);
				if (level.getBlockState(q).isAir() && BaseFireBlock.canBePlacedAt(level, q, Direction.UP)
					&& !level.getBlockState(q.below()).isAir()) {
					level.setBlockAndUpdate(q, BaseFireBlock.getState(level, q));
					break;
				}
			}
		}
	}

	@Override
	public boolean done() {
		return finished;
	}

	public Level level() {
		return level;
	}
}
