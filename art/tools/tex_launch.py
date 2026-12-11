"""Launch infrastructure textures."""
from px import *
from tex_machines import dur_casing, tun_casing, round_hole, window
from tex_materials import casing_tile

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
    side = casing_tile(t, 3, 5, 6, horizontal=True)(NO_CT)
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
    reg("block/umbilical_mast_base", base)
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
    reg("block/launch_controller_side", casing_tile(d, 4, 6, 7)(NO_CT))
    front = casing_tile(d, 4, 6, 7, horizontal=True)(NO_CT)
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
    reg("block/launch_controller_top", casing_tile(d, 4, 6, 9)(NO_CT))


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
    img = casing_tile(t, 3, 5, 6, horizontal=True)(NO_CT)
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
    reg("block/silo_hatch_housing", casing_tile(t, 3, 5, 3, horizontal=True)(NO_CT))


def radar():
    d, t = R.dur, R.tun
    reg("block/radar_dish_base", casing_tile(d, 4, 6, 11)(NO_CT))
    dish = new(fill=d[5])
    for y in range(16):
        for x in range(16):
            if x % 4 == 0 or y % 4 == 0:
                put(dish, x, y, d[3])
    frame(dish, 0, 0, 15, 15, d[7], d[2])
    reg("block/radar_dish_mesh", dish)
    feed = new(fill=t[3])
    for y in range(0, 16, 4):
        hline(feed, 0, 15, y, t[5])
    hline(feed, 0, 15, 15, R.red[4])
    reg("block/radar_dish_feed", feed)


def telemetry():
    d, t, c = R.dur, R.tun, R.circ
    base = casing_tile(d, 4, 6, 13)(NO_CT)
    rect(base, 4, 5, 11, 9, c[0])
    frame(base, 3, 4, 12, 10, t[1], t[5])
    hline(base, 5, 9, 6, c[5])
    hline(base, 5, 7, 8, c[4])
    reg("block/telemetry_receiver", base)
    ant = new(fill=t[4])
    for x in range(16):
        vline(ant, x, 0, 15, t[[6, 6, 5, 5, 4, 4, 4, 3, 3, 3, 2, 2, 2, 1, 1, 1][x]])
    for y in range(0, 16, 5):
        hline(ant, 0, 15, y, d[6])
    reg("block/telemetry_antenna", ant)
    light = new(fill=c[5])
    frame(light, 0, 0, 15, 15, c[6], c[3])
    rect(light, 5, 5, 10, 10, (210, 255, 220, 255))
    reg("block/telemetry_light", light)


def clamp():
    y, t = R.hy, R.tun
    reg("block/launch_clamp_base", casing_tile(t, 3, 5, 15, horizontal=True)(NO_CT))
    arm = new(fill=y[3])
    for yy in range(16):
        hline(arm, 0, 15, yy, y[[5, 4, 4, 3, 3, 3, 3, 3, 2, 2, 2, 2, 1, 1, 1, 0][yy]])
    for x in range(0, 16, 5):
        put(arm, x + 1, 3, y[5])
        put(arm, x + 2, 4, y[0])
    reg("block/launch_clamp_arm", arm)
    padt = new(fill=t[1])
    for yy in range(0, 16, 2):
        hline(padt, 0, 15, yy, t[0])
    reg("block/launch_clamp_pad", padt)


def siren():
    r, t, d = R.red, R.tun, R.dur
    reg("block/warning_siren_base", casing_tile(t, 3, 5, 17)(NO_CT))
    head = new(fill=r[4])
    for x in range(16):
        vline(head, x, 0, 15, r[[6, 6, 5, 5, 5, 4, 4, 4, 4, 3, 3, 3, 2, 2, 1, 1][x]])
    for yy in range(3, 14, 3):  # grille slots
        hline(head, 2, 13, yy, r[0])
    reg("block/warning_siren_head", head)
    lens = new(fill=r[5])
    round_hole(lens, 8, 8, 7, r[2], r[5])
    round_hole(lens, 8, 8, 4, r[6], (255, 190, 160, 255))
    reg("block/warning_siren_lens", lens)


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
