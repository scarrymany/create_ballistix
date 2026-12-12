package com.scarrymany.createballistix.client.screen;

import java.util.Optional;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.launch.TargetingComputerBlockEntity;
import com.scarrymany.createballistix.network.SetTargetPacket;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/** Eight target slots: name and X / Y / Z, saved one row at a time. The redstone level picks the active slot. */
public class TargetingComputerScreen extends Screen {
	private static final ResourceLocation BG = CreateBallistix.asResource("textures/gui/targeting_computer.png");
	private static final int W = 256, H = 190;
	private static final int ROW = 19;

	private final TargetingComputerBlockEntity be;
	private final EditBox[][] fields = new EditBox[TargetingComputerBlockEntity.SLOTS][4];
	private int left, top;

	public TargetingComputerScreen(TargetingComputerBlockEntity be) {
		super(Component.translatable("block.create_ballistix.targeting_computer"));
		this.be = be;
	}

	@Override
	protected void init() {
		left = (width - W) / 2;
		top = (height - H) / 2;
		for (int slot = 0; slot < TargetingComputerBlockEntity.SLOTS; slot++) {
			int y = top + 26 + slot * ROW;
			BlockPos t = be.getTarget(slot);
			String name = be.getName(slot);
			fields[slot][0] = box(left + 22, y, 62, 32, name == null ? "" : name);
			fields[slot][1] = box(left + 88, y, 40, 8, t == null ? "" : String.valueOf(t.getX()));
			fields[slot][2] = box(left + 132, y, 30, 8, t == null ? "" : String.valueOf(t.getY()));
			fields[slot][3] = box(left + 166, y, 40, 8, t == null ? "" : String.valueOf(t.getZ()));
			int s = slot;
			addRenderableWidget(Button.builder(Component.literal("✔"), b -> save(s)).bounds(left + 210, y, 16, 16).build());
			addRenderableWidget(Button.builder(Component.literal("✖"), b -> clear(s)).bounds(left + 228, y, 16, 16).build());
		}
	}

	private EditBox box(int x, int y, int w, int max, String value) {
		EditBox e = new EditBox(font, x, y, w, 16, Component.empty());
		e.setMaxLength(max);
		e.setValue(value);
		return addRenderableWidget(e);
	}

	private void save(int slot) {
		try {
			int x = Integer.parseInt(fields[slot][1].getValue().trim());
			int y = Integer.parseInt(fields[slot][2].getValue().trim());
			int z = Integer.parseInt(fields[slot][3].getValue().trim());
			PacketDistributor.sendToServer(new SetTargetPacket(be.getBlockPos(), slot, Optional.of(new BlockPos(x, y, z)),
				fields[slot][0].getValue()));
		} catch (NumberFormatException e) {
			for (int i = 1; i < 4; i++)
				fields[slot][i].setTextColor(0xFF6060);
		}
	}

	private void clear(int slot) {
		for (EditBox e : fields[slot])
			e.setValue("");
		PacketDistributor.sendToServer(new SetTargetPacket(be.getBlockPos(), slot, Optional.empty(), ""));
	}

	@Override
	public void tick() {
		if (be.isRemoved() || minecraft == null || minecraft.player == null
			|| minecraft.player.distanceToSqr(be.getBlockPos().getCenter()) > 64)
			onClose();
	}

	@Override
	public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
		super.renderBackground(g, mouseX, mouseY, partialTicks);
		g.blit(BG, left, top, 0, 0, W, H + 12);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
		super.render(g, mouseX, mouseY, partialTicks);
		g.drawString(font, title, left + 10, top + 3, 0xFF472B1B, false);
		g.drawString(font, "X", left + 104, top + 16, 0xFFDCCCB1, false);
		g.drawString(font, "Y", left + 144, top + 16, 0xFFDCCCB1, false);
		g.drawString(font, "Z", left + 183, top + 16, 0xFFDCCCB1, false);
		int selected = be.getSelected();
		for (int slot = 0; slot < TargetingComputerBlockEntity.SLOTS; slot++) {
			int y = top + 30 + slot * ROW;
			g.drawString(font, String.valueOf(slot + 1), left + 10, y, slot == selected ? 0xFF9EE6A0 : 0xFFDCCCB1, false);
			if (slot == selected)
				g.fill(left + 6, y - 4, left + 8, y + 12, 0xFF9EE6A0);
		}
		g.drawWordWrap(font, CreateBallistix.lang().translate("screen.selected_hint").component(), left + 10,
			top + H - 10, W - 20, 0xFF373332);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
