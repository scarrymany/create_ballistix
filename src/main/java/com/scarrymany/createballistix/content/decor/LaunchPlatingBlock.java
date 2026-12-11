package com.scarrymany.createballistix.content.decor;

import net.minecraft.world.level.block.RotatedPillarBlock;

/**
 * Heavy hazard-striped floor plating for launch sites. A rotated pillar so the stripes can run along any axis; blast
 * resistant and part of the {@code launch_pad_surface} tag, so exhaust does not scorch it.
 */
public class LaunchPlatingBlock extends RotatedPillarBlock {
	public LaunchPlatingBlock(Properties properties) {
		super(properties);
	}
}
