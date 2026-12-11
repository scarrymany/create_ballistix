package com.scarrymany.createballistix.client.render;

import java.util.List;

import com.scarrymany.createballistix.content.defence.AirDefenceConsoleBlockEntity.Kind;
import com.scarrymany.createballistix.content.defence.AirDefenceConsoleBlockEntity.Track;

import net.minecraft.util.Mth;

/**
 * Draws the air defence scope out of small squares, so the console face and its screen share one picture. The
 * canvas is {@code size} pixels across with north at the top; the radar range fills the circle.
 */
public final class ScopePainter {
	/** Fills a rectangle of canvas pixels. */
	@FunctionalInterface
	public interface Canvas {
		void rect(float x0, float y0, float x1, float y1, int argb);
	}

	public static final int DISC = 0xFF0B1F18, RING = 0xFF24563F, GRID = 0xFF1A3F2E, SWEEP = 0x7CE0A0;
	public static final int ZONE = 0xFFE8C470, IMPACT = 0xFFFF5040;

	public static int colour(Kind kind) {
		return switch (kind) {
			case THREAT -> 0xFFFF5040;
			case FRIENDLY -> 0xFF60C0FF;
			case PASSING -> 0xFFB8B8B8;
			case INTERCEPTOR -> 0xFF9EE6A0;
			case FALLING -> 0xFFE8A040;
		};
	}

	private ScopePainter() {}

	/**
	 * @param size  canvas width and height in pixels
	 * @param dot   size of one mark in pixels; 1 is the smallest readable
	 * @param sweep angle of the sweep line in radians, clockwise from north
	 * @param blink whether threat marks are lit this frame
	 */
	public static void paint(Canvas c, float size, float dot, List<Track> tracks, int range, int zone, float sweep,
							 boolean blink) {
		float r = size / 2;
		float cx = r, cy = r;
		// disc, one row at a time
		int rows = Math.max(8, (int) (size / dot));
		float step = size / rows;
		for (int i = 0; i < rows; i++) {
			float y0 = i * step, y1 = y0 + step;
			float yc = (y0 + y1) / 2 - cy;
			float half = (float) Math.sqrt(Math.max(0, r * r - yc * yc));
			c.rect(cx - half, y0, cx + half, y1, DISC);
		}
		if (range <= 0)
			return;

		// range rings every quarter and the crosshair
		for (int ring = 1; ring <= 4; ring++)
			circle(c, cx, cy, r * ring / 4f - dot / 2, dot * 0.5f, ring == 4 ? RING : GRID, 1);
		c.rect(cx - dot * 0.25f, cy - r + dot, cx + dot * 0.25f, cy + r - dot, GRID);
		c.rect(cx - r + dot, cy - dot * 0.25f, cx + r - dot, cy + dot * 0.25f, GRID);

		// the protected zone as a dashed amber ring
		float zr = r * zone / (float) range;
		if (zr < r - dot)
			circle(c, cx, cy, zr, dot * 0.6f, ZONE, 2);

		// sweep with a fading tail
		for (int k = 0; k < 8; k++) {
			float a = sweep - k * 0.035f;
			float fade = 1 - k / 8f;
			int alpha = (int) (110 * fade * fade);
			ray(c, cx, cy, a, r - dot, dot * 0.4f, (alpha << 24) | SWEEP);
		}

		float scale = r / range;
		for (Track t : tracks) {
			float x = cx + t.dx() * scale, y = cy + t.dz() * scale;
			if (!inside(x - cx, y - cy, r - dot))
				continue;
			int col = colour(t.kind());
			if (t.kind() == Kind.THREAT) {
				float ix = cx + t.impactX() * scale, iy = cy + t.impactZ() * scale;
				dashed(c, x, y, ix, iy, dot * 0.5f, 0xB0FF5040, cx, cy, r - dot);
				if (inside(ix - cx, iy - cy, r - dot)) {
					c.rect(ix - dot, iy - dot * 0.25f, ix + dot, iy + dot * 0.25f, IMPACT);
					c.rect(ix - dot * 0.25f, iy - dot, ix + dot * 0.25f, iy + dot, IMPACT);
				}
				if (!blink)
					col = 0xFF802820;
			}
			// heading tick, five seconds ahead, at most a sixth of the scope
			float hx = t.vx() * 100 * scale, hy = t.vz() * 100 * scale;
			float len = (float) Math.sqrt(hx * hx + hy * hy);
			if (len > dot) {
				float max = r / 6;
				if (len > max) {
					hx *= max / len;
					hy *= max / len;
				}
				line(c, x, y, x + hx, y + hy, dot * 0.4f, (col & 0x00FFFFFF) | 0xC0000000);
			}
			float s = t.kind() == Kind.INTERCEPTOR ? dot * 0.5f : dot * 0.8f;
			c.rect(x - s, y - s, x + s, y + s, col);
		}
	}

	private static boolean inside(float x, float y, float r) {
		return x * x + y * y <= r * r;
	}

	private static void circle(Canvas c, float cx, float cy, float radius, float w, int col, int dashEvery) {
		int n = Mth.clamp((int) (radius * 2 * Mth.PI / Math.max(w * 0.8f, 0.01f)), 12, 720);
		for (int i = 0; i < n; i++) {
			if (dashEvery > 1 && (i / 5) % dashEvery == 1)
				continue;
			float a = i * Mth.TWO_PI / n;
			float x = cx + Mth.sin(a) * radius, y = cy - Mth.cos(a) * radius;
			c.rect(x - w / 2, y - w / 2, x + w / 2, y + w / 2, col);
		}
	}

	private static void ray(Canvas c, float cx, float cy, float angle, float len, float w, int col) {
		line(c, cx, cy, cx + Mth.sin(angle) * len, cy - Mth.cos(angle) * len, w, col);
	}

	private static void line(Canvas c, float x0, float y0, float x1, float y1, float w, int col) {
		float dx = x1 - x0, dy = y1 - y0;
		int n = Math.max(1, (int) (Math.sqrt(dx * dx + dy * dy) / Math.max(w, 0.01f)));
		for (int i = 0; i <= n; i++) {
			float x = x0 + dx * i / n, y = y0 + dy * i / n;
			c.rect(x - w / 2, y - w / 2, x + w / 2, y + w / 2, col);
		}
	}

	private static void dashed(Canvas c, float x0, float y0, float x1, float y1, float w, int col, float cx, float cy,
							   float clip) {
		float dx = x1 - x0, dy = y1 - y0;
		int n = Math.max(1, (int) (Math.sqrt(dx * dx + dy * dy) / Math.max(w, 0.01f)));
		for (int i = 0; i <= n; i++) {
			if ((i / 3) % 2 == 1)
				continue;
			float x = x0 + dx * i / n, y = y0 + dy * i / n;
			if (inside(x - cx, y - cy, clip))
				c.rect(x - w / 2, y - w / 2, x + w / 2, y + w / 2, col);
		}
	}
}
