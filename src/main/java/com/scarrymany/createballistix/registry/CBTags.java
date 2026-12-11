package com.scarrymany.createballistix.registry;

import com.scarrymany.createballistix.CreateBallistix;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluid;

public class CBTags {
	public static class Items {
		public static final TagKey<Item>
			ORES_TUNGSTEN = common("ores/tungsten"),
			ORES_NITRE = common("ores/saltpeter"),
			RAW_TUNGSTEN = common("raw_materials/tungsten"),
			INGOTS_TUNGSTEN = common("ingots/tungsten"),
			INGOTS_DURALUMIN = common("ingots/duralumin"),
			PLATES_DURALUMIN = common("plates/duralumin"),
			DUSTS_SALTPETER = common("dusts/saltpeter"),
			DUSTS_NITRE = common("dusts/niter"),
			STORAGE_TUNGSTEN = common("storage_blocks/tungsten"),
			STORAGE_DURALUMIN = common("storage_blocks/duralumin"),
			STORAGE_RAW_TUNGSTEN = common("storage_blocks/raw_tungsten"),
			CRUSHED_RAW_TUNGSTEN = create("crushed_raw_materials/tungsten"),
			ROCKET_SEGMENTS = own("rocket_segments"),
			WARHEADS = own("warheads"),
			BAUXITE_STONES = own("bauxite_stones");

		private static TagKey<Item> common(String path) {
			return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
		}

		private static TagKey<Item> create(String path) {
			return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("create", path));
		}

		private static TagKey<Item> own(String path) {
			return TagKey.create(Registries.ITEM, CreateBallistix.asResource(path));
		}
	}

	public static class Blocks {
		public static final TagKey<Block>
			ORES_TUNGSTEN = common("ores/tungsten"),
			ORES_NITRE = common("ores/saltpeter"),
			STORAGE_TUNGSTEN = common("storage_blocks/tungsten"),
			STORAGE_DURALUMIN = common("storage_blocks/duralumin"),
			STORAGE_RAW_TUNGSTEN = common("storage_blocks/raw_tungsten"),
			ROCKET_SEGMENTS = own("rocket_segments"),
			/** Stops a bunker buster and survives every Ballistix blast. */
			BLAST_PROOF = own("blast_proof"),
			/** Broken by the shockwave without drops (glass, panes, leaves). */
			SHOCKWAVE_FRAGILE = own("shockwave_fragile"),
			/** Torches and candles knocked over by the pressure front. */
			SHOCKWAVE_KNOCKED = own("shockwave_knocked"),
			LAUNCH_PAD_SURFACE = own("launch_pad_surface");

		private static TagKey<Block> common(String path) {
			return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", path));
		}

		private static TagKey<Block> own(String path) {
			return TagKey.create(Registries.BLOCK, CreateBallistix.asResource(path));
		}
	}

	public static class Fluids {
		public static final TagKey<Fluid>
			ROCKET_FUEL = own("rocket_fuel"),
			PROPELLANT = own("propellant_slurry");

		private static TagKey<Fluid> own(String path) {
			return TagKey.create(Registries.FLUID, CreateBallistix.asResource(path));
		}
	}
}
