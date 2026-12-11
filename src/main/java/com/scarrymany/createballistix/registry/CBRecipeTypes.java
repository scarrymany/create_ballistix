package com.scarrymany.createballistix.registry;

import java.util.Optional;
import java.util.function.Supplier;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.content.processing.CastingRecipe;
import com.scarrymany.createballistix.content.processing.CuringRecipe;
import com.scarrymany.createballistix.content.processing.LathingRecipe;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Ballistix processing recipe types; all use Create's standard processing recipe JSON format. */
public enum CBRecipeTypes implements IRecipeTypeInfo {
	LATHING(LathingRecipe::new),
	CASTING(CastingRecipe::new),
	CURING(CuringRecipe::new);

	private final ResourceLocation id;
	private final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<?>> serializer;
	private final DeferredHolder<RecipeType<?>, RecipeType<?>> type;

	CBRecipeTypes(StandardProcessingRecipe.Factory<?> factory) {
		String name = name().toLowerCase(java.util.Locale.ROOT);
		id = CreateBallistix.asResource(name);
		Supplier<RecipeSerializer<?>> s = () -> new StandardProcessingRecipe.Serializer<>(factory);
		serializer = Registers.SERIALIZERS.register(name, s);
		type = Registers.TYPES.register(name, () -> RecipeType.simple(id));
	}

	public static void register(IEventBus modBus) {
		Registers.SERIALIZERS.register(modBus);
		Registers.TYPES.register(modBus);
	}

	@Override
	public ResourceLocation getId() {
		return id;
	}

	@SuppressWarnings("unchecked")
	@Override
	public <T extends RecipeSerializer<?>> T getSerializer() {
		return (T) serializer.get();
	}

	@SuppressWarnings("unchecked")
	@Override
	public <I extends RecipeInput, R extends Recipe<I>> RecipeType<R> getType() {
		return (RecipeType<R>) type.get();
	}

	public <I extends RecipeInput, R extends Recipe<I>> Optional<RecipeHolder<R>> find(I input, Level level) {
		return level.getRecipeManager().getRecipeFor(getType(), input, level);
	}

	private static class Registers {
		private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
			DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, CreateBallistix.MOD_ID);
		private static final DeferredRegister<RecipeType<?>> TYPES =
			DeferredRegister.create(Registries.RECIPE_TYPE, CreateBallistix.MOD_ID);
	}
}
