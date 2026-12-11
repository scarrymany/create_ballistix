package com.scarrymany.createballistix.client.fx;

import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.flight.RocketEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * One of the two engine voices that follow a rocket: the near roar or the far rumble. Each is heard where the rocket
 * was when the sound left it (distance / 17 blocks per tick ago), so a distant rocket is heard behind where you see it
 * and the engine cut-off reaches you late. The two voices crossfade by distance, and the pitch rises while the rocket
 * comes towards you and drops as it flies away.
 */
public class RocketSound extends AbstractTickableSoundInstance {
	private static final int HISTORY = 64;

	private final RocketEntity rocket;
	private final boolean far;
	private final double[] px = new double[HISTORY], py = new double[HISTORY], pz = new double[HISTORY];
	private final double[] vx = new double[HISTORY], vy = new double[HISTORY], vz = new double[HISTORY];
	private final boolean[] burning = new boolean[HISTORY];
	private int head = -1, filled;
	/** Replaced by the voice of the next stage: fades out and stops. */
	private boolean retired;

	public RocketSound(RocketEntity rocket, SoundEvent event, boolean far) {
		super(event, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
		this.rocket = rocket;
		this.far = far;
		looping = true;
		delay = 0;
		attenuation = Attenuation.NONE;
		volume = 0.01f;
		x = rocket.getX();
		y = rocket.getY();
		z = rocket.getZ();
	}

	/**
	 * The voice of a new stage that takes over from {@code previous}: it keeps the old voice's flight history, so the
	 * sound still comes from where the rocket was when it left, and starts at the old voice's volume.
	 */
	public RocketSound(RocketSound previous, SoundEvent event) {
		this(previous.rocket, event, previous.far);
		System.arraycopy(previous.px, 0, px, 0, HISTORY);
		System.arraycopy(previous.py, 0, py, 0, HISTORY);
		System.arraycopy(previous.pz, 0, pz, 0, HISTORY);
		System.arraycopy(previous.vx, 0, vx, 0, HISTORY);
		System.arraycopy(previous.vy, 0, vy, 0, HISTORY);
		System.arraycopy(previous.vz, 0, vz, 0, HISTORY);
		System.arraycopy(previous.burning, 0, burning, 0, HISTORY);
		head = previous.head;
		filled = previous.filled;
		x = previous.x;
		y = previous.y;
		z = previous.z;
	}

	/** Fades this voice out; a new one for the next stage takes over. */
	public void retire() {
		retired = true;
	}

	@Override
	public void tick() {
		var player = Minecraft.getInstance().player;
		if (player == null) {
			stop();
			return;
		}
		boolean gone = rocket.isRemoved() || retired;
		if (!gone) {
			head = (head + 1) % HISTORY;
			filled = Math.min(HISTORY, filled + 1);
			Vec3 v = rocket.getDeltaMovement();
			px[head] = rocket.getX();
			py[head] = rocket.getY();
			pz[head] = rocket.getZ();
			vx[head] = v.x;
			vy[head] = v.y;
			vz[head] = v.z;
			burning[head] = rocket.getThrust() > 0;
		}
		if (filled == 0) {
			stop();
			return;
		}

		Vec3 ear = player.getEyePosition();
		double now = ear.distanceTo(new Vec3(px[head], py[head], pz[head]));
		int back = (int) Math.min(filled - 1, ClientFx.soundDelay(now));
		int i = Math.floorMod(head - back, HISTORY);
		x = px[i];
		y = py[i];
		z = pz[i];
		Vec3 heard = new Vec3(x, y, z);
		double d = ear.distanceTo(heard);

		double range = CBConfigs.client().engineSoundRange.get();
		float target = !gone && burning[i]
			? far ? 0.9f * ClientFx.band(d, 24, 120, range * 1.4, range * 2.2) : ClientFx.band(d, -1, 0, 24, range)
			: 0;
		// ease towards the target so cut-offs and crossfades never click
		volume += (target - volume) * (target < volume ? 0.2f : 0.35f);
		if (gone && volume < 0.01f) {
			stop();
			return;
		}

		// Doppler: approaching raises the pitch, receding lowers it
		double radial = 0;
		if (d > 1e-3)
			radial = (vx[i] * (ear.x - x) + vy[i] * (ear.y - y) + vz[i] * (ear.z - z)) / d;
		double doppler = Mth.clamp(1 / (1 - radial / ClientFx.SOUND_SPEED), 0.75, 1.3);
		double speed = Math.sqrt(vx[i] * vx[i] + vy[i] * vy[i] + vz[i] * vz[i]);
		double base = far ? 0.95 : 0.88 + Math.min(0.2, speed * 0.04);
		pitch = (float) Mth.clamp(base * doppler, 0.5, 2);
	}

	@Override
	public boolean canStartSilent() {
		return true;
	}
}
