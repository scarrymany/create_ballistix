package com.scarrymany.createballistix.content.machines.curing;

import java.util.List;
import java.util.Optional;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.processing.CuringRecipe;
import com.scarrymany.createballistix.registry.CBParticles;
import com.scarrymany.createballistix.registry.CBRecipeTypes;
import com.scarrymany.createballistix.registry.CBSounds;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public class CuringChamberBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
	public static final int SLOTS = 4;

	final Inventory inventory = new Inventory();
	private final int[] progress = new int[SLOTS];
	private HeatLevel heat = HeatLevel.NONE;

	public CuringChamberBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		setLazyTickRate(10);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	public IItemHandler getItemHandler() {
		return inventory;
	}

	private Optional<RecipeHolder<CuringRecipe>> recipeFor(ItemStack stack) {
		if (level == null || stack.isEmpty())
			return Optional.empty();
		return CBRecipeTypes.CURING.find(new SingleRecipeInput(stack), level);
	}

	public HeatLevel getHeat() {
		return heat;
	}

	@Override
	public void lazyTick() {
		super.lazyTick();
		heat = BlazeBurnerBlock.getHeatLevelOf(level.getBlockState(worldPosition.below()));
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null)
			return;
		boolean working = false;
		for (int slot = 0; slot < SLOTS; slot++) {
			ItemStack stack = inventory.getStackInSlot(slot);
			Optional<RecipeHolder<CuringRecipe>> holder = recipeFor(stack);
			if (holder.isEmpty()) {
				progress[slot] = 0;
				continue;
			}
			CuringRecipe recipe = holder.get().value();
			if (!recipe.getRequiredHeat().testBlazeBurner(heat) || heat == HeatLevel.NONE || heat == HeatLevel.SMOULDERING)
				continue;
			working = true;
			if (level.isClientSide)
				continue;
			progress[slot]++;
			if (progress[slot] >= requiredTicks(recipe)) {
				ItemStack result = recipe.rollResults(level.random).stream().findFirst().orElse(ItemStack.EMPTY);
				inventory.setStackInSlot(slot, result);
				progress[slot] = 0;
				level.playSound(null, worldPosition, CBSounds.CURING_HISS.get(), SoundSource.BLOCKS, 0.6f, 1.1f);
				notifyUpdate();
			}
		}
		BlockState state = getBlockState();
		if (!level.isClientSide && state.getValue(CuringChamberBlock.LIT) != working)
			level.setBlock(worldPosition, state.setValue(CuringChamberBlock.LIT, working), 3);
		if (level.isClientSide && working && level.random.nextInt(6) == 0)
			level.addParticle(CBParticles.CURING_GLOW.get(), worldPosition.getX() + 0.2 + level.random.nextDouble() * 0.6,
				worldPosition.getY() + 1.9, worldPosition.getZ() + 0.2 + level.random.nextDouble() * 0.6, 0, 0.02, 0);
	}

	private int requiredTicks(CuringRecipe recipe) {
		int heated = CBConfigs.server().curingTicksHeated.get();
		int superheated = CBConfigs.server().curingTicksSuperheated.get();
		double scale = recipe.getProcessingDuration() > 0 ? recipe.getProcessingDuration() / 1200.0 : 1;
		return (int) Math.max(1, (heat == HeatLevel.SEETHING ? superheated : heated) * scale);
	}

	public float progressOf(int slot) {
		Optional<RecipeHolder<CuringRecipe>> holder = recipeFor(inventory.getStackInSlot(slot));
		return holder.map(h -> progress[slot] / (float) requiredTicks(h.value())).orElse(0f);
	}

	@Override
	public void destroy() {
		super.destroy();
		for (int i = 0; i < SLOTS; i++)
			Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
				inventory.getStackInSlot(i));
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.put("Inventory", inventory.serializeNBT(registries));
		tag.putIntArray("Progress", progress);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		inventory.deserializeNBT(registries, tag.getCompound("Inventory"));
		int[] p = tag.getIntArray("Progress");
		System.arraycopy(p, 0, progress, 0, Math.min(p.length, SLOTS));
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		CreateBallistix.lang().translate("gui.goggles.curing_chamber").forGoggles(tooltip);
		if (heat == HeatLevel.NONE || heat == HeatLevel.SMOULDERING)
			CreateBallistix.lang().translate("gui.goggles.requires_heat").style(ChatFormatting.RED).forGoggles(tooltip, 1);
		else
			CreateBallistix.lang().translate(heat == HeatLevel.SEETHING ? "gui.goggles.superheated" : "gui.goggles.heated")
				.style(heat == HeatLevel.SEETHING ? ChatFormatting.AQUA : ChatFormatting.GOLD).forGoggles(tooltip, 1);
		for (int i = 0; i < SLOTS; i++) {
			ItemStack s = inventory.getStackInSlot(i);
			if (s.isEmpty())
				continue;
			int pct = (int) (progressOf(i) * 100);
			CreateBallistix.lang().add(s.getHoverName().copy()).text(recipeFor(s).isPresent() ? " " + pct + "%" : " ✔")
				.style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		}
		return true;
	}

	/** Four single-item slots. Anything with a curing recipe can go in; only finished items come out. */
	class Inventory extends ItemStackHandler {
		Inventory() {
			super(SLOTS);
		}

		@Override
		public int getSlotLimit(int slot) {
			return 1;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return recipeFor(stack).isPresent();
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			if (recipeFor(getStackInSlot(slot)).isPresent())
				return ItemStack.EMPTY;
			return super.extractItem(slot, amount, simulate);
		}

		@Override
		protected void onContentsChanged(int slot) {
			progress[slot] = 0;
			setChanged();
			if (level != null && !level.isClientSide)
				sendData();
		}

		ItemStack insert(ItemStack stack, boolean simulate) {
			ItemStack rest = stack;
			for (int i = 0; i < SLOTS && !rest.isEmpty(); i++)
				rest = insertItem(i, rest, simulate);
			return rest;
		}

		ItemStack takeAny() {
			for (int i = SLOTS - 1; i >= 0; i--) {
				ItemStack s = getStackInSlot(i);
				if (!s.isEmpty()) {
					setStackInSlot(i, ItemStack.EMPTY);
					return s;
				}
			}
			return ItemStack.EMPTY;
		}

		int filledSlots() {
			int n = 0;
			for (int i = 0; i < SLOTS; i++)
				if (!getStackInSlot(i).isEmpty())
					n++;
			return n;
		}
	}
}
