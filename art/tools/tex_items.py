"""Item sprites (16x16), modelled as small 3D objects and shaded by iso.py (see its docstring for why)."""
import math
import random

from iso import (Scene, box, cyl, cone, sphere, plane, union, inter, diff, rot, move, render)
from px import R, put

T = {}


def reg(name, img, mcmeta=None):
    T[name] = (img, mcmeta)


BRASS = R.brass[1:8]
TUN = R.tun
DUR = R.dur
WOLF = R.wolf
CIRC = R.circ
GLASS = [(0x1d, 0x3a, 0x44, 255), (0x2a, 0x55, 0x60, 255), (0x3c, 0x76, 0x80, 255), (0x58, 0x9c, 0xa3, 255),
         (0x8c, 0xc8, 0xc6, 255), (0xd2, 0xee, 0xe6, 255)]
LAMP = R.red[2:] + [(0xf0, 0x9a, 0x7a, 255)]
HEAT = R.glow[1:6]


def ingot_shape(length=.6, width=.48, height=.3, taper=.1, at=(0, 0, 0)):
    b = move(box((0, 0, 0), (length, height, width), r=.03), at)
    cut = inter(b,
                move(plane((1, .5, 0), length + height * .5 - taper), at),
                move(plane((-1, .5, 0), length + height * .5 - taper), at),
                move(plane((0, .6, 1), width + height * .6 - taper), at),
                move(plane((0, .6, -1), width + height * .6 - taper), at))
    return cut


CAM = dict(yaw=45, pitch=35)


def ingot(ramp, bias=0.0, stamp=False):
    s = Scene().add(ingot_shape(), "m")
    if stamp:
        # a shallow stamped bar on the top face
        s.add(move(box((0, 0, 0), (.26, .03, .08)), (0, .29, 0)), "s")
    return render(s, {"m": (ramp, bias), "s": (ramp, bias - .2)}, span=1.55, spec_k=.4, **CAM)


def nugget(ramp, bias=0.0):
    s = Scene()
    s.add(ingot_shape(.26, .22, .16, taper=.06, at=(-.18, -.05, .12)), "m")
    s.add(rot(ingot_shape(.2, .17, .13, taper=.05, at=(0, 0, 0)), 1, 30, ), "m") if False else None
    s.add(move(rot(ingot_shape(.2, .17, .13, taper=.05), 1, 35), (.26, -.08, -.2)), "m")
    return render(s, {"m": (ramp, bias)}, span=1.2, spec_k=.4, **CAM)


def sheet(ramp):
    s = Scene()
    s.add(box((0, 0, 0), (.62, .06, .5), r=.02), "m")
    # one corner curled up, like a freshly pressed plate
    s.add(move(rot(box((0, 0, 0), (.62, .06, .1), r=.02), 0, -40), (0, .1, -.55)), "m")
    return render(s, {"m": ramp}, span=1.6, spec_k=.4, yaw=40, pitch=32)


def rock(seed, count=8, spread=.36, radius=(.2, .3)):
    r = random.Random(seed)
    s = Scene()
    parts = [sphere((0, 0, 0), .42)]
    for _ in range(count):
        a, b = r.uniform(0, 6.28), r.uniform(-.5, .8)
        c = (math.cos(a) * spread, b * spread * .7, math.sin(a) * spread)
        parts.append(sphere(c, r.uniform(*radius)))
    lumpy = union(*parts)
    # facets: chip flat cuts so it reads as a mineral lump, not a ball
    cuts = [plane((r.uniform(-1, 1), r.uniform(-.2, 1), r.uniform(-1, 1)), r.uniform(.33, .45)) for _ in range(7)]
    s.add(inter(lumpy, *cuts), "m")
    return s


def raw_wolframite():
    img = render(rock(7), {"m": (WOLF, .06)}, span=1.45, spec_k=.6, **CAM)
    # steel-grey crystal glints on lit pixels, as on Create's raw ores
    for (x, y) in ((6, 5), (9, 4), (5, 8), (10, 8), (8, 11)):
        c = img.getpixel((x, y))
        if c[3] and sum(c[:3]) > 3 * 0x60:
            put(img, x, y, WOLF[7])
    return img


def crushed_wolframite():
    s = Scene()
    r = random.Random(3)
    for (x, y, z, rad) in ((-.3, 0, .2, .26), (.25, -.02, -.22, .28), (.3, 0, .32, .2), (-.25, -.04, -.3, .2)):
        chunk = inter(sphere((x, y, z), rad),
                      *[plane((r.uniform(-1, 1), r.uniform(0, 1), r.uniform(-1, 1)), 0) for _ in range(0)],
                      move(plane((r.uniform(-.6, .6), 1, r.uniform(-.6, .6)), rad * .45), (x, y, z)),
                      move(plane((1, r.uniform(-.3, .3), r.uniform(-.5, .5)), rad * .7), (x, y, z)),
                      move(plane((-.4, r.uniform(-.3, .3), 1), rad * .7), (x, y, z)))
        s.add(chunk, "m")
    return render(s, {"m": (WOLF, .1)}, span=1.55, spec_k=.6, **CAM)


def nitre():
    s = Scene()
    for (x, z, h, rad, tilt, lean) in ((0, 0, .7, .17, 0, 0), (-.28, .14, .48, .14, -22, 8), (.28, .06, .52, .14, 20, -6),
                                      (.06, .32, .36, .12, 10, 18), (-.08, -.28, .4, .12, -12, -16)):
        hexp = inter(*[plane((math.cos(a), 0, math.sin(a)), rad) for a in [i * math.pi / 3 for i in range(6)]],
                     plane((0, -1, 0), 0))
        tip = inter(*[plane((math.cos(a), .9, math.sin(a)), rad * .5 + h * .62) for a in [i * math.pi / 3 + .5 for i in range(6)]])
        prism = inter(hexp, tip, plane((0, 1, 0), h))
        s.add(move(rot(rot(prism, 2, tilt), 0, lean), (x, -.35, z)), "m")
    return render(s, {"m": (R.nit, .05)}, span=1.5, spec_k=.4, yaw=45, pitch=25)


def nozzle_blank():
    s = Scene()
    s.add(cyl((0, 0, 0), .5, .36, r=.05), "m")
    s.add(diff(cyl((0, .36, 0), .22, .03), cyl((0, .36, 0), .1, .06)), "d")
    return render(s, {"m": (TUN, .08), "d": (TUN, -.1)}, span=1.5, spec_k=.4, **CAM)


def nozzle():
    s = Scene()
    bell = diff(cone((0, -.12, 0), .6, .24, .4), cone((0, -.14, 0), .52, .17, .41))
    s.add(bell, "m")
    s.add(cyl((0, .4, 0), .28, .14, r=.03), "m")
    s.add(cyl((0, .58, 0), .2, .06), "b")
    s.add(diff(cyl((0, -.5, 0), .62, .035), cyl((0, -.5, 0), .54, .06)), "h")
    return render(s, {"m": (TUN, .08), "b": BRASS, "h": (HEAT, .05)}, span=1.6, spec_k=.4, yaw=45, pitch=22)


def circuit(incomplete=False):
    s = Scene()
    s.add(box((0, 0, 0), (.78, .05, .58), r=.02), "c")
    s.add(box((-.15, .12, .05), (.24, .08, .2), r=.02), "k")            # main chip
    s.add(box((.45, .1, -.25), (.12, .06, .12), r=.02), "k")
    s.add(cyl((.4, .13, .3), .15, .07), "b")                            # brass trim pot
    if not incomplete:
        s.add(box((-.55, .09, -.3), (.1, .05, .1)), "b")
        s.add(cyl((.4, .22, .3), .07, .05), "r")
        for i in range(4):
            s.add(box((-.38 + i * .15, .07, -.42), (.04, .03, .07)), "b")
    return render(s, {"c": CIRC, "k": (TUN, .05), "b": BRASS, "r": LAMP}, span=1.75, spec_k=.4, yaw=45, pitch=45)


def designator():
    s = Scene()
    s.add(box((0, 0, 0), (.32, .24, .22), r=.05), "t")                      # body
    s.add(move(cyl((0, 0, 0), .17, .42, axis=0, r=.03), (.55, .08, 0)), "d")  # barrel
    s.add(move(cyl((0, 0, 0), .2, .05, axis=0), (.98, .08, 0)), "b")        # lens ring
    s.add(move(cyl((0, 0, 0), .13, .02, axis=0), (1.03, .08, 0)), "g")
    s.add(move(box((0, 0, 0), (.1, .26, .09), r=.03), (-.12, -.42, 0)), "t")  # grip
    s.add(box((.05, .3, 0), (.2, .06, .07), r=.02), "d")                    # sight rail
    s.add(move(sphere((0, 0, 0), .06), (-.22, .1, .23)), "r")               # status lamp
    return render(rot(s, 1, 0) if False else s, {"t": (TUN, .08), "d": DUR, "b": BRASS, "g": GLASS, "r": LAMP},
                  span=2.0, yaw=-35, pitch=25, centre=(.38, -.08, 0), spec_k=.4)


def build():
    reg("item/raw_wolframite", raw_wolframite())
    reg("item/crushed_raw_wolframite", crushed_wolframite())
    reg("item/tungsten_ingot", ingot(TUN, .1, stamp=True))
    reg("item/tungsten_nugget", nugget(TUN, .1))
    reg("item/duralumin_ingot", ingot(DUR))
    reg("item/duralumin_nugget", nugget(DUR))
    reg("item/duralumin_sheet", sheet(DUR))
    reg("item/nitre", nitre())
    reg("item/rocket_nozzle_blank", nozzle_blank())
    reg("item/rocket_nozzle", nozzle())
    reg("item/guidance_circuit", circuit())
    reg("item/incomplete_guidance_circuit", circuit(True))
    reg("item/target_designator", designator())
