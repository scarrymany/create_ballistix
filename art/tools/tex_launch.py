"""Launch infrastructure textures."""
from px import *
from tex_machines import dur_casing, tun_casing, round_hole, window
from tex_materials import duralumin_casing_tile, tungsten_casing_tile, DUR, TUN, HY, RED
from shade import Field, stretch, hgrad, vgrad, cyl, fbm
import math

T = {}


def reg(name, img, mcmeta=None):
    T[name] = (img, mcmeta)


def tread(img, x0, y0, x1, y1):
    t = R.tun
    rect(img, x0, y0, x1, y1, t[3])
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if (x + y) % 4 == 0 and (x - y) % 4 == 0:
                put(img, x, y, t[5])
                if x + 1 <= x1 and y + 1 <= y1:
                    put(img, x + 1, y + 1, t[1])


def pad():
    t = R.tun
    center = new(fill=t[2])
    tread(center, 0, 0, 15, 15)
    rect(center, 3, 3, 12, 12, t[0])  # flame duct grate
    for x in range(3, 13, 2):
        vline(center, x, 3, 12, t[4])
    frame(center, 2, 2, 13, 13, R.hy[3], R.hy[1])
    reg("block/launch_pad_center", center)
    edge = new()
    tread(edge, 0, 0, 15, 15)
    hazard(edge, 0, 0, 15, 2)  # outer edge is north (y 0)
    hline(edge, 0, 15, 3, t[1])
    reg("block/launch_pad_edge", edge)
    corner = new()
    tread(corner, 0, 0, 15, 15)
    hazard(corner, 0, 0, 15, 2)
    hazard(corner, 0, 0, 2, 15)
    hline(corner, 3, 15, 3, t[1])
    vline(corner, 3, 3, 15, t[1])
    reg("block/launch_pad_corner", corner)
    side = tungsten_casing_tile()(NO_CT)
    hazard(side, 0, 0, 15, 2)
    hline(side, 0, 15, 3, t[1])
    reg("block/launch_pad_side", side)
    bottom = tun_casing()
    reg("block/launch_pad_bottom", bottom)


def lattice(ramp, posts=(0, 13), w=3):
    img = new()
    for x0 in posts:
        rect(img, x0, 0, x0 + w - 1, 15, ramp[4])
        vline(img, x0, 0, 15, ramp[6])
        vline(img, x0 + w - 1, 0, 15, ramp[2])
    for i in range(10):
        y = 3 + i
        put(img, 3 + i, y, ramp[5])
        put(img, 3 + i, y + 1, ramp[2])
    hline(img, 0, 15, 0, ramp[5])
    hline(img, 0, 15, 15, ramp[2])
    return img


def mast():
    d, t = R.dur, R.tun
    reg("block/umbilical_mast_tower", lattice(R.red))
    base = dur_casing()
    arm = new(fill=d[4])
    for y in range(16):
        hline(arm, 0, 15, y, d[[6, 6, 5, 5, 4, 4, 4, 3, 3, 2, 2, 2, 1, 1, 1, 1][y]])
    for x in range(1, 16, 4):
        vline(arm, x, 0, 15, d[2])
    reg("block/umbilical_mast_arm", arm)
    hose = new(fill=t[1])
    for y in range(0, 16, 2):
        hline(hose, 0, 15, y, t[2])
    hline(hose, 0, 15, 0, R.fuel[4])
    reg("block/umbilical_mast_hose", hose)
    valve = dur_casing()
    round_hole(valve, 8, 8, 4, R.red[5], R.red[3])
    rect(valve, 7, 4, 8, 11, R.red[6])
    reg("block/umbilical_mast_valve", valve)


def controller():
    d, t, c, r, b = R.dur, R.tun, R.circ, R.red, R.brass
    reg("block/launch_controller_side", duralumin_casing_tile()(NO_CT))
    front = duralumin_casing_tile()(NO_CT)
    rect(front, 4, 5, 11, 7, t[1])  # vent
    for x in range(4, 12, 2):
        vline(front, x, 5, 7, t[3])
    put(front, 12, 11, R.glow[5])
    put(front, 3, 11, c[6])
    reg("block/launch_controller_front", front)
    panel = new(fill=t[2])
    frame(panel, 0, 0, 15, 15, d[6], d[2])
    rect(panel, 2, 2, 9, 8, c[0])  # CRT
    frame(panel, 1, 1, 10, 9, t[1], t[5])
    for y in (3, 5, 7):
        hline(panel, 3, 3 + (y * 7) % 6, y, c[5])
    round_hole(panel, 13, 5, 2, r[1], r[5])  # big red button
    put(panel, 12, 4, r[6])
    for i, x in enumerate(range(2, 14, 3)):  # switches
        rect(panel, x, 12, x + 1, 13, b[5] if i % 2 else R.hy[3])
        put(panel, x, 11, t[5])
    reg("block/launch_controller_panel", panel)
    reg("block/launch_controller_top", duralumin_casing_tile()(NO_CT))


def computer():
    d, t, c = R.dur, R.tun, R.circ
    screen = new(fill=t[2])
    frame(screen, 0, 0, 15, 15, d[6], d[2])
    rect(screen, 2, 2, 13, 11, c[0])
    for x in range(2, 14, 3):
        vline(screen, x, 2, 11, c[1])
    for y in range(2, 12, 3):
        hline(screen, 2, 13, y, c[1])
    put(screen, 9, 5, R.red[6])  # target blip
    put(screen, 8, 5, R.red[4])
    put(screen, 5, 8, c[6])
    for x in range(3, 13, 2):
        put(screen, x, 13, d[6])
    reg("block/targeting_computer_screen", screen)
    keys = new(fill=t[3])
    for y in (2, 6, 10):
        for x in range(1, 15, 3):
            rect(keys, x, y, x + 1, y + 2, d[6] if (x + y) % 4 else R.hy[3])
            put(keys, x + 1, y + 2, d[2])
    frame(keys, 0, 0, 15, 15, d[5], d[1])
    reg("block/targeting_computer_keys", keys)


def deflector():
    t, g = R.tun, R.glow
    img = tungsten_casing_tile()(NO_CT)
    clusters(img, 3, 3, 12, 12, [t[0], t[1], g[0]], 7, 17, (2, 4))  # scorch marks
    reg("block/blast_deflector", img)


def hatch():
    t = R.tun
    leaf = new(fill=t[3])
    tread(leaf, 0, 0, 15, 15)
    hazard(leaf, 0, 13, 15, 15)
    frame(leaf, 0, 0, 15, 15, t[6], t[1])
    for (x, y) in ((2, 2), (13, 2), (2, 10), (13, 10)):
        put(leaf, x, y, t[8])
    reg("block/silo_hatch_leaf", leaf)
    reg("block/silo_hatch_housing", tungsten_casing_tile()(NO_CT))


def radar():
    reg("block/radar_dish_base", duralumin_casing_tile()(NO_CT))
    # dish: pale sheet with a soft radial sheen, a woven mesh and a rolled rim
    f = Field(v=0.62)
    for x, y in f.each():
        dx, dy = x - 6.5, y - 6.5
        f.add(x, y, 0.16 - 0.018 * math.sqrt(dx * dx + dy * dy))
        if x % 4 == 2 or y % 4 == 2:
            f.add(x, y, -0.16)
        if x % 4 == 3 and y % 4 != 2:
            f.add(x, y, 0.05)
    bevel_box_edges(f, 0, 0, 15, 15, 0.22, 0.3)
    reg("block/radar_dish_mesh", f.to_image(DUR, dither=0.04, seed=3))
    # feed horn and arm: a dark steel tube, lit down one side, with a red band
    g = Field(v=0.45)
    hgrad(g, 0, 0, 15, 15, 0.22, -0.25)
    for y in range(0, 16, 5):
        g.rect_add(0, y, 15, y, -0.12)
        g.rect_add(0, y + 1, 15, y + 1, 0.08)
    img = g.to_image(TUN, dither=0.03, seed=4)
    paint_strip(img, 13, 14, RED, 0.55)
    reg("block/radar_dish_feed", img)


def telemetry():
    c = R.circ
    ant = Field(v=0.5)
    hgrad(ant, 0, 0, 15, 15, 0.25, -0.28)
    for y in range(0, 16, 5):
        ant.rect_add(0, y, 15, y, -0.1)
    img = ant.to_image(TUN, dither=0.03, seed=5)
    paint_strip(img, 0, 0, DUR, 0.8)
    paint_strip(img, 5, 5, DUR, 0.75)
    paint_strip(img, 10, 10, DUR, 0.7)
    reg("block/telemetry_antenna", img)
    # lamp: a glass bead lit from inside, brightest just off centre, dark rim
    lamp = stretch([c[1], c[3], c[5], c[6], (205, 250, 215, 255), (240, 255, 244, 255)], 10)
    lf = Field(v=0.35)
    for x, y in lf.each():
        dx, dy = x - 6.8, y - 6.8
        lf.add(x, y, max(0, 0.65 - 0.075 * math.sqrt(dx * dx + dy * dy)))
    bevel_box_edges(lf, 0, 0, 15, 15, 0.08, 0.25)
    reg("block/telemetry_light", lf.to_image(lamp, dither=0.05, seed=6))


def clamp():
    # jaw arm: hazard-yellow steel plate, lit from the top, with a pressed rib and bolt heads
    f = Field(v=0.55)
    vgrad(f, 0, 0, 15, 15, 0.2, -0.22)
    bevel_box_edges(f, 0, 0, 15, 15, 0.2, 0.28)
    f.rect_add(1, 7, 14, 7, -0.2)   # pressed rib
    f.rect_add(1, 8, 14, 8, 0.14)
    for x in (3, 8, 13):           # bolts
        f.add(x, 3, 0.3)
        f.add(x, 4, -0.25)
        f.add(x, 11, 0.3)
        f.add(x, 12, -0.25)
    reg("block/launch_clamp_arm", f.to_image(HY, dither=0.04, seed=7))
    # grip pad: dark rubber with soft ridges
    p = Field(v=0.35)
    for y in range(16):
        p.rect_add(0, y, 15, y, 0.12 * math.sin(y * math.pi / 2))
    bevel_box_edges(p, 0, 0, 15, 15, 0.1, 0.15)
    reg("block/launch_clamp_pad", p.to_image(TUN, dither=0.03, seed=8))


def siren():
    # horn: rounded red housing (lit down its left side), dark grille slots with a lit lip under each
    f = Field(v=0.52)
    for x in range(16):
        f.rect_add(x, 0, x, 15, cyl(x / 15) * 0.55 - 0.12)
    for yy in range(3, 14, 3):
        f.rect_add(2, yy, 13, yy, -0.42)
        f.rect_add(2, yy + 1, 13, yy + 1, 0.1)
    bevel_box_edges(f, 0, 0, 15, 15, 0.1, 0.2)
    reg("block/warning_siren_head", f.to_image(RED, dither=0.04, seed=9))
    # lens: amber-red glass dome with a soft hot spot
    lens = stretch([RED[1], RED[5], RED[9], (255, 170, 120, 255), (255, 214, 180, 255)], 11)
    g = Field(v=0.25)
    for x, y in g.each():
        d = math.sqrt((x - 7.5) ** 2 + (y - 7.5) ** 2)
        if d <= 7.2:
            g.add(x, y, 0.35 + 0.05 * (7.2 - d))
            hx, hy = x - 5.5, y - 5.5
            g.add(x, y, max(0, 0.3 - 0.09 * math.sqrt(hx * hx + hy * hy)))
        if 6.2 <= d <= 7.4:
            g.add(x, y, -0.18)
    reg("block/warning_siren_lens", g.to_image(lens, dither=0.04, seed=10))


def bevel_box_edges(f, x0, y0, x1, y1, lit, dark):
    """Chamfered rim only: lit top/left, dark bottom/right, corners pulled in."""
    for x in range(x0, x1 + 1):
        f.add(x, y0, lit)
        f.add(x, y1, -dark)
    for y in range(y0 + 1, y1):
        f.add(x0, y, lit * 0.7)
        f.add(x1, y, -dark * 0.8)
    for cx, cy in ((x0, y0), (x1, y0), (x0, y1), (x1, y1)):
        f.add(cx, cy, -0.12)


def paint_strip(img, y0, y1, ramp, level):
    """Repaint rows y0..y1 in another material, keeping the left-to-right light of what is there."""
    for y in range(y0, y1 + 1):
        for x in range(16):
            t = 0.25 * (1 - x / 15) - 0.15
            i = int(round(max(0, min(1, level + t)) * (len(ramp) - 1)))
            img.putpixel((x, y), ramp[i])


def build():
    pad()
    mast()
    controller()
    computer()
    deflector()
    hatch()
    radar()
    telemetry()
    clamp()
    siren()
