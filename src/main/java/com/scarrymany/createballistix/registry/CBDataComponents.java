package com.scarrymany.createballistix.registry;

import com.scarrymany.createballistix.CreateBallistix;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class CBDataComponents {
	private static final DeferredRegister.DataComponents REGISTER =
		DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CreateBallistix.MOD_ID);

	/** Target stored on a Target Designator. */
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> DESIGNATED_TARGET =
		REGISTER.registerComponentType("designated_target", b -> b.persistent(GlobalPos.CODEC)
			.networkSynchronized(GlobalPos.STREAM_CODEC));

	public static void register(IEventBus modBus) {
		REGISTER.register(modBus);
	}
}
