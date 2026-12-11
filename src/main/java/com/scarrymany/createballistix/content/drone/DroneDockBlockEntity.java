package com.scarrymany.createballistix.content.drone;

import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.config.CBServerConfig;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Holds the package waiting to be sent and the last drop point; finds the drone standing on the pad. Turned by a shaft
 * from below it also speeds up charging.
 */
public class DroneDockBlockEntity extends KineticBlockEntity {
	/** Closer than this the drone would drop the package on its own pad. */
	public static final int MIN_DISTANCE = 8;
	/** Every this many RPM on the shaft adds one more plain charge rate, so 64 RPM charges three times as fast. */
	public static final float RPM_PER_RATE = 32;
	/** Most a shaft can speed charging up, at 256 RPM. */
	public static final float MAX_MULTIPLIER = 9;

	private ItemStack cargo = ItemStack.EMPTY;
	@Nullable
	private BlockPos target;

	public DroneDockBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
	}

	/** How many times faster than lying on the ground a drone on this pad charges right now. */
	public float chargeMultiplier() {
		return chargeMultiplier(getSpeed(), isOverStressed());
	}

	/** {@link #chargeMultiplier()} for a shaft speed; an overstressed network gives no boost. Plain Java for tests. */
	public static float chargeMultiplier(float rpm, boolean overstressed) {
		if (overstressed)
			return 1;
		return Math.min(MAX_MULTIPLIER, 1 + Math.abs(rpm) / RPM_PER_RATE);
	}

	public ItemStack getCargo() {
		return cargo;
	}

	/** Drop point as X and Z; Y is unused, the drone finds the ground there itself. */
	public Optional<BlockPos> getTarget() {
		return Optional.ofNullable(target);
	}

	/** A landed drone standing on this pad, if there is one. */
	@Nullable
	public DroneEntity findDrone() {
		if (level == null)
			return null;
		AABB above = new AABB(worldPosition).expandTowards(0, 1, 0);
		return level.getEntitiesOfClass(DroneEntity.class, above, d -> d.getMode() == DroneMode.LANDED).stream()
			.findFirst().orElse(null);
	}

	public void insert(Player player, ItemStack held) {
		if (!cargo.isEmpty()) {
			tell(player, "dock.already_loaded", ChatFormatting.RED);
			return;
		}
		cargo = held.copyWithCount(1);
		held.consume(1, player);
		playSound(SoundEvents.ITEM_FRAME_ADD_ITEM);
		notifyUpdate();
	}

	public void takeOut(Player player) {
		if (cargo.isEmpty())
			return;
		player.getInventory().placeItemBackInInventory(cargo);
		cargo = ItemStack.EMPTY;
		playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM);
		notifyUpdate();
	}

	public void dropCargo() {
		if (level == null || cargo.isEmpty())
			return;
		Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
			worldPosition.getZ() + 0.5, cargo);
		cargo = ItemStack.EMPTY;
	}

	/** Stores the drop point and sends the drone, or tells the player what is missing. */
	public void launch(ServerPlayer player, int x, int z) {
		target = new BlockPos(x, worldPosition.getY(), z);
		notifyUpdate();
		CBServerConfig cfg = CBConfigs.server();
		String problem = problem(cfg);
		if (problem != null) {
			tell(player, "dock." + problem, ChatFormatting.RED, cfg.droneCargoRange.get(),
				Math.round(DroneEntity.deliveryCost(distance(), cfg) * 100));
			return;
		}
		DroneEntity drone = findDrone();
		Vec3 point = new Vec3(x + 0.5, worldPosition.getY(), z + 0.5);
		if (drone == null || !drone.deliver(cargo, point, worldPosition.above(), player.getUUID()))
			return;
		tell(player, "dock.sent", ChatFormatting.GREEN, Math.round(distance()));
		cargo = ItemStack.EMPTY;
		notifyUpdate();
	}

	/** What stops a launch right now (a key under {@code dock.}), or null if the drone can go. */
	@Nullable
	public String problem(CBServerConfig cfg) {
		return problem(findDrone(), cargo, target == null ? -1 : distance(), cfg);
	}

	/**
	 * What stops {@code drone} carrying {@code cargo} {@code distance} blocks (negative: no drop point yet), as a key
	 * under {@code dock.}; null if nothing does. Shared with the dock's screen, which checks as the player types.
	 */
	@Nullable
	public static String problem(@Nullable DroneEntity drone, ItemStack cargo, double distance, CBServerConfig cfg) {
		if (cargo.isEmpty())
			return "no_package";
		if (drone == null)
			return "no_drone";
		if (drone.getWarhead() != null)
			return "drone_armed";
		if (distance < 0)
			return "no_target";
		if (distance < MIN_DISTANCE)
			return "too_close";
		if (distance > cfg.droneCargoRange.get())
			return "too_far";
		if (drone.getBattery() < DroneEntity.deliveryCost(distance, cfg))
			return "low_battery";
		return null;
	}

	/** Horizontal distance to the drop point, 0 without one. */
	public double distance() {
		if (target == null)
			return 0;
		double dx = target.getX() + 0.5 - (worldPosition.getX() + 0.5);
		double dz = target.getZ() + 0.5 - (worldPosition.getZ() + 0.5);
		return Math.sqrt(dx * dx + dz * dz);
	}

	private void tell(Player player, String key, ChatFormatting style, Object... args) {
		player.displayClientMessage(CreateBallistix.lang().translate(key, args).component().withStyle(style), true);
	}

	private void playSound(SoundEvent sound) {
		if (level != null)
			level.playSound(null, worldPosition, sound, SoundSource.BLOCKS, 1, 1);
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CreateBallistix.lang().translate("gui.goggles.drone_dock").forGoggles(tooltip);
		CreateBallistix.lang().translate("dock.charge_rate", String.format(java.util.Locale.ROOT, "%.1f", chargeMultiplier()))
			.style(getSpeed() == 0 ? ChatFormatting.DARK_GRAY : ChatFormatting.YELLOW).forGoggles(tooltip, 1);
		DroneEntity drone = findDrone();
		if (drone != null)
			CreateBallistix.lang().translate("dock.drone_battery", Math.round(drone.getBattery() * 100))
				.style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		if (cargo.isEmpty())
			CreateBallistix.lang().translate("dock.empty").style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		else
			CreateBallistix.lang().add(cargo.getHoverName().copy()).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
		if (target != null)
			CreateBallistix.lang().text(target.getX() + " / " + target.getZ()).style(ChatFormatting.AQUA)
				.forGoggles(tooltip, 1);
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		return true;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		if (!cargo.isEmpty())
			tag.put("Cargo", cargo.save(registries));
		if (target != null) {
			tag.putInt("TargetX", target.getX());
			tag.putInt("TargetZ", target.getZ());
		}
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		cargo = ItemStack.parseOptional(registries, tag.getCompound("Cargo"));
		target = tag.contains("TargetX")
			? new BlockPos(tag.getInt("TargetX"), worldPosition.getY(), tag.getInt("TargetZ")) : null;
	}
}
