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


def casing(F, inset_ramp, inset_field, seed, **contrast):
    """F: stretched frame ramp. inset_field(c) -> Field for the whole tile (only d >= 2 is used)."""

    def tile(c):
        ff, on = frame_field(c, seed, **contrast)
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
                f.add(x, y, .14 if side in ("up", "left") else -.07)
        return f
    return make


def duralumin_casing_tile():
    return casing(DUR, WOOD, plank_field(5, horizontal=True), 1, lit_inner=.77, dark_inner=.43)


def tungsten_casing_tile():
    return casing(TUN, TUN, plate_field(3), 2, lit_inner=.91, dark_outer=.21)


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
    """Broad cast faces. The open channel between slabs distinguishes stock from casing."""
    img = new()
    for y, v in enumerate((2, 8, 10, 8, 7, 7, 6, 4, 2, 9, 8, 7, 6, 6, 5, 1)):
        hline(img, 1, 14, y, TUN[v])
    for x in (2, 3, 7, 8, 9, 12):
        for y in (2, 3, 4, 10, 11, 12):
            if (x + y // 2) % 4 < 2:
                put(img, x, y, TUN[9 if y < 4 else 7])
    vline(img, 0, 0, 15, TUN[6])
    vline(img, 15, 0, 15, TUN[2])
    return img


def metal_end(light):
    # Rolled billet end versus the shallow ribs of the two tungsten castings.
    r = DUR if light else TUN
    img = new(fill=r[7])
    if light:
        frame(img, 0, 0, 15, 15, r[7], r[3])
        frame(img, 1, 1, 14, 14, r[11], r[6])
        for y in range(2, 14):
            for x in range(2, 14):
                put(img, x, y, r[8 + (x+y) % 12 // 5 + int(7 < x+y < 12)])
        hline(img, 3, 6, 1, r[13])
    else:
        frame(img, 0, 0, 15, 15, r[5], r[2])
        for x in (1, 9):
            frame(img, x, 1, x+5, 14, r[10], r[4])
            vline(img, x+1, 3, 12, r[8])
            vline(img, x+4, 5, 13, r[6])
        vline(img, 7, 1, 14, r[3])
        vline(img, 8, 1, 14, r[5])
    return img


def raw_wolframite_block():
    """A continuous mosaic of rough facets. Distance wraps at every edge of the tile."""
    seeds = ((0, 2), (5, 0), (10, 2), (14, 4), (4, 5), (9, 7),
             (1, 9), (6, 10), (13, 10), (3, 13), (10, 14), (15, 15))
    img = new()
    for x in range(16):
        for y in range(16):
            near = []
            for i, (cx, cy) in enumerate(seeds):
                u, v = (x-cx+8) % 16 - 8, (y-cy+8) % 16 - 8
                near.append((u*u + v*v + abs(u+v), u, v, i))
            d, u, v, i = min(near)
            value = 4 + (i % 3 == 1) - (u + v + 1)//2
            if d >= 10:
                value -= 1
            if d >= 14:
                value -= 2
            if d in (2, 4) and u+v < 0 and i % 3 != 2:
                value = 7
            put(img, x, y, R.wolf[max(0, min(7, value))])
    return img


def stone_field(seed, contrast=1.0, base=.5):
    n = fbm(seed, octaves=((4, .4), (8, .35), (16, .25)))
    f = Field()
    for x, y in f.each():
        f[x, y] = base + (n[x, y] - .5) * 1.9 * contrast
    return f


def bauxite(variant=0):
    """Rust-red nodules in a softer matrix. Four natural tiles break up long outcrops."""
    f = stone_field(551 + variant, .52, .42)
    r = rng(35 + variant)
    for cell in range(9):
        cx = (cell % 3)*5 + r.randrange(4)
        cy = (cell // 3)*5 + r.randrange(4)
        radius = r.choice((1.5, 2, 2.5))
        for dx in range(-2, 3):
            for dy in range(-2, 3):
                if dx*dx + dy*dy <= radius*radius:
                    f.add((cx+dx) % 16, (cy+dy) % 16, .21 - .075*(dx+dy))
    return f.to_image(BAUX)


def cut_bauxite():
    f = stone_field(31, .56, .5)
    # A plain cut face needs to run into its neighbour without a framed edge.
    for x, y in f.each():
        if (x - 2*y) % 16 in (4, 5) and 6 <= y < 10:
            f.add(x, y, -.08)
    return f.to_image(BAUX)


def cut_bauxite_bricks():
    """Half-bond, two courses per block. Keep one quiet face between successive joints."""
    f = stone_field(41, .48, .51)
    for x, y in f.each():
        u = (x - 8*(y//8)) % 16
        v = y % 8
        if u == 15 or v == 7:
            f.add(x, y, -.31)
        elif v == 0:
            f.add(x, y, .16 if u not in (2, 10) else .09)
        elif u == 0:
            f.add(x, y, .09)
        elif v == 6:
            f.add(x, y, -.04)
    return f.to_image(BAUX)


def polished_cut_bauxite():
    f = stone_field(55, .39, .56)
    for x, y in f.each():
        if x == 15 or y == 15:
            f.add(x, y, -.26)
        elif y == 0 or x == 0:
            f.add(x, y, .21 if x+y < 11 else .1)
        elif x+y < 7:
            f.add(x, y, .06)
    return f.to_image(BAUX)


def ore_overlay(places, ramp):
    """A few stepped, contiguous cuts. The host stone is sampled by the model in game."""
    cuts = ((".64.", "5732", "4210", ".10."),
            ("654", "732", "310"),
            (".75", "542", "21."),
            (".54.", "6742", "4310"),
            ("642", "32."))
    img = new()
    for x, y, shape in places:
        for j, row in enumerate(cuts[shape]):
            for i, n in enumerate(row):
                if n != ".":
                    img.putpixel((x+i, y+j), ramp[int(n)])
    return img


def wolframite_overlay(deep=False):
    if deep:
        return ore_overlay([(1, 2, 2), (6, 0, 4), (11, 1, 0), (4, 6, 3), (9, 5, 2),
                            (0, 10, 4), (3, 12, 0), (9, 10, 1), (13, 13, 2)],
                           [WOLF[n] for n in (1, 3, 4, 6, 7, 9, 10, 12)])
    return ore_overlay([(0, 1, 3), (6, 1, 4), (10, 2, 0), (3, 5, 1), (8, 7, 2),
                        (0, 9, 2), (4, 11, 0), (12, 10, 3), (10, 14, 4)], R.wolf)


def nitre_overlay():
    return ore_overlay([(1, 1, 1), (6, 2, 4), (12, 1, 2), (9, 5, 3), (3, 7, 0),
                        (0, 12, 4), (7, 12, 1), (12, 10, 0)], R.nit)


# ------------------------------------------------------------------ connected tiles

def framed_glass_tile(F):
    """Create-style framed glass: the casing's 2 px frame, a clear pane, a faint diagonal glare."""

    def tile(c):
        ff, on = frame_field(c, 9, lit_outer=.5, dark_outer=.26, lit_inner=.8, dark_inner=.4)
        img = ff.to_image(stretch(F, 15), mask=lambda x, y: (x, y) in on)
        # Cutout alpha is binary in the client. Reflect only at the corners of the whole pane.
        if not c["left"] and not c["up"]:
            for i in range(4):
                put(img, 3+i, 6-i, R.dur[7])
            put(img, 3, 4, R.dur[6])
            put(img, 4, 3, R.dur[6])
        if not c["right"] and not c["down"]:
            for i in range(2):
                put(img, 11+i, 12-i, R.dur[6])
        return img
    return tile


def hazard_px(x, y, d=0):
    """Muted hazard stripe value: returns (ramp, value) for a 45 degree band pattern."""
    k = (x + y) % 8
    if k < 4:
        return HY, .68 - .12 * (k == 3) + .1 * (k == 0) - d
    return HD, .55 - .15 * (k == 7) - d


def plating_top_tile():
    """Launch plating top: dark tread plate inside a hazard border around the whole connected area."""

    def tile(c):
        f = Field()
        n = fbm(17)
        for x, y in f.each():
            f[x, y] = .29 + (n[x, y] - .5) * .15
            # diamond tread: raised lozenges every 4 px, alternating direction
            cx, cy = x % 4, y % 4
            flip = ((x // 4) + (y // 4)) % 2
            on = (cx + cy == 2) if flip else (cx == cy)
            if on and 0 < cx < 3:
                f.add(x, y, .14)
            elif on:
                f.add(x, y, -.06)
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
    """Two faces of a punched brace. Omit the end plates between connected levels."""
    def tile(c):
        im = new()
        for i in range(10):
            for x in (3+i, 12-i):
                put(im, x, 2+i, R.red[6])
                put(im, x, 3+i, R.red[4])
                put(im, x, 4+i, R.red[2])
        for y, name in ((0, "up"), (14, "down")):
            if not c[name]:
                hline(im, 3, 12, y, R.red[5])
                hline(im, 3, 12, y+1, R.red[2])
        return im
    return tile


def encased_cog_side_tile():
    """Create's small cog parent maps y=6..9 to the moving teeth, regardless of the shaft axis."""
    base = duralumin_casing_tile()

    def tile(c):
        cc = dict(NO_CT, left=c["up"], right=c["down"])
        img = base(cc)
        rect(img, 2 if not cc["left"] else 0, 6, 13 if not cc["right"] else 15, 9, CLEAR)
        for x in range(16):
            if edge_distance(cc, x, 6)[0] >= 2:
                put(img, x, 5, R.wood[0])
                put(img, x, 10, R.wood[5])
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
    for variant in range(1, 4):
        reg(f"block/bauxite_{variant}", bauxite(variant))
    reg("block/duralumin_end", metal_end(True))
    reg("block/tungsten_end", metal_end(False))
    reg("block/cut_bauxite", cut_bauxite())
    reg("block/cut_bauxite_bricks", cut_bauxite_bricks())
    reg("block/polished_cut_bauxite", polished_cut_bauxite())
    reg("block/wolframite_ore_overlay", wolframite_overlay())
    reg("block/deepslate_wolframite_ore_overlay", wolframite_overlay(deep=True))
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
