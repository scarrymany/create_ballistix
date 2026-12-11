package com.scarrymany.createballistix.content.processing;

import com.scarrymany.createballistix.registry.CBRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;

import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * Curing Chamber recipe: one item -> one item, needs at least the given heat. The duration in the recipe is the heated
 * time; superheated burners cure three times faster (both scaled by the server config).
 */
public class CuringRecipe extends StandardProcessingRecipe<SingleRecipeInput> {
	public CuringRecipe(ProcessingRecipeParams params) {
		super(CBRecipeTypes.CURING, params);
	}

	@Override
	public boolean matches(SingleRecipeInput input, Level level) {
		return !ingredients.isEmpty() && ingredients.get(0).test(input.item());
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
	protected boolean canRequireHeat() {
		return true;
	}

	@Override
	protected boolean canSpecifyDuration() {
		return true;
	}
}
