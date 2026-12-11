package com.scarrymany.createballistix.client.screen;

import java.util.List;
import java.util.Locale;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.client.render.ScopePainter;
import com.scarrymany.createballistix.content.defence.AirDefenceConsoleBlockEntity;
import com.scarrymany.createballistix.content.defence.AirDefenceConsoleBlockEntity.Kind;
import com.scarrymany.createballistix.content.defence.AirDefenceConsoleBlockEntity.Track;
import com.scarrymany.createballistix.network.ConsoleSettingsPacket;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The big scope of an air defence console: the sky map on the left, the track list on the right, and below it the
 * zone radius and the hold-fire switch.
 */
public class AirDefenceScreen extends Screen {
	private static final ResourceLocation BG = CreateBallistix.asResource("textures/gui/air_defence_console.png");
	private static final int W = 256, H = 200;
	private static final int SCOPE_X = 8, SCOPE_Y = 23, SCOPE = 158;
	private static final int LIST_X = 173, LIST_Y = 23, LIST_ROWS = 8, ROW = 11;

	private final AirDefenceConsoleBlockEntity be;
	private int left, top;
	private Button armButton;

	public AirDefenceScreen(AirDefenceConsoleBlockEntity be) {
		super(Component.translatable("block.create_ballistix.air_defence_console"));
		this.be = be;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		int y = top + 140;
		addRenderableWidget(Button.builder(Component.literal("-"), b -> send(be.getZone() - 16, be.isArmed()))
			.bounds(left + 173, y, 16, 16).build());
		addRenderableWidget(Button.builder(Component.literal("+"), b -> send(be.getZone() + 16, be.isArmed()))
			.bounds(left + 232, y, 16, 16).build());
		armButton = addRenderableWidget(Button.builder(armLabel(), b -> send(be.getZone(), !be.isArmed()))
			.bounds(left + 173, y + 20, 75, 16).build());
	}

	private Component armLabel() {
		return CreateBallistix.lang().translate(be.isArmed() ? "screen.defence.armed" : "screen.defence.holding")
			.component();
	}

	private void send(int zone, boolean armed) {
		zone = Mth.clamp(zone, AirDefenceConsoleBlockEntity.MIN_ZONE, AirDefenceConsoleBlockEntity.MAX_ZONE);
		PacketDistributor.sendToServer(new ConsoleSettingsPacket(be.getBlockPos(), zone, armed));
	}

	@Override
	public void tick() {
		if (be.isRemoved() || minecraft == null || minecraft.player == null
			|| minecraft.player.distanceToSqr(be.getBlockPos().getCenter()) > 64)
			onClose();
		else
			armButton.setMessage(armLabel());
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
		super.renderBackground(g, mouseX, mouseY, partialTicks);
		g.blit(BG, left, top, 0, 0, W, H);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
		super.render(g, mouseX, mouseY, partialTicks);
		g.drawString(font, title, left + 10, top + 8, 0xFFE8C470, false);

		long time = be.getLevel() == null ? 0 : be.getLevel().getGameTime();
		float sweep = ((time % 60) + partialTicks) / 60f * Mth.TWO_PI;
		int ox = left + SCOPE_X, oy = top + SCOPE_Y;
		ScopePainter.paint((x0, y0, x1, y1, argb) -> g.fill(ox + Math.round(x0), oy + Math.round(y0),
			ox + Math.max(Math.round(x1), Math.round(x0) + 1), oy + Math.max(Math.round(y1), Math.round(y0) + 1), argb),
			SCOPE, 3, be.getTracks(), be.getRange(), be.getZone(), sweep, (time / 6) % 2 == 0);
		if (be.getRange() <= 0)
			centred(g, CreateBallistix.lang().translate("screen.defence.no_radar").component(), ox + SCOPE / 2,
				oy + SCOPE / 2 - 4, 0xFFE8A040);
		else {
			g.drawString(font, "N", ox + SCOPE / 2 - 2, oy + 3, 0xFF4E9C78, false);
			g.drawString(font, be.getRange() + "m", ox + 3, oy + SCOPE - 10, 0xFF4E9C78, false);
		}

		// track list: threats first, as the block entity sorts them
		List<Track> tracks = be.getTracks();
		int shown = 0;
		for (Track t : tracks) {
			if (shown == LIST_ROWS)
				break;
			int y = top + LIST_Y + 2 + shown * ROW;
			g.fill(left + LIST_X + 2, y + 2, left + LIST_X + 6, y + 6, ScopePainter.colour(t.kind()));
			String text = kindLabel(t.kind()) + " " + t.altitude();
			if (t.kind() == Kind.THREAT && t.eta() >= 0)
				text += " " + t.eta() + "s";
			g.drawString(font, text, left + LIST_X + 9, y, 0xFFD0D0D0, false);
			shown++;
		}
		if (tracks.isEmpty())
			g.drawString(font, CreateBallistix.lang().translate("screen.defence.clear").component(), left + LIST_X + 3,
				top + LIST_Y + 2, 0xFF8A8A8A, false);

		// zone and status
		centred(g, Component.literal(be.getZone() + "m"), left + 210, top + 144, 0xFFE8C470);
		g.drawString(font, CreateBallistix.lang().translate("screen.defence.zone").component(), left + 173,
			top + 130, 0xFF8A8A8A, false);
		g.drawString(font, CreateBallistix.lang()
				.translate("screen.defence.links", be.linkedRadars(), be.linkedLaunchers(), be.loadedTotal()).component(),
			left + 10, top + H - 15, 0xFF8A8A8A, false);
		if (be.getThreats() > 0 && (time / 6) % 2 == 0)
			g.drawString(font, CreateBallistix.lang().translate("screen.defence.alert", be.getThreats()).component(),
				left + 173, top + H - 15, 0xFFFF5040, false);
	}

	private String kindLabel(Kind kind) {
		return CreateBallistix.lang().translate("screen.defence.kind." + kind.name().toLowerCase(Locale.ROOT)).component().getString();
	}

	private void centred(GuiGraphics g, Component text, int x, int y, int colour) {
		g.drawString(font, text, x - font.width(text) / 2, y, colour, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
