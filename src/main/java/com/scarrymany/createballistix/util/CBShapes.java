package com.scarrymany.createballistix.util;

import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Collision and outline shapes. Rocket hulls are a 12 px column (2..14) so a 3x3 pad leaves room for rails. */
public final class CBShapes {
	public static final VoxelShape HULL = Block.box(2, 0, 2, 14, 16, 14);
	public static final VoxelShape NOSE = Shapes.or(Block.box(2, 0, 2, 14, 6, 14), Block.box(3.5, 6, 3.5, 12.5, 11, 12.5),
		Block.box(5.5, 11, 5.5, 10.5, 14.5, 10.5), Block.box(7, 14.5, 7, 9, 16, 9));
	public static final VoxelShape FINS = Shapes.or(HULL, Block.box(0, 0, 7, 16, 9, 9), Block.box(7, 0, 0, 9, 9, 16));
	public static final VoxelShape ENGINE = Shapes.or(Block.box(2, 6, 2, 14, 16, 14), Block.box(3, 0, 3, 13, 6, 13));
	public static final VoxelShape MOTOR = Shapes.or(Block.box(3, 2, 3, 13, 16, 13), Block.box(4, 0, 4, 12, 2, 12));
	public static final VoxelShape SEPARATOR = Shapes.or(Block.box(2, 0, 2, 14, 7, 14), Block.box(1.5, 7, 1.5, 14.5, 9, 14.5),
		Block.box(2, 9, 2, 14, 16, 14));

	public static final VoxelShape CASTER = Shapes.or(Block.box(0, 6, 0, 16, 16, 16), Block.box(4, 2, 4, 12, 6, 12));
	public static final VoxelShape LATHE = Shapes.or(Block.box(0, 0, 0, 16, 6, 16), Block.box(1, 6, 2, 15, 13, 14));
	public static final VoxelShape CURING_LOWER = Block.box(0, 0, 0, 16, 16, 16);
	public static final VoxelShape CURING_UPPER = Block.box(0, 0, 0, 16, 14, 16);
	public static final VoxelShape PLATE = Block.box(0, 0, 0, 16, 16, 16);
	public static final VoxelShape PAD = Block.box(0, 0, 0, 16, 16, 16);
	public static final VoxelShape JAMMER = Shapes.or(Block.box(1, 0, 1, 15, 6, 15), Block.box(3, 6, 3, 13, 11, 13),
		Block.box(2, 11, 2, 14, 12, 14), Block.box(6, 12, 6, 10, 14, 10));
	public static final VoxelShape RADAR = Shapes.or(Block.box(3, 0, 3, 13, 6, 13), Block.box(6, 6, 6, 10, 12, 10));
	public static final VoxelShape TELEMETRY = Shapes.or(Block.box(3, 0, 3, 13, 5, 13), Block.box(7, 5, 7, 9, 16, 9));
	public static final VoxelShape SIREN = Shapes.or(Block.box(4, 0, 4, 12, 4, 12), Block.box(3, 4, 3, 13, 12, 13));
	public static final VoxelShape HATCH = Block.box(0, 10, 0, 16, 16, 16);
	public static final VoxelShape LAUNCHER = Shapes.or(Block.box(1, 0, 1, 15, 6, 15), Block.box(3, 6, 3, 13, 15, 13));

	public static final VoxelShaper RAIL = VoxelShaper.forHorizontal(Shapes.join(Block.box(0, 0, 11, 16, 16, 16),
		Block.box(2, 0, 13, 14, 16, 16), BooleanOp.OR), Direction.SOUTH);
	public static final VoxelShaper CLAMP = VoxelShaper.forHorizontal(Shapes.or(Block.box(0, 0, 10, 16, 4, 16),
		Block.box(3, 4, 11, 13, 12, 16), Block.box(4, 12, 6, 12, 15, 14)), Direction.SOUTH);
	public static final VoxelShaper MAST = VoxelShaper.forHorizontal(Shapes.or(Block.box(2, 0, 2, 14, 4, 14),
		Block.box(5, 4, 5, 11, 16, 11)), Direction.SOUTH);
	public static final VoxelShaper CONTROLLER = VoxelShaper.forHorizontal(Shapes.or(Block.box(0, 0, 0, 16, 8, 16),
		Block.box(0, 8, 0, 16, 14, 12)), Direction.SOUTH);
	public static final VoxelShaper DEFLECTOR = VoxelShaper.forHorizontal(Shapes.or(Block.box(0, 0, 0, 16, 4, 16),
		Block.box(0, 4, 0, 16, 16, 4)), Direction.SOUTH);

	private CBShapes() {}
}
