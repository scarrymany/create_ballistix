"""Orthographic checks of static families. Use the client for containers, CT and the packed item.
Usage: python -I tools/preview_sheets.py <out_dir>
"""
import os, sys
sys.path.insert(0, os.path.dirname(__file__))
from preview import render, sheet
from PIL import Image

B = lambda n: "create_ballistix:block/" + n
I = lambda n: "create_ballistix:item/" + n
YS = {"south": 0, "west": 90, "north": 180, "east": 270}


def item(n):
    return (n, [(I(n), (0, 0, 0))])


def materials():
    names = ["wolframite_ore", "deepslate_wolframite_ore", "nitre_ore", "bauxite", "cut_bauxite",
             "cut_bauxite_bricks", "polished_cut_bauxite", "raw_wolframite_block", "tungsten_block", "duralumin_block",
             "duralumin_casing", "tungsten_casing", "duralumin_framed_glass", "launch_plating"]
    e = [item(n) for n in names]
    e += [("duralumin_encased_shaft", [(B("duralumin_encased_shaft"), (0, 0, 0))]),
          ("duralumin_encased_cogwheel", [(B("duralumin_encased_cogwheel"), (0, 0, 0))]),
          ("…large_cogwheel", [(B("duralumin_encased_large_cogwheel"), (0, 0, 0))]),
          ("casing wall 3x2", [(B("duralumin_casing"), (x, y, 0)) for x in range(3) for y in range(2)])]
    return sheet(e, cols=6, title="Create: Ballistix: ores, metals, decoration")


def items_sheet():
    names = ["raw_wolframite", "crushed_raw_wolframite", "tungsten_ingot", "tungsten_nugget", "duralumin_ingot",
             "duralumin_nugget", "duralumin_sheet", "nitre", "rocket_nozzle_blank", "rocket_nozzle",
             "incomplete_guidance_circuit", "guidance_circuit", "target_designator", "drone_tablet", "rocket_scrap"]
    return sheet([item(n) for n in names], cols=8, cell=140, title="Create: Ballistix: items")


ROCKET = ["liquid_rocket_engine", "fin_section", "liquid_fuel_tank", "stage_separator", "solid_rocket_motor",
          "guidance_module", "he_warhead", "nose_cone"]


def rocket_sheet():
    names = ["nose_cone", "guidance_module", "he_warhead", "incendiary_warhead", "cluster_warhead",
             "bunker_buster_warhead", "mining_charge_warhead", "liquid_fuel_tank", "liquid_rocket_engine",
             "fin_section", "stage_separator"]
    e = [item(n) for n in names]
    e += [("motor: empty", [(B("solid_rocket_motor_empty"), (0, 0, 0))]),
          ("motor: uncured", [(B("solid_rocket_motor_uncured"), (0, 0, 0))]),
          ("motor: cured", [(B("solid_rocket_motor_cured"), (0, 0, 0))]),
          ("engine firing", [(B("liquid_rocket_engine"), (0, 0, 0)), (B("liquid_rocket_engine/glow"), (0, -1, 0))])]
    return sheet(e, cols=6, title="Create: Ballistix: rocket segments")


def rocket_stack():
    parts = [(B("liquid_rocket_engine/glow"), (0, 0, 0))]
    stack = ["liquid_rocket_engine", "fin_section", "liquid_fuel_tank", "liquid_fuel_tank", "stage_separator",
             "solid_rocket_motor_cured", "guidance_module", "he_warhead", "nose_cone"]
    parts += [(B(n), (0, i + 1, 0)) for i, n in enumerate(stack)]
    return parts


def machines_sheet():
    e = [("propellant_caster", [(B("propellant_caster/block"), (0, 0, 0)),
                                (B("propellant_caster/nozzle"), (0, 0, 0)),
                                ("create:block/shaft", (0, 0, 0), 90, 90)]),
         ("curing_chamber (2 tall)", [(B("curing_chamber/lower"), (0, 0, 0)), (B("curing_chamber/upper"), (0, 1, 0))]),
         ("curing_chamber lit", [(B("curing_chamber/lower_lit"), (0, 0, 0)), (B("curing_chamber/upper"), (0, 1, 0))]),
         ("nozzle_lathe", [(B("nozzle_lathe/" + name), (0, 0, 0)) for name in ("block", "spindle", "preview_blank")])]
    return sheet(e, cols=4, cell=240, title="Create: Ballistix: processing machines")


def launch_sheet():
    e = [item(n) for n in ("launch_pad", "launch_rail", "umbilical_mast", "launch_controller", "targeting_computer",
                           "blast_deflector", "silo_hatch", "radar_dish", "telemetry_receiver", "launch_clamp",
                           "warning_siren")]
    pad = []
    for x in range(3):
        for z in range(3):
            part = {(0, 0): ("corner", 0), (2, 0): ("corner", 90), (2, 2): ("corner", 180), (0, 2): ("corner", 270),
                    (1, 0): ("edge", 0), (2, 1): ("edge", 90), (1, 2): ("edge", 180), (0, 1): ("edge", 270)}.get(
                (x, z), ("center", 0))
            pad.append((B("launch_pad/" + part[0]), (x, 0, z), 0, part[1]))
    e.append(("launch_pad 3x3", pad))
    return sheet(e, cols=6, title="Create: Ballistix: launch site blocks")


def launch_site():
    parts = []
    for x in range(3):
        for z in range(3):
            part = {(0, 0): ("corner", 0), (2, 0): ("corner", 90), (2, 2): ("corner", 180), (0, 2): ("corner", 270),
                    (1, 0): ("edge", 0), (2, 1): ("edge", 90), (1, 2): ("edge", 180), (0, 1): ("edge", 270)}.get(
                (x, z), ("center", 0))
            parts.append((B("launch_pad/" + part[0]), (x, 0, z), 0, part[1]))
    stack = ["liquid_rocket_engine", "fin_section", "liquid_fuel_tank", "stage_separator", "solid_rocket_motor_cured",
             "he_warhead", "nose_cone"]
    parts += [(B(n), (1, i + 1, 1)) for i, n in enumerate(stack)]
    # rails on the north edge cell, facing south (towards the rocket)
    for y in range(1, 6):
        parts.append((B("launch_rail"), (1, y, 0), 0, YS["south"]))
    # clamp east of the rocket, facing west; mast west of the rocket, facing east
    parts.append((B("launch_clamp/block"), (2, 1, 1), 0, YS["west"]))
    parts.append((B("launch_clamp/jaw"), (2, 1, 1), 0, (360 - (270 + 180) % 360) % 360))
    parts.append((B("umbilical_mast/block"), (0, 1, 1), 0, YS["east"]))
    parts.append((B("umbilical_mast/block"), (0, 2, 1), 0, YS["east"]))
    parts.append((B("umbilical_mast/arm"), (0, 2, 1), 0, YS["east"]))
    parts.append((B("launch_controller"), (3, 0, 3), 0, YS["south"]))
    parts.append((B("warning_siren/block"), (-1, 0, 3)))
    parts.append((B("warning_siren/head"), (-1, 0, 3)))
    return parts


def main(out):
    os.makedirs(out, exist_ok=True)
    materials().save(os.path.join(out, "01_materials.png"))
    items_sheet().save(os.path.join(out, "02_items.png"))
    rocket_sheet().save(os.path.join(out, "03_rocket_segments.png"))
    machines_sheet().save(os.path.join(out, "04_machines.png"))
    launch_sheet().save(os.path.join(out, "05_launch_blocks.png"))
    a = render(rocket_stack(), 520)
    b = render(launch_site(), 720)
    img = Image.new("RGBA", (1240, 740), (38, 41, 48, 255))
    img.alpha_composite(a, (0, 110))
    img.alpha_composite(b, (520, 10))
    img.save(os.path.join(out, "06_rocket_and_launch_site.png"))
    entries = [item(n) for n in ("air_defence_console", "interceptor_launcher", "interceptor", "decoy_dispenser",
                                 "drone_jammer", "drone_dock", "recon_drone", "drone_tablet")]
    entries += [("canopy", [(B("drone/parachute"), (0, 0, 0))]),
                ("controller lit", [(B("launch_controller_powered"), (0, 0, 0))])]
    sheet(entries, cols=5, title="Ballistix / signals and delivery").save(os.path.join(out, "07_signals.png"))


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "art/qa/previews")
