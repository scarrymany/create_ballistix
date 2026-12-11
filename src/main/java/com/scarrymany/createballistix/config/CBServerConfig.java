package com.scarrymany.createballistix.config;

import java.util.List;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.ConfigValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

/**
 * Server-side balance. Every value has a comment so the file explains itself; defaults follow the spec.
 */
public class CBServerConfig {
	// --- stress (SU per RPM) ---
	public final DoubleValue casterStress, latheStress, siloHatchStress, radarStress, dockStress;
	// --- machines ---
	public final IntValue casterFillMb, casterTicks;
	public final IntValue curingTicksHeated, curingTicksSuperheated;
	public final IntValue latheMinRpm, latheBaseTicks, radarMinRpm, radarMaxRange;
	public final IntValue umbilicalRate, clampHoldTicks, countdownDefault, designatorRange;
	// --- rocket ---
	public final IntValue maxActiveRockets, maxHeight, minHeight, maxStages, maxRange;
	public final DoubleValue minTwr, gravity, maxSpeed, seaLevelDensity, spaceAltitude;
	public final IntValue substeps, chunkTicketRadius, railStraightBlocks, tumbleAfterBlocks;
	public final DoubleValue unguidedSpread, guidedCep, maxTurnDegPerTick;
	public final DoubleValue liquidEngineThrust, solidMotorThrust;
	public final IntValue liquidEngineBurnMbPerTick, solidMotorBurnTicks, fuelTankCapacity;
	// --- drone ---
	public final IntValue droneLinkRange, droneFlightTicks, droneChargeTicks, droneCruiseAltitude, droneCargoRange;
	public final DoubleValue droneCruiseSpeed, droneDiveSpeed, droneHealth, droneManualSpeed;

	public final IntValue defenceLinkRange, defenceZoneDefault, launcherMinRpm, launcherReach, interceptorLifetime;
	public final IntValue lateInterceptAltitude;
	public final DoubleValue interceptorSpeed, interceptorTurnDeg, interceptorFuse, decoyChance, lateDetonationChance;
	public final DoubleValue launcherStress, jammerStress;
	public final IntValue jammerMinRpm, jammerMaxRange;
	// --- explosions ---
	public final IntValue explosionRays, blockBudgetPerTick, maxFallingDebris;
	public final DoubleValue fallingDebrisChance, shockwaveSpeed, coverFactor, glassBreakFactor, shrapnelScale;
	public final BooleanValue explosionsBreakBlocks;
	public final ConfigValue<List<? extends String>> protectedBlocks;
	public final ConfigValue<List<? extends String>> protectedDimensions;

	public CBServerConfig(ModConfigSpec.Builder b) {
		b.comment("Stress impact in SU per RPM, registered through Create's BlockStressValues").push("stress");
		casterStress = b.defineInRange("propellantCaster", 4.0, 0, 1024);
		latheStress = b.defineInRange("nozzleLathe", 8.0, 0, 1024);
		siloHatchStress = b.comment("Applied only while the doors move").defineInRange("siloHatch", 16.0, 0, 1024);
		radarStress = b.defineInRange("radarDish", 2.0, 0, 1024);
		dockStress = b.comment("Drawn by a Drone Dock; its shaft speeds up charging")
			.defineInRange("droneDock", 4.0, 0, 1024);
		launcherStress = b.comment("Drawn by an Interceptor Launcher, whose shaft turns the turret")
			.defineInRange("interceptorLauncher", 6.0, 0, 1024);
		jammerStress = b.comment("Drawn by a Drone Jammer, whose shaft drives its generator")
			.defineInRange("droneJammer", 8.0, 0, 1024);
		b.pop();

		b.push("machines");
		casterFillMb = b.comment("Propellant slurry poured into one empty motor casing (mB)")
			.defineInRange("casterFillMb", 1000, 1, 16000);
		casterTicks = b.comment("Ticks a cast takes at 64 RPM; scales with speed")
			.defineInRange("casterTicks", 60, 1, 1200);
		curingTicksHeated = b.defineInRange("curingTicksHeated", 1200, 1, 72000);
		curingTicksSuperheated = b.defineInRange("curingTicksSuperheated", 400, 1, 72000);
		latheMinRpm = b.defineInRange("latheMinRpm", 64, 1, 256);
		latheBaseTicks = b.comment("Ticks one lathing operation takes at the minimum RPM")
			.defineInRange("latheBaseTicks", 200, 1, 6000);
		radarMinRpm = b.defineInRange("radarMinRpm", 32, 1, 256);
		radarMaxRange = b.defineInRange("radarMaxRange", 512, 16, 4096);
		umbilicalRate = b.comment("mB per tick the umbilical mast pumps into a docked rocket")
			.defineInRange("umbilicalRate", 250, 1, 100000);
		clampHoldTicks = b.defineInRange("clampHoldTicks", 30, 0, 400);
		countdownDefault = b.comment("Default countdown in seconds").defineInRange("countdownDefault", 10, 0, 60);
		designatorRange = b.defineInRange("designatorRange", 512, 16, 2048);
		b.pop();

		b.push("rocket");
		maxActiveRockets = b.defineInRange("maxActiveRockets", 8, 1, 64);
		minHeight = b.defineInRange("minHeight", 3, 2, 64);
		maxHeight = b.defineInRange("maxHeight", 24, 3, 128);
		maxStages = b.defineInRange("maxStages", 3, 1, 8);
		maxRange = b.comment("Maximum horizontal distance to a target, in blocks").defineInRange("maxRange", 4000, 64, 30000);
		minTwr = b.comment("Thrust-to-weight ratio needed to leave the pad").defineInRange("minTwr", 1.15, 1.0, 10.0);
		gravity = b.comment("Blocks per tick squared").defineInRange("gravity", 0.08, 0.0, 1.0);
		maxSpeed = b.comment("Blocks per tick").defineInRange("maxSpeed", 12.0, 1.0, 32.0);
		seaLevelDensity = b.comment("Air density at Y=63; density falls linearly to 0 at spaceAltitude")
			.defineInRange("seaLevelDensity", 1.0, 0.0, 10.0);
		spaceAltitude = b.defineInRange("spaceAltitude", 320.0, 64.0, 4096.0);
		substeps = b.defineInRange("substeps", 4, 1, 16);
		chunkTicketRadius = b.comment("Radius of the square of chunks kept loaded around a flying rocket (1 = 3x3)")
			.defineInRange("chunkTicketRadius", 1, 0, 4);
		railStraightBlocks = b.comment("Blocks of straight climb per launch rail block")
			.defineInRange("railStraightBlocks", 2, 0, 16);
		tumbleAfterBlocks = b.comment("A rocket without fins starts to tumble after this many blocks")
			.defineInRange("tumbleAfterBlocks", 40, 1, 1000);
		unguidedSpread = b.comment("Unguided impact spread as a fraction of range").defineInRange("unguidedSpread", 0.08, 0, 1);
		guidedCep = b.comment("Guided impact spread in blocks").defineInRange("guidedCep", 1.5, 0, 64);
		maxTurnDegPerTick = b.defineInRange("maxTurnDegPerTick", 4.0, 0.1, 45.0);
		liquidEngineThrust = b.defineInRange("liquidEngineThrust", 110.0, 1, 10000);
		solidMotorThrust = b.defineInRange("solidMotorThrust", 160.0, 1, 10000);
		liquidEngineBurnMbPerTick = b.defineInRange("liquidEngineBurnMbPerTick", 20, 1, 1000);
		solidMotorBurnTicks = b.defineInRange("solidMotorBurnTicks", 70, 1, 2000);
		fuelTankCapacity = b.defineInRange("fuelTankCapacity", 4000, 1000, 64000);
		b.pop();

		b.push("drone");
		droneLinkRange = b.comment("Distance in blocks at which the tablet loses the video link; the picture also "
			+ "needs the drone within the pilot's view distance").defineInRange("linkRange", 192, 16, 1024);
		droneFlightTicks = b.comment("Ticks of flight on a full battery").defineInRange("flightTicks", 12000, 200, 144000);
		droneChargeTicks = b.comment("Ticks a landed drone takes to charge from empty to full")
			.defineInRange("chargeTicks", 2400, 20, 72000);
		droneCruiseAltitude = b.comment("Height above the ground a striking drone cruises at before its dive")
			.defineInRange("cruiseAltitude", 24, 4, 128);
		droneCruiseSpeed = b.comment("Blocks per tick").defineInRange("cruiseSpeed", 0.8, 0.1, 4.0);
		droneDiveSpeed = b.comment("Blocks per tick in the final dive").defineInRange("diveSpeed", 1.6, 0.1, 6.0);
		droneHealth = b.defineInRange("health", 6.0, 1.0, 200.0);
		droneCargoRange = b.comment("Farthest a Drone Dock sends a package, in blocks; the battery must also last the "
			+ "round trip").defineInRange("cargoRange", 3000, 16, 10000);
		droneManualSpeed = b.comment("Top speed in hand flight, blocks per tick; sprint gives 60% more")
			.defineInRange("manualSpeed", 0.6, 0.1, 4.0);
		b.pop();

		b.push("airDefence");
		defenceLinkRange = b.comment("Radius around an Air Defence Console in which it finds radar dishes and launchers")
			.defineInRange("linkRange", 16, 2, 64);
		defenceZoneDefault = b.comment("Radius of the protected zone a new console starts with, in blocks")
			.defineInRange("zoneRadius", 96, 8, 1024);
		launcherMinRpm = b.comment("Slowest shaft that still turns a launcher's turret")
			.defineInRange("launcherMinRpm", 16, 1, 256);
		jammerMinRpm = b.comment("Slowest shaft that still drives a Drone Jammer")
			.defineInRange("jammerMinRpm", 32, 1, 256);
		jammerMaxRange = b.comment("Radius a Drone Jammer covers at full speed (256 RPM), in blocks; it covers a "
			+ "quarter of that at its slowest").defineInRange("jammerMaxRange", 64, 4, 512);
		launcherReach = b.comment("Farthest a launcher fires at a target, in blocks")
			.defineInRange("launcherReach", 224, 16, 1024);
		interceptorSpeed = b.comment("Top speed of an interceptor, blocks per tick")
			.defineInRange("interceptorSpeed", 3.5, 0.5, 12.0);
		interceptorTurnDeg = b.comment("How far an interceptor can turn in one tick, in degrees")
			.defineInRange("interceptorTurn", 9.0, 0.5, 45.0);
		interceptorFuse = b.comment("Proximity fuse radius in blocks").defineInRange("interceptorFuse", 4.0, 0.5, 16.0);
		interceptorLifetime = b.comment("Ticks before an interceptor that missed bursts harmlessly")
			.defineInRange("interceptorLifetime", 140, 20, 1200);
		decoyChance = b.comment("Chance that an interceptor chasing a rocket turns to a decoy flare it sees")
			.defineInRange("decoyChance", 0.5, 0, 1);
		lateInterceptAltitude = b.comment("A warhead stopped lower than this above the ground can still go off when "
			+ "it lands").defineInRange("lateInterceptAltitude", 32, 0, 256);
		lateDetonationChance = b.comment("Chance that such a late-stopped warhead goes off on the ground")
			.defineInRange("lateDetonationChance", 0.7, 0, 1);
		b.pop();

		b.push("explosions");
		explosionsBreakBlocks = b.comment("Server-wide switch; the game rule ballistixBlockDamage also applies")
			.define("breakBlocks", true);
		explosionRays = b.defineInRange("rays", 1400, 64, 8192);
		blockBudgetPerTick = b.comment("Most blocks removed per tick across all explosions")
			.defineInRange("blockBudgetPerTick", 4096, 64, 65536);
		fallingDebrisChance = b.defineInRange("fallingDebrisChance", 0.08, 0, 1);
		maxFallingDebris = b.defineInRange("maxFallingDebris", 64, 0, 512);
		shockwaveSpeed = b.comment("Blocks per tick (~ speed of sound in game units)")
			.defineInRange("shockwaveSpeed", 17.0, 1, 100);
		coverFactor = b.comment("Damage multiplier for entities behind solid cover").defineInRange("coverFactor", 0.3, 0, 1);
		glassBreakFactor = b.comment("Glass and leaves break out to this multiple of the crater radius")
			.defineInRange("glassBreakFactor", 2.5, 1, 10);
		shrapnelScale = b.comment("Multiplies the number of casing fragments a warhead throws; 0 turns fragments off")
			.defineInRange("shrapnelScale", 1.0, 0, 4);
		protectedBlocks = b.comment("Block ids or #tags never destroyed by Ballistix explosions")
			.defineListAllowEmpty("protectedBlocks", List.of("#minecraft:wither_immune", "minecraft:reinforced_deepslate"),
				() -> "", o -> o instanceof String);
		protectedDimensions = b.comment("Dimensions where Ballistix explosions never break blocks")
			.defineListAllowEmpty("protectedDimensions", List.of(), () -> "", o -> o instanceof String);
		b.pop();
	}

	/** Flight model tunables from this config; everything not exposed keeps its default. */
	public com.scarrymany.createballistix.physics.FlightConstants flightConstants() {
		var d = com.scarrymany.createballistix.physics.FlightConstants.defaults();
		double g = gravity.get();
		return new com.scarrymany.createballistix.physics.FlightConstants(g, d.thrustAccel(), d.dragK(),
			seaLevelDensity.get(), d.scaleHeight(), d.seaLevel(), spaceAltitude.get(), d.waterDensity(), maxSpeed.get(),
			substeps.get(), liquidEngineThrust.get(), liquidEngineBurnMbPerTick.get(), solidMotorThrust.get(),
			solidMotorBurnTicks.get(), d.solidPropellantMass(), d.fuelMassPerMb(), d.baseCd(), d.noseCdFactor(),
			d.finCdAdd(), d.tumbleCdFactor(), Math.toRadians(maxTurnDegPerTick.get()), d.pitchKickRadPerTick());
	}
}
