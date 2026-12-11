package com.scarrymany.createballistix.content.machines.lathe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.processing.LatheInput;
import com.scarrymany.createballistix.content.processing.LathingRecipe;
import com.scarrymany.createballistix.registry.CBParticles;
import com.scarrymany.createballistix.registry.CBRecipeTypes;
import com.scarrymany.createballistix.registry.CBSounds;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;

public class NozzleLatheBlockEntity extends KineticBlockEntity {
	final ItemStackHandler inputs = new ItemStackHandler(3) {
		@Override
		protected void onContentsChanged(int slot) {
			changed();
		}
	};
	final ItemStackHandler output = new ItemStackHandler(1) {
		@Override
		protected void onContentsChanged(int slot) {
			changed();
		}
	};
	private final IItemHandler capability = new LatheItemHandler();

	float progress;
	private int soundCooldown;

	public NozzleLatheBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
	}

	private void changed() {
		setChanged();
		if (level != null && !level.isClientSide)
			sendData();
	}

	public IItemHandler getItemHandler(Direction side) {
		return capability;
	}

	List<ItemStack> inputList() {
		List<ItemStack> list = new ArrayList<>();
		for (int i = 0; i < inputs.getSlots(); i++)
			list.add(inputs.getStackInSlot(i));
		return list;
	}

	Optional<RecipeHolder<LathingRecipe>> findRecipe() {
		if (level == null)
			return Optional.empty();
		return CBRecipeTypes.LATHING.find(new LatheInput(inputList()), level);
	}

	public boolean isFastEnough() {
		return Math.abs(getSpeed()) >= CBConfigs.server().latheMinRpm.get();
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		Optional<RecipeHolder<LathingRecipe>> holder = findRecipe();
		if (holder.isEmpty() || !isFastEnough()) {
			progress = 0;
			return;
		}
		LathingRecipe recipe = holder.get().value();
		ItemStack result = recipe.getResultItem(level.registryAccess());
		if (!output.insertItem(0, result.copy(), true).isEmpty())
			return;

		int base = recipe.getProcessingDuration() > 0 ? recipe.getProcessingDuration() : CBConfigs.server().latheBaseTicks.get();
		float rate = Math.abs(getSpeed()) / 64f / base;
		progress += rate;

		if (level.isClientSide) {
			spawnSparks();
			return;
		}
		if (--soundCooldown <= 0) {
			soundCooldown = 20;
			level.playSound(null, worldPosition, CBSounds.LATHE_CUT.get(), SoundSource.BLOCKS, 0.4f,
				0.8f + Math.min(0.6f, Math.abs(getSpeed()) / 256f));
		}
		if (progress < 1)
			return;
		progress = 0;
		int[] from = recipe.consumption(inputList());
		if (from == null)
			return;
		for (int slot : from)
			inputs.extractItem(slot, 1, false);
		for (ItemStack out : recipe.rollResults(level.random))
			output.insertItem(0, out, false);
		notifyUpdate();
	}

	private void spawnSparks() {
		if (level.random.nextInt(3) != 0)
			return;
		Vec3 c = Vec3.atCenterOf(worldPosition).add(0, 0.15, 0);
		level.addParticle(CBParticles.SPARK.get(), c.x, c.y, c.z, (level.random.nextDouble() - 0.5) * 0.3,
			level.random.nextDouble() * 0.25, (level.random.nextDouble() - 0.5) * 0.3);
	}

	/** First item on the spindle, drawn by the renderer. */
	public ItemStack displayedItem() {
		if (!output.getStackInSlot(0).isEmpty())
			return output.getStackInSlot(0);
		for (int i = 0; i < inputs.getSlots(); i++)
			if (!inputs.getStackInSlot(i).isEmpty())
				return inputs.getStackInSlot(i);
		return ItemStack.EMPTY;
	}

	public ItemStack insertInput(ItemStack stack, boolean simulate) {
		ItemStack rest = stack;
		for (int i = 0; i < inputs.getSlots() && !rest.isEmpty(); i++)
			if (inputs.getStackInSlot(i).isEmpty() || ItemStack.isSameItemSameComponents(inputs.getStackInSlot(i), rest))
				rest = inputs.insertItem(i, rest, simulate);
		for (int i = 0; i < inputs.getSlots() && !rest.isEmpty(); i++)
			rest = inputs.insertItem(i, rest, simulate);
		return rest;
	}

	public ItemStack takeAll() {
		ItemStack out = output.extractItem(0, 64, false);
		if (!out.isEmpty())
			return out;
		for (int i = inputs.getSlots() - 1; i >= 0; i--) {
			ItemStack s = inputs.extractItem(i, 64, false);
			if (!s.isEmpty())
				return s;
		}
		return ItemStack.EMPTY;
	}

	@Override
	public void destroy() {
		super.destroy();
		for (int i = 0; i < inputs.getSlots(); i++)
			Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), inputs.getStackInSlot(i));
		Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), output.getStackInSlot(0));
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.put("Inputs", inputs.serializeNBT(registries));
		tag.put("Output", output.serializeNBT(registries));
		tag.putFloat("Progress", progress);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		inputs.deserializeNBT(registries, tag.getCompound("Inputs"));
		output.deserializeNBT(registries, tag.getCompound("Output"));
		progress = tag.getFloat("Progress");
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		CreateBallistix.lang().translate("gui.goggles.lathe").forGoggles(tooltip);
		if (getSpeed() != 0 && !isFastEnough())
			CreateBallistix.lang().translate("gui.goggles.too_slow", CBConfigs.server().latheMinRpm.get())
				.style(ChatFormatting.RED).forGoggles(tooltip, 1);
		if (progress > 0)
			CreateBallistix.lang().translate("gui.goggles.progress", (int) (progress * 100)).style(ChatFormatting.AQUA)
				.forGoggles(tooltip, 1);
		return true;
	}

	/** Funnels and chutes insert into the inputs and pull from the output. */
	private class LatheItemHandler extends CombinedInvWrapper {
		LatheItemHandler() {
			super(inputs, output);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			if (slot >= inputs.getSlots())
				return stack;
			return super.insertItem(slot, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			if (slot < inputs.getSlots())
				return ItemStack.EMPTY;
			return super.extractItem(slot, amount, simulate);
		}
	}
}
