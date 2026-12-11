"""Item sprites (16x16)."""
from PIL import ImageDraw

from px import *

T = {}


def reg(name, img, mcmeta=None):
    T[name] = (img, mcmeta)


def poly(img, pts, c):
    ImageDraw.Draw(img).polygon(pts, fill=c)


def finish(img, ramp, dark_i=0, lit_i=None):
    return outline(img, ramp[dark_i], ramp[lit_i] if lit_i is not None else ramp[dark_i + 1])


def ingot(ramp, top=7, front=5, end=3, hi=None):
    """Slanted bar in 3/4 view, ~11x7 px footprint, three visible faces."""
    img = new()
    poly(img, [(2, 8), (9, 4), (13, 6), (6, 10)], ramp[top])       # top
    poly(img, [(6, 10), (13, 6), (13, 8), (6, 12)], ramp[front])   # long side
    poly(img, [(2, 8), (6, 10), (6, 12), (2, 10)], ramp[end])      # end
    # bevel lines
    for x in range(3, 9):
        put(img, x, 8 - (x - 2) // 2, ramp[min(len(ramp) - 1, top + 1)])
    for x in range(7, 13):
        put(img, x, 10 - (x - 6) // 2 + 1, ramp[front - 1])
    put(img, 9, 5, hi or ramp[-1])
    put(img, 10, 5, hi or ramp[-1])
    return finish(img, ramp)


def nugget(ramp):
    img = new()
    for (x, y, s) in ((4, 7, 3), (8, 5, 2), (8, 9, 3)):
        rect(img, x, y, x + s - 1, y + s - 2, ramp[5])
        hline(img, x, x + s - 1, y, ramp[7])
        hline(img, x, x + s - 1, y + s - 1, ramp[3])
        put(img, x, y, ramp[8 if len(ramp) > 8 else -1])
    return finish(img, ramp)


def sheet(ramp):
    img = new()
    poly(img, [(1, 9), (8, 4), (15, 8), (8, 13)], ramp[6])
    poly(img, [(8, 13), (15, 8), (15, 9), (8, 14)], ramp[3])
    poly(img, [(1, 9), (8, 13), (8, 14), (1, 10)], ramp[4])
    for i in range(6):  # pressed edge highlight and a dent line like Create's sheets
        put(img, 2 + i, 9 - (i + 1) * 5 // 7, ramp[8 if len(ramp) > 8 else -1])
    for i in range(4):
        put(img, 6 + i, 10 - i // 2, ramp[5])
    return finish(img, ramp)


def raw_wolframite():
    w = R.wolf
    img = new()
    rect(img, 4, 5, 11, 11, w[3])
    rect(img, 3, 7, 12, 10, w[3])
    rect(img, 6, 3, 10, 5, w[4])
    rect(img, 5, 4, 7, 6, w[5])
    rect(img, 9, 11, 11, 12, w[2])
    rect(img, 4, 10, 8, 12, w[2])
    clusters(img, 4, 5, 11, 10, [w[4], w[2]], 4, 13, (2, 3), mask=lambda x, y: get(img, x, y)[3] > 0)
    for (x, y) in ((6, 4), (9, 7), (5, 8)):
        put(img, x, y, w[7])
        put(img, x + 1, y, w[6])
    return finish(img, w, 0, 1)


def crushed(ramp, rock=None):
    """Pile of pebbles, each with its own highlight (Create's crushed ore construction)."""
    rock = rock or R.tun
    img = new()
    pebbles = [(3, 9, 4, 3), (7, 10, 5, 3), (5, 6, 4, 3), (9, 6, 3, 3), (11, 9, 3, 3)]
    for i, (x, y, w, h) in enumerate(pebbles):
        rect(img, x, y, x + w - 1, y + h - 1, rock[3] if i % 2 else rock[4])
        hline(img, x, x + w - 1, y, rock[5])
        hline(img, x, x + w - 1, y + h - 1, rock[2])
        put(img, x + 1, y + 1, ramp[-2])
        put(img, x + 2, y + 1, ramp[-1] if i % 2 == 0 else ramp[-3])
        put(img, x, y, rock[6])
    return finish(img, rock, 0, 1)


def nitre():
    n = R.nit
    img = new()
    # pile of crystals
    rect(img, 3, 10, 12, 12, n[3])
    rect(img, 4, 9, 11, 9, n[4])
    for (x, y, h) in ((5, 5, 5), (8, 3, 7), (10, 6, 4), (3, 7, 3)):
        rect(img, x, y, x + 1, y + h - 1, n[5])
        vline(img, x, y, y + h - 1, n[6])
        put(img, x, y, n[7])
        vline(img, x + 1, y + 1, y + h - 1, n[3])
    hline(img, 3, 12, 12, n[1])
    return finish(img, n, 0, 1)


def nozzle_blank():
    t = R.tun
    img = new()
    # rough cylindrical billet in 3/4 view
    rect(img, 4, 4, 11, 12, t[5])
    vline(img, 4, 4, 12, t[6])
    vline(img, 5, 4, 12, t[7])
    vline(img, 10, 4, 12, t[3])
    vline(img, 11, 4, 12, t[2])
    rect(img, 4, 2, 11, 4, t[6])
    hline(img, 5, 10, 2, t[7])
    rect(img, 6, 3, 9, 3, t[3])
    hline(img, 4, 11, 12, t[2])
    clusters(img, 6, 6, 9, 11, [t[4], t[6]], 3, 5, (2, 3))
    return finish(img, t, 0, 1)


def nozzle():
    t, d = R.tun, R.dur
    img = new()
    # bell nozzle, throat on top
    rows = [(6, 9), (6, 9), (5, 10), (5, 10), (5, 10), (4, 11), (4, 11), (3, 12), (3, 12), (2, 13), (2, 13)]
    for i, (a, b) in enumerate(rows):
        y = 3 + i
        hline(img, a, b, y, t[5])
        put(img, a, y, t[7])
        put(img, a + 1, y, t[6])
        put(img, b, y, t[2])
        put(img, b - 1, y, t[3])
    hline(img, 5, 10, 2, d[6])  # duralumin mounting ring
    hline(img, 5, 10, 3, d[4])
    hline(img, 3, 12, 13, t[1])
    hline(img, 4, 11, 13, R.glow[2])  # heat-tinted lip
    return finish(img, t, 0, 1)


def circuit(incomplete=False):
    c, b = R.circ, R.brass
    img = new()
    poly(img, [(1, 9), (8, 5), (15, 9), (8, 13)], c[3])
    poly(img, [(8, 13), (15, 9), (15, 10), (8, 14)], c[1])
    poly(img, [(1, 9), (8, 13), (8, 14), (1, 10)], c[2])
    for i in range(5):  # brass traces
        put(img, 4 + i, 9 - i // 2, b[5])
        put(img, 7 + i, 11 - i // 2, b[5])
    if not incomplete:
        rect(img, 7, 7, 9, 9, R.tun[2])  # chip
        put(img, 7, 7, R.tun[5])
        rect(img, 11, 6, 12, 8, R.red[4])  # tube glow
        put(img, 11, 5, R.red[6])
        put(img, 12, 6, R.red[2])
        put(img, 4, 8, R.glow[5])
    return finish(img, c, 0, 1)


def designator():
    t, d, r = R.tun, R.dur, R.red
    img = new()
    # rangefinder body (side view, eyepiece left, twin objectives right)
    rect(img, 3, 6, 12, 10, t[3])
    hline(img, 3, 12, 6, t[5])
    hline(img, 3, 12, 10, t[1])
    rect(img, 1, 7, 3, 9, t[2])        # eyepiece
    put(img, 1, 7, t[4])
    rect(img, 12, 5, 14, 11, d[4])     # lens housing
    vline(img, 12, 5, 11, d[6])
    vline(img, 14, 5, 11, d[2])
    put(img, 13, 7, r[5])              # red laser lens
    put(img, 13, 8, r[3])
    put(img, 13, 10, R.glow[4])
    rect(img, 6, 4, 9, 5, d[5])        # top sight
    hline(img, 6, 9, 4, d[7])
    rect(img, 7, 11, 8, 13, t[2])      # grip
    put(img, 9, 8, R.glow[5])          # status led
    return finish(img, t, 0, 1)


def build():
    reg("item/raw_wolframite", raw_wolframite())
    reg("item/crushed_raw_wolframite", crushed(R.wolf[5:]+[R.wolf[7]], R.wolf))
    reg("item/tungsten_ingot", ingot(R.tun, 7, 5, 3))
    reg("item/tungsten_nugget", nugget(R.tun))
    reg("item/duralumin_ingot", ingot(R.dur, 7, 5, 3))
    reg("item/duralumin_nugget", nugget(R.dur))
    reg("item/duralumin_sheet", sheet(R.dur))
    reg("item/nitre", nitre())
    reg("item/rocket_nozzle_blank", nozzle_blank())
    reg("item/rocket_nozzle", nozzle())
    reg("item/guidance_circuit", circuit())
    reg("item/incomplete_guidance_circuit", circuit(True))
    reg("item/target_designator", designator())
