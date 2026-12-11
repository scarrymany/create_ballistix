package com.scarrymany.createballistix.registry;

import static com.scarrymany.createballistix.CreateBallistix.REGISTRATE;

import com.scarrymany.createballistix.client.render.CargoDropRenderer;
import com.scarrymany.createballistix.client.render.DroneRenderer;
import com.scarrymany.createballistix.client.render.InterceptorRenderer;
import com.scarrymany.createballistix.client.render.RocketDebrisRenderer;
import com.scarrymany.createballistix.client.render.RocketRenderer;
import com.scarrymany.createballistix.client.render.StageDebrisRenderer;
import com.scarrymany.createballistix.client.render.SubmunitionRenderer;
import com.scarrymany.createballistix.content.defence.DecoyFlareEntity;
import com.scarrymany.createballistix.content.defence.InterceptorEntity;
import com.scarrymany.createballistix.content.defence.RocketDebrisEntity;
import com.scarrymany.createballistix.content.drone.CargoDropEntity;
import com.scarrymany.createballistix.content.drone.DroneEntity;
import com.scarrymany.createballistix.content.flight.RocketEntity;
import com.scarrymany.createballistix.content.flight.StageDebrisEntity;
import com.scarrymany.createballistix.content.flight.SubmunitionEntity;
import com.tterrag.registrate.util.entry.EntityEntry;

import net.minecraft.client.renderer.entity.NoopRenderer;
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

	/** Synced every tick like the rocket: its camera is watched at full frame rate. */
	public static final EntityEntry<DroneEntity> DRONE = REGISTRATE
		.entity("recon_drone", DroneEntity::new, MobCategory.MISC)
		.properties(b -> b.sized(0.8f, 0.3f).clientTrackingRange(16).updateInterval(1)
			.setShouldReceiveVelocityUpdates(true).noSummon())
		.renderer(() -> DroneRenderer::new)
		.register();

	public static final EntityEntry<CargoDropEntity> CARGO_DROP = REGISTRATE
		.entity("cargo_drop", CargoDropEntity::new, MobCategory.MISC)
		.properties(b -> b.sized(0.75f, 0.75f).clientTrackingRange(10).updateInterval(2).noSummon())
		.renderer(() -> CargoDropRenderer::new)
		.register();

	/** Fast and short-lived; synced every tick so the scope and the trail keep up with it. */
	public static final EntityEntry<InterceptorEntity> INTERCEPTOR = REGISTRATE
		.entity("interceptor", InterceptorEntity::new, MobCategory.MISC)
		.properties(b -> b.sized(0.3f, 0.3f).clientTrackingRange(32).updateInterval(1)
			.setShouldReceiveVelocityUpdates(true).fireImmune().noSummon())
		.renderer(() -> InterceptorRenderer::new)
		.register();

	/** Only its sparks are drawn, by the entity itself. */
	public static final EntityEntry<DecoyFlareEntity> DECOY_FLARE = REGISTRATE
		.entity("decoy_flare", DecoyFlareEntity::new, MobCategory.MISC)
		.properties(b -> b.sized(0.2f, 0.2f).clientTrackingRange(16).updateInterval(2)
			.setShouldReceiveVelocityUpdates(true).fireImmune().noSummon())
		.renderer(() -> NoopRenderer::new)
		.register();

	public static final EntityEntry<RocketDebrisEntity> ROCKET_DEBRIS = REGISTRATE
		.entity("rocket_debris", RocketDebrisEntity::new, MobCategory.MISC)
		.properties(b -> b.sized(0.45f, 0.45f).clientTrackingRange(16).updateInterval(2)
			.setShouldReceiveVelocityUpdates(true).fireImmune().noSummon())
		.renderer(() -> RocketDebrisRenderer::new)
		.register();

	public static void register() {}
}
