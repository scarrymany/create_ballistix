package com.scarrymany.createballistix.content.machines.caster;

import static com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult.HOLD;
import static com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult.PASS;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;
import com.scarrymany.createballistix.content.processing.CastingRecipe;
import com.scarrymany.createballistix.content.rocket.SolidRocketMotorBlock;
import com.scarrymany.createballistix.registry.CBBlocks;
import com.scarrymany.createballistix.registry.CBParticles;
import com.scarrymany.createballistix.registry.CBRecipeTypes;
import com.scarrymany.createballistix.registry.CBSounds;
import com.scarrymany.createballistix.registry.CBTags;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

public class PropellantCasterBlockEntity extends KineticBlockEntity implements IHaveGoggleInformation {
	public static final int TANK_CAPACITY = 2000;

	SmartFluidTankBehaviour tank;
	BeltProcessingBehaviour beltProcessing;

	/** Progress of the current pour, 0..1; negative when idle. */
	float progress = -1;
	float prevProgress = -1;
	int duration = 60;

	public PropellantCasterBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		tank = SmartFluidTankBehaviour.single(this, TANK_CAPACITY);
		tank.getPrimaryHandler().setValidator(stack -> stack.is(CBTags.Fluids.PROPELLANT));
		behaviours.add(tank);
		beltProcessing = new BeltProcessingBehaviour(this).whenItemEnters(this::onItemReceived)
			.whileItemHeld(this::whenItemHeld);
		behaviours.add(beltProcessing);
	}

	public SmartFluidTankBehaviour getTank() {
		return tank;
	}

	private Optional<RecipeHolder<CastingRecipe>> findRecipe(ItemStack stack) {
		if (level == null || stack.isEmpty())
			return Optional.empty();
		// casings must be empty; a motor that already holds propellant must not be cast again
		if (stack.is(CBBlocks.SOLID_ROCKET_MOTOR.asItem())
			&& SolidRocketMotorBlock.getFill(stack) != SolidRocketMotorBlock.Fill.EMPTY)
			return Optional.empty();
		return CBRecipeTypes.CASTING.find(new SingleRecipeInput(stack), level);
	}

	protected ProcessingResult onItemReceived(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler) {
		if (handler.blockEntity.isVirtual())
			return PASS;
		return findRecipe(transported.stack).isPresent() ? HOLD : PASS;
	}

	protected ProcessingResult whenItemHeld(TransportedItemStack transported, TransportedItemStackHandlerBehaviour handler) {
		Optional<RecipeHolder<CastingRecipe>> holder = findRecipe(transported.stack);
		if (holder.isEmpty())
			return PASS;
		CastingRecipe recipe = holder.get().value();
		FluidStack fluid = tank.getPrimaryHandler().getFluid();
		if (!recipe.matchesFluid(fluid) || getSpeed() == 0) {
			if (progress >= 0) {
				progress = -1;
				notifyUpdate();
			}
			return HOLD;
		}
		if (progress < 0) {
			duration = recipe.getProcessingDuration() > 0 ? recipe.getProcessingDuration()
				: CBConfigs.server().casterTicks.get();
			progress = 0;
			level.playSound(null, worldPosition, CBSounds.CASTER_POUR.get(), SoundSource.BLOCKS, 0.8f,
				0.9f + 0.2f * level.random.nextFloat());
			notifyUpdate();
			return HOLD;
		}
		if (progress < 1)
			return HOLD;

		// pour finished
		ItemStack result = recipe.rollResults(level.random).stream().findFirst().orElse(ItemStack.EMPTY);
		if (result.isEmpty())
			return PASS;
		tank.getPrimaryHandler().drain(recipe.requiredFluid(), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
		transported.clearFanProcessingData();
		List<TransportedItemStack> outList = new ArrayList<>();
		TransportedItemStack out = transported.copy();
		out.stack = result;
		outList.add(out);
		TransportedItemStack held = null;
		ItemStack rest = transported.stack.copy();
		rest.shrink(1);
		if (!rest.isEmpty()) {
			held = transported.copy();
			held.stack = rest;
		}
		handler.handleProcessingOnItem(transported, TransportedResult.convertToAndLeaveHeld(outList, held));
		progress = -1;
		notifyUpdate();
		return HOLD;
	}

	@Override
	public void tick() {
		super.tick();
		prevProgress = progress;
		if (progress < 0 || progress >= 1)
			return;
		float speed = Math.abs(getSpeed());
		if (speed == 0)
			return;
		progress = Math.min(1, progress + speed / 64f / Math.max(1, duration));
		if (level != null && level.isClientSide && progress > 0.25f && progress < 0.95f)
			spawnDrips();
	}

	private void spawnDrips() {
		if (level.random.nextInt(2) != 0)
			return;
		double x = worldPosition.getX() + 0.5 + (level.random.nextDouble() - 0.5) * 0.15;
		double z = worldPosition.getZ() + 0.5 + (level.random.nextDouble() - 0.5) * 0.15;
		level.addParticle(CBParticles.EMBER.get(), x, worldPosition.getY() - 0.15, z, 0, -0.15, 0);
	}

	/** How far the nozzle is lowered, 0..1, for the renderer. */
	public float getNozzleOffset(float partialTicks) {
		if (progress < 0)
			return 0;
		float p = Mth.lerp(partialTicks, Math.max(0, prevProgress), progress);
		if (p < 0.15f)
			return p / 0.15f;
		if (p > 0.85f)
			return (1 - p) / 0.15f;
		return 1;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putFloat("Progress", progress);
		tag.putInt("Duration", duration);
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		progress = tag.getFloat("Progress");
		duration = Math.max(1, tag.getInt("Duration"));
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		FluidStack fluid = tank.getPrimaryHandler().getFluid();
		CreateBallistix.lang().translate("gui.goggles.caster").forGoggles(tooltip);
		if (fluid.isEmpty())
			CreateBallistix.lang().translate("gui.goggles.tank_empty").style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
		else
			CreateBallistix.lang().add(fluid.getHoverName().copy()).text(": " + fluid.getAmount() + " / " + TANK_CAPACITY + " mB")
				.style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
		if (progress >= 0)
			CreateBallistix.lang().translate("gui.goggles.progress", (int) (progress * 100)).style(ChatFormatting.AQUA)
				.forGoggles(tooltip, 1);
		return true;
	}
}
