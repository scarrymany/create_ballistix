package com.scarrymany.createballistix.content.rocket;

import java.util.ArrayList;
import java.util.List;

import com.scarrymany.createballistix.physics.FlightConstants;
import com.scarrymany.createballistix.physics.RocketSpec;
import com.scarrymany.createballistix.physics.StageSpec;

import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A scanned rocket stack: segment states bottom first, fuel per segment, and what the validator found. Saved with the
 * rocket entity and sent to clients so they can draw the segments.
 */
public final class RocketBlueprint {
	public final List<BlockState> states;
	public final int[] fuel;
	/** Index of the first segment of each stage (bottom stage first); stage i ends below stageStart[i+1]. */
	public final List<Integer> stageStarts = new ArrayList<>();
	public final List<RocketError> errors = new ArrayList<>();
	public int warheadIndex = -1;
	public boolean hasNose;
	public boolean hasFins;
	public boolean hasGuidance;

	public RocketBlueprint(List<BlockState> states, int[] fuel) {
		this.states = states;
		this.fuel = fuel;
	}

	public int height() {
		return states.size();
	}

	public boolean valid() {
		return errors.isEmpty();
	}

	public WarheadType warhead() {
		if (warheadIndex < 0)
			return WarheadType.HIGH_EXPLOSIVE;
		return states.get(warheadIndex).getBlock() instanceof WarheadBlock wb ? wb.getType() : WarheadType.HIGH_EXPLOSIVE;
	}

	public int totalFuel() {
		int t = 0;
		for (int f : fuel)
			t += f;
		return t;
	}

	public SegmentRole role(int i) {
		return states.get(i).getBlock() instanceof IRocketSegment s ? s.getRole(states.get(i)) : SegmentRole.TANK;
	}

	public double dryMass(int i) {
		return states.get(i).getBlock() instanceof IRocketSegment s ? s.getDryMass(states.get(i)) : 1;
	}

	/** Builds the flight model's view. Solid propellant mass is accounted for by the stage spec, not the dry mass. */
	public RocketSpec toSpec(FlightConstants c) {
		List<StageSpec> stages = new ArrayList<>();
		int top = stageStarts.isEmpty() ? 0 : stageStarts.get(stageStarts.size() - 1);
		for (int s = 0; s < stageStarts.size(); s++) {
			int from = stageStarts.get(s);
			int to = s + 1 < stageStarts.size() ? stageStarts.get(s + 1) : firstPayloadIndex();
			double dry = 0;
			int fuelMb = 0;
			int engines = 0;
			int motors = 0;
			boolean separated = false;
			for (int i = from; i < to; i++) {
				SegmentRole r = role(i);
				switch (r) {
					case LIQUID_ENGINE -> {
						engines++;
						dry += dryMass(i);
					}
					case SOLID_MOTOR -> {
						motors++;
						dry += 2;
					}
					case TANK -> {
						fuelMb += fuel[i];
						dry += dryMass(i);
					}
					case SEPARATOR -> {
						separated = true;
						dry += dryMass(i);
					}
					default -> dry += dryMass(i);
				}
			}
			stages.add(new StageSpec(dry, fuelMb, engines, motors, separated));
		}
		double payload = 0;
		for (int i = firstPayloadIndex(); i < states.size(); i++)
			payload += dryMass(i);
		return new RocketSpec(stages, payload, hasNose, hasFins, hasGuidance, height());
	}

	/** First segment above the top stage (fins or the warhead). */
	public int firstPayloadIndex() {
		int i = stageStarts.isEmpty() ? 0 : stageStarts.get(stageStarts.size() - 1);
		while (i < states.size() && (role(i).isPropulsion() || role(i) == SegmentRole.TANK))
			i++;
		return i;
	}

	// ---- serialisation ----

	public CompoundTag write() {
		CompoundTag tag = new CompoundTag();
		ListTag list = new ListTag();
		for (BlockState s : states)
			list.add(NbtUtils.writeBlockState(s));
		tag.put("States", list);
		tag.putIntArray("Fuel", fuel);
		tag.putIntArray("Stages", stageStarts.stream().mapToInt(Integer::intValue).toArray());
		tag.putInt("Warhead", warheadIndex);
		tag.putBoolean("Nose", hasNose);
		tag.putBoolean("Fins", hasFins);
		tag.putBoolean("Guidance", hasGuidance);
		return tag;
	}

	public static RocketBlueprint read(CompoundTag tag, HolderGetter<Block> blocks) {
		ListTag list = tag.getList("States", Tag.TAG_COMPOUND);
		List<BlockState> states = new ArrayList<>();
		for (int i = 0; i < list.size(); i++)
			states.add(NbtUtils.readBlockState(blocks, list.getCompound(i)));
		int[] fuel = tag.getIntArray("Fuel");
		if (fuel.length != states.size())
			fuel = new int[states.size()];
		RocketBlueprint bp = new RocketBlueprint(states, fuel);
		for (int s : tag.getIntArray("Stages"))
			bp.stageStarts.add(s);
		bp.warheadIndex = tag.getInt("Warhead");
		bp.hasNose = tag.getBoolean("Nose");
		bp.hasFins = tag.getBoolean("Fins");
		bp.hasGuidance = tag.getBoolean("Guidance");
		return bp;
	}

	public void write(RegistryFriendlyByteBuf buf) {
		buf.writeVarInt(states.size());
		for (int i = 0; i < states.size(); i++) {
			buf.writeVarInt(Block.getId(states.get(i)));
			buf.writeVarInt(fuel[i]);
		}
		buf.writeVarInt(stageStarts.size());
		for (int s : stageStarts)
			buf.writeVarInt(s);
		buf.writeVarInt(warheadIndex + 1);
		buf.writeBoolean(hasNose);
		buf.writeBoolean(hasFins);
		buf.writeBoolean(hasGuidance);
	}

	public static RocketBlueprint read(RegistryFriendlyByteBuf buf) {
		int n = buf.readVarInt();
		List<BlockState> states = new ArrayList<>(n);
		int[] fuel = new int[n];
		for (int i = 0; i < n; i++) {
			states.add(Block.stateById(buf.readVarInt()));
			fuel[i] = buf.readVarInt();
		}
		RocketBlueprint bp = new RocketBlueprint(states, fuel);
		int s = buf.readVarInt();
		for (int i = 0; i < s; i++)
			bp.stageStarts.add(buf.readVarInt());
		bp.warheadIndex = buf.readVarInt() - 1;
		bp.hasNose = buf.readBoolean();
		bp.hasFins = buf.readBoolean();
		bp.hasGuidance = buf.readBoolean();
		return bp;
	}

	/** Copy of the segments from {@code from} upward (used when a stage separates). */
	public RocketBlueprint upperPart(int from) {
		List<BlockState> s = new ArrayList<>(states.subList(from, states.size()));
		int[] f = java.util.Arrays.copyOfRange(fuel, from, fuel.length);
		RocketBlueprint bp = new RocketBlueprint(s, f);
		for (int st : stageStarts)
			if (st >= from)
				bp.stageStarts.add(st - from);
		bp.warheadIndex = warheadIndex - from;
		bp.hasNose = hasNose;
		bp.hasFins = hasFins;
		bp.hasGuidance = hasGuidance;
		return bp;
	}

	public RocketBlueprint lowerPart(int to) {
		List<BlockState> s = new ArrayList<>(states.subList(0, to));
		int[] f = java.util.Arrays.copyOfRange(fuel, 0, to);
		RocketBlueprint bp = new RocketBlueprint(s, f);
		bp.stageStarts.add(0);
		return bp;
	}
}
