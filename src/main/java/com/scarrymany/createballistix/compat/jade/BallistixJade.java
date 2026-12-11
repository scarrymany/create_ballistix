package com.scarrymany.createballistix.compat.jade;

import java.util.List;
import java.util.function.Function;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.launch.LaunchControllerBlock;
import com.scarrymany.createballistix.content.launch.LaunchControllerBlockEntity;
import com.scarrymany.createballistix.content.launch.RadarDishBlock;
import com.scarrymany.createballistix.content.launch.RadarDishBlockEntity;
import com.scarrymany.createballistix.content.launch.TelemetryReceiverBlock;
import com.scarrymany.createballistix.content.launch.TelemetryReceiverBlockEntity;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Shows the same status lines as the goggles for the controller, telemetry receiver and radar. */
@WailaPlugin
public class BallistixJade implements IWailaPlugin {
	@Override
	public void registerClient(IWailaClientRegistration registration) {
		registration.registerBlockComponent(provider("launch_controller", LaunchControllerBlockEntity.class,
			LaunchControllerBlockEntity::describe), LaunchControllerBlock.class);
		registration.registerBlockComponent(provider("telemetry_receiver", TelemetryReceiverBlockEntity.class,
			be -> TelemetryReceiverBlockEntity.describe(be.getTelemetry())), TelemetryReceiverBlock.class);
		registration.registerBlockComponent(provider("radar_dish", RadarDishBlockEntity.class,
			RadarDishBlockEntity::describe), RadarDishBlock.class);
	}

	private static <T extends BlockEntity> IBlockComponentProvider provider(String name, Class<T> type,
																		   Function<T, List<Component>> lines) {
		ResourceLocation uid = CreateBallistix.asResource(name);
		return new IBlockComponentProvider() {
			@Override
			public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
				BlockEntity be = accessor.getBlockEntity();
				if (type.isInstance(be))
					lines.apply(type.cast(be)).forEach(tooltip::add);
			}

			@Override
			public ResourceLocation getUid() {
				return uid;
			}
		};
	}
}
