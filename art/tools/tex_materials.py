"""Material blocks, stones, ores and casings."""
from px import *

T = {}  # name -> image (path relative to textures/, without .png)


def reg(name, img, mcmeta=None):
    T[name] = (img, mcmeta)
    return img


# ------------------------------------------------------------------ helpers

def tile_noise(ramp, base, cols, count, seed, size=(2, 4)):
    img = new(fill=ramp[base])
    clusters(img, 0, 0, 15, 15, [ramp[c] for c in cols], count, seed, size, wrap=True)
    return img


def plate4(ramp, base, seed, rivets=True):
    """2x2 bevelled plates (storage block look)."""
    img = new()
    for oy in (0, 8):
        for ox in (0, 8):
            bevel(img, ox, oy, ox + 7, oy + 7, ramp, base, light=2, dark=2)
            clusters(img, ox + 2, oy + 2, ox + 5, oy + 5, [ramp[base - 1], ramp[base + 1]], 2, seed + ox * 3 + oy,
                     (2, 3))
            if rivets:
                put(img, ox + 1, oy + 1, ramp[min(len(ramp) - 1, base + 3)])
                put(img, ox + 6, oy + 6, ramp[base - 2])
    return img


# ------------------------------------------------------------------ storage blocks

def duralumin_block():
    d = R.dur
    img = new()
    # four plates, rolled-sheet look with horizontal brushing
    for oy in (0, 8):
        for ox in (0, 8):
            bevel(img, ox, oy, ox + 7, oy + 7, d, 5, light=2, dark=3)
            for y in range(oy + 2, oy + 6, 2):
                hline(img, ox + 2, ox + 5, y, d[6] if (y + ox) % 4 else d[4])
            put(img, ox + 1, oy + 1, d[8])
            put(img, ox + 6, oy + 6, d[2])
    return img


def tungsten_block():
    t = R.tun
    img = new(fill=t[4])
    bevel(img, 0, 0, 15, 15, t, 4, light=3, dark=3)
    frame(img, 1, 1, 14, 14, t[6], t[2])
    # heavy ingot plates: three horizontal bars
    for i, y0 in enumerate((3, 7, 11)):
        bevel(img, 3, y0, 12, y0 + 2, t, 4 + (i % 2), light=2, dark=2)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        put(img, x, y, t[8])
    clusters(img, 3, 3, 12, 13, [t[3], t[5]], 3, 11, (2, 3))
    return img


def raw_wolframite_block():
    w = R.wolf
    img = tile_noise(w, 3, (2, 4, 5), 22, 7)
    r = rng(5)
    for _ in range(9):  # chunky lumps with a lit top-left and a dark underside
        x, y = r.randrange(16), r.randrange(16)
        put(img, x, y, w[5])
        put(img, (x + 1) % 16, y, w[4])
        put(img, x, (y + 1) % 16, w[2])
        put(img, (x + 1) % 16, (y + 1) % 16, w[1])
    for _ in range(6):  # steel glints
        x, y = r.randrange(16), r.randrange(16)
        put(img, x, y, w[7])
        put(img, (x + 1) % 16, y, w[6])
    return img


# ------------------------------------------------------------------ bauxite family

def bauxite():
    b = R.baux
    img = tile_noise(b, 4, (3, 5, 2, 6), 30, 21, (2, 5))
    r = rng(3)
    for _ in range(3):  # strata streaks, like Create's layered stones
        y = r.randrange(16)
        x0 = r.randrange(16)
        for i in range(r.randint(4, 7)):
            put(img, (x0 + i) % 16, y, b[2])
            put(img, (x0 + i) % 16, (y + 1) % 16, b[5])
    return img


def cut_bauxite():
    b = R.baux
    img = new(fill=b[5])
    bevel(img, 0, 0, 15, 15, b, 5, light=2, dark=3)
    clusters(img, 2, 2, 13, 13, [b[4], b[6]], 8, 31, (2, 3))
    return img


def cut_bauxite_bricks():
    b = R.baux
    img = new(fill=b[2])
    rows = [(0, 7, 0), (8, 15, 4)]
    for y0, y1, off in rows:
        for x0 in range(-off, 16, 8):
            bevel(img, max(0, x0), y0, min(15, x0 + 7), y1 - 1, b, 5, light=2, dark=2)
            # bricks that wrap keep their edges on both sides
        hline(img, 0, 15, y1, b[1])
    clusters(img, 1, 1, 14, 14, [b[4], b[6]], 6, 41, (2, 2),
             mask=lambda x, y: get(img, x, y) == b[5])
    # wrap-around brick in the lower row needs a joint at the seam
    vline(img, 3, 8, 14, b[1])
    vline(img, 11, 8, 14, b[1])
    vline(img, 7, 0, 6, b[1])
    vline(img, 15, 0, 6, b[1])
    return img


def polished_cut_bauxite():
    b = R.baux
    img = new(fill=b[6])
    bevel(img, 0, 0, 15, 15, b, 5, light=3, dark=3)
    frame(img, 2, 2, 13, 13, b[4], b[7])
    rect(img, 3, 3, 12, 12, b[6])
    clusters(img, 4, 4, 11, 11, [b[5], b[7]], 3, 51, (2, 3))
    return img


# ------------------------------------------------------------------ ore overlays (drawn over vanilla stone by reference)

def ore_overlay(ramp, seed, n=5, glint=None, dark_shadow=None):
    img = new()
    r = rng(seed)
    spots = []
    tries = 0
    while len(spots) < n and tries < 200:
        tries += 1
        x, y = r.randrange(1, 13), r.randrange(1, 13)
        if all(abs(x - a) + abs(y - b) > 5 for a, b in spots):
            spots.append((x, y))
    for (x, y) in spots:
        shape = [(0, 0), (1, 0), (0, 1), (1, 1)] + r.sample([(2, 0), (2, 1), (0, 2), (1, 2), (-1, 1), (1, -1)],
                                                            r.randint(0, 3))
        for dx, dy in shape:  # shadow first (below/right)
            put(img, x + dx + 1, y + dy + 1, dark_shadow or ramp[0])
        for dx, dy in shape:
            c = ramp[len(ramp) - 3] if dx + dy == 0 else ramp[len(ramp) - 4] if dx + dy == 1 else ramp[2]
            put(img, x + dx, y + dy, c)
        if glint is not None:
            put(img, x, y, glint)
    return img


def wolframite_overlay(seed=101):
    w = R.wolf
    return ore_overlay([w[0], w[1], w[2], w[3], w[4], w[5]], seed, 5, glint=w[7], dark_shadow=w[0])


def nitre_overlay():
    n = R.nit
    img = new()
    r = rng(77)
    # white crystal clusters: small upright prisms
    for (x, y) in ((2, 3), (9, 2), (5, 9), (12, 10), (1, 12)):
        h = r.randint(2, 4)
        for i in range(h):
            put(img, x, y + i, n[6] if i == 0 else n[5])
            put(img, x + 1, y + i, n[4])
            put(img, x + 2, y + i + 1, n[1])
        put(img, x + 1, y + h, n[2])
        put(img, x, y + h, n[3])
        if r.random() < 0.7:
            put(img, x - 1, y + 1, n[7])
    return img


# ------------------------------------------------------------------ casings (with connected sheets)

def casing_tile(ramp, panel, ring, seed, rivets=True, brushed=True, horizontal=False):
    """Create-like casing: dark outline, 2 px lit/shaded frame ring, inset shadow, plated panel (tiles seamlessly)."""
    n = len(ramp)

    def tile(c):
        img = new()
        for y in range(16):
            for x in range(16):
                d, side = edge_distance(c, x, y)
                lit = side in ("up", "left")
                if d == 0:
                    col = ramp[2] if lit else ramp[0]
                elif d == 1:
                    col = ramp[n - 2] if lit else ramp[ring - 1]
                elif d == 2:
                    col = ramp[ring + 1] if lit else ramp[ring - 2]
                elif d == 3:
                    col = ramp[1] if lit else ramp[panel + 2]
                else:
                    u = y if horizontal else x
                    k = u % 5
                    col = ramp[panel - 2] if k == 0 else ramp[panel + 1] if k == 1 else ramp[panel]
                    if brushed and k in (2, 3) and ((x * 7 + y * 13 + seed) % 11 == 0):
                        col = ramp[panel - 1]
                put(img, x, y, col)
        if rivets:
            for (x, y, need) in ((2, 2, ("up", "left")), (13, 2, ("up", "right")), (2, 13, ("down", "left")),
                                 (13, 13, ("down", "right"))):
                if not c[need[0]] and not c[need[1]]:
                    put(img, x, y, ramp[n - 1])
        return img
    return tile


def framed_glass_tile(ramp):
    n = len(ramp)

    def tile(c):
        img = new()
        for y in range(16):
            for x in range(16):
                d, side = edge_distance(c, x, y)
                lit = side in ("up", "left")
                if d == 0:
                    put(img, x, y, ramp[n - 3] if lit else ramp[1])
                elif d == 1:
                    put(img, x, y, ramp[5] if lit else ramp[3])
        # glass streaks (only drawn on unconnected tiles to keep large panes clean)
        if not (c["up"] or c["down"] or c["left"] or c["right"]):
            for i in range(3):
                put(img, 4 + i, 6 - i, (230, 240, 255, 150))
            put(img, 10, 11, (230, 240, 255, 120))
            put(img, 11, 10, (230, 240, 255, 120))
        return img
    return tile


def plating_top_tile():
    """Launch plating top: dark tread plate with hazard border around the whole connected area."""
    t = R.tun

    def tile(c):
        img = new(fill=t[3])
        for y in range(16):
            for x in range(16):
                # diamond tread pattern (tiles seamlessly)
                if (x + y) % 4 == 0 and (x - y) % 4 == 0:
                    put(img, x, y, t[5])
                    put(img, (x + 1) % 16, (y + 1) % 16, t[1])
        for y in range(16):
            for x in range(16):
                d, side = edge_distance(c, x, y)
                if d <= 2:
                    k = (x + y) % 6
                    col = (R.hy[4] if k == 0 else R.hy[3] if k < 2 else R.hy[2]) if k < 3 else \
                        (R.hd[2] if k == 3 else R.hd[1])
                    if d == 0:
                        col = shade(col, 1.12) if side in ("up", "left") else shade(col, 0.6)
                    put(img, x, y, col)
                elif d == 3:
                    put(img, x, y, t[1])
        return img
    return tile


def plating_side_tile():
    t = R.tun

    def tile(c):
        img = new(fill=t[3])
        # hazard band at the top, dark metal below with bolts
        hazard(img, 0, 0, 15, 3)
        hline(img, 0, 15, 4, t[1])
        hline(img, 0, 15, 5, t[5])
        for x in range(0, 16, 4):
            vline(img, x, 6, 15, t[2])
        for y in (9, 13):
            for x in range(2, 16, 4):
                put(img, x, y, t[6])
                put(img, x + 1, y + 1 if y + 1 < 16 else y, t[1])
        for side, xs in (("left", 0), ("right", 15)):
            if not c[side]:
                vline(img, xs, 0, 15, t[1] if side == "right" else t[6])
        hline(img, 0, 15, 15, t[1])
        return img
    return tile


def rail_tile():
    """Launch rail truss (cutout): red side rails with diagonal bracing; open ends lose the caps when stacked."""
    r = R.red

    def tile(c):
        img = new()
        for x0 in (1, 12):
            rect(img, x0, 0, x0 + 2, 15, r[3])
            vline(img, x0, 0, 15, r[5])
            vline(img, x0 + 2, 0, 15, r[1])
        # diagonal brace between the posts
        for i in range(8):
            put(img, 4 + i, 3 + i + (1 if i > 3 else 0), r[4])
            put(img, 11 - i, 3 + i + (1 if i > 3 else 0), r[4])
            put(img, 4 + i, 4 + i + (1 if i > 3 else 0), r[2])
            put(img, 11 - i, 4 + i + (1 if i > 3 else 0), r[2])
        for (y, need) in ((0, "up"), (15, "down")):
            if not c[need]:
                hline(img, 1, 14, y, r[5] if need == "up" else r[1])
                hline(img, 1, 14, y + (1 if need == "up" else -1), r[2])
        for y in (4, 11):
            put(img, 2, y, r[6])
            put(img, 13, y, r[6])
        return img
    return tile


def encased_cog_side_tile():
    """Side of a duralumin encased cogwheel: casing frame with a slot showing the cog (vertical CT)."""
    d = R.dur
    base = casing_tile(d, 4, 5, 3, rivets=False)

    def tile(c):
        cc = dict(NO_CT)
        cc.update(up=c["up"], down=c["down"])
        img = base(cc)
        rect(img, 4, 0 if c["up"] else 3, 11, 15 if c["down"] else 12, d[1])
        vline(img, 4, 0, 15, d[2])
        vline(img, 11, 0, 15, d[6])
        return img
    return tile


def gearbox_opening():
    d = R.dur
    img = casing_tile(d, 4, 5, 9)(NO_CT)
    rect(img, 4, 4, 11, 11, d[1])
    frame(img, 4, 4, 11, 11, d[2], d[6])
    rect(img, 6, 6, 9, 9, d[0])
    return img


def build():
    d, t = R.dur, R.tun
    reg("block/duralumin_block", duralumin_block())
    reg("block/tungsten_block", tungsten_block())
    reg("block/raw_wolframite_block", raw_wolframite_block())
    reg("block/bauxite", bauxite())
    reg("block/cut_bauxite", cut_bauxite())
    reg("block/cut_bauxite_bricks", cut_bauxite_bricks())
    reg("block/polished_cut_bauxite", polished_cut_bauxite())
    reg("block/wolframite_ore_overlay", wolframite_overlay(101))
    reg("block/deepslate_wolframite_ore_overlay", wolframite_overlay(202))
    reg("block/nitre_ore_overlay", nitre_overlay())

    for name, ramp, panel, ring, seed in (("duralumin_casing", d, 4, 6, 1), ("tungsten_casing", t, 3, 5, 2)):
        tile = casing_tile(ramp, panel, ring, seed)
        reg("block/" + name, tile(NO_CT))
        reg("block/" + name + "_connected", ct_sheet("omni", tile))
    g = framed_glass_tile(d)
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
