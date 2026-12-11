package com.scarrymany.createballistix.registry;

import com.mojang.serialization.Codec;
import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.drone.DroneData;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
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

	/** Channel, charge and warhead of a drone in item form. */
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<DroneData>> DRONE =
		REGISTER.registerComponentType("drone", b -> b.persistent(DroneData.CODEC)
			.networkSynchronized(DroneData.STREAM_CODEC));

	/** Channel a Drone Tablet is tuned to. */
	public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TABLET_CHANNEL =
		REGISTER.registerComponentType("tablet_channel", b -> b.persistent(Codec.INT)
			.networkSynchronized(ByteBufCodecs.VAR_INT));

	public static void register(IEventBus modBus) {
		REGISTER.register(modBus);
	}
}
