package com.scarrymany.createballistix.compat.ponder;

import com.scarrymany.createballistix.content.defence.AirDefenceConsoleBlockEntity;
import com.scarrymany.createballistix.content.defence.AirDefenceConsoleBlockEntity.Kind;
import com.scarrymany.createballistix.content.defence.AirDefenceConsoleBlockEntity.Track;
import com.scarrymany.createballistix.content.defence.InterceptorLauncherBlockEntity;
import com.scarrymany.createballistix.content.launch.LaunchControllerBlock;
import com.scarrymany.createballistix.content.launch.WarningSirenBlock;
import com.scarrymany.createballistix.registry.CBBlocks;
import com.scarrymany.createballistix.registry.CBItems;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;

import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Ponder storyboards. Every {@code title(...)} and {@code text(...)} literal here is extracted by tools/gen_resources.py
 * into the lang files, in order; keep each literal on one line.
 */
public class CBPonderScenes {

	// schematic: 5x5 plate; depot (2,1,2); caster (2,2,2) along X; shaft (3,2,2); creative motor (4,2,2)
	public static void caster(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("propellant_caster", "Casting Solid Rocket Motors");
		scene.configureBasePlate(0, 0, 5);
		scene.showBasePlate();
		BlockPos depot = util.grid().at(2, 1, 2);
		BlockPos caster = util.grid().at(2, 2, 2);
		scene.idle(5);
		scene.world().showSection(util.select().position(depot), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().position(caster), Direction.DOWN);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame()
			.text("The Propellant Caster pours slurry into motor casings below it, like a Spout")
			.pointAt(util.vector().blockSurface(caster, Direction.WEST)).placeNearTarget();
		scene.idle(80);
		scene.world().showSection(util.select().fromTo(3, 2, 2, 4, 2, 2), Direction.WEST);
		scene.world().setKineticSpeed(util.select().fromTo(2, 2, 2, 4, 2, 2), 32);
		scene.idle(10);
		scene.overlay().showText(60).attachKeyFrame().colored(PonderPalette.GREEN)
			.text("It needs Rotational Force to lower its nozzle")
			.pointAt(util.vector().topOf(3, 2, 2)).placeNearTarget();
		scene.idle(70);
		scene.overlay().showText(70).attachKeyFrame()
			.text("Fill it with Propellant Slurry through pipes from any side")
			.pointAt(util.vector().blockSurface(caster, Direction.NORTH)).placeNearTarget();
		scene.idle(80);
		ItemStack empty = CBBlocks.SOLID_ROCKET_MOTOR.asStack();
		scene.overlay().showControls(util.vector().topOf(depot), Pointing.DOWN, 40).withItem(empty);
		scene.world().createItemOnBeltLike(depot, Direction.UP, empty);
		scene.idle(20);
		scene.overlay().showText(70).attachKeyFrame()
			.text("Empty Solid Rocket Motors placed on a Depot or Belt are filled with 1000 mB of slurry")
			.pointAt(util.vector().topOf(depot)).placeNearTarget();
		scene.idle(80);
		scene.world().removeItemsFromBelt(depot);
		scene.world().createItemOnBeltLike(depot, Direction.UP, empty);
		scene.overlay().showText(70).colored(PonderPalette.RED)
			.text("The motor comes out uncured. It must be cured before it can fly")
			.pointAt(util.vector().topOf(depot)).placeNearTarget();
		scene.idle(80);
		scene.markAsFinished();
	}

	// schematic: 5x5 plate; blaze burner (2,1,2); curing chamber lower (2,2,2) upper (2,3,2)
	public static void curing(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("curing_chamber", "Curing Rocket Motors");
		scene.configureBasePlate(0, 0, 5);
		scene.showBasePlate();
		BlockPos burner = util.grid().at(2, 1, 2);
		BlockPos chamber = util.grid().at(2, 2, 2);
		scene.idle(5);
		scene.world().showSection(util.select().position(burner), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(2, 2, 2, 2, 3, 2), Direction.DOWN);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame()
			.text("The Curing Chamber bakes cast motors and other parts slowly")
			.pointAt(util.vector().blockSurface(chamber, Direction.WEST)).placeNearTarget();
		scene.idle(80);
		scene.world().modifyBlock(burner, s -> s.setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.KINDLED), false);
		scene.overlay().showText(60).attachKeyFrame().colored(PonderPalette.GREEN)
			.text("It needs a heated Blaze Burner below")
			.pointAt(util.vector().blockSurface(burner, Direction.WEST)).placeNearTarget();
		scene.idle(70);
		ItemStack uncured = CBBlocks.SOLID_ROCKET_MOTOR.asStack();
		scene.overlay().showControls(util.vector().blockSurface(chamber, Direction.NORTH), Pointing.RIGHT, 40)
			.rightClick().withItem(uncured);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame()
			.text("Insert up to four items by hand, with Funnels or with Chutes")
			.pointAt(util.vector().blockSurface(chamber, Direction.NORTH)).placeNearTarget();
		scene.idle(80);
		scene.world().modifyBlock(burner, s -> s.setValue(BlazeBurnerBlock.HEAT_LEVEL, HeatLevel.SEETHING), false);
		scene.overlay().showText(70).colored(PonderPalette.BLUE)
			.text("Superheating the burner makes curing three times as fast")
			.pointAt(util.vector().blockSurface(burner, Direction.WEST)).placeNearTarget();
		scene.idle(80);
		scene.overlay().showText(60)
			.text("Finished items can be taken out or extracted from below")
			.pointAt(util.vector().blockSurface(chamber, Direction.NORTH)).placeNearTarget();
		scene.idle(70);
		scene.markAsFinished();
	}

	// schematic: 5x5 plate; creative motor (0,1,2) facing east; shaft (1,1,2); lathe (2,1,2) facing east
	public static void lathe(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("nozzle_lathe", "Turning Rocket Nozzles");
		scene.configureBasePlate(0, 0, 5);
		scene.showBasePlate();
		BlockPos lathe = util.grid().at(2, 1, 2);
		scene.idle(5);
		scene.world().showSection(util.select().position(lathe), Direction.DOWN);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame()
			.text("The Nozzle Lathe turns metal blanks into precise parts")
			.pointAt(util.vector().topOf(lathe)).placeNearTarget();
		scene.idle(80);
		scene.world().showSection(util.select().fromTo(0, 1, 2, 1, 1, 2), Direction.EAST);
		scene.world().setKineticSpeed(util.select().fromTo(0, 1, 2, 2, 1, 2), 64);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame().colored(PonderPalette.GREEN)
			.text("Power it from the back. It needs at least 64 RPM, and works faster at higher speeds")
			.pointAt(util.vector().topOf(1, 1, 2)).placeNearTarget();
		scene.idle(80);
		ItemStack blank = CBItems.ROCKET_NOZZLE_BLANK.asStack();
		scene.overlay().showControls(util.vector().topOf(lathe), Pointing.DOWN, 40).rightClick().withItem(blank);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame()
			.text("Put the blank on the spindle by hand or with a Funnel")
			.pointAt(util.vector().topOf(lathe)).placeNearTarget();
		scene.idle(80);
		scene.effects().emitParticles(util.vector().topOf(lathe), scene.effects().simpleParticleEmitter(
			ParticleTypes.CRIT, new Vec3(0, 0.1, 0)), 2, 30);
		scene.idle(30);
		scene.overlay().showControls(util.vector().topOf(lathe), Pointing.DOWN, 40)
			.withItem(CBItems.ROCKET_NOZZLE.asStack());
		scene.overlay().showText(60)
			.text("Finished nozzles are dropped on top and can be pulled out with a Funnel")
			.pointAt(util.vector().topOf(lathe)).placeNearTarget();
		scene.idle(70);
		scene.markAsFinished();
	}

	// schematic launch_site: 7x7 plate; pad 3x3 centred (3,1,3); rocket (3,2..8,3): engine, tank, tank, fins, warhead,
	// guidance, nose; mast (4,2,3)..(4,4,3) facing west; clamps (2,2,3) facing east; controller (6,1,6) facing north;
	// siren (0,1,6)
	public static void assembly(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("launch_site", "Building a Rocket");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.65f);
		scene.showBasePlate();
		BlockPos pad = util.grid().at(3, 1, 3);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(2, 1, 2, 4, 1, 4), Direction.DOWN);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame()
			.text("Rockets are built block by block on a 3x3 Launch Pad")
			.pointAt(util.vector().topOf(pad)).placeNearTarget();
		scene.idle(80);
		String[] parts = {
			"Engines or Solid Motors go at the bottom",
			"Fuel Tanks above the engine hold the fuel of the stage",
			"Fins keep an unguided rocket stable",
			"Then the Warhead decides what happens on impact",
			"A Guidance Module steers the rocket onto its target",
			"A Nose Cone lowers drag and finishes the rocket"
		};
		int[] heights = {2, 3, 5, 6, 7, 8};
		int text = 0;
		for (int y = 2; y <= 8; y++) {
			scene.world().showSection(util.select().position(3, y, 3), Direction.DOWN);
			scene.idle(6);
			if (text < heights.length && heights[text] == y) {
				scene.overlay().showText(50).text(parts[text])
					.pointAt(util.vector().blockSurface(util.grid().at(3, y, 3), Direction.WEST)).placeNearTarget();
				scene.idle(55);
				text++;
			}
		}
		scene.addKeyframe();
		scene.world().showSection(util.select().fromTo(4, 2, 3, 4, 4, 3), Direction.WEST);
		scene.idle(10);
		scene.overlay().showText(70)
			.text("An Umbilical Mast next to the tanks pumps Rocket Fuel into the whole tank column")
			.pointAt(util.vector().blockSurface(util.grid().at(4, 3, 3), Direction.EAST)).placeNearTarget();
		scene.idle(80);
		scene.overlay().showText(70).colored(PonderPalette.RED)
			.text("Separators split the rocket into up to three stages, each with its own engines and tanks")
			.pointAt(util.vector().blockSurface(util.grid().at(3, 4, 3), Direction.WEST)).placeNearTarget();
		scene.idle(80);
		scene.markAsFinished();
	}

	public static void launch(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("launch_controller", "Launching a Rocket");
		scene.configureBasePlate(0, 0, 7);
		scene.scaleSceneView(0.65f);
		scene.showBasePlate();
		scene.world().showSection(util.select().fromTo(2, 1, 2, 4, 1, 4), Direction.DOWN);
		ElementLink<WorldSectionElement> rocket =
			scene.world().showIndependentSection(util.select().fromTo(3, 2, 3, 3, 8, 3), Direction.DOWN);
		scene.world().showSection(util.select().fromTo(4, 2, 3, 4, 4, 3), Direction.DOWN);
		scene.idle(15);
		BlockPos controller = util.grid().at(6, 1, 6);
		scene.world().showSection(util.select().position(controller), Direction.DOWN);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame()
			.text("Place the Launch Controller within six blocks of the pad; it finds the rocket by itself")
			.pointAt(util.vector().topOf(controller)).placeNearTarget();
		scene.idle(80);
		scene.overlay().showText(70)
			.text("Its screen and goggle tooltip show the checks: fuel, thrust to weight ratio, range and target")
			.pointAt(util.vector().topOf(controller)).placeNearTarget();
		scene.idle(80);
		scene.world().showSection(util.select().position(2, 2, 3), Direction.EAST);
		scene.idle(10);
		scene.overlay().showText(60).attachKeyFrame()
			.text("Launch Clamps hold the rocket down until the engines are at full thrust")
			.pointAt(util.vector().blockSurface(util.grid().at(2, 2, 3), Direction.WEST)).placeNearTarget();
		scene.idle(70);
		BlockPos siren = util.grid().at(0, 1, 6);
		scene.world().showSection(util.select().position(siren), Direction.DOWN);
		scene.idle(10);
		scene.overlay().showText(60)
			.text("A Warning Siren next to or linked with the controller sounds during the countdown")
			.pointAt(util.vector().topOf(siren)).placeNearTarget();
		scene.idle(70);
		scene.addKeyframe();
		scene.world().modifyBlock(controller, s -> s.setValue(LaunchControllerBlock.POWERED, true), false);
		scene.effects().indicateRedstone(controller);
		scene.world().modifyBlock(siren, s -> s.setValue(WarningSirenBlock.POWERED, true), false);
		scene.overlay().showText(60).colored(PonderPalette.GREEN)
			.text("Press Launch, or give the controller a redstone pulse, to start the countdown")
			.pointAt(util.vector().topOf(controller)).placeNearTarget();
		scene.idle(70);
		scene.world().hideSection(util.select().fromTo(4, 2, 3, 4, 4, 3), Direction.EAST);
		scene.idle(10);
		Vec3 nozzle = util.vector().of(3.5, 1.9, 3.5);
		scene.effects().emitParticles(nozzle, scene.effects().simpleParticleEmitter(ParticleTypes.FLAME,
			new Vec3(0, -0.2, 0)), 6, 60);
		scene.effects().emitParticles(nozzle, scene.effects().simpleParticleEmitter(ParticleTypes.LARGE_SMOKE,
			new Vec3(0, 0.02, 0)), 4, 60);
		scene.idle(20);
		scene.world().moveSection(rocket, util.vector().of(0, 30, 0), 50);
		scene.idle(50);
		scene.overlay().showText(70)
			.text("At zero the rocket lifts off and flies a computed ballistic path to its target")
			.pointAt(util.vector().topOf(util.grid().at(3, 1, 3))).placeNearTarget();
		scene.idle(80);
		scene.markAsFinished();
	}

	// schematic electronics: 7x7 plate; controller (3,1,3) facing north; targeting computer (2,1,3) facing north;
	// telemetry receiver (4,1,3); radar dish (5,2,5) on a creative motor (5,1,5) facing up
	public static void electronics(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("electronics", "Aiming, Telemetry and Radar");
		scene.configureBasePlate(0, 0, 7);
		scene.showBasePlate();
		BlockPos controller = util.grid().at(3, 1, 3);
		BlockPos computer = util.grid().at(2, 1, 3);
		BlockPos receiver = util.grid().at(4, 1, 3);
		BlockPos radar = util.grid().at(5, 2, 5);
		scene.idle(5);
		scene.world().showSection(util.select().position(controller), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(util.select().position(computer), Direction.DOWN);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame()
			.text("A Targeting Computer next to (or linked to) the controller supplies the target")
			.pointAt(util.vector().topOf(computer)).placeNearTarget();
		scene.idle(80);
		scene.overlay().showText(70)
			.text("It stores eight targets; the redstone level it receives picks the active one")
			.pointAt(util.vector().blockSurface(computer, Direction.WEST)).placeNearTarget();
		scene.idle(80);
		ItemStack designator = CBItems.TARGET_DESIGNATOR.asStack();
		scene.overlay().showControls(util.vector().topOf(computer), Pointing.DOWN, 50).rightClick().withItem(designator);
		scene.overlay().showText(70).attachKeyFrame().colored(PonderPalette.BLUE)
			.text("Mark a block from afar with the Target Designator, then use it on the computer to store the mark")
			.pointAt(util.vector().topOf(computer)).placeNearTarget();
		scene.idle(80);
		scene.world().showSection(util.select().position(receiver), Direction.DOWN);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame()
			.text("A Telemetry Receiver reports altitude, speed, fuel and time to impact of the last launch")
			.pointAt(util.vector().topOf(receiver)).placeNearTarget();
		scene.idle(80);
		scene.overlay().showText(60)
			.text("Read it with Goggles, or show it on a Display Board with a Display Link")
			.pointAt(util.vector().topOf(receiver)).placeNearTarget();
		scene.idle(70);
		scene.world().showSection(util.select().fromTo(5, 1, 5, 5, 2, 5),
			Direction.DOWN);
		scene.world().setKineticSpeed(util.select().fromTo(5, 1, 5, 5, 2, 5), 32);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame()
			.text("A spinning Radar Dish detects rockets in flight; faster rotation means longer range")
			.pointAt(util.vector().topOf(radar)).placeNearTarget();
		scene.idle(80);
		scene.overlay().showText(60).colored(PonderPalette.RED)
			.text("It emits a redstone signal that grows as an incoming rocket gets closer")
			.pointAt(util.vector().blockSurface(radar, Direction.WEST)).placeNearTarget();
		scene.idle(70);
		scene.markAsFinished();
	}

	// schematic silo_hatch: 5x5 plate with a 2x2 pit; leaves at (1,1,1)(2,1,1)(1,1,2)(2,1,2) hinged outward;
	// shafts (0,1,1),(0,1,2) axis x; no motor, the scene sets the speed directly. The plate has a hole under the leaves.
	public static void hatch(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("silo_hatch", "Silo Hatches");
		scene.configureBasePlate(0, 0, 5);
		scene.showBasePlate();
		Selection leaves = util.select().fromTo(1, 1, 1, 2, 1, 2);
		scene.idle(5);
		scene.world().showSection(leaves, Direction.DOWN);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame()
			.text("Silo Hatch leaves cover a launch silo and protect it from blasts")
			.pointAt(util.vector().topOf(1, 1, 1)).placeNearTarget();
		scene.idle(80);
		scene.overlay().showText(70)
			.text("Each leaf is hinged on the side facing away from its neighbours")
			.pointAt(util.vector().blockSurface(util.grid().at(1, 1, 1), Direction.WEST)).placeNearTarget();
		scene.idle(80);
		scene.world().showSection(util.select().fromTo(0, 1, 1, 0, 1, 2), Direction.EAST);
		scene.idle(10);
		scene.world().setKineticSpeed(leaves.add(util.select().fromTo(0, 1, 1, 0, 1, 2)), 32);
		scene.overlay().showText(70).attachKeyFrame().colored(PonderPalette.GREEN)
			.text("Turning the hinge shafts opens the leaves; touching leaves turn together")
			.pointAt(util.vector().topOf(0, 1, 1)).placeNearTarget();
		scene.idle(80);
		scene.overlay().showText(70).colored(PonderPalette.RED)
			.text("A closed hatch above the rocket blocks the launch")
			.pointAt(util.vector().topOf(2, 1, 2)).placeNearTarget();
		scene.idle(80);
		scene.world().setKineticSpeed(leaves.add(util.select().fromTo(0, 1, 1, 0, 1, 2)), -32);
		scene.overlay().showText(60)
			.text("Reverse the rotation to close it again. Moving leaves need stress, idle ones none")
			.pointAt(util.vector().topOf(1, 1, 2)).placeNearTarget();
		scene.idle(70);
		scene.markAsFinished();
	}

	// schematic air_defence: 9x9 plate; console (2,1,2) facing south; creative motor (6,1,6) facing up under the radar
	// dish (6,2,6); creative motor (5,1,2) facing up under the launcher (5,2,2)
	public static void airDefence(SceneBuilder builder, SceneBuildingUtil util) {
		CreateSceneBuilder scene = new CreateSceneBuilder(builder);
		scene.title("air_defence", "Air Defence");
		scene.configureBasePlate(0, 0, 9);
		scene.showBasePlate();
		BlockPos console = util.grid().at(2, 1, 2);
		BlockPos radar = util.grid().at(6, 2, 6);
		BlockPos launcher = util.grid().at(5, 2, 2);
		Selection radarAndMotor = util.select().fromTo(6, 1, 6, 6, 2, 6);
		Selection launcherAndMotor = util.select().fromTo(5, 1, 2, 5, 2, 2);
		scene.idle(5);
		scene.world().showSection(util.select().position(console), Direction.DOWN);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame()
			.text("The Air Defence Console watches the sky and defends the area around it")
			.pointAt(util.vector().blockSurface(console, Direction.SOUTH)).placeNearTarget();
		scene.idle(80);
		scene.world().showSection(radarAndMotor, Direction.DOWN);
		scene.world().setKineticSpeed(radarAndMotor, 64);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame()
			.text("It sees through every spinning Radar Dish nearby; the fastest dish sets the scope range")
			.pointAt(util.vector().topOf(radar)).placeNearTarget();
		scene.idle(80);
		scene.world().modifyBlockEntityNBT(util.select().position(console), AirDefenceConsoleBlockEntity.class, nbt -> {
			ListTag tracks = new ListTag();
			tracks.add(new Track(150, -260, 140, Kind.THREAT, -0.4f, 1.2f, 40, 30, 180).write());
			tracks.add(new Track(-60, 40, 70, Kind.FRIENDLY, 0.8f, -0.9f, 0, 0, 0).write());
			tracks.add(new Track(-300, -120, 200, Kind.PASSING, 1.4f, -0.2f, 0, 0, 0).write());
			nbt.put("Tracks", tracks);
			nbt.putInt("Range", 384);
			nbt.putInt("Zone", 128);
			nbt.putInt("Threats", 1);
		});
		scene.idle(10);
		scene.overlay().showText(80).attachKeyFrame().colored(PonderPalette.RED)
			.text("Rockets show up as marks; a red mark is coming down inside the dashed defended zone")
			.pointAt(util.vector().blockSurface(console, Direction.SOUTH)).placeNearTarget();
		scene.idle(90);
		scene.overlay().showControls(util.vector().topOf(console), Pointing.DOWN, 50).rightClick();
		scene.overlay().showText(70)
			.text("Open the console to change the zone radius and to arm or hold the defence")
			.pointAt(util.vector().topOf(console)).placeNearTarget();
		scene.idle(80);
		scene.world().showSection(launcherAndMotor, Direction.DOWN);
		scene.world().setKineticSpeed(launcherAndMotor, 64);
		scene.idle(10);
		scene.overlay().showText(70).attachKeyFrame().colored(PonderPalette.GREEN)
			.text("An Interceptor Launcher takes Rotational Force from below to turn its rack")
			.pointAt(util.vector().blockSurface(launcher, Direction.WEST)).placeNearTarget();
		scene.idle(80);
		scene.overlay().showControls(util.vector().topOf(launcher), Pointing.DOWN, 40).rightClick()
			.withItem(CBItems.INTERCEPTOR.asStack());
		scene.world().modifyBlockEntityNBT(launcherAndMotor, InterceptorLauncherBlockEntity.class,
			nbt -> nbt.putInt("Loaded", 4));
		scene.overlay().showText(70)
			.text("Load up to four Interceptors by hand or with a Funnel")
			.pointAt(util.vector().topOf(launcher)).placeNearTarget();
		scene.idle(80);
		scene.world().modifyBlockEntityNBT(launcherAndMotor, InterceptorLauncherBlockEntity.class, nbt -> {
			nbt.putFloat("GoalYaw", 150);
			nbt.putFloat("GoalPitch", 55);
		});
		scene.overlay().showText(80).attachKeyFrame()
			.text("While armed, the console hands each threat to a loaded launcher in reach, which aims ahead of it and fires")
			.pointAt(util.vector().topOf(launcher)).placeNearTarget();
		scene.idle(60);
		Vec3 muzzle = util.vector().of(5.75, 3.4, 2.0);
		scene.effects().emitParticles(muzzle, scene.effects().simpleParticleEmitter(ParticleTypes.LARGE_SMOKE,
			new Vec3(0, 0.03, 0)), 5, 15);
		scene.effects().emitParticles(muzzle, scene.effects().simpleParticleEmitter(ParticleTypes.FLAME,
			new Vec3(0.05, 0.1, -0.1)), 3, 10);
		scene.world().modifyBlockEntityNBT(launcherAndMotor, InterceptorLauncherBlockEntity.class,
			nbt -> nbt.putInt("Loaded", 3));
		scene.idle(30);
		scene.overlay().showText(80).attachKeyFrame().colored(PonderPalette.RED)
			.text("A hit breaks the rocket apart; burning pieces fall and may set fires where they land")
			.pointAt(util.vector().topOf(launcher)).placeNearTarget();
		scene.idle(90);
		scene.overlay().showText(80)
			.text("Caught too low, a warhead can still go off, so set the zone wider than what you defend")
			.pointAt(util.vector().blockSurface(console, Direction.SOUTH)).placeNearTarget();
		scene.idle(90);
		scene.overlay().showControls(util.vector().topOf(launcher), Pointing.DOWN, 50)
			.withItem(CBBlocks.DECOY_DISPENSER.asStack());
		scene.overlay().showText(70)
			.text("Attackers can fit a Decoy Dispenser: its flares may lure an interceptor away")
			.pointAt(util.vector().topOf(launcher)).placeNearTarget();
		scene.idle(80);
		scene.overlay().showText(70).colored(PonderPalette.RED)
			.text("The console gives a redstone signal while a threat is inside the zone")
			.pointAt(util.vector().blockSurface(console, Direction.WEST)).placeNearTarget();
		scene.idle(80);
		scene.markAsFinished();
	}
}
