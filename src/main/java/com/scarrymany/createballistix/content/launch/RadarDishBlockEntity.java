package com.scarrymany.createballistix.content.launch;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.flight.RocketEntity;
import com.scarrymany.createballistix.content.flight.RocketTracker;
import com.scarrymany.createballistix.registry.CBSounds;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class RadarDishBlockEntity extends KineticBlockEntity {
	public record Contact(int distance, int altitude, int etaSeconds, boolean incoming) {}

	public static final int MAX_CONTACTS = 8;

	private final List<Contact> contacts = new ArrayList<>();
	private int signal;
	private int range;

	public RadarDishBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		setLazyTickRate(5);
	}

	public int currentRange() {
		float rpm = Math.abs(getSpeed());
		if (rpm < CBConfigs.server().radarMinRpm.get())
			return 0;
		return Math.min(64 + Mth.floor(rpm * 2), CBConfigs.server().radarMaxRange.get());
	}

	@Override
	public void lazyTick() {
		super.lazyTick();
		if (level == null || level.isClientSide)
			return;
		int r = currentRange();
		List<Contact> found = new ArrayList<>();
		Vec3 here = Vec3.atCenterOf(worldPosition);
		if (r > 0) {
			for (RocketEntity rocket : RocketTracker.in(level)) {
				double d = rocket.position().distanceTo(here);
				if (d > r)
					continue;
				Vec3 rel = here.subtract(rocket.position());
				double closing = rocket.getDeltaMovement().dot(rel.normalize());
				int eta = closing > 0.05 ? (int) (d / closing / 20) : -1;
				found.add(new Contact((int) d, (int) rocket.getY(), eta, closing > 0));
			}
		}
		found.sort(Comparator.comparingInt(Contact::distance));
		while (found.size() > MAX_CONTACTS)
			found.removeLast();

		int nextSignal = found.isEmpty() ? 0 : Mth.clamp(15 - (int) (14f * found.getFirst().distance() / r), 1, 15);
		boolean changed = nextSignal != signal || r != range || !found.equals(contacts);
		if (found.size() > contacts.size())
			level.playSound(null, worldPosition, CBSounds.RADAR_PING.get(), SoundSource.BLOCKS, 1, 1);
		contacts.clear();
		contacts.addAll(found);
		range = r;
		if (nextSignal != signal) {
			signal = nextSignal;
			level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
		}
		if (changed)
			sendData();
	}

	public int getSignal() {
		return signal;
	}

	public List<Contact> getContacts() {
		return contacts;
	}

	public int getRange() {
		return range;
	}

	public List<Component> describe() {
		List<Component> lines = new ArrayList<>();
		if (range == 0) {
			lines.add(CreateBallistix.lang().translate("radar.too_slow").component());
			return lines;
		}
		if (contacts.isEmpty()) {
			lines.add(CreateBallistix.lang().translate("radar.clear", range).component());
			return lines;
		}
		for (Contact c : contacts)
			lines.add(CreateBallistix.lang().translate(c.etaSeconds() >= 0 ? "radar.contact_eta" : "radar.contact",
				c.distance(), c.altitude(), c.etaSeconds()).component());
		return lines;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		boolean added = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		CreateBallistix.lang().translate("gui.goggles.radar").forGoggles(tooltip);
		for (Component line : describe())
			tooltip.add(Component.literal("     ").append(line.copy().withStyle(ChatFormatting.GRAY)));
		return true;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putInt("Signal", signal);
		tag.putInt("Range", range);
		ListTag list = new ListTag();
		for (Contact c : contacts) {
			CompoundTag t = new CompoundTag();
			t.putInt("D", c.distance());
			t.putInt("A", c.altitude());
			t.putInt("E", c.etaSeconds());
			t.putBoolean("I", c.incoming());
			list.add(t);
		}
		tag.put("Contacts", list);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		signal = tag.getInt("Signal");
		range = tag.getInt("Range");
		contacts.clear();
		for (Tag t : tag.getList("Contacts", Tag.TAG_COMPOUND)) {
			CompoundTag c = (CompoundTag) t;
			contacts.add(new Contact(c.getInt("D"), c.getInt("A"), c.getInt("E"), c.getBoolean("I")));
		}
	}
}
