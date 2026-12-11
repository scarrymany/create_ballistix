package com.scarrymany.createballistix.content.drone;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Radio link between a tablet and a drone. The same model runs on the server (failsafe: a drone that loses its
 * pilot flies home) and on the client (picture quality), so what the pilot sees matches what the drone does.
 */
public final class DroneLink {
	/** Fraction of the signal that gets through one solid block. */
	private static final float BLOCK_PASS = 0.8f;
	/** Fraction that gets through one block of water. */
	private static final float WATER_PASS = 0.55f;
	private static final int MAX_SAMPLES = 512;
	/**
	 * Noise a jammer puts into a drone right next to it; with 1.5 a drone loses its link inside about the inner 60%
	 * of the jammer's radius and gets a broken-up picture further out.
	 */
	private static final float JAM_POWER = 1.5f;

	/**
	 * Link quality 0..1 from {@code from} to {@code to}: falls with the square of the distance to nothing at
	 * {@code range}, and every block in the way absorbs part of what is left.
	 */
	public static float signal(Level level, Vec3 from, Vec3 to, double range) {
		double distance = from.distanceTo(to);
		if (distance >= range)
			return 0;
		double f = distance / range;
		float jam = jamming(level, to);
		if (jam >= 1)
			return 0;
		return (float) ((1 - f * f) * (1 - jam) * obstruction(level, from, to, distance));
	}

	/** Noise from Drone Jammers reaching a drone at {@code at}: 0 is none, 1 or more cuts the link. */
	public static float jamming(Level level, Vec3 at) {
		float sum = 0;
		for (DroneJammerBlockEntity jammer : DroneJammerBlockEntity.in(level)) {
			double r = jammer.currentRange();
			if (r > 0)
				sum += JAM_POWER * strength(jammer.center().distanceTo(at), r);
		}
		return sum;
	}

	/** Strength of a transmitter at {@code distance}, before obstruction; used for interference. */
	public static float strength(double distance, double range) {
		if (distance >= range)
			return 0;
		double f = distance / range;
		return (float) (1 - f * f);
	}

	private static double obstruction(Level level, Vec3 from, Vec3 to, double distance) {
		int samples = Math.min(MAX_SAMPLES, Mth.ceil(distance));
		if (samples == 0)
			return 1;
		Vec3 step = to.subtract(from).scale(1.0 / samples);
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		long last = Long.MIN_VALUE;
		double pass = 1;
		// the end samples sit inside the drone and the player, not in the way
		for (int i = 1; i < samples; i++) {
			pos.set(from.x + step.x * i, from.y + step.y * i, from.z + step.z * i);
			long key = pos.asLong();
			if (key == last)
				continue;
			last = key;
			if (!level.isLoaded(pos))
				continue;
			BlockState state = level.getBlockState(pos);
			if (!state.getFluidState().isEmpty())
				pass *= WATER_PASS;
			else if (state.isCollisionShapeFullBlock(level, pos))
				pass *= BLOCK_PASS;
		}
		return pass;
	}

	/**
	 * How strongly other drones near the receiver at {@code at} bleed into channel {@code tuned}; 0 is a clean
	 * channel, 1 or more drowns the picture.
	 */
	public static float interference(Level level, Vec3 at, int tuned, @Nullable DroneEntity except, double range) {
		float sum = 0;
		for (DroneEntity other : level.getEntitiesOfClass(DroneEntity.class, new AABB(at, at).inflate(range))) {
			if (other == except || !other.getMode().powered())
				continue;
			float overlap = DroneChannel.overlap(tuned, other.getChannel());
			if (overlap > 0)
				sum += overlap * strength(other.position().distanceTo(at), range);
		}
		return sum;
	}

	private DroneLink() {}
}
