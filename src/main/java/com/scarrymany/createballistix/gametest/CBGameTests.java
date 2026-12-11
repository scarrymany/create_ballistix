package com.scarrymany.createballistix.gametest;

import java.util.Optional;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.config.CBServerConfig;
import com.scarrymany.createballistix.content.defence.InterceptorEntity;
import com.scarrymany.createballistix.content.defence.InterceptorLauncherBlockEntity;
import com.scarrymany.createballistix.content.drone.DroneChannel;
import com.scarrymany.createballistix.content.drone.DroneDockBlockEntity;
import com.scarrymany.createballistix.content.drone.DroneData;
import com.scarrymany.createballistix.content.drone.DroneEntity;
import com.scarrymany.createballistix.content.drone.DroneLink;
import com.scarrymany.createballistix.content.drone.DroneMode;
import com.scarrymany.createballistix.content.explosion.BallistixExplosion;
import com.scarrymany.createballistix.content.explosion.Shrapnel;
import com.scarrymany.createballistix.content.drone.DroneJammerBlockEntity;
import com.scarrymany.createballistix.content.launch.LaunchPadBlock;
import com.scarrymany.createballistix.content.launch.LaunchSite;
import com.scarrymany.createballistix.content.launch.PadPart;
import com.scarrymany.createballistix.content.rocket.LiquidFuelTankBlockEntity;
import com.scarrymany.createballistix.content.rocket.RocketBlueprint;
import com.scarrymany.createballistix.content.rocket.RocketError;
import com.scarrymany.createballistix.content.rocket.RocketValidator;
import com.scarrymany.createballistix.content.rocket.SolidRocketMotorBlock;
import com.scarrymany.createballistix.content.rocket.SolidRocketMotorBlock.Fill;
import com.scarrymany.createballistix.content.rocket.WarheadType;
import com.scarrymany.createballistix.registry.CBBlocks;
import com.scarrymany.createballistix.registry.CBFluids;
import com.simibubi.create.content.logistics.box.PackageEntity;
import com.simibubi.create.content.logistics.box.PackageStyles;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * In-world tests, run with {@code ./gradlew runGameTestServer}. They use the 9x12x9 "platform" structure
 * (data/create_ballistix/structure/platform.nbt, written by tools/gen_ponder_schematics.py): a floor at y=0 and air
 * above. The flight model itself is covered by the plain JUnit tests under src/test.
 */
@GameTestHolder(CreateBallistix.MOD_ID)
@PrefixGameTestTemplate(false)
public class CBGameTests {
	private static final String PLATFORM = "platform";
	private static final BlockPos PAD = new BlockPos(4, 1, 4);

	private static void buildPad(GameTestHelper h) {
		for (PadPart part : PadPart.values()) {
			BlockPos offset = PAD.subtract(part.center(BlockPos.ZERO));
			h.setBlock(offset, CBBlocks.LAUNCH_PAD.getDefaultState().setValue(LaunchPadBlock.PART, part));
		}
	}

	private static BlockState motor(Fill fill) {
		return CBBlocks.SOLID_ROCKET_MOTOR.getDefaultState().setValue(SolidRocketMotorBlock.FILL, fill);
	}

	private static void stack(GameTestHelper h, BlockState... segments) {
		for (int i = 0; i < segments.length; i++)
			h.setBlock(PAD.above(1 + i), segments[i]);
	}

	private static RocketBlueprint scan(GameTestHelper h) {
		return RocketValidator.scan(h.getLevel(), h.absolutePos(PAD.above()), 24);
	}

	private static BlockState state(Block block) {
		return block.defaultBlockState();
	}

	@GameTest(template = PLATFORM)
	public static void solidRocketIsReady(GameTestHelper h) {
		buildPad(h);
		stack(h, motor(Fill.CURED), state(CBBlocks.FIN_SECTION.get()), state(CBBlocks.HE_WARHEAD.get()),
			state(CBBlocks.NOSE_CONE.get()));
		RocketBlueprint bp = scan(h);
		h.assertTrue(bp.valid(), "expected a valid rocket, got " + bp.errors);
		h.assertTrue(bp.height() == 4, "expected 4 segments, got " + bp.height());
		h.assertTrue(bp.warhead() == WarheadType.HIGH_EXPLOSIVE, "wrong warhead " + bp.warhead());
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void uncuredMotorBlocksLaunch(GameTestHelper h) {
		buildPad(h);
		stack(h, motor(Fill.UNCURED), state(CBBlocks.HE_WARHEAD.get()), state(CBBlocks.NOSE_CONE.get()));
		RocketBlueprint bp = scan(h);
		h.assertTrue(bp.errors.contains(RocketError.UNCURED_MOTOR), "expected UNCURED_MOTOR, got " + bp.errors);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void warheadBelowEngineIsRejected(GameTestHelper h) {
		buildPad(h);
		stack(h, state(CBBlocks.HE_WARHEAD.get()), motor(Fill.CURED), state(CBBlocks.NOSE_CONE.get()));
		RocketBlueprint bp = scan(h);
		h.assertFalse(bp.valid(), "a warhead at the bottom must not validate");
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void twoWarheadsAreRejected(GameTestHelper h) {
		buildPad(h);
		stack(h, motor(Fill.CURED), state(CBBlocks.HE_WARHEAD.get()), state(CBBlocks.CLUSTER_WARHEAD.get()));
		RocketBlueprint bp = scan(h);
		h.assertTrue(bp.errors.contains(RocketError.MULTIPLE_WARHEADS), "expected MULTIPLE_WARHEADS, got " + bp.errors);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void liquidRocketNeedsFuel(GameTestHelper h) {
		buildPad(h);
		stack(h, state(CBBlocks.LIQUID_ROCKET_ENGINE.get()), state(CBBlocks.LIQUID_FUEL_TANK.get()),
			state(CBBlocks.LIQUID_FUEL_TANK.get()), state(CBBlocks.FIN_SECTION.get()), state(CBBlocks.HE_WARHEAD.get()));
		RocketBlueprint empty = scan(h);
		h.assertTrue(empty.errors.contains(RocketError.NO_FUEL), "expected NO_FUEL, got " + empty.errors);

		for (int y = 2; y <= 3; y++)
			if (h.getBlockEntity(PAD.above(y)) instanceof LiquidFuelTankBlockEntity tank)
				tank.setFuel(new FluidStack((Fluid) CBFluids.ROCKET_FUEL.getSource(), 4000));
		RocketBlueprint fuelled = scan(h);
		h.assertTrue(fuelled.totalFuel() == 8000, "expected 8000 mB, got " + fuelled.totalFuel());
		h.assertFalse(fuelled.errors.contains(RocketError.NO_FUEL), "still NO_FUEL after fuelling");
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void controllerFindsTheNearestPad(GameTestHelper h) {
		buildPad(h);
		BlockPos controller = new BlockPos(8, 1, 8);
		h.setBlock(controller, CBBlocks.LAUNCH_CONTROLLER.getDefaultState());
		BlockPos found = LaunchSite.findPad(h.getLevel(), h.absolutePos(controller));
		h.assertTrue(h.absolutePos(PAD).equals(found), "expected pad at " + h.absolutePos(PAD) + ", found " + found);
		h.succeed();
	}

	@GameTest(template = PLATFORM, timeoutTicks = 200)
	public static void blastBreaksStoneButNotProtectedBlocks(GameTestHelper h) {
		BlockPos stone = new BlockPos(4, 1, 4);
		BlockPos bedrockLike = new BlockPos(4, 1, 6);
		h.setBlock(stone, Blocks.STONE);
		h.setBlock(bedrockLike, Blocks.REINFORCED_DEEPSLATE);
		Vec3 at = Vec3.atCenterOf(h.absolutePos(stone)).add(0, 1, 0);
		BallistixExplosion.explode(h.getLevel(), at, 3, BallistixExplosion.Mode.BLAST, null, WarheadType.HIGH_EXPLOSIVE);
		h.succeedWhen(() -> {
			h.assertBlockNotPresent(Blocks.STONE, stone);
			h.assertBlockPresent(Blocks.REINFORCED_DEEPSLATE, bedrockLike);
		});
	}

	private static final double LINK_RANGE = 192;

	private static Vec3 at(GameTestHelper h, double x, double y, double z) {
		return h.absoluteVec(new Vec3(x, y, z));
	}

	@GameTest(template = PLATFORM)
	public static void wallsWeakenTheDroneLink(GameTestHelper h) {
		Vec3 pilot = at(h, 1.5, 2.5, 4.5);
		Vec3 drone = at(h, 7.5, 2.5, 4.5);
		float clear = DroneLink.signal(h.getLevel(), pilot, drone, LINK_RANGE);
		h.setBlock(new BlockPos(4, 2, 4), Blocks.STONE);
		h.setBlock(new BlockPos(5, 2, 4), Blocks.STONE);
		float walled = DroneLink.signal(h.getLevel(), pilot, drone, LINK_RANGE);
		h.assertTrue(clear > 0.99f, "an open 6-block link should be near perfect, got " + clear);
		h.assertTrue(walled < clear * 0.7f, "two stone blocks should cut the signal, got " + walled + " of " + clear);
		h.assertTrue(DroneLink.signal(h.getLevel(), pilot, drone, 5) == 0, "out of range must be no signal");
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void flyingDroneJamsOverlappingChannels(GameTestHelper h) {
		int r7 = DroneChannel.index(4, 6);
		int f8 = DroneChannel.index(3, 7);
		int e1 = DroneChannel.index(2, 0);
		DroneEntity drone = DroneEntity.place(h.getLevel(), at(h, 4.5, 1, 4.5), 0,
			new DroneData(r7, 1, Optional.empty()));
		Vec3 receiver = at(h, 1.5, 1.5, 1.5);

		h.assertTrue(DroneLink.interference(h.getLevel(), receiver, f8, null, LINK_RANGE) == 0,
			"a landed drone must not transmit");
		drone.command(DroneEntity.Command.SURVEIL, null);
		float sameFrequency = DroneLink.interference(h.getLevel(), receiver, f8, null, LINK_RANGE);
		float farChannel = DroneLink.interference(h.getLevel(), receiver, e1, null, LINK_RANGE);
		float self = DroneLink.interference(h.getLevel(), receiver, r7, drone, LINK_RANGE);
		drone.discard();

		h.assertTrue(DroneChannel.mhz(r7) == DroneChannel.mhz(f8), "R7 and F8 share 5880 MHz");
		h.assertTrue(sameFrequency > 0.9f, "R7 should drown F8 nearby, got " + sameFrequency);
		h.assertTrue(farChannel == 0, "E1 is 175 MHz away and must stay clean, got " + farChannel);
		h.assertTrue(self == 0, "a drone must not jam its own pilot");
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void flatDroneCannotTakeOff(GameTestHelper h) {
		DroneEntity flat = DroneEntity.place(h.getLevel(), at(h, 2.5, 1, 2.5), 0,
			new DroneData(DroneChannel.DEFAULT, 0, Optional.empty()));
		flat.command(DroneEntity.Command.SURVEIL, null);
		flat.command(DroneEntity.Command.STRIKE, at(h, 6.5, 1, 6.5));
		DroneMode flatMode = flat.getMode();

		DroneEntity charged = DroneEntity.place(h.getLevel(), at(h, 6.5, 1, 6.5), 0,
			new DroneData(DroneChannel.DEFAULT, 1, Optional.of(WarheadType.HIGH_EXPLOSIVE)));
		charged.command(DroneEntity.Command.STRIKE, null);
		DroneMode noPointMode = charged.getMode();
		DroneData kept = charged.toData();
		flat.discard();
		charged.discard();

		h.assertTrue(flatMode == DroneMode.LANDED, "an empty battery must keep the drone down, got " + flatMode);
		h.assertTrue(noPointMode == DroneMode.LANDED, "a strike without a point must be ignored, got " + noPointMode);
		h.assertTrue(kept.warhead().equals(Optional.of(WarheadType.HIGH_EXPLOSIVE)), "warhead lost: " + kept);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void dockChecksBeforeSending(GameTestHelper h) {
		CBServerConfig cfg = CBConfigs.server();
		DroneEntity drone = DroneEntity.place(h.getLevel(), at(h, 4.5, 1, 4.5), 0,
			new DroneData(DroneChannel.DEFAULT, 1, Optional.empty()));
		ItemStack box = PackageStyles.getDefaultBox();
		double tooFar = cfg.droneCargoRange.get() + 1;

		String noBox = DroneDockBlockEntity.problem(drone, ItemStack.EMPTY, 100, cfg);
		String noDrone = DroneDockBlockEntity.problem(null, box, 100, cfg);
		String noTarget = DroneDockBlockEntity.problem(drone, box, -1, cfg);
		String far = DroneDockBlockEntity.problem(drone, box, tooFar, cfg);
		String ok = DroneDockBlockEntity.problem(drone, box, 100, cfg);
		drone.discard();

		h.assertTrue("no_package".equals(noBox), "expected no_package, got " + noBox);
		h.assertTrue("no_drone".equals(noDrone), "expected no_drone, got " + noDrone);
		h.assertTrue("no_target".equals(noTarget), "expected no_target, got " + noTarget);
		h.assertTrue("too_far".equals(far), "expected too_far, got " + far);
		h.assertTrue(ok == null, "a charged drone with a box 100 blocks out should go, got " + ok);
		h.assertTrue(DroneEntity.deliveryCost(2000, cfg) < 1, "a full battery must cover a 2000 block delivery");
		h.succeed();
	}

	/** The test area has barrier walls, so the drop point is on the same platform; the sky is opened for the climb. */
	@GameTest(template = PLATFORM, timeoutTicks = 2000, skyAccess = true)
	public static void droneDeliversAndComesBack(GameTestHelper h) {
		BlockPos dock = new BlockPos(1, 1, 1);
		h.setBlock(dock, CBBlocks.DRONE_DOCK.getDefaultState());
		BlockPos home = h.absolutePos(dock).above();
		DroneEntity drone = DroneEntity.place(h.getLevel(), Vec3.atBottomCenterOf(home), 0,
			new DroneData(DroneChannel.DEFAULT, 1, Optional.empty()));
		Vec3 drop = at(h, 7.5, 1, 7.5);
		h.assertTrue(drone.deliver(PackageStyles.getDefaultBox(), drop, home, null), "a landed drone must take off");
		h.assertTrue(drone.getMode() == DroneMode.DELIVER, "expected DELIVER, got " + drone.getMode());

		AABB dropZone = new AABB(drop, drop).inflate(2, 64, 2);
		h.succeedWhen(() -> {
			h.assertFalse(h.getLevel().getEntitiesOfClass(PackageEntity.class, dropZone).isEmpty(),
				"no package at the drop point; drone " + drone.getMode() + " at " + drone.position());
			h.assertTrue(drone.getMode() == DroneMode.LANDED, "drone still " + drone.getMode());
			double off = Math.hypot(drone.getX() - (home.getX() + 0.5), drone.getZ() - (home.getZ() + 0.5));
			h.assertTrue(off < 0.4, "drone landed " + off + " blocks off the middle of its dock");
			h.assertTrue(drone.getY() > home.getY() - 0.5, "drone landed beside its dock, at y " + drone.getY());
			h.assertTrue(drone.getCargo().isEmpty(), "drone came back with its cargo");
		});
	}

	/** Hand flight: the keys move the drone the way the camera faces, and it comes to a stop when they are let go. */
	@GameTest(template = PLATFORM, timeoutTicks = 200, skyAccess = true)
	public static void manualFlightFollowsKeysAndHovers(GameTestHelper h) {
		DroneEntity drone = DroneEntity.place(h.getLevel(), at(h, 4.5, 1, 1.5), 0,
			new DroneData(DroneChannel.DEFAULT, 1, Optional.empty()));
		drone.command(DroneEntity.Command.MANUAL, null);
		h.assertTrue(drone.getMode() == DroneMode.MANUAL, "expected MANUAL, got " + drone.getMode());
		double startZ = drone.getZ();
		// climb for a second, then fly forward facing south (yaw 0) for two seconds, then let go
		h.onEachTick(() -> {
			long t = h.getTick();
			if (t < 20)
				drone.input(0, 0, 1, 0, false);
			else if (t < 60)
				drone.input(1, 0, 0, 0, false);
		});
		h.runAtTickTime(90, () -> {
			h.assertTrue(drone.getMode() == DroneMode.MANUAL, "drone left hand flight: " + drone.getMode());
			h.assertTrue(drone.getZ() > startZ + 3, "drone did not fly forward: moved " + (drone.getZ() - startZ));
			h.assertTrue(drone.altitude() > 2, "drone did not climb, altitude " + drone.altitude());
			double speed = drone.getDeltaMovement().length();
			h.assertTrue(speed < 0.02, "drone should hover once the keys are let go, speed " + speed);
			drone.discard();
			h.succeed();
		});
	}

	/** An empty battery no longer drops the drone like a stone: it sinks slowly and sets down in one piece. */
	@GameTest(template = PLATFORM, timeoutTicks = 500, skyAccess = true)
	public static void flatBatterySinksAndLands(GameTestHelper h) {
		DroneEntity drone = DroneEntity.place(h.getLevel(), at(h, 4.5, 1, 4.5), 0,
			new DroneData(DroneChannel.DEFAULT, 0.003f, Optional.empty()));
		drone.command(DroneEntity.Command.MANUAL, null);
		boolean[] sank = {false};
		h.onEachTick(() -> {
			if (drone.getMode() == DroneMode.MANUAL)
				drone.input(0, 0, 1, 0, false);
			if (drone.getMode() == DroneMode.DESCENT)
				sank[0] = true;
		});
		h.succeedWhen(() -> {
			h.assertTrue(sank[0], "the drone never went into the slow descent; mode " + drone.getMode());
			h.assertTrue(drone.isAlive(), "the drone broke on landing");
			h.assertTrue(drone.getMode() == DroneMode.LANDED, "drone still " + drone.getMode());
		});
	}

	@GameTest(template = PLATFORM)
	public static void dockChargesFasterWithRpm(GameTestHelper h) {
		float idle = DroneDockBlockEntity.chargeMultiplier(0, false);
		float slow = DroneDockBlockEntity.chargeMultiplier(32, false);
		float fast = DroneDockBlockEntity.chargeMultiplier(-128, false);
		float jammed = DroneDockBlockEntity.chargeMultiplier(256, true);
		float max = DroneDockBlockEntity.chargeMultiplier(100000, false);
		h.assertTrue(idle == 1, "a still dock charges at the plain rate, got " + idle);
		h.assertTrue(slow == 2, "32 RPM should double the rate, got " + slow);
		h.assertTrue(fast == 5, "the direction of the shaft must not matter, got " + fast);
		h.assertTrue(jammed == 1, "an overstressed dock gives no boost, got " + jammed);
		h.assertTrue(max == DroneDockBlockEntity.MAX_MULTIPLIER, "the boost must be capped, got " + max);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void decoyDispenserFitsUnderTheWarhead(GameTestHelper h) {
		buildPad(h);
		stack(h, motor(Fill.CURED), state(CBBlocks.FIN_SECTION.get()), state(CBBlocks.DECOY_DISPENSER.get()),
			state(CBBlocks.HE_WARHEAD.get()), state(CBBlocks.NOSE_CONE.get()));
		RocketBlueprint bp = scan(h);
		h.assertTrue(bp.valid(), "a decoy dispenser between the fins and the warhead must validate, got " + bp.errors);
		h.assertTrue(bp.height() == 5, "expected 5 segments, got " + bp.height());
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void interceptorLeadsAMovingTarget(GameTestHelper h) {
		// target 100 blocks east flying north at 1 b/t, interceptor at 2 b/t: meets it where both arrive together
		Vec3 rel = new Vec3(100, 0, 0), vel = new Vec3(0, 0, -1);
		Vec3 aim = InterceptorEntity.lead(rel, vel, 2);
		double t = aim.length() / 2;
		Vec3 target = rel.add(vel.scale(t));
		h.assertTrue(aim.subtract(target).length() < 1e-6, "the aim point must be where the target will be, got " + aim);
		h.assertTrue(aim.z < 0, "the aim must lead toward the target's heading, got " + aim);
		// a target faster than the interceptor and flying away cannot be caught: aim straight at it
		Vec3 away = InterceptorEntity.lead(rel, new Vec3(5, 0, 0), 2);
		h.assertTrue(away.equals(rel), "an uncatchable target is aimed at directly, got " + away);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void interceptorTurnsNoFasterThanAllowed(GameTestHelper h) {
		Vec3 dir = new Vec3(0, 0, 1), want = new Vec3(1, 0, 0);
		double max = Math.toRadians(10);
		Vec3 next = InterceptorEntity.turn(dir, want, max);
		double turned = Math.acos(Math.min(1, next.dot(dir)));
		h.assertTrue(Math.abs(turned - max) < 1e-6, "expected a 10 degree turn, got " + Math.toDegrees(turned));
		h.assertTrue(next.x > 0, "the turn must go toward the wanted direction, got " + next);
		Vec3 close = InterceptorEntity.turn(dir, new Vec3(0.01, 0, 1), max);
		h.assertTrue(close.subtract(new Vec3(0.01, 0, 1).normalize()).length() < 1e-9, "a small turn is taken whole");
		Vec3 back = InterceptorEntity.turn(dir, new Vec3(0, 0, -1), max);
		h.assertTrue(Math.abs(back.length() - 1) < 1e-9 && back.z < 1, "a full reversal still turns, got " + back);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void jammerRangeGrowsWithSpeed(GameTestHelper h) {
		h.assertTrue(DroneJammerBlockEntity.range(16, 32, 64) == 0, "below the slowest speed it jams nothing");
		h.assertTrue(DroneJammerBlockEntity.range(32, 32, 64) == 16, "at the slowest speed it covers a quarter");
		h.assertTrue(DroneJammerBlockEntity.range(256, 32, 64) == 64, "at full speed it covers the whole radius");
		h.assertTrue(DroneJammerBlockEntity.range(-256, 32, 64) == 64, "the direction of rotation does not matter");
		double mid = DroneJammerBlockEntity.range(144, 32, 64);
		h.assertTrue(mid > 16 && mid < 64, "in between it grows, got " + mid);
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void shrapnelDependsOnTheWarhead(GameTestHelper h) {
		int he = Shrapnel.fragments(WarheadType.HIGH_EXPLOSIVE), cluster = Shrapnel.fragments(WarheadType.CLUSTER);
		h.assertTrue(he > cluster && cluster > 0, "HE should throw the most fragments, got HE " + he + ", cluster " + cluster);
		h.assertTrue(Shrapnel.fragments(WarheadType.INCENDIARY) == 0, "an incendiary warhead throws no shrapnel");
		h.assertTrue(Shrapnel.fragments(WarheadType.MINING_CHARGE) == 0, "a mining charge throws no shrapnel");
		h.assertTrue(Shrapnel.fragments(null) > 0, "a cluster bomblet throws a few fragments");
		h.assertTrue(Shrapnel.reach(0.5f) == 8 && Shrapnel.reach(100) == 40 && Shrapnel.reach(4) == 20,
			"reach is five times the radius, from 8 to 40 blocks");
		h.succeed();
	}

	@GameTest(template = PLATFORM)
	public static void launcherYawFollowsMinecraftFacing(GameTestHelper h) {
		Vec3 south = InterceptorLauncherBlockEntity.direction(0, 0);
		Vec3 east = InterceptorLauncherBlockEntity.direction(90, 0);
		Vec3 up = InterceptorLauncherBlockEntity.direction(37, 90);
		h.assertTrue(south.subtract(0, 0, 1).length() < 1e-6, "yaw 0 must point south, got " + south);
		h.assertTrue(east.subtract(1, 0, 0).length() < 1e-6, "yaw 90 must point east, got " + east);
		h.assertTrue(up.subtract(0, 1, 0).length() < 1e-6, "pitch 90 must point up, got " + up);
		h.succeed();
	}
}
