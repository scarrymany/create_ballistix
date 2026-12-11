package com.scarrymany.createballistix.registry;

import static com.scarrymany.createballistix.CreateBallistix.REGISTRATE;
import static com.simibubi.create.foundation.data.TagGen.axeOrPickaxe;
import static com.simibubi.create.foundation.data.TagGen.pickaxeOnly;

import com.scarrymany.createballistix.content.decor.DuraluminEncasedCogwheelBlock;
import com.scarrymany.createballistix.content.decor.DuraluminEncasedShaftBlock;
import com.scarrymany.createballistix.content.decor.LaunchPlatingBlock;
import com.scarrymany.createballistix.content.defence.AirDefenceConsoleBlock;
import com.scarrymany.createballistix.content.defence.InterceptorLauncherBlock;
import com.scarrymany.createballistix.content.drone.DroneDockBlock;
import com.scarrymany.createballistix.content.drone.DroneJammerBlock;
import com.scarrymany.createballistix.content.launch.BlastDeflectorBlock;
import com.scarrymany.createballistix.content.launch.LaunchClampBlock;
import com.scarrymany.createballistix.content.launch.LaunchControllerBlock;
import com.scarrymany.createballistix.content.launch.LaunchPadBlock;
import com.scarrymany.createballistix.content.launch.LaunchRailBlock;
import com.scarrymany.createballistix.content.launch.RadarDishBlock;
import com.scarrymany.createballistix.content.launch.SiloHatchBlock;
import com.scarrymany.createballistix.content.launch.TargetingComputerBlock;
import com.scarrymany.createballistix.content.launch.TelemetryReceiverBlock;
import com.scarrymany.createballistix.content.launch.UmbilicalMastBlock;
import com.scarrymany.createballistix.content.launch.WarningSirenBlock;
import com.scarrymany.createballistix.content.machines.caster.PropellantCasterBlock;
import com.scarrymany.createballistix.content.machines.curing.CuringChamberBlock;
import com.scarrymany.createballistix.content.machines.lathe.NozzleLatheBlock;
import com.scarrymany.createballistix.content.rocket.LiquidFuelTankBlock;
import com.scarrymany.createballistix.content.rocket.RocketSegmentBlock;
import com.scarrymany.createballistix.content.rocket.SegmentRole;
import com.scarrymany.createballistix.content.rocket.SolidRocketMotorBlock;
import com.scarrymany.createballistix.content.rocket.WarheadBlock;
import com.scarrymany.createballistix.content.rocket.WarheadType;
import com.scarrymany.createballistix.util.CBShapes;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.scarrymany.createballistix.content.launch.ControllerLinkItem;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.encasing.CasingBlock;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.content.decoration.encasing.EncasingRegistry;
import com.simibubi.create.content.decoration.palettes.ConnectedGlassBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogCTBehaviour;
import com.simibubi.create.foundation.block.connected.RotatedPillarCTBehaviour;
import com.simibubi.create.foundation.block.connected.SimpleCTBehaviour;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.createmod.catnip.data.Couple;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * All 40 content blocks (plus the technical encased-shaft/cogwheel variants of the duralumin casing). Block states,
 * models, loot tables and tags are hand-authored JSON under {@code src/main/resources} (see DECISIONS.md, D-02).
 */
public final class CBBlocks {
	static {
		CBSpriteShifts.init();
	}

	// ---------------------------------------------------------------- A. resources and storage (7)

	public static final BlockEntry<DropExperienceBlock> WOLFRAMITE_ORE = REGISTRATE
		.block("wolframite_ore", p -> new DropExperienceBlock(UniformInt.of(0, 2), p))
		.initialProperties(() -> Blocks.IRON_ORE)
		.properties(p -> p.mapColor(MapColor.STONE).requiresCorrectToolForDrops().sound(SoundType.STONE))
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<DropExperienceBlock> DEEPSLATE_WOLFRAMITE_ORE = REGISTRATE
		.block("deepslate_wolframite_ore", p -> new DropExperienceBlock(UniformInt.of(0, 2), p))
		.initialProperties(() -> Blocks.DEEPSLATE_IRON_ORE)
		.properties(p -> p.mapColor(MapColor.DEEPSLATE).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE))
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<DropExperienceBlock> NITRE_ORE = REGISTRATE
		.block("nitre_ore", p -> new DropExperienceBlock(UniformInt.of(1, 3), p))
		.initialProperties(() -> Blocks.SANDSTONE)
		.properties(p -> p.mapColor(MapColor.SAND).strength(1.2f, 1.2f).requiresCorrectToolForDrops())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<Block> BAUXITE = REGISTRATE.block("bauxite", Block::new)
		.initialProperties(() -> Blocks.GRANITE)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).destroyTime(1.25f).requiresCorrectToolForDrops())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<Block> RAW_WOLFRAMITE_BLOCK = REGISTRATE.block("raw_wolframite_block", Block::new)
		.initialProperties(() -> Blocks.RAW_IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_BLACK).requiresCorrectToolForDrops())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<Block> TUNGSTEN_BLOCK = REGISTRATE.block("tungsten_block", Block::new)
		.initialProperties(() -> Blocks.NETHERITE_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).strength(25f, 1200f).sound(SoundType.NETHERITE_BLOCK)
			.requiresCorrectToolForDrops())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<Block> DURALUMIN_BLOCK = REGISTRATE.block("duralumin_block", Block::new)
		.initialProperties(() -> Blocks.IRON_BLOCK)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.METAL).requiresCorrectToolForDrops())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	// ---------------------------------------------------------------- B. decoration (7)

	public static final BlockEntry<Block> CUT_BAUXITE = REGISTRATE.block("cut_bauxite", Block::new)
		.initialProperties(() -> Blocks.GRANITE)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).destroyTime(1.25f).requiresCorrectToolForDrops())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<Block> CUT_BAUXITE_BRICKS = REGISTRATE.block("cut_bauxite_bricks", Block::new)
		.initialProperties(() -> Blocks.GRANITE)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).destroyTime(1.25f).requiresCorrectToolForDrops())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<Block> POLISHED_CUT_BAUXITE = REGISTRATE.block("polished_cut_bauxite", Block::new)
		.initialProperties(() -> Blocks.GRANITE)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_ORANGE).destroyTime(1.25f).requiresCorrectToolForDrops())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<CasingBlock> DURALUMIN_CASING = REGISTRATE.block("duralumin_casing", CasingBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.NETHERITE_BLOCK))
		.transform(axeOrPickaxe())
		.onRegister(CreateRegistrate.connectedTextures(() -> new EncasedCTBehaviour(CBSpriteShifts.DURALUMIN_CASING)))
		.onRegister(CreateRegistrate.casingConnectivity((block, cc) -> cc.makeCasing(block, CBSpriteShifts.DURALUMIN_CASING)))
		.simpleItem()
		.register();

	public static final BlockEntry<CasingBlock> TUNGSTEN_CASING = REGISTRATE.block("tungsten_casing", CasingBlock::new)
		.initialProperties(SharedProperties::netheriteMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).strength(8f, 600f).requiresCorrectToolForDrops())
		.transform(pickaxeOnly())
		.onRegister(CreateRegistrate.connectedTextures(() -> new EncasedCTBehaviour(CBSpriteShifts.TUNGSTEN_CASING)))
		.onRegister(CreateRegistrate.casingConnectivity((block, cc) -> cc.makeCasing(block, CBSpriteShifts.TUNGSTEN_CASING)))
		.simpleItem()
		.register();

	public static final BlockEntry<ConnectedGlassBlock> DURALUMIN_FRAMED_GLASS = REGISTRATE
		.block("duralumin_framed_glass", ConnectedGlassBlock::new)
		.initialProperties(() -> Blocks.GLASS)
		.properties(p -> p.isValidSpawn((s, l, pos, e) -> false).isRedstoneConductor((s, l, pos) -> false)
			.isSuffocating((s, l, pos) -> false).isViewBlocking((s, l, pos) -> false))
		.onRegister(CreateRegistrate.connectedTextures(() -> new SimpleCTBehaviour(CBSpriteShifts.DURALUMIN_FRAMED_GLASS)))
		.simpleItem()
		.register();

	public static final BlockEntry<LaunchPlatingBlock> LAUNCH_PLATING = REGISTRATE
		.block("launch_plating", LaunchPlatingBlock::new)
		.initialProperties(SharedProperties::netheriteMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_YELLOW).strength(6f, 600f).requiresCorrectToolForDrops())
		.transform(pickaxeOnly())
		.onRegister(CreateRegistrate.connectedTextures(() -> new RotatedPillarCTBehaviour(
			CBSpriteShifts.LAUNCH_PLATING_SIDE, CBSpriteShifts.LAUNCH_PLATING_TOP)))
		.simpleItem()
		.register();

	// technical variants for applying duralumin to shafts and cogwheels (not counted as content)

	public static final BlockEntry<DuraluminEncasedShaftBlock> DURALUMIN_ENCASED_SHAFT = REGISTRATE
		.block("duralumin_encased_shaft", p -> new DuraluminEncasedShaftBlock(p, DURALUMIN_CASING::get))
		.initialProperties(SharedProperties::stone)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).noOcclusion())
		.transform(axeOrPickaxe())
		.onRegister(CreateRegistrate.connectedTextures(() -> new EncasedCTBehaviour(CBSpriteShifts.DURALUMIN_CASING)))
		.onRegister(CreateRegistrate.casingConnectivity((block, cc) -> cc.make(block, CBSpriteShifts.DURALUMIN_CASING,
			(s, f) -> f.getAxis() != s.getValue(DuraluminEncasedShaftBlock.AXIS))))
		.transform(EncasingRegistry.addVariantTo(AllBlocks.SHAFT))
		.register();

	public static final BlockEntry<DuraluminEncasedCogwheelBlock> DURALUMIN_ENCASED_COGWHEEL = REGISTRATE
		.block("duralumin_encased_cogwheel", p -> new DuraluminEncasedCogwheelBlock(p, false, DURALUMIN_CASING::get))
		.initialProperties(SharedProperties::stone)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).noOcclusion())
		.transform(axeOrPickaxe())
		.onRegister(CreateRegistrate.connectedTextures(() -> new EncasedCogCTBehaviour(CBSpriteShifts.DURALUMIN_CASING,
			Couple.create(CBSpriteShifts.DURALUMIN_ENCASED_COGWHEEL_SIDE,
				CBSpriteShifts.DURALUMIN_ENCASED_COGWHEEL_OTHERSIDE))))
		.transform(EncasingRegistry.addVariantTo(AllBlocks.COGWHEEL))
		.register();

	public static final BlockEntry<DuraluminEncasedCogwheelBlock> DURALUMIN_ENCASED_LARGE_COGWHEEL = REGISTRATE
		.block("duralumin_encased_large_cogwheel", p -> new DuraluminEncasedCogwheelBlock(p, true, DURALUMIN_CASING::get))
		.initialProperties(SharedProperties::stone)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).noOcclusion())
		.transform(axeOrPickaxe())
		.onRegister(CreateRegistrate.connectedTextures(() -> new EncasedCogCTBehaviour(CBSpriteShifts.DURALUMIN_CASING)))
		.transform(EncasingRegistry.addVariantTo(AllBlocks.LARGE_COGWHEEL))
		.register();

	// ---------------------------------------------------------------- C. processing machines (3)

	public static final BlockEntry<PropellantCasterBlock> PROPELLANT_CASTER = REGISTRATE
		.block("propellant_caster", PropellantCasterBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).noOcclusion())
		.transform(axeOrPickaxe())
		.simpleItem()
		.register();

	public static final BlockEntry<CuringChamberBlock> CURING_CHAMBER = REGISTRATE
		.block("curing_chamber", CuringChamberBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).noOcclusion()
			.lightLevel(s -> s.getValue(CuringChamberBlock.LIT) ? 9 : 0))
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<NozzleLatheBlock> NOZZLE_LATHE = REGISTRATE
		.block("nozzle_lathe", NozzleLatheBlock::new)
		.initialProperties(SharedProperties::stone)
		.properties(p -> p.mapColor(MapColor.METAL).noOcclusion())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	// ---------------------------------------------------------------- D. rocket segments (12)

	public static final BlockEntry<RocketSegmentBlock> NOSE_CONE =
		segment("nose_cone", SegmentRole.NOSE, 1, CBShapes.NOSE);
	public static final BlockEntry<RocketSegmentBlock> GUIDANCE_MODULE =
		segment("guidance_module", SegmentRole.GUIDANCE, 2, CBShapes.HULL);
	public static final BlockEntry<WarheadBlock> HE_WARHEAD = warhead("he_warhead", WarheadType.HIGH_EXPLOSIVE);
	public static final BlockEntry<WarheadBlock> INCENDIARY_WARHEAD = warhead("incendiary_warhead", WarheadType.INCENDIARY);
	public static final BlockEntry<WarheadBlock> CLUSTER_WARHEAD = warhead("cluster_warhead", WarheadType.CLUSTER);
	public static final BlockEntry<WarheadBlock> BUNKER_BUSTER_WARHEAD =
		warhead("bunker_buster_warhead", WarheadType.BUNKER_BUSTER);
	public static final BlockEntry<WarheadBlock> MINING_CHARGE_WARHEAD =
		warhead("mining_charge_warhead", WarheadType.MINING_CHARGE);

	public static final BlockEntry<LiquidFuelTankBlock> LIQUID_FUEL_TANK = REGISTRATE
		.block("liquid_fuel_tank", LiquidFuelTankBlock::new)
		.transform(CBBlocks::segmentProperties)
		.simpleItem()
		.register();

	public static final BlockEntry<RocketSegmentBlock> LIQUID_ROCKET_ENGINE =
		segment("liquid_rocket_engine", SegmentRole.LIQUID_ENGINE, 3, CBShapes.ENGINE);

	public static final BlockEntry<SolidRocketMotorBlock> SOLID_ROCKET_MOTOR = REGISTRATE
		.block("solid_rocket_motor", SolidRocketMotorBlock::new)
		.transform(CBBlocks::segmentProperties)
		.item(SolidRocketMotorBlock.MotorItem::new)
		.build()
		.register();

	public static final BlockEntry<RocketSegmentBlock> FIN_SECTION =
		segment("fin_section", SegmentRole.FINS, 1, CBShapes.FINS);
	public static final BlockEntry<RocketSegmentBlock> STAGE_SEPARATOR =
		segment("stage_separator", SegmentRole.SEPARATOR, 1, CBShapes.SEPARATOR);
	/** Throws flares when an interceptor closes in; goes where fins go. */
	public static final BlockEntry<RocketSegmentBlock> DECOY_DISPENSER =
		segment("decoy_dispenser", SegmentRole.DECOY, 1, CBShapes.HULL);

	// ---------------------------------------------------------------- E. launch infrastructure (11)

	public static final BlockEntry<LaunchPadBlock> LAUNCH_PAD = REGISTRATE.block("launch_pad", LaunchPadBlock::new)
		.initialProperties(SharedProperties::netheriteMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).strength(8f, 1200f).requiresCorrectToolForDrops())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<LaunchRailBlock> LAUNCH_RAIL = REGISTRATE.block("launch_rail", LaunchRailBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_RED).noOcclusion())
		.transform(pickaxeOnly())
		.onRegister(CreateRegistrate.connectedTextures(() -> new SimpleCTBehaviour(CBSpriteShifts.LAUNCH_RAIL)))
		.simpleItem()
		.register();

	public static final BlockEntry<UmbilicalMastBlock> UMBILICAL_MAST = REGISTRATE.block("umbilical_mast", UmbilicalMastBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).noOcclusion())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<LaunchControllerBlock> LAUNCH_CONTROLLER = REGISTRATE
		.block("launch_controller", LaunchControllerBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW).noOcclusion())
		.transform(DisplaySource.displaySource(CBDisplaySources.LAUNCH_STATUS))
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<TargetingComputerBlock> TARGETING_COMPUTER = REGISTRATE
		.block("targeting_computer", TargetingComputerBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW).noOcclusion())
		.transform(pickaxeOnly())
		.item((b, p) -> new ControllerLinkItem(b, p, "targeting_computer", 16, true))
		.build()
		.register();

	public static final BlockEntry<BlastDeflectorBlock> BLAST_DEFLECTOR = REGISTRATE
		.block("blast_deflector", BlastDeflectorBlock::new)
		.initialProperties(SharedProperties::netheriteMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).strength(8f, 1200f).requiresCorrectToolForDrops().noOcclusion())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<DroneDockBlock> DRONE_DOCK = REGISTRATE.block("drone_dock", DroneDockBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_ORANGE).noOcclusion())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<SiloHatchBlock> SILO_HATCH = REGISTRATE.block("silo_hatch", SiloHatchBlock::new)
		.initialProperties(SharedProperties::netheriteMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).strength(8f, 1200f).requiresCorrectToolForDrops().noOcclusion())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<RadarDishBlock> RADAR_DISH = REGISTRATE.block("radar_dish", RadarDishBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY).noOcclusion())
		.transform(DisplaySource.displaySource(CBDisplaySources.RADAR_CONTACTS))
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<TelemetryReceiverBlock> TELEMETRY_RECEIVER = REGISTRATE
		.block("telemetry_receiver", TelemetryReceiverBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_GRAY).noOcclusion().lightLevel(s -> 3))
		.transform(DisplaySource.displaySource(CBDisplaySources.TELEMETRY))
		.transform(pickaxeOnly())
		.item((b, p) -> new ControllerLinkItem(b, p, "telemetry_receiver", 64, true))
		.build()
		.register();

	public static final BlockEntry<LaunchClampBlock> LAUNCH_CLAMP = REGISTRATE.block("launch_clamp", LaunchClampBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_YELLOW).noOcclusion())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<WarningSirenBlock> WARNING_SIREN = REGISTRATE.block("warning_siren", WarningSirenBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_RED).noOcclusion().lightLevel(s -> s.getValue(WarningSirenBlock.POWERED) ? 7 : 0))
		.transform(pickaxeOnly())
		.item((b, p) -> new ControllerLinkItem(b, p, "warning_siren", 64, true))
		.build()
		.register();

	// ---------------------------------------------------------------- F. air defence

	public static final BlockEntry<InterceptorLauncherBlock> INTERCEPTOR_LAUNCHER = REGISTRATE
		.block("interceptor_launcher", InterceptorLauncherBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).noOcclusion().strength(4f, 12f))
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<AirDefenceConsoleBlock> AIR_DEFENCE_CONSOLE = REGISTRATE
		.block("air_defence_console", AirDefenceConsoleBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.TERRACOTTA_YELLOW).noOcclusion().lightLevel(s -> 3))
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static final BlockEntry<DroneJammerBlock> DRONE_JAMMER = REGISTRATE
		.block("drone_jammer", DroneJammerBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.mapColor(MapColor.COLOR_GRAY).noOcclusion())
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	// ---------------------------------------------------------------- helpers

	private static BlockEntry<RocketSegmentBlock> segment(String name, SegmentRole role, double mass,
														  net.minecraft.world.phys.shapes.VoxelShape shape) {
		return REGISTRATE.block(name, p -> new RocketSegmentBlock(p, role, mass, shape))
			.transform(CBBlocks::segmentProperties)
			.simpleItem()
			.register();
	}

	private static BlockEntry<WarheadBlock> warhead(String name, WarheadType type) {
		return REGISTRATE.block(name, p -> new WarheadBlock(p, type))
			.transform(CBBlocks::segmentProperties)
			.properties(p -> p.mapColor(MapColor.COLOR_RED))
			.simpleItem()
			.register();
	}

	private static <B extends Block, P> com.tterrag.registrate.builders.BlockBuilder<B, P> segmentProperties(
		com.tterrag.registrate.builders.BlockBuilder<B, P> b) {
		return b.initialProperties(SharedProperties::softMetal)
			.properties(p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.NETHERITE_BLOCK).noOcclusion()
				.strength(3f, 6f))
			.transform(pickaxeOnly());
	}

	public static void register() {}

	private CBBlocks() {}
}
