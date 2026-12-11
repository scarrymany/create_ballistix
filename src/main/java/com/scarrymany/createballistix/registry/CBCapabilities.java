package com.scarrymany.createballistix.registry;

import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Item and fluid handlers exposed to pipes, funnels and hoppers. */
public class CBCapabilities {
	public static void register(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CBBlockEntities.LIQUID_FUEL_TANK.get(),
			(be, side) -> be.getColumnHandler(side));
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CBBlockEntities.PROPELLANT_CASTER.get(),
			(be, side) -> be.getTank().getCapability());
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, CBBlockEntities.UMBILICAL_MAST.get(),
			(be, side) -> be.getFluidHandler(side));
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CBBlockEntities.CURING_CHAMBER.get(),
			(be, side) -> be.getItemHandler());
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CBBlockEntities.NOZZLE_LATHE.get(),
			(be, side) -> be.getItemHandler(side));
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CBBlockEntities.INTERCEPTOR_LAUNCHER.get(),
			(be, side) -> be.getItemHandler());
		if (ModList.get().isLoaded("computercraft"))
			com.scarrymany.createballistix.compat.cc.BallistixPeripherals.register(event);
	}
}
