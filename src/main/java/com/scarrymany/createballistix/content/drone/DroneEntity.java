package com.scarrymany.createballistix.content.drone;

import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.client.CBClientHooks;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.config.CBServerConfig;
import com.scarrymany.createballistix.content.explosion.BallistixExplosion;
import com.scarrymany.createballistix.content.flight.RocketChunkLoading;
import com.scarrymany.createballistix.content.rocket.WarheadBlock;
import com.scarrymany.createballistix.content.rocket.WarheadType;
import com.scarrymany.createballistix.registry.CBDataComponents;
import com.scarrymany.createballistix.registry.CBEntities;
import com.scarrymany.createballistix.registry.CBItems;
import com.scarrymany.createballistix.util.DVecs;

import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * A small quadcopter with a camera. The server flies it and is authoritative; clients get position and velocity
 * every tick through the entity tracker and smooth them out themselves (see {@link #lerpTo}). Pilots watch it
 * through a Drone Tablet tuned to its channel.
 */
public class DroneEntity extends Entity {
	private static final EntityDataAccessor<Integer> CHANNEL =
		SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Byte> MODE =
		SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.BYTE);
	private static final EntityDataAccessor<Float> BATTERY =
		SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Byte> WARHEAD =
		SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.BYTE);
	/** Bumped on every hit the drone takes, so clients can jolt the picture. */
	private static final EntityDataAccessor<Integer> HITS =
		SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<BlockPos> HOME =
		SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.BLOCK_POS);
	private static final EntityDataAccessor<Optional<BlockPos>> TARGET =
		SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
	/** The package hung under a delivering drone; empty otherwise. */
	private static final EntityDataAccessor<ItemStack> CARGO =
		SynchedEntityData.defineId(DroneEntity.class, EntityDataSerializers.ITEM_STACK);

	public static final double ORBIT_RADIUS = 16, MIN_ORBIT_RADIUS = 4, MAX_ORBIT_RADIUS = 64;
	public static final double ORBIT_ALTITUDE = 20, MIN_ORBIT_ALTITUDE = 3, MAX_ORBIT_ALTITUDE = 96;
	/** Farthest a pilot may put an orbit or strike point from the drone. */
	public static final double MAX_POINT_DISTANCE = 512;

	private static final double ORBIT_SPEED = 0.45;
	private static final double ACCEL = 0.08, DIVE_ACCEL = 0.16;
	private static final double APPROACH_GAIN = 0.15;
	private static final double GRAVITY = 0.06, FALL_DRAG = 0.98;
	private static final double LAND_SPEED = 0.12;
	/** A landing drone holds its height until it is this close above its landing spot, then comes straight down. */
	private static final double LAND_CENTRE = 0.2;
	/** Sink rate of a drone with a flat battery, and how fast it gets there. */
	private static final double DESCENT_SPEED = 0.12, DESCENT_ACCEL = 0.02;
	/** Manual flight: change of velocity per tick speeding up and braking, climb as a share of the top speed. */
	private static final double MANUAL_ACCEL = 0.035, MANUAL_BRAKE = 0.05, MANUAL_CLIMB = 0.6, MANUAL_BOOST = 1.6;
	private static final double CLEARANCE = 3;
	private static final double RETURN_HEIGHT = 12;
	/** The dive starts when the target is this many times closer horizontally than it is below. */
	private static final double DIVE_RATIO = 1.1;
	private static final double HIT_RADIUS = 1.2;
	private static final double CRASH_SPEED = 0.35, CRASH_DAMAGE_PER_SPEED = 5;
	private static final double INPUT_RADIUS_STEP = 0.3, INPUT_ALTITUDE_STEP = 0.25;
	private static final int INPUT_TIMEOUT = 5;
	private static final int LINK_CHECK_INTERVAL = 10;
	/** Ticks without a pilot before a circling drone gives up and flies home, as a real failsafe does. */
	private static final int FAILSAFE_TICKS = 100;
	private static final float WARHEAD_DRAIN = 1.25f;
	private static final float MAX_YAW_STEP = 12;
	private static final int LERP_STEPS = 2;
	private static final float ROTOR_MAX_SPEED = 75, ROTOR_SPIN_UP = 6, ROTOR_SPIN_DOWN = 2;
	/** The package is let go once the drone hovers this close to the drop point, and nearly still. */
	private static final double DROP_RADIUS = 1.5, DROP_MAX_SPEED = 0.08;
	/** Longest a delivering drone hovers over the drop point waiting for its crate to touch down. */
	private static final int DROP_WAIT_TICKS = 400;
	/** Battery a delivery must leave over the round trip, for take-off, hovering and landing. */
	private static final int DELIVERY_SPARE_TICKS = 600;
	/** Distances ahead, in blocks, at which a cruising drone checks the ground so it climbs before a hill. */
	private static final double[] LOOKAHEAD = {8, 16, 24};
	/** Climbs straight up until this close to its cruise height before heading off, to clear what stands around. */
	private static final double CLIMB_MARGIN = 3;

	public enum Command {
		SURVEIL, STRIKE, RETURN, LAND, ORBIT_HERE,
		/** Takes the drone into hand flight, or out of it again (it then circles where it is). */
		MANUAL
	}

	private Vec3 orbitCenter = Vec3.ZERO;
	private double orbitRadius = ORBIT_RADIUS;
	private double orbitAltitude = ORBIT_ALTITUDE;
	private int orbitDirection = 1;
	private double orbitAngle;
	@Nullable
	private Vec3 strikePoint;
	private boolean diving;
	@Nullable
	private Vec3 dropPoint;
	/** Ticks since the package was let go, or -1 while it is still on board. */
	private int dropWait = -1;
	@Nullable
	private UUID crate;
	/** Who sent the current delivery; told when the package is dropped and when the drone is back. */
	@Nullable
	private UUID sender;
	private float health;
	private int noLinkTicks;
	private int inputForward, inputStrafe, inputVertical, inputUntil;
	private float inputYaw;
	private boolean inputBoost;
	/** Where a landing drone sets down: its dock when it comes home, else the spot under it when told to land. */
	@Nullable
	private Vec3 landSpot;
	@Nullable
	private ChunkPos ticketChunk;

	// client
	private double lerpX, lerpY, lerpZ;
	private float lerpYRot, lerpXRot;
	private int lerpSteps;
	public float rotorAngle, rotorAngleO;
	private float rotorSpeed;
	private boolean clientStarted;

	public DroneEntity(EntityType<?> type, Level level) {
		super(type, level);
		health = maxHealth();
	}

	public static DroneEntity place(ServerLevel level, Vec3 at, float yaw, DroneData data) {
		DroneEntity drone = new DroneEntity(CBEntities.DRONE.get(), level);
		drone.moveTo(at.x, at.y, at.z, yaw, 0);
		drone.setChannel(data.channel());
		drone.setBattery(data.battery());
		drone.setWarhead(data.warhead().orElse(null));
		drone.entityData.set(HOME, BlockPos.containing(at));
		drone.orbitCenter = at;
		level.addFreshEntity(drone);
		return drone;
	}

	private static float maxHealth() {
		return CBConfigs.serverLoaded() ? CBConfigs.server().droneHealth.get().floatValue() : 6;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(CHANNEL, DroneChannel.DEFAULT);
		builder.define(MODE, (byte) DroneMode.LANDED.ordinal());
		builder.define(BATTERY, 1f);
		builder.define(WARHEAD, (byte) -1);
		builder.define(HITS, 0);
		builder.define(HOME, BlockPos.ZERO);
		builder.define(TARGET, Optional.empty());
		builder.define(CARGO, ItemStack.EMPTY);
	}

	// ================================================================== accessors (both sides)

	public int getChannel() {
		return entityData.get(CHANNEL);
	}

	public void setChannel(int channel) {
		entityData.set(CHANNEL, DroneChannel.clamp(channel));
	}

	public DroneMode getMode() {
		return DroneMode.byId(entityData.get(MODE));
	}

	private void setMode(DroneMode mode) {
		entityData.set(MODE, (byte) mode.ordinal());
	}

	public float getBattery() {
		return entityData.get(BATTERY);
	}

	private void setBattery(float battery) {
		entityData.set(BATTERY, Mth.clamp(battery, 0, 1));
	}

	@Nullable
	public WarheadType getWarhead() {
		int id = entityData.get(WARHEAD);
		WarheadType[] values = WarheadType.values();
		return id < 0 || id >= values.length ? null : values[id];
	}

	private void setWarhead(@Nullable WarheadType warhead) {
		entityData.set(WARHEAD, (byte) (warhead == null ? -1 : warhead.ordinal()));
	}

	public int getHits() {
		return entityData.get(HITS);
	}

	public BlockPos getHome() {
		return entityData.get(HOME);
	}

	public Optional<BlockPos> getTarget() {
		return entityData.get(TARGET);
	}

	public ItemStack getCargo() {
		return entityData.get(CARGO);
	}

	private void setCargo(ItemStack cargo) {
		entityData.set(CARGO, cargo.copy());
	}

	/** Height above the ground right under the drone. */
	public double altitude() {
		return getY() - groundY(getX(), getZ());
	}

	public DroneData toData() {
		return new DroneData(getChannel(), getBattery(), Optional.ofNullable(getWarhead()));
	}

	public ItemStack toItem() {
		ItemStack stack = CBItems.DRONE.asStack();
		stack.set(CBDataComponents.DRONE.get(), toData());
		return stack;
	}

	// ================================================================== commands

	/** Applies a pilot command. {@code point} is the orbit centre or strike point where the command needs one. */
	public void command(Command command, @Nullable Vec3 point) {
		DroneMode mode = getMode();
		if (mode == DroneMode.FALLING || mode == DroneMode.DESCENT)
			return;
		boolean canFly = mode.powered() || getBattery() > 0;
		switch (command) {
			case SURVEIL -> {
				if (!canFly)
					return;
				if (mode == DroneMode.LANDED)
					orbitCenter = position();
				startOrbit();
			}
			case ORBIT_HERE -> {
				if (point == null || !canFly)
					return;
				orbitCenter = point;
				startOrbit();
			}
			case STRIKE -> {
				if (point == null || !canFly)
					return;
				strikePoint = point;
				diving = false;
				entityData.set(TARGET, Optional.of(BlockPos.containing(point)));
				setMode(DroneMode.STRIKE);
			}
			case RETURN -> {
				if (mode.powered())
					setMode(DroneMode.RETURN);
			}
			case LAND -> {
				if (mode.powered())
					land(position());
			}
			case MANUAL -> {
				if (mode == DroneMode.MANUAL) {
					orbitCenter = position();
					orbitRadius = MIN_ORBIT_RADIUS;
					orbitAltitude = Mth.clamp(altitude(), MIN_ORBIT_ALTITUDE, MAX_ORBIT_ALTITUDE);
					startOrbit();
				} else if (canFly && mode != DroneMode.DELIVER) {
					strikePoint = null;
					diving = false;
					entityData.set(TARGET, Optional.empty());
					inputYaw = getYRot();
					noLinkTicks = 0;
					setMode(DroneMode.MANUAL);
				}
			}
		}
	}

	/** Battery share a delivery to {@code distance} blocks and back takes, spare included. */
	public static float deliveryCost(double distance, CBServerConfig cfg) {
		double ticks = 2 * distance / cfg.droneCruiseSpeed.get() + DROP_WAIT_TICKS + DELIVERY_SPARE_TICKS;
		return (float) (ticks / cfg.droneFlightTicks.get());
	}

	/**
	 * Sends a landed, unarmed drone to drop {@code cargo} over {@code point} and land back on {@code home}.
	 * Range and battery are the caller's to check.
	 */
	public boolean deliver(ItemStack cargo, Vec3 point, BlockPos home, @Nullable UUID sender) {
		if (getMode() != DroneMode.LANDED || getWarhead() != null || !getCargo().isEmpty() || cargo.isEmpty())
			return false;
		setCargo(cargo);
		dropPoint = point;
		dropWait = -1;
		crate = null;
		this.sender = sender;
		entityData.set(HOME, home.immutable());
		entityData.set(TARGET, Optional.empty());
		setMode(DroneMode.DELIVER);
		return true;
	}

	private void startOrbit() {
		orbitAngle = Math.atan2(getZ() - orbitCenter.z, getX() - orbitCenter.x);
		noLinkTicks = 0;
		setMode(DroneMode.SURVEIL);
	}

	/**
	 * Stick input from the pilot's camera view, each axis -1, 0 or 1, and the way the camera faces; it lapses unless
	 * repeated, and a drone in hand flight then stops and hovers.
	 */
	public void input(int forward, int strafe, int vertical, float yaw, boolean boost) {
		inputForward = Mth.clamp(forward, -1, 1);
		inputStrafe = Mth.clamp(strafe, -1, 1);
		inputVertical = Mth.clamp(vertical, -1, 1);
		inputYaw = Mth.wrapDegrees(yaw);
		inputBoost = boost;
		inputUntil = tickCount + INPUT_TIMEOUT;
	}

	/** Starts a straight landing on {@code spot}: the drone first lines up over it, then comes down. */
	private void land(Vec3 spot) {
		landSpot = spot;
		setMode(DroneMode.LAND);
	}

	// ================================================================== tick

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide) {
			clientTick();
			return;
		}
		if (!(level() instanceof ServerLevel server))
			return;
		CBServerConfig cfg = CBConfigs.server();
		DroneMode mode = getMode();
		if (mode.powered()) {
			float drain = 1f / cfg.droneFlightTicks.get() * (getWarhead() == null ? 1 : WARHEAD_DRAIN);
			setBattery(getBattery() - drain);
			if (getBattery() <= 0)
				setMode(DroneMode.DESCENT);
			else if ((mode == DroneMode.SURVEIL || mode == DroneMode.MANUAL) && tickCount % LINK_CHECK_INTERVAL == 0)
				checkLink(server, cfg);
		} else if (mode == DroneMode.LANDED && onGround()) {
			setBattery(getBattery() + chargeRate(cfg));
		}

		mode = getMode();
		double speedBefore = getDeltaMovement().length();
		Vec3 velocity = switch (mode) {
			case LANDED -> landed();
			case FALLING -> getDeltaMovement().scale(FALL_DRAG).add(0, -GRAVITY, 0);
			case SURVEIL -> orbit(cfg);
			case STRIKE -> strike(cfg);
			case RETURN -> returnHome(cfg);
			case LAND -> landing();
			case DELIVER -> deliverCargo(server, cfg);
			case MANUAL -> manual(cfg);
			case DESCENT -> descent();
		};
		setDeltaMovement(velocity);
		move(MoverType.SELF, velocity);
		if (isRemoved())
			return;
		afterMove(server, mode, speedBefore);
		if (isRemoved())
			return;
		face(getDeltaMovement());
		updateTickets(server, mode);
	}

	/** Battery share gained per tick while landed: plain trickle on the ground, faster on a turning Drone Dock. */
	private float chargeRate(CBServerConfig cfg) {
		float base = 1f / cfg.droneChargeTicks.get();
		for (BlockPos p : new BlockPos[] {blockPosition(), blockPosition().below()})
			if (level().getBlockEntity(p) instanceof DroneDockBlockEntity dock)
				return base * dock.chargeMultiplier();
		return base;
	}

	/** Lines up over the landing spot at the current height, then sinks straight onto it. */
	private Vec3 landing() {
		Vec3 spot = landSpot != null ? landSpot : position();
		boolean over = horizontalDistance(spot) < LAND_CENTRE;
		return steer(new Vec3(spot.x, over ? getY() - 2 : getY(), spot.z), LAND_SPEED, ACCEL);
	}

	/** Flat battery: the drone drifts to a stop and sinks slowly instead of dropping like a stone. */
	private Vec3 descent() {
		Vec3 v = getDeltaMovement();
		double vy = v.y > -DESCENT_SPEED ? Math.max(-DESCENT_SPEED, v.y - DESCENT_ACCEL)
			: Math.min(-DESCENT_SPEED, v.y + DESCENT_ACCEL);
		return new Vec3(v.x * 0.9, vy, v.z * 0.9);
	}

	/**
	 * Hand flight: the keys set a wanted velocity relative to where the pilot looks, and the drone eases towards it,
	 * so it drifts on a little after a turn and comes to a hover when the keys are let go.
	 */
	private Vec3 manual(CBServerConfig cfg) {
		boolean live = tickCount < inputUntil;
		double forward = live ? inputForward : 0, strafe = live ? inputStrafe : 0, vertical = live ? inputVertical : 0;
		float yaw = inputYaw * Mth.DEG_TO_RAD;
		double sin = Mth.sin(yaw), cos = Mth.cos(yaw);
		Vec3 flat = new Vec3(strafe * cos - forward * sin, 0, forward * cos + strafe * sin);
		if (flat.lengthSqr() > 1)
			flat = flat.normalize();
		double top = cfg.droneManualSpeed.get() * (live && inputBoost ? MANUAL_BOOST : 1);
		// near the ground the drone slows its sink so that touching down never counts as a crash
		double climb = cfg.droneManualSpeed.get() * MANUAL_CLIMB;
		if (vertical < 0 && altitude() < 3)
			climb = Math.min(climb, LAND_SPEED);
		Vec3 want = flat.scale(top).add(0, vertical * climb, 0);
		Vec3 v = getDeltaMovement();
		Vec3 change = want.subtract(v);
		double limit = want.lengthSqr() < v.lengthSqr() ? MANUAL_BRAKE : MANUAL_ACCEL;
		double c = change.length();
		if (c > limit)
			change = change.scale(limit / c);
		return v.add(change);
	}

	private Vec3 landed() {
		if (onGround())
			return Vec3.ZERO;
		Vec3 v = getDeltaMovement();
		return new Vec3(v.x * 0.5, Math.max(v.y - GRAVITY, -1), v.z * 0.5);
	}

	private Vec3 orbit(CBServerConfig cfg) {
		if (tickCount < inputUntil) {
			orbitRadius = Mth.clamp(orbitRadius - inputForward * INPUT_RADIUS_STEP, MIN_ORBIT_RADIUS, MAX_ORBIT_RADIUS);
			orbitAltitude = Mth.clamp(orbitAltitude + inputVertical * INPUT_ALTITUDE_STEP, MIN_ORBIT_ALTITUDE,
				MAX_ORBIT_ALTITUDE);
			if (inputStrafe != 0)
				orbitDirection = inputStrafe;
		}
		orbitAngle += orbitDirection * ORBIT_SPEED / orbitRadius;
		double x = orbitCenter.x + Math.cos(orbitAngle) * orbitRadius;
		double z = orbitCenter.z + Math.sin(orbitAngle) * orbitRadius;
		double y = Math.max(groundY(orbitCenter.x, orbitCenter.z) + orbitAltitude, groundY(x, z) + CLEARANCE);
		return steer(new Vec3(x, y, z), cfg.droneCruiseSpeed.get(), ACCEL);
	}

	private Vec3 strike(CBServerConfig cfg) {
		Vec3 target = strikePoint;
		if (target == null) {
			startOrbit();
			return getDeltaMovement();
		}
		double horizontal = Math.sqrt(Mth.square(target.x - getX()) + Mth.square(target.z - getZ()));
		if (!diving && horizontal < (getY() - target.y) * DIVE_RATIO)
			diving = true;
		if (diving)
			return steer(target, cfg.droneDiveSpeed.get(), DIVE_ACCEL);
		double ground = Math.max(groundY(getX(), getZ()), groundY(target.x, target.z));
		double cruise = Math.max(ground, target.y) + cfg.droneCruiseAltitude.get();
		return steer(new Vec3(target.x, cruise, target.z), cfg.droneCruiseSpeed.get(), ACCEL);
	}

	private Vec3 returnHome(CBServerConfig cfg) {
		Vec3 home = Vec3.atBottomCenterOf(getHome());
		if (horizontalDistance(home) < DROP_RADIUS) {
			land(home);
			return landing();
		}
		return cruiseTowards(home, Math.max(cruiseY(home, RETURN_HEIGHT), getY() - 1), cfg.droneCruiseSpeed.get());
	}

	private Vec3 deliverCargo(ServerLevel server, CBServerConfig cfg) {
		Vec3 point = dropPoint;
		if (point == null) {
			setMode(DroneMode.RETURN);
			return getDeltaMovement();
		}
		if (dropWait < 0) {
			Vec3 v = getDeltaMovement();
			if (horizontalDistance(point) < DROP_RADIUS && v.x * v.x + v.z * v.z < DROP_MAX_SPEED * DROP_MAX_SPEED)
				dropCargo(server, point);
			return cruiseTowards(point, cruiseY(point, cfg.droneCruiseAltitude.get()), cfg.droneCruiseSpeed.get());
		}
		dropWait++;
		Entity dropped = crate == null ? null : server.getEntity(crate);
		if (dropWait >= DROP_WAIT_TICKS || dropped == null || dropped.isRemoved()) {
			dropPoint = null;
			crate = null;
			dropWait = -1;
			setMode(DroneMode.RETURN);
		}
		return steer(new Vec3(point.x, getY(), point.z), LAND_SPEED, ACCEL);
	}

	private void dropCargo(ServerLevel server, Vec3 point) {
		ItemStack cargo = getCargo();
		setCargo(ItemStack.EMPTY);
		dropWait = 0;
		CargoDropEntity drop = CargoDropEntity.release(server, position().add(0, -CargoDropEntity.HANG, 0), cargo);
		crate = drop.getUUID();
		tellSender(server, "drone.cargo_dropped", Mth.floor(point.x), Mth.floor(point.z));
	}

	private void tellSender(ServerLevel server, String key, Object... args) {
		if (sender == null)
			return;
		Player player = server.getServer().getPlayerList().getPlayer(sender);
		if (player != null)
			player.displayClientMessage(CreateBallistix.lang().translate(key, args).component()
				.withStyle(ChatFormatting.GREEN), false);
	}

	/** Heads for {@code goal} at height {@code y}, but goes straight up first while well below that height. */
	private Vec3 cruiseTowards(Vec3 goal, double y, double speed) {
		if (getY() < y - CLIMB_MARGIN)
			return steer(new Vec3(getX(), y, getZ()), speed, ACCEL);
		return steer(new Vec3(goal.x, y, goal.z), speed, ACCEL);
	}

	private double horizontalDistance(Vec3 to) {
		return Math.sqrt(Mth.square(to.x - getX()) + Mth.square(to.z - getZ()));
	}

	/**
	 * Height to fly at on the way to {@code goal}: {@code clearance} over the highest ground under the drone, a little
	 * ahead of it and under the goal, as far as those columns are loaded.
	 */
	private double cruiseY(Vec3 goal, double clearance) {
		double ground = Math.max(groundY(getX(), getZ()), groundY(goal.x, goal.z));
		double dx = goal.x - getX(), dz = goal.z - getZ();
		double length = Math.sqrt(dx * dx + dz * dz);
		for (double ahead : LOOKAHEAD) {
			if (ahead >= length)
				break;
			double f = ahead / length;
			ground = Math.max(ground, groundY(getX() + dx * f, getZ() + dz * f));
		}
		return ground + clearance;
	}

	/** Velocity towards {@code goal}: slows down on approach, and changes by at most {@code accel} per tick. */
	private Vec3 steer(Vec3 goal, double maxSpeed, double accel) {
		Vec3 v = getDeltaMovement();
		Vec3 to = goal.subtract(position());
		double distance = to.length();
		Vec3 want = distance < 1e-4 ? Vec3.ZERO : to.scale(Math.min(maxSpeed, distance * APPROACH_GAIN) / distance);
		Vec3 change = want.subtract(v);
		double c = change.length();
		if (c > accel)
			change = change.scale(accel / c);
		return v.add(change);
	}

	private void afterMove(ServerLevel server, DroneMode mode, double speedBefore) {
		boolean collided = horizontalCollision || verticalCollision;
		if (mode == DroneMode.STRIKE && diving
			&& (collided || strikePoint != null && position().distanceTo(strikePoint) < HIT_RADIUS || touchingLiving())) {
			impact(server);
			return;
		}
		if (mode == DroneMode.FALLING && collided) {
			impact(server);
			return;
		}
		if ((mode == DroneMode.LAND || mode == DroneMode.DESCENT) && onGround()) {
			setMode(DroneMode.LANDED);
			setDeltaMovement(Vec3.ZERO);
			landSpot = null;
			if (mode == DroneMode.LAND)
				tellSender(server, "drone.cargo_home");
			sender = null;
			return;
		}
		if (mode == DroneMode.MANUAL && onGround() && !horizontalCollision && inputVertical < 0 && tickCount < inputUntil) {
			// the pilot held sneak all the way down: set it down gently wherever it touched
			setMode(DroneMode.LANDED);
			setDeltaMovement(Vec3.ZERO);
			return;
		}
		if (collided && speedBefore > CRASH_SPEED)
			damage(server, (float) (speedBefore * CRASH_DAMAGE_PER_SPEED));
	}

	private boolean touchingLiving() {
		return !level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.3),
			e -> e.isAlive() && !e.isSpectator()).isEmpty();
	}

	/** Sets off the warhead, or breaks apart without one. */
	private void impact(ServerLevel server) {
		if (!getCargo().isEmpty()) {
			spawnAtLocation(getCargo());
			setCargo(ItemStack.EMPTY);
		}
		WarheadType warhead = getWarhead();
		if (warhead != null) {
			BallistixExplosion.detonate(server, position(), getDeltaMovement(), warhead, this);
		} else {
			server.playSound(null, blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.NEUTRAL, 1.5f, 0.6f);
			spawnAtLocation(toItem());
		}
		discard();
	}

	private void damage(ServerLevel server, float amount) {
		health -= amount;
		entityData.set(HITS, getHits() + 1);
		if (health > 0)
			return;
		if (getMode() == DroneMode.LANDED)
			impact(server);
		else
			setMode(DroneMode.FALLING);
	}

	private void checkLink(ServerLevel server, CBServerConfig cfg) {
		double range = cfg.droneLinkRange.get();
		int channel = getChannel();
		for (Player player : server.players()) {
			if (player.isSpectator() || player.distanceToSqr(this) > range * range)
				continue;
			if (DroneTabletItem.tunedTo(player, channel)
				&& DroneLink.signal(server, player.getEyePosition(), position(), range) > 0) {
				noLinkTicks = 0;
				return;
			}
		}
		noLinkTicks += LINK_CHECK_INTERVAL;
		if (noLinkTicks >= FAILSAFE_TICKS) {
			noLinkTicks = 0;
			setMode(DroneMode.RETURN);
		}
	}

	/** Turns the body towards the direction of travel; the pitch follows the flight path (the strike camera uses it). */
	private void face(Vec3 v) {
		double horizontal = Math.sqrt(v.x * v.x + v.z * v.z);
		if (getMode() == DroneMode.MANUAL) {
			setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(inputYaw - getYRot()), -MAX_YAW_STEP * 2, MAX_YAW_STEP * 2));
		} else if (horizontal > 0.05) {
			float yaw = (float) (Mth.atan2(-v.x, v.z) * Mth.RAD_TO_DEG);
			setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - getYRot()), -MAX_YAW_STEP, MAX_YAW_STEP));
		}
		float pitch = getMode() == DroneMode.STRIKE && diving
			? (float) (-Mth.atan2(v.y, Math.max(horizontal, 1e-4)) * Mth.RAD_TO_DEG) : 0;
		setXRot(Mth.clamp(pitch, -90, 90));
	}

	private void updateTickets(ServerLevel server, DroneMode mode) {
		ChunkPos now = mode == DroneMode.LANDED ? null : chunkPosition();
		if (now == null ? ticketChunk == null : now.equals(ticketChunk))
			return;
		RocketChunkLoading.move(server, this, ticketChunk, now);
		ticketChunk = now;
	}

	/**
	 * Top of the ground at a column. A column in an unloaded chunk reads as the ground under the drone: asking the
	 * level would load (or generate) that chunk on the spot, and delivery points can be thousands of blocks away.
	 */
	private double groundY(double x, double z) {
		int bx = Mth.floor(x), bz = Mth.floor(z);
		if (!level().hasChunk(SectionPos.blockToSectionCoord(bx), SectionPos.blockToSectionCoord(bz))) {
			bx = getBlockX();
			bz = getBlockZ();
		}
		return level().getHeight(Heightmap.Types.MOTION_BLOCKING, bx, bz);
	}

	@Override
	public void remove(RemovalReason reason) {
		if (level() instanceof ServerLevel server && ticketChunk != null && reason.shouldDestroy()) {
			RocketChunkLoading.move(server, this, ticketChunk, null);
			ticketChunk = null;
		}
		super.remove(reason);
	}

	// ================================================================== interaction

	@Override
	public InteractionResult interact(Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (held.getItem() instanceof DroneTabletItem) {
			if (!level().isClientSide) {
				int channel = DroneTabletItem.getChannel(held);
				setChannel(channel);
				player.displayClientMessage(CreateBallistix.lang().translate("drone.tuned", DroneChannel.label(channel),
					DroneChannel.mhz(channel)).component().withStyle(ChatFormatting.GREEN), true);
			}
			return InteractionResult.sidedSuccess(level().isClientSide);
		}
		WarheadType warhead = held.getItem() instanceof BlockItem item && item.getBlock() instanceof WarheadBlock w
			? w.getType() : null;
		if (warhead != null) {
			if (!level().isClientSide)
				arm(player, held, warhead);
			return InteractionResult.sidedSuccess(level().isClientSide);
		}
		if (player.isShiftKeyDown() && held.isEmpty() && getMode() == DroneMode.LANDED) {
			if (!level().isClientSide) {
				player.getInventory().placeItemBackInInventory(toItem());
				if (!getCargo().isEmpty())
					player.getInventory().placeItemBackInInventory(getCargo().copy());
				discard();
			}
			return InteractionResult.sidedSuccess(level().isClientSide);
		}
		return InteractionResult.PASS;
	}

	private void arm(Player player, ItemStack held, WarheadType warhead) {
		String problem = getMode() != DroneMode.LANDED ? "drone.land_first"
			: getWarhead() != null ? "drone.already_armed"
			: !getCargo().isEmpty() ? "drone.has_cargo" : null;
		if (problem != null) {
			player.displayClientMessage(CreateBallistix.lang().translate(problem).component()
				.withStyle(ChatFormatting.RED), true);
			return;
		}
		setWarhead(warhead);
		player.displayClientMessage(CreateBallistix.lang().translate("drone.armed", held.getHoverName()).component()
			.withStyle(ChatFormatting.GOLD), true);
		held.consume(1, player);
		level().playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_IRON.value(), SoundSource.NEUTRAL, 1, 0.8f);
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		if (isInvulnerableTo(source) || isRemoved())
			return false;
		if (!(level() instanceof ServerLevel server))
			return true;
		if (source.getEntity() instanceof Player player && player.getAbilities().instabuild) {
			discard();
			return true;
		}
		damage(server, amount);
		return true;
	}

	@Override
	public boolean isPickable() {
		return !isRemoved();
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean canBeCollidedWith() {
		return false;
	}

	@Override
	public ItemStack getPickResult() {
		return CBItems.DRONE.asStack();
	}

	// ================================================================== client

	/**
	 * Smooths server updates over a couple of ticks instead of snapping to them; between updates {@link #clientTick}
	 * carries the drone on with its last known velocity, so the camera never stalls on a late packet.
	 */
	@Override
	public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
		lerpX = x;
		lerpY = y;
		lerpZ = z;
		lerpYRot = yRot;
		lerpXRot = xRot;
		lerpSteps = LERP_STEPS;
	}

	@Override
	public double lerpTargetX() {
		return lerpSteps > 0 ? lerpX : getX();
	}

	@Override
	public double lerpTargetY() {
		return lerpSteps > 0 ? lerpY : getY();
	}

	@Override
	public double lerpTargetZ() {
		return lerpSteps > 0 ? lerpZ : getZ();
	}

	@Override
	public float lerpTargetXRot() {
		return lerpSteps > 0 ? lerpXRot : getXRot();
	}

	@Override
	public float lerpTargetYRot() {
		return lerpSteps > 0 ? lerpYRot : getYRot();
	}

	private void clientTick() {
		if (lerpSteps > 0) {
			double f = 1.0 / lerpSteps;
			setPos(getX() + (lerpX - getX()) * f, getY() + (lerpY - getY()) * f, getZ() + (lerpZ - getZ()) * f);
			setYRot(getYRot() + Mth.wrapDegrees(lerpYRot - getYRot()) * (float) f);
			setXRot(getXRot() + (lerpXRot - getXRot()) * (float) f);
			lerpSteps--;
		} else if (getMode().powered() || getMode() == DroneMode.FALLING || getMode() == DroneMode.DESCENT) {
			setPos(position().add(getDeltaMovement()));
		}

		boolean spinning = getMode().powered() || getMode() == DroneMode.DESCENT;
		rotorSpeed = spinning ? Math.min(ROTOR_MAX_SPEED, rotorSpeed + ROTOR_SPIN_UP)
			: Math.max(0, rotorSpeed - ROTOR_SPIN_DOWN);
		rotorAngleO = rotorAngle;
		rotorAngle = (rotorAngle + rotorSpeed) % 360;

		if (!clientStarted) {
			clientStarted = true;
			CatnipServices.PLATFORM.executeOnClientOnly(() -> () -> CBClientHooks.droneAppeared(this));
		}
	}

	public float rotorSpeed() {
		return rotorSpeed;
	}

	@Override
	public boolean shouldRenderAtSqrDistance(double distance) {
		double d = 256;
		return distance < d * d;
	}

	// ================================================================== persistence

	@Override
	protected void addAdditionalSaveData(CompoundTag tag) {
		tag.putInt("Channel", getChannel());
		tag.putString("Mode", getMode().name());
		tag.putFloat("Battery", getBattery());
		WarheadType warhead = getWarhead();
		if (warhead != null)
			tag.putString("Warhead", warhead.getSerializedName());
		tag.putFloat("Health", health);
		tag.putLong("Home", getHome().asLong());
		tag.put("OrbitCenter", DVecs.write(DVecs.of(orbitCenter)));
		tag.putDouble("OrbitRadius", orbitRadius);
		tag.putDouble("OrbitAltitude", orbitAltitude);
		tag.putInt("OrbitDirection", orbitDirection);
		tag.putDouble("OrbitAngle", orbitAngle);
		if (strikePoint != null)
			tag.put("StrikePoint", DVecs.write(DVecs.of(strikePoint)));
		tag.putBoolean("Diving", diving);
		if (!getCargo().isEmpty())
			tag.put("Cargo", getCargo().save(registryAccess()));
		if (dropPoint != null)
			tag.put("DropPoint", DVecs.write(DVecs.of(dropPoint)));
		tag.putInt("DropWait", dropWait);
		if (crate != null)
			tag.putUUID("Crate", crate);
		if (sender != null)
			tag.putUUID("Sender", sender);
		if (landSpot != null)
			tag.put("LandSpot", DVecs.write(DVecs.of(landSpot)));
	}

	@Override
	protected void readAdditionalSaveData(CompoundTag tag) {
		setChannel(tag.getInt("Channel"));
		DroneMode mode;
		try {
			mode = DroneMode.valueOf(tag.getString("Mode"));
		} catch (IllegalArgumentException e) {
			mode = DroneMode.LANDED;
		}
		setMode(mode);
		setBattery(tag.contains("Battery") ? tag.getFloat("Battery") : 1);
		WarheadType warhead = null;
		for (WarheadType type : WarheadType.values())
			if (type.getSerializedName().equals(tag.getString("Warhead")))
				warhead = type;
		setWarhead(warhead);
		health = tag.contains("Health") ? tag.getFloat("Health") : maxHealth();
		entityData.set(HOME, BlockPos.of(tag.getLong("Home")));
		orbitCenter = tag.contains("OrbitCenter") ? DVecs.vec(DVecs.read(tag.getCompound("OrbitCenter"))) : position();
		orbitRadius = Mth.clamp(tag.getDouble("OrbitRadius"), MIN_ORBIT_RADIUS, MAX_ORBIT_RADIUS);
		orbitAltitude = Mth.clamp(tag.getDouble("OrbitAltitude"), MIN_ORBIT_ALTITUDE, MAX_ORBIT_ALTITUDE);
		orbitDirection = tag.getInt("OrbitDirection") < 0 ? -1 : 1;
		orbitAngle = tag.getDouble("OrbitAngle");
		strikePoint = tag.contains("StrikePoint") ? DVecs.vec(DVecs.read(tag.getCompound("StrikePoint"))) : null;
		entityData.set(TARGET, Optional.ofNullable(strikePoint).map(BlockPos::containing));
		diving = tag.getBoolean("Diving");
		setCargo(ItemStack.parseOptional(registryAccess(), tag.getCompound("Cargo")));
		dropPoint = tag.contains("DropPoint") ? DVecs.vec(DVecs.read(tag.getCompound("DropPoint"))) : null;
		dropWait = tag.contains("DropWait") ? tag.getInt("DropWait") : -1;
		crate = tag.hasUUID("Crate") ? tag.getUUID("Crate") : null;
		sender = tag.hasUUID("Sender") ? tag.getUUID("Sender") : null;
		landSpot = tag.contains("LandSpot") ? DVecs.vec(DVecs.read(tag.getCompound("LandSpot"))) : null;
	}
}
