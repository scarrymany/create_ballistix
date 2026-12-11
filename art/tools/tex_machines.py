"""Processing machine textures: propellant caster, curing chamber, nozzle lathe."""
from px import *
from tex_materials import casing_tile

T = {}


def reg(name, img, mcmeta=None):
    T[name] = (img, mcmeta)


def dur_casing():
    return casing_tile(R.dur, 4, 6, 1)(NO_CT)


def tun_casing():
    return casing_tile(R.tun, 3, 5, 2)(NO_CT)


def round_hole(img, cx, cy, r, rim, inner):
    for y in range(16):
        for x in range(16):
            d = ((x - cx + .5) ** 2 + (y - cy + .5) ** 2) ** .5
            if d <= r - 1:
                put(img, x, y, inner)
            elif d <= r:
                put(img, x, y, rim)


def window(img, x0, y0, x1, y1, inside, frame_ramp=None):
    f = frame_ramp or R.tun
    rect(img, x0, y0, x1, y1, inside)
    frame(img, x0 - 1, y0 - 1, x1 + 1, y1 + 1, f[1], f[6])


def caster():
    d, t, p = R.dur, R.tun, R.prop
    side = dur_casing()
    window(side, 5, 4, 10, 9, t[0])
    rect(side, 5, 7, 10, 9, p[4])          # slurry level
    hline(side, 5, 10, 7, p[6])
    for x in (3, 12):
        rect(side, x, 11, x, 13, d[2])
    reg("block/propellant_caster_side", side)
    axis = dur_casing()
    round_hole(axis, 8, 8, 4, d[1], t[0])
    reg("block/propellant_caster_axis", axis)
    top = dur_casing()
    round_hole(top, 8, 8, 4, d[7], t[1])
    round_hole(top, 8, 8, 2, t[2], t[0])
    for (x, y) in ((4, 4), (11, 4), (4, 11), (11, 11)):
        put(top, x, y, d[8])
    reg("block/propellant_caster_top", top)
    bottom = tun_casing()
    round_hole(bottom, 8, 8, 4, t[1], t[0])
    reg("block/propellant_caster_bottom", bottom)
    noz = new(fill=t[4])
    for x in range(16):
        vline(noz, x, 0, 15, t[[6, 6, 5, 5, 5, 4, 4, 4, 4, 4, 3, 3, 3, 2, 2, 1][x]])
    hline(noz, 0, 15, 0, d[6])
    hline(noz, 0, 15, 1, d[4])
    hline(noz, 0, 15, 15, p[3])
    reg("block/propellant_caster_nozzle", noz)


def curing():
    t, g = R.tun, R.glow
    reg("block/curing_chamber_side", tun_casing())
    for lit in (False, True):
        frames = 4 if lit else 1
        strip = new(16, 16 * frames)
        for i in range(frames):
            f = tun_casing()
            window(f, 4, 3, 11, 12, t[0])
            for y in (5, 8, 11):  # heating coils
                hline(f, 4, 11, y, g[2] if lit else t[2])
                if lit:
                    for x in range(4, 12):
                        if (x + i + y) % 3 == 0:
                            put(f, x, y, g[4 + (i % 2)])
            if lit:
                for y in (4, 6, 7, 9, 10, 12):
                    for x in range(4, 12):
                        if (x * 3 + y + i) % 5 == 0:
                            put(f, x, y, g[1])
            strip.paste(f, (0, 16 * i))
        meta = {"animation": {"frametime": 4, "interpolate": True}} if lit else None
        reg("block/curing_chamber_front" + ("_lit" if lit else ""), strip, meta)
    up = tun_casing()
    round_hole(up, 8, 7, 4, t[6], t[1])   # pressure gauge
    put(up, 8, 5, R.red[5])
    put(up, 7, 6, R.red[4])
    hline(up, 4, 11, 13, t[1])
    reg("block/curing_chamber_front_upper", up)
    top = tun_casing()
    for y in range(4, 12, 2):
        hline(top, 4, 11, y, t[0])
        hline(top, 4, 11, y + 1, t[5])
    reg("block/curing_chamber_top", top)


def lathe():
    t, d, b = R.tun, R.dur, R.brass
    side = casing_tile(t, 3, 5, 4, horizontal=True)(NO_CT)
    reg("block/nozzle_lathe_base", side)
    top = new(fill=t[3])
    for y in (3, 7, 11):  # T-slots of the bed
        hline(top, 1, 14, y, t[0])
        hline(top, 1, 14, y + 1, t[5])
    frame(top, 0, 0, 15, 15, t[6], t[1])
    reg("block/nozzle_lathe_bed", top)
    head = casing_tile(d, 4, 6, 3)(NO_CT)
    round_hole(head, 5, 6, 2, d[1], b[4])  # dials
    round_hole(head, 11, 6, 2, d[1], R.red[4])
    rect(head, 4, 10, 11, 12, t[1])
    hline(head, 4, 11, 10, t[3])
    reg("block/nozzle_lathe_head", head)
    sp = new(fill=t[5])
    for x in range(16):
        vline(sp, x, 0, 15, t[[7, 6, 6, 5, 5, 5, 4, 4, 4, 3, 3, 3, 2, 2, 1, 1][x]])
    for y in (2, 7, 12):
        hline(sp, 0, 15, y, d[6])
        hline(sp, 0, 15, y + 1, d[3])
    reg("block/nozzle_lathe_spindle", sp)
    chuck = new(fill=d[4])
    round_hole(chuck, 8, 8, 6, d[6], d[3])
    for (x, y) in ((7, 3), (3, 7), (11, 7), (7, 11)):
        rect(chuck, x, y, x + 1, y + 1, t[2])
    rect(chuck, 7, 7, 8, 8, t[0])
    reg("block/nozzle_lathe_chuck", chuck)


def build():
    caster()
    curing()
    lathe()
