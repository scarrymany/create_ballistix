"""Block states, block models, partial models and item models."""
from mdl import *

OUT = {}  # path under assets/create_ballistix/ -> json


def put_model(path, m):
    OUT[f"models/{path}.json"] = m


def put_state(name, s):
    OUT[f"blockstates/{name}.json"] = s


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
    for n in ("bauxite", "raw_wolframite_block", "tungsten_block", "duralumin_block", "cut_bauxite",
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
                put_model(f"block/{name}{suffix}", {"parent": f"create:block/{folder}/block{suffix}", "textures": {
                    "casing": b("duralumin_casing"), "particle": b("duralumin_casing"),
                    "4": b("duralumin_gearbox"), "1": "minecraft:block/stripped_dark_oak_log_top",
                    "side": b("duralumin_encased_cogwheel_side" + ("_connected" if large else ""))}})
                for axis, (x, y) in (("y", (0, 0)), ("x", (90, 90)), ("z", (90, 180))):
                    v[f"axis={axis},bottom_shaft={str(bottom).lower()},top_shaft={str(top).lower()}"] = \
                        entry(b(name + suffix), x=x, y=y)
        put_state(name, variants(v))


# ------------------------------------------------------------------ C: machines

def caster():
    t = {"side": b("propellant_caster_side"), "axis": b("propellant_caster_axis"),
         "top": b("propellant_caster_top"), "bottom": b("propellant_caster_bottom"),
         "particle": b("propellant_caster_side"), "frame": b("duralumin_casing")}
    # authored with the shaft along X (openings east/west)
    body = el((0, 6, 0), (16, 16, 16), {"north": "#side", "south": "#side", "east": "#axis", "west": "#axis",
                                        "up": "#top", "down": "#bottom"}, name="body")
    collar = el((4, 4, 4), (12, 6, 12), "#bottom", faces=("north", "east", "south", "west", "down"), name="collar")
    put_model("block/propellant_caster/block", model(t, [body, collar]))
    nz = {"nozzle": b("propellant_caster_nozzle"), "particle": b("propellant_caster_nozzle")}
    put_model("block/propellant_caster/nozzle", model(nz, [
        el((5, 2, 5), (11, 6, 11), "#nozzle", faces=("north", "east", "south", "west", "down")),
        el((6.5, 0.5, 6.5), (9.5, 2, 9.5), "#nozzle", faces=("north", "east", "south", "west", "down"))]))
    shaft = {"axis": "create:block/axis", "axis_top": "create:block/axis_top"}
    item = model(dict(t, **nz, **shaft), [body, collar,
                                          el((5, 2, 5), (11, 4, 11), "#nozzle"),
                                          el((0, 9, 6), (16, 13, 10), {"east": "#axis_top", "west": "#axis_top",
                                                                       "north": "#axis", "south": "#axis",
                                                                       "up": "#axis", "down": "#axis"})])
    put_model("item/propellant_caster", item)
    v = {}
    for f in HORIZONTAL:
        y = 0 if f in ("east", "west") else 90
        v[f"facing={f}"] = entry(b("propellant_caster/block"), y=y)
    put_state("propellant_caster", variants(v))


def curing():
    t = {"side": b("curing_chamber_side"), "front": b("curing_chamber_front"),
         "front_lit": b("curing_chamber_front_lit"), "upper": b("curing_chamber_front_upper"),
         "top": b("curing_chamber_top"), "particle": b("curing_chamber_side")}
    for half in ("lower", "upper"):
        for lit in (False, True):
            h = 16 if half == "lower" else 14
            front = "#front_lit" if lit else "#front"
            if half == "upper":
                front = "#upper"
            faces = {"north": "#side", "east": "#side", "west": "#side", "south": front,
                     "up": "#top", "down": "#top"}
            els = [el((0, 0, 0), (16, h, 16), faces, cull={"down": "down"} if half == "lower" else None)]
            if half == "upper":
                els.append(el((5, 14, 5), (11, 16, 11), "#side", faces=("north", "east", "south", "west", "up")))
            put_model(f"block/curing_chamber/{half}{'_lit' if lit else ''}", model(t, els))
    horizontal_south("curing_chamber", lambda c: b(f"curing_chamber/{c['half']}{'_lit' if c['lit'] == 'true' else ''}"),
                     {"half": ("lower", "upper"), "lit": ("false", "true")},
                     item_model=b("curing_chamber/item"))
    put_model("block/curing_chamber/item", model(t, [
        el((2, 0, 2), (14, 9, 14), {"north": "#side", "east": "#side", "west": "#side", "south": "#front",
                                    "up": "#top", "down": "#top"}),
        el((2, 9, 2), (14, 16, 14), {"north": "#side", "east": "#side", "west": "#side", "south": "#upper",
                                     "up": "#top", "down": "#top"})]))


def lathe():
    t = {"base": b("nozzle_lathe_base"), "bed": b("nozzle_lathe_bed"), "head": b("nozzle_lathe_head"),
         "frame": b("duralumin_casing"), "particle": b("nozzle_lathe_base")}
    els = [
        el((0, 0, 0), (16, 4, 16), {"north": "#base", "east": "#base", "south": "#base", "west": "#base",
                                    "up": "#bed", "down": "#base"}, cull={"down": "down"}, name="bed"),
        el((1, 4, 0), (15, 13, 4), {"north": "#head", "east": "#frame", "south": "#head", "west": "#frame",
                                    "up": "#frame", "down": "#frame"}, name="headstock"),
        el((4, 4, 12), (12, 12, 15), "#frame", name="tailstock"),
        el((7, 7, 15), (9, 9, 16), "#base", name="quill"),
    ]
    put_model("block/nozzle_lathe/block", model(t, els))
    # the spindle is Create's own shaft texture, laid along Z (rotates around (8,8))
    sp = {"spindle": "create:block/axis", "chuck": b("nozzle_lathe_chuck"), "particle": "create:block/axis"}
    shaft = {f: {"texture": "#spindle", "uv": [6, 0, 10, 8], **({"rotation": 90} if f in ("east", "west") else {})}
             for f in ("east", "west", "up", "down")}
    spindle = [{"from": [6, 6, 4], "to": [10, 10, 12], "faces": shaft},
               el((5, 5, 4), (11, 11, 6), {"north": "#chuck", "south": "#chuck", "east": "#spindle",
                                           "west": "#spindle", "up": "#spindle", "down": "#spindle"})]
    put_model("block/nozzle_lathe/spindle", model(sp, spindle))
    put_model("item/nozzle_lathe", model(dict(t, **sp), els + spindle))
    # input on the back: front (tailstock side, facing) = SOUTH as authored
    horizontal_south("nozzle_lathe", lambda c: b("nozzle_lathe/block"), item=False)


# ------------------------------------------------------------------ D: rocket segments

HULL_FACES = ("north", "east", "south", "west")


def hull_el(y0, y1, side="#side", end="#end", r=(2, 14), ends=True):
    faces = {f: side for f in HULL_FACES}
    if ends:
        faces["up"] = end
        faces["down"] = end
    return el((r[0], y0, r[0]), (r[1], y1, r[1]), faces)


def segment(name, textures, els, state=None, item=True):
    textures.setdefault("particle", b("rocket_hull"))
    textures.setdefault("band", b("rocket_band"))
    textures.setdefault("rail", b("rocket_rail"))
    put_model(f"block/{name}", model(textures, els))
    if state is None:
        put_state(name, variants({"": entry(b(name))}))
    if item:
        item_from_block(name)


# Segment kit, after the way Ad Astra builds its rockets out of boxes (studied, not copied): a square hull, a corner
# rail on each edge standing half a pixel proud, and a wider band at each joint so a stack reads as panels bolted
# together. Octagonal parts (bells, rings) are a square plus the same square turned 45 degrees.

def rails(y0, y1, inset=1.5, w=2):
    out = []
    for (x, z) in ((inset, inset), (16 - inset - w, inset), (inset, 16 - inset - w), (16 - inset - w, 16 - inset - w)):
        out.append(el((x, y0, z), (x + w, y1, z + w), "#rail", faces=HULL_FACES + ("up", "down")))
    return out


def band(y0, y1, r=(1, 15)):
    return el((r[0], y0, r[0]), (r[1], y1, r[1]), {**{f: "#band" for f in HULL_FACES}, "up": "#end", "down": "#end"})


def octo(y0, y1, half, tex, faces=None, down=None, up=None):
    """A square of half-width `half` plus its 45 degree twin: an octagonal ring/disc."""
    f = {k: tex for k in (faces or HULL_FACES)}
    if down:
        f["down"] = down
    if up:
        f["up"] = up
    a, c = 8 - half, 8 + half
    # four squares at 22.5 degree steps make a near-round 16-point outline
    return [el((a, y0, a), (c, y1, c), f)] + [el((a, y0, a), (c, y1, c), f, rot=(ang, "y", (8, 8, 8)))
                                              for ang in (22.5, 45, -22.5)]


def body(y0=0, y1=16, top_band=True, bottom_band=True, side="#side"):
    out = [hull_el(y0, y1, side=side)] + rails(y0, y1)
    if bottom_band:
        out.append(band(y0, y0 + 1.5))
    if top_band:
        out.append(band(y1 - 1.5, y1))
    return out


def rocket():
    end = b("rocket_hull_end")
    # nose: an ogive of near-round rings (see octo) stepping in towards a red spire, with a band at the joint
    nose = [band(0, 1.5)]
    for (y0, y1, half) in ((0, 3, 6), (3, 6, 5.5), (6, 8.5, 4.75), (8.5, 10.5, 3.75), (10.5, 12.5, 2.75),
                           (12.5, 14, 1.75)):
        tex = "#tip" if y0 >= 10.5 else "#side"
        nose += octo(y0, y1, half, tex, up="#tip" if y0 >= 10.5 else "#end", down="#end" if y0 == 0 else None)
    nose += [el((7.5, 14, 7.5), (8.5, 16, 8.5), "#tip")]
    segment("nose_cone", {"side": b("nose_cone"), "panel": b("nose_cone"), "end": end, "tip": b("nose_cone_tip")}, nose)

    segment("guidance_module", {"side": b("guidance_module"), "end": end, "antenna": b("telemetry_antenna"),
                                "window": b("rocket_window")},
            body() + [el((5, 5, 13.5), (11, 11, 14.5), "#window", faces=("south", "east", "west", "up", "down")),
                      el((10.5, 15.5, 7.5), (11.5, 18, 8.5), "#antenna",
                         uv={k: [7, 2, 8, 4.5] for k in HULL_FACES}),
                      el((10, 17.5, 7), (12, 18.5, 9), "#antenna",
                         uv={**{k: [6, 0, 8, 1] for k in HULL_FACES}, "up": [6, 0, 8, 2], "down": [6, 0, 8, 2]})])
    for w in ("he", "incendiary", "cluster", "bunker_buster", "mining_charge"):
        segment(f"{w}_warhead", {"side": b(f"{w}_warhead"), "end": end}, body())
    segment("liquid_fuel_tank", {"side": b("liquid_fuel_tank"), "end": end, "pipe": b("rocket_pipe")},
            body() + [el((14, 1.5, 10), (15.5, 14.5, 11.5), "#pipe"),
                      el((13.5, 4, 9.5), (16, 5, 12), "#band"), el((13.5, 11, 9.5), (16, 12, 12), "#band")])
    segment("liquid_rocket_engine", {"side": b("liquid_rocket_engine"), "end": end,
                                     "bell": b("rocket_nozzle_bell"), "inside": b("rocket_nozzle_inside")},
            body(7, 16) + [el((3, 5.5, 3), (13, 7, 13), "#rail")] +
            octo(4, 5.5, 2.5, "#bell") + octo(2, 4, 3.5, "#bell") +
            octo(0, 2, 4.5, "#bell", down="#inside") +
            [el((3.5, 3, 7.5), (4.5, 7, 8.5), "#rail"), el((11.5, 3, 7.5), (12.5, 7, 8.5), "#rail")])
    # solid motor: one model per fill stage
    v = {}
    for fill in ("empty", "uncured", "cured"):
        put_model(f"block/solid_rocket_motor_{fill}", model(
            {"side": b(f"solid_rocket_motor_{fill}"), "top": b(f"solid_rocket_motor_top_{fill}"), "end": end,
             "bell": b("rocket_nozzle_bell"), "inside": b("rocket_nozzle_inside"), "band": b("rocket_band"),
             "rail": b("rocket_rail"), "particle": b(f"solid_rocket_motor_{fill}")},
            [el((2.5, 2, 2.5), (13.5, 16, 13.5), {**{f: "#side" for f in HULL_FACES}, "up": "#top", "down": "#end"}),
             band(2, 3.5, (1.5, 14.5)), band(8.25, 9.75, (1.5, 14.5)), band(14.5, 16, (1.5, 14.5))] +
            octo(0, 2, 3.5, "#bell", down="#inside")))
        v[f"fill={fill}"] = entry(b(f"solid_rocket_motor_{fill}"))
    put_state("solid_rocket_motor", variants(v))
    put_model("item/solid_rocket_motor", {"parent": b("solid_rocket_motor_cured"), "overrides": [
        {"predicate": {f"{NS}:fill": 0.0}, "model": b("solid_rocket_motor_empty")},
        {"predicate": {f"{NS}:fill": 0.5}, "model": b("solid_rocket_motor_uncured")},
        {"predicate": {f"{NS}:fill": 1.0}, "model": b("solid_rocket_motor_cured")}]})
    # fins: two crossed plates turned 45 degrees, so four swept fins stand out from the hull's corners
    fins = body()
    for ang in (45, -45):
        for (x0, x1, y0, y1) in ((-9, 25, 0, 7), (-6, 22, 7, 10), (-2.5, 18.5, 10, 13)):
            # explicit UVs: the plates reach past the block, where projected UVs would leave the sprite
            u0, u1 = (x0 + 9) * 16 / 34, (x1 + 9) * 16 / 34
            v0, v1 = 16 - y1, 16 - y0
            fins.append(el((x0, y0, 7.5), (x1, y1, 8.5), "#fin", rot=(ang, "y", (8, 8, 8)),
                           uv={"north": [u0, v0, u1, v1], "south": [u0, v0, u1, v1], "east": [0, v0, 1, v1],
                               "west": [0, v0, 1, v1], "up": [u0, 0, u1, 1], "down": [u0, 15, u1, 16]}))
    segment("fin_section", {"side": b("rocket_hull"), "end": end, "fin": b("fin_section_fin")}, fins)
    segment("stage_separator", {"side": b("stage_separator"), "end": end, "bolt": b("rocket_band")}, [
        hull_el(0, 6), hull_el(10, 16), el((3.5, 6, 3.5), (12.5, 10, 12.5), "#rail", faces=HULL_FACES),
        band(7, 9), band(0, 1.5), band(14.5, 16)] + rails(0, 6) + rails(10, 16) +
        [el((x, 6.5, z), (x + 1, 9.5, z + 1), "#bolt") for (x, z) in ((0.5, 7.5), (14.5, 7.5), (7.5, 0.5), (7.5, 14.5))])
    # exhaust glow partials (translucent, full bright): the flame fills the block below the nozzle
    for name, tex in (("liquid_rocket_engine/glow", "engine_flame"), ("solid_rocket_motor/glow", "motor_flame")):
        w = (4, 12) if "solid" in name else (3, 13)
        put_model(f"block/{name}", model({"flame": b(tex), "particle": b(tex)}, [
            el((w[0], 0, 8), (w[1], 16, 8), "#flame", faces=("north", "south"), shade=False),
            el((8, 0, w[0]), (8, 16, w[1]), "#flame", faces=("east", "west"), shade=False),
            el((w[0] + 2, -8, 8), (w[1] - 2, 0, 8), "#flame", faces=("north", "south"), shade=False,
               uv={"north": [4, 8, 12, 16], "south": [4, 8, 12, 16]}),
            el((8, -8, w[0] + 2), (8, 0, w[1] - 2), "#flame", faces=("east", "west"), shade=False,
               uv={"east": [4, 8, 12, 16], "west": [4, 8, 12, 16]})], render_type="translucent"))


# ------------------------------------------------------------------ E: launch infrastructure

def pad():
    t = {"side": b("launch_pad_side"), "bottom": b("launch_pad_bottom"), "particle": b("launch_pad_side")}
    for part in ("center", "edge", "corner"):
        tt = dict(t, top=b(f"launch_pad_{part}"))
        put_model(f"block/launch_pad/{part}", model(tt, [el((0, 0, 0), (16, 16, 16), {
            **{f: "#side" for f in HULL_FACES}, "up": "#top", "down": "#bottom"}, cull=FULL_CULL)]))
    # edge texture is drawn for the NORTH edge, corner for NORTH_WEST; rotate clockwise for the others
    rot = {"north": ("edge", 0), "east": ("edge", 90), "south": ("edge", 180), "west": ("edge", 270),
           "north_west": ("corner", 0), "north_east": ("corner", 90), "south_east": ("corner", 180),
           "south_west": ("corner", 270), "center": ("center", 0)}
    put_state("launch_pad", variants({f"part={p}": entry(b(f"launch_pad/{m}"), y=y) for p, (m, y) in rot.items()}))
    item_from_block("launch_pad", b("launch_pad/center"))


def rail():
    # facing points at the rocket; authored facing SOUTH: truss on the north side, guide reaching south
    t = {"truss": b("launch_rail"), "frame": b("rocket_hull"), "particle": b("launch_rail")}
    els = [el((1, 0, 0), (15, 16, 5), "#truss", cull={"up": "up", "down": "down"}),
           el((6.5, 0, 5), (9.5, 16, 16), {"east": "#frame", "west": "#frame", "south": "#frame", "up": "#frame",
                                           "down": "#frame"}, cull={"up": "up", "down": "down"})]
    put_model("block/launch_rail", model(t, els, render_type="cutout"))
    horizontal_south("launch_rail", lambda c: b("launch_rail"))


def mast():
    # base and core are Create's andesite casing; the lattice tower, valve, arm and hose are ours
    t = {"tower": b("umbilical_mast_tower"), "base": "create:block/andesite_casing", "valve": b("umbilical_mast_valve"),
         "particle": "create:block/andesite_casing"}
    els = [el((2, 0, 2), (14, 4, 14), "#base", cull={"down": "down"}),
           el((5, 4, 5), (11, 16, 11), "#tower", faces=HULL_FACES),
           el((7, 4, 7), (9, 16, 9), "#base", faces=HULL_FACES),
           el((5, 16, 5), (11, 16, 11), "#base", faces=("up",)),
           el((4, 6, 11), (12, 10, 13), "#valve")]
    put_model("block/umbilical_mast/block", model(t, els, render_type="cutout"))
    a = {"arm": b("umbilical_mast_arm"), "hose": b("umbilical_mast_hose"), "particle": b("umbilical_mast_arm")}
    arm = [el((7, 11, 8), (9, 13, 16), "#arm"),
           el((6, 10, 16), (10, 14, 18), "#hose"),
           el((7.5, 6, 15), (8.5, 11, 16), "#hose")]
    put_model("block/umbilical_mast/arm", model(a, arm))
    horizontal_south("umbilical_mast", lambda c: b("umbilical_mast/block"))
    put_model("item/umbilical_mast", model(dict(t, **a), els + arm[:1], render_type="cutout"))


def controller():
    t = {"side": b("launch_controller_side"), "front": b("launch_controller_front"),
         "panel": b("launch_controller_panel"), "top": b("launch_controller_top"),
         "particle": b("launch_controller_side")}
    els = [el((0, 0, 0), (16, 8, 16), {"north": "#side", "east": "#side", "west": "#side", "south": "#front",
                                       "up": "#top", "down": "#side"}, cull={"down": "down"}),
           el((0, 8, 0), (16, 14, 6), {"north": "#side", "east": "#side", "west": "#side", "south": "#side",
                                       "up": "#top", "down": "#side"}),
           el((0.5, 8, 4), (15.5, 9, 18), {"up": "#panel", "south": "#side", "east": "#side", "west": "#side"},
              rot=(-22.5, "x", (8, 8, 6)))]
    put_model("block/launch_controller", model(t, els))
    # the powered variant only changes the light; same model
    horizontal_south("launch_controller", lambda c: b("launch_controller"), {"powered": ("false", "true")})


def computer():
    t = {"side": b("launch_controller_side"), "screen": b("targeting_computer_screen"),
         "keys": b("targeting_computer_keys"), "top": b("launch_controller_top"),
         "particle": b("launch_controller_side")}
    els = [el((0, 0, 0), (16, 8, 16), {"north": "#side", "east": "#side", "west": "#side", "south": "#side",
                                       "up": "#keys", "down": "#side"}, cull={"down": "down"}),
           el((1, 8, 1), (15, 14, 11), {"north": "#side", "east": "#side", "west": "#side", "south": "#screen",
                                        "up": "#top", "down": "#side"})]
    put_model("block/targeting_computer", model(t, els))
    horizontal_south("targeting_computer", lambda c: b("targeting_computer"))


def deflector():
    t = {"plate": b("blast_deflector"), "frame": b("tungsten_casing"), "particle": b("blast_deflector")}
    # exhaust is turned towards facing (SOUTH as authored): the wall stands on the north side
    els = [el((0, 0, 0), (16, 4, 16), "#frame", cull={"down": "down"}),
           el((0, 4, 0), (16, 16, 4), {"north": "#frame", "south": "#plate", "east": "#frame", "west": "#frame",
                                       "up": "#frame"}),
           el((0, 4, 4), (16, 8, 8), {"south": "#plate", "up": "#plate", "east": "#frame", "west": "#frame"}),
           el((0, 4, 8), (16, 6, 11), {"south": "#plate", "up": "#plate", "east": "#frame", "west": "#frame"})]
    put_model("block/blast_deflector", model(t, els))
    horizontal_south("blast_deflector", lambda c: b("blast_deflector"))


def hatch():
    t = {"housing": b("silo_hatch_housing"), "particle": b("silo_hatch_housing"),
         "axis": "create:block/axis", "axis_top": "create:block/axis_top"}
    # hinge on the SOUTH edge as authored; the leaf is a partial, the shaft runs along X through the hinge
    els = [el((0, 6, 13), (16, 10, 16), "#housing"),
           el((0, 10, 14), (16, 11, 16), "#housing", faces=("north", "up", "east", "west"))]
    put_model("block/silo_hatch/block", model(t, els))
    leaf = {"leaf": b("silo_hatch_leaf"), "frame": b("tungsten_casing"), "particle": b("silo_hatch_leaf")}
    put_model("block/silo_hatch/leaf", model(leaf, [
        el((0, 10, 0), (16, 16, 16), {"up": "#leaf", "down": "#frame", "north": "#frame", "south": "#frame",
                                      "east": "#frame", "west": "#frame"})]))
    v = {}
    for f in HORIZONTAL:
        for o in ("false", "true"):
            v[f"facing={f},open={o}"] = entry(b("silo_hatch/block"), y=y_south(f))
    put_state("silo_hatch", variants(v))
    put_model("item/silo_hatch", model(dict(t, **leaf), els + [el((0, 10, 0), (16, 16, 16), {
        "up": "#leaf", "down": "#frame", "north": "#frame", "south": "#frame", "east": "#frame", "west": "#frame"})]))


def radar():
    t = {"base": b("radar_dish_base"), "frame": b("duralumin_casing"), "particle": b("radar_dish_base")}
    els = [el((3, 0, 3), (13, 6, 13), "#base", cull={"down": "down"}),
           el((6, 6, 6), (10, 9, 10), "#frame")]
    put_model("block/radar_dish/block", model(t, els))
    d = {"mesh": b("radar_dish_mesh"), "feed": b("radar_dish_feed"), "frame": b("duralumin_casing"),
         "particle": b("radar_dish_mesh")}
    dish = [el((7, 9, 7), (9, 14, 9), "#feed"),
            el((-4, 10, 8), (20, 22, 9), "#mesh", rot=(-22.5, "x", (8, 14, 8.5))),
            el((-4, 10, 7.5), (-3, 22, 9.5), "#frame", rot=(-22.5, "x", (8, 14, 8.5))),
            el((19, 10, 7.5), (20, 22, 9.5), "#frame", rot=(-22.5, "x", (8, 14, 8.5))),
            el((7.5, 14, 2), (8.5, 15, 8), "#feed", rot=(-22.5, "x", (8, 14, 8.5))),
            el((7, 13.5, 1), (9, 15.5, 3), "#feed")]
    put_model("block/radar_dish/dish", model(d, dish))
    put_state("radar_dish", variants({"": entry(b("radar_dish/block"))}))
    put_model("item/radar_dish", model(dict(t, **d), els + dish, extra={"display": {
        "gui": {"rotation": [30, 225, 0], "scale": [0.45, 0.45, 0.45]},
        "fixed": {"scale": [0.5, 0.5, 0.5]}}}))


def telemetry():
    t = {"base": "create:block/andesite_casing", "ant": b("telemetry_antenna"), "frame": "create:block/andesite_casing",
         "particle": "create:block/andesite_casing"}
    els = [el((3, 0, 3), (13, 5, 13), {"north": "#base", "east": "#base", "south": "#base", "west": "#base",
                                       "up": "#frame", "down": "#frame"}, cull={"down": "down"}),
           el((7.5, 5, 7.5), (8.5, 15, 8.5), "#ant"),
           el((5, 11, 7.5), (11, 12, 8.5), "#ant"),
           el((6, 8, 7.5), (10, 9, 8.5), "#ant")]
    put_model("block/telemetry_receiver/block", model(t, els))
    put_model("block/telemetry_receiver/light", model({"light": b("telemetry_light"), "particle": b("telemetry_light")},
                                                      [el((7, 15, 7), (9, 17, 9), "#light", shade=False)]))
    put_state("telemetry_receiver", variants({"": entry(b("telemetry_receiver/block"))}))
    put_model("item/telemetry_receiver", model(dict(t, light=b("telemetry_light")), els + [
        el((7, 15, 7), (9, 17, 9), "#light")]))


def clamp():
    # block model authored for facing SOUTH (rocket to the south): base on the north side
    t = {"base": "create:block/industrial_iron_block", "particle": "create:block/industrial_iron_block"}
    base = [el((0, 0, 0), (16, 4, 6), "#base", cull={"down": "down"})]
    put_model("block/launch_clamp/block", model(t, base))
    # jaw partial authored gripping NORTH (renderer turns it by horizontalAngle(facing) + 180), hinge at y4 z12
    j = {"arm": b("launch_clamp_arm"), "pad": b("launch_clamp_pad"), "particle": b("launch_clamp_arm")}
    jaw = [el((3, 4, 11), (13, 12, 16), "#arm"),
           el((4, 12, 0), (12, 15, 14), "#arm"),
           el((4, 8, -2), (12, 15, 0), "#pad")]
    put_model("block/launch_clamp/jaw", model(j, jaw))
    horizontal_south("launch_clamp", lambda c: b("launch_clamp/block"))
    # item: base plus the jaw turned to grip south
    put_model("item/launch_clamp", model(dict(t, **j), base + [
        el((3, 4, 0), (13, 12, 5), "#arm"), el((4, 12, 2), (12, 15, 16), "#arm")]))


def siren():
    t = {"base": "create:block/industrial_iron_block", "particle": "create:block/industrial_iron_block"}
    base = [el((4, 0, 4), (12, 4, 12), "#base", cull={"down": "down"})]
    put_model("block/warning_siren/block", model(t, base))
    h = {"head": b("warning_siren_head"), "lens": b("warning_siren_lens"), "particle": b("warning_siren_head")}
    head = [el((3, 4, 3), (13, 12, 13), {"north": "#head", "east": "#head", "south": "#lens", "west": "#head",
                                         "up": "#head", "down": "#head"}),
            el((5, 5, 13), (11, 11, 15), {"south": "#lens", "east": "#head", "west": "#head", "up": "#head",
                                          "down": "#head"}),
            el((7, 12, 7), (9, 14, 9), "#head")]
    put_model("block/warning_siren/head", model(h, head))
    put_state("warning_siren", variants({"powered=false": entry(b("warning_siren/block")),
                                         "powered=true": entry(b("warning_siren/block"))}))
    put_model("item/warning_siren", model(dict(t, **h), base + head))


def fluids():
    for f in ("rocket_fuel", "propellant_slurry"):
        put_model(f"block/{f}", {"textures": {"particle": b(f + "_still")}})
        put_state(f, variants({"": entry(b(f))}))
        put_model(f"item/{f}_bucket", {"parent": "neoforge:item/bucket", "loader": "neoforge:fluid_container",
                                      "fluid": f"{NS}:{f}"})


ITEMS = ["raw_wolframite", "crushed_raw_wolframite", "tungsten_ingot", "tungsten_nugget", "duralumin_ingot",
         "duralumin_nugget", "duralumin_sheet", "nitre", "rocket_nozzle_blank", "rocket_nozzle",
         "incomplete_guidance_circuit", "guidance_circuit"]


def items():
    for i in ITEMS:
        item_generated(i)
    put_model("item/target_designator", {"parent": "minecraft:item/handheld",
                                         "textures": {"layer0": f"{NS}:item/target_designator"}})
    put_model("item/packed_rocket", packed_rocket())


# The packed rocket is drawn by PackedRocketItemRenderer: the real segment models, centred in the unit cube,
# axis along +y, at most 3 blocks long. These transforms lay it along the forearm like a launcher tube (the
# held pose Ad Astra uses for its rockets, worked out again for a centred model) and stand it diagonally in
# the slot. tools/preview_held.py draws every view from this JSON.
PACKED_ROCKET_DISPLAY = {
    # In the hands the renderer draws the rocket at full size (1:1 with the placed rocket), as Ad Astra does.
    # Third person: carried over the head (OverheadCarry raises both arms), lying sideways across the shoulders,
    # nose to the holding hand's side, hull resting on the head and hands, a little forward of the head.
    "thirdperson_righthand": {"rotation": [-70, 0, -90], "translation": [-6, 0.7, -6.5], "scale": [1, 1, 1]},
    "thirdperson_lefthand": {"rotation": [-70, 0, -90], "translation": [-6, 0.7, -6.5], "scale": [1, 1, 1]},
    # first person: sideways across the top of the view, just above the head
    "firstperson_righthand": {"rotation": [-10, 180, 90], "translation": [-4, 14.5, 1], "scale": [0.45, 0.45, 0.45]},
    "firstperson_lefthand": {"rotation": [-10, 180, 90], "translation": [-4, 14.5, 1], "scale": [0.45, 0.45, 0.45]},
    "gui": {"rotation": [20, 30, -45], "translation": [0, 0, 0], "scale": [0.42, 0.42, 0.42]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
    "fixed": {"rotation": [0, 180, -45], "translation": [0, 0, 0], "scale": [0.38, 0.38, 0.38]},
    "head": {"rotation": [0, 0, 0], "translation": [0, 15, 0], "scale": [0.3, 0.3, 0.3]},
}


def packed_rocket():
    return {"parent": "minecraft:builtin/entity", "gui_light": "side",
            "textures": {"particle": f"{NS}:block/rocket_hull"}, "display": PACKED_ROCKET_DISPLAY}


def build():
    resources()
    caster()
    curing()
    lathe()
    rocket()
    pad()
    rail()
    mast()
    controller()
    computer()
    deflector()
    hatch()
    radar()
    telemetry()
    clamp()
    siren()
    fluids()
    items()
    # third pass: rocket segments, launch pad and lathe rebuilt (tools/res_rocket.py)
    import res_rocket
    for path, m in res_rocket.all_models().items():
        put_model(path, m)
    # third pass: launch-site blocks and machines rebuilt in Create's textures (tools/res_machines.py)
    import res_machines
    for path, m in res_machines.all_models().items():
        put_model(path, m)
    # recon drone and its tablet (tools/res_drone.py)
    import res_drone
    for path, m in res_drone.all_models().items():
        put_model(path, m)
    put_state("drone_dock", variants({"": entry(b("drone_dock"))}))
    item_from_block("drone_dock")
    # air defence (tools/res_defence.py)
    import res_defence
    for path, m in res_defence.all_models().items():
        put_model(path, m)
    res_defence.states(put_state, put_model)
