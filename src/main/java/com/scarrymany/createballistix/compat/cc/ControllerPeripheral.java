package com.scarrymany.createballistix.compat.cc;

import java.util.HashMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.content.launch.LaunchControllerBlockEntity;
import com.scarrymany.createballistix.content.launch.LaunchControllerBlockEntity.Summary;
import com.scarrymany.createballistix.content.rocket.RocketError;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.lua.MethodResult;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.core.BlockPos;

/** Peripheral type {@code ballistix_controller}. */
public class ControllerPeripheral implements IPeripheral {
	private final LaunchControllerBlockEntity be;

	public ControllerPeripheral(LaunchControllerBlockEntity be) {
		this.be = be;
	}

	@Override
	public String getType() {
		return "ballistix_controller";
	}

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof ControllerPeripheral o && o.be == be;
	}

	/** "idle", "countdown" or "launched", plus the countdown in seconds and the last status message key. */
	@LuaFunction(mainThread = true)
	public final MethodResult getStatus() {
		return MethodResult.of(be.getState().name().toLowerCase(java.util.Locale.ROOT),
			Math.max(0, be.getCountdownTicks()) / 20.0, be.getLastMessage());
	}

	@LuaFunction(mainThread = true)
	public final Map<String, Object> getRocketInfo() {
		Map<String, Object> info = new HashMap<>();
		Summary s = be.getSummary();
		if (s == null)
			return info;
		info.put("mass", s.mass());
		info.put("twr", s.twr());
		info.put("deltaV", s.deltaV());
		info.put("height", s.height());
		info.put("stages", s.stages());
		info.put("fuel", s.fuelMb());
		if (s.warhead() != null)
			info.put("warhead", s.warhead().id());
		info.put("guided", s.guided());
		Map<Integer, String> errors = new HashMap<>();
		int i = 1;
		for (RocketError e : s.errors())
			errors.put(i++, e.name().toLowerCase(java.util.Locale.ROOT));
		info.put("errors", errors);
		BlockPos t = be.getTarget();
		if (t != null)
			info.put("target", Map.of("x", t.getX(), "y", t.getY(), "z", t.getZ()));
		var solution = be.getSolution();
		if (solution != null && solution.ok()) {
			info.put("range", solution.range());
			info.put("flightTime", solution.flightTicks() / 20.0);
		}
		return info;
	}

	@LuaFunction(mainThread = true)
	public final void setTarget(int x, int y, int z) {
		be.setRemoteTarget(new BlockPos(x, y, z));
	}

	@LuaFunction(mainThread = true)
	public final void clearTarget() {
		be.setRemoteTarget(null);
	}

	@LuaFunction(mainThread = true)
	public final void setCountdown(int seconds) {
		be.setCountdownSeconds(seconds);
	}

	/** Starts the countdown. Returns true, or false and the reason it could not start. */
	@LuaFunction(mainThread = true)
	public final MethodResult launch() throws LuaException {
		String error = be.startCountdown(null);
		return error == null ? MethodResult.of(true) : MethodResult.of(false, error);
	}

	@LuaFunction(mainThread = true)
	public final void abort() {
		be.abort();
	}
}
