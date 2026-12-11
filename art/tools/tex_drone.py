"""Recon drone textures (body, arms, camera lens, prop disc), the Drone Tablet item sprite, the Drone Dock and the
cargo parachute."""
import math

from iso import Scene, box, cyl, move, render
from px import *

T = {}


def reg(name, img, mcmeta=None):
    T[name] = (img, mcmeta)


CARBON = R.tun[1:6]
ORANGE = R.red[2:6]
GLASS = [(0x14, 0x22, 0x2a, 255), (0x22, 0x3c, 0x4a, 255), (0x3c, 0x66, 0x7a, 255), (0x8c, 0xc8, 0xd8, 255)]
SCREEN = [(0x0b, 0x16, 0x10, 255), (0x1a, 0x3a, 0x26, 255), (0x4e, 0x9a, 0x5c, 255), (0xb8, 0xf5, 0xc0, 255)]


def body():
    """Carbon-fibre plate: a fine diagonal weave with an orange stripe along the top edge."""
    img = new()
    for y in range(16):
        for x in range(16):
            weave = ((x + y) // 2 + (x - y) // 2) % 2
            put(img, x, y, CARBON[1 + weave])
    hline(img, 0, 15, 0, CARBON[3])
    hline(img, 0, 15, 15, CARBON[0])
    hline(img, 0, 15, 2, ORANGE[1])
    hline(img, 0, 15, 3, ORANGE[0])
    for x in (2, 13):
        rivet(img, x, 7, R.tun)
    return img


def arm():
    img = new()
    rect(img, 0, 0, 15, 15, CARBON[2])
    for y in range(0, 16, 4):
        hline(img, 0, 15, y, CARBON[3])
        hline(img, 0, 15, y + 3, CARBON[0])
    return img


def lens():
    img = new()
    rect(img, 0, 0, 15, 15, CARBON[1])
    cx, cy = 7.5, 7.5
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - cx, y - cy)
            if r < 6.5:
                put(img, x, y, CARBON[0])
            if r < 5:
                put(img, x, y, GLASS[0])
            if r < 3.5:
                put(img, x, y, GLASS[1])
            if r < 2:
                put(img, x, y, GLASS[2])
    put(img, 5, 5, GLASS[3])
    put(img, 6, 5, GLASS[3])
    put(img, 5, 6, GLASS[2])
    return img


def rotor():
    """Two blades crossing at the hub, on a transparent disc; the model draws it on a 10 px square (3..13)."""
    img = new()
    blade = ORANGE[2], ORANGE[1], CARBON[1]
    for i in range(3, 13):
        put(img, i, 7, blade[0])
        put(img, i, 8, blade[1])
        put(img, 7, i, blade[0])
        put(img, 8, i, blade[1])
    for (x, y) in ((3, 7), (12, 8), (8, 3), (7, 12)):
        put(img, x, y, blade[2])
    rect(img, 7, 7, 8, 8, CARBON[0])
    return img


def tablet():
    s = Scene()
    s.add(box((0, 0, 0), (.62, .09, .44), r=.05), "c")                     # casing
    s.add(box((-.04, .1, 0), (.48, .015, .32), r=.01), "s")                # screen
    s.add(move(cyl((0, 0, 0), .035, .3), (.5, .3, -.34)), "a")             # antenna
    s.add(box((.54, .11, .3), (.04, .02, .04)), "b")                      # power button
    return render(s, {"c": (CARBON, .1), "s": (SCREEN, -.35), "a": R.tun, "b": ORANGE}, span=1.7, spec_k=.4,
                  yaw=35, pitch=40)


def dock_frame():
    """Duralumin cage posts and rails: bevelled plate with a rivet in each corner."""
    img = new()
    soft(img, 0, 0, 15, 15, R.dur, 4, seed=71)
    bevel(img, 0, 0, 15, 15, R.dur, 4, fill=False)
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        rivet(img, x, y, R.dur)
    return img


def dock_rim():
    """Top of the landing frame: hazard bands, so the pad reads as a pad from above."""
    img = new()
    hazard(img, 0, 0, 15, 15)
    frame(img, 0, 0, 15, 15, R.hd[2], R.hd[0])
    return img


def dock_floor():
    """Cradle floor: a dark tungsten grate the package stands on."""
    img = new()
    rect(img, 0, 0, 15, 15, R.tun[2])
    for i in range(1, 16, 3):
        hline(img, 0, 15, i, R.tun[4])
        vline(img, i, 0, 15, R.tun[4])
    frame(img, 0, 0, 15, 15, R.tun[5], R.tun[0])
    return img


def parachute():
    """Red canopy cloth: eight gores in two alternating reds with darker seams, a lighter vent ring at the centre."""
    img = new()
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            angle = math.atan2(y - cy, x - cx)
            gore = int((angle + math.pi) / (2 * math.pi) * 8) % 8
            c = R.red[4] if gore % 2 == 0 else R.red[3]
            if math.hypot(x - cx, y - cy) < 2.2:
                c = R.red[5]
            put(img, x, y, c)
    for i in range(16):
        put(img, i, i, R.red[2])
        put(img, 15 - i, i, R.red[2])
        put(img, i, 8, R.red[2])
        put(img, 8, i, R.red[2])
    return img


def build():
    reg("block/drone_body", body())
    reg("block/drone_arm", arm())
    reg("block/drone_lens", lens())
    reg("block/drone_rotor", rotor())
    reg("item/drone_tablet", tablet())
    reg("block/drone_dock_frame", dock_frame())
    reg("block/drone_dock_rim", dock_rim())
    reg("block/drone_dock_floor", dock_floor())
    reg("block/parachute", parachute())
