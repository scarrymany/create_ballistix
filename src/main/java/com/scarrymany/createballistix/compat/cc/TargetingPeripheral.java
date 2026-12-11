package com.scarrymany.createballistix.compat.cc;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import com.scarrymany.createballistix.content.launch.TargetingComputerBlockEntity;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import net.minecraft.core.BlockPos;

/** Peripheral type {@code targeting_computer}. Slots are 1..8 on the Lua side. */
public class TargetingPeripheral implements IPeripheral {
	private final TargetingComputerBlockEntity be;

	public TargetingPeripheral(TargetingComputerBlockEntity be) {
		this.be = be;
	}

	@Override
	public String getType() {
		return "targeting_computer";
	}

	@Override
	public boolean equals(@Nullable IPeripheral other) {
		return other instanceof TargetingPeripheral o && o.be == be;
	}

	private static int slot(int luaSlot) throws LuaException {
		if (luaSlot < 1 || luaSlot > TargetingComputerBlockEntity.SLOTS)
			throw new LuaException("slot must be 1.." + TargetingComputerBlockEntity.SLOTS);
		return luaSlot - 1;
	}

	@LuaFunction(mainThread = true)
	public final void setTarget(int slot, int x, int y, int z, Optional<String> name) throws LuaException {
		be.setTarget(slot(slot), new BlockPos(x, y, z), name.orElse(null));
	}

	@LuaFunction(mainThread = true)
	public final void clearTarget(int slot) throws LuaException {
		be.setTarget(slot(slot), null, null);
	}

	@LuaFunction(mainThread = true)
	public final Map<Integer, Map<String, Object>> getTargets() {
		Map<Integer, Map<String, Object>> out = new HashMap<>();
		for (int i = 0; i < TargetingComputerBlockEntity.SLOTS; i++) {
			BlockPos p = be.getTarget(i);
			if (p == null)
				continue;
			Map<String, Object> t = new HashMap<>();
			t.put("x", p.getX());
			t.put("y", p.getY());
			t.put("z", p.getZ());
			if (!be.getName(i).isEmpty())
				t.put("name", be.getName(i));
			out.put(i + 1, t);
		}
		return out;
	}

	/** Selects a slot (1..8). Holds until the redstone level at the computer changes. */
	@LuaFunction(mainThread = true)
	public final void selectTarget(int slot) throws LuaException {
		be.select(slot(slot));
	}

	/** The slot chosen by the redstone level or by selectTarget the computer receives (1..8). */
	@LuaFunction(mainThread = true)
	public final int getSelected() {
		return be.getSelected() + 1;
	}
}
