package com.scarrymany.createballistix.compat.ponder;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.registry.CBBlocks;
import com.scarrymany.createballistix.registry.CBItems;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;

import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/**
 * Ponder scenes. Scene text lives in {@link CBPonderScenes}; the English, Russian and Ukrainian lang entries are produced
 * from that file by tools/gen_resources.py, so the text in code and in the lang files cannot drift apart.
 */
public class CBPonderPlugin implements PonderPlugin {
	public static final ResourceLocation ROCKETRY = CreateBallistix.asResource("rocketry");

	@Override
	public String getModId() {
		return CreateBallistix.MOD_ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		PonderSceneRegistrationHelper<ItemProviderEntry<?, ?>> h = helper.withKeyFunction(RegistryEntry::getId);
		h.forComponents(CBBlocks.PROPELLANT_CASTER)
			.addStoryBoard("propellant_caster", CBPonderScenes::caster, ROCKETRY);
		h.forComponents(CBBlocks.CURING_CHAMBER, CBBlocks.SOLID_ROCKET_MOTOR)
			.addStoryBoard("curing_chamber", CBPonderScenes::curing, ROCKETRY);
		h.forComponents(CBBlocks.NOZZLE_LATHE)
			.addStoryBoard("nozzle_lathe", CBPonderScenes::lathe, ROCKETRY);
		h.forComponents(CBBlocks.LAUNCH_PAD, CBBlocks.LIQUID_FUEL_TANK, CBBlocks.LIQUID_ROCKET_ENGINE, CBBlocks.NOSE_CONE,
				CBBlocks.HE_WARHEAD, CBBlocks.INCENDIARY_WARHEAD, CBBlocks.CLUSTER_WARHEAD, CBBlocks.BUNKER_BUSTER_WARHEAD,
				CBBlocks.MINING_CHARGE_WARHEAD, CBBlocks.GUIDANCE_MODULE, CBBlocks.FIN_SECTION, CBBlocks.STAGE_SEPARATOR,
				CBBlocks.UMBILICAL_MAST, CBBlocks.LAUNCH_RAIL)
			.addStoryBoard("launch_site", CBPonderScenes::assembly, ROCKETRY);
		h.forComponents(CBBlocks.LAUNCH_CONTROLLER, CBBlocks.LAUNCH_CLAMP, CBBlocks.WARNING_SIREN, CBBlocks.BLAST_DEFLECTOR)
			.addStoryBoard("launch_site", CBPonderScenes::launch, ROCKETRY);
		h.forComponents(CBBlocks.TARGETING_COMPUTER, CBItems.TARGET_DESIGNATOR, CBBlocks.TELEMETRY_RECEIVER,
				CBBlocks.RADAR_DISH)
			.addStoryBoard("electronics", CBPonderScenes::electronics, ROCKETRY);
		h.forComponents(CBBlocks.SILO_HATCH)
			.addStoryBoard("silo_hatch", CBPonderScenes::hatch, ROCKETRY);
		h.forComponents(CBBlocks.AIR_DEFENCE_CONSOLE, CBBlocks.INTERCEPTOR_LAUNCHER, CBItems.INTERCEPTOR,
				CBBlocks.DECOY_DISPENSER)
			.addStoryBoard("air_defence", CBPonderScenes::airDefence, ROCKETRY);
	}

	@Override
	public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
		helper.registerTag(ROCKETRY)
			.addToIndex()
			.item(CBBlocks.HE_WARHEAD.get(), true, false)
			.title("Rocketry")
			.description("Building, fuelling, aiming and launching rockets")
			.register();
		PonderTagRegistrationHelper<RegistryEntry<?, ?>> h = helper.withKeyFunction(RegistryEntry::getId);
		h.addToTag(ROCKETRY)
			.add(CBBlocks.PROPELLANT_CASTER)
			.add(CBBlocks.CURING_CHAMBER)
			.add(CBBlocks.NOZZLE_LATHE)
			.add(CBBlocks.LAUNCH_PAD)
			.add(CBBlocks.LAUNCH_CONTROLLER)
			.add(CBBlocks.TARGETING_COMPUTER)
			.add(CBItems.TARGET_DESIGNATOR)
			.add(CBBlocks.RADAR_DISH)
			.add(CBBlocks.SILO_HATCH)
			.add(CBBlocks.AIR_DEFENCE_CONSOLE)
			.add(CBBlocks.INTERCEPTOR_LAUNCHER);
	}
}
