package com.scarrymany.createballistix.registry;

import static com.scarrymany.createballistix.CreateBallistix.REGISTRATE;

import com.scarrymany.createballistix.content.drone.DroneItem;
import com.scarrymany.createballistix.content.drone.DroneTabletItem;
import com.scarrymany.createballistix.content.equipment.TargetDesignatorItem;
import com.scarrymany.createballistix.content.rocket.PackedRocketItem;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

public class CBItems {
	public static final ItemEntry<Item>
		RAW_WOLFRAMITE = ingredient("raw_wolframite"),
		CRUSHED_RAW_WOLFRAMITE = ingredient("crushed_raw_wolframite"),
		TUNGSTEN_INGOT = ingredient("tungsten_ingot"),
		TUNGSTEN_NUGGET = ingredient("tungsten_nugget"),
		DURALUMIN_INGOT = ingredient("duralumin_ingot"),
		DURALUMIN_NUGGET = ingredient("duralumin_nugget"),
		DURALUMIN_SHEET = ingredient("duralumin_sheet"),
		NITRE = ingredient("nitre"),
		ROCKET_NOZZLE_BLANK = ingredient("rocket_nozzle_blank"),
		ROCKET_NOZZLE = ingredient("rocket_nozzle");

	public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_GUIDANCE_CIRCUIT = REGISTRATE
		.item("incomplete_guidance_circuit", SequencedAssemblyItem::new)
		.register();

	public static final ItemEntry<Item> GUIDANCE_CIRCUIT = REGISTRATE.item("guidance_circuit", Item::new)
		.properties(p -> p.rarity(Rarity.UNCOMMON))
		.register();

	public static final ItemEntry<TargetDesignatorItem> TARGET_DESIGNATOR = REGISTRATE
		.item("target_designator", TargetDesignatorItem::new)
		.properties(p -> p.stacksTo(1))
		.register();

	public static final ItemEntry<DroneItem> DRONE = REGISTRATE.item("recon_drone", DroneItem::new)
		.properties(p -> p.stacksTo(1))
		.register();

	public static final ItemEntry<DroneTabletItem> DRONE_TABLET = REGISTRATE.item("drone_tablet", DroneTabletItem::new)
		.properties(p -> p.stacksTo(1))
		.register();

	/** A whole rocket picked up off its pad; no recipe, made only by sneak-wrenching a rocket on a pad. */
	public static final ItemEntry<PackedRocketItem> PACKED_ROCKET = REGISTRATE
		.item("packed_rocket", PackedRocketItem::new)
		.properties(p -> p.stacksTo(1).rarity(Rarity.UNCOMMON))
		.register();

	/** Ammunition for the Interceptor Launcher. */
	public static final ItemEntry<Item> INTERCEPTOR = REGISTRATE.item("interceptor", Item::new)
		.properties(p -> p.stacksTo(16))
		.register();

	/** What a shot-down rocket leaves behind once its pieces cool; crush it to get some metal back. */
	public static final ItemEntry<Item> ROCKET_SCRAP = REGISTRATE.item("rocket_scrap", Item::new).register();

	private static ItemEntry<Item> ingredient(String name) {
		return REGISTRATE.item(name, Item::new).register();
	}

	public static void register() {}
}
