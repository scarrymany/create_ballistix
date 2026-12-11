package com.scarrymany.createballistix.content.launch;

import java.util.List;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.flight.RocketTracker;
import com.scarrymany.createballistix.content.flight.Telemetry;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class TelemetryReceiverBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	private final ControllerLink link = new ControllerLink();
	@Nullable
	private Telemetry telemetry;

	public TelemetryReceiverBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		setLazyTickRate(5);
	}

	@Override
	public void lazyTick() {
		super.lazyTick();
		if (level == null || level.isClientSide)
			return;
		LaunchControllerBlockEntity controller = link.resolve(level, worldPosition);
		Telemetry next = controller == null ? null
			: RocketTracker.telemetry(GlobalPos.of(level.dimension(), controller.getBlockPos()));
		if (next == null && controller != null && controller.isCountingDown())
			next = controller.countdownTelemetry();
		if (next != telemetry) {
			telemetry = next;
			sendData();
		}
	}

	@Nullable
	public Telemetry getTelemetry() {
		return telemetry;
	}

	public boolean isLinked() {
		return level != null && link.resolve(level, worldPosition) != null;
	}

	@Nullable
	public LaunchControllerBlockEntity getController() {
		return link.resolve(level, worldPosition);
	}

	/** Lines shown on Display Link targets and in the goggles. */
	public static List<Component> describe(@Nullable Telemetry t) {
		if (t == null)
			return List.of(CreateBallistix.lang().translate("telemetry.no_data").component());
		return List.of(
			CreateBallistix.lang().translate("telemetry.phase",
				CreateBallistix.lang().translate("phase." + t.phase().name().toLowerCase(java.util.Locale.ROOT)).component()).component(),
			CreateBallistix.lang().translate("telemetry.altitude", t.altitude()).component(),
			CreateBallistix.lang().translate("telemetry.speed", t.speedMps()).component(),
			CreateBallistix.lang().translate("telemetry.fuel", t.fuelPercent()).component(),
			t.etaTicks() >= 0 ? CreateBallistix.lang().translate("telemetry.eta", t.etaTicks() / 20).component()
				: CreateBallistix.lang().translate("telemetry.eta_unknown").component(),
			CreateBallistix.lang().translate("telemetry.result." + t.result().name().toLowerCase(java.util.Locale.ROOT))
				.component());
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CreateBallistix.lang().translate("gui.goggles.telemetry").forGoggles(tooltip);
		if (!isLinked()) {
			CreateBallistix.lang().translate("gui.goggles.not_linked").style(ChatFormatting.RED).forGoggles(tooltip, 1);
			return true;
		}
		for (Component line : describe(telemetry))
			tooltip.add(Component.literal("     ").append(line.copy().withStyle(ChatFormatting.GRAY)));
		return true;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		link.write(tag);
		if (telemetry != null)
			tag.put("Telemetry", telemetry.write());
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		link.read(tag);
		telemetry = tag.contains("Telemetry") ? Telemetry.read(tag.getCompound("Telemetry")) : null;
	}
}
