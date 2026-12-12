"""Fluids, particles, GUI sheets, the designator scope overlay and the mod logo."""
from PIL import ImageDraw

from px import *

T = {}


def reg(name, img, mcmeta=None):
    T[name] = (img, mcmeta)


def fluid(ramp, viscous=False):
    """Draw moving highlights over a tiled liquid surface. Both loops repeat after 16 frames."""
    still = new(16, 16 * 16)
    flow = new(32, 32 * 16)
    # Broad, slow islands vs thin, broken wave crests. Phase shifts wrap on both axes.
    surface = (
        "4444333334444444", "4333333444445544", "3344434444556554", "3445544445555443",
        "4456554455444433", "4455444444433333", "4444433333333344", "3333333344444444",
        "3333444444455443", "3444445544556543", "4445565544455544", "4444554443444444",
        "3344444433333444", "3333333334444333", "4433344444554444", "4444444444444444",
    ) if viscous else (
        "4433333344444444", "4333344444455444", "3334455544444333", "3445665543333333",
        "4455444433222334", "4443333322334444", "3333223344455544", "3223344555554433",
        "3334445544443333", "3444444433332244", "4444333333223455", "5533322233344556",
        "4432223344455544", "3333444455554433", "3344455544433333", "4445544333344444",
    )
    for f in range(16):
        for y in range(16):
            for x in range(16):
                dx = (x+f+(y//4))%16
                k = int(surface[y][dx])
                if (x-2*f+y)%16 < 3 and (y+f)%8 == 0:
                    k = min(6, k+1)
                put(still, x, y+f*16, ramp[k])
        for y in range(32):
            v = (y-2*f)%32
            for x in range(32):
                # One cell of the moving surface stretches into a short vertical streak.
                u = (x+(0, 1, 1, 0)[v//8] if not viscous else x)
                k = int(surface[u%16][(v//2+(x//4)*4)%16])
                if not viscous and x%8 == 3 and (v+3*x)%16 < 6:
                    k = min(6, k+1)
                put(flow, x, y+32*f, ramp[k])
    return still, flow, {"animation": {"frametime": 3 if viscous else 2, "interpolate": True}}


def bucket(name, ramp, thick):
    # Use the moving fluid itself. Only the silhouette and fixed highlights are drawn here.
    mask, rim = new(), new()
    white = (255, 255, 255, 255)
    rows = [(4, 11), (3, 12), (4, 11)] + ([(4, 7), (5, 7), (5, 6), (5, 6)]
                                               if thick else [(9, 11), (10, 11), (10, 10)])
    for y, (x0, x1) in enumerate(rows, 3):
        hline(mask, x0, x1, y, white)
    hline(rim, 5, 8, 3, ramp[6])
    put(rim, 4, 4, ramp[5])
    put(rim, 11, 3, ramp[3])
    put(rim, 12, 4, ramp[2])
    if thick:
        rect(mask, 9, 6, 10, 6, white)
        hline(rim, 9, 10, 6, ramp[2])
        vline(rim, 5, 6, 8, ramp[6])
        hline(rim, 5, 6, 9, ramp[1])
        vline(rim, 6, 7, 8, ramp[3])
        put(rim, 4, 7, ramp[2])
        put(rim, 7, 7, ramp[3])
    else:
        put(mask, 10, 10, white)
        hline(rim, 4, 8, 5, ramp[2])
        put(rim, 10, 6, ramp[6])
        put(rim, 11, 7, ramp[2])
        put(rim, 10, 10, ramp[3])
    reg("item/" + name + "_bucket_mask", mask)
    reg("item/" + name + "_bucket_rim", rim)


def particles():
    # Large smoke and dust sprites remain shared with Minecraft. These five small lights
    # have deliberately different outlines, even at the end of their lifetimes.
    visuals = {
        "plume_fire": (
            (".34.4...", ".455543.", "35565543", "45666654", "35666543", ".345543.", "..34.3..", "........"),
            ("..3..3..", ".345543.", "..56654.", "34566654", ".456554.", ".34454..", "...3..3.", "........"),
            ("....3...", ".3.454..", "..4554..", ".354554.", "..4544..", "..33.3..", "........", "........"),
            ("........", "..3.....", "...34...", "..3443..", "...43...", ".....3..", "........", "........"),
        ),
        "shock_diamond": (
            ("...55...", "..5665..", ".566665.", "56666665", ".566665.", "..5665..", "...55...", "........"),
            ("........", "...44...", "..4554..", ".456654.", "..4554..", "...44...", "........", "........"),
        ),
        "spark": (
            ("......5.", ".....65.", "....65..", "...64...", "..54....", ".4......", "........", "........"),
            ("........", "........", "....5...", "...65...", "..4.....", "........", "........", "........"),
        ),
        "ember": (
            ("........", "....2...", "...43...", "..3543..", "..242...", "...1....", "........", "........"),
            ("........", "........", "........", "...43...", "...21...", "........", "........", "........"),
        ),
        "curing_glow": (
            ("........", "...22...", "..3443..", ".245542.", ".245542.", "..3443..", "...22...", "........"),
            ("........", "........", "...22...", "..2442..", "..2332..", "...22...", "........", "........"),
        ),
    }
    for name, frames in visuals.items():
        for i, shape in enumerate(frames):
            im = new(8, 8)
            for y, row in enumerate(shape):
                for x, value in enumerate(row):
                    if value != ".":
                        c = R.glow[int(value)]
                        a = min(255, 118 + 26*int(value)) - i*24
                        put(im, x, y, c[:3]+(a,))
            reg(f"particle/{name}_{i}", im)


def gui_panel(w, h, title=18, footer=None, blue=False):
    """Create screens use flat title strips, fine bevels and one-pixel shadows."""
    from workshop import B, D, W
    im = new(256 if w <= 256 else 512, 256)
    dark = (27, 21, 21, 255)
    rect(im, 1, 1, w-2, h-2, W[1])
    for y in range(title, h-1):
        for x in range(2+(y%2), w-2, 2):
            put(im, x, y, (62, 42, 23, 255))
    frame(im, 0, 0, w-1, h-1, dark, dark)
    frame(im, 1, 1, w-2, h-2, W[5], W[0])
    accent = D if blue else B
    rect(im, 1, 1, w-2, title-2, (150, 174, 192, 255) if blue else (227, 181, 101, 255))
    frame(im, 1, 1, w-2, title-2, accent[7], accent[2])
    hline(im, 1, w-2, title-1, dark)
    if footer:
        hline(im, 1, w-2, footer-1, dark)
        rect(im, 1, footer, w-2, h-2, (195, 194, 190, 255))
        frame(im, 1, footer, w-2, h-2, (249, 248, 241, 255), (89, 84, 79, 255))
    return im


def pocket(im, x0, y0, x1, y1, colour=(40, 36, 36, 255)):
    rect(im, x0, y0, x1, y1, colour)
    frame(im, x0-1, y0-1, x1+1, y1+1, (22, 17, 19, 255), (146, 111, 76, 255))


def screen_area(im, x0, y0, x1, y1):
    pocket(im, x0, y0, x1, y1, (14, 38, 31, 255))
    for y in range(y0+1, y1, 2):
        hline(im, x0, x1, y, (15, 45, 38, 255))


def guis():
    from workshop import B, D, T as steel, stamp
    im = gui_panel(220, 166)
    screen_area(im, 7, 22, 212, 95)
    pocket(im, 7, 99, 109, 158)
    pocket(im, 114, 106, 210, 158, steel[3])
    for y in (137, 142, 147):
        hline(im, 16, 99, y, steel[0])
        hline(im, 16, 99, y+1, steel[3])
    reg("gui/launch_controller", im)

    im = gui_panel(256, 202, 14, 176)
    for slot in range(8):
        y = 25 + slot * 19
        rect(im, 20, y, 246, y + 17, steel[3] if slot % 2 else steel[2])
    screen_area(im, 6, 25, 17, 173)
    reg("gui/targeting_computer", im)

    im = gui_panel(256, 200, 18, 183)
    screen_area(im, 8, 23, 165, 180)
    pocket(im, 172, 23, 248, 113)
    for row in range(1, 8):
        hline(im, 173, 247, 23 + row * 11, steel[2])
    pocket(im, 191, 140, 229, 155)
    reg("gui/air_defence_console", im)

    im = gui_panel(230, 150, 23, blue=True)
    pocket(im, 8, 27, 221, 79, (33, 39, 44, 255))
    for y in (40, 53, 66):
        hline(im, 9, 220, y, D[1])
    vline(im, 100, 28, 78, D[1])
    pocket(im, 8, 83, 221, 111)
    reg("gui/drone_dock", im)

    im = gui_panel(276, 214, 23, 188, blue=True)
    screen_area(im, 8, 59, 178, 141)
    pocket(im, 182, 59, 267, 141, (24, 38, 36, 255))
    # The two inner coordinate labels only have four free columns between edit boxes.
    for x, glyph in ((16, ("6.6", "6.6", ".6.", "6.6", "6.6")),
                     (70, ("6.6", "6.6", ".6.", ".6.", ".6.")),
                     (120, ("666", "..6", ".6.", "6..", "666"))):
        stamp(im, x, 173, glyph, B)
    reg("gui/drone_tablet", im)


def scope():
    img = new(256, 256, (0, 0, 0, 255))
    d = ImageDraw.Draw(img)
    d.ellipse((8, 8, 247, 247), fill=(0, 0, 0, 0))
    d.ellipse((8, 8, 247, 247), outline=(20, 24, 30, 255), width=6)
    # Keep the existing clear aperture. Only the metal rim and its tabs are painted.
    from workshop import B, D
    d.arc((8, 8, 247, 247), 118, 298, fill=D[4], width=2)
    d.arc((8, 8, 247, 247), 298, 478, fill=D[1], width=2)
    d.ellipse((11, 11, 244, 244), outline=D[2], width=1)
    for x, y in ((128, 10), (128, 245), (10, 128), (245, 128)):
        d.rectangle((x-2, y-2, x+2, y+2), fill=B[2])
        d.rectangle((x-1, y-1, x+1, y+1), fill=B[5])
    red = R.red[5]
    for (x0, y0, x1, y1) in ((127, 30, 128, 110), (127, 146, 128, 226), (30, 127, 110, 128), (146, 127, 226, 128)):
        d.rectangle((x0, y0, x1, y1), fill=(10, 10, 10, 220))
    for i in range(1, 6):  # range ticks
        d.rectangle((122, 128 + i * 16, 133, 128 + i * 16), fill=(10, 10, 10, 220))
    d.rectangle((126, 126, 129, 129), fill=red)
    reg("misc/designator_scope", img)


def logo():
    img = new(128, 128, (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    # Preserve the published logo independently of the in-game metal palette.
    du = {3: "#85827b", 5: "#afaca3", 6: "#c4c1b7", 7: "#d9d6cc"}
    r, g = R.red, R.glow
    # rocket silhouette over a launch arc
    d.ellipse((6, 6, 121, 121), fill="#383233", outline=du[6], width=4)
    d.arc((18, 30, 150, 170), 200, 280, fill=R.hy[3], width=5)
    d.polygon([(64, 14), (78, 36), (50, 36)], fill=r[4])
    d.rectangle((50, 36, 78, 88), fill=du[5])
    d.rectangle((50, 36, 55, 88), fill=du[7])
    d.rectangle((73, 36, 78, 88), fill=du[3])
    d.rectangle((50, 52, 78, 58), fill=r[4])
    d.polygon([(50, 70), (36, 92), (50, 88)], fill=r[3])
    d.polygon([(78, 70), (92, 92), (78, 88)], fill=r[3])
    d.polygon([(54, 88), (74, 88), (64, 118)], fill=g[4])
    d.polygon([(58, 88), (70, 88), (64, 108)], fill=g[6])
    reg("_logo", img)


def build():
    s, f, m = fluid(R.fuel)
    reg("block/rocket_fuel_still", s, m)
    reg("block/rocket_fuel_flow", f, m)
    s, f, m = fluid(R.prop, viscous=True)
    reg("block/propellant_slurry_still", s, m)
    reg("block/propellant_slurry_flow", f, m)
    bucket("rocket_fuel", R.fuel, False)
    bucket("propellant_slurry", R.prop, True)
    particles()
    guis()
    scope()
    logo()
