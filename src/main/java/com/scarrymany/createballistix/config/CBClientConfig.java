package com.scarrymany.createballistix.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

public class CBClientConfig {
	public final DoubleValue cameraShake, flashStrength, particleDensity, droneFeedNoise;
	public final IntValue plumeLingerTicks, maxEffectParticles, engineSoundRange;
	public final BooleanValue rocketCam, soundDelay, shockDiamonds;

	public CBClientConfig(ModConfigSpec.Builder b) {
		b.push("effects");
		cameraShake = b.comment("0 disables camera shake").defineInRange("cameraShake", 1.0, 0, 2);
		flashStrength = b.comment("0 disables the explosion flash overlay").defineInRange("flashStrength", 1.0, 0, 1);
		particleDensity = b.comment("Multiplier for plume and explosion particles").defineInRange("particleDensity", 1.0, 0, 2);
		maxEffectParticles = b.comment("Hard cap of pooled effect particles alive at once")
			.defineInRange("maxEffectParticles", 6000, 200, 50000);
		plumeLingerTicks = b.comment("How long the exhaust trail lingers").defineInRange("plumeLingerTicks", 600, 100, 1200);
		shockDiamonds = b.define("shockDiamonds", true);
		b.pop();

		b.push("sound");
		engineSoundRange = b.defineInRange("engineSoundRange", 256, 16, 512);
		soundDelay = b.comment("Delay distant sounds by distance / 17 blocks per tick").define("soundDelay", true);
		b.pop();

		b.push("camera");
		rocketCam = b.comment("Allow following your rocket with the rocket camera key").define("rocketCam", true);
		droneFeedNoise = b.comment("Strength of the analogue interference on the drone camera; 0 shows a clean picture "
			+ "until the link is lost").defineInRange("droneFeedNoise", 1.0, 0, 2);
		b.pop();
	}
}
