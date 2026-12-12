"""Painted drone, landing cradle, canopy and handheld display."""
from px import R, new, put, bevel, frame, hline, vline, rect
from workshop import D, T as STEEL, E, C, B, L, boss, stamp, turned
from tex_items import sprite

T = {}


def reg(name, im):
    T["block/" + name] = (im, None)


def drone():
    im = turned(D)
    bevel(im, 5, 4, 10, 11, D, 5)
    stamp(im, 6, 5, ("6775", "5664", "2112", "4331", "5443", "6443"), D)
    hline(im, 5, 10, 11, E[4])
    reg("drone_body", im)
    im = turned(STEEL)
    stamp(im, 2, 2, ("654", "321"), D)
    hline(im, 1, 14, 10, D[2])
    hline(im, 1, 14, 11, D[1])
    reg("drone_arm", im)
    im = new(fill=L[0])
    stamp(im, 6, 6, ("1320", "2651", "1431", "0110"), L)
    reg("drone_lens", im)
    im = new(fill=E[2])
    stamp(im, 3, 6, ("463222364", "565434565", "344223443"), E)
    for x in (4, 10):
        vline(im, x, 6, 8, D[7])
    stamp(im, 7, 3, ("75", "41"), D)
    reg("drone_rotor", im)


def dock():
    im = turned(D)
    for x in (0,1,2,13,14,15):
        vline(im, x, 2, 13, D[[3,6,2,4,5,2][x if x < 3 else x-10]])
        hline(im, x, x, 5, C[4])
    hline(im, 3, 12, 2, C[5])
    hline(im, 3, 12, 3, C[1])
    hline(im, 6, 9, 2, E[4])
    hline(im, 0, 15, 15, STEEL[1])
    reg("drone_dock_frame", im)
    im = new(fill=STEEL[3])
    frame(im, 0, 0, 15, 15, D[5], D[1])
    frame(im, 1, 1, 14, 14, D[3], D[4])
    for x in (5,9):
        vline(im, x, 3, 12, D[5])
        vline(im, x+1, 3, 12, D[3])
    for y in (0,13):
        for x in (0,13):
            bevel(im, x, y, x+2, y+2, E, 4)
    for x in (1,14):
        for y in (6,9):put(im, x, y, B[6])
    reg("drone_dock_rim", im)
    im = new(fill=STEEL[2])
    bevel(im, 2, 2, 13, 13, STEEL, 4)
    for x in (4,7,10):
        rect(im, x, 3, x+1, 12, R.wood[4])
        vline(im, x, 4, 11, R.wood[6])
    reg("drone_dock_floor", im)


def canopy():
    im = new(32, 32)
    for x in range(32):
        for y in range(32):
            u, v = sorted((abs(x-15.5), abs(y-15.5)))
            rib = (v-u < 1 or u < 1)
            highlight = (x+y < 31)
            shade = int(2*u / (v+.01)) + int(highlight)
            if 2*u <= v and v > 3:
                col = D[4+shade]
            else:
                col = E[3+shade]
            if rib:col = E[2]
            if v > 14:col = E[3+int(highlight)] if not rib else E[1]
            put(im, x, y, col)
    bevel(im, 14, 14, 17, 17, E, 4)
    reg("parachute", im)


def build():
    drone()
    dock()
    canopy()
    T["item/drone_tablet"] = (sprite(R.tun, 1, 1, """
        ...........v..
        ..........xw..
        ..........w...
        .......3452...
        ....34567y52..
        ..45764ijkv31.
        .56ijjkkmliv21
        45ilklmlkkiv10
        28ikmkjjjiv10.
        136ijjiiw5u0..
        .0356wx5c10...
        ..032trs10....
        ...00110......
        .....0........
    """), None)
