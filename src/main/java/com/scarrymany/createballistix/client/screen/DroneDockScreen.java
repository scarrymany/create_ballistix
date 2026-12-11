package com.scarrymany.createballistix.client.screen;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.config.CBServerConfig;
import com.scarrymany.createballistix.content.drone.DroneDockBlockEntity;
import com.scarrymany.createballistix.content.drone.DroneEntity;
import com.scarrymany.createballistix.network.DockLaunchPacket;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The dock's screen: what stands on the pad and what is in the cradle, the drop point, how far it is and how much
 * battery the round trip takes. The server re-checks everything when "Send" is pressed.
 */
public class DroneDockScreen extends Screen {
	private static final int W = 230, H = 150;
	private static final int BEZEL = 0xFF1C1E21, PANEL = 0xFF14181C, FRAME = 0xFF3A3F45;
	private static final int TEXT = 0xFFE6E6E6, DIM = 0xFF8A8A8A, ALERT = 0xFFFF6A5A, GOOD = 0xFF9EE6A0,
		ACCENT = 0xFFE8C470;
	private static final double MAX_REACH_SQR = 64;
	private static final int LINE = 13;
	private static final String KEY = "create_ballistix.dock.";

	private final DroneDockBlockEntity be;
	private EditBox x, z;
	private int left, top;

	public DroneDockScreen(DroneDockBlockEntity be) {
		super(Component.translatable("block.create_ballistix.drone_dock"));
		this.be = be;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		int row = top + H - 30;
		x = coordinate(left + 24, row);
		z = coordinate(left + 90, row);
		be.getTarget().ifPresent(t -> {
			x.setValue(String.valueOf(t.getX()));
			z.setValue(String.valueOf(t.getZ()));
		});
		addRenderableWidget(Button.builder(Component.translatable(KEY + "send"), b -> send())
			.bounds(left + W - 82, row, 70, 16).build());
	}

	private EditBox coordinate(int bx, int by) {
		EditBox e = new EditBox(font, bx, by, 54, 16, Component.empty());
		e.setMaxLength(9);
		e.setFilter(s -> s.isEmpty() || s.matches("-?\\d*"));
		return addRenderableWidget(e);
	}

	@Nullable
	private Integer parse(EditBox box) {
		try {
			return Integer.parseInt(box.getValue().trim());
		} catch (NumberFormatException e) {
			return null;
		}
	}

	private void send() {
		Integer tx = parse(x), tz = parse(z);
		if (tx == null || tz == null) {
			x.setTextColor(ALERT);
			z.setTextColor(ALERT);
			return;
		}
		PacketDistributor.sendToServer(new DockLaunchPacket(be.getBlockPos(), tx, tz));
	}

	/** Distance to the typed drop point, or -1 while it is incomplete. */
	private double typedDistance() {
		Integer tx = parse(x), tz = parse(z);
		if (tx == null || tz == null)
			return -1;
		double dx = tx - be.getBlockPos().getX(), dz = tz - be.getBlockPos().getZ();
		return Math.sqrt(dx * dx + dz * dz);
	}

	@Override
	public void tick() {
		if (be.isRemoved() || minecraft == null || minecraft.player == null
			|| minecraft.player.distanceToSqr(be.getBlockPos().getCenter()) > MAX_REACH_SQR)
			onClose();
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
		super.renderBackground(g, mouseX, mouseY, partialTicks);
		g.fill(left - 2, top - 2, left + W + 2, top + H + 2, FRAME);
		g.fill(left, top, left + W, top + H, BEZEL);
		g.fill(left + 6, top + 6, left + W - 6, top + H - 6, PANEL);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
		super.render(g, mouseX, mouseY, partialTicks);
		g.drawString(font, title, left + 12, top + 12, ACCENT, false);

		DroneEntity drone = be.findDrone();
		ItemStack cargo = be.getCargo();
		double distance = typedDistance();
		CBServerConfig cfg = CBConfigs.serverLoaded() ? CBConfigs.server() : null;
		float needed = cfg == null || distance < 0 ? 0 : DroneEntity.deliveryCost(distance, cfg);

		int y = top + 30;
		row(g, "drone", drone == null ? Component.translatable(KEY + "none")
			: Component.translatable(KEY + "battery", Math.round(drone.getBattery() * 100)), drone == null ? ALERT : TEXT, y);
		row(g, "package", cargo.isEmpty() ? Component.translatable(KEY + "none") : cargo.getHoverName(),
			cargo.isEmpty() ? ALERT : TEXT, y + LINE);
		row(g, "distance", distance < 0 ? Component.literal("-")
			: Component.translatable(KEY + "blocks", Math.round(distance)), TEXT, y + 2 * LINE);
		row(g, "needed", distance < 0 ? Component.literal("-")
			: Component.literal(Math.round(needed * 100) + "%"), TEXT, y + 3 * LINE);

		if (cfg != null) {
			String problem = DroneDockBlockEntity.problem(drone, cargo, distance, cfg);
			g.drawString(font, Component.translatable(KEY + (problem == null ? "ready" : problem),
				cfg.droneCargoRange.get(), Math.round(needed * 100)), left + 12, y + 4 * LINE + 4,
				problem == null ? GOOD : ALERT, false);
		}

		int fieldRow = top + H - 30;
		g.drawString(font, "X", left + 14, fieldRow + 4, DIM, false);
		g.drawString(font, "Z", left + 80, fieldRow + 4, DIM, false);
	}

	private void row(GuiGraphics g, String key, Component value, int color, int y) {
		g.drawString(font, Component.translatable(KEY + key), left + 12, y, DIM, false);
		g.drawString(font, value, left + 100, y, color, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
