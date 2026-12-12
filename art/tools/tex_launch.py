"""Launch infrastructure textures."""
from px import *
from workshop import C, B, E, L, D, G, W, T as STEEL, gauge, stamp, turned
from tex_machines import dur_casing, tun_casing

T = {}


def reg(name, img, mcmeta=None):
    T[name] = (img, mcmeta)


def pad():
    # Paint a single circular inlay, then cut the three canonical tiles. Blockstate rotation
    # supplies the three other corners and edges.
    deck = new(48, 48, STEEL[3])
    for y in range(48):
        for x in range(48):
            u, v = x % 16, y % 16
            d = min(x, y, 47-x, 47-y)
            radius = ((x-23.5)**2+(y-23.5)**2)**.5
            t = STEEL[4] if (x//8+y//8)%2 == 0 else STEEL[3]
            if u in (0, 15) or v in (0, 15):
                t = STEEL[2] if u == 15 or v == 15 else STEEL[4]
            elif (u+v)%8 == 0 and u%4 < 2:
                t = STEEL[5]
            if d < 3:
                t = (D[2], D[5], STEEL[1])[d]
            elif 14.5 <= radius < 18:
                t = STEEL[1] if radius < 15.5 else B[4] if radius < 17 else B[5]
            elif abs(x-23.5) < 1 and y<13:
                t = B[4]
            put(deck, x, y, t)
    for x, y, name in ((0, 0, "corner"), (16, 0, "edge"), (16, 16, "center")):
        im = deck.crop((x, y, x+16, y+16))
        if name == "corner":
            bevel(im, 3, 3, 8, 8, STEEL, 3)
            stamp(im, 4, 4, (".55.", "6743", "3421", ".12."), D)
        if name == "center":
            bevel(im, 1, 1, 14, 14, D, 3)
            frame(im, 2, 2, 13, 13, B[5], B[2])
            rect(im, 3, 3, 12, 12, STEEL[0])
            for a in (4, 7, 10):
                vline(im, a, 3, 12, STEEL[5])
                vline(im, a+1, 3, 12, STEEL[3])
        reg("block/launch_pad_" + name, im)

    side = tun_casing()
    bevel(side, 2, 4, 13, 11, STEEL, 3)
    for y in (5, 8):
        hline(side, 4, 11, y, STEEL[1])
        hline(side, 4, 11, y+1, STEEL[2])
        hline(side, 4, 11, y+2, STEEL[5])
    for y, k in ((0, 5), (1, 3), (2, 2), (13, 2), (14, 4), (15, 1)):
        hline(side, 0, 15, y, D[k])
    reg("block/launch_pad_side", side)
    bottom = tun_casing()
    frame(bottom, 4, 4, 11, 11, STEEL[2], STEEL[4])
    reg("block/launch_pad_bottom", bottom)


def mast():
    t = turned(D)
    vline(t, 4, 0, 15, D[6])
    vline(t, 11, 0, 15, D[3])
    for y in (0, 14):
        hline(t, 3, 12, y, D[2])
        hline(t, 3, 12, y+1, D[5])
    reg("block/umbilical_mast_tower", t)
    arm = new(fill=STEEL[3])
    for y, k in ((2, 5), (3, 4), (4, 2), (5, 1)):
        hline(arm, 0, 15, y, D[k])
    reg("block/umbilical_mast_arm", arm)
    hose = turned(C)
    for y in (2, 11):
        hline(hose, 6, 9, y, C[6])
        hline(hose, 6, 9, y+1, C[1])
    reg("block/umbilical_mast_hose", hose)
    valve = turned(STEEL)
    stamp(valve, 5, 5, (".6544.", "641124", "512213", "412213", "321123", ".3322."), E)
    stamp(valve, 7, 7, ("65", "31"), D)
    reg("block/umbilical_mast_valve", valve)


def controller():
    side = dur_casing()
    bevel(side, 1, 9, 14, 13, W, 3)
    for x in (4, 8, 12):
        vline(side, x, 10, 12, W[1])
    reg("block/launch_controller_side", side)
    front = side.copy()
    bevel(front, 3, 9, 12, 13, STEEL, 3)
    hline(front, 5, 10, 11, STEEL[0])
    hline(front, 5, 10, 12, STEEL[5])
    reg("block/launch_controller_front", front)
    top = dur_casing()
    bevel(top, 2, 7, 13, 14, B, 4)
    frame(top, 4, 8, 11, 13, B[1], B[6])
    reg("block/launch_controller_top", top)
    for lit in (False, True):
        panel = new(fill=STEEL[2])
        bevel(panel, 1, 2, 14, 9, B, 4)
        gauge(panel, 2, 3, lit)
        gauge(panel, 8, 3)
        stamp(panel, 6, 11, ("1221", "2553", "3442", "1221"), R.glow if lit else E)
        reg("block/launch_controller_panel" + ("_lit" if lit else ""), panel)

    # The circular picture in the world comes from ScopePainter. Leave its entire disc clear.
    screen = new(fill=STEEL[2])
    stamp(screen, 3, 0, ("2265555322", "2641111132", "5310000013", "5100000002",
                         "3100000002", "2210000013", "2321111122", "1232333321"), B)
    reg("block/scope", screen)
    sample = screen.copy()
    stamp(sample, 5, 1, (".2332.", "212142", "216632", "122312", "133132", ".1211."), G)
    reg("block/scope_item", sample)
    desk = tun_casing()
    bevel(desk, 1, 9, 14, 14, STEEL, 3)
    for x in (2, 4, 6):
        put(desk, x, 10, G[4] if x == 2 else B[5])
        vline(desk, x, 12, 13, D[5])
    bevel(desk, 8, 10, 13, 13, B, 4)
    reg("block/scope_dials", desk)
    coil = turned(C)
    for y in (4, 6, 8):
        hline(coil, 0, 15, y, C[1])
        hline(coil, 0, 15, y+1, C[5])
        hline(coil, 5, 7, y+1, C[7])
    reg("block/jammer_coil", coil)


def deflector():
    im = new(fill=STEEL[3])
    for x, k in ((1, 5), (2, 4), (4, 2), (5, 4), (10, 2), (11, 4), (13, 4), (14, 1)):
        vline(im, x, 0, 15, STEEL[k])
    for y in (0, 5, 10, 14):
        hline(im, 1, 14, y, STEEL[2])
        hline(im, 2, 13, y+1, STEEL[4])
    stamp(im, 5, 6, ("22..32", "12222.", ".12212", "21211.", "..2112"), STEEL)
    reg("block/blast_deflector", im)


def hatch():
    im = tun_casing()
    bevel(im, 2, 2, 13, 13, STEEL, 4)
    frame(im, 4, 4, 11, 11, STEEL[1], STEEL[6])
    for y in range(5, 11):
        hline(im, 5, 10, y, STEEL[3])
        for x in range(5, 11):
            if abs(x-7.5)+abs(y-7.5) in (2, 3):
                put(im, x, y, E[6] if y <= 7 else E[4])
    reg("block/silo_hatch_leaf", im)
    housing = tun_casing()
    frame(housing, 5, 5, 10, 10, D[5], D[3])
    rect(housing, 6, 6, 9, 9, STEEL[0])
    reg("block/silo_hatch_housing", housing)


def radar():
    base = new(fill=STEEL[2])
    bevel(base, 1, 1, 14, 14, D, 3)
    bevel(base, 3, 3, 12, 12, STEEL, 3)
    frame(base, 4, 4, 11, 11, STEEL[1], STEEL[5])
    reg("block/radar_dish_base", base)
    # Map the whole dish to one tile, including its stepped crown and folded side ribs.
    im = new(fill=D[1])
    for y in range(16):
        for x in range(16):
            dx, dy = abs(x-7.5), abs(y-7.5)
            d = max(dx, dy, .71*(dx+dy))
            n = 8 if y < 7 and x < 9 else (7 if y < 10 else 6)
            if d > 6.5:
                n = 5 if y < 8 else 3
            elif dx == dy or dx == .5 or dy == .5:
                n -= 3 if (x+y) % 2 else 2
            elif x > 9 and y > 9 and (x+y) in (22, 23):
                n = 8
            put(im, x, y, D[n])
    bevel(im, 5, 5, 10, 10, D, 4)
    frame(im, 6, 6, 9, 9, STEEL[2], D[7])
    reg("block/radar_dish_mesh", im)
    horn = turned(C)
    stamp(horn, 6, 6, ("6764", "7115", "6104", "4532"), B)
    reg("block/radar_dish_feed", horn)


def telemetry():
    im = turned(D)
    for y in (3, 6, 9):
        hline(im, 0, 15, y, D[5])
        hline(im, 0, 1, y, D[7])
        hline(im, 7, 8, y, STEEL[2])
    reg("block/telemetry_antenna", im)
    bulb = new(fill=G[1])
    stamp(bulb, 1, 1, ("2331", "3421", "2211"), G)
    stamp(bulb, 1, 6, ("4553", "6653", "5442", "3332"), G)
    reg("block/telemetry_light", bulb)


def clamp():
    arm = new(fill=B[4])
    for y, n in enumerate((2, 6, 5, 4, 3, 2, 4, 5, 4, 3, 2, 3, 4, 3, 2, 1)):
        hline(arm, 0, 15, y, B[n])
    for x in (3, 11):
        stamp(arm, x, 2, ("63", "31"), STEEL)
    reg("block/launch_clamp_arm", arm)
    pad = new(fill=STEEL[1])
    for x in (4, 6, 8, 10):
        vline(pad, x, 0, 15, STEEL[3])
    reg("block/launch_clamp_pad", pad)


def siren():
    flare = new(fill=B[3])
    bevel(flare, 4, 4, 11, 11, B, 5)
    frame(flare, 5, 5, 10, 10, B[1], B[3])
    rect(flare, 6, 6, 9, 9, STEEL[0])
    hline(flare, 7, 8, 9, STEEL[3])
    reg("block/warning_siren_head", flare)
    lens = turned(E)
    stamp(lens, 5, 0, ("123331", "456653", "565443", "344442", "332221"), E)
    stamp(lens, 6, 1, ("65", "5."), R.glow)
    reg("block/warning_siren_lens", lens)


def cassette():
    skin = new(fill=D[4])
    for i, n in enumerate((7, 5)):
        vline(skin, 7+i, 3, 12, D[n])
        hline(skin, 3, 12, 7+i, D[n])
    vline(skin, 4, 7, 8, STEEL[3])
    hline(skin, 7, 8, 4, STEEL[3])
    reg("block/interceptor_shell", skin)
    cover = dur_casing()
    bevel(cover, 2, 3, 13, 12, STEEL, 4)
    frame(cover, 3, 4, 12, 11, STEEL[1], STEEL[5])
    for x in (5, 9):
        vline(cover, x, 5, 10, E[6])
        vline(cover, x+1, 5, 10, E[4])
    reg("block/launcher_cover", cover)
    cheek = turned(STEEL)
    stamp(cheek, 6, 3, ("4652", "6313", "5122", "2331"), B)
    reg("block/launcher_cheek", cheek)


def build():
    pad()
    mast()
    controller()
    deflector()
    hatch()
    radar()
    telemetry()
    clamp()
    siren()
    cassette()
