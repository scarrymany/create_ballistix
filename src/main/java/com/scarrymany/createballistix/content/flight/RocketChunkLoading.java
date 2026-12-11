package com.scarrymany.createballistix.content.flight;

import com.scarrymany.createballistix.CreateBallistix;
import com.scarrymany.createballistix.config.CBConfigs;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;

/**
 * Keeps a square of chunks loaded around every rocket in flight and every airborne drone (3x3 by default) so they keep
 * flying when no player is near. Tickets are owned by the entity and dropped when it is removed or lands; stale
 * tickets are dropped on load.
 */
public final class RocketChunkLoading {
	public static final TicketController TICKETS = new TicketController(CreateBallistix.asResource("rocket"),
		(level, helper) -> helper.getEntityTickets().keySet().forEach(helper::removeAllTickets));

	public static void register(IEventBus modBus) {
		modBus.addListener(RegisterTicketControllersEvent.class, e -> e.register(TICKETS));
	}

	public static void move(ServerLevel level, Entity owner, ChunkPos from, ChunkPos to) {
		int r = CBConfigs.server().chunkTicketRadius.get();
		if (from != null)
			set(level, owner, from, r, false);
		if (to != null)
			set(level, owner, to, r, true);
	}

	private static void set(ServerLevel level, Entity owner, ChunkPos center, int r, boolean add) {
		for (int dx = -r; dx <= r; dx++)
			for (int dz = -r; dz <= r; dz++)
				TICKETS.forceChunk(level, owner, center.x + dx, center.z + dz, add, true);
	}

	private RocketChunkLoading() {}
}
