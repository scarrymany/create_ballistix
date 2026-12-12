"""Small shared pixel clusters for the metalwork. Coordinates include both end pixels."""
from px import R, bevel, frame, hline, new, put, rect, vline
from palettes import BRASS, COPPER

D, T, E, W = R.dur, R.tun, R.red, R.wood
B = [rgb + (255,) for rgb in BRASS]
C = [rgb + (255,) for rgb in COPPER]
G = R.circ
# Frosted glass. Only the specular mark is white.
L = [(20, 36, 44, 255), (28, 57, 67, 255), (42, 85, 94, 255), (55, 122, 130, 255),
     (89, 173, 171, 255), (157, 222, 206, 255), (233, 255, 230, 255)]


def stamp(im, x, y, pattern, ramp):
    for j, row in enumerate(pattern):
        for i, a in enumerate(row):
            if a != ".":
                im.putpixel((x + i, y + j), ramp[int(a)])


def boss(im, x, y, r=D):
    stamp(im, x, y, ("74", "31"), r)


def gauge(im, x, y, hot=False):
    stamp(im, x, y, (".1233.", "178862", "188762", "177662", "256542", ".3343."), D)
    put(im, x + 2, y + 3, T[1])
    put(im, x + 3, y + 3, E[3])
    put(im, x + (4 if hot else 1), y + 2, E[5])


def turned(ramp, light=6):
    im = new()
    for x, n in enumerate((2, 3, 4, 4, 3, 4, 6, 5, 4, 3, 2, 2, 3, 4, 3, 2)):
        vline(im, x, 0, 15, ramp[min(light, n)])
    return im


def metal_trim():
    im = turned(D)
    for y, i in [(0, 3), (1, 6), (2, 4), (3, 1), (12, 1), (13, 4), (14, 3), (15, 0)]:
        hline(im, 0, 15, y, D[i])
    for x in (0, 15):
        vline(im, x, 0, 15, D[2])
    hline(im, 2, 6, 1, D[7])
    hline(im, 8, 11, 14, D[4])
    return im


def enamel():
    im = new(fill=E[4])
    for y, i in [(0, 3), (1, 6), (2, 5), (6, 5), (11, 3), (13, 3), (14, 2), (15, 1)]:
        hline(im, 0, 15, y, E[i])
    for x in range(16):
        y = 11 - x // 2
        vline(im, x, y - 2, y, E[5])
        put(im, x, y + 2, E[3])
    frame(im, 0, 0, 15, 15, E[3], E[1])
    return im
