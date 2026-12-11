"""Material blocks, stones, ores and casings, drawn to Create's conventions.

What makes a texture read as Create (measured from Create's own blocks):
- no black outlines; edges are a darker shade of the same material,
- a casing is a 2 px frame (outer pixel mid tone, inner pixel light on the top/left, both darker on the
  bottom/right) around an inset of planks or plates whose own border is the darkest tone,
- stone and metal grain is soft: blobs one step lighter or darker than the base, never speckle,
- ores are a handful of chunky clusters, each lit at the top-left with a darker ore tone at the bottom-right.
"""
import math

from px import *

T = {}  # name -> image (path relative to textures/, without .png)


def reg(name, img, mcmeta=None):
    T[name] = (img, mcmeta)
    return img


# ------------------------------------------------------------------ second pass: shaded fields (see shade.py)
from shade import Field, stretch, value_noise, fbm, blend, bevel_box, recess, vgrad, hgrad, blobs, cyl

DUR = stretch(R.dur, 15)
TUN = stretch(R.tun, 15)
WOOD = stretch(R.wood, 13)
BAUX = stretch(R.baux, 15)
WOLF = stretch(R.wolf, 13)
NIT = stretch(R.nit, 12)
HY = stretch(R.hy, 10)
HD = stretch(R.hd, 7)
RED = stretch(R.red, 12)


def _jit(seed):
    import random
    r = random.Random(seed)
    return lambda a=0.06: (r.random() - 0.5) * 2 * a


# ------------------------------------------------------------------ casing scheme

def frame_field(c, seed, f=None, lit_outer=.58, dark_outer=.30, lit_inner=.86, dark_inner=.46):
    """The 2 px Create casing frame as a field; returns (field, mask_of_frame_pixels)."""
    j = _jit(seed)
    f = f or Field()
    on = set()
    for x, y in f.each():
        d, side = edge_distance(c, x, y)
        if d > 1:
            continue
        lit = side in ("up", "left")
        if d == 0:
            v = lit_outer if lit else dark_outer
            v += j(.05)
            if side == "left":
                v -= .04
        else:
            v = lit_inner if lit else dark_inner
            v += j(.07)
            if side == "up":
                v += .04
            # soft gradient along the lit inner edge: brightest near the top-left corner
            if lit:
                along = x if side == "up" else y
                v += .06 * (1 - along / 15)
        f[x, y] = v
        on.add((x, y))
    # Create darkens the two off-light outer corners
    if not c["up"] and not c["right"]:
        f[15, 0] = .2
    if not c["down"] and not c["left"]:
        f[0, 15] = .2
    return f, on


def casing(F, inset_ramp, inset_field, seed):
    """F: stretched frame ramp. inset_field(c) -> Field for the whole tile (only d >= 2 is used)."""

    def tile(c):
        ff, on = frame_field(c, seed)
        img = ff.to_image(F, mask=lambda x, y: (x, y) in on)
        inner = inset_field(c)
        inner.to_image(inset_ramp, mask=lambda x, y: (x, y) not in on, img=img)
        return img
    return tile


def plank_field(seed, horizontal=True):
    """Dark plank inset: 3 px planks with a 1 px gap, each plank shaded like a rounded board, with grain."""
    grain = value_noise(seed, 8)
    tone = [0.0, .12, -.06, .05, -.1]

    def make(c):
        f = Field(v=.5)
        for x, y in f.each():
            u, v = (y, x) if horizontal else (x, y)
            k = u % 4
            plank = (u // 4) % len(tone)
            if k == 0:
                val = .1  # gap
            else:
                val = .52 + tone[plank] + (.2, .08, -.12)[k - 1]
            # grain runs along the board
            g = grain[(v * 2) % 16, (u // 4 * 5) % 16]
            val += (g - .5) * .42
            if (v * 7 + u * 3) % 11 == 0 and k:
                val -= .14
            f[x, y] = val
        # darkest border of the inset, a touch lighter on the far side like Create
        for x, y in f.each():
            d, side = edge_distance(c, x, y)
            if d == 2:
                f[x, y] = .05 if side in ("up", "left") else .16
            elif d == 3:
                f.add(x, y, -.12 if side in ("up", "left") else -.04)
        return f
    return make


def plate_field(seed):
    """Dark tungsten plate inset: lit top-left inner rim, soft diagonal sheen, faint brushed grain."""
    sheen_noise = value_noise(seed, 4)

    def make(c):
        f = Field(v=.34)
        for x, y in f.each():
            s = (x + y) / 30
            f.add(x, y, .24 * math.exp(-((s - .36) / .12) ** 2))  # broad sheen band
            f.add(x, y, (sheen_noise[x, y] - .5) * .1)
            if y % 3 == 1:
                f.add(x, y, -.03)
        for x, y in f.each():
            d, side = edge_distance(c, x, y)
            if d == 2:
                f[x, y] = .04 if side in ("down", "right") else .12
            elif d == 3:
                f.add(x, y, .4 if side in ("up", "left") else -.12)
        return f
    return make


def duralumin_casing_tile():
    return casing(DUR, WOOD, plank_field(5, horizontal=True), 1)


def tungsten_casing_tile():
    return casing(TUN, TUN, plate_field(3), 2)


# ------------------------------------------------------------------ storage blocks

def metal_block(F, seed, widths, levels):
    """Create-style metal block: vertical rolled bands, each with a top-to-bottom gradient and a lit left edge."""
    j = _jit(seed)
    f = Field()
    x = 1
    bands = []
    i = 0
    while x < 15:
        w = widths[i % len(widths)]
        bands.append((x, min(14, x + w - 1), levels[i % len(levels)]))
        x += w
        i += 1
    streak = value_noise(seed + 7, 8)
    for x0, x1, lv in bands:
        for x in range(x0, x1 + 1):
            for y in range(1, 15):
                v = lv + .1 * (1 - y / 14) - .04
                if x == x0 and x1 > x0:
                    v += .07
                if x == x1 and x1 > x0:
                    v -= .06
                v += (streak[x, y // 2] - .5) * .12
                f[x, y] = v + j(.02)
    for i in range(16):
        f[i, 0] = .5 + j(.03)
        f[0, i] = .42 + j(.03)
        f[15, i] = .08
        f[i, 15] = .04
    f[15, 0] = .3
    f[0, 15] = .2
    for x in range(1, 15):
        f.add(x, 1, .12)
    return f.to_image(F)


def duralumin_block():
    return metal_block(DUR, 12, [2, 1, 3, 2, 1, 2, 3], [.62, .5, .72, .58, .45, .66, .55])


def tungsten_block():
    """Heavy plate like Create's industrial iron: bevelled frame, recessed panel with sheen and two bolt rows."""
    f = Field()
    n = fbm(31)
    bevel_box(f, 0, 0, 15, 15, .5, lit=.22, dark=.42)
    for x, y in f.each():
        if 2 <= x <= 13 and 2 <= y <= 13:
            f[x, y] = .44 + (n[x, y] - .5) * .45 + .12 * (1 - (x + y) / 26)
    recess(f, 2, 2, 13, 13, .22)
    for bx in (3, 12):
        for by in (3, 12):
            f[bx, by] = .62
            f.add(bx + 1, by + 1, -.1)
    return f.to_image(TUN)


def raw_wolframite_block():
    """Raw ore block: densely packed lumps, each lit at the top-left, over a dark crevice base."""
    f = Field(v=.14)
    base = fbm(5)
    for x, y in f.each():
        f[x, y] = .12 + (base[x, y] - .5) * .1
    for cx, cy, rad, px_ in blobs(9, 0, count=26, size=(2.5, 4.5)):
        for (x, y) in px_:
            dx, dy = (x + .5 - cx) / max(rad, .1), (y + .5 - cy) / max(rad, .1)
            v = .45 - .5 * (dx + dy) / 2 - .12 * (dx * dx + dy * dy)
            xx, yy = x % 16, y % 16
            f[xx, yy] = max(f[xx, yy], v)
    img = f.to_image(WOLF)
    r = rng(4)
    for _ in range(6):  # steel glints
        x, y = r.randrange(16), r.randrange(16)
        put(img, x, y, R.wolf[7])
    return img


# ------------------------------------------------------------------ bauxite family (busy palette stone, like crimsite)

def stone_field(seed, contrast=1.0, base=.5):
    n = fbm(seed, octaves=((4, .4), (8, .35), (16, .25)))
    f = Field()
    for x, y in f.each():
        f[x, y] = base + (n[x, y] - .5) * 1.9 * contrast
    return f


def bauxite():
    f = stone_field(21)
    r = rng(3)
    for _ in range(5):  # darker strata cracks
        y, x0 = r.randrange(16), r.randrange(16)
        for i in range(r.randint(3, 6)):
            f.add((x0 + i) % 16, (y + (i // 3)) % 16, -.18)
    return f.to_image(BAUX, dither=.04, seed=1)


def cut_bauxite():
    f = stone_field(31, .5, .56)
    bevel_box(f, 0, 0, 15, 15, 0, lit=.2, dark=.32, inner=True)
    n = fbm(31, octaves=((4, .4), (8, .35), (16, .25)))
    for x, y in f.each():
        f.add(x, y, .56 + (n[x, y] - .5) * .7)
    return f.to_image(BAUX, dither=.03, seed=2)


def cut_bauxite_bricks():
    n = fbm(41, octaves=((4, .4), (8, .35), (16, .25)))
    f = Field()
    for row, (y0, joints) in enumerate(((0, (0, 8)), (8, (4, 12)))):
        for k, jx in enumerate(joints):
            x0, x1 = jx, jx + 7
            lv = .54 + (.05 if (row + k) % 2 else -.04)
            for y in range(y0, y0 + 8):
                for x in range(x0, x1 + 1):
                    f[x % 16, y] = lv + (n[x % 16, y] - .5) * .55
            for x in range(x0, x1 + 1):
                f.add(x % 16, y0, .2)
                f.add(x % 16, y0 + 7, -.34)
                f.add(x % 16, y0 + 6, -.06)
            for y in range(y0 + 1, y0 + 7):
                f.add(x0 % 16, y, .14)
                f.add(x1 % 16, y, -.3)
    return f.to_image(BAUX, dither=.03, seed=3)


def polished_cut_bauxite():
    n = fbm(51)
    f = Field()
    for x, y in f.each():
        f[x, y] = .6 + (n[x, y] - .5) * .25 + .08 * (1 - (x + y) / 30)
    bevel_box(f, 0, 0, 15, 15, 0, lit=.24, dark=.36)
    for x, y in f.each():
        if 0 < x < 15 and 0 < y < 15:
            f.add(x, y, .6 + (n[x, y] - .5) * .25 + .08 * (1 - (x + y) / 30))
    recess(f, 2, 2, 13, 13, .07)
    return f.to_image(BAUX, dither=.02, seed=4)


# ------------------------------------------------------------------ ore overlays (drawn over vanilla stone)

def ore_overlay(ramp, seed, count, size, glint=None, area=(1, 1, 14, 14), min_gap=3.2, base_v=.5, spread=.5):
    """Chunky veins like Create's zinc ore: shaded lumps (lit top-left, dark rim bottom-right), kept apart."""
    import random
    r = random.Random(seed)
    f = Field(v=-1)
    placed = []
    tries = 0
    while len(placed) < count and tries < 500:
        tries += 1
        cx, cy = r.uniform(area[0], area[2]), r.uniform(area[1], area[3])
        if any((cx - a) ** 2 + (cy - b) ** 2 < min_gap ** 2 for a, b in placed):
            continue
        placed.append((cx, cy))
        rad = r.uniform(*size) / 2
        # a lump plus one or two satellites makes a vein rather than a disc
        parts = [(cx, cy, rad)]
        for _ in range(r.randint(1, 2)):
            a = r.uniform(0, 6.28)
            parts.append((cx + math.cos(a) * rad * 1.1, cy + math.sin(a) * rad * 1.1, rad * r.uniform(.5, .75)))
        for px0, py0, pr in parts:
            for y in range(int(py0 - pr) - 1, int(py0 + pr) + 2):
                for x in range(int(px0 - pr) - 1, int(px0 + pr) + 2):
                    dx, dy = (x + .5 - px0) / pr, (y + .5 - py0) / pr
                    if dx * dx + dy * dy > 1.0 + r.uniform(-.15, .2):
                        continue
                    v = base_v - spread * (dx + dy) / 2 - .15 * (dx * dx + dy * dy)
                    if 0 <= x < 16 and 0 <= y < 16:
                        f[x, y] = max(f[x, y], v)
    img = f.to_image(ramp, mask=lambda x, y: f[x, y] >= 0)
    if glint is not None:
        for (cx, cy) in placed:
            x, y = int(cx - .5), int(cy - .5)
            if 0 <= x < 16 and 0 <= y < 16 and r.random() < .7:
                put(img, x, y, glint)
    return img


def wolframite_overlay(seed=101, deep=False):
    return ore_overlay(WOLF, seed, 10 if not deep else 11, (2.0, 3.4), glint=R.wolf[7] if not deep else R.wolf[6],
                       min_gap=2.9, base_v=.36 if not deep else .3, spread=.62)


def nitre_overlay():
    return ore_overlay(NIT, 77, 10, (2.0, 3.2), glint=R.nit[7], min_gap=2.8, base_v=.5, spread=.7)


# ------------------------------------------------------------------ connected tiles

def framed_glass_tile(F):
    """Create-style framed glass: the casing's 2 px frame, a clear pane, a faint diagonal glare."""

    def tile(c):
        ff, on = frame_field(c, 9, lit_outer=.5, dark_outer=.26, lit_inner=.8, dark_inner=.4)
        img = ff.to_image(stretch(F, 15), mask=lambda x, y: (x, y) in on)
        if not (c["up"] or c["down"] or c["left"] or c["right"]):
            for i, a in ((0, 90), (1, 120), (2, 120), (3, 90)):
                put(img, 4 + i, 7 - i, (240, 242, 238, a))
            for i, a in ((0, 60), (1, 80)):
                put(img, 9 + i, 12 - i, (240, 242, 238, a))
        return img
    return tile


def hazard_px(x, y, d=0):
    """Muted hazard stripe value: returns (ramp, value) for a 45 degree band pattern."""
    k = (x + y) % 6
    if k < 3:
        return HY, .7 - .12 * (k == 2) + .1 * (k == 0) - d
    return HD, .55 - .15 * (k == 5) - d


def plating_top_tile():
    """Launch plating top: dark tread plate inside a hazard border around the whole connected area."""

    def tile(c):
        f = Field()
        n = fbm(17)
        for x, y in f.each():
            f[x, y] = .38 + (n[x, y] - .5) * .14
            # diamond tread: raised lozenges every 4 px, alternating direction
            cx, cy = x % 4, y % 4
            flip = ((x // 4) + (y // 4)) % 2
            on = (cx + cy == 2) if flip else (cx == cy)
            if on and 0 < cx < 3:
                f.add(x, y, .2)
            elif on:
                f.add(x, y, .08)
        img = f.to_image(TUN)
        for x, y in f.each():
            d, side = edge_distance(c, x, y)
            if d <= 2:
                ramp, v = hazard_px(x, y)
                if d == 0:
                    v += .12 if side in ("up", "left") else -.25
                elif d == 2:
                    v -= .1
                put(img, x, y, ramp[int(round(max(0, min(1, v)) * (len(ramp) - 1)))])
            elif d == 3:
                put(img, x, y, TUN[2] if side in ("up", "left") else TUN[9])
        return img
    return tile


def plating_side_tile():

    def tile(c):
        f = Field()
        n = fbm(7)
        for x, y in f.each():
            f[x, y] = .4 + (n[x, y] - .5) * .16 - .08 * (y / 15)
        for x in range(16):
            f[x, 4] = .08
            f[x, 5] = .72
            f[x, 15] = .05
        for x in (3, 11):
            f[x, 9] = .78
            f[x + 1, 10] = .12
        for side, xs in (("left", 0), ("right", 15)):
            if not c[side]:
                for y in range(5, 15):
                    f[xs, y] = .12 if side == "right" else .62
        img = f.to_image(TUN)
        for y in range(0, 4):
            for x in range(16):
                ramp, v = hazard_px(x, y, d=.06 * y)
                if y == 0:
                    v += .1
                put(img, x, y, ramp[int(round(max(0, min(1, v)) * (len(ramp) - 1)))])
        return img
    return tile


def rail_tile():
    """Launch rail truss (cutout): rounded red side rails with diagonal bracing; open ends get caps."""

    def tile(c):
        f = Field(v=-1)
        for x0 in (1, 12):
            for i, x in enumerate(range(x0, x0 + 3)):
                for y in range(16):
                    f[x, y] = (.7, .5, .22)[i] - .05 * (y % 8 == 7)
        for i in range(8):
            yy = 3 + i + (1 if i > 3 else 0)
            for x in (4 + i, 11 - i):
                f[x, yy] = .62
                f[x, yy + 1] = .28
        for (y, need) in ((0, "up"), (15, "down")):
            if not c[need]:
                for x in range(1, 15):
                    f[x, y] = .78 if need == "up" else .15
                    f[x, y + (1 if need == "up" else -1)] = .45
        for y in (4, 11):
            for x in (2, 13):
                f[x, y] = .95
                f[x, y + 1] = .25
        return f.to_image(RED, mask=lambda x, y: f[x, y] >= 0)
    return tile


def encased_cog_side_tile():
    """Side of a duralumin encased cogwheel: casing with a slot where the cog shows (vertical CT)."""
    base = duralumin_casing_tile()

    def tile(c):
        cc = dict(NO_CT)
        cc.update(up=c["up"], down=c["down"])
        img = base(cc)
        y0, y1 = (0 if c["up"] else 3), (15 if c["down"] else 12)
        f = Field()
        for x in range(4, 12):
            for y in range(y0, y1 + 1):
                f[x, y] = .1 + .06 * cyl((x - 4) / 7)
        for y in range(y0, y1 + 1):
            f[4, y] = .22
            f[11, y] = .78
        f.to_image(DUR if False else WOOD, mask=lambda x, y: 5 <= x <= 10 and y0 <= y <= y1, img=img)
        for y in range(y0, y1 + 1):
            put(img, 4, y, DUR[3])
            put(img, 11, y, DUR[11])
        return img
    return tile


def gearbox_opening():
    img = duralumin_casing_tile()(NO_CT)
    f = Field()
    for x, y in f.each():
        f[x, y] = .08 + .05 * (1 - (x + y) / 30)
    f.to_image(WOOD, mask=lambda x, y: 5 <= x <= 10 and 5 <= y <= 10, img=img)
    for i in range(4, 12):
        put(img, i, 4, DUR[3])
        put(img, 4, i, DUR[4])
        put(img, i, 11, DUR[12])
        put(img, 11, i, DUR[11])
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
        put(img, x, y, DUR[7])
    return img


def build():
    reg("block/duralumin_block", duralumin_block())
    reg("block/tungsten_block", tungsten_block())
    reg("block/raw_wolframite_block", raw_wolframite_block())
    reg("block/bauxite", bauxite())
    reg("block/cut_bauxite", cut_bauxite())
    reg("block/cut_bauxite_bricks", cut_bauxite_bricks())
    reg("block/polished_cut_bauxite", polished_cut_bauxite())
    reg("block/wolframite_ore_overlay", wolframite_overlay(101))
    reg("block/deepslate_wolframite_ore_overlay", wolframite_overlay(202, deep=True))
    reg("block/nitre_ore_overlay", nitre_overlay())

    for name, tile in (("duralumin_casing", duralumin_casing_tile()), ("tungsten_casing", tungsten_casing_tile())):
        reg("block/" + name, tile(NO_CT))
        reg("block/" + name + "_connected", ct_sheet("omni", tile))
    g = framed_glass_tile(R.dur)
    reg("block/duralumin_framed_glass", g(NO_CT))
    reg("block/duralumin_framed_glass_connected", ct_sheet("omni", g))
    p = plating_top_tile()
    reg("block/launch_plating_top", p(NO_CT))
    reg("block/launch_plating_top_connected", ct_sheet("omni", p))
    s = plating_side_tile()
    reg("block/launch_plating_side", s(NO_CT))
    reg("block/launch_plating_side_connected", ct_sheet("horizontal", s))
    rl = rail_tile()
    reg("block/launch_rail", rl(NO_CT))
    reg("block/launch_rail_connected", ct_sheet("vertical", rl))
    ec = encased_cog_side_tile()
    reg("block/duralumin_encased_cogwheel_side", ec(NO_CT))
    reg("block/duralumin_encased_cogwheel_side_connected", ct_sheet("vertical", ec))
    reg("block/duralumin_gearbox", gearbox_opening())
