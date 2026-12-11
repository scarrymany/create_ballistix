package com.scarrymany.createballistix.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.TreeSet;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.client.drone.DroneFeed;
import com.scarrymany.createballistix.content.drone.DroneChannel;
import com.scarrymany.createballistix.content.drone.DroneEntity;
import com.scarrymany.createballistix.content.drone.DroneLink;
import com.scarrymany.createballistix.content.drone.DroneMode;
import com.scarrymany.createballistix.content.drone.DroneTabletItem;
import com.scarrymany.createballistix.content.equipment.TargetDesignatorItem;
import com.scarrymany.createballistix.network.DroneCommandPacket;
import com.scarrymany.createballistix.network.TabletChannelPacket;
import com.scarrymany.createballistix.registry.CBDataComponents;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The tablet's ground-station screen: tune a channel, see what transmits on it and around it, send the drone
 * commands and switch to its camera.
 */
public class DroneTabletScreen extends Screen {
	private static final int W = 276, H = 208;
	private static final int BEZEL = 0xFF1C1E21, SCREEN = 0xFF0B1610, FRAME = 0xFF3A3F45;
	private static final int TEXT = 0xFFB8F5C0, DIM = 0xFF5E8A66, ALERT = 0xFFFF6A5A, ACCENT = 0xFFE8C470;
	private static final int SCAN_INTERVAL = 10;
	private static final int LINE = 11;

	private final InteractionHand hand;
	private int channel;
	private int left, top;
	@Nullable
	private DroneEntity drone;
	private float droneSignal;
	private final List<Integer> detected = new ArrayList<>();
	private final List<Button> bandButtons = new ArrayList<>(), numberButtons = new ArrayList<>();
	private final List<Button> droneButtons = new ArrayList<>();
	private final List<Button> detectedButtons = new ArrayList<>();
	private EditBox x, y, z;

	public DroneTabletScreen(InteractionHand hand) {
		super(Component.translatable("item.create_ballistix.drone_tablet"));
		this.hand = hand;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		channel = tablet().map(DroneTabletItem::getChannel).orElse(DroneChannel.DEFAULT);
		bandButtons.clear();
		numberButtons.clear();
		droneButtons.clear();
		detectedButtons.clear();

		for (int b = 0; b < DroneChannel.bandCount(); b++) {
			int band = b;
			bandButtons.add(addRenderableWidget(Button.builder(Component.literal(String.valueOf(DroneChannel.bandLetter(b))),
				btn -> tune(DroneChannel.index(band, channel % DroneChannel.PER_BAND))).bounds(left + 12 + b * 18, top + 40, 16, 14)
				.build()));
		}
		for (int n = 0; n < DroneChannel.PER_BAND; n++) {
			int number = n;
			numberButtons.add(addRenderableWidget(Button.builder(Component.literal(String.valueOf(n + 1)),
				btn -> tune(DroneChannel.index(DroneChannel.band(channel), number)))
				.bounds(left + 108 + n * 18, top + 40, 16, 14).build()));
		}

		int row = top + H - 62;
		droneButtons.add(button("camera", left + 12, row, 60, this::camera));
		droneButtons.add(button("surveil", left + 76, row, 60,
			() -> send(DroneEntity.Command.SURVEIL, null)));
		droneButtons.add(button("return", left + 140, row, 60, () -> send(DroneEntity.Command.RETURN, null)));
		droneButtons.add(button("land", left + 204, row, 60, () -> send(DroneEntity.Command.LAND, null)));

		int strikeRow = top + H - 40;
		x = coordinate(left + 24, strikeRow);
		y = coordinate(left + 74, strikeRow);
		z = coordinate(left + 124, strikeRow);
		addRenderableWidget(Button.builder(Component.literal("◎"), b -> fromDesignator())
			.tooltip(Tooltip.create(Component.translatable("create_ballistix.tablet.from_designator")))
			.bounds(left + 172, strikeRow, 20, 16).build());
		droneButtons.add(button("strike", left + 196, strikeRow, 68, this::strike));

		for (int i = 0; i < 4; i++) {
			int slot = i;
			detectedButtons.add(addRenderableWidget(Button.builder(Component.empty(), b -> tuneDetected(slot))
				.bounds(left + 196, top + 74 + i * 15, 68, 13).build()));
		}
		scan();
	}

	private Button button(String key, int bx, int by, int bw, Runnable action) {
		return addRenderableWidget(Button.builder(Component.translatable("create_ballistix.tablet." + key),
			b -> action.run()).bounds(bx, by, bw, 16).build());
	}

	private EditBox coordinate(int bx, int by) {
		EditBox e = new EditBox(font, bx, by, 46, 16, Component.empty());
		e.setMaxLength(8);
		e.setFilter(s -> s.isEmpty() || s.matches("-?\\d*"));
		return addRenderableWidget(e);
	}

	private Optional<ItemStack> tablet() {
		if (minecraft == null || minecraft.player == null)
			return Optional.empty();
		ItemStack stack = minecraft.player.getItemInHand(hand);
		return stack.getItem() instanceof DroneTabletItem ? Optional.of(stack) : Optional.empty();
	}

	private void tune(int newChannel) {
		channel = DroneChannel.clamp(newChannel);
		PacketDistributor.sendToServer(new TabletChannelPacket(hand, channel));
		tablet().ifPresent(s -> s.set(CBDataComponents.TABLET_CHANNEL.get(), channel));
		scan();
	}

	private void tuneDetected(int slot) {
		if (slot < detected.size())
			tune(detected.get(slot));
	}

	private void scan() {
		LocalPlayer player = minecraft == null ? null : minecraft.player;
		if (player == null)
			return;
		drone = DroneFeed.strongest(player, channel).orElse(null);
		double range = DroneFeed.linkRange();
		droneSignal = drone == null ? 0 : DroneLink.signal(player.level(), player.getEyePosition(), drone.position(), range);

		TreeSet<Integer> found = new TreeSet<>();
		for (DroneEntity d : player.level().getEntitiesOfClass(DroneEntity.class, player.getBoundingBox().inflate(range)))
			if (d.getChannel() != channel
				&& DroneLink.signal(player.level(), player.getEyePosition(), d.position(), range) > 0)
				found.add(d.getChannel());
		detected.clear();
		detected.addAll(found);
		for (int i = 0; i < detectedButtons.size(); i++) {
			Button b = detectedButtons.get(i);
			b.visible = i < detected.size();
			if (b.visible)
				b.setMessage(Component.literal(DroneChannel.label(detected.get(i)) + " " + DroneChannel.mhz(detected.get(i))));
		}
		for (Button b : droneButtons)
			b.active = drone != null;
		for (int i = 0; i < bandButtons.size(); i++)
			bandButtons.get(i).active = i != DroneChannel.band(channel);
		for (int i = 0; i < numberButtons.size(); i++)
			numberButtons.get(i).active = i != channel % DroneChannel.PER_BAND;
	}

	private void send(DroneEntity.Command command, @Nullable BlockPos point) {
		if (drone == null)
			return;
		PacketDistributor.sendToServer(new DroneCommandPacket(drone.getId(), command, Optional.ofNullable(point)));
	}

	private void camera() {
		if (drone == null)
			return;
		DroneFeed.connect(drone, channel);
		onClose();
	}

	@Nullable
	private BlockPos typedTarget() {
		try {
			return new BlockPos(Integer.parseInt(x.getValue()), Integer.parseInt(y.getValue()),
				Integer.parseInt(z.getValue()));
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private void strike() {
		BlockPos target = typedTarget();
		if (target == null) {
			for (EditBox e : List.of(x, y, z))
				e.setTextColor(ALERT);
			return;
		}
		send(DroneEntity.Command.STRIKE, target);
	}

	private void fromDesignator() {
		if (minecraft == null || minecraft.player == null)
			return;
		for (ItemStack stack : minecraft.player.getInventory().items) {
			if (!(stack.getItem() instanceof TargetDesignatorItem))
				continue;
			GlobalPos mark = stack.get(CBDataComponents.DESIGNATED_TARGET.get());
			if (mark == null || !mark.dimension().equals(minecraft.player.level().dimension()))
				continue;
			x.setValue(String.valueOf(mark.pos().getX()));
			y.setValue(String.valueOf(mark.pos().getY()));
			z.setValue(String.valueOf(mark.pos().getZ()));
			for (EditBox e : List.of(x, y, z))
				e.setTextColor(0xFFE0E0E0);
			return;
		}
		minecraft.player.displayClientMessage(Component.translatable("create_ballistix.tablet.no_designator"), true);
	}

	@Override
	public void tick() {
		if (tablet().isEmpty()) {
			onClose();
			return;
		}
		if (minecraft != null && minecraft.level != null && minecraft.level.getGameTime() % SCAN_INTERVAL == 0)
			scan();
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
		super.renderBackground(g, mouseX, mouseY, partialTicks);
		g.fill(left - 2, top - 2, left + W + 2, top + H + 2, FRAME);
		g.fill(left, top, left + W, top + H, BEZEL);
		g.fill(left + 6, top + 6, left + W - 6, top + H - 6, SCREEN);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
		super.render(g, mouseX, mouseY, partialTicks);
		g.drawString(font, title, left + 12, top + 11, ACCENT, false);
		String tuned = DroneChannel.label(channel) + "  " + DroneChannel.mhz(channel) + " MHz";
		g.drawString(font, tuned, left + W - 12 - font.width(tuned), top + 11, TEXT, false);
		g.drawString(font, Component.translatable("create_ballistix.tablet.band"), left + 12, top + 29, DIM, false);
		g.drawString(font, Component.translatable("create_ballistix.tablet.channel"), left + 108, top + 29, DIM, false);

		int y0 = top + 62;
		g.drawString(font, Component.translatable("create_ballistix.tablet.detected"), left + 196, y0, DIM, false);
		if (detected.isEmpty())
			g.drawString(font, "-", left + 196, y0 + 14, DIM, false);

		if (drone == null) {
			g.drawString(font, Component.translatable("create_ballistix.tablet.no_signal"), left + 12, y0, ALERT, false);
		} else {
			int line = 0;
			row(g, y0 + line++ * LINE, "signal", Math.round(droneSignal * 100) + "%");
			row(g, y0 + line++ * LINE, "battery", Math.round(drone.getBattery() * 100) + "%");
			row(g, y0 + line++ * LINE, "mode",
				Component.translatable("create_ballistix.drone.mode." + drone.getMode().key()).getString());
			row(g, y0 + line++ * LINE, "altitude", Math.round(drone.altitude()) + " m");
			row(g, y0 + line++ * LINE, "distance", Math.round(drone.distanceTo(minecraft.player)) + " m");
			row(g, y0 + line * LINE, "warhead", drone.getWarhead() == null
				? Component.translatable("create_ballistix.tablet.none").getString()
				: Component.translatable("block.create_ballistix." + drone.getWarhead().getSerializedName() + "_warhead")
					.getString());
		}

		int strikeRow = top + H - 40;
		g.drawString(font, "X", left + 14, strikeRow + 4, DIM, false);
		g.drawString(font, "Y", left + 64, strikeRow + 4, DIM, false);
		g.drawString(font, "Z", left + 114, strikeRow + 4, DIM, false);
		g.drawString(font, Component.translatable("create_ballistix.tablet.help"), left + 12, top + H - 18, DIM, false);
		if (drone != null && drone.getMode() == DroneMode.STRIKE)
			drone.getTarget().ifPresent(t -> g.drawString(font, String.format(Locale.ROOT, "%s %d %d %d",
				Component.translatable("create_ballistix.tablet.strike_target").getString(), t.getX(), t.getY(), t.getZ()),
				left + 12, top + H - 76, ALERT, false));
	}

	private void row(GuiGraphics g, int ry, String key, String value) {
		g.drawString(font, Component.translatable("create_ballistix.tablet." + key), left + 12, ry, DIM, false);
		g.drawString(font, value, left + 90, ry, TEXT, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
