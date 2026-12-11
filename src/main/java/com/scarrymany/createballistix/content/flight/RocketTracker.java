package com.scarrymany.createballistix.content.flight;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Server-side index of rockets in flight and of the latest telemetry per launch controller. Radar dishes, telemetry
 * receivers and the active-rocket limit read from here instead of scanning entities.
 */
@EventBusSubscriber
public final class RocketTracker {
	private static final Map<UUID, RocketEntity> ROCKETS = new LinkedHashMap<>();
	private static final Map<GlobalPos, Telemetry> TELEMETRY = new HashMap<>();

	public static void add(RocketEntity rocket) {
		ROCKETS.put(rocket.getUUID(), rocket);
	}

	public static void remove(RocketEntity rocket) {
		ROCKETS.remove(rocket.getUUID());
	}

	public static int count() {
		ROCKETS.values().removeIf(r -> r.isRemoved());
		return ROCKETS.size();
	}

	public static List<RocketEntity> in(Level level) {
		List<RocketEntity> list = new ArrayList<>();
		for (RocketEntity rocket : ROCKETS.values())
			if (!rocket.isRemoved() && rocket.level() == level)
				list.add(rocket);
		return list;
	}

	public static void report(@Nullable GlobalPos controller, Telemetry telemetry) {
		if (controller != null)
			TELEMETRY.put(controller, telemetry);
	}

	@Nullable
	public static Telemetry telemetry(GlobalPos controller) {
		return TELEMETRY.get(controller);
	}

	@SubscribeEvent
	public static void onServerStopped(ServerStoppedEvent event) {
		ROCKETS.clear();
		TELEMETRY.clear();
	}

	private RocketTracker() {}
}
