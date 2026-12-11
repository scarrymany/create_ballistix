package com.scarrymany.createballistix.content.launch;

import com.simibubi.create.content.redstone.displayLink.ClickToLinkBlockItem;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;

/**
 * Block item that is linked to a Launch Controller the same way a Display Link is linked to its source: right-click
 * the controller first, then place the block. The offset ends up in the block entity's {@code TargetOffset}.
 */
public class ControllerLinkItem extends ClickToLinkBlockItem {
	private final String messageKey;
	private final int maxDistance;
	private final boolean placeUnlinked;

	public ControllerLinkItem(Block block, Properties properties, String messageKey, int maxDistance, boolean placeUnlinked) {
		super(block, properties);
		this.messageKey = messageKey;
		this.maxDistance = maxDistance;
		this.placeUnlinked = placeUnlinked;
	}

	@Override
	public int getMaxDistanceFromSelection() {
		return maxDistance;
	}

	/** Create prefixes this with {@code create.}: the lang keys are {@code create.ballistix.<block>.set} etc. */
	@Override
	public String getMessageTranslationKey() {
		return "ballistix." + messageKey;
	}

	@Override
	public boolean placeWhenInvalid() {
		return placeUnlinked;
	}

	@Override
	public boolean isValidTarget(LevelAccessor level, BlockPos pos) {
		return level.getBlockState(pos).getBlock() instanceof LaunchControllerBlock;
	}
}
