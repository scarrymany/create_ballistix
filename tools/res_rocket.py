"""Rocket segments, launch pad and nozzle lathe, third pass.

Shape after Ad Astra's tier-1 rocket (studied in its model code, nothing copied): one tall square hull of
dark steel panels 18 px wide, thin corner rails standing half a pixel proud, a 20 px band at the joints, a
stepped pyramid nose with a thin antenna, a ribbed engine base on a narrow neck, and four legs on the
diagonals that reach the pad, each with a glowing cap. Surfaces are Create's own textures (industrial iron
panels, dark metal, railway casing glass), referenced by id, never copied.

Every model here is built so that no two faces share a plane and no part pokes through another:
tools/check_models.py checks that.
"""
from mdl import *

IRON = "create:block/industrial_iron_block"
IRON_TOP = "create:block/industrial_iron_block_top"
DARK = "create:block/dark_metal_block"
GLASS = "create:block/railway_casing_side"
COPPER = "create:block/copper_casing"
ANDESITE = "create:block/andesite_casing"
ALLOY = "create:block/andesite_block"
GEARBOX = "create:block/gearbox"
AXIS = "create:block/axis"
AXIS_TOP = "create:block/axis_top"
FLAME = "create:block/blaze_burner_flame"
ZINC = "create:block/zinc_block"
BRASS = "create:block/brass_block"

HULL_FACES = ("north", "east", "south", "west")
R = 6            # hull half-width: 12 px across, as the spec gives it; launch rail, mast and clamps are made for it
RED = "minecraft:block/red_concrete"

def _fit(a, b):
    """Fit a texture range into the sprite: stretch if longer than 16, else slide it inside 0..16."""
    if b - a >= 16:
        return 0, 16
    if a < 0:
        return 0, b - a
    if b > 16:
        return 16 - (b - a), 16
    return a, b


def bx(frm, to, tex, faces=None, rot=None, shade=None, cull=None, uv=None):
    """A box with UVs projected the way Minecraft does, then fitted into the sprite."""
    (x0, y0, z0), (x1, y1, z1) = frm, to
    def vr(a, b):
        # vertical: texture v runs top-down; use the element's height inside its own block
        h = b - a
        if h >= 16:
            return 0, 16
        top = 16 - (b - 16 * ((b - 0.001) // 16))
        return _fit(top, top + h)
    uvs = {}
    for f in faces or FACES:
        if f == "north":
            u = _fit(16 - x1, 16 - x0); v = vr(y0, y1)
        elif f == "south":
            u = _fit(x0, x1); v = vr(y0, y1)
        elif f == "west":
            u = _fit(z0, z1); v = vr(y0, y1)
        elif f == "east":
            u = _fit(16 - z1, 16 - z0); v = vr(y0, y1)
        elif f == "up":
            u = _fit(x0, x1); v = _fit(z0, z1)
        else:
            u = _fit(x0, x1); v = _fit(16 - z1, 16 - z0)
        uvs[f] = list(uv) if uv else [u[0], v[0], u[1], v[1]]
    return el(frm, to, tex, faces=faces or FACES, rot=rot, uv=uvs, shade=shade, cull=cull)


def ring(y0, y1, half, tex, faces=None):
    """Square slab centred on the block, half-width `half`."""
    return bx((8 - half, y0, 8 - half), (8 + half, y1, 8 + half), tex, faces=faces)


def octo(y0, y1, half, tex, ch=None, top=True, bottom=True):
    """Square section with its corners cut off (an octagon): three boxes that only touch, never overlap."""
    ch = ch if ch is not None else (1 if half >= 4 else 0.5 if half >= 1.5 else 0)
    ends = (("up",) if top else ()) + (("down",) if bottom else ())
    if ch == 0:
        return [ring(y0, y1, half, tex, faces=HULL_FACES + ends)]
    a, b = 8 - half, 8 + half
    return [bx((a + ch, y0, a), (b - ch, y1, b), tex, faces=HULL_FACES + ends),
            bx((a, y0, a + ch), (a + ch, y1, b - ch), tex, faces=("west", "north", "south") + ends),
            bx((b - ch, y0, a + ch), (b, y1, b - ch), tex, faces=("east", "north", "south") + ends)]


def hull(y0, y1, top=True, bottom=True, tex="#hull"):
    return octo(y0, y1, R, tex, top=top, bottom=bottom)


def rivets(y, faces=HULL_FACES, xs=(4, 8, 12)):
    """A row of rivets, half a pixel proud, along a skin seam."""
    out = []
    for f in faces:
        for a in xs:
            a0, a1 = a - 0.5, a + 0.5
            if f == "north":
                out.append(bx((a0, y, 8 - R - 0.5), (a1, y + 1, 8 - R), "#rivet", faces=("north", "east", "west", "up", "down")))
            elif f == "south":
                out.append(bx((a0, y, 8 + R), (a1, y + 1, 8 + R + 0.5), "#rivet", faces=("south", "east", "west", "up", "down")))
            elif f == "west":
                out.append(bx((8 - R - 0.5, y, a0), (8 - R, y + 1, a1), "#rivet", faces=("west", "north", "south", "up", "down")))
            else:
                out.append(bx((8 + R, y, a0), (8 + R + 0.5, y + 1, a1), "#rivet", faces=("east", "north", "south", "up", "down")))
    return out


def stripe(y0, y1, tex="#red"):
    """A ring standing half a pixel proud of the hull (the hull is left out where it runs)."""
    return octo(y0, y1, R + 0.5, tex, ch=1)


def fins(y_root, root, span, sweep, thick=1, tex="#fin", ang_set=(45, -45), step=3):
    """Four fins on the diagonals, swept back: `root` px long at the hull, stepping in by `sweep` px every `step` px of span.

    Built along +x/-x from the hull's cut corner and turned 45 degrees about the block axis.
    """
    els = []
    # the octagon's cut corner lies (R - 0.5) * sqrt 2 from the axis; start just inside it so the root is seated
    x0 = int((8 + (R - 0.5) * 1.4142) * 2) / 2
    z0, z1 = 8 - thick / 2, 8 + thick / 2
    for ang in ang_set:
        r = (ang, "y", (8, 8, 8))
        for s in (1, -1):
            x = x0
            length = root
            while x < x0 + span and length > 1:
                xa, xb = x, min(x + step, x0 + span)
                a, b = (xa, xb) if s > 0 else (16 - xb, 16 - xa)
                els.append(bx((a, y_root, z0), (b, y_root + length, z1), tex, rot=r))
                x = xb
                length -= sweep
    return els


def segment_textures(extra=None):
    t = {"hull": ALLOY, "dark": DARK, "rivet": DARK, "fin": DARK, "red": RED, "particle": ALLOY}
    t.update(extra or {})
    return t


# ---------------------------------------------------------------- segments

def engine():
    els = []
    # nozzle bell at the back, a dark boat tail narrowing into it, then the hull
    for (y0, y1, half) in ((0, 1.5, 4.5), (1.5, 3, 4), (3, 4.5, 3.5)):
        els += octo(y0, y1, half, "#dark")
    els += octo(4.5, 6, 4.5, "#dark") + octo(6, 7.5, 5, "#dark") + octo(7.5, 9, 5.5, "#dark")
    els += hull(9, 16) + rivets(10)
    return els


def fin_section():
    # cruciform tail fins: long roots, reaching half a block down past the engine's hull
    return hull(0, 16) + rivets(14) + fins(-6, 20, 7, 5)


def tank():
    return hull(0, 16) + rivets(1) + rivets(14)


def guidance():
    # small control fins half way up the body
    return hull(0, 16) + rivets(1) + fins(3, 9, 5, 3)


def warhead():
    return hull(0, 2, top=False) + stripe(2, 4) + hull(4, 16, bottom=False) + rivets(13)


def seams(y0, y1):
    """Dark door seams down the middle of each flat face (the cluster warhead's dispenser doors)."""
    return [bx((7.5, y0, 8 - R - 0.5), (8.5, y1, 8 - R), "#dark", faces=("north", "east", "west", "up", "down")),
            bx((7.5, y0, 8 + R), (8.5, y1, 8 + R + 0.5), "#dark", faces=("south", "east", "west", "up", "down")),
            bx((8 - R - 0.5, y0, 7.5), (8 - R, y1, 8.5), "#dark", faces=("west", "north", "south", "up", "down")),
            bx((8 + R, y0, 7.5), (8 + R + 0.5, y1, 8.5), "#dark", faces=("east", "north", "south", "up", "down"))]


def banded(bands, rivet_rows=(13,)):
    """Hull with proud rings: bands is a list of (y0, y1, texture); the hull is left out where each ring runs."""
    els, y = [], 0
    for (b0, b1, tex) in sorted(bands):
        if b0 > y:
            els += hull(y, b0, top=False, bottom=(y == 0))
        els += stripe(b0, b1, tex)
        y = b1
    if y < 16:
        els += hull(y, 16, bottom=False)
    for r in rivet_rows:
        els += rivets(r)
    return els


def bunker_buster():
    # hardened casing: two heavy dark rings
    return banded([(1, 4, "#dark"), (10, 12, "#dark")], (6, 14))


def cluster():
    # a blue band and dispenser doors that split open on the way down
    return banded([(1, 3, "#blue")], (14,)) + seams(4, 13)


def incendiary():
    return banded([(1, 3, "#orange"), (5, 6, "#orange")])


def mining_charge():
    return banded([(1, 3, "#yellow"), (4, 5, "#dark")])


def stage_separator():
    # a short dark interstage ring with bolt rows either side
    return banded([(6, 10, "#dark")], (3, 12))


def solid_motor(band=None):
    # a single dark bell and a short skirt under the casing; the band marks the grain (none when empty)
    els = octo(0, 1.5, 4.5, "#dark") + octo(1.5, 3, 4, "#dark") + octo(3, 4.5, 5.5, "#dark")
    if band:
        els += hull(4.5, 9, top=False) + stripe(9, 11, band) + hull(11, 16, bottom=False)
    else:
        els += hull(4.5, 16)
    return els + rivets(6) + rivets(14)


def nose():
    # ogive: an octagon stepping in towards a point
    els = []
    steps = ((0, 4, 6), (4, 7, 5), (7, 10, 4), (10, 12.5, 3), (12.5, 14.5, 2), (14.5, 16, 1.5), (16, 17.5, 1),
             (17.5, 18.5, 0.5))
    for i, (y0, y1, half) in enumerate(steps):
        els += octo(y0, y1, half, "#dark" if half <= 1.5 else "#hull", top=True, bottom=(i == 0))
    return els


SEGMENTS = {
    "liquid_rocket_engine": engine,
    "fin_section": fin_section,
    "liquid_fuel_tank": tank,
    "guidance_module": guidance,
    "he_warhead": warhead,
    "nose_cone": nose,
    "bunker_buster_warhead": bunker_buster,
    "cluster_warhead": cluster,
    "incendiary_warhead": incendiary,
    "mining_charge_warhead": mining_charge,
    "stage_separator": stage_separator,
    "solid_rocket_motor_empty": solid_motor,
    "solid_rocket_motor_uncured": lambda: solid_motor("#brown"),
    "solid_rocket_motor_cured": lambda: solid_motor("#dark"),
}
EXTRA = {"cluster_warhead": {"blue": "minecraft:block/blue_concrete"},
         "incendiary_warhead": {"orange": "minecraft:block/orange_concrete"},
         "mining_charge_warhead": {"yellow": "minecraft:block/yellow_concrete"},
         "solid_rocket_motor_uncured": {"brown": "minecraft:block/brown_concrete"}}


def segment_models():
    """name -> model json for the sample segments"""
    return {f"block/{name}": model(segment_textures(EXTRA.get(name)), fn()) for name, fn in SEGMENTS.items()}


# ---------------------------------------------------------------- launch pad

def pad_models():
    t = {"top": IRON_TOP, "side": IRON, "rim": DARK, "particle": IRON_TOP}
    base = bx((0, 0, 0), (16, 15, 16), {"up": "#top", "down": "#side", **{f: "#side" for f in HULL_FACES}},
              cull={"down": "down", "north": "north", "south": "south", "east": "east", "west": "west"})
    out = {}
    out["block/launch_pad/center"] = model(t, [base, bx((0, 15, 0), (16, 16, 16), {"up": "#top", **{
        f: "#side" for f in HULL_FACES}}, faces=("up",) + HULL_FACES)])
    # edge: drawn for the NORTH edge: a dark border, flush with the tiles, along the outer side
    tile = lambda a, b: bx((a[0], 15, a[1]), (b[0], 16, b[1]), {"up": "#top", **{f: "#side" for f in HULL_FACES}},
                           faces=("up",) + HULL_FACES)
    rim = lambda a, b: bx((a[0], 15, a[1]), (b[0], 16, b[1]), "#rim", faces=("up",) + HULL_FACES)
    out["block/launch_pad/edge"] = model(t, [base, tile((0, 2), (16, 16)), rim((0, 0), (16, 2))])
    out["block/launch_pad/corner"] = model(t, [base, tile((2, 2), (16, 16)), rim((0, 0), (16, 2)),
                                               rim((0, 2), (2, 16))])
    return out


# ---------------------------------------------------------------- nozzle lathe

def rail_models():
    """Launch rail: a guide tower standing beside the missile (authored facing SOUTH, missile to the south).
    Four corner posts, cross bars at each half block, an X brace on the outer face, and a guide rail on brackets
    that runs the full height half a pixel off the missile's skin. Sections stack into one tower."""
    t = {"post": IRON, "bar": DARK, "guide": ALLOY, "particle": IRON}
    els = []
    for (x, z) in ((2, 1), (12, 1), (2, 7), (12, 7)):
        els.append(bx((x, 0, z), (x + 2, 16, z + 2), "#post", faces=HULL_FACES,
                      cull=None))
    for y in (0, 8):
        els.append(bx((4, y, 1.5), (12, y + 1, 2.5), "#bar", faces=("north", "south", "up", "down")))   # north face
        els.append(bx((4, y, 7.5), (12, y + 1, 8.5), "#bar", faces=("north", "south", "up", "down")))   # south face
        els.append(bx((2.5, y, 3), (3.5, y + 1, 7), "#bar", faces=("east", "west", "up", "down")))     # west face
        els.append(bx((12.5, y, 3), (13.5, y + 1, 7), "#bar", faces=("east", "west", "up", "down")))   # east face
    # X brace on the outer (north) face of each half-block bay
    for y in (1, 9):
        for ang in (45, -45):
            els.append(bx((3, y + 3, 1.5), (13, y + 4, 2.5), "#bar", rot=(ang, "z", (8, y + 3.5, 2)),
                          faces=("north", "south", "up", "down")))
    # brackets from the south posts to the guide, and the guide itself
    els.append(bx((7, 0, 8.5), (9, 16, 9), "#bar", faces=("south", "east", "west")))          # spine
    for y in (3, 11):
        els.append(bx((7, y, 9), (9, y + 2, 15), "#bar", faces=("east", "west", "up", "down")))
    els.append(bx((6, 0, 15), (10, 16, 17.5), "#guide", faces=HULL_FACES))
    return {"block/launch_rail": model(t, els)}


def lathe_models():
    """An open horizontal lathe in Create's machine language: a low andesite-casing bed with two iron ways, a
    compact headstock at the back where the input shaft comes in, a four-jaw chuck on the spindle, a short
    tailstock on the ways at the front, and a tool post on a saddle beside the work. Nothing rises above the
    work's height except the headstock, so the brass nozzle blank between chuck and tailstock reads at a glance.
    In the world the renderer draws the workpiece from the item; the blank model is for the item and previews."""
    t = {"casing": ANDESITE, "gearbox": GEARBOX, "axis": AXIS, "axis_top": AXIS_TOP, "dark": DARK,
         "iron": IRON, "alloy": ALLOY, "zinc": ZINC, "brass": BRASS, "particle": ANDESITE}
    allf = ("north", "south", "east", "west", "up", "down")
    els = [
        bx((0, 0, 0), (16, 3, 16), "#casing", cull={"down": "down", "north": "north", "south": "south",
                                                      "east": "east", "west": "west"}),             # bed
        bx((3, 3, 4), (5, 4, 15), "#iron", faces=("east", "west", "up", "south")),                       # way
        bx((11, 3, 4), (13, 4, 15), "#iron", faces=("east", "west", "up", "south")),                     # way
        # headstock: the back face (opening for the input shaft) sits 1 px in, as on Create's encased shaft
        bx((4, 3, 1), (12, 12, 4), {"north": "#gearbox", "south": "#alloy", "east": "#alloy", "west": "#alloy",
                                    "up": "#alloy"}, faces=("north", "south", "east", "west", "up")),
        # tailstock: base plate on the ways, body, quill against the work, handwheel at the front
        bx((3, 4, 12), (13, 5, 15), "#dark", faces=allf),
        bx((5, 5, 12.5), (11, 11, 15), "#alloy", faces=("north", "south", "east", "west", "up")),
        bx((7, 7, 11.5), (9, 9, 12.5), "#iron", faces=("north", "east", "west", "up", "down")),         # quill
        bx((6, 6, 15), (10, 10, 16), "#dark", faces=("south", "east", "west", "up", "down")),          # handwheel
        bx((9, 9, 16), (10, 10, 17), "#zinc", faces=("south", "east", "west", "up", "down")),          # handle
        # saddle across the ways and a tool post whose cutter touches the work from the side
        bx((3, 4, 7.5), (13, 5, 10), "#dark", faces=allf),
        bx((11, 5, 8), (13, 9.5, 9.5), "#iron", faces=("north", "south", "east", "west", "up")),        # tool post
        bx((10, 7.5, 8.5), (11, 8.5, 9.5), "#zinc", faces=("north", "south", "west", "up", "down")),    # cutter
    ]
    shaft = {f: {"texture": "#axis", "uv": [6, 0, 10, 1], **({"rotation": 90} if f in ("east", "west") else {})}
             for f in ("east", "west", "up", "down")}
    spindle = [
        # stub of shaft at the back face, the hidden run through the headstock, the chuck body (a round
        # disc built from touching boxes, none overlapping) and four jaws
        {"from": [6, 6, 0], "to": [10, 10, 1], "faces": dict(shaft, north={"texture": "#axis_top", "uv": [6, 6, 10, 10]})},
        {"from": [6, 6, 1], "to": [10, 10, 4], "faces": {}},
        bx((6, 4.5, 4), (10, 11.5, 6), "#dark", faces=("south", "up", "down")),
        bx((4.5, 6, 4), (6, 10, 6), "#dark", faces=("south", "west", "up", "down")),
        bx((10, 6, 4), (11.5, 10, 6), "#dark", faces=("south", "east", "up", "down")),
        bx((5, 5, 4), (6, 6, 6), "#dark", faces=("south", "west", "down")),
        bx((10, 5, 4), (11, 6, 6), "#dark", faces=("south", "east", "down")),
        bx((5, 10, 4), (6, 11, 6), "#dark", faces=("south", "west", "up")),
        bx((10, 10, 4), (11, 11, 6), "#dark", faces=("south", "east", "up")),
        bx((7.5, 10, 6), (8.5, 11, 8), "#zinc", faces=("south", "east", "west", "up", "down")),
        bx((7.5, 5, 6), (8.5, 6, 8), "#zinc", faces=("south", "east", "west", "up", "down")),
        bx((10, 7.5, 6), (11, 8.5, 8), "#zinc", faces=("south", "east", "up", "down", "north")),
        bx((5, 7.5, 6), (6, 8.5, 8), "#zinc", faces=("south", "west", "up", "down", "north")),
    ]
    # a brass nozzle blank half turned: the full stock in the chuck, the turned-down end towards the tailstock
    blank = [bx((6, 6, 6), (10, 10, 9), "#brass", faces=("south", "east", "west", "up", "down")),
             bx((6.5, 6.5, 9), (9.5, 9.5, 11.5), "#brass", faces=("south", "east", "west", "up", "down"))]
    return {"block/nozzle_lathe/block": model(t, els),
            "block/nozzle_lathe/spindle": model(t, spindle),
            "block/nozzle_lathe/preview_blank": model(t, blank),
            "item/nozzle_lathe": model(t, els + spindle + blank)}


def all_models():
    out = {}
    out.update(segment_models())
    out.update(pad_models())
    out.update(lathe_models())
    out.update(rail_models())
    return out
