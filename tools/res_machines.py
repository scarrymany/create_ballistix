"""Launch-site blocks and machines, third pass, in the same language as the rocket (tools/res_rocket.py).

Every surface is one of Create's own textures, referenced by id and never copied: andesite casing for machine
bodies, industrial iron for structure, dark metal for frames and plinths, andesite alloy, zinc, brass and copper
for fittings, railway casing for screens, Create's gearbox face where a shaft comes in. The moving parts keep the
pivots their renderers use (see the javadoc of each renderer); each function says which.

Built so tools/check_models.py finds nothing: faces that would lie on a shared plane are left out, parts only
touch.
"""
from mdl import *
from res_rocket import bx, IRON, IRON_TOP, DARK, GLASS, COPPER, ANDESITE, ALLOY, GEARBOX, AXIS, AXIS_TOP, ZINC, \
    BRASS, RED, FLAME

GEARBOX_TOP = "create:block/gearbox_top"
BRASS_CASING = "create:block/brass_casing"
RAILWAY = "create:block/railway_casing"
SLATS = "create:block/flap_display_front"
LIME = "minecraft:block/lime_concrete"
ORANGE = "minecraft:block/orange_concrete"
SIDES = ("north", "east", "south", "west")
ALL = SIDES + ("up", "down")


def but(*drop):
    """All faces except the given ones (faces that touch another part)."""
    return tuple(f for f in ALL if f not in drop)


def turn180(els):
    """The same elements turned half round the block's vertical axis (for item models of partials)."""
    out = []
    swap = {"north": "south", "south": "north", "east": "west", "west": "east", "up": "up", "down": "down"}
    for e in els:
        f, t = e["from"], e["to"]
        n = dict(e)
        n["from"] = [16 - t[0], f[1], 16 - t[2]]
        n["to"] = [16 - f[0], t[1], 16 - f[2]]
        n["faces"] = {swap[k]: dict(v) for k, v in e["faces"].items()}
        for v in n["faces"].values():
            v.pop("uv", None)
            v.pop("cullface", None)
        out.append(n)
    return out


FLOOR = {"down": "down"}


# ---------------------------------------------------------------- consoles

def console_base():
    """Dark plinth and an andesite-casing desk body, shared by the launch controller and the targeting computer."""
    return [bx((0, 0, 0), (16, 2, 16), "#dark", cull=FLOOR),
            bx((1, 2, 1), (15, 8, 15), "#casing", faces=but("down"))]


def controller():
    """Launch controller, authored facing SOUTH: a screen riser at the back, a brass deck at the front with the
    firing key under a zinc guard and two lamps (armed, ready)."""
    t = {"dark": DARK, "casing": ANDESITE, "iron": IRON, "screen": GLASS, "deck": BRASS_CASING, "zinc": ZINC,
         "red": RED, "lime": LIME, "amber": ORANGE, "particle": ANDESITE}
    els = console_base() + [
        bx((2, 8, 2), (14, 14, 6), {"south": "#screen", "north": "#iron", "east": "#iron", "west": "#iron",
                                    "up": "#dark"}, faces=but("down")),
        bx((2, 14, 1.5), (14, 15, 6.5), "#dark", faces=but()),                       # hood over the screen
        bx((2, 8, 6), (14, 9, 14), "#deck", faces=but("down", "north")),            # deck
        bx((6.5, 9, 9), (9.5, 10, 12), "#red", faces=but("down")),                   # firing key
        bx((5.5, 9, 8.5), (6.5, 11, 12.5), "#zinc", faces=but("down", "east")),      # guard
        bx((9.5, 9, 8.5), (10.5, 11, 12.5), "#zinc", faces=but("down", "west")),
        bx((3, 9, 11), (4, 10, 12), "#lime", faces=but("down")),
        bx((12, 9, 11), (13, 10, 12), "#amber", faces=but("down")),
    ]
    return {"block/launch_controller": model(t, els)}


def computer():
    """Targeting computer, authored facing SOUTH: a deep screen cabinet on the desk and a keyboard deck."""
    t = {"dark": DARK, "casing": ANDESITE, "iron": IRON, "screen": GLASS, "deck": BRASS_CASING, "zinc": ZINC,
         "lime": LIME, "particle": ANDESITE}
    els = console_base() + [
        bx((2, 8, 2), (14, 15, 10), {"south": "#screen", "north": "#iron", "east": "#iron", "west": "#iron",
                                     "up": "#iron"}, faces=but("down")),
        bx((1.5, 15, 1.5), (14.5, 16, 10.5), "#dark", faces=but()),                  # cabinet lid
        bx((3, 8, 11), (13, 9, 14), "#deck", faces=but("down")),                     # keyboard
        bx((4, 9, 11.5), (12, 9.5, 13.5), "#zinc", faces=but("down")),               # keys
        bx((12, 8, 10.5), (13, 9, 11), "#lime", faces=but("down")),                   # power lamp on the desk
    ]
    return {"block/targeting_computer": model(t, els)}


# ---------------------------------------------------------------- pad furniture

def deflector():
    """Blast deflector, authored with the exhaust turned SOUTH: a curved wall of dark plates stepping down from
    the north side, held between two industrial iron cheeks, on an iron base."""
    t = {"iron": IRON, "iron_top": IRON_TOP, "dark": DARK, "particle": DARK}
    els = [bx((0, 0, 0), (16, 2, 16), {"up": "#iron_top", "down": "#iron", **{f: "#iron" for f in SIDES}},
              cull=FLOOR)]
    steps = [(0, 3, 16), (3, 6, 12), (6, 9, 8), (9, 12, 5), (12, 14, 3)]
    for z0, z1, h in steps:
        els.append(bx((1, 2, z0), (15, h, z1), "#dark", faces=but("down", "east", "west")))
        for x0, x1, side in ((0, 1, "west"), (15, 16, "east")):
            drop = ("down", "east" if side == "west" else "west")
            els.append(bx((x0, 2, z0), (x1, h + 1, z1), "#iron", faces=but(*drop)))
    return {"block/blast_deflector": model(t, els)}


def clamp():
    """Launch clamp. Block authored with the missile to the SOUTH: a footing on the north half with two hinge
    brackets. Jaw partial authored gripping NORTH, hinged at y 4, z 12 (LaunchClampRenderer turns it half round
    and swings it up 70 degrees about that line); its grip touches the missile's skin two pixels into the next
    block."""
    t = {"dark": DARK, "iron": IRON, "iron_top": IRON_TOP, "alloy": ALLOY, "zinc": ZINC, "particle": IRON}
    base = [bx((0, 0, 0), (16, 1, 8), "#dark", cull=FLOOR),
            bx((1, 1, 0.5), (15, 4, 7.5), {"up": "#iron_top", **{f: "#iron" for f in SIDES}}, faces=but("down")),
            bx((3, 4, 2), (5, 7, 6), "#dark", faces=but("down")),
            bx((11, 4, 2), (13, 7, 6), "#dark", faces=but("down"))]
    jaw = [bx((5, 4, 10), (11, 13, 14), "#iron", faces=but("up")),                    # upright on the hinge
           bx((5, 13, 1), (11, 15, 14), {"up": "#iron_top", **{f: "#iron" for f in SIDES}, "down": "#iron"}),
           bx((4, 9, -1.5), (12, 15, 1), "#alloy", faces=but("south")),                # pad
           bx((5, 10, -2), (11, 14, -1.5), "#zinc", faces=but("south"))]               # grip
    return {"block/launch_clamp/block": model(t, base),
            "block/launch_clamp/jaw": model(t, jaw),
            "item/launch_clamp": model(t, base + turn180(jaw))}


def mast():
    """Umbilical mast, authored with the missile to the SOUTH: a dark footing with a casing collar, a four-post iron tower round a
    copper feed pipe, an iron valve with a zinc handwheel on the missile side. The arm partial swings up about (8, 12, 8)
    (UmbilicalMastRenderer) and its copper coupling meets the missile's skin at z 18."""
    t = {"casing": ANDESITE, "iron": IRON, "dark": DARK, "copper": COPPER, "brass": BRASS, "zinc": ZINC,
         "particle": ANDESITE}
    # the footing stays inside the tower's width, so stacked masts read as one tower with a collar per block
    els = [bx((3.5, 0, 3.5), (12.5, 2, 12.5), "#dark", cull=FLOOR),
           bx((4, 2, 4), (12, 3, 12), "#casing", faces=but("down")),
           bx((6.5, 3, 6.5), (9.5, 16, 9.5), "#copper", faces=but("down"))]
    posts = ((4.5, 4.5), (10, 4.5), (4.5, 10), (10, 10))
    for x, z in posts:
        els.append(bx((x, 3, z), (x + 1.5, 16, z + 1.5), "#iron", faces=but("down")))
    for y in (7, 13):
        els.append(bx((6, y, 4.5), (10, y + 1, 5.5), "#dark", faces=("north", "south", "up", "down")))
        els.append(bx((4.5, y, 6), (5.5, y + 1, 10), "#dark", faces=("east", "west", "up", "down")))
        els.append(bx((10.5, y, 6), (11.5, y + 1, 10), "#dark", faces=("east", "west", "up", "down")))
    els.append(bx((6, 4, 10.5), (10, 5, 11.5), "#dark", faces=("north", "south", "up", "down")))
    els.append(bx((4, 16, 4), (12, 17, 12), "#dark", faces=but()))                     # cap
    els.append(bx((6, 5.5, 11.5), (10, 9.5, 13.5), "#iron", faces=but()))              # valve body
    els.append(bx((7.5, 6.5, 9.5), (8.5, 7.5, 11.5), "#copper", faces=("east", "west", "up", "down")))  # feed
    els.append(bx((7.5, 9.5, 12), (8.5, 10.5, 13), "#zinc", faces=but("down")))       # handwheel stem
    els.append(bx((6.5, 10.5, 11.5), (9.5, 11, 13.5), "#zinc", faces=but()))          # handwheel
    arm = [bx((7, 11, 9.5), (9, 13, 15), "#iron", faces=but("north", "south")),
           bx((7.5, 13, 9.5), (8.5, 14, 15), "#copper", faces=("east", "west", "up", "north")),
           bx((6, 10, 15), (10, 14, 18), {"south": "#dark", "north": "#copper", "east": "#copper",
                                          "west": "#copper", "up": "#copper", "down": "#copper"})]
    return {"block/umbilical_mast/block": model(t, els),
            "block/umbilical_mast/arm": model(t, arm),
            "item/umbilical_mast": model(t, els + arm)}


def hatch():
    """Silo hatch, hinge on the SOUTH edge. The block is a square iron coaming with the drive shaft running
    north-south through a casing tube under it (the shaft is drawn by Create's renderer at the centre, along the
    facing axis). The leaf partial (SiloHatchRenderer) lies on the coaming at y 10.5..15 and swings up 90 degrees
    about y 13, z 16, where its hinge barrels sit."""
    t = {"iron": IRON, "iron_top": IRON_TOP, "dark": DARK, "casing": ANDESITE, "zinc": ZINC,
         "axis": AXIS, "axis_top": AXIS_TOP, "particle": IRON}
    c = {"up": "#iron_top", **{f: "#iron" for f in SIDES}, "down": "#iron"}
    els = [
        # coaming: north and south bars stop at the tube, east and west bars run between them
        bx((0, 8, 0), (5, 10.5, 2), c), bx((11, 8, 0), (16, 10.5, 2), c),
        bx((0, 8, 14), (5, 10.5, 16), c), bx((11, 8, 14), (16, 10.5, 16), c),
        bx((0, 8, 2), (2, 10.5, 14), c, faces=but("north", "south")),
        bx((14, 8, 2), (16, 10.5, 14), c, faces=but("north", "south")),
        # casing tube round the shaft (y 6..10, x 6..10), open at both ends so the shaft shows
        bx((5, 10, 0), (11, 11, 16), "#casing", faces=("up", "down", "north", "south", "east", "west")),
        bx((5, 5, 0), (11, 6, 16), "#casing", faces=("up", "down", "north", "south", "east", "west")),
        bx((5, 6, 0), (6, 10, 16), "#casing", faces=("west", "north", "south")),
        bx((10, 6, 0), (11, 10, 16), "#casing", faces=("east", "north", "south")),
    ]
    # the tube's top meets the leaf's underside, like the coaming
    els[6] = bx((5, 10, 0), (11, 10.5, 16), "#casing", faces=("up", "north", "south", "east", "west"))
    leaf = [bx((0, 10.5, 0), (16, 15, 16), {"up": "#iron_top", "down": "#dark", **{f: "#dark" for f in SIDES}}),
            bx((2, 15, 1), (4, 16, 15), "#dark", faces=but("down")),
            bx((12, 15, 1), (14, 16, 15), "#dark", faces=but("down")),
            bx((6, 15, 1), (10, 15.5, 2), "#zinc", faces=but("down")),                  # handle
            bx((1, 12, 16), (4, 14, 17), "#iron", faces=but("north")),                  # hinge barrels
            bx((12, 12, 16), (15, 14, 17), "#iron", faces=but("north"))]
    shaft = [{"from": [6, 6, 0], "to": [10, 10, 16], "faces": {
        "north": {"texture": "#axis_top", "uv": [6, 6, 10, 10]}, "south": {"texture": "#axis_top", "uv": [6, 6, 10, 10]}}}]
    return {"block/silo_hatch/block": model(t, els),
            "block/silo_hatch/leaf": model(t, leaf),
            "item/silo_hatch": model(t, els + leaf + shaft)}


def radar():
    """Radar dish: an iron base with a dark turret; the dish partial turns about the vertical axis. The dish
    is a zinc reflector, deeper at its rim, tipped back 22.5 degrees, with a copper feed horn on a strut."""
    t = {"iron": IRON, "iron_top": IRON_TOP, "dark": DARK, "zinc": ZINC, "copper": COPPER, "particle": IRON}
    base = [bx((2, 0, 2), (14, 3, 14), {"up": "#iron_top", **{f: "#iron" for f in SIDES}, "down": "#iron"},
               cull=FLOOR),
            bx((4, 3, 4), (12, 7, 12), "#dark", faces=but("down"))]
    r = (-22.5, "x", (8, 16, 9))
    dish = [bx((7, 7, 6.5), (9, 13, 8.5), "#dark", faces=but("down")),                 # post
            bx((6, 13, 6), (10, 16, 8), "#dark", faces=but()),                         # yoke
            # reflector, facing south: a back plate and a raised rim, all tipped back together
            bx((1, 9, 8), (15, 23, 9), "#zinc", rot=r),
            bx((-1, 11, 8), (1, 21, 9), "#zinc", rot=r),
            bx((15, 11, 8), (17, 21, 9), "#zinc", rot=r),
            bx((1, 9, 9), (15, 10, 10), "#iron", rot=r, faces=but("north")),
            bx((1, 22, 9), (15, 23, 10), "#iron", rot=r, faces=but("north")),
            bx((-1, 11, 9), (0, 21, 10), "#iron", rot=r, faces=but("north")),
            bx((16, 11, 9), (17, 21, 10), "#iron", rot=r, faces=but("north")),
            bx((7.5, 15.5, 9), (8.5, 16.5, 14), "#dark", rot=r, faces=but("north")),      # feed strut
            bx((7, 15, 14), (9, 17, 16), "#copper", rot=r)]                             # feed horn
    return {"block/radar_dish/block": model(t, base),
            "block/radar_dish/dish": model(t, dish),
            "item/radar_dish": model(t, base + dish, extra={"display": {
                "gui": {"rotation": [30, 225, 0], "scale": [0.45, 0.45, 0.45]},
                "fixed": {"scale": [0.5, 0.5, 0.5]}}})}


def telemetry():
    """Telemetry receiver: a casing base with an iron mast carrying a Yagi aerial of zinc elements; the status
    lamp partial sits on the mast top (TelemetryReceiverRenderer)."""
    t = {"casing": ANDESITE, "dark": DARK, "iron": IRON, "zinc": ZINC, "light": b("telemetry_light"),
         "particle": ANDESITE}
    els = [bx((2, 0, 2), (14, 4, 14), "#casing", cull=FLOOR),
           bx((5, 4, 5), (11, 6, 11), "#dark", faces=but("down")),
           bx((7.5, 6, 7.5), (8.5, 15, 8.5), "#iron", faces=but("down", "up"))]
    for y, a in ((8, 2), (10.5, 2.5), (13, 3)):
        els.append(bx((7.5 - a, y, 7.5), (7.5, y + 1, 8.5), "#zinc", faces=but("east")))
        els.append(bx((8.5, y, 7.5), (8.5 + a, y + 1, 8.5), "#zinc", faces=but("west")))
    light = [bx((7, 15, 7), (9, 17, 9), "#light", shade=False)]
    return {"block/telemetry_receiver/block": model(t, els),
            "block/telemetry_receiver/light": model(t, light),
            "item/telemetry_receiver": model(t, els + light)}


def siren():
    """Warning siren: an iron base and a head that turns (WarningSirenRenderer): a dark body with a brass horn, like Create's steam whistle,
    and a red beacon on top."""
    t = {"iron": IRON, "iron_top": IRON_TOP, "dark": DARK, "brass": BRASS, "red": RED, "particle": IRON}
    base = [bx((4, 0, 4), (12, 3, 12), {"up": "#iron_top", **{f: "#iron" for f in SIDES}, "down": "#iron"},
               cull=FLOOR),
            bx((5, 3, 5), (11, 4, 11), "#dark", faces=but("down"))]
    head = [bx((5, 4, 4.5), (11, 10, 11), "#dark"),
            bx((6.5, 5.5, 11), (9.5, 8.5, 12.5), "#brass", faces=but("north")),           # horn neck
            bx((5.5, 4.5, 12.5), (10.5, 9.5, 14), {"south": "#dark", **{f: "#brass" for f in ("east", "west",
                                                                                            "up", "down",
                                                                                            "north")}}),
            bx((6, 10, 6), (10, 13, 10), "#red", faces=but("down")),
            bx((7, 13, 7), (9, 14, 9), "#dark", faces=but("down"))]
    return {"block/warning_siren/block": model(t, base),
            "block/warning_siren/head": model(t, head),
            "item/warning_siren": model(t, base + head)}


# ---------------------------------------------------------------- machines

def caster():
    """Propellant caster, laid out like Create's mechanical press: shaft along X (east/west faces), a recessed
    gearbox core between two casing walls, an iron top with a copper fill port. The copper nozzle partial
    lowers below the body (PropellantCasterRenderer)."""
    t = {"casing": ANDESITE, "gearbox": GEARBOX, "gearbox_top": GEARBOX_TOP, "iron": IRON, "iron_top": IRON_TOP,
         "dark": DARK, "copper": COPPER, "zinc": ZINC, "axis": AXIS, "axis_top": AXIS_TOP, "particle": ANDESITE}
    els = [bx((0, 14, 0), (16, 16, 16), {"up": "#iron_top", "down": "#iron", **{f: "#iron" for f in SIDES}}),
           bx((0, 5, 0), (16, 14, 2), {"north": "#casing", "south": "#casing", "east": "#gearbox_top",
                                       "west": "#gearbox_top", "down": "#gearbox_top"}),
           bx((0, 5, 14), (16, 14, 16), {"north": "#casing", "south": "#casing", "east": "#gearbox_top",
                                         "west": "#gearbox_top", "down": "#gearbox_top"}),
           bx((0.5, 6, 2), (15.5, 14, 14), {"east": "#gearbox", "west": "#gearbox", "down": "#dark"}),
           bx((6, 16, 6), (10, 17, 10), "#copper", faces=but("down"))]
    nozzle = [bx((5, 3.5, 5), (11, 6, 11), "#copper", faces=but("up")),
              bx((6, 1.5, 6), (10, 3.5, 10), "#dark", faces=but("up")),
              bx((7, 0.5, 7), (9, 1.5, 9), "#zinc", faces=but("up"))]
    shaft = {f: {"texture": "#axis", "uv": [6, 0, 10, 0.5], "rotation": 90} for f in ("north", "south", "up", "down")}
    stubs = [{"from": [0, 6, 6], "to": [0.5, 10, 10], "faces": dict(shaft, west={"texture": "#axis_top", "uv": [6, 6, 10, 10]})},
             {"from": [15.5, 6, 6], "to": [16, 10, 10], "faces": dict(shaft, east={"texture": "#axis_top", "uv": [6, 6, 10, 10]})}]
    return {"block/propellant_caster/block": model(t, els),
            "block/propellant_caster/nozzle": model(t, nozzle),
            "item/propellant_caster": model(t, els + nozzle + stubs)}


def curing():
    """Curing chamber, two blocks tall, front SOUTH: a copper-cased oven on a dark plinth with an iron door and
    a window that shows the heater's flame when lit; the upper half carries a vent panel and a flue."""
    t = {"dark": DARK, "copper": COPPER, "iron": IRON, "iron_top": IRON_TOP, "zinc": ZINC, "slats": SLATS,
         "flame": FLAME, "particle": COPPER}
    out = {}
    for lit in (False, True):
        win = "#flame" if lit else "#dark"
        lower = [bx((0, 0, 0), (16, 2, 16), "#dark", cull=FLOOR),
                 bx((0, 2, 0), (16, 16, 15), {**{f: "#copper" for f in SIDES}, "down": "#copper"},
                    faces=but("up", "down")),
                 bx((0, 2, 15), (2, 16, 16), "#copper", faces=("east", "west", "south")),
                 bx((14, 2, 15), (16, 16, 16), "#copper", faces=("east", "west", "south")),
                 bx((2, 2, 15), (14, 3, 16), "#copper", faces=("south", "up")),
                 bx((2, 15, 15), (14, 16, 16), "#copper", faces=("south", "down")),
                 bx((2.5, 3.5, 15), (13.5, 14.5, 15.5), "#iron", faces=("south", "east", "west", "up", "down")),
                 bx((4.5, 9, 15.5), (11.5, 13, 16), {"south": win, "east": "#dark", "west": "#dark",
                                                    "up": "#dark", "down": "#dark"}, shade=False if lit else None),
                 bx((11.5, 5, 15.5), (12.5, 8, 16.5), "#zinc", faces=but("north"))]
        out[f"block/curing_chamber/lower{'_lit' if lit else ''}"] = model(t, lower)
    upper = [bx((0, 0, 0), (16, 13, 16), {**{f: "#copper" for f in SIDES}, "up": "#iron_top"}, faces=but("down", "south")),
             bx((0, 0, 15.5), (16, 13, 16), "#copper", faces=("east", "west")),
             bx((2, 2, 16), (14, 11, 16.5), {"south": "#slats", "east": "#iron", "west": "#iron", "up": "#iron",
                                             "down": "#iron"}),
             bx((0, 13, 0), (16, 14, 16), "#dark", faces=but("down")),
             bx((5, 14, 5), (11, 16, 11), "#dark", faces=but("down"))]
    # the body's south face is the plane the panel stands on
    upper[0] = bx((0, 0, 0), (16, 13, 16), {**{f: "#copper" for f in SIDES}}, faces=("north", "east", "west", "south"))
    upper.pop(1)
    for lit in ("", "_lit"):
        out[f"block/curing_chamber/upper{lit}"] = model(t, upper)
    # item: both halves squeezed into one block
    item = [bx((1, 0, 1), (15, 1, 15), "#dark"),
            bx((1, 1, 1), (15, 13, 14.5), {**{f: "#copper" for f in SIDES}}, faces=("north", "east", "west", "south")),
            bx((3, 2, 14.5), (13, 7, 15), {"south": "#iron", "east": "#iron", "west": "#iron", "up": "#iron",
                                           "down": "#iron"}),
            bx((4.5, 4, 15), (11.5, 6, 15.5), "#dark", faces=but("north")),
            bx((3, 8, 14.5), (13, 12, 15), {"south": "#slats", "east": "#iron", "west": "#iron", "up": "#iron",
                                            "down": "#iron"}),
            bx((1, 13, 1), (15, 14, 15), "#dark"),
            bx((5, 14, 5), (11, 16, 11), "#dark", faces=but("down"))]
    out["block/curing_chamber/item"] = model(t, item)
    return out


def all_models():
    out = {}
    for f in (controller, computer, deflector, clamp, mast, hatch, radar, telemetry, siren, caster, curing):
        out.update(f())
    return out
