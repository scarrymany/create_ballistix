"""Rocket segment textures. Hull faces use columns 2..13 (the hull is a 12 px column)."""
from px import *

T = {}


def reg(name, img, mcmeta=None):
    T[name] = (img, mcmeta)


import math

from shade import Field, stretch, fbm, value_noise, bevel_box, recess

DUR = stretch(R.dur, 15)
TUN = stretch(R.tun, 15)
RED = stretch(R.red, 12)
HY = stretch(R.hy, 10)
HD = stretch(R.hd, 7)
GLOW = stretch(R.glow, 10)
CIRC = stretch(R.circ, 10)
FUEL = stretch(R.fuel, 10)
PROP = stretch(R.prop, 10)


def q(ramp, v):
    return ramp[int(round(max(0.0, min(1.0, v)) * (len(ramp) - 1)))]


# ------------------------------------------------------------------ hull panels
# The hull is a 12 px square column (x 2..13 on every side face). Panels are flat plates, so the shading is a soft
# top-to-bottom falloff, a lit left edge and a shaded right edge (the column's corners), brushed grain, one riveted
# seam across the middle.

def hull_field(seed=1, base=.6, seam=8, rivets=True, grain=.1):
    n = fbm(seed)
    f = Field()
    for x, y in f.each():
        v = base + (n[x, y] - .5) * grain + .07 * (1 - y / 15) - .03
        if x in (2, 3):
            v += (.1, .05)[x - 2]
        if x in (12, 13):
            v -= (.06, .12)[x - 12]
        f[x, y] = v
    if seam is not None:
        for x in range(16):
            f.add(x, seam, -.26)
            f.add(x, seam + 1, .12)
        if rivets:
            for x in range(4, 13, 3):
                f.add(x, seam + 2, .2)
                f.add(x, seam + 3, -.1)
                f.add(x, seam - 2, .2)
                f.add(x, seam - 1, -.08)
    return f


def hull(seed=1, ramp=None, **kw):
    return hull_field(seed, **kw).to_image(ramp or DUR)


def paint_band(img, f, y0, y1, ramp, base=.55):
    """A painted band over the hull: keeps the hull's light falloff, adds a lit top lip and a dark bottom lip."""
    for y in range(y0, y1 + 1):
        for x in range(16):
            v = base + (f[x, y] - .6) * .8
            if y == y0:
                v += .14
            if y == y1:
                v -= .16
            put(img, x, y, q(ramp, v))


def end_cap(ramp=None, centre_ramp=None):
    """Top/bottom face: a docking plate with a recessed ring and four bolts, lit from the top-left."""
    ramp = ramp or DUR
    f = Field(v=.55)
    n = fbm(5)
    for x, y in f.each():
        f[x, y] = .55 + (n[x, y] - .5) * .1 + .06 * (1 - (x + y) / 30)
    bevel_box(f, 2, 2, 13, 13, .55, lit=.16, dark=.24)
    for x, y in f.each():
        if 2 < x < 13 and 2 < y < 13:
            f.add(x, y, (n[x, y] - .5) * .1 + .04 * (1 - (x + y) / 30))
    recess(f, 5, 5, 10, 10, .22)
    for x in range(6, 10):
        for y in range(6, 10):
            f.add(x, y, -.12)
    for (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12)):
        f[x, y] = .9
    img = f.to_image(ramp)
    return img


def band_tex():
    """Joint band: dark tungsten strap with a bolt every 4 px (any 1.5 px slice of it reads the same)."""
    f = Field()
    for x, y in f.each():
        k = x % 4
        v = .42 + (.05 if y % 2 else 0)
        if k == 1:
            v = .82
        elif k == 2:
            v = .2
        f[x, y] = v
    return f.to_image(TUN)


def rail_tex():
    f = Field()
    for x, y in f.each():
        v = (.7, .45, .55, .3)[x % 4] - .03 * (y % 4 == 3) + .06 * (y % 4 == 0)
        f[x, y] = v
    return f.to_image(DUR)


def window_tex():
    img = new()
    f = Field()
    for x, y in f.each():
        f[x, y] = .25 + .06 * (1 - y / 15)
        if 0.35 < (x + y) / 30 < .5:
            f.add(x, y, .3)
    glass = [(0x1d, 0x3a, 0x44, 255), (0x2a, 0x55, 0x60, 255), (0x3c, 0x76, 0x80, 255), (0x58, 0x9c, 0xa3, 255),
             (0x8c, 0xc8, 0xc6, 255), (0xd2, 0xee, 0xe6, 255)]
    f.to_image(stretch(glass, 10), img=img)
    for i in range(16):  # tungsten frame on every edge (the window box is 6 px wide)
        for (x, y, v) in ((i, 0, .7), (i, 15, .15), (0, i, .6), (15, i, .2)):
            put(img, x, y, q(TUN, v))
    return img


def pipe_tex():
    f = Field()
    for x, y in f.each():
        f[x, y] = (.78, .55, .3, .5)[x % 4] - (.2 if y % 8 == 0 else 0)
    return f.to_image(stretch(R.brass[1:8], 12))


# ------------------------------------------------------------------ segments

def nose_cone():
    """Skin of the nose panels (v 3..15 of the texture is used): red tip, white body, one red stripe."""
    f = hull_field(11, seam=None)
    img = f.to_image(DUR)
    paint_band(img, f, 0, 6, RED, .6)
    for x in range(16):
        put(img, x, 7, q(RED, .2))
    paint_band(img, f, 11, 12, RED, .5)
    return img


def nose_tip():
    f = Field()
    for x, y in f.each():
        f[x, y] = .6 + .2 * (1 - (x + y) / 30)
    bevel_box(f, 0, 0, 15, 15, .55, lit=.2, dark=.3)
    return f.to_image(RED)


def guidance():
    f = hull_field(21)
    img = f.to_image(DUR)
    # vent grille under the seam, and a status lamp
    for y in (11, 13):
        for x in range(4, 12):
            put(img, x, y, q(TUN, .2))
            put(img, x, y + 1, q(DUR, .78))
    put(img, 12, 3, GLOW[7])
    put(img, 12, 4, GLOW[3])
    put(img, 3, 3, CIRC[8])
    return img


def warhead(kind):
    if kind == "bunker_buster":
        f = hull_field(31, base=.5)
        img = f.to_image(TUN)
        for y in range(3, 7):
            for x in range(16):
                ramp, v = (HY, .7) if (x + y) % 6 < 3 else (HD, .45)
                put(img, x, y, q(ramp, v + (.12 if y == 3 else -.15 if y == 6 else 0)))
        paint_band(img, f, 11, 12, TUN, .3)
        return img
    f = hull_field(32)
    img = f.to_image(DUR)
    col = {"he": RED, "incendiary": GLOW, "cluster": CIRC, "mining_charge": HY}[kind]
    paint_band(img, f, 2, 6, col, .55 if kind != "incendiary" else .5)
    stencil = q(R.nit, 1.0) if kind != "mining_charge" else q(TUN, .2)
    if kind == "he":
        for x in (4, 5, 7, 9, 10, 12):
            put(img, x, 4, stencil)
    elif kind == "incendiary":
        for x, h in ((4, 1), (6, 2), (8, 1), (10, 2), (12, 1)):
            for y in range(5 - h, 6):
                put(img, x, y, GLOW[8] if y == 5 - h else GLOW[6])
    elif kind == "cluster":
        for x in range(4, 13, 3):
            put(img, x, 4, stencil)
            put(img, x + 1, 4, stencil)
    elif kind == "mining_charge":
        for x in range(3, 13, 3):
            put(img, x, 4, stencil)
            put(img, x + 1, 5, stencil)
            put(img, x + 2, 4, stencil)
    paint_band(img, f, 12, 12, col, .45)
    return img


def fuel_tank():
    f = hull_field(41, seam=None)
    img = f.to_image(DUR)
    paint_band(img, f, 6, 9, FUEL, .55)
    for x in range(4, 13, 2):  # stencil ticks on the fuel band
        put(img, x, 7, q(FUEL, .9))
    for y in (2, 13):
        for x in range(4, 13, 3):
            put(img, x, y, q(DUR, .86))
            put(img, x, y + 1, q(DUR, .4))
    return img


def engine_housing():
    f = hull_field(51, base=.48, seam=12)
    img = f.to_image(TUN)
    # two turbopump feed lines in duralumin, shaded as round pipes
    for x0 in (4, 10):
        for y in range(1, 11):
            put(img, x0, y, q(DUR, .78 - .02 * y))
            put(img, x0 + 1, y, q(DUR, .5 - .02 * y))
        put(img, x0, 5, q(DUR, .95))
    return img


def nozzle_bell():
    """Bell skin: heat-darkened steel, lighter near the throat (top), a straw-to-blue heat tint near the rim."""
    f = Field()
    for x, y in f.each():
        f[x, y] = .62 - .3 * (y / 15) + (.08 if x % 4 == 0 else 0) - (.06 if x % 4 == 2 else 0)
    img = f.to_image(TUN)
    for x in range(16):  # heat tint on the rim rows (the bell rings sample v 10..16)
        put(img, x, 15, q(GLOW, .22))
        put(img, x, 11, q(TUN, .2))
    return img


def nozzle_inside():
    f = Field()
    for x, y in f.each():
        d = math.hypot(x - 7.5, y - 7.5) / 8
        f[x, y] = .05 + .3 * d
    img = f.to_image(TUN)
    for x in range(6, 10):
        for y in range(6, 10):
            put(img, x, y, q(GLOW, .3 - .05 * math.hypot(x - 7.5, y - 7.5)))
    return img


def motor_side(fill):
    f = hull_field(61, seam=None)
    img = f.to_image(DUR)
    paint_band(img, f, 4, 6, RED, .55)
    if fill == "empty":
        for x in range(4, 13, 2):
            put(img, x, 11, q(DUR, .25))
    else:
        ramp = PROP if fill == "uncured" else CIRC
        paint_band(img, f, 10, 12, ramp, .55)
    return img


def motor_top(fill):
    img = end_cap()
    f = Field()
    if fill == "empty":
        for x, y in f.each():
            f[x, y] = .08 + .1 * math.hypot(x - 7.5, y - 7.5) / 4
        f.to_image(TUN, mask=lambda x, y: 5 < x < 10 and 5 < y < 10, img=img)
    else:
        n = fbm(9 if fill == "uncured" else 19)
        ramp = PROP if fill == "uncured" else stretch(R.prop[:5], 8)
        for x, y in f.each():
            f[x, y] = .55 + (n[x, y] - .5) * .5 + .15 * (1 - (x + y) / 30)
        f.to_image(ramp, mask=lambda x, y: 5 < x < 10 and 5 < y < 10, img=img)
    return img


def fin():
    """Fin plate: u runs along the fin's span, v down its height; a red leading edge on top, lit top-left."""
    f = Field()
    n = fbm(71)
    for x, y in f.each():
        f[x, y] = .6 + (n[x, y] - .5) * .1 + .08 * (1 - y / 15)
    bevel_box(f, 0, 0, 15, 15, 0, lit=.15, dark=.25, inner=False)
    for x, y in f.each():
        if 0 < x < 15 and 0 < y < 15:
            f.add(x, y, .6 + (n[x, y] - .5) * .1 + .08 * (1 - y / 15))
    img = f.to_image(DUR)
    paint_band(img, f, 0, 4, RED, .6)
    for y in range(6, 15, 3):  # rib rivets
        put(img, 3, y, q(DUR, .9))
        put(img, 12, y, q(DUR, .9))
    return img


def separator():
    f = hull_field(81, seam=None)
    img = f.to_image(DUR)
    for y in range(6, 10):
        for x in range(16):
            ramp, v = (HY, .7) if (x + y) % 6 < 3 else (HD, .45)
            put(img, x, y, q(ramp, v + (.12 if y == 6 else -.18 if y == 9 else 0)))
    return img


def flame(core, hot, outer):
    """Exhaust flame sheet (translucent, emissive): bright core fading downwards."""
    img = new()
    for y in range(16):
        for x in range(16):
            dx = abs(x - 7.5) / 8
            t = y / 15
            a = max(0.0, 1 - dx * (1.4 + t)) * (1 - 0.65 * t)
            if a <= 0.05:
                continue
            c = core if dx < 0.25 and t < 0.6 else hot if dx < 0.5 else outer
            put(img, x, y, c[:3] + (int(255 * min(1, a + 0.15)),))
    return img


def build():
    reg("block/rocket_hull", hull())
    reg("block/rocket_hull_end", end_cap())
    reg("block/rocket_band", band_tex())
    reg("block/rocket_rail", rail_tex())
    reg("block/rocket_window", window_tex())
    reg("block/rocket_pipe", pipe_tex())
    reg("block/nose_cone", nose_cone())
    reg("block/nose_cone_tip", nose_tip())
    reg("block/guidance_module", guidance())
    for k in ("he", "incendiary", "cluster", "bunker_buster", "mining_charge"):
        reg(f"block/{k}_warhead", warhead(k))
    reg("block/liquid_fuel_tank", fuel_tank())
    reg("block/liquid_rocket_engine", engine_housing())
    reg("block/rocket_nozzle_bell", nozzle_bell())
    reg("block/rocket_nozzle_inside", nozzle_inside())
    for f in ("empty", "uncured", "cured"):
        reg(f"block/solid_rocket_motor_{f}", motor_side(f))
        reg(f"block/solid_rocket_motor_top_{f}", motor_top(f))
    reg("block/fin_section_fin", fin())
    reg("block/stage_separator", separator())
    g = R.glow
    fl = flame(g[6], g[4], g[2])
    frames = new(16, 64)
    for i in range(4):  # flicker animation
        f = fl.copy()
        r = rng(i)
        for _ in range(10):
            x, y = r.randrange(16), r.randrange(16)
            p = get(f, x, y)
            if p[3]:
                put(f, x, y, g[6][:3] + (p[3],) if r.random() < .5 else g[3][:3] + (p[3],))
        frames.paste(f, (0, i * 16))
    reg("block/engine_flame", frames, {"animation": {"frametime": 2, "interpolate": True}})
    sf = flame(g[5], g[4], g[3])
    frames2 = new(16, 64)
    for i in range(4):
        f = sf.copy()
        r = rng(10 + i)
        for _ in range(12):
            x, y = r.randrange(16), r.randrange(16)
            p = get(f, x, y)
            if p[3]:
                put(f, x, y, g[6][:3] + (p[3],))
        frames2.paste(f, (0, i * 16))
    reg("block/motor_flame", frames2, {"animation": {"frametime": 2, "interpolate": True}})
