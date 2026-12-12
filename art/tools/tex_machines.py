"""Processing machine textures: propellant caster, curing chamber, nozzle lathe."""
from px import *
from workshop import C, B, D, T as STEEL, E, G, L, W, stamp, turned, metal_trim, enamel, gauge
from tex_materials import duralumin_casing_tile, tungsten_casing_tile

T = {}


def reg(name, img, mcmeta=None):
    T[name] = (img, mcmeta)


def dur_casing():
    return duralumin_casing_tile()(NO_CT)


def tun_casing():
    return tungsten_casing_tile()(NO_CT)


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
    side = dur_casing()
    # Only rows 2..9 appear through the housing. A heavy copper fork surrounds smoked glass.
    bevel(side, 1, 2, 14, 9, C, 4)
    frame(side, 3, 2, 12, 9, C[1], C[6])
    rect(side, 4, 3, 11, 8, L[1])
    rect(side, 5, 4, 10, 7, L[2])
    hline(side, 5, 10, 7, L[3])
    stamp(side, 5, 4, ("65..5", "5..4.", "..3.."), L)
    hline(side, 4, 11, 7, L[4])
    hline(side, 4, 11, 8, L[2])
    put(side, 5, 7, L[5])
    put(side, 10, 7, L[5])
    vline(side, 7, 3, 8, C[6])
    vline(side, 8, 3, 8, C[2])
    reg("block/propellant_caster_side", side)
    axle = dur_casing()
    frame(axle, 2, 2, 13, 10, D[5], D[2])
    bevel(axle, 4, 4, 11, 11, STEEL, 2)
    frame(axle, 5, 5, 10, 10, D[2], D[6])
    rect(axle, 6, 6, 9, 9, STEEL[0])
    reg("block/propellant_caster_axis", axle)
    top = new(fill=C[3])
    bevel(top, 1, 1, 14, 14, C, 4)
    frame(top, 3, 3, 12, 12, C[2], C[6])
    bevel(top, 5, 5, 10, 10, C, 5)
    frame(top, 6, 6, 9, 9, C[1], C[4])
    rect(top, 7, 7, 8, 8, STEEL[0])
    reg("block/propellant_caster_top", top)
    bottom = tun_casing()
    frame(bottom, 4, 4, 11, 11, STEEL[1], STEEL[5])
    bevel(bottom, 6, 6, 9, 9, STEEL, 3)
    rect(bottom, 7, 7, 8, 8, STEEL[0])
    reg("block/propellant_caster_bottom", bottom)
    noz = turned(C)
    for y, value in ((5, 6), (6, 3), (11, 5), (12, 2)):
        hline(noz, 4, 11, y, C[value])
    hline(noz, 6, 7, 5, C[7])
    reg("block/propellant_caster_nozzle", noz)


def lathe():
    reg("block/workshop_trim", metal_trim())
    reg("block/workshop_enamel", enamel())
    base = dur_casing()
    hline(base, 1, 14, 13, D[5])
    hline(base, 2, 13, 14, STEEL[3])
    hline(base, 3, 12, 14, W[4])
    hline(base, 0, 15, 15, D[1])
    reg("block/nozzle_lathe_base", base)
    bed = dur_casing()
    bevel(bed, 2, 2, 13, 14, STEEL, 3)
    for x in (4, 11):
        vline(bed, x, 4, 13, STEEL[1])
    vline(bed, 8, 4, 13, STEEL[2])
    reg("block/nozzle_lathe_bed", bed)
    head = dur_casing()
    bevel(head, 3, 3, 12, 12, D, 4)
    frame(head, 4, 4, 11, 11, D[2], D[6])
    rect(head, 5, 5, 10, 10, STEEL[3])
    for x in (1, 12):
        vline(head, x, 4, 11, D[2])
        vline(head, x+1, 4, 11, D[6])
    reg("block/nozzle_lathe_head", head)
    disk = turned(STEEL)
    bevel(disk, 5, 5, 10, 10, STEEL, 3)
    frame(disk, 6, 6, 9, 9, D[1], D[5])
    stamp(disk, 1, 1, ("3652", "6103", "5012", "2320"), B)
    reg("block/nozzle_lathe_chuck", disk)


def computer():
    im = new(fill=STEEL[2])
    bevel(im, 2, 2, 13, 9, B, 3)
    rect(im, 3, 3, 12, 8, G[0])
    stamp(im, 4, 4, ("42111112", "16654521", "23111111", "15611365"), G)
    put(im, 10, 5, B[5])
    put(im, 11, 5, E[5])
    reg("block/targeting_computer_screen", im)
    keys = new(fill=STEEL[2])
    frame(keys, 2, 10, 13, 14, STEEL[4], STEEL[0])
    for x in range(3, 12, 2):
        put(keys, x, 11, D[6])
        put(keys, x, 13, D[4])
    hline(keys, 5, 9, 13, D[6])
    put(keys, 11, 13, E[5])
    reg("block/targeting_computer_keys", keys)
    drawer = dur_casing()
    hline(drawer, 4, 11, 12, STEEL[0])
    hline(drawer, 6, 9, 13, B[5])
    reg("block/computer_drawer", drawer)
    deck = dur_casing()
    frame(deck, 2, 2, 13, 9, STEEL[1], D[4])
    reg("block/computer_deck", deck)
    back = tun_casing()
    for y in (4, 6, 8):
        hline(back, 5, 10, y, STEEL[0])
        hline(back, 5, 10, y+1, STEEL[4])
    stamp(back, 0, 12, ("4553", "5712", "4122", "2321"), B)
    reg("block/computer_back", back)


def curing():
    # Cold enamel and lit glass occupy the same door. The light moves in three broad coils.
    shell = turned(C)
    bevel(shell, 1, 1, 13, 13, C, 3)
    for x in (3, 10):
        vline(shell, x, 2, 12, C[2])
        vline(shell, x+1, 2, 12, C[5])
    hline(shell, 3, 7, 1, C[7])
    hline(shell, 1, 13, 12, C[2])
    reg("block/curing_chamber_side", shell)
    for lit in (False, True):
        n = 6 if lit else 1
        strip = new(16, 16 * n)
        for i in range(n):
            f = new(fill=STEEL[2])
            bevel(f, 2, 2, 13, 13, STEEL, 4)
            frame(f, 3, 3, 12, 12, STEEL[1], STEEL[6])
            rect(f, 4, 4, 11, 11, R.glow[0] if lit else L[0])
            for y in (5, 7, 9):
                if lit:
                    hline(f, 4, 11, y+1, R.glow[1])
                    hline(f, 4, 11, y, R.glow[3])
                    x = 4 + (y + i) % 6
                    hline(f, x, x+1, y, R.glow[5])
                    put(f, 4+(y+1)%8, y+1, R.glow[2])
                else:
                    hline(f, 4, 11, y, L[2])
            if not lit:
                stamp(f, 4, 4, ("3541..", "441..3", "31..3.", "...2.."), L)
                hline(f, 6, 11, 11, L[3])
            strip.paste(f, (0, 16 * i))
        meta = {"animation": {"frametime": 4, "interpolate": True}} if lit else None
        suffix = "_lit" if lit else ""
        reg("block/curing_chamber_front" + suffix, strip, meta)
        panel = turned(STEEL)
        bevel(panel, 2, 5, 13, 14, STEEL, 3)
        for y in (7, 9, 11):
            hline(panel, 3, 12, y, STEEL[1])
            hline(panel, 4, 11, y+1, R.glow[3] if lit else STEEL[5])
        bevel(panel, 4, 5, 11, 12, C, 4)
        gauge(panel, 5, 6, lit)
        reg("block/curing_chamber_front_upper" + suffix, panel)
    top = tun_casing()
    bevel(top, 4, 4, 11, 11, STEEL, 4)
    rect(top, 5, 5, 10, 10, STEEL[0])
    for y in (6, 8):
        hline(top, 5, 10, y, STEEL[4])
    reg("block/curing_chamber_top", top)


def build():
    caster()
    curing()
    lathe()
    computer()
