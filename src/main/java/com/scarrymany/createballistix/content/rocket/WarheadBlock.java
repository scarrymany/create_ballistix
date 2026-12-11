package com.scarrymany.createballistix.content.rocket;

import com.scarrymany.createballistix.util.CBShapes;

public class WarheadBlock extends RocketSegmentBlock {
	private final WarheadType type;

	public WarheadBlock(Properties properties, WarheadType type) {
		super(properties, SegmentRole.WARHEAD, type.mass(), CBShapes.HULL);
		this.type = type;
	}

	public WarheadType getType() {
		return type;
	}
}
