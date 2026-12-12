"""Native-scale panels for the stack. Every sprite is a separate, editable 16 px drawing."""
from px import R, new, put, rect, hline, vline, bevel, frame
from workshop import B, C, D, T as STEEL, E, W, L, G, stamp, turned

T = {}


def reg(name, im, meta=None):
    T["block/" + name] = (im, meta)


def skin(r=D):
    im = new(fill=r[4])
    for x, i in enumerate((2, 4, 3, 5, 4, 5, 6, 5, 5, 4, 4, 3, 4, 2, 4, 2)):
        vline(im, x, 0, 15, r[i])
    hline(im, 2, 13, 0, r[3])
    hline(im, 4, 11, 15, r[2])
    return im


def joint():
    im = skin(STEEL)
    for y, k in [(0, 5), (1, 2), (2, 4), (12, 6), (13, 4), (14, 2), (15, 1)]:
        hline(im, 2, 13, y, STEEL[k])
    hline(im, 4, 7, 0, D[6])
    hline(im, 4, 7, 13, D[5])
    return im


def cap(r=D):
    im = new(fill=r[2])
    bevel(im, 2, 2, 13, 13, r, 4)
    frame(im, 4, 4, 11, 11, r[2], r[6])
    rect(im, 5, 5, 10, 10, STEEL[3])
    bevel(im, 6, 6, 9, 9, STEEL, 4)
    return im


def structure():
    skin_tile = skin()
    for x in (4, 11):
        vline(skin_tile, x, 2, 13, D[3])
    hline(skin_tile, 5, 10, 2, D[5])
    hline(skin_tile, 5, 7, 2, D[7])
    reg("rocket_hull", skin_tile)
    reg("rocket_hull_end", cap())
    reg("rocket_band", joint())
    rails = turned(D)
    for x in (3, 12):
        vline(rails, x, 0, 15, STEEL[1])
        vline(rails, x+1, 0, 15, D[6])
    reg("rocket_rail", rails)
    pipe = turned(C)
    for x, k in ((3, 6), (4, 4), (6, 7), (10, 2), (11, 1), (12, 4)):
        vline(pipe, x, 0, 15, C[k])
    reg("rocket_pipe", pipe)
    nose = skin()
    frame(nose, 5, 3, 10, 9, D[6], D[3])
    for y, k in ((9, 2), (10, 6), (11, 5), (12, 4), (13, 2)):
        hline(nose, 2, 13, y, E[k])
    hline(nose, 4, 6, 10, C[7])
    reg("nose_cone", nose)
    tip = turned(E)
    bevel(tip, 6, 6, 9, 9, E, 4)
    reg("nose_cone_tip", tip)
    fin = skin(STEEL)
    for x in range(16):
        vline(fin, x, 10, 13, E[5] if x%4 else E[4])
        put(fin, x, 9, E[6])
        put(fin, x, 14, STEEL[1])
    reg("fin_section_fin", fin)
    im = skin()
    bevel(im, 4, 3, 11, 12, STEEL, 4)
    for y in (4, 6, 8, 10):
        hline(im, 5, 10, y, STEEL[1])
    reg("guidance_module", im)
    lens = new(fill=STEEL[2])
    bevel(lens, 4, 4, 11, 11, B, 4)
    stamp(lens, 5, 5, ("222211", "166531", "165431", "144451", "123551", "111122"), L)
    put(lens, 7, 6, L[6])
    reg("rocket_window", lens)
    joint_tile = joint()
    for y, k in ((5, 5), (6, 3), (7, 1), (8, 1), (9, 4), (10, 2)):
        hline(joint_tile, 1, 14, y, STEEL[k])
    for x in (4, 10):
        stamp(joint_tile, x, 5, ("65", "54", "22", "11", "54", "21"), B)
    reg("stage_separator", joint_tile)


def colours():
    # Repeated motifs distinguish the five variants at one or two blocks' distance.
    coral = skin(E)
    hline(coral, 2, 13, 4, E[6])
    hline(coral, 2, 13, 11, E[1])
    stamp(coral, 5, 5, ("..76..", ".7765.", "765554", "665544", ".5443.", "..33.."), D)
    reg("he_warhead", coral)
    copper = skin(C)
    for y in (2, 6, 10):
        hline(copper, 2, 13, y, C[6])
        hline(copper, 4, 7, y, C[7])
        hline(copper, 2, 13, y+1, C[4])
        hline(copper, 2, 13, y+2, C[2])
        hline(copper, 2, 13, y+3, STEEL[2])
    reg("incendiary_warhead", copper)
    blue = skin(L)
    for x in (4, 7, 10):
        bevel(blue, x-1, 3, x+1, 12, L, 4)
        vline(blue, x, 4, 10, L[4])
        put(blue, x, 4, L[6])
    reg("cluster_warhead", blue)
    graphite = skin(STEEL)
    bevel(graphite, 4, 2, 11, 10, STEEL, 3)
    vline(graphite, 7, 3, 8, STEEL[1])
    vline(graphite, 8, 3, 8, STEEL[4])
    for y in (4, 8):
        hline(graphite, 5, 6, y, STEEL[6])
        hline(graphite, 9, 10, y, STEEL[5])
    reg("bunker_buster_warhead", graphite)
    gold = new(fill=W[2])
    bevel(gold, 3, 3, 12, 12, B, 5)
    frame(gold, 4, 4, 11, 11, B[4], B[6])
    stamp(gold, 5, 5, ("665532", "643322", "532223", "432234", "322344", "223455"), W)
    reg("mining_charge_warhead", gold)
    flare = skin(STEEL)
    for x in (4, 7, 10):
        stamp(flare, x, 4, ("65", "43", "21", "54", "32", "21", "32", "21"), C)
    reg("decoy_dispenser", flare)

def vessels():
    im = skin()
    bevel(im, 5, 2, 10, 13, STEEL, 3)
    rect(im, 6, 3, 9, 12, L[1])
    stamp(im, 6, 3, ("3521", "4211", "1112"), L)
    stamp(im, 6, 6, ("6764", "5654", "4543", "3432", "3432", "2321", "1211"), B)
    reg("liquid_fuel_tank", im)
    engine = skin(STEEL)
    bevel(engine, 4, 2, 11, 7, STEEL, 3)
    for x in (5, 7, 9):
        vline(engine, x, 3, 6, STEEL[1])
        vline(engine, x+1, 3, 6, STEEL[5])
    reg("liquid_rocket_engine", engine)
    bell = skin(STEEL)
    for y, k in ((9, 2), (10, 5), (11, 3), (12, 2), (13, 4), (14, 4), (15, 1)):
        hline(bell, 2, 13, y, STEEL[k])
    hline(bell, 5, 7, 14, STEEL[6])
    reg("rocket_nozzle_bell", bell)
    inside = cap(STEEL)
    frame(inside, 4, 4, 11, 11, STEEL[6], STEEL[2])
    frame(inside, 5, 5, 10, 10, C[1], C[4])
    rect(inside, 6, 6, 9, 9, STEEL[0])
    reg("rocket_nozzle_inside", inside)
    for stage in ("empty", "uncured", "cured"):
        stripes = skin()
        cap_tile = cap()
        frame(cap_tile, 4, 4, 11, 11, STEEL[1], STEEL[4])
        rect(cap_tile, 5, 5, 10, 10, STEEL[0])
        if stage == "empty":
            frame(stripes, 5, 4, 10, 10, D[2], D[6])
            rect(stripes, 6, 5, 9, 9, STEEL[2])
            hline(stripes, 6, 9, 9, STEEL[4])
        elif stage == "uncured":
            for y, k in ((5, 5), (6, 4), (7, 3), (8, 4), (9, 2)):
                hline(stripes, 2, 13, y, C[k])
            stamp(stripes, 6, 5, ("6766", "5565", "4654", "5543", "3422"), R.nit)
            stamp(cap_tile, 5, 5, ("445543", "566554", "655444", "554434", "443434", "333232"), R.nit)
        else:
            for y in (3, 9):
                hline(stripes, 2, 13, y, STEEL[4])
                hline(stripes, 2, 13, y+1, STEEL[2])
                hline(stripes, 2, 13, y+2, STEEL[1])
            stamp(stripes, 6, 6, ("...6", "6.65", ".55."), G)
            bevel(cap_tile, 4, 4, 11, 11, STEEL, 3)
            frame(cap_tile, 6, 6, 9, 9, STEEL[1], STEEL[5])
        reg("solid_rocket_motor_" + stage, stripes)
        reg("solid_rocket_motor_top_" + stage, cap_tile)


def plume(name, cold):
    # Two crossed, double-sided sprites. Short, staggered tongues keep the tip clear of the tile edge.
    strip = new(16, 16*6)
    for i in range(6):
        im = new()
        widths = (3, 4, 4, 5, 4, 4, 3, 3, 2, 2, 2, 1, 1, 1, 0, 0)
        for y, width in enumerate(widths):
            if y > 10 and i%3 == 1:
                width = max(0, width-1)
            mid = 8 + (0, 1, 0, 0, -1, 0)[(i+y//4)%6] * int(y>=5)
            for x in range(mid-width, mid+width):
                d = abs(x+.5-mid)
                n = max(1, min(6, 7-int(d*3/width+y/3)))
                if (x+i*2-y) % 8 == 0:
                    n = min(6, n+1)
                c = L[n] if cold and y < 4 and n <= 5 else R.glow[n]
                put(im, x, y, c[:3]+(min(250, 270-13*y + (18 if d<1 else -35)),))
        for x, y in ((5, 10), (10, 12)):
            put(im, x, y+i%3, R.glow[4][:3]+(146-i*19,))
        strip.paste(im, (0, i*16))
    reg(name, strip, {"animation": {"frametime": 2, "interpolate": True}})


def build():
    structure()
    colours()
    vessels()
    plume("engine_flame", True)
    plume("motor_flame", False)
