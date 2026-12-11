package com.scarrymany.createballistix.client.screen;

import java.util.List;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.launch.LaunchControllerBlockEntity;
import com.scarrymany.createballistix.network.ControllerActionPacket;
import com.scarrymany.createballistix.network.ControllerActionPacket.Action;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/** Status readout, countdown length and the LAUNCH / ABORT buttons. Everything is decided on the server. */
public class LaunchControllerScreen extends Screen {
	private static final ResourceLocation BG = CreateBallistix.asResource("textures/gui/launch_controller.png");
	private static final int W = 220, H = 166;

	private final LaunchControllerBlockEntity be;
	private int left, top;
	private Button launch, abort;

	public LaunchControllerScreen(LaunchControllerBlockEntity be) {
		super(Component.translatable("block.create_ballistix.launch_controller"));
		this.be = be;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		addRenderableWidget(Button.builder(Component.literal("-"), b -> countdown(-5))
			.bounds(left + 12, top + 112, 20, 20).build());
		addRenderableWidget(Button.builder(Component.literal("+"), b -> countdown(5))
			.bounds(left + 84, top + 112, 20, 20).build());
		launch = addRenderableWidget(Button.builder(lang("screen.launch"), b -> send(Action.LAUNCH, 0))
			.bounds(left + 116, top + 108, 92, 24).build());
		abort = addRenderableWidget(Button.builder(lang("screen.abort"), b -> send(Action.ABORT, 0))
			.bounds(left + 116, top + 136, 92, 20).build());
	}

	private void countdown(int delta) {
		send(Action.SET_COUNTDOWN, Mth.clamp(be.getCountdownSeconds() + delta, 0, 60));
	}

	private void send(Action action, int value) {
		PacketDistributor.sendToServer(new ControllerActionPacket(be.getBlockPos(), action, value));
	}

	@Override
	public void tick() {
		if (be.isRemoved() || minecraft == null || minecraft.player == null
			|| minecraft.player.distanceToSqr(be.getBlockPos().getCenter()) > 64) {
			onClose();
			return;
		}
		launch.active = !be.isCountingDown() && be.getState() == LaunchControllerBlockEntity.State.IDLE;
		abort.active = be.isCountingDown();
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
		List<Component> lines = be.describe();
		int y = top + 24;
		for (Component line : lines) {
			if (y > top + 96)
				break;
			for (var part : font.split(line, W - 20)) {
				g.drawString(font, part, left + 10, y, 0xFF9EE6A0, false);
				y += 10;
			}
		}
		Component cd = lang("screen.countdown", be.getCountdownSeconds());
		g.drawCenteredString(font, cd, left + 58, top + 100, 0xFFFFFFFF);
		g.drawCenteredString(font, Component.literal("T-" + be.getCountdownSeconds()), left + 58, top + 118, 0xFFE8C470);
	}

	private static Component lang(String key, Object... args) {
		return CreateBallistix.lang().translate(key, args).component();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
