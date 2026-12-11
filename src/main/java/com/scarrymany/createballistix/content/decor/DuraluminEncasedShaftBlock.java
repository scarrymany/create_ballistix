package com.scarrymany.createballistix.content.decor;

import java.util.function.Supplier;

import com.scarrymany.createballistix.registry.CBBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** A shaft encased in duralumin casing. Same behaviour as Create's andesite/brass variants, own block entity type. */
public class DuraluminEncasedShaftBlock extends EncasedShaftBlock {
	public DuraluminEncasedShaftBlock(Properties properties, Supplier<Block> casing) {
		super(properties, casing);
	}

	@Override
	public BlockEntityType<? extends KineticBlockEntity> getBlockEntityType() {
		return CBBlockEntities.DURALUMIN_ENCASED_SHAFT.get();
	}
}
