package com.scarrymany.createballistix.registry;

import com.scarrymany.createballistix.config.CBConfigs;
import com.simibubi.create.api.stress.BlockStressValues;

/**
 * Stress impacts of our kinetic machines. Addons cannot use Create's own stress config, so the values live in our
 * server config and are read lazily through these suppliers (they follow config reloads).
 */
public class CBStress {
	public static void register() {
		BlockStressValues.IMPACTS.register(CBBlocks.PROPELLANT_CASTER.get(), () -> CBConfigs.server().casterStress.get());
		BlockStressValues.IMPACTS.register(CBBlocks.NOZZLE_LATHE.get(), () -> CBConfigs.server().latheStress.get());
		BlockStressValues.IMPACTS.register(CBBlocks.SILO_HATCH.get(), () -> CBConfigs.server().siloHatchStress.get());
		BlockStressValues.IMPACTS.register(CBBlocks.RADAR_DISH.get(), () -> CBConfigs.server().radarStress.get());
		BlockStressValues.IMPACTS.register(CBBlocks.WARNING_SIREN.get(), () -> 1.0);
		BlockStressValues.IMPACTS.register(CBBlocks.DRONE_DOCK.get(), () -> CBConfigs.server().dockStress.get());
		BlockStressValues.IMPACTS.register(CBBlocks.INTERCEPTOR_LAUNCHER.get(), () -> CBConfigs.server().launcherStress.get());
		BlockStressValues.IMPACTS.register(CBBlocks.DRONE_JAMMER.get(), () -> CBConfigs.server().jammerStress.get());
	}
}
