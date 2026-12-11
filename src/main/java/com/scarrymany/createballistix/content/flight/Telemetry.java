package com.scarrymany.createballistix.content.flight;

import com.scarrymany.createballistix.physics.FlightPhase;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;

/** The last flight data a rocket reported for its launch controller. */
public record Telemetry(int altitude, int speedMps, int fuelPercent, FlightPhase phase, int etaTicks, Result result,
						BlockPos position, long gameTime) {
	public enum Result {
		IN_FLIGHT, HIT, SELF_DESTRUCT, LOST, INTERCEPTED
	}

	public boolean active() {
		return result == Result.IN_FLIGHT;
	}

	public CompoundTag write() {
		CompoundTag tag = new CompoundTag();
		tag.putInt("Alt", altitude);
		tag.putInt("Speed", speedMps);
		tag.putInt("Fuel", fuelPercent);
		tag.putString("Phase", phase.name());
		tag.putInt("Eta", etaTicks);
		tag.putString("Result", result.name());
		tag.put("Pos", NbtUtils.writeBlockPos(position));
		tag.putLong("Time", gameTime);
		return tag;
	}

	public static Telemetry read(CompoundTag tag) {
		FlightPhase phase;
		Result result;
		try {
			phase = FlightPhase.valueOf(tag.getString("Phase"));
			result = Result.valueOf(tag.getString("Result"));
		} catch (IllegalArgumentException e) {
			phase = FlightPhase.BALLISTIC;
			result = Result.LOST;
		}
		return new Telemetry(tag.getInt("Alt"), tag.getInt("Speed"), tag.getInt("Fuel"), phase, tag.getInt("Eta"),
			result, NbtUtils.readBlockPos(tag, "Pos").orElse(BlockPos.ZERO), tag.getLong("Time"));
	}
}
