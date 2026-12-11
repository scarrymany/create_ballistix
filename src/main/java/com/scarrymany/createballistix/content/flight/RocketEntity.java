package com.scarrymany.createballistix.content.flight;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import javax.annotation.Nullable;

import org.joml.Vector3f;

import com.scarrymany.createballistix.client.CBClientHooks;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.config.CBServerConfig;
import com.scarrymany.createballistix.content.defence.DecoyFlareEntity;
import com.scarrymany.createballistix.content.defence.RocketDebrisEntity;
import com.scarrymany.createballistix.content.explosion.BallistixExplosion;
import com.scarrymany.createballistix.content.launch.LaunchClampBlockEntity;
import com.scarrymany.createballistix.content.rocket.RocketBlueprint;
import com.scarrymany.createballistix.content.rocket.SegmentRole;
import com.scarrymany.createballistix.content.rocket.WarheadType;
import com.scarrymany.createballistix.physics.DVec;
import com.scarrymany.createballistix.physics.FlightConstants;
import com.scarrymany.createballistix.physics.FlightEnvironment;
import com.scarrymany.createballistix.physics.FlightModel;
import com.scarrymany.createballistix.physics.FlightPhase;
import com.scarrymany.createballistix.physics.FlightPlan;
import com.scarrymany.createballistix.physics.FlightState;
import com.scarrymany.createballistix.physics.RocketSpec;
import com.scarrymany.createballistix.physics.StageBurn;
import com.scarrymany.createballistix.registry.CBEntities;
import com.scarrymany.createballistix.registry.CBGameRules;
import com.scarrymany.createballistix.registry.CBSounds;
import com.scarrymany.createballistix.network.InterceptFxPacket;
import com.scarrymany.createballistix.util.DVecs;

import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A rocket in flight. The server runs {@link FlightModel} every tick and is authoritative; clients receive position
 * and velocity through the normal entity tracker (every tick), plus the heading, phase, thrust and current stage as
 * synced data, and draw the remaining segments as block models along the heading (see DECISIONS.md, D-10).
 */
public class RocketEntity extends Entity implements IEntityWithComplexSpawn {
	private static final EntityDataAccessor<Vector3f> HEADING =
		SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.VECTOR3);
	private static final EntityDataAccessor<Byte> PHASE =
		SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Float> THRUST =
		SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> STAGE_START =
		SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Boolean> TUMBLING =
		SynchedEntityData.defineId(RocketEntity.class, EntityDataSerializers.BOOLEAN);

	/** Flights longer than this end in self-destruction. */
	private static final int MAX_LIFETIME = 6000;
	private static final int TELEMETRY_INTERVAL = 5;
	private static final double WATER_DENSITY = 0.6;
	/** Flares one decoy dispenser carries. */
	public static final int FLARES_PER_DISPENSER = 3;
	/** Ticks between two flares while an interceptor closes in. */
	private static final int FLARE_INTERVAL = 6;

	private RocketBlueprint blueprint = new RocketBlueprint(List.of(), new int[0]);
	@Nullable
	private FlightPlan plan;
	@Nullable
	private FlightState flight;
	@Nullable
	private RocketSpec spec;
	@Nullable
	private GlobalPos controller;
	@Nullable
	private Direction deflector;
	private final List<BlockPos> clamps = new ArrayList<>();
	@Nullable
	private DVec target;
	@Nullable
	private ChunkPos ticketChunk;
	@Nullable
	private Vec3 pendingHit;
	private int lastEta = -1;
	private final Random random = new Random();
	/** Hit by an interceptor low over the ground: engine dead, falling, maybe still armed (see {@link #intercepted}). */
	private boolean crippled;
	private boolean lateArmed;
	private int flaresUsed;
	private int flareCooldown;
	private int threatTicks;

	// client
	public Vector3f prevHeading = new Vector3f(0, 1, 0);
	private boolean clientStarted;

	public RocketEntity(EntityType<?> type, Level level) {
		super(type, level);
		noPhysics = true;
	}

	/** Creates and spawns a rocket standing on a pad. */
	public static RocketEntity launch(ServerLevel level, RocketBlueprint blueprint, FlightPlan plan, DVec start,
									  @Nullable GlobalPos controller, @Nullable Direction deflector,
									  List<BlockPos> clamps, @Nullable DVec target) {
		RocketEntity rocket = new RocketEntity(CBEntities.ROCKET.get(), level);
		rocket.blueprint = blueprint;
		rocket.plan = plan;
		rocket.controller = controller;
		rocket.deflector = deflector;
		rocket.clamps.addAll(clamps);
		rocket.target = target;
		rocket.setPos(start.x(), start.y(), start.z());
		rocket.initFlight(start);
		level.addFreshEntity(rocket);
		level.playSound(null, BlockPos.containing(DVecs.vec(start)), CBSounds.IGNITION.get(), SoundSource.BLOCKS, 8, 1);
		return rocket;
	}

	private FlightConstants constants() {
		return CBConfigs.server().flightConstants();
	}

	private void initFlight(DVec start) {
		spec = blueprint.toSpec(constants());
		flight = new FlightState(start, spec, constants());
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(HEADING, new Vector3f(0, 1, 0));
		builder.define(PHASE, (byte) 0);
		builder.define(THRUST, 0f);
		builder.define(STAGE_START, 0);
		builder.define(TUMBLING, false);
	}

	// ================================================================== accessors (both sides)

	public RocketBlueprint getBlueprint() {
		return blueprint;
	}

	public int getStageStart() {
		return entityData.get(STAGE_START);
	}

	public Vector3f getHeading() {
		return entityData.get(HEADING);
	}

	public FlightPhase getPhase() {
		FlightPhase[] values = FlightPhase.values();
		return values[Mth.clamp(entityData.get(PHASE), 0, values.length - 1)];
	}

	public float getThrust() {
		return entityData.get(THRUST);
	}

	public boolean isTumbling() {
		return entityData.get(TUMBLING);
	}

	@Nullable
	public GlobalPos getController() {
		return controller;
	}

	/** Whether air defence should still shoot at this rocket: it has left the pad and is not already going down. */
	public boolean engageable() {
		return !isRemoved() && flight != null && flight.phase != FlightPhase.HOLD && !crippled;
	}

	public boolean isCrippled() {
		return crippled;
	}

	/**
	 * Where this rocket would come down if it flew on unpowered from here, as a radar would work it out from its
	 * track. A guided rocket in its final dive steers onto its aim point, so that is where it lands.
	 */
	@Nullable
	public Vec3 predictImpact(double groundY) {
		if (flight == null || spec == null)
			return null;
		if (flight.phase == FlightPhase.TERMINAL && plan != null && plan.target() != null)
			return DVecs.vec(plan.target());
		FlightModel.Prediction p = FlightModel.predictImpact(flight, spec, constants(), groundY, 2400);
		return p == null ? null : DVecs.vec(p.impact());
	}

	/** Flares still in the rocket's decoy dispensers. */
	public int flaresLeft() {
		int dispensers = 0;
		for (int i = getStageStart(); i < blueprint.height(); i++)
			if (blueprint.role(i) == SegmentRole.DECOY)
				dispensers++;
		return Math.max(0, dispensers * FLARES_PER_DISPENSER - flaresUsed);
	}

	/** Called every tick by an interceptor closing in: the dispensers start throwing flares. */
	public void threatened() {
		threatTicks = 10;
	}

	public int visibleHeight() {
		return Math.max(0, blueprint.height() - getStageStart());
	}

	/** Whether the stage currently burning is driven by solid motors (thicker, brighter plume). */
	public boolean solidStage() {
		for (int i = getStageStart(); i < blueprint.height(); i++) {
			SegmentRole role = blueprint.role(i);
			if (role == SegmentRole.SOLID_MOTOR)
				return true;
			if (role == SegmentRole.LIQUID_ENGINE || role == SegmentRole.SEPARATOR)
				return false;
		}
		return false;
	}

	// ================================================================== ticking

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			clientTick();
			return;
		}
		if (flight == null || spec == null || plan == null) {
			discard();
			return;
		}
		ServerLevel server = (ServerLevel) level();
		CBServerConfig cfg = CBConfigs.server();
		if (tickCount == 1)
			RocketTracker.add(this);

		pendingHit = null;
		FlightState s = flight;
		FlightEnvironment env = new FlightEnvironment() {
			@Override
			public double density(DVec pos) {
				BlockPos p = BlockPos.containing(pos.x(), pos.y(), pos.z());
				if (level().isLoaded(p) && level().getFluidState(p).is(FluidTags.WATER))
					return WATER_DENSITY;
				return constants().airDensity(pos.y());
			}

			@Override
			public boolean substep(DVec from, DVec to) {
				return checkHit(from, to, s.heading);
			}
		};
		// a crippled rocket tumbles hard from the start (see FlightModel's tumble growth)
		double tumbleAfter = crippled ? s.distanceFlown - 160 : cfg.tumbleAfterBlocks.get();
		int events = FlightModel.tick(s, spec, plan, constants(), env, random, tumbleAfter);
		if (threatTicks > 0) {
			threatTicks--;
			if (--flareCooldown <= 0 && flaresLeft() > 0)
				throwFlare(server);
		}

		setPos(s.pos.x(), s.pos.y(), s.pos.z());
		setDeltaMovement(DVecs.vec(s.vel));
		entityData.set(HEADING, new Vector3f((float) s.heading.x(), (float) s.heading.y(), (float) s.heading.z()));
		entityData.set(PHASE, (byte) s.phase.ordinal());
		entityData.set(THRUST, (float) (s.burn == null || !s.phase.powered() ? 0 : Math.min(1, s.burn.thrust()
			/ Math.max(1e-6, spec.liftoffThrust(constants())))));
		entityData.set(TUMBLING, s.tumbling);

		if ((events & FlightModel.EVENT_LIFTOFF) != 0)
			releaseClamps();
		if ((events & FlightModel.EVENT_STAGE_SEPARATED) != 0)
			separate(server);
		if ((events & FlightModel.EVENT_IGNITION) != 0)
			level().playSound(null, blockPosition(), CBSounds.IGNITION.get(), SoundSource.NEUTRAL, 6, 1.2f);
		if (s.phase == FlightPhase.HOLD || s.phase == FlightPhase.RAIL && s.phaseTicks < 20)
			scorchPad(server);

		updateTickets(server);
		if (tickCount % TELEMETRY_INTERVAL == 0)
			report(Telemetry.Result.IN_FLIGHT);

		if ((events & FlightModel.EVENT_HIT) != 0) {
			Vec3 at = pendingHit != null ? pendingHit : position();
			if (crippled && !lateArmed)
				breakApart(server, at);
			else
				detonate(server, at);
			return;
		}
		if (!level().getWorldBorder().isWithinBounds(blockPosition()) || getY() < level().getMinBuildHeight() - 64
			|| tickCount > MAX_LIFETIME || s.horizontalDistanceFromStart() > cfg.maxRange.get() * 1.5) {
			selfDestruct(server);
		}
	}

	/** Raycasts the nose along one integration substep. */
	private boolean checkHit(DVec from, DVec to, DVec heading) {
		if (flight != null && flight.phase == FlightPhase.HOLD)
			return false;
		double nose = Math.max(1, visibleHeight());
		Vec3 a = DVecs.vec(from.add(heading.scale(nose)));
		Vec3 b = DVecs.vec(to.add(heading.scale(nose)));
		if (!level().isLoaded(BlockPos.containing(b)))
			return false;
		BlockHitResult block = level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
			this));
		Vec3 end = block.getType() == HitResult.Type.MISS ? b : block.getLocation();
		EntityHitResult entity = ProjectileUtil.getEntityHitResult(level(), this, a, end,
			new AABB(a, end).inflate(0.6), e -> e.isPickable() && !e.isSpectator() && !(e instanceof RocketEntity)
				&& !(e instanceof StageDebrisEntity), 0.3f);
		if (entity != null) {
			pendingHit = entity.getLocation();
			return true;
		}
		if (block.getType() != HitResult.Type.MISS) {
			pendingHit = block.getLocation();
			return true;
		}
		return false;
	}

	private void releaseClamps() {
		for (BlockPos p : clamps)
			if (level().getBlockEntity(p) instanceof LaunchClampBlockEntity clamp)
				clamp.release();
	}

	/** Without a flame deflector the exhaust sets fire to flammable things around the pad. */
	private void scorchPad(ServerLevel server) {
		if (deflector != null || !server.getGameRules().getBoolean(CBGameRules.BLOCK_DAMAGE) || random.nextInt(4) != 0)
			return;
		BlockPos base = BlockPos.containing(getX(), getY() - 1, getZ());
		BlockPos p = base.offset(random.nextInt(9) - 4, random.nextInt(3) - 1, random.nextInt(9) - 4);
		if (server.getBlockState(p).isAir() && BaseFireBlock.canBePlacedAt(server, p, Direction.UP)
			&& server.getBlockState(p.below()).isFlammable(server, p.below(), Direction.UP))
			server.setBlockAndUpdate(p, BaseFireBlock.getState(server, p));
	}

	private void separate(ServerLevel server) {
		if (flight == null)
			return;
		int k = flight.stageIndex;
		int from = getStageStart();
		int to = k < blueprint.stageStarts.size() ? blueprint.stageStarts.get(k) : blueprint.height();
		if (to <= from)
			return;
		RocketBlueprint shed = new RocketBlueprint(new ArrayList<>(blueprint.states.subList(from, to)),
			Arrays.copyOfRange(blueprint.fuel, from, to));
		StageDebrisEntity debris = StageDebrisEntity.create(server, shed, position(), getDeltaMovement(),
			flight.heading);
		server.addFreshEntity(debris);

		// the remaining rocket starts where the shed stage ended
		DVec shift = flight.heading.scale(to - from);
		flight.pos = flight.pos.add(shift);
		setPos(flight.pos.x(), flight.pos.y(), flight.pos.z());
		entityData.set(STAGE_START, to);
		level().playSound(null, blockPosition(), CBSounds.STAGING.get(), SoundSource.NEUTRAL, 5, 1);
	}

	private void updateTickets(ServerLevel server) {
		ChunkPos now = chunkPosition();
		if (!now.equals(ticketChunk)) {
			RocketChunkLoading.move(server, this, ticketChunk, now);
			ticketChunk = now;
		}
	}

	private void report(Telemetry.Result result) {
		if (flight == null || spec == null)
			return;
		if (tickCount % 20 == 0 && target != null && flight.phase != FlightPhase.HOLD) {
			FlightModel.Prediction p = FlightModel.predictImpact(flight, spec, constants(), target.y(), 1200);
			lastEta = p == null ? -1 : p.ticks();
		}
		int fuel = 0, capacity = 0;
		for (int i = flight.stageIndex; i < spec.stages().size(); i++)
			capacity += spec.stages().get(i).liquidFuelMb();
		StageBurn burn = flight.burn;
		if (burn != null)
			fuel += burn.fuelMb();
		for (int i = flight.stageIndex + 1; i < spec.stages().size(); i++)
			fuel += spec.stages().get(i).liquidFuelMb();
		int percent = capacity == 0 ? (burn != null && burn.solidBurning() ? 100 : 0) : fuel * 100 / capacity;
		RocketTracker.report(controller, new Telemetry((int) getY(), (int) Math.round(flight.vel.length() * 20),
			percent, flight.phase, result == Telemetry.Result.IN_FLIGHT ? lastEta : 0, result, blockPosition(),
			level().getGameTime()));
	}

	private void detonate(ServerLevel server, Vec3 at) {
		WarheadType warhead = blueprint.warheadIndex >= getStageStart() ? blueprint.warhead() : null;
		report(Telemetry.Result.HIT);
		BallistixExplosion.detonate(server, at, getDeltaMovement(), warhead, this);
		wreckage(server, at);
		discardFlight();
	}

	/** Pieces of the hull the blast throws up out of the crater; they burn out into Rocket Scrap. */
	private void wreckage(ServerLevel server, Vec3 at) {
		int from = getStageStart();
		int n = blueprint.height() - from;
		if (n <= 0)
			return;
		int count = 2 + random.nextInt(2);
		for (int i = 0; i < count; i++) {
			Vec3 v = new Vec3(random.nextGaussian() * 0.35, 0.7 + random.nextDouble() * 0.4, random.nextGaussian() * 0.35);
			server.addFreshEntity(RocketDebrisEntity.create(server, blueprint.states.get(from + random.nextInt(n)),
				at.add(0, 1.5, 0), v));
		}
	}

	private void throwFlare(ServerLevel server) {
		flaresUsed++;
		flareCooldown = FLARE_INTERVAL;
		Vec3 side = new Vec3(random.nextGaussian(), 0.3 + random.nextDouble() * 0.5, random.nextGaussian()).normalize();
		Vec3 at = position().add(DVecs.vec(flight.heading).scale(Math.max(1, visibleHeight()) * 0.5));
		server.addFreshEntity(DecoyFlareEntity.create(server, at, getDeltaMovement().scale(0.6).add(side.scale(0.5))));
		level().playSound(null, BlockPos.containing(at), CBSounds.DECOY_FLARE.get(), SoundSource.NEUTRAL, 3,
			0.9f + random.nextFloat() * 0.2f);
	}

	/**
	 * An interceptor's warhead went off next to this rocket. High up the rocket is torn apart in the air and only
	 * burning pieces come down. Low over the ground its engine dies and it falls, and an armed warhead that was
	 * stopped too late can still go off where it lands.
	 */
	public void intercepted(ServerLevel server, Vec3 at) {
		if (flight == null || spec == null || plan == null || isRemoved())
			return;
		CBServerConfig cfg = CBConfigs.server();
		boolean warhead = blueprint.warheadIndex >= getStageStart();
		int ground = server.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
			blockPosition().getX(), blockPosition().getZ());
		boolean low = getY() - ground < cfg.lateInterceptAltitude.get();
		PacketDistributor.sendToPlayersNear(server, null, at.x, at.y, at.z, 1024,
			new InterceptFxPacket(at, low && warhead ? InterceptFxPacket.CRIPPLED : InterceptFxPacket.KILL));
		if (warhead && low) {
			crippled = true;
			lateArmed = random.nextDouble() < cfg.lateDetonationChance.get();
			plan = plan.withTarget(null);
			flight.burn = null;
			flight.tumbling = true;
			flight.setPhase(FlightPhase.BALLISTIC);
			flight.vel = flight.vel.scale(0.6).add(new DVec(random.nextGaussian() * 0.3, 0.1, random.nextGaussian() * 0.3));
			entityData.set(TUMBLING, true);
			return;
		}
		scatterDebris(server, at, 6 + random.nextInt(4));
		report(Telemetry.Result.INTERCEPTED);
		discardFlight();
	}

	/** A crippled rocket whose warhead did not go off: it breaks up where it lands, with no blast. */
	private void breakApart(ServerLevel server, Vec3 at) {
		server.sendParticles(com.scarrymany.createballistix.registry.CBParticles.DUST_CLOUD.get(), at.x, at.y, at.z,
			24, 1.2, 0.4, 1.2, 0.05);
		level().playSound(null, BlockPos.containing(at), CBSounds.DEBRIS.get(), SoundSource.NEUTRAL, 4, 0.8f);
		scatterDebris(server, at.add(0, 0.5, 0), 4);
		report(Telemetry.Result.INTERCEPTED);
		discardFlight();
	}

	/** Burning pieces of the rocket's own segments, thrown out of {@code at}. */
	private void scatterDebris(ServerLevel server, Vec3 at, int count) {
		int from = getStageStart();
		int n = blueprint.height() - from;
		if (n <= 0)
			return;
		Vec3 v = getDeltaMovement();
		for (int i = 0; i < count; i++) {
			Vec3 kick = new Vec3(random.nextGaussian(), random.nextDouble() * 0.8, random.nextGaussian()).scale(0.35);
			server.addFreshEntity(RocketDebrisEntity.create(server, blueprint.states.get(from + random.nextInt(n)), at,
				v.scale(0.35).add(kick)));
		}
	}

	private void selfDestruct(ServerLevel server) {
		report(Telemetry.Result.SELF_DESTRUCT);
		BallistixExplosion.selfDestruct(server, position());
		discardFlight();
	}

	private void discardFlight() {
		RocketTracker.remove(this);
		if (level() instanceof ServerLevel server && ticketChunk != null)
			RocketChunkLoading.move(server, this, ticketChunk, null);
		ticketChunk = null;
		discard();
	}

	@Override
	public void remove(RemovalReason reason) {
		if (!level().isClientSide) {
			RocketTracker.remove(this);
			if (level() instanceof ServerLevel server && ticketChunk != null && reason.shouldDestroy())
				RocketChunkLoading.move(server, this, ticketChunk, null);
		}
		super.remove(reason);
	}

	// ================================================================== client

	private void clientTick() {
		Vector3f h = getHeading();
		prevHeading.set(h);
		if (!clientStarted) {
			clientStarted = true;
			CatnipServices.PLATFORM.executeOnClientOnly(() -> () -> CBClientHooks.rocketAppeared(this));
		}
		CatnipServices.PLATFORM.executeOnClientOnly(() -> () -> CBClientHooks.rocketTick(this));
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		double d = 512;
		return distance < d * d;
	}

	@Override
	public AABB getBoundingBoxForCulling() {
		double h = Math.max(1, visibleHeight());
		return getBoundingBox().inflate(h, h, h);
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
		return false;
	}

	// ================================================================== persistence

	@Override
	public void writeSpawnData(RegistryFriendlyByteBuf buf) {
		blueprint.write(buf);
	}

	@Override
	public void readSpawnData(RegistryFriendlyByteBuf buf) {
		blueprint = RocketBlueprint.read(buf);
	}

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.put("Blueprint", blueprint.write());
		if (controller != null)
			GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, controller).result().ifPresent(t -> tag.put("Controller", t));
		if (deflector != null)
			tag.putString("Deflector", deflector.getSerializedName());
		if (target != null)
			tag.put("Target", DVecs.write(target));
		ListTag clampList = new ListTag();
		for (BlockPos p : clamps)
			clampList.add(NbtUtils.writeBlockPos(p));
		tag.put("Clamps", clampList);
		tag.putInt("StageStart", getStageStart());
		tag.putBoolean("Crippled", crippled);
		tag.putBoolean("LateArmed", lateArmed);
		tag.putInt("FlaresUsed", flaresUsed);
		if (plan != null) {
			CompoundTag p = new CompoundTag();
			p.putDouble("Pitch", plan.pitch());
			p.putDouble("Azimuth", plan.azimuth());
			if (plan.target() != null)
				p.put("Guidance", DVecs.write(plan.target()));
			p.putDouble("Rail", plan.railBlocks());
			p.putInt("Hold", plan.holdTicks());
			p.putDouble("Cutoff", plan.cutoffTicks());
			tag.put("Plan", p);
		}
		if (flight != null) {
			FlightState s = flight;
			CompoundTag f = new CompoundTag();
			f.put("Pos", DVecs.write(s.pos));
			f.put("Vel", DVecs.write(s.vel));
			f.put("Heading", DVecs.write(s.heading));
			f.put("Start", DVecs.write(s.start));
			f.put("TumbleAxis", DVecs.write(s.tumbleAxis));
			f.putString("Phase", s.phase.name());
			f.putInt("Tick", s.tick);
			f.putInt("PhaseTicks", s.phaseTicks);
			f.putInt("Stage", s.stageIndex);
			f.putDouble("Distance", s.distanceFlown);
			f.putDouble("Throttle", s.throttle);
			f.putBoolean("Tumbling", s.tumbling);
			f.putInt("BurnTicks", s.burnTicks);
			f.putBoolean("CutOff", s.cutOff);
			if (s.burn != null) {
				f.putInt("BurnFuel", s.burn.fuelMb());
				f.putInt("BurnSolid", s.burn.solidTicks());
				f.putBoolean("BurnIgnited", s.burn.ignited());
			}
			tag.put("Flight", f);
		}
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		blueprint = RocketBlueprint.read(tag.getCompound("Blueprint"), level().holderLookup(Registries.BLOCK));
		controller = tag.contains("Controller")
			? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get("Controller")).result().orElse(null) : null;
		deflector = tag.contains("Deflector") ? Direction.byName(tag.getString("Deflector")) : null;
		target = tag.contains("Target") ? DVecs.read(tag.getCompound("Target")) : null;
		clamps.clear();
		for (Tag t : tag.getList("Clamps", Tag.TAG_INT_ARRAY))
			NbtUtils.readBlockPos(wrap(t), "P").ifPresent(clamps::add);
		entityData.set(STAGE_START, tag.getInt("StageStart"));
		crippled = tag.getBoolean("Crippled");
		lateArmed = tag.getBoolean("LateArmed");
		flaresUsed = tag.getInt("FlaresUsed");
		if (!tag.contains("Plan") || !tag.contains("Flight") || blueprint.height() == 0)
			return;
		CompoundTag p = tag.getCompound("Plan");
		plan = new FlightPlan(p.getDouble("Pitch"), p.getDouble("Azimuth"),
			p.contains("Guidance") ? DVecs.read(p.getCompound("Guidance")) : null, p.getDouble("Rail"),
			p.getInt("Hold"), p.getDouble("Cutoff"));
		CompoundTag f = tag.getCompound("Flight");
		initFlight(DVecs.read(f.getCompound("Start")));
		FlightState s = flight;
		s.pos = DVecs.read(f.getCompound("Pos"));
		s.vel = DVecs.read(f.getCompound("Vel"));
		s.heading = DVecs.read(f.getCompound("Heading"));
		s.tumbleAxis = DVecs.read(f.getCompound("TumbleAxis"));
		try {
			s.phase = FlightPhase.valueOf(f.getString("Phase"));
		} catch (IllegalArgumentException e) {
			s.phase = FlightPhase.BALLISTIC;
		}
		s.tick = f.getInt("Tick");
		s.phaseTicks = f.getInt("PhaseTicks");
		s.stageIndex = Mth.clamp(f.getInt("Stage"), 0, Math.max(0, spec.stages().size() - 1));
		s.distanceFlown = f.getDouble("Distance");
		s.throttle = f.getDouble("Throttle");
		s.tumbling = f.getBoolean("Tumbling");
		s.burnTicks = f.getInt("BurnTicks");
		s.cutOff = f.getBoolean("CutOff");
		if (!spec.stages().isEmpty() && f.contains("BurnFuel") && !crippled)
			s.burn = new StageBurn(spec.stages().get(s.stageIndex), constants(), f.getInt("BurnFuel"),
				f.getInt("BurnSolid"), f.getBoolean("BurnIgnited"));
		if (crippled)
			s.burn = null;
	}

	private static CompoundTag wrap(Tag t) {
		CompoundTag c = new CompoundTag();
		c.put("P", t);
		return c;
	}
}
