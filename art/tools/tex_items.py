"""Editable inventory art. Each character is one texel on the native 16 x 16 grid.

Numbers are material values from shadow to reflection. The letters are hardware,
glass, contact pads and pilot lights. Dots stay transparent, including the cut-outs.
"""
from px import CLEAR, R, new
from palettes import BRASS

T = {}

CONTACTS = dict(zip("abcde", [rgb + (255,) for rgb in (BRASS[i] for i in (0, 2, 4, 5, 7))]))
GLASS = dict(zip("ijklm", [(22, 45, 56, 255), (31, 86, 101, 255), (51, 152, 165, 255),
                          (113, 225, 211, 255), (232, 255, 226, 255)]))
LAMP = dict(zip("rst", (R.red[1], R.red[5], (255, 161, 111, 255))))
STEEL = dict(zip("uvwxy", (R.dur[i] for i in (0, 2, 4, 6, 8))))


def sprite(ramp, x, y, drawing):
    palette = {".": CLEAR, **dict(enumerate(ramp)), **CONTACTS, **GLASS, **LAMP, **STEEL}
    im = new()
    for row, pixels in enumerate(drawing.strip().splitlines()):
        for col, code in enumerate(pixels.strip()):
            if not (0 <= x + col < 16 and 0 <= y + row < 16):
                raise ValueError(f"Out of bounds in row {row}: {pixels}")
            im.putpixel((x + col, y + row), palette[int(code) if code.isdigit() else code])
    return im


def circuits():
    # The unfinished carrier has an open socket, two exposed tails and no instrument.
    return sprite(R.circ, 1, 2, """
        .......2222...
        .....2256441..
        ...2255432110.
        ..25421...0310
        .25410....ca20
        24610...bda210
        15430..aba10..
        01354acb10.ba.
        .00154323bda..
        ...013221a....
        .....00110....
        .......00.....
    """), sprite(R.circ, 1, 1, """
        ........ab....
        ......23edba..
        ....2355ba421.
        ...35cdeedc310
        .235dbijjjbc30
        254cbjmlkkib20
        14edbjllkjiba0
        0143cbjjiiaba0
        .0a43dcbabca10
        .bda54cdcc3ts0
        ..abda54321r0.
        ....abda1100..
        ......ab00....
    """)


def build():
    incomplete, finished = circuits()
    T["item/incomplete_guidance_circuit"] = (incomplete, None)
    T["item/guidance_circuit"] = (finished, None)
    for metal, ramp in (("duralumin", R.dur), ("tungsten", R.tun)):
        T["item/" + metal + "_ingot"] = (ingot(ramp, metal == "tungsten"), None)
        T["item/" + metal + "_nugget"] = (nugget(ramp, metal == "tungsten"), None)
    T["item/duralumin_sheet"] = (sprite(R.dur, 1, 3, """
        ........43....
        .....445763...
        ..4457788863..
        .578887766663.
        48877666667542
        26766667754110
        .25867754100..
        ..25754100....
        ...23100......
        ....00........
    """), None)
    T["item/raw_wolframite"] = (sprite(R.wolf, 1, 2, """
        .....3322.....
        ...35677521...
        ..357665541...
        ..4665431122..
        .244321236652.
        34321245777521
        25634565543210
        14776533211310
        .2554322454210
        ..13214654310.
        ...011243100..
        ......110.....
    """), None)
    T["item/crushed_raw_wolframite"] = (sprite(R.wolf, 1, 4, """
        .....321......
        ....57652.32..
        ..213541.3751.
        .3763110235421
        27752133211110
        2452367641.32.
        .1103675314721
        ....2442103510
        .....010...0..
    """), None)
    T["item/nitre"] = (sprite(R.nit, 1, 1, """
        .......2......
        ......273.....
        .....17653....
        ..23.27653.3..
        .275317643375.
        .3765275427642
        ..275175237542
        .225435323542.
        2752133123420.
        176535653110..
        .1441764320...
        ..01264310....
        .....010......
    """), None)
    T["item/rocket_nozzle_blank"] = (sprite(R.tun, 2, 2, """
        ...344443...
        .3567887652.
        467742124653
        357631013453
        246665555432
        132345444311
        236211123321
        246333322431
        245432222321
        134432222210
        .0123222110.
        ...000000...
    """), None)
    T["item/rocket_nozzle"] = (sprite(R.tun, 1, 1, """
        .....bbbb.....
        ....cdedcc....
        ....bdbabc....
        ....2bccb1....
        ....367432....
        ...34654321...
        ...56754321...
        ..4587543221..
        ..4677543221..
        .347765432321.
        36755433345641
        25011111110231
        .134555544320.
        ...00000000...
    """), None)
    T["item/rocket_scrap"] = (sprite(R.tun, 1, 2, """
        .........uv...
        ..2uv...vxvu..
        .4yxw0..vwvu..
        .3xwvuuvwvuu..
        ..vvv3wxv21...
        .rtssrvv1acdba
        rtssrxv2adbbcb
        rsruxwv2ac..bb
        .ruyxwuv3abbba
        .14wvu3xxvu11.
        ..011225vu0...
        .....0000.....
    """), None)
    T["item/target_designator"] = (sprite(R.tun, 1, 1, """
        ..........bbb.
        ........4cdedb
        .......xwblmlc
        ......xyvblkjb
        ....345vw4bba.
        ...5xyv32u10..
        ..63wx3210....
        .4ts35410.....
        .35r3210......
        .124530.......
        ..3wv1........
        .4xw10........
        .3510.........
        ..00..........
    """), None)


def ingot(ramp, stamped):
    # Three planes. A broken reflection follows the rolled edge, with a graphite maker's stamp.
    art = sprite(ramp, 1, 2, """
        ........3331..
        ......3457652.
        ....3456788762
        ..346788777653
        .4788777653331
        36887765333231
        25677533322221
        14666222332210
        1356422332100.
        .1243232100...
        ..0111100.....
        ....000.......
    """)
    if stamped:
        for x, y, level in ((8, 4, 4), (9, 4, 3), (7, 5, 3), (8, 5, 6), (9, 5, 7)):
            art.putpixel((x, y), ramp[level])
    return art


def nugget(ramp, stamped):
    if stamped:
        return sprite(ramp, 4, 4, """
            ...331..
            .357642.
            46875431
            25654321
            13542210
            .123210.
            ..0100..
        """)
    return sprite(ramp, 4, 4, """
        ....33..
        ..35762.
        .4688762
        35776542
        24554431
        .1334210
        ..0210..
        ...00...
    """)
