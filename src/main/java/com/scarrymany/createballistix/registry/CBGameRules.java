package com.scarrymany.createballistix.registry;

import net.minecraft.world.level.GameRules;

public class CBGameRules {
	/** When false, Ballistix warheads and debris never break blocks (entities are still hurt). */
	public static GameRules.Key<GameRules.BooleanValue> BLOCK_DAMAGE;

	public static void register() {
		BLOCK_DAMAGE = GameRules.register("ballistixBlockDamage", GameRules.Category.MISC,
			GameRules.BooleanValue.create(true));
	}
}
