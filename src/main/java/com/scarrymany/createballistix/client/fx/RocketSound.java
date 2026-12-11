package com.scarrymany.createballistix.client.fx;

import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.flight.RocketEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** The engine roar, following the rocket and fading linearly over the configured range. */
public class RocketSound extends AbstractTickableSoundInstance {
	private final RocketEntity rocket;

	public RocketSound(RocketEntity rocket, SoundEvent event) {
		super(event, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
		this.rocket = rocket;
		looping = true;
		delay = 0;
		attenuation = Attenuation.NONE;
		volume = 0.01f;
		x = rocket.getX();
		y = rocket.getY();
		z = rocket.getZ();
	}

	@Override
	public void tick() {
		if (rocket.isRemoved()) {
			stop();
			return;
		}
		x = rocket.getX();
		y = rocket.getY();
		z = rocket.getZ();
		var player = Minecraft.getInstance().player;
		double d = player == null ? 0 : player.distanceTo(rocket);
		double range = CBConfigs.client().engineSoundRange.get();
		float thrust = rocket.getThrust() > 0 ? 1 : 0;
		volume = (float) Mth.clamp((1 - d / range) * 2.5 * thrust, 0, 2.5);
		pitch = 0.85f + (float) Math.min(0.3, rocket.getDeltaMovement().length() * 0.05);
	}

	@Override
	public boolean canStartSilent() {
		return true;
	}
}
