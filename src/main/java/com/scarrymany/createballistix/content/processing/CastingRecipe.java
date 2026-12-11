package com.scarrymany.createballistix.content.processing;

import com.scarrymany.createballistix.registry.CBRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;

import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/** Propellant Caster recipe: one item + one fluid -> one item. Like Create's filling, but done by the caster. */
public class CastingRecipe extends StandardProcessingRecipe<SingleRecipeInput> {
	public CastingRecipe(ProcessingRecipeParams params) {
		super(CBRecipeTypes.CASTING, params);
	}

	@Override
	public boolean matches(SingleRecipeInput input, Level level) {
		return !ingredients.isEmpty() && ingredients.get(0).test(input.item());
	}

	public boolean matchesFluid(FluidStack fluid) {
		if (fluidIngredients.isEmpty())
			return true;
		SizedFluidIngredient ing = fluidIngredients.get(0);
		return ing.ingredient().test(fluid) && fluid.getAmount() >= ing.amount();
	}

	public boolean acceptsFluid(FluidStack fluid) {
		return fluidIngredients.isEmpty() || fluidIngredients.get(0).ingredient().test(fluid);
	}

	public int requiredFluid() {
		return fluidIngredients.isEmpty() ? 0 : fluidIngredients.get(0).amount();
	}

	@Override
	protected int getMaxInputCount() {
		return 1;
	}

	@Override
	protected int getMaxOutputCount() {
		return 1;
	}

	@Override
	protected int getMaxFluidInputCount() {
		return 1;
	}

	@Override
	protected boolean canSpecifyDuration() {
		return true;
	}
}
