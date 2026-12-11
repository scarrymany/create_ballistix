package com.scarrymany.createballistix.content.decor;

import java.util.function.Supplier;

import com.scarrymany.createballistix.registry.CBBlockEntities;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** A small or large cogwheel encased in duralumin casing, with its own block entity type. */
public class DuraluminEncasedCogwheelBlock extends EncasedCogwheelBlock {
	public DuraluminEncasedCogwheelBlock(Properties properties, boolean large, Supplier<Block> casing) {
		super(properties, large, casing);
	}

	@Override
	public BlockEntityType<? extends SimpleKineticBlockEntity> getBlockEntityType() {
		return isLarge ? CBBlockEntities.DURALUMIN_ENCASED_LARGE_COGWHEEL.get()
			: CBBlockEntities.DURALUMIN_ENCASED_COGWHEEL.get();
	}
}
