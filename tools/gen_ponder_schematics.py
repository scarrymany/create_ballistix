"""Writes the Ponder schematics (assets/create_ballistix/ponder/*.nbt) used by CBPonderScenes, and the GameTest
platform structure (data/create_ballistix/structure/platform.nbt) used by CBGameTests.

Each layout below mirrors the "schematic:" comment above its scene. The base plate is Create's usual
white concrete / snow checkerboard at y=0. Run from the repository root:
    python3 tools/gen_ponder_schematics.py
"""
import os, sys

sys.path.insert(0, os.path.dirname(__file__))
import nbt

RES = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
OUT = os.path.join(RES, "assets", "create_ballistix", "ponder")
GAMETEST_OUT = os.path.join(RES, "data", "create_ballistix", "structure")
DATA_VERSION = 3955  # Minecraft 1.21.1
M = "create_ballistix:"


class Schematic:
	def __init__(self, sx, sy, sz):
		self.size = (sx, sy, sz)
		self.blocks = {}

	def plate(self, n, holes=()):
		for x in range(n):
			for z in range(n):
				if (x, z) not in holes:
					self.set(x, 0, z, "minecraft:white_concrete" if (x + z) % 2 == 0 else "minecraft:snow_block")
		return self

	def set(self, x, y, z, name, **props):
		assert 0 <= x < self.size[0] and 0 <= y < self.size[1] and 0 <= z < self.size[2], (name, x, y, z)
		self.blocks[(x, y, z)] = (name, tuple(sorted((k, str(v).lower()) for k, v in props.items())))
		return self

	def fill_air(self):
		"""Explicit air, so a GameTest structure clears whatever the previous test left behind."""
		sx, sy, sz = self.size
		for x in range(sx):
			for y in range(sy):
				for z in range(sz):
					self.blocks.setdefault((x, y, z), ("minecraft:air", ()))
		return self

	def save(self, name, out=None):
		palette, index, blocks = [], {}, []
		for pos in sorted(self.blocks, key=lambda p: (p[1], p[2], p[0])):
			state = self.blocks[pos]
			if state not in index:
				index[state] = len(palette)
				entry = {"Name": state[0]}
				if state[1]:
					entry["Properties"] = dict(state[1])
				palette.append(entry)
			blocks.append({"pos": nbt.Tag(nbt.LIST, list(pos), nbt.INT), "state": index[state]})
		root = {
			"DataVersion": DATA_VERSION,
			"size": nbt.Tag(nbt.LIST, list(self.size), nbt.INT),
			"palette": nbt.Tag(nbt.LIST, palette, nbt.COMPOUND),
			"blocks": nbt.Tag(nbt.LIST, blocks, nbt.COMPOUND),
			"entities": nbt.Tag(nbt.LIST, [], nbt.COMPOUND),
		}
		out = out or OUT
		os.makedirs(out, exist_ok=True)
		nbt.write_gz(os.path.join(out, name + ".nbt"), root)
		return len(blocks)


def shaft(axis):
	return dict(axis=axis, waterlogged=False)


def caster():
	s = Schematic(5, 3, 5).plate(5)
	s.set(2, 1, 2, "create:depot")
	s.set(2, 2, 2, M + "propellant_caster", facing="east")
	s.set(3, 2, 2, "create:shaft", **shaft("x"))
	s.set(4, 2, 2, "create:creative_motor", facing="west")
	return s


def curing():
	s = Schematic(5, 4, 5).plate(5)
	s.set(2, 1, 2, "create:blaze_burner", blaze="smouldering", facing="south")
	s.set(2, 2, 2, M + "curing_chamber", facing="north", half="lower", lit=False)
	s.set(2, 3, 2, M + "curing_chamber", facing="north", half="upper", lit=False)
	return s


def lathe():
	s = Schematic(5, 2, 5).plate(5)
	s.set(0, 1, 2, "create:creative_motor", facing="east")
	s.set(1, 1, 2, "create:shaft", **shaft("x"))
	s.set(2, 1, 2, M + "nozzle_lathe", facing="east")
	return s


PAD_PARTS = {(-1, -1): "north_west", (0, -1): "north", (1, -1): "north_east",
			 (-1, 0): "west", (0, 0): "center", (1, 0): "east",
			 (-1, 1): "south_west", (0, 1): "south", (1, 1): "south_east"}


def launch_site():
	s = Schematic(7, 9, 7).plate(7)
	for (dx, dz), part in PAD_PARTS.items():
		s.set(3 + dx, 1, 3 + dz, M + "launch_pad", part=part)
	rocket = ["liquid_rocket_engine", "liquid_fuel_tank", "liquid_fuel_tank", "fin_section", "he_warhead",
			  "guidance_module", "nose_cone"]
	for i, seg in enumerate(rocket):
		s.set(3, 2 + i, 3, M + seg)
	for y in range(2, 5):
		s.set(4, y, 3, M + "umbilical_mast", facing="west")
	s.set(2, 2, 3, M + "launch_clamp", facing="east")
	s.set(6, 1, 6, M + "launch_controller", facing="north", powered=False)
	s.set(0, 1, 6, M + "warning_siren", powered=False)
	return s


def electronics():
	s = Schematic(7, 3, 7).plate(7)
	s.set(3, 1, 3, M + "launch_controller", facing="north", powered=False)
	s.set(2, 1, 3, M + "targeting_computer", facing="north")
	s.set(4, 1, 3, M + "telemetry_receiver")
	s.set(5, 1, 5, "create:creative_motor", facing="up")
	s.set(5, 2, 5, M + "radar_dish")
	return s


def silo_hatch():
	pit = {(x, z) for x in (1, 2) for z in (1, 2)}
	s = Schematic(5, 2, 5).plate(5, holes=pit)
	for z in (1, 2):
		s.set(1, 1, z, M + "silo_hatch", facing="west", open=False)
		s.set(2, 1, z, M + "silo_hatch", facing="east", open=False)
		s.set(0, 1, z, "create:shaft", **shaft("x"))
	return s


def air_defence():
	s = Schematic(9, 3, 9).plate(9)
	s.set(2, 1, 2, M + "air_defence_console", facing="south")
	s.set(6, 1, 6, "create:creative_motor", facing="up")
	s.set(6, 2, 6, M + "radar_dish")
	s.set(5, 1, 2, "create:creative_motor", facing="up")
	s.set(5, 2, 2, M + "interceptor_launcher")
	return s


SCHEMATICS = {
	"propellant_caster": caster,
	"curing_chamber": curing,
	"nozzle_lathe": lathe,
	"launch_site": launch_site,
	"electronics": electronics,
	"silo_hatch": silo_hatch,
	"air_defence": air_defence,
}


def gametest_platform():
	s = Schematic(9, 12, 9)
	for x in range(9):
		for z in range(9):
			s.set(x, 0, z, "minecraft:polished_andesite")
	return s.fill_air()


def main():
	for name, fn in SCHEMATICS.items():
		n = fn().save(name)
		print(f"ponder/{name}.nbt: {n} blocks")
	n = gametest_platform().save("platform", GAMETEST_OUT)
	print(f"structure/platform.nbt (GameTest): {n} blocks")


if __name__ == "__main__":
	main()
