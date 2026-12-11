package com.scarrymany.createballistix.compat.jei;

import java.util.List;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.foundation.gui.AllGuiTextures;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * One layout for all three Ballistix processing types: inputs (and an optional fluid) on the left, an arrow, results on
 * the right, and a line of text under it (duration, heat, minimum speed).
 */
public class BallistixCategory<T extends StandardProcessingRecipe<?>> extends CreateRecipeCategory<T> {
	public interface Caption<T> {
		Component caption(T recipe);
	}

	private final Caption<T> caption;

	public BallistixCategory(Info<T> info, Caption<T> caption) {
		super(info);
		this.caption = caption;
	}

	@Override
	protected void setRecipe(IRecipeLayoutBuilder builder, T recipe, IFocusGroup focuses) {
		int x = 10;
		for (Ingredient ingredient : recipe.getIngredients()) {
			builder.addSlot(RecipeIngredientRole.INPUT, x, 14)
				.setBackground(getRenderedSlot(), -1, -1)
				.addIngredients(ingredient);
			x += 19;
		}
		if (!recipe.getFluidIngredients().isEmpty()) {
			addFluidSlot(builder, x, 14, recipe.getFluidIngredients().get(0))
				.setBackground(getRenderedSlot(), -1, -1);
		}
		List<ProcessingOutput> results = recipe.getRollableResults();
		for (int i = 0; i < results.size(); i++) {
			ProcessingOutput output = results.get(i);
			builder.addSlot(RecipeIngredientRole.OUTPUT, 131 + (i % 2) * 19, 14 + (i / 2) * 19)
				.setBackground(getRenderedSlot(output), -1, -1)
				.addItemStack(output.getStack())
				.addRichTooltipCallback(addStochasticTooltip(output));
		}
	}

	@Override
	protected void draw(T recipe, IRecipeSlotsView view, GuiGraphics graphics, double mouseX, double mouseY) {
		AllGuiTextures.JEI_ARROW.render(graphics, 92, 18);
		Component text = caption.caption(recipe).copy().withStyle(ChatFormatting.DARK_GRAY);
		graphics.drawString(Minecraft.getInstance().font, text, 10, 40, 0xFF555555, false);
	}
}
