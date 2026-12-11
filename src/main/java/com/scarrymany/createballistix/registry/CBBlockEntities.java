package com.scarrymany.createballistix.registry;

import static com.scarrymany.createballistix.CreateBallistix.REGISTRATE;

import com.scarrymany.createballistix.client.render.AirDefenceConsoleRenderer;
import com.scarrymany.createballistix.client.render.InterceptorLauncherRenderer;
import com.scarrymany.createballistix.content.defence.AirDefenceConsoleBlockEntity;
import com.scarrymany.createballistix.content.defence.InterceptorLauncherBlockEntity;

import com.scarrymany.createballistix.client.render.DroneDockRenderer;
import com.scarrymany.createballistix.client.render.DroneJammerRenderer;
import com.scarrymany.createballistix.client.render.LaunchClampRenderer;
import com.scarrymany.createballistix.client.render.RadarDishRenderer;
import com.scarrymany.createballistix.client.render.SiloHatchRenderer;
import com.scarrymany.createballistix.client.render.TelemetryReceiverRenderer;
import com.scarrymany.createballistix.client.render.UmbilicalMastRenderer;
import com.scarrymany.createballistix.client.render.WarningSirenRenderer;
import com.scarrymany.createballistix.content.drone.DroneDockBlockEntity;
import com.scarrymany.createballistix.content.drone.DroneJammerBlockEntity;
import com.scarrymany.createballistix.content.launch.LaunchClampBlockEntity;
import com.scarrymany.createballistix.content.launch.LaunchControllerBlockEntity;
import com.scarrymany.createballistix.content.launch.RadarDishBlockEntity;
import com.scarrymany.createballistix.content.launch.SiloHatchBlockEntity;
import com.scarrymany.createballistix.content.launch.TargetingComputerBlockEntity;
import com.scarrymany.createballistix.content.launch.TelemetryReceiverBlockEntity;
import com.scarrymany.createballistix.content.launch.UmbilicalMastBlockEntity;
import com.scarrymany.createballistix.content.launch.WarningSirenBlockEntity;
import com.scarrymany.createballistix.content.machines.caster.PropellantCasterBlockEntity;
import com.scarrymany.createballistix.content.machines.caster.PropellantCasterRenderer;
import com.scarrymany.createballistix.content.machines.curing.CuringChamberBlockEntity;
import com.scarrymany.createballistix.content.machines.lathe.NozzleLatheBlockEntity;
import com.scarrymany.createballistix.content.machines.lathe.NozzleLatheRenderer;
import com.scarrymany.createballistix.content.rocket.LiquidFuelTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.ShaftRenderer;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogVisual;
import com.tterrag.registrate.util.entry.BlockEntityEntry;

public class CBBlockEntities {
	// ------------------------------------------------------------ duralumin encased kinetics

	public static final BlockEntityEntry<KineticBlockEntity> DURALUMIN_ENCASED_SHAFT = REGISTRATE
		.blockEntity("duralumin_encased_shaft", KineticBlockEntity::new)
		.visual(() -> SingleAxisRotatingVisual::shaft, false)
		.validBlocks(CBBlocks.DURALUMIN_ENCASED_SHAFT)
		.renderer(() -> ShaftRenderer::new)
		.register();

	public static final BlockEntityEntry<SimpleKineticBlockEntity> DURALUMIN_ENCASED_COGWHEEL = REGISTRATE
		.blockEntity("duralumin_encased_cogwheel", SimpleKineticBlockEntity::new)
		.visual(() -> EncasedCogVisual::small, false)
		.validBlocks(CBBlocks.DURALUMIN_ENCASED_COGWHEEL)
		.renderer(() -> EncasedCogRenderer::small)
		.register();

	public static final BlockEntityEntry<SimpleKineticBlockEntity> DURALUMIN_ENCASED_LARGE_COGWHEEL = REGISTRATE
		.blockEntity("duralumin_encased_large_cogwheel", SimpleKineticBlockEntity::new)
		.visual(() -> EncasedCogVisual::large, false)
		.validBlocks(CBBlocks.DURALUMIN_ENCASED_LARGE_COGWHEEL)
		.renderer(() -> EncasedCogRenderer::large)
		.register();

	// ------------------------------------------------------------ machines

	public static final BlockEntityEntry<PropellantCasterBlockEntity> PROPELLANT_CASTER = REGISTRATE
		.blockEntity("propellant_caster", PropellantCasterBlockEntity::new)
		.visual(() -> SingleAxisRotatingVisual::shaft)
		.validBlocks(CBBlocks.PROPELLANT_CASTER)
		.renderer(() -> PropellantCasterRenderer::new)
		.register();

	public static final BlockEntityEntry<CuringChamberBlockEntity> CURING_CHAMBER = REGISTRATE
		.blockEntity("curing_chamber", CuringChamberBlockEntity::new)
		.validBlocks(CBBlocks.CURING_CHAMBER)
		.register();

	public static final BlockEntityEntry<NozzleLatheBlockEntity> NOZZLE_LATHE = REGISTRATE
		.blockEntity("nozzle_lathe", NozzleLatheBlockEntity::new)
		.visual(() -> SingleAxisRotatingVisual.ofZ(CBPartialModels.LATHE_SPINDLE))
		.validBlocks(CBBlocks.NOZZLE_LATHE)
		.renderer(() -> NozzleLatheRenderer::new)
		.register();

	// ------------------------------------------------------------ rocket

	public static final BlockEntityEntry<LiquidFuelTankBlockEntity> LIQUID_FUEL_TANK = REGISTRATE
		.blockEntity("liquid_fuel_tank", LiquidFuelTankBlockEntity::new)
		.validBlocks(CBBlocks.LIQUID_FUEL_TANK)
		.register();

	// ------------------------------------------------------------ launch site

	public static final BlockEntityEntry<UmbilicalMastBlockEntity> UMBILICAL_MAST = REGISTRATE
		.blockEntity("umbilical_mast", UmbilicalMastBlockEntity::new)
		.validBlocks(CBBlocks.UMBILICAL_MAST)
		.renderer(() -> UmbilicalMastRenderer::new)
		.register();

	public static final BlockEntityEntry<LaunchControllerBlockEntity> LAUNCH_CONTROLLER = REGISTRATE
		.blockEntity("launch_controller", LaunchControllerBlockEntity::new)
		.validBlocks(CBBlocks.LAUNCH_CONTROLLER)
		.register();

	public static final BlockEntityEntry<TargetingComputerBlockEntity> TARGETING_COMPUTER = REGISTRATE
		.blockEntity("targeting_computer", TargetingComputerBlockEntity::new)
		.validBlocks(CBBlocks.TARGETING_COMPUTER)
		.register();

	public static final BlockEntityEntry<SiloHatchBlockEntity> SILO_HATCH = REGISTRATE
		.blockEntity("silo_hatch", SiloHatchBlockEntity::new)
		.visual(() -> SingleAxisRotatingVisual::shaft)
		.validBlocks(CBBlocks.SILO_HATCH)
		.renderer(() -> SiloHatchRenderer::new)
		.register();

	public static final BlockEntityEntry<RadarDishBlockEntity> RADAR_DISH = REGISTRATE
		.blockEntity("radar_dish", RadarDishBlockEntity::new)
		.visual(() -> SingleAxisRotatingVisual.of(CBPartialModels.RADAR_DISH), false)
		.validBlocks(CBBlocks.RADAR_DISH)
		.renderer(() -> RadarDishRenderer::new)
		.register();

	public static final BlockEntityEntry<DroneDockBlockEntity> DRONE_DOCK = REGISTRATE
		.blockEntity("drone_dock", DroneDockBlockEntity::new)
		.validBlocks(CBBlocks.DRONE_DOCK)
		.renderer(() -> DroneDockRenderer::new)
		.register();

	public static final BlockEntityEntry<TelemetryReceiverBlockEntity> TELEMETRY_RECEIVER = REGISTRATE
		.blockEntity("telemetry_receiver", TelemetryReceiverBlockEntity::new)
		.validBlocks(CBBlocks.TELEMETRY_RECEIVER)
		.renderer(() -> TelemetryReceiverRenderer::new)
		.register();

	public static final BlockEntityEntry<LaunchClampBlockEntity> LAUNCH_CLAMP = REGISTRATE
		.blockEntity("launch_clamp", LaunchClampBlockEntity::new)
		.validBlocks(CBBlocks.LAUNCH_CLAMP)
		.renderer(() -> LaunchClampRenderer::new)
		.register();

	public static final BlockEntityEntry<WarningSirenBlockEntity> WARNING_SIREN = REGISTRATE
		.blockEntity("warning_siren", WarningSirenBlockEntity::new)
		.visual(() -> SingleAxisRotatingVisual::shaft)
		.validBlocks(CBBlocks.WARNING_SIREN)
		.renderer(() -> WarningSirenRenderer::new)
		.register();

	public static final BlockEntityEntry<InterceptorLauncherBlockEntity> INTERCEPTOR_LAUNCHER = REGISTRATE
		.blockEntity("interceptor_launcher", InterceptorLauncherBlockEntity::new)
		.validBlocks(CBBlocks.INTERCEPTOR_LAUNCHER)
		.renderer(() -> InterceptorLauncherRenderer::new)
		.register();

	public static final BlockEntityEntry<AirDefenceConsoleBlockEntity> AIR_DEFENCE_CONSOLE = REGISTRATE
		.blockEntity("air_defence_console", AirDefenceConsoleBlockEntity::new)
		.validBlocks(CBBlocks.AIR_DEFENCE_CONSOLE)
		.renderer(() -> AirDefenceConsoleRenderer::new)
		.register();

	public static final BlockEntityEntry<DroneJammerBlockEntity> DRONE_JAMMER = REGISTRATE
		.blockEntity("drone_jammer", DroneJammerBlockEntity::new)
		.visual(() -> DroneJammerRenderer::visual, false)
		.validBlocks(CBBlocks.DRONE_JAMMER)
		.renderer(() -> DroneJammerRenderer::new)
		.register();

	public static void register() {}
}
