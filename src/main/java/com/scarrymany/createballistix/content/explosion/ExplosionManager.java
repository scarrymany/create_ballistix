package com.scarrymany.createballistix.content.explosion;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import com.scarrymany.createballistix.config.CBConfigs;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Runs explosion jobs at the end of each level tick, sharing one block budget across all of them. */
@EventBusSubscriber
public final class ExplosionManager {
	private static final Map<ResourceKey<Level>, List<ExplosionJob>> JOBS = new HashMap<>();

	public static void add(ServerLevel level, ExplosionJob job) {
		JOBS.computeIfAbsent(level.dimension(), k -> new ArrayList<>()).add(job);
	}

	public static int active(ServerLevel level) {
		List<ExplosionJob> list = JOBS.get(level.dimension());
		return list == null ? 0 : list.size();
	}

	@SubscribeEvent
	public static void onLevelTick(LevelTickEvent.Post event) {
		if (!(event.getLevel() instanceof ServerLevel level))
			return;
		List<ExplosionJob> list = JOBS.get(level.dimension());
		if (list == null || list.isEmpty())
			return;
		int budget = CBConfigs.server().blockBudgetPerTick.get();
		// copy: jobs may add new jobs (cluster bomblets) while ticking
		List<ExplosionJob> snapshot = new ArrayList<>(list);
		for (ExplosionJob job : snapshot) {
			budget -= job.tick(Math.max(0, budget));
		}
		for (Iterator<ExplosionJob> it = list.iterator(); it.hasNext();)
			if (it.next().done())
				it.remove();
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		JOBS.clear();
	}

	private ExplosionManager() {}
}
