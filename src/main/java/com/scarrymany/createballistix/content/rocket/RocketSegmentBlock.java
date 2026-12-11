package com.scarrymany.createballistix.content.rocket;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import com.simibubi.create.AllSoundEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Plain rocket segment: nose cone, guidance module, fin section, stage separator, liquid engine. */
public class RocketSegmentBlock extends Block implements IRocketSegment, IWrenchable {
	private final SegmentRole role;
	private final double mass;
	private final VoxelShape shape;

	public RocketSegmentBlock(Properties properties, SegmentRole role, double mass, VoxelShape shape) {
		super(properties);
		this.role = role;
		this.mass = mass;
		this.shape = shape;
	}

	@Override
	public SegmentRole getRole(BlockState state) {
		return role;
	}

	@Override
	public double getDryMass(BlockState state) {
		return mass;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return shape;
	}

	/**
	 * Sneak-wrenching a segment of a rocket that stands on a Launch Pad picks the whole rocket up as one
	 * {@link PackedRocketItem}. Anywhere else the segment comes off on its own, as with any Create block.
	 */
	@Override
	public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		Player player = context.getPlayer();
		BlockPos bottom = PackedRocketItem.padStandingBottom(level, context.getClickedPos());
		if (bottom == null || player == null)
			return IWrenchable.super.onSneakWrenched(state, context);
		if (level.isClientSide)
			return InteractionResult.SUCCESS;
		ItemStack rocket = PackedRocketItem.pack(level, bottom);
		player.getInventory().placeItemBackInInventory(rocket);
		AllSoundEvents.WRENCH_REMOVE.playOnServer(level, bottom, 1, 0.75f);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType type) {
		return false;
	}
}
