package com.scarrymany.createballistix.content.rocket;

import net.minecraft.util.StringRepresentable;

/** Warhead behaviours. Power is in vanilla explosion units (TNT = 4). */
public enum WarheadType implements StringRepresentable {
	HIGH_EXPLOSIVE("he", 3, 6),
	INCENDIARY("incendiary", 3, 2.5f),
	CLUSTER("cluster", 4, 2.5f),
	BUNKER_BUSTER("bunker_buster", 5, 5),
	MINING_CHARGE("mining_charge", 3, 4);

	private final String id;
	private final double mass;
	private final float power;

	WarheadType(String id, double mass, float power) {
		this.id = id;
		this.mass = mass;
		this.power = power;
	}

	public double mass() {
		return mass;
	}

	public float power() {
		return power;
	}

	public String id() {
		return id;
	}

	@Override
	public String getSerializedName() {
		return id;
	}
}
