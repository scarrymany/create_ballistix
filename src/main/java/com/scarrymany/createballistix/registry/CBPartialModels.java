package com.scarrymany.createballistix.registry;

import com.scarrymany.createballistix.CreateBallistix;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;

/** Moving parts rendered separately from their block model (client only). */
public final class CBPartialModels {
	public static final PartialModel
		CASTER_NOZZLE = block("propellant_caster/nozzle"),
		LATHE_SPINDLE = block("nozzle_lathe/spindle"),
		MAST_ARM = block("umbilical_mast/arm"),
		CLAMP_JAW = block("launch_clamp/jaw"),
		RADAR_DISH = block("radar_dish/dish"),
		SIREN_HEAD = block("warning_siren/head"),
		HATCH_LEAF = block("silo_hatch/leaf"),
		TELEMETRY_LIGHT = block("telemetry_receiver/light"),
		ENGINE_GLOW = block("liquid_rocket_engine/glow"),
		MOTOR_GLOW = block("solid_rocket_motor/glow"),
		DRONE_BODY = block("drone/body"),
		DRONE_ROTOR = block("drone/rotor"),
		PARACHUTE = block("drone/parachute"),
		LAUNCHER_TURRET = block("interceptor_launcher/turret"),
		LAUNCHER_RACK = block("interceptor_launcher/rack"),
		INTERCEPTOR = block("interceptor_launcher/missile");

	private static PartialModel block(String path) {
		return PartialModel.of(CreateBallistix.asResource("block/" + path));
	}

	public static void init() {}

	private CBPartialModels() {}
}
