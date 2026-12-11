package com.scarrymany.createballistix.registry;

import com.scarrymany.createballistix.CreateBallistix;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sound events. The matching entries live in assets/create_ballistix/sounds.json (tools/res_misc.py) and point at
 * our own synthesised .ogg files (art/tools/gen_sounds.py).
 */
public class CBSounds {
	private static final DeferredRegister<SoundEvent> REGISTER = DeferredRegister.create(Registries.SOUND_EVENT, CreateBallistix.MOD_ID);

	public static final DeferredHolder<SoundEvent, SoundEvent>
		COUNTDOWN_BEEP = simple("countdown_beep"),
		COUNTDOWN_FINAL = simple("countdown_final"),
		IGNITION = ranged("ignition", 96),
		ENGINE_LOOP = ranged("engine_loop", 256),
		ENGINE_FAR = ranged("engine_far", 512),
		SOLID_MOTOR_LOOP = ranged("solid_motor_loop", 256),
		STAGING = ranged("staging", 96),
		WHISTLE = ranged("whistle", 128),
		EXPLOSION_NEAR = ranged("explosion_near", 192),
		EXPLOSION_FAR = ranged("explosion_far", 512),
		EXPLOSION_CRACK = ranged("explosion_crack", 160),
		EXPLOSION_DISTANT = ranged("explosion_distant", 768),
		FIRE_CRACKLE = simple("fire_crackle"),
		SHOCKWAVE = ranged("shockwave", 192),
		DEBRIS = simple("debris"),
		SIREN = ranged("siren", 96),
		CASTER_POUR = simple("caster_pour"),
		LATHE_CUT = simple("lathe_cut"),
		CURING_HISS = simple("curing_hiss"),
		HATCH_MOVE = simple("hatch_move"),
		RADAR_PING = simple("radar_ping"),
		CLAMP_RELEASE = simple("clamp_release"),
		UMBILICAL_DETACH = simple("umbilical_detach"),
		DESIGNATOR_MARK = simple("designator_mark"),
		DRONE_ROTOR = ranged("drone_rotor", 48),
		DRONE_FEED_STATIC = simple("drone_feed_static"),
		DRONE_BATTERY_LOW = simple("drone_battery_low"),
		INTERCEPTOR_LAUNCH = ranged("interceptor_launch", 128),
		INTERCEPT_BURST = ranged("intercept_burst", 384),
		DECOY_FLARE = ranged("decoy_flare", 64);

	private static DeferredHolder<SoundEvent, SoundEvent> simple(String name) {
		return REGISTER.register(name, () -> SoundEvent.createVariableRangeEvent(CreateBallistix.asResource(name)));
	}

	private static DeferredHolder<SoundEvent, SoundEvent> ranged(String name, float range) {
		return REGISTER.register(name, () -> SoundEvent.createFixedRangeEvent(CreateBallistix.asResource(name), range));
	}

	public static Holder<SoundEvent> holder(DeferredHolder<SoundEvent, SoundEvent> h) {
		return h;
	}

	public static void register(IEventBus modBus) {
		REGISTER.register(modBus);
	}
}
