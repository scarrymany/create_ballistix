package com.scarrymany.createballistix.compat.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.processing.CastingRecipe;
import com.scarrymany.createballistix.content.processing.CuringRecipe;
import com.scarrymany.createballistix.content.processing.LathingRecipe;
import com.scarrymany.createballistix.registry.CBBlocks;
import com.scarrymany.createballistix.registry.CBItems;
import com.scarrymany.createballistix.registry.CBRecipeTypes;
import com.simibubi.create.compat.jei.DoubleItemIcon;
import com.simibubi.create.compat.jei.EmptyBackground;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory.Info;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;

/** JEI categories for lathing, casting and curing. EMI shows them too through its JEI plugin support. */
@JeiPlugin
public class BallistixJEI implements IModPlugin {
	private static final ResourceLocation ID = CreateBallistix.asResource("jei_plugin");
	private final List<BallistixCategory<?>> categories = new ArrayList<>();

	@Override
	public ResourceLocation getPluginUid() {
		return ID;
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		categories.clear();
		categories.add(category("lathing", CBRecipeTypes.LATHING, LathingRecipe.class,
			() -> CBBlocks.NOZZLE_LATHE.asStack(), () -> CBItems.ROCKET_NOZZLE.asStack(),
			r -> lang("jei.lathing.caption", r.getProcessingDuration() / 20f)));
		categories.add(category("casting", CBRecipeTypes.CASTING, CastingRecipe.class,
			() -> CBBlocks.PROPELLANT_CASTER.asStack(), () -> CBBlocks.SOLID_ROCKET_MOTOR.asStack(),
			r -> lang("jei.casting.caption", r.requiredFluid())));
		categories.add(category("curing", CBRecipeTypes.CURING, CuringRecipe.class,
			() -> CBBlocks.CURING_CHAMBER.asStack(), () -> CBBlocks.SOLID_ROCKET_MOTOR.asStack(),
			r -> lang("jei.curing.caption", r.getProcessingDuration() / 20)));
		registration.addRecipeCategories(categories.toArray(BallistixCategory[]::new));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		categories.forEach(c -> c.registerRecipes(registration));
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		categories.forEach(c -> c.registerCatalysts(registration));
	}

	private static Component lang(String key, Object... args) {
		return CreateBallistix.lang().translate(key, args).component();
	}

	private static <I extends RecipeInput, T extends StandardProcessingRecipe<I>> BallistixCategory<T> category(
		String name, CBRecipeTypes type, Class<T> cls, Supplier<ItemStack> machine, Supplier<ItemStack> product,
		BallistixCategory.Caption<T> caption) {
		@SuppressWarnings({"unchecked", "rawtypes"})
		RecipeType<RecipeHolder<T>> jeiType = (RecipeType) RecipeType.create(CreateBallistix.MOD_ID, name, RecipeHolder.class);
		Supplier<List<RecipeHolder<T>>> recipes = () -> {
			var level = Minecraft.getInstance().level;
			if (level == null)
				return List.of();
			net.minecraft.world.item.crafting.RecipeType<T> mcType = type.getType();
			return level.getRecipeManager().getAllRecipesFor(mcType);
		};
		Info<T> info = new Info<>(jeiType, Component.translatable(CreateBallistix.MOD_ID + ".recipe." + name),
			new EmptyBackground(177, 52), new DoubleItemIcon(machine, product), recipes, List.of(machine));
		return new BallistixCategory<>(info, caption);
	}
}
