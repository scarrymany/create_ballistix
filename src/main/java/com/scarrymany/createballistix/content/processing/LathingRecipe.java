package com.scarrymany.createballistix.content.processing;

import java.util.ArrayList;
import java.util.List;

import com.scarrymany.createballistix.registry.CBRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/**
 * Nozzle Lathe recipe: up to 3 item ingredients (each one item; repeat an ingredient to need two), one output.
 * Example: 2 Tungsten Ingots + 1 Duralumin Sheet -> empty Solid Rocket Motor casing.
 */
public class LathingRecipe extends StandardProcessingRecipe<LatheInput> {
	public LathingRecipe(ProcessingRecipeParams params) {
		super(CBRecipeTypes.LATHING, params);
	}

	@Override
	public boolean matches(LatheInput input, Level level) {
		return consumption(input.items()) != null;
	}

	/**
	 * Which slot each ingredient takes its item from, or null if the input cannot pay for the recipe.
	 */
	public int[] consumption(List<ItemStack> items) {
		int[] left = new int[items.size()];
		for (int i = 0; i < items.size(); i++)
			left[i] = items.get(i).getCount();
		int[] from = new int[ingredients.size()];
		for (int k = 0; k < ingredients.size(); k++) {
			Ingredient ing = ingredients.get(k);
			int found = -1;
			for (int i = 0; i < items.size(); i++) {
				if (left[i] > 0 && ing.test(items.get(i))) {
					found = i;
					break;
				}
			}
			if (found < 0)
				return null;
			left[found]--;
			from[k] = found;
		}
		return from;
	}

	public List<Ingredient> distinctIngredients() {
		List<Ingredient> list = new ArrayList<>(ingredients);
		return list;
	}

	@Override
	protected int getMaxInputCount() {
		return 3;
	}

	@Override
	protected int getMaxOutputCount() {
		return 1;
	}

	@Override
	protected boolean canSpecifyDuration() {
		return true;
	}
}
