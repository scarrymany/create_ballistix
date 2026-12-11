package com.scarrymany.createballistix.registry;

import static com.scarrymany.createballistix.CreateBallistix.REGISTRATE;

import com.scarrymany.createballistix.client.render.RocketRenderer;
import com.scarrymany.createballistix.client.render.StageDebrisRenderer;
import com.scarrymany.createballistix.client.render.SubmunitionRenderer;
import com.scarrymany.createballistix.content.flight.RocketEntity;
import com.scarrymany.createballistix.content.flight.StageDebrisEntity;
import com.scarrymany.createballistix.content.flight.SubmunitionEntity;
import com.tterrag.registrate.util.entry.EntityEntry;

import net.minecraft.world.entity.MobCategory;

public class CBEntities {
	/** Tracked from far away (32 chunks) and synced every tick: rockets are fast and meant to be watched. */
	public static final EntityEntry<RocketEntity> ROCKET = REGISTRATE
		.entity("rocket", RocketEntity::new, MobCategory.MISC)
		.properties(b -> b.sized(0.9f, 0.9f).clientTrackingRange(32).updateInterval(1)
			.setShouldReceiveVelocityUpdates(true).fireImmune().noSummon())
		.renderer(() -> RocketRenderer::new)
		.register();

	public static final EntityEntry<StageDebrisEntity> STAGE_DEBRIS = REGISTRATE
		.entity("stage_debris", StageDebrisEntity::new, MobCategory.MISC)
		.properties(b -> b.sized(0.9f, 0.9f).clientTrackingRange(16).updateInterval(2)
			.setShouldReceiveVelocityUpdates(true).fireImmune().noSummon())
		.renderer(() -> StageDebrisRenderer::new)
		.register();

	public static final EntityEntry<SubmunitionEntity> SUBMUNITION = REGISTRATE
		.entity("submunition", SubmunitionEntity::new, MobCategory.MISC)
		.properties(b -> b.sized(0.4f, 0.4f).clientTrackingRange(10).updateInterval(2)
			.setShouldReceiveVelocityUpdates(true).fireImmune().noSummon())
		.renderer(() -> SubmunitionRenderer::new)
		.register();

	public static void register() {}
}
