package com.scarrymany.createballistix.registry;

import com.scarrymany.createballistix.CreateBallistix;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.tterrag.registrate.util.entry.RegistryEntry;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class CBCreativeTabs {
	private static final DeferredRegister<CreativeModeTab> REGISTER =
		DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateBallistix.MOD_ID);

	private static final ResourceKey<CreativeModeTab> CREATE_PALETTES =
		ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath("create", "palettes"));

	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = REGISTER.register("main",
		() -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup." + CreateBallistix.MOD_ID + ".main"))
			.withTabsBefore(CREATE_PALETTES)
			.icon(() -> CBBlocks.HE_WARHEAD.asStack())
			.displayItems((params, output) -> {
				for (RegistryEntry<Item, Item> entry : CreateBallistix.REGISTRATE.getAll(Registries.ITEM)) {
					Item item = entry.get();
					// transitional items of sequenced assembly are hidden like in Create
					if (item instanceof SequencedAssemblyItem)
						continue;
					output.accept(item);
				}
			})
			.build());

	public static void register(IEventBus modBus) {
		REGISTER.register(modBus);
	}
}
