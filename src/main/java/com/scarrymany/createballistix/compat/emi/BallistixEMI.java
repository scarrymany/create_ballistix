package com.scarrymany.createballistix.compat.emi;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.processing.CastingRecipe;
import com.scarrymany.createballistix.content.processing.CuringRecipe;
import com.scarrymany.createballistix.content.processing.LatheInput;
import com.scarrymany.createballistix.content.processing.LathingRecipe;
import com.scarrymany.createballistix.registry.CBBlocks;
import com.scarrymany.createballistix.registry.CBRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;

import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Native EMI categories for lathing, casting and curing, with the same layout and captions as the JEI ones. EMI finds
 * this class by its annotation, so nothing here is loaded when EMI is absent. With a native plugin present, EMI's JEI
 * bridge skips the JEI categories of this mod, so recipes are not listed twice.
 */
@EmiEntrypoint
public class BallistixEMI implements EmiPlugin {
	@Override
	public void register(EmiRegistry registry) {
		RecipeType<LathingRecipe> lathing = CBRecipeTypes.LATHING.getType();
		RecipeType<CastingRecipe> casting = CBRecipeTypes.CASTING.getType();
		RecipeType<CuringRecipe> curing = CBRecipeTypes.CURING.getType();
		BallistixEMI.<LatheInput, LathingRecipe>add(registry, "lathing", lathing, CBBlocks.NOZZLE_LATHE::asStack,
			r -> lang("jei.lathing.caption", r.getProcessingDuration() / 20f));
		BallistixEMI.<SingleRecipeInput, CastingRecipe>add(registry, "casting", casting,
			CBBlocks.PROPELLANT_CASTER::asStack, r -> lang("jei.casting.caption", r.requiredFluid()));
		BallistixEMI.<SingleRecipeInput, CuringRecipe>add(registry, "curing", curing, CBBlocks.CURING_CHAMBER::asStack,
			r -> lang("jei.curing.caption", r.getProcessingDuration() / 20));
	}

	private static <I extends RecipeInput, T extends StandardProcessingRecipe<I>> void add(EmiRegistry registry, String name,
		RecipeType<T> type, Supplier<ItemStack> machine, Function<T, Component> caption) {
		ResourceLocation id = CreateBallistix.asResource(name);
		EmiStack workstation = EmiStack.of(machine.get());
		EmiRecipeCategory category = new EmiRecipeCategory(id, workstation) {
			@Override
			public Component getName() {
				return Component.translatable(CreateBallistix.MOD_ID + ".recipe." + name);
			}
		};
		registry.addCategory(category);
		registry.addWorkstation(category, workstation);
		for (RecipeHolder<T> holder : registry.getRecipeManager().getAllRecipesFor(type))
			registry.addRecipe(new ProcessingEmiRecipe<>(category, holder, caption));
	}

	private static Component lang(String key, Object... args) {
		return CreateBallistix.lang().translate(key, args).component();
	}

	/** Inputs on the left, an arrow, results on the right and a caption underneath; 140 x 46. */
	static class ProcessingEmiRecipe<T extends StandardProcessingRecipe<?>> extends BasicEmiRecipe {
		private final Component caption;

		ProcessingEmiRecipe(EmiRecipeCategory category, RecipeHolder<T> holder, Function<T, Component> caption) {
			super(category, holder.id(), 140, 46);
			T recipe = holder.value();
			for (Ingredient ingredient : recipe.getIngredients())
				inputs.add(EmiIngredient.of(ingredient));
			for (SizedFluidIngredient fluid : recipe.getFluidIngredients())
				inputs.add(fluid(fluid));
			for (ProcessingOutput output : recipe.getRollableResults()) {
				EmiStack stack = EmiStack.of(output.getStack());
				if (output.getChance() < 1)
					stack.setChance(output.getChance());
				outputs.add(stack);
			}
			this.caption = caption.apply(recipe).copy().withStyle(ChatFormatting.DARK_GRAY);
		}

		private static EmiIngredient fluid(SizedFluidIngredient ingredient) {
			List<EmiIngredient> stacks = new ArrayList<>();
			for (FluidStack fs : ingredient.getFluids())
				stacks.add(EmiStack.of(fs.getFluid(), fs.getComponentsPatch(), ingredient.amount()));
			return EmiIngredient.of(stacks, ingredient.amount());
		}

		@Override
		public void addWidgets(WidgetHolder widgets) {
			int x = 0;
			for (EmiIngredient input : inputs) {
				widgets.addSlot(input, x, 4);
				x += 19;
			}
			widgets.addTexture(EmiTexture.EMPTY_ARROW, 72, 5);
			for (int i = 0; i < outputs.size(); i++)
				widgets.addSlot(outputs.get(i), 102 + (i % 2) * 19, 4 + (i / 2) * 19).recipeContext(this);
			widgets.addText(caption, 0, 34, 0xFF555555, false);
		}
	}
}
