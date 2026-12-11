"""Air defence: the interceptor launcher, the air defence console, the interceptor missile, the decoy dispenser
segment and rocket scrap. Same language as tools/res_machines.py: every surface is one of Create's own textures,
referenced by id and never copied; parts only touch, so tools/check_models.py finds nothing.

Pivots match the renderers:
  InterceptorLauncherRenderer  turret turns about the block's vertical axis; rack tilts about x at (8, 11, 8),
                               authored pointing SOUTH; missiles sit on it at x 5 / 11, y 9.5 / 12.5, z + 2
  AirDefenceConsoleRenderer    scope drawn on the cabinet front at z 9, centred x 8, y 12, 7 px across
  InterceptorRenderer          missile authored along +Z, centred on the block
"""
from mdl import *
from res_rocket import bx, hull, rivets, stripe, segment_textures, R, IRON, IRON_TOP, DARK, COPPER, ANDESITE, \
    ALLOY, GEARBOX, ZINC, BRASS, RED
from res_machines import but, console_base, BRASS_CASING, LIME, ORANGE, SIDES

FLOOR = {"down": "down"}
TILT = (-22.5, "x", (8, 11, 8))     # the rack raised one step, for the item model


# ---------------------------------------------------------------- interceptor

def missile(dx=0.0, dy=0.0, dz=0.0, rot=None):
    """Interceptor, nose to +Z: an industrial iron body, red warhead band, dark tip and nozzle, four small tail fins.
    Offsets in px (used to place it on the rack in the item model)."""
    def p(a, c):
        return (a[0] + dx, a[1] + dy, a[2] + dz), (c[0] + dx, c[1] + dy, c[2] + dz)

    def box(a, c, tex, faces=None):
        f, t = p(a, c)
        return bx(f, t, tex, faces=faces, rot=rot)

    return [
        box((7.5, 7.5, 1.5), (8.5, 8.5, 2), "#dark", faces=but("south")),            # nozzle
        box((7, 7, 2), (9, 9, 12), "#body"),
        box((7, 7, 12), (9, 9, 13.5), "#red", faces=but("north")),
        box((7.5, 7.5, 13.5), (8.5, 8.5, 14.5), "#dark", faces=but("north")),
        # fins, each standing on one face of the body
        box((5.5, 7.5, 2.5), (7, 8.5, 5), "#fin", faces=but("east")),
        box((9, 7.5, 2.5), (10.5, 8.5, 5), "#fin", faces=but("west")),
        box((7.5, 9, 2.5), (8.5, 10.5, 5), "#fin", faces=but("down")),
        box((7.5, 5.5, 2.5), (8.5, 7, 5), "#fin", faces=but("up")),
    ]


MISSILE_TEX = {"body": IRON, "red": RED, "dark": DARK, "fin": DARK, "particle": IRON}


def interceptor():
    els = missile()
    return {"block/interceptor_launcher/missile": model(MISSILE_TEX, els),
            "item/interceptor": model(MISSILE_TEX, els, extra={"display": {
                "gui": {"rotation": [0, 45, 45], "scale": [1.1, 1.1, 1.1]},
                "ground": {"rotation": [0, 0, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
                "fixed": {"rotation": [0, 90, 45], "scale": [1.1, 1.1, 1.1]},
                "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0],
                                          "scale": [0.5, 0.5, 0.5]},
                "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.6, 0.6, 0.6]}}})}


# ---------------------------------------------------------------- launcher

def launcher():
    """Interceptor Launcher: an andesite-casing plinth that takes a shaft from below through a gearbox face, a dark
    bearing ring, a turret (iron yoke on a dark turntable) and a launch box: two andesite side plates, a dark
    blast plate at the back and an alloy cover, holding four interceptors in two rows."""
    t = {"casing": ANDESITE, "gearbox": GEARBOX, "iron": IRON, "iron_top": IRON_TOP, "dark": DARK, "alloy": ALLOY,
         "zinc": ZINC, "particle": ANDESITE}
    base = [bx((1, 0, 1), (15, 6, 15), {"down": "#gearbox", "up": "#casing", **{f: "#casing" for f in SIDES}},
               cull=FLOOR),
            bx((3, 6, 3), (13, 7, 13), "#dark", faces=but("down"))]
    turret = [bx((0.5, 7, 3.5), (15.5, 8, 12.5), "#dark"),                    # turntable, on the bearing ring
              bx((0.5, 8, 6), (1.5, 13.5, 10), "#iron", faces=but("down")),       # yoke cheeks
              bx((14.5, 8, 6), (15.5, 13.5, 10), "#iron", faces=but("down"))]
    rack = [bx((1.5, 8, 3), (2.5, 14.5, 13), "#alloy"),                        # side plates
            bx((13.5, 8, 3), (14.5, 14.5, 13), "#alloy"),
            bx((2.5, 8, 2), (13.5, 14.5, 3), "#dark", faces=but("east", "west")),     # blast plate
            bx((2.5, 14.5, 3), (13.5, 15, 13), "#alloy", faces=but("east", "west")),  # cover
            bx((2.5, 10.5, 7.5), (13.5, 11.5, 8.5), "#zinc", faces=but("east", "west")),  # trunnion axle
            bx((2.5, 8, 12), (13.5, 8.5, 13), "#dark", faces=but("east", "west"))]    # front sill
    rows = [(-3, 1.5), (3, 1.5), (-3, -1.5), (3, -1.5)]
    loaded = []
    for (x, y) in rows:
        loaded += missile(x, 3 + y, 2, rot=TILT)
    tilted = [dict(e, rotation={"angle": TILT[0], "axis": TILT[1], "origin": list(TILT[2])}) for e in rack]
    item_t = dict(t, **{k: v for k, v in MISSILE_TEX.items() if k != "particle"})
    return {"block/interceptor_launcher/block": model(t, base),
            "block/interceptor_launcher/turret": model(t, turret),
            "block/interceptor_launcher/rack": model(t, rack),
            "item/interceptor_launcher": model(item_t, base + turret + tilted + loaded, extra={"display": {
                "gui": {"rotation": [30, 225, 0], "scale": [0.625, 0.625, 0.625]}}})}


# ---------------------------------------------------------------- console

def console():
    """Air Defence Console, authored facing SOUTH: the desk shared with the launch controller, a tall dark cabinet
    whose front carries the scope (AirDefenceConsoleRenderer), and a brass deck with a zinc-guarded fire switch, a
    copper zone knob and two lamps."""
    t = {"dark": DARK, "casing": ANDESITE, "iron": IRON, "iron_top": IRON_TOP, "deck": BRASS_CASING, "zinc": ZINC,
         "copper": COPPER, "red": RED, "lime": LIME, "amber": ORANGE, "particle": ANDESITE}
    els = console_base() + [
        bx((2, 8, 3), (14, 16, 9), {"south": "#dark", "north": "#iron", "east": "#iron", "west": "#iron",
                                    "up": "#iron_top"}, faces=but("down")),
        bx((2, 8, 9), (14, 9, 14), "#deck", faces=but("down", "north")),
        bx((7, 9, 11), (9, 10, 13), "#red", faces=but("down")),                    # fire switch
        bx((6, 9, 10.5), (7, 11, 13.5), "#zinc", faces=but("down", "east")),       # its guard
        bx((9, 9, 10.5), (10, 11, 13.5), "#zinc", faces=but("down", "west")),
        bx((11.5, 9, 10.5), (13, 10.5, 12), "#copper", faces=but("down")),          # zone knob
        bx((3, 9, 10.5), (4, 10, 11.5), "#lime", faces=but("down")),               # lamps
        bx((3, 9, 12.5), (4, 10, 13.5), "#amber", faces=but("down")),
    ]
    return {"block/air_defence_console": model(t, els)}


# ---------------------------------------------------------------- decoy dispenser

def decoy_dispenser():
    """A hull segment with a dark band and a bank of three flare tubes on each face, standing half a pixel proud,
    each tube capped in copper."""
    els = hull(0, 3, top=False) + stripe(3, 5, "#dark") + hull(5, 16, bottom=False) + rivets(14)
    o = 8 + R          # hull face
    for a in (5, 8, 11):
        a0, a1 = a - 1, a + 1
        # a dark tube with a copper cap on top: the tube leaves out its top, the cap its bottom
        for y0, y1, tex, joint in ((7, 11.5, "#dark", "up"), (11.5, 12.5, "#copper", "down")):
            els += [bx((a0, y0, o), (a1, y1, o + 1), tex, faces=but("north", joint)),
                    bx((a0, y0, 16 - o - 1), (a1, y1, 16 - o), tex, faces=but("south", joint)),
                    bx((o, y0, a0), (o + 1, y1, a1), tex, faces=but("west", joint)),
                    bx((16 - o - 1, y0, a0), (16 - o, y1, a1), tex, faces=but("east", joint))]
    return {"block/decoy_dispenser": model(segment_textures({"copper": COPPER}), els)}


# ---------------------------------------------------------------- drone jammer

def jammer():
    """Drone Jammer: the launcher's andesite plinth (a gearbox face takes the shaft from below), a dark transmitter
    cabinet with a lamp strip and a copper vent on the front, an iron deck, a copper emitter dome and four zinc whip
    antennas at the corners."""
    t = {"casing": ANDESITE, "gearbox": GEARBOX, "dark": DARK, "iron": IRON, "iron_top": IRON_TOP, "zinc": ZINC,
         "copper": COPPER, "red": RED, "lime": LIME, "amber": ORANGE, "particle": ANDESITE}
    els = [bx((1, 0, 1), (15, 6, 15), {"down": "#gearbox", "up": "#casing", **{f: "#casing" for f in SIDES}},
              cull=FLOOR),
           bx((3, 6, 3), (13, 11, 13), "#dark", faces=but("down", "up")),
           bx((2, 11, 2), (14, 12, 14), {"up": "#iron_top", **{f: "#iron" for f in SIDES}, "down": "#iron"}),
           # front: three lamps and a copper vent under them
           bx((4.5, 9, 13), (5.5, 10, 13.5), "#lime", faces=but("north")),
           bx((6.5, 9, 13), (7.5, 10, 13.5), "#amber", faces=but("north")),
           bx((8.5, 9, 13), (9.5, 10, 13.5), "#red", faces=but("north")),
           bx((4.5, 7, 13), (11.5, 8, 13.5), "#copper", faces=but("north")),
           # emitter dome
           bx((6, 12, 6), (10, 13.5, 10), "#copper", faces=but("down")),
           bx((7, 13.5, 7), (9, 14, 9), "#dark", faces=but("down"))]
    for x, z in ((3, 3), (12, 3), (3, 12), (12, 12)):
        els.append(bx((x, 12, z), (x + 1, 16, z + 1), "#zinc", faces=but("down")))
    return {"block/drone_jammer": model(t, els)}


# ---------------------------------------------------------------- scrap

def scrap():
    """Rocket scrap: torn hull plates and a bent fin, tipped at odd angles."""
    t = {"hull": ALLOY, "dark": DARK, "red": RED, "particle": ALLOY}
    els = [bx((3, 2, 3), (13, 3, 11), "#hull", rot=(22.5, "z", (8, 2, 7))),
           bx((5, 3, 6), (14, 4, 13), "#dark", rot=(-22.5, "x", (9, 3, 9))),
           bx((2, 4, 8), (9, 5, 13), "#red", rot=(22.5, "x", (6, 4, 10))),
           bx((6, 5, 2), (12, 6, 7), "#hull", rot=(-22.5, "z", (9, 5, 4)))]
    return {"item/rocket_scrap": model(t, els, extra={"display": {
        "gui": {"rotation": [30, 225, 0], "translation": [0, 2, 0], "scale": [1.1, 1.1, 1.1]},
        "ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]}}})}


def all_models():
    out = {}
    for f in (interceptor, launcher, console, decoy_dispenser, jammer, scrap):
        out.update(f())
    return out


def states(put_state, put_model):
    put_state("interceptor_launcher", variants({"": entry(b("interceptor_launcher/block"))}))
    put_state("decoy_dispenser", variants({"": entry(b("decoy_dispenser"))}))
    put_model("item/decoy_dispenser", {"parent": b("decoy_dispenser")})
    put_state("air_defence_console", variants({f"facing={f}": entry(b("air_defence_console"), y=y_south(f))
                                               for f in HORIZONTAL}))
    put_model("item/air_defence_console", {"parent": b("air_defence_console")})
    put_state("drone_jammer", variants({"": entry(b("drone_jammer"))}))
    put_model("item/drone_jammer", {"parent": b("drone_jammer")})
