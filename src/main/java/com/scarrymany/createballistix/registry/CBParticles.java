package com.scarrymany.createballistix.registry;

import com.scarrymany.createballistix.CreateBallistix;

import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class CBParticles {
	private static final DeferredRegister<ParticleType<?>> REGISTER = DeferredRegister.create(Registries.PARTICLE_TYPE, CreateBallistix.MOD_ID);

	public static final DeferredHolder<ParticleType<?>, SimpleParticleType>
		PLUME_SMOKE = simple("plume_smoke"),
		PLUME_FIRE = simple("plume_fire"),
		SHOCK_DIAMOND = simple("shock_diamond"),
		IGNITION_SMOKE = simple("ignition_smoke"),
		SPARK = simple("spark"),
		FIREBALL = simple("fireball"),
		MUSHROOM_SMOKE = simple("mushroom_smoke"),
		DUST_CLOUD = simple("dust_cloud"),
		EMBER = simple("ember"),
		CURING_GLOW = simple("curing_glow"),
		IGNITION_FLASH = simple("ignition_flash"),
		SHOCK_DUST = simple("shock_dust"),
		COLUMN_SMOKE = simple("column_smoke"),
		GROUND_FIRE = simple("ground_fire"),
		TRAIL_GLOW = simple("trail_glow");

	private static DeferredHolder<ParticleType<?>, SimpleParticleType> simple(String name) {
		// alwaysShow = true: plumes and blasts must be visible from far away
		return REGISTER.register(name, () -> new SimpleParticleType(true));
	}

	public static void register(IEventBus modBus) {
		REGISTER.register(modBus);
	}
}
