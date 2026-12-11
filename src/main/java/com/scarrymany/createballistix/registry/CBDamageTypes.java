package com.scarrymany.createballistix.registry;

import com.scarrymany.createballistix.CreateBallistix;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

/** Damage types are data driven; their JSON lives in data/create_ballistix/damage_type. */
public class CBDamageTypes {
	public static final ResourceKey<DamageType>
		BLAST = key("blast"),
		ROCKET_IMPACT = key("rocket_impact"),
		ROCKET_EXHAUST = key("rocket_exhaust"),
		SHRAPNEL = key("shrapnel");

	private static ResourceKey<DamageType> key(String name) {
		return ResourceKey.create(Registries.DAMAGE_TYPE, CreateBallistix.asResource(name));
	}
}
