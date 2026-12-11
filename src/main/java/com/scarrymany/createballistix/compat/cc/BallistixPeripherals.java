package com.scarrymany.createballistix.compat.cc;

import com.scarrymany.createballistix.registry.CBBlockEntities;

import dan200.computercraft.api.peripheral.PeripheralCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Only class-loaded when CC: Tweaked is present. */
public class BallistixPeripherals {
	public static void register(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(PeripheralCapability.get(), CBBlockEntities.LAUNCH_CONTROLLER.get(),
			(be, side) -> new ControllerPeripheral(be));
		event.registerBlockEntity(PeripheralCapability.get(), CBBlockEntities.TARGETING_COMPUTER.get(),
			(be, side) -> new TargetingPeripheral(be));
	}
}
