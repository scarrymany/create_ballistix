package com.scarrymany.createballistix.content.drone;

import net.minecraft.util.Mth;

/**
 * The 40 analogue video channels of the 5.8 GHz FPV band plan: bands A, B, E, F and R with 8 channels each.
 * Channels are addressed by a single index, band-major. Several channels of different bands share or nearly share a
 * frequency (F8 and R7 are both 5880 MHz), and that overlap is what makes two drones interfere.
 */
public final class DroneChannel {
	public static final int PER_BAND = 8;
	private static final char[] BANDS = {'A', 'B', 'E', 'F', 'R'};
	private static final int[][] MHZ = {
		{5865, 5845, 5825, 5805, 5785, 5765, 5745, 5725},
		{5733, 5752, 5771, 5790, 5809, 5828, 5847, 5866},
		{5705, 5685, 5665, 5645, 5885, 5905, 5925, 5945},
		{5740, 5760, 5780, 5800, 5820, 5840, 5860, 5880},
		{5658, 5695, 5732, 5769, 5806, 5843, 5880, 5917},
	};
	public static final int COUNT = BANDS.length * PER_BAND;
	/** R1, the channel a new drone and a new tablet start on. */
	public static final int DEFAULT = 4 * PER_BAND;

	public static int clamp(int channel) {
		return Mth.clamp(channel, 0, COUNT - 1);
	}

	public static int bandCount() {
		return BANDS.length;
	}

	public static int band(int channel) {
		return clamp(channel) / PER_BAND;
	}

	public static int index(int band, int number) {
		return clamp(Mth.clamp(band, 0, BANDS.length - 1) * PER_BAND + Mth.clamp(number, 0, PER_BAND - 1));
	}

	public static char bandLetter(int band) {
		return BANDS[Mth.clamp(band, 0, BANDS.length - 1)];
	}

	public static int mhz(int channel) {
		int c = clamp(channel);
		return MHZ[c / PER_BAND][c % PER_BAND];
	}

	/** Short name such as "R3". */
	public static String label(int channel) {
		int c = clamp(channel);
		return String.valueOf(BANDS[c / PER_BAND]) + (c % PER_BAND + 1);
	}

	/**
	 * How much a transmitter on {@code other} bleeds into a receiver tuned to {@code tuned}: 1 on the same
	 * frequency, falling to 0 at 40 MHz apart (an analogue channel is about 20 MHz wide).
	 */
	public static float overlap(int tuned, int other) {
		int gap = Math.abs(mhz(tuned) - mhz(other));
		return Mth.clamp(1 - gap / 40f, 0, 1);
	}

	private DroneChannel() {}
}
