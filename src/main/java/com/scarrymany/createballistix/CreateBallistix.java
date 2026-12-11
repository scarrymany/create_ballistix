package com.scarrymany.createballistix;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.data.CBDatagen;
import com.scarrymany.createballistix.network.CBPackets;
import com.scarrymany.createballistix.registry.CBBlockEntities;
import com.scarrymany.createballistix.registry.CBBlocks;
import com.scarrymany.createballistix.registry.CBCapabilities;
import com.scarrymany.createballistix.registry.CBCreativeTabs;
import com.scarrymany.createballistix.registry.CBDataComponents;
import com.scarrymany.createballistix.registry.CBDisplaySources;
import com.scarrymany.createballistix.registry.CBEntities;
import com.scarrymany.createballistix.registry.CBFluids;
import com.scarrymany.createballistix.registry.CBGameRules;
import com.scarrymany.createballistix.registry.CBItems;
import com.scarrymany.createballistix.registry.CBParticles;
import com.scarrymany.createballistix.registry.CBRecipeTypes;
import com.scarrymany.createballistix.registry.CBSounds;
import com.scarrymany.createballistix.registry.CBStress;
import com.scarrymany.createballistix.physics.RocketChunkLoading;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;

import net.createmod.catnip.lang.FontHelper;
import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;

@Mod(CreateBallistix.MOD_ID)
public class CreateBallistix {
	public static final String MOD_ID = "create_ballistix";
	public static final String NAME = "Create: Ballistix";
	public static final Logger LOGGER = LogUtils.getLogger();

	public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(MOD_ID)
		.defaultCreativeTab((ResourceKey<CreativeModeTab>) null)
		.setTooltipModifierFactory(item -> new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
			.andThen(TooltipModifier.mapNull(KineticStats.create(item))));

	public CreateBallistix(IEventBus modBus, ModContainer container) {
		REGISTRATE.registerEventListeners(modBus);

		CBCreativeTabs.register(modBus);
		REGISTRATE.setCreativeTab(CBCreativeTabs.MAIN);

		CBSounds.register(modBus);
		CBParticles.register(modBus);
		CBDataComponents.register(modBus);
		CBDisplaySources.register();
		CBBlocks.register();
		CBItems.register();
		CBFluids.register();
		CBBlockEntities.register();
		CBEntities.register();
		CBRecipeTypes.register(modBus);
		CBGameRules.register();
		CBConfigs.register(container);

		modBus.addListener(CreateBallistix::commonSetup);
		modBus.addListener(CBPackets::register);
		modBus.addListener(CBCapabilities::register);
		modBus.addListener(EventPriority.HIGHEST, CBDatagen::gatherDataHighPriority);
		modBus.addListener(EventPriority.LOWEST, CBDatagen::gatherData);
		RocketChunkLoading.register(modBus);
	}

	private static void commonSetup(FMLCommonSetupEvent event) {
		event.enqueueWork(CBStress::register);
	}

	public static ResourceLocation asResource(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	public static LangBuilder lang() {
		return new LangBuilder(MOD_ID);
	}

	public static <T> ResourceKey<T> key(ResourceKey<? extends net.minecraft.core.Registry<T>> registry, String path) {
		return ResourceKey.create(registry, asResource(path));
	}
}
