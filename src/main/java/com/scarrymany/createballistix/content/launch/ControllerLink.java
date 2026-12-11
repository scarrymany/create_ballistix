package com.scarrymany.createballistix.content.launch;

import javax.annotation.Nullable;

import net.createmod.catnip.nbt.NBTHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.Level;

/** A link from a block entity to a Launch Controller: an explicit offset, or any controller touching the block. */
public final class ControllerLink {
	@Nullable
	private BlockPos offset;

	@Nullable
	public LaunchControllerBlockEntity resolve(Level level, BlockPos self) {
		if (level == null)
			return null;
		if (offset != null) {
			BlockPos p = self.offset(offset);
			if (level.isLoaded(p) && level.getBlockEntity(p) instanceof LaunchControllerBlockEntity be)
				return be;
			return null;
		}
		for (Direction d : Direction.values())
			if (level.getBlockEntity(self.relative(d)) instanceof LaunchControllerBlockEntity be)
				return be;
		return null;
	}

	public boolean isExplicit() {
		return offset != null;
	}

	public void set(@Nullable BlockPos offset) {
		this.offset = offset;
	}

	public void write(CompoundTag tag) {
		if (offset != null)
			tag.put("TargetOffset", NbtUtils.writeBlockPos(offset));
	}

	public void read(CompoundTag tag) {
		offset = tag.contains("TargetOffset") ? NBTHelper.readBlockPos(tag, "TargetOffset") : null;
	}
}
