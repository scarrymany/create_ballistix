package com.scarrymany.createballistix.client.drone;

import com.scarrymany.createballistix.content.drone.DroneEntity;
import com.scarrymany.createballistix.registry.CBSounds;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** The whine of the four motors, following the drone; pitch rises with the load when it climbs or speeds up. */
public class DroneRotorSound extends AbstractTickableSoundInstance {
	private static final float MAX_ROTOR_SPEED = 75;
	private static final float VOLUME = 0.9f;
	/** Heard from the drone's own camera the motors sit right next to the microphone. */
	private static final float ONBOARD_VOLUME = 0.45f;

	private final DroneEntity drone;

	public DroneRotorSound(DroneEntity drone) {
		super(CBSounds.DRONE_ROTOR.get(), SoundSource.NEUTRAL, RandomSource.create());
		this.drone = drone;
		looping = true;
		delay = 0;
		volume = 0;
		x = drone.getX();
		y = drone.getY();
		z = drone.getZ();
	}

	public static void start(DroneEntity drone) {
		Minecraft.getInstance().getSoundManager().play(new DroneRotorSound(drone));
	}

	@Override
	public void tick() {
		if (drone.isRemoved()) {
			stop();
			return;
		}
		x = drone.getX();
		y = drone.getY();
		z = drone.getZ();
		float spin = Mth.clamp(drone.rotorSpeed() / MAX_ROTOR_SPEED, 0, 1);
		float load = (float) Mth.clamp(drone.getDeltaMovement().y * 2 + drone.getDeltaMovement().length() * 0.5, -0.3, 0.6);
		boolean onboard = Minecraft.getInstance().getCameraEntity() == drone;
		volume = spin * (onboard ? ONBOARD_VOLUME : VOLUME);
		pitch = 0.6f + spin * (0.5f + load * 0.4f);
	}

	@Override
	public boolean canStartSilent() {
		return true;
	}
}
