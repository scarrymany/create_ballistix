package com.scarrymany.createballistix.registry;

import static com.scarrymany.createballistix.CreateBallistix.REGISTRATE;

import java.util.function.Consumer;

import com.scarrymany.createballistix.CreateBallistix;
import com.tterrag.registrate.util.entry.FluidEntry;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;

/** Rocket Fuel and Propellant Slurry. Both can be placed, like Create's honey and chocolate. */
public final class CBFluids {
	public static final FluidEntry<BaseFlowingFluid.Flowing> ROCKET_FUEL =
		REGISTRATE.fluid("rocket_fuel", stillTexture("rocket_fuel"), flowTexture("rocket_fuel"), TexturedFluidType::new)
			.properties(b -> b.viscosity(800).density(800).temperature(300).lightLevel(2))
			.fluidProperties(p -> p.levelDecreasePerBlock(1).tickRate(5).slopeFindDistance(4).explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block().build()
			.bucket().build()
			.register();

	public static final FluidEntry<BaseFlowingFluid.Flowing> PROPELLANT_SLURRY =
		REGISTRATE.fluid("propellant_slurry", stillTexture("propellant_slurry"), flowTexture("propellant_slurry"),
				TexturedFluidType::new)
			.properties(b -> b.viscosity(3000).density(1700))
			.fluidProperties(p -> p.levelDecreasePerBlock(2).tickRate(30).slopeFindDistance(2).explosionResistance(100f))
			.source(BaseFlowingFluid.Source::new)
			.block().build()
			.bucket().build()
			.register();

	public static void register() {}

	private CBFluids() {}

	// Textures live under block/ (already in the block atlas), not Create's default fluid/ folder.
	private static ResourceLocation stillTexture(String name) {
		return CreateBallistix.asResource("block/" + name + "_still");
	}

	private static ResourceLocation flowTexture(String name) {
		return CreateBallistix.asResource("block/" + name + "_flow");
	}

	/** Untinted fluid using its own still/flow textures (block/<name>_still|_flow). */
	public static class TexturedFluidType extends FluidType {
		private final ResourceLocation still;
		private final ResourceLocation flow;

		public TexturedFluidType(Properties properties, ResourceLocation still, ResourceLocation flow) {
			super(properties);
			this.still = still;
			this.flow = flow;
		}

		@Override
		@SuppressWarnings("removal")
		public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
			consumer.accept(new IClientFluidTypeExtensions() {
				@Override
				public ResourceLocation getStillTexture() {
					return still;
				}

				@Override
				public ResourceLocation getFlowingTexture() {
					return flow;
				}
			});
		}
	}
}
