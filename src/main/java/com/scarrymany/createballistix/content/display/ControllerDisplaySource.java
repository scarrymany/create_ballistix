package com.scarrymany.createballistix.content.display;

import java.util.List;

import com.scarrymany.createballistix.content.launch.LaunchControllerBlockEntity;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** One line per status line of the source block, as its goggle tooltip shows them. */
public class ControllerDisplaySource extends DisplaySource {
	@Override
	public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
		if (!(context.getSourceBlockEntity() instanceof LaunchControllerBlockEntity be))
			return EMPTY;
		List<Component> lines = be.describe();
		if (lines.isEmpty())
			return EMPTY;
		return lines.stream().limit(Math.max(1, stats.maxRows())).map(Component::copy).toList();
	}

	@Override
	public int getPassiveRefreshTicks() {
		return 10;
	}

	@Override
	protected String getTranslationKey() {
		return "launch_status";
	}
}
