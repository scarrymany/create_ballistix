package com.scarrymany.createballistix.client.drone;

import com.mojang.blaze3d.platform.NativeImage;
import com.scarrymany.createballistix.content.drone.DroneEntity;
import com.scarrymany.createballistix.network.DronePhotoPacket;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Takes a still from the drone camera: the world as drawn from the drone this frame, before the analogue-video shader
 * and the OSD, cropped square and turned into map colours. The server makes the map item.
 */
public final class DronePhoto {
	private static final int SIZE = DronePhotoPacket.SIZE;
	/** Samples per side averaged into one map pixel. */
	private static final int SAMPLES = 3;
	private static int[] paletteR, paletteG, paletteB;
	private static byte[] palettePacked;

	public static void capture(RenderLevelStageEvent event) {
		if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || !DroneFeed.takePhotoRequest())
			return;
		DroneEntity drone = DroneFeed.drone();
		if (drone == null)
			return;
		Minecraft mc = Minecraft.getInstance();
		byte[] colors;
		try (NativeImage shot = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
			colors = toMapColors(shot);
		}
		PacketDistributor.sendToServer(new DronePhotoPacket(drone.getId(), colors));
		mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.6f, 0.6f));
	}

	/** The centre square of {@code image}, averaged down to 128 by 128 and matched to the nearest map colours. */
	static byte[] toMapColors(NativeImage image) {
		buildPalette();
		int w = image.getWidth(), h = image.getHeight();
		int side = Math.min(w, h);
		int x0 = (w - side) / 2, y0 = (h - side) / 2;
		byte[] out = new byte[SIZE * SIZE];
		for (int py = 0; py < SIZE; py++)
			for (int px = 0; px < SIZE; px++) {
				int r = 0, g = 0, b = 0;
				for (int sy = 0; sy < SAMPLES; sy++)
					for (int sx = 0; sx < SAMPLES; sx++) {
						int x = x0 + (int) ((px + (sx + 0.5) / SAMPLES) * side / SIZE);
						int y = y0 + (int) ((py + (sy + 0.5) / SAMPLES) * side / SIZE);
						int abgr = image.getPixelRGBA(Math.min(x, w - 1), Math.min(y, h - 1));
						r += abgr & 0xFF;
						g += abgr >> 8 & 0xFF;
						b += abgr >> 16 & 0xFF;
					}
				int n = SAMPLES * SAMPLES;
				out[px + py * SIZE] = nearest(r / n, g / n, b / n);
			}
		return out;
	}

	private static byte nearest(int r, int g, int b) {
		int best = 0;
		long bestDistance = Long.MAX_VALUE;
		for (int i = 0; i < palettePacked.length; i++) {
			int dr = r - paletteR[i], dg = g - paletteG[i], db = b - paletteB[i];
			// weighted towards green, as the eye is
			long d = 3L * dr * dr + 4L * dg * dg + 2L * db * db;
			if (d < bestDistance) {
				bestDistance = d;
				best = i;
			}
		}
		return palettePacked[best];
	}

	private static void buildPalette() {
		if (palettePacked != null)
			return;
		java.util.List<int[]> entries = new java.util.ArrayList<>();
		for (int id = 1; id < 64; id++) {
			MapColor color = MapColor.byId(id);
			if (color.id != id || color.col == 0)
				continue;
			for (MapColor.Brightness brightness : MapColor.Brightness.values()) {
				int rgb = color.col;
				int m = brightness.modifier;
				entries.add(new int[] {(rgb >> 16 & 0xFF) * m / 255, (rgb >> 8 & 0xFF) * m / 255, (rgb & 0xFF) * m / 255,
					color.getPackedId(brightness)});
			}
		}
		int n = entries.size();
		paletteR = new int[n];
		paletteG = new int[n];
		paletteB = new int[n];
		palettePacked = new byte[n];
		for (int i = 0; i < n; i++) {
			int[] e = entries.get(i);
			paletteR[i] = e[0];
			paletteG[i] = e[1];
			paletteB[i] = e[2];
			palettePacked[i] = (byte) e[3];
		}
	}

	private DronePhoto() {}
}
