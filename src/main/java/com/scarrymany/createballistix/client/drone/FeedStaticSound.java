package com.scarrymany.createballistix.client.drone;

import com.scarrymany.createballistix.registry.CBSounds;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** The hiss of the video receiver, as loud as the picture is bad. Plays in the pilot's ears, not in the world. */
class FeedStaticSound extends AbstractTickableSoundInstance {
	private static final float MAX_VOLUME = 0.7f;
	private static final float FLOOR = 0.04f;

	FeedStaticSound() {
		super(CBSounds.DRONE_FEED_STATIC.get(), SoundSource.PLAYERS, RandomSource.create());
		looping = true;
		delay = 0;
		relative = true;
		attenuation = SoundInstance.Attenuation.NONE;
		volume = 0;
	}

	@Override
	public void tick() {
		float noise = Math.max(DroneFeed.noise(), DroneFeed.snow());
		volume = FLOOR + noise * (MAX_VOLUME - FLOOR);
		pitch = 1 - DroneFeed.tear() * 0.15f;
	}

	@Override
	public boolean canStartSilent() {
		return true;
	}

	void finish() {
		stop();
	}
}
