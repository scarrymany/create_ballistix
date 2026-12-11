"""Rocket segment textures. Hull faces use columns 2..13 (the hull is a 12 px column)."""
from px import *

T = {}


def reg(name, img, mcmeta=None):
    T[name] = (img, mcmeta)


CYL = [6, 6, 6, 5, 5, 5, 5, 5, 4, 4, 3, 2]  # cylinder shading for columns 2..13 (light from the left)


def hull(ramp=None, shading=CYL, seams=(0,), rivets=True):
    ramp = ramp or R.dur
    img = new()
    for x in range(16):
        i = shading[min(11, max(0, x - 2))]
        vline(img, x, 0, 15, ramp[i])
    for y in seams:
        hline(img, 0, 15, y, ramp[2])
        hline(img, 0, 15, (y + 1) % 16, ramp[7])
        if rivets:
            for x in range(3, 13, 3):
                put(img, x, (y + 2) % 16, ramp[8])
                put(img, x + 1, (y + 3) % 16, ramp[3])
    hline(img, 0, 15, 15, ramp[1])
    return img


def band(img, y0, y1, ramp, shading=CYL):
    for x in range(16):
        i = min(len(ramp) - 1, max(0, shading[min(11, max(0, x - 2))] - 1))
        vline(img, x, y0, y1, ramp[i])
    hline(img, 0, 15, y0, ramp[min(len(ramp) - 1, 5)])
    hline(img, 0, 15, y1, ramp[1])


def end_cap(ring_ramp=None, center=None):
    """Top/bottom face: 12 px disc (cols/rows 2..13) with a darker docking ring."""
    d = ring_ramp or R.dur
    img = new()
    rect(img, 2, 2, 13, 13, d[4])
    frame(img, 2, 2, 13, 13, d[6], d[2])
    frame(img, 4, 4, 11, 11, d[2], d[6])
    rect(img, 5, 5, 10, 10, center or d[3])
    for (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12)):
        put(img, x, y, d[-1])
    return img


def nose_cone():
    d, r = R.dur, R.red
    img = hull(seams=())
    # red tip in the upper rows (element y 11..16 maps to v 0..5)
    for y in range(0, 6):
        for x in range(16):
            i = CYL[min(11, max(0, x - 2))]
            put(img, x, y, r[min(6, i)])
    hline(img, 0, 15, 6, r[1])
    hline(img, 0, 15, 7, d[7])
    # stencil stripe
    for x in range(4, 12, 2):
        put(img, x, 11, r[4])
    return img


def guidance():
    d, c = R.dur, R.circ
    img = hull()
    band(img, 5, 10, R.tun)
    for x in range(4, 12, 3):  # sensor windows
        rect(img, x, 6, x + 1, 8, c[1])
        put(img, x, 6, c[5])
    put(img, 12, 9, R.glow[5])
    put(img, 3, 9, c[6])
    return img


def warhead(kind):
    d, r, t = R.dur, R.red, R.tun
    if kind == "bunker_buster":
        img = hull(R.tun)
        hazard(img, 2, 4, 13, 7, 0)
        hline(img, 2, 13, 3, t[1])
        hline(img, 2, 13, 8, t[1])
        band(img, 11, 12, R.tun)
        return img
    img = hull()
    col = {"he": r, "incendiary": R.glow, "cluster": R.circ, "mining_charge": R.hy}[kind]
    band(img, 4, 9, col)
    if kind == "he":  # white stencil bar code
        for x in (4, 5, 7, 9, 10, 12):
            vline(img, x, 6, 7, R.nit[6])
    elif kind == "incendiary":
        for x, h in ((4, 2), (6, 3), (8, 2), (10, 3), (12, 2)):
            vline(img, x, 8 - h, 7, R.glow[5])
            put(img, x, 8 - h, R.glow[6])
    elif kind == "cluster":
        for x in range(4, 13, 2):
            put(img, x, 6, R.nit[6])
            put(img, x - 1, 7, R.nit[5])
    elif kind == "mining_charge":
        for x in range(3, 13, 3):  # pick marks
            put(img, x, 6, R.tun[1])
            put(img, x + 1, 7, R.tun[1])
            put(img, x + 2, 6, R.tun[1])
    band(img, 12, 12, r if kind != "mining_charge" else R.hy)
    return img


def fuel_tank():
    d, f = R.dur, R.fuel
    img = hull(seams=(0, 8))
    # sight gauge
    rect(img, 6, 3, 9, 13, R.tun[1])
    rect(img, 7, 4, 8, 12, f[2])
    for y in range(7, 13):
        put(img, 7, y, f[4])
        put(img, 8, y, f[3])
    put(img, 7, 7, f[6])
    for y in (5, 9, 11):
        put(img, 10, y, d[2])
    return img


def engine_housing():
    t, d = R.tun, R.dur
    img = hull(R.tun, seams=(0,))
    # turbopump pipes and a duralumin thrust ring
    band(img, 0, 2, d)
    for x in (4, 10):
        rect(img, x, 4, x + 1, 13, d[3])
        vline(img, x, 4, 13, d[6])
        put(img, x, 8, d[8])
    rect(img, 6, 6, 9, 10, t[2])
    frame(img, 6, 6, 9, 10, t[5], t[1])
    put(img, 7, 8, R.glow[3])
    return img


def nozzle_bell():
    t = R.tun
    img = new()
    for x in range(16):
        vline(img, x, 0, 15, t[[7, 7, 6, 6, 5, 5, 5, 4, 4, 3, 3, 2, 2, 1, 1, 1][x]])
    for y in range(0, 16, 3):
        hline(img, 0, 15, y, t[3])
    hline(img, 0, 15, 15, R.glow[2])  # heat-tinted rim
    hline(img, 0, 15, 14, R.glow[1])
    return img


def nozzle_inside():
    img = new(fill=R.tun[0])
    frame(img, 3, 3, 12, 12, R.tun[2], R.tun[1])
    rect(img, 6, 6, 9, 9, R.glow[1])
    return img


def motor_side(fill):
    d, r = R.dur, R.red
    img = hull(seams=(0,))
    band(img, 6, 8, r)
    if fill == "empty":
        for x in range(3, 13, 2):
            put(img, x, 12, d[2])
    elif fill == "uncured":
        rect(img, 3, 12, 12, 13, R.prop[3])
        hline(img, 3, 12, 12, R.prop[5])
    else:
        rect(img, 3, 12, 12, 13, R.circ[3])
        hline(img, 3, 12, 12, R.circ[5])
    return img


def motor_top(fill):
    d, p = R.dur, R.prop
    img = end_cap()
    if fill == "empty":
        rect(img, 5, 5, 10, 10, R.tun[0])
        frame(img, 5, 5, 10, 10, R.tun[1], R.tun[3])
    elif fill == "uncured":
        rect(img, 5, 5, 10, 10, p[3])
        clusters(img, 5, 5, 10, 10, [p[5], p[2]], 3, 9, (2, 3))
        put(img, 6, 6, p[6])
    else:
        rect(img, 5, 5, 10, 10, d[5])
        frame(img, 5, 5, 10, 10, d[7], d[3])
        put(img, 7, 7, d[8])
        put(img, 8, 8, d[2])
    return img


def fin():
    d, r = R.dur, R.red
    img = new()
    for y in range(16):
        for x in range(16):
            put(img, x, y, d[5] if (x + y) % 7 else d[4])
    frame(img, 0, 0, 15, 15, d[7], d[2])
    rect(img, 0, 0, 15, 4, r[4])  # red leading tip (top of the fin)
    hline(img, 0, 15, 0, r[6])
    hline(img, 0, 15, 4, r[2])
    return img


def separator():
    d = R.dur
    img = hull(seams=(0, 10))
    hazard(img, 0, 6, 15, 8, 1)
    hline(img, 0, 15, 5, R.tun[1])
    hline(img, 0, 15, 9, R.tun[1])
    for x in range(2, 15, 4):  # explosive bolts
        put(img, x, 7, R.red[5])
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
    d = R.dur
    reg("block/rocket_hull", hull())
    reg("block/rocket_hull_end", end_cap())
    reg("block/nose_cone", nose_cone())
    reg("block/nose_cone_tip", end_cap(R.red))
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
