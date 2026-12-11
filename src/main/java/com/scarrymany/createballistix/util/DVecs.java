package com.scarrymany.createballistix.util;

import com.scarrymany.createballistix.physics.DVec;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

/** Conversions between the pure-Java flight vectors and Minecraft types (kept out of the physics package). */
public final class DVecs {
	/** Centre of the top face of a block: where a rocket aimed at that block should land. */
	public static DVec of(BlockPos pos) {
		return new DVec(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5);
	}

	public static DVec of(Vec3 v) {
		return new DVec(v.x, v.y, v.z);
	}

	public static Vec3 vec(DVec v) {
		return new Vec3(v.x(), v.y(), v.z());
	}

	public static CompoundTag write(DVec v) {
		CompoundTag tag = new CompoundTag();
		tag.putDouble("X", v.x());
		tag.putDouble("Y", v.y());
		tag.putDouble("Z", v.z());
		return tag;
	}

	public static DVec read(CompoundTag tag) {
		return new DVec(tag.getDouble("X"), tag.getDouble("Y"), tag.getDouble("Z"));
	}

	private DVecs() {}
}
