package com.scarrymany.createballistix.client.drone;

import java.util.Locale;

import com.scarrymany.createballistix.content.drone.DroneChannel;
import com.scarrymany.createballistix.content.drone.DroneEntity;
import com.scarrymany.createballistix.content.drone.DroneMode;
import com.scarrymany.createballistix.content.rocket.WarheadType;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * On-screen display drawn over the drone camera, laid out like an analogue FPV OSD: link and channel top left,
 * heading top centre, battery bottom left, altitude and speed bottom right. The overlay is generated on board,
 * so it breaks up together with the picture when the signal goes.
 */
public final class DroneOsd {
	private static final int WHITE = 0xFFFFF5DB, WARN = 0xFFFFC85E, ALERT = 0xFFFF7258, OK = 0xFF9DDECE;
	private static final int MARGIN = 8, LINE = 11;
	private static final float BATTERY_EMPTY_V = 13.2f, BATTERY_SPAN_V = 3.6f;
	private static final float WEAK_SIGNAL = 0.35f, LOW_BATTERY = 0.2f;
	private static final double TICKS_PER_SECOND = 20;
	private static final String[] COMPASS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

	public static void render(GuiGraphics g, DeltaTracker delta) {
		if (!DroneFeed.active())
			return;
		Minecraft mc = Minecraft.getInstance();
		Font font = mc.font;
		int w = g.guiWidth(), h = g.guiHeight();
		DroneEntity drone = DroneFeed.drone();
		boolean blink = DroneFeed.connectedTicks() / 8 % 2 == 0;

		if (drone == null || DroneFeed.lost() || DroneFeed.snow() > 0.6f) {
			if (blink)
				g.drawCenteredString(font, Component.translatable("create_ballistix.osd.no_signal"), w / 2, h / 2 - 4,
					ALERT);
			return;
		}
		float partial = delta.getGameTimeDeltaPartialTick(false);

		// --- top left: link
		float signal = DroneFeed.signal();
		int channel = drone.getChannel();
		String mode = Component.translatable("create_ballistix.drone.mode." + drone.getMode().key()).getString()
			.toUpperCase(Locale.ROOT);
		plate(g, MARGIN, MARGIN, Math.max(80, font.width(mode)), 3);
		plate(g, w / 2 - 28, MARGIN, 56, 2);
		plate(g, MARGIN, h - MARGIN - LINE * 2, 90, 2);
		plate(g, w - MARGIN - 72, h - MARGIN - LINE * 2, 72, 2);
		text(g, font, DroneChannel.label(channel) + " " + DroneChannel.mhz(channel), MARGIN, MARGIN, WHITE);
		text(g, font, String.format(Locale.ROOT, "RSSI %3d%%", Math.round(signal * 100)), MARGIN, MARGIN + LINE,
			signal < WEAK_SIGNAL ? ALERT : WHITE);
		bars(g, MARGIN + 64, MARGIN + LINE, signal);
		text(g, font, mode, MARGIN, MARGIN + LINE * 2, OK);

		// --- top centre: heading and home
		float yaw = Mth.wrapDegrees(DroneFeed.cameraYaw(partial));
		int heading = Math.floorMod(Math.round(yaw + 180), 360);
		String compass = COMPASS[Math.floorMod(Math.round(yaw / 45f), 8)];
		g.drawCenteredString(font, String.format(Locale.ROOT, "%s %03d", compass, heading), w / 2, MARGIN, WHITE);
		Vec3 pos = drone.getPosition(partial);
		Vec3 home = Vec3.atBottomCenterOf(drone.getHome());
		double homeDistance = Math.sqrt(Mth.square(home.x - pos.x) + Mth.square(home.z - pos.z));
		g.drawCenteredString(font, String.format(Locale.ROOT, "H %dm", Math.round(homeDistance)), w / 2,
			MARGIN + LINE, WHITE);

		// --- top right: flight time and zoom
		int seconds = (int) (DroneFeed.connectedTicks() / TICKS_PER_SECOND);
		plate(g, w - MARGIN - 34, MARGIN, 34, DroneFeed.zoom() > 1.01f ? 2 : 1);
		textRight(g, font, String.format(Locale.ROOT, "%02d:%02d", seconds / 60, seconds % 60), w - MARGIN, MARGIN,
			WHITE);
		if (DroneFeed.zoom() > 1.01f)
			textRight(g, font, String.format(Locale.ROOT, "x%.1f", DroneFeed.zoom()), w - MARGIN, MARGIN + LINE, WHITE);
		DroneFeed.Vision vision = DroneFeed.vision();
		if (vision != DroneFeed.Vision.DAY)
			textRight(g, font, Component.translatable("create_ballistix.osd.vision_short." + vision.key()).getString(),
				w - MARGIN, MARGIN + LINE * 3, vision == DroneFeed.Vision.NIGHT ? OK : WHITE);
		WarheadType warhead = drone.getWarhead();
		if (warhead != null)
			textRight(g, font, "ARMED " + warhead.getSerializedName().toUpperCase(Locale.ROOT), w - MARGIN,
				MARGIN + LINE * 2, ALERT);

		// --- bottom left: battery
		float battery = drone.getBattery();
		int batteryColor = battery < LOW_BATTERY ? ALERT : battery < 0.4f ? WARN : WHITE;
		text(g, font, String.format(Locale.ROOT, "BAT %3d%%  %.1fV", Math.round(battery * 100),
			BATTERY_EMPTY_V + BATTERY_SPAN_V * battery), MARGIN, h - MARGIN - LINE, batteryColor);
		batteryBar(g, MARGIN, h - MARGIN - LINE - 9, battery, batteryColor, blink);

		// --- bottom right: altitude and speed
		double speed = drone.getDeltaMovement().length() * TICKS_PER_SECOND;
		textRight(g, font, String.format(Locale.ROOT, "ALT %dm", Math.round(drone.altitude())), w - MARGIN,
			h - MARGIN - LINE * 2, WHITE);
		textRight(g, font, String.format(Locale.ROOT, "SPD %dm/s", Math.round(speed)), w - MARGIN, h - MARGIN - LINE,
			WHITE);

		// --- centre: crosshair, strike readout, warnings
		crosshair(g, w / 2, h / 2, drone.getMode() == DroneMode.STRIKE ? ALERT : WHITE);
		if (drone.getMode() == DroneMode.STRIKE)
			drone.getTarget().ifPresent(t -> strikeReadout(g, font, w, h, pos, t, speed));
		if (DroneFeed.strikeAwaitingConfirm() && blink)
			g.drawCenteredString(font, Component.translatable("create_ballistix.osd.strike_confirm"), w / 2,
				h / 2 + 18, ALERT);
		if (drone.getMode() == DroneMode.DESCENT && blink)
			g.drawCenteredString(font, Component.translatable("create_ballistix.osd.battery_empty"), w / 2,
				h / 2 - 30, ALERT);
		else if (battery < LOW_BATTERY && blink)
			g.drawCenteredString(font, Component.translatable("create_ballistix.osd.low_battery"), w / 2,
				h / 2 - 30, ALERT);
		else if (signal < WEAK_SIGNAL && blink)
			g.drawCenteredString(font, Component.translatable("create_ballistix.osd.weak_signal"), w / 2,
				h / 2 - 30, WARN);
	}

	private static void strikeReadout(GuiGraphics g, Font font, int w, int h, Vec3 pos, BlockPos target,
									  double speed) {
		double distance = pos.distanceTo(Vec3.atCenterOf(target));
		g.drawCenteredString(font, String.format(Locale.ROOT, "TGT %dm", Math.round(distance)), w / 2, h / 2 + 18,
			ALERT);
		if (speed > 1)
			g.drawCenteredString(font, String.format(Locale.ROOT, "ETA %.0fs", distance / speed), w / 2,
				h / 2 + 18 + LINE, ALERT);
	}

	private static void crosshair(GuiGraphics g, int x, int y, int color) {
		g.fill(x - 8, y, x - 3, y + 1, color);
		g.fill(x + 3, y, x + 8, y + 1, color);
		g.fill(x, y - 6, x + 1, y - 2, color);
		g.fill(x, y + 3, x + 1, y + 7, color);
	}

	private static void plate(GuiGraphics g, int x, int y, int width, int rows) {
		int bottom = y + rows * LINE;
		g.fill(x - 3, y - 2, x + width + 3, bottom, 0xB4182426);
		g.fill(x - 2, y - 3, x + width + 2, y - 2, 0xD04C6464);
		g.fill(x - 2, bottom, x + width + 2, bottom + 1, 0xC018191E);
		g.fill(x - 2, y - 3, x + 4, y - 2, 0xFFE3B86D);
	}

	/** A cell-style battery gauge: ten segments in an outlined case with a terminal nub. */
	private static void batteryBar(GuiGraphics g, int x, int y, float battery, int color, boolean blink) {
		int segments = 10, segW = 4, gap = 1;
		int width = segments * (segW + gap) + gap;
		g.fill(x, y, x + width + 2, y + 1, WHITE);
		g.fill(x, y + 7, x + width + 2, y + 8, WHITE);
		g.fill(x, y, x + 1, y + 8, WHITE);
		g.fill(x + width + 1, y, x + width + 2, y + 8, WHITE);
		g.fill(x + width + 2, y + 2, x + width + 4, y + 6, WHITE);
		int lit = (int) Math.ceil(battery * segments);
		if (battery < LOW_BATTERY && !blink)
			lit = 0;
		for (int i = 0; i < segments; i++)
			g.fill(x + 1 + gap + i * (segW + gap), y + 2, x + 1 + gap + i * (segW + gap) + segW, y + 6,
				i < lit ? color : 0x40FFFFFF);
	}

	private static void bars(GuiGraphics g, int x, int y, float signal) {
		int lit = Math.round(signal * 5);
		for (int i = 0; i < 5; i++) {
			int top = y + 7 - (i + 1) * 7 / 5;
			g.fill(x + i * 3, top, x + i * 3 + 2, y + 8, i < lit ? WHITE : 0x60FFFFFF);
		}
	}

	private static void text(GuiGraphics g, Font font, String s, int x, int y, int color) {
		g.drawString(font, s, x, y, color, true);
	}

	private static void textRight(GuiGraphics g, Font font, String s, int right, int y, int color) {
		g.drawString(font, s, right - font.width(s), y, color, true);
	}

	private DroneOsd() {}
}
