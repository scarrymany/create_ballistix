"""Block states, block models, partial models and item models."""
from mdl import *

OUT = {}  # path under assets/create_ballistix/ -> json


def put_model(path, m):
    key = f"models/{path}.json"
    if key in OUT:
        raise ValueError(f"Duplicate model: {key}")
    OUT[key] = m


def put_state(name, s):
    key = f"blockstates/{name}.json"
    if key in OUT:
        raise ValueError(f"Duplicate blockstate: {key}")
    OUT[key] = s


def item_from_block(name, model=None):
    put_model(f"item/{name}", {"parent": model or b(name)})


def item_generated(name, tex=None):
    put_model(f"item/{name}", {"parent": "minecraft:item/generated", "textures": {"layer0": tex or f"{NS}:item/{name}"}})


def simple(name, m, item=True):
    put_model(f"block/{name}", m)
    put_state(name, variants({"": entry(b(name))}))
    if item:
        item_from_block(name)


def horizontal_south(name, model_for, extra_props=None, item_model=None, item=True):
    """Blockstate for a horizontal block authored facing SOUTH. model_for(props) -> model path."""
    v = {}
    combos = [{}]
    for prop, values in (extra_props or {}).items():
        combos = [dict(c, **{prop: val}) for c in combos for val in values]
    for f in HORIZONTAL:
        for c in combos:
            key = ",".join([f"facing={f}"] + [f"{k}={v_}" for k, v_ in c.items()])
            v[key] = entry(model_for(c), y=y_south(f))
    put_state(name, variants(v))
    if item:
        item_from_block(name, item_model)


# ------------------------------------------------------------------ A/B: resources and decoration

def ore(name, base_side, base_top, base_bottom, overlay):
    tex = {"side": base_side, "top": base_top, "bottom": base_bottom, "overlay": b(overlay), "particle": base_side}
    faces = {f: "#side" for f in ("north", "east", "south", "west")}
    faces["up"] = "#top"
    faces["down"] = "#bottom"
    simple(name, model(tex, [el((0, 0, 0), (16, 16, 16), faces, cull=FULL_CULL),
                             el((0, 0, 0), (16, 16, 16), "#overlay", cull=FULL_CULL)], render_type="cutout_mipped"))


def resources():
    ore("wolframite_ore", "minecraft:block/stone", "minecraft:block/stone", "minecraft:block/stone",
        "wolframite_ore_overlay")
    ore("deepslate_wolframite_ore", "minecraft:block/deepslate", "minecraft:block/deepslate_top",
        "minecraft:block/deepslate_top", "deepslate_wolframite_ore_overlay")
    ore("nitre_ore", "minecraft:block/sandstone", "minecraft:block/sandstone_top", "minecraft:block/sandstone_bottom",
        "nitre_ore_overlay")
    rocks = ["bauxite", "bauxite_1", "bauxite_2", "bauxite_3"]
    for rock in rocks:
        put_model("block/" + rock, {"parent": "minecraft:block/cube_all", "textures": {"all": b(rock)}})
    put_state("bauxite", variants({"": [entry(b(rock)) for rock in rocks]}))
    item_from_block("bauxite")
    for metal in ("duralumin", "tungsten"):
        simple(metal + "_block", {"parent": "minecraft:block/cube_column",
                                  "textures": {"end": b(metal + "_end"), "side": b(metal + "_block")}})
    for n in ("raw_wolframite_block", "cut_bauxite",
              "cut_bauxite_bricks", "polished_cut_bauxite", "duralumin_casing", "tungsten_casing"):
        simple(n, {"parent": "minecraft:block/cube_all", "textures": {"all": b(n)}})
    simple("duralumin_framed_glass", {"parent": "minecraft:block/cube_all", "render_type": "cutout",
                                      "textures": {"all": b("duralumin_framed_glass")}})
    # launch plating: rotated pillar
    put_model("block/launch_plating", {"parent": "minecraft:block/cube_column",
                                       "textures": {"end": b("launch_plating_top"), "side": b("launch_plating_side")}})
    put_state("launch_plating", variants({"axis=y": entry(b("launch_plating")),
                                          "axis=z": entry(b("launch_plating"), x=90),
                                          "axis=x": entry(b("launch_plating"), x=90, y=90)}))
    item_from_block("launch_plating")
    # duralumin-encased shaft and cogwheels reuse Create's model parents
    put_model("block/duralumin_encased_shaft", {"parent": "create:block/encased_shaft/block", "textures": {
        "casing": b("duralumin_casing"), "opening": b("duralumin_gearbox"), "particle": b("duralumin_casing")}})
    put_state("duralumin_encased_shaft", variants({
        "axis=y": entry(b("duralumin_encased_shaft"), uvlock=True),
        "axis=x": entry(b("duralumin_encased_shaft"), x=90, y=90, uvlock=True),
        "axis=z": entry(b("duralumin_encased_shaft"), x=90, y=180, uvlock=True)}))
    for large in (False, True):
        name = "duralumin_encased_" + ("large_" if large else "") + "cogwheel"
        folder = "encased_large_cogwheel" if large else "encased_cogwheel"
        v = {}
        for top in (False, True):
            for bottom in (False, True):
                suffix = ("_top" if top else "") + ("_bottom" if bottom else "")
                put_model(f"block/{name}{suffix}", {"parent": f"create:block/{folder}/block{suffix}",
                    "render_type": "minecraft:cutout_mipped", "textures": {
                    "casing": b("duralumin_casing"), "particle": b("duralumin_casing"),
                    "4": b("duralumin_gearbox"), "1": "minecraft:block/stripped_dark_oak_log_top",
                    "side": b("duralumin_encased_cogwheel_side" + ("_connected" if large else ""))}})
                for axis, (x, y) in (("y", (0, 0)), ("x", (90, 90)), ("z", (90, 180))):
                    v[f"axis={axis},bottom_shaft={str(bottom).lower()},top_shaft={str(top).lower()}"] = \
                        entry(b(name + suffix), x=x, y=y)
        put_state(name, variants(v))


def machine_states():
    put_state("propellant_caster", variants({
        f"facing={f}": entry(b("propellant_caster/block"), y=0 if f in ("east", "west") else 90)
        for f in HORIZONTAL}))
    horizontal_south("curing_chamber", lambda c: b(f"curing_chamber/{c['half']}{'_lit' if c['lit'] == 'true' else ''}"),
                     {"half": ("lower", "upper"), "lit": ("false", "true")}, item_model=b("curing_chamber/item"))
    horizontal_south("nozzle_lathe", lambda c: b("nozzle_lathe/block"), item=False)


def segment_states():
    for name in ("nose_cone", "guidance_module", "he_warhead", "incendiary_warhead", "cluster_warhead",
                 "bunker_buster_warhead", "mining_charge_warhead", "liquid_fuel_tank", "liquid_rocket_engine",
                 "fin_section", "stage_separator"):
        put_state(name, variants({"": entry(b(name))}))
        item_from_block(name)
    stages = ("empty", "uncured", "cured")
    put_state("solid_rocket_motor", variants({
        f"fill={fill}": entry(b(f"solid_rocket_motor_{fill}")) for fill in stages}))
    put_model("item/solid_rocket_motor", {
        "parent": b("solid_rocket_motor_cured"),
        "overrides": [{"predicate": {f"{NS}:fill": index / 2}, "model": b(f"solid_rocket_motor_{fill}")}
                      for index, fill in enumerate(stages)],
    })


def site_states():
    # North and north-west are the source tiles of the 3 x 3 perimeter.
    rot = {"north": ("edge", 0), "east": ("edge", 90), "south": ("edge", 180), "west": ("edge", 270),
           "north_west": ("corner", 0), "north_east": ("corner", 90), "south_east": ("corner", 180),
           "south_west": ("corner", 270), "center": ("center", 0)}
    put_state("launch_pad", variants({f"part={p}": entry(b(f"launch_pad/{m}"), y=y) for p, (m, y) in rot.items()}))
    item_from_block("launch_pad", b("launch_pad/center"))
    for name in ("launch_rail", "targeting_computer", "blast_deflector"):
        horizontal_south(name, lambda c: b(name))
    horizontal_south("launch_controller", lambda c: b("launch_controller_powered" if c["powered"] == "true"
                                                      else "launch_controller"), {"powered": ("false", "true")})
    for name in ("umbilical_mast", "launch_clamp"):
        horizontal_south(name, lambda c: b(name + "/block"), item=False)
    horizontal_south("silo_hatch", lambda c: b("silo_hatch/block"), {"open": ("false", "true")}, item=False)
    for name in ("radar_dish", "telemetry_receiver"):
        put_state(name, variants({"": entry(b(name + "/block"))}))
    put_state("warning_siren", variants({"powered=false": entry(b("warning_siren/block")),
                                         "powered=true": entry(b("warning_siren/block"))}))
    put_state("drone_dock", variants({"": entry(b("drone_dock"))}))
    item_from_block("drone_dock")


def glow_models():
    # Split the flame across crossed planes, with no coincident faces of the same winding.
    for name, tex, w in (("liquid_rocket_engine", "engine_flame", 5), ("solid_rocket_motor", "motor_flame", 4)):
        els = []
        for axis, sides in ((0, ("north", "south")), (2, ("east", "west"))):
            lo, hi = [8, 0, 8], [8, 16, 8]
            lo[axis], hi[axis] = 8-w, 8+w
            els.append(el(lo, hi, "#flame", faces=sides, shade=False))
        put_model(f"block/{name}/glow", model({"flame": b(tex), "particle": b(tex)}, els,
                                              render_type="minecraft:translucent"))


def fluids():
    for f in ("rocket_fuel", "propellant_slurry"):
        put_model(f"block/{f}", {"textures": {"particle": b(f + "_still")}})
        put_state(f, variants({"": entry(b(f))}))
        put_model(f"item/{f}_bucket", {"parent": "neoforge:item/bucket", "loader": "neoforge:fluid_container",
                                      "textures": {"fluid": f"{NS}:item/{f}_bucket_mask",
                                                   "cover": f"{NS}:item/{f}_bucket_rim"},
                                      "cover_is_mask": False, "fluid": f"{NS}:{f}"})


ITEMS = ["raw_wolframite", "crushed_raw_wolframite", "tungsten_ingot", "tungsten_nugget", "duralumin_ingot",
         "duralumin_nugget", "duralumin_sheet", "nitre", "rocket_nozzle_blank", "rocket_nozzle",
         "incomplete_guidance_circuit", "guidance_circuit", "rocket_scrap"]


def items():
    for i in ITEMS:
        item_generated(i)
    put_model("item/target_designator", {"parent": "minecraft:item/handheld",
                                         "textures": {"layer0": f"{NS}:item/target_designator"}})
    put_model("item/packed_rocket", packed_rocket())


# The renderer builds the model from the stack's own sections. Only the GUI view has a
# width limit. Keep the hand transforms in sync with tools/preview_held.py.
PACKED_ROCKET_DISPLAY = {
    # Third person: carried over the head (OverheadCarry raises both arms), lying sideways across the shoulders,
    # nose to the holding hand's side, hull resting on the head and hands, a little forward of the head.
    "thirdperson_righthand": {"rotation": [-70, 0, -90], "translation": [-6, 0.7, -6.5], "scale": [1, 1, 1]},
    "thirdperson_lefthand": {"rotation": [-70, 0, -90], "translation": [-6, 0.7, -6.5], "scale": [1, 1, 1]},
    # first person: sideways across the top of the view, just above the head
    "firstperson_righthand": {"rotation": [-10, 180, 90], "translation": [-4, 15.5, 3], "scale": [0.31, 0.31, 0.31]},
    "firstperson_lefthand": {"rotation": [-10, 180, 90], "translation": [-4, 15.5, 3], "scale": [0.31, 0.31, 0.31]},
    "gui": {"rotation": [23, -50, -45], "translation": [0, 0, 0], "scale": [0.475, 0.475, 0.475]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
    "fixed": {"rotation": [0, 180, -45], "translation": [0, 0, 0], "scale": [0.38, 0.38, 0.38]},
    "head": {"rotation": [0, 0, 0], "translation": [0, 15, 0], "scale": [0.3, 0.3, 0.3]},
}


def packed_rocket():
    return {"parent": "minecraft:builtin/entity", "gui_light": "side",
            "textures": {"particle": f"{NS}:block/rocket_hull"}, "display": PACKED_ROCKET_DISPLAY}


def build():
    import res_rocket, res_machines, res_drone, res_defence

    OUT.clear()
    resources()
    machine_states()
    segment_states()
    site_states()
    glow_models()
    fluids()
    items()
    for family in (res_rocket, res_machines, res_drone, res_defence):
        for path, m in family.all_models().items():
            put_model(path, m)
    res_defence.states(put_state, put_model)
