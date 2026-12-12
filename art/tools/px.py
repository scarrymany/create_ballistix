"""Small pixel-art toolkit used by every Ballistix texture generator.

Everything is drawn from the ramps in art/palettes/ballistix_*.gpl (plus a few Create reference ramps for parts that
must match Create, e.g. brass trim). No pixels are copied from Create or vanilla.
"""
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
PAL_DIR = os.path.join(HERE, "..", "palettes")


def _load(name):
    cols = []
    with open(os.path.join(PAL_DIR, name + ".gpl")) as f:
        for line in f:
            parts = line.split()
            if len(parts) >= 3 and all(p.isdigit() for p in parts[:3]):
                cols.append(tuple(int(p) for p in parts[:3]) + (255,))
    return cols


class Ramps:
    dur = _load("ballistix_duralumin")       # 9
    tun = _load("ballistix_tungsten")        # 9
    wolf = _load("ballistix_wolframite")     # 8
    baux = _load("ballistix_bauxite")        # 9
    nit = _load("ballistix_nitre")           # 8
    hy = _load("ballistix_hazard_yellow")    # 6
    hd = _load("ballistix_hazard_dark")      # 4
    red = _load("ballistix_rocket_red")      # 7
    fuel = _load("ballistix_rocket_fuel")    # 7
    prop = _load("ballistix_propellant")     # 7
    glow = _load("ballistix_glow")           # 7
    circ = _load("ballistix_circuit")        # 7
    brass = _load("create_brass")
    andesite = _load("create_andesite")
    iron = _load("create_iron")
    # Dark plank inset for casings (our own values, in the warm brown range Create uses for casing wood).
    wood = [(0x33, 0x20, 0x0f, 255), (0x3d, 0x27, 0x13, 255), (0x48, 0x2f, 0x17, 255), (0x53, 0x38, 0x1c, 255),
            (0x5f, 0x42, 0x22, 255), (0x6d, 0x4d, 0x29, 255), (0x7c, 0x5a, 0x31, 255), (0x8a, 0x66, 0x39, 255)]


R = Ramps
CLEAR = (0, 0, 0, 0)


def new(w=16, h=16, fill=CLEAR):
    return Image.new("RGBA", (w, h), fill)


def rng(seed):
    return random.Random(seed)


def put(img, x, y, c):
    if 0 <= x < img.width and 0 <= y < img.height and c is not None:
        img.putpixel((x, y), c)


def get(img, x, y):
    return img.getpixel((x, y))


def rect(img, x0, y0, x1, y1, c):
    """Inclusive rectangle fill."""
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(img, x, y, c)


def hline(img, x0, x1, y, c):
    rect(img, x0, y, x1, y, c)


def vline(img, x, y0, y1, c):
    rect(img, x, y0, x, y1, c)


def bevel(img, x0, y0, x1, y1, ramp, i, light=2, dark=2, fill=True):
    """Panel with lit top/left edge and shaded bottom/right edge (light from the top-left)."""
    n = len(ramp)
    if fill:
        rect(img, x0, y0, x1, y1, ramp[i])
    hline(img, x0, x1, y0, ramp[min(n - 1, i + light)])
    vline(img, x0, y0, y1, ramp[min(n - 1, i + light - 1 if light > 1 else i + light)])
    hline(img, x0, x1, y1, ramp[max(0, i - dark)])
    vline(img, x1, y0 + 1, y1, ramp[max(0, i - dark + 1 if dark > 1 else i - dark)])
    put(img, x1, y0, ramp[i])
    put(img, x0, y1, ramp[i])


def frame(img, x0, y0, x1, y1, lit, shade, corner=None):
    hline(img, x0, x1, y0, lit)
    vline(img, x0, y0, y1, lit)
    hline(img, x0, x1, y1, shade)
    vline(img, x1, y0, y1, shade)
    if corner is not None:
        put(img, x1, y0, corner)
        put(img, x0, y1, corner)


def clusters(img, x0, y0, x1, y1, cols, count, seed, size=(2, 4), mask=None, wrap=False):
    """Clustered noise: `count` blobs of 2-4 px in the given colours (never salt-and-pepper)."""
    r = rng(seed)
    w, h = x1 - x0 + 1, y1 - y0 + 1
    for _ in range(count):
        c = r.choice(cols)
        cx, cy = r.randrange(w), r.randrange(h)
        n = r.randint(*size)
        pts = [(cx, cy)]
        while len(pts) < n:
            px_, py_ = r.choice(pts)
            dx, dy = r.choice(((1, 0), (-1, 0), (0, 1), (0, -1)))
            p = (px_ + dx, py_ + dy)
            if not wrap and not (0 <= p[0] < w and 0 <= p[1] < h):
                continue
            pts.append(p)
        for (px_, py_) in pts:
            x, y = x0 + px_ % w if wrap else x0 + px_, y0 + py_ % h if wrap else y0 + py_
            if mask is None or mask(x, y):
                put(img, x, y, c)


def rivet(img, x, y, ramp, i=None):
    """1 px light + 1 px dark diagonal pair."""
    n = len(ramp)
    i = n // 2 if i is None else i
    put(img, x, y, ramp[min(n - 1, i + 3)])
    put(img, x + 1, y + 1, ramp[max(0, i - 3)])


def seam_h(img, x0, x1, y, ramp, i):
    hline(img, x0, x1, y, ramp[max(0, i - 3)])
    hline(img, x0, x1, y + 1, ramp[min(len(ramp) - 1, i + 1)])


def seam_v(img, x, y0, y1, ramp, i):
    vline(img, x, y0, y1, ramp[max(0, i - 3)])
    vline(img, x + 1, y0, y1, ramp[min(len(ramp) - 1, i + 1)])


def hazard(img, x0, y0, x1, y1, phase=0, width=3, slope=1):
    """45 degree hazard bands: 3 px yellow / 3 px dark. Yellow uses a 3 step ramp, dark a 2 step ramp."""
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            k = (x + slope * y + phase) % (2 * width)
            if k < width:
                c = R.hy[4] if k == 0 else R.hy[3] if k < width - 1 else R.hy[2]
            else:
                c = R.hd[2] if k == width else R.hd[1]
            put(img, x, y, c)


def soft(img, x0, y0, x1, y1, ramp, idx, seed, spread=1, blobs=None, size=(2, 5), mask=None):
    """Create-style stone/metal grain: base tone with soft blobs one step lighter and darker (never salt-and-pepper)."""
    rect(img, x0, y0, x1, y1, ramp[idx]) if mask is None else None
    w, h = x1 - x0 + 1, y1 - y0 + 1
    n = blobs if blobs is not None else max(4, w * h // 9)
    cols = []
    for k in range(1, spread + 1):
        if idx - k >= 0:
            cols.append(ramp[idx - k])
        if idx + k < len(ramp):
            cols.append(ramp[idx + k])
    clusters(img, x0, y0, x1, y1, cols, n, seed, size, mask=mask, wrap=(w == 16 and h == 16))


def lerp(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(4))


def shade(c, f):
    return tuple(max(0, min(255, int(c[i] * f))) for i in range(3)) + (c[3],)


def paste(dst, src, x=0, y=0):
    dst.alpha_composite(src, (x, y))


def flip_h(img):
    return img.transpose(Image.FLIP_LEFT_RIGHT)


def flip_v(img):
    return img.transpose(Image.FLIP_TOP_BOTTOM)


def rot90(img, k=1):
    out = img
    for _ in range(k % 4):
        out = out.transpose(Image.ROTATE_270)
    return out


def outline(img, ramp_dark, lit=None):
    """Item outline: dark on the bottom/right, `lit` on the top/left of the silhouette."""
    w, h = img.size
    src = img.copy()
    out = img.copy()
    for y in range(h):
        for x in range(w):
            if src.getpixel((x, y))[3] != 0:
                continue
            n = {(dx, dy): (0 <= x + dx < w and 0 <= y + dy < h and src.getpixel((x + dx, y + dy))[3] != 0)
                 for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))}
            if n[(-1, 0)] or n[(0, -1)]:
                out.putpixel((x, y), ramp_dark)
            elif n[(1, 0)] or n[(0, 1)]:
                out.putpixel((x, y), lit if lit is not None else ramp_dark)
    return out


def scale(img, k):
    return img.resize((img.width * k, img.height * k), Image.NEAREST)


def save(img, path, mcmeta=None):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    # Different Pillow/zlib builds can encode the very same pixels differently.
    # Leave an unchanged file byte-for-byte intact, including hand-reviewed source PNGs.
    same = False
    if os.path.isfile(path):
        with Image.open(path) as old:
            same = (old.mode == img.mode and old.size == img.size and old.tobytes() == img.tobytes())
    if not same:
        img.save(path)
    if mcmeta is not None:
        import json
        from pathlib import Path
        meta = Path(str(path) + ".mcmeta")
        content = json.dumps(mcmeta, indent=2) + "\n"
        if not meta.is_file() or meta.read_text(encoding="utf-8") != content:
            meta.write_text(content, encoding="utf-8")


# ------------------------------------------------------------------ connected textures

def ct_contexts():
    """Every context of the 8 neighbours (corner flags only matter when both edges connect)."""
    import itertools
    for up, down, left, right in itertools.product((False, True), repeat=4):
        for tl, tr, bl, br in itertools.product((False, True), repeat=4):
            if (tl and not (up and left)) or (tr and not (up and right)) or \
                    (bl and not (down and left)) or (br and not (down and right)):
                continue
            yield dict(up=up, down=down, left=left, right=right, topLeft=tl, topRight=tr,
                       bottomLeft=bl, bottomRight=br)


def omni_index(c):
    """Port of Create's AllCTTypes.OMNIDIRECTIONAL.getTextureIndex (MIT)."""
    tile_x = tile_y = 0
    borders = (not c["up"]) + (not c["down"]) + (not c["left"]) + (not c["right"])
    if c["up"]:
        tile_x += 1
    if c["down"]:
        tile_x += 2
    if c["left"]:
        tile_y += 1
    if c["right"]:
        tile_y += 2
    if borders == 0:
        if c["topRight"]:
            tile_x += 1
        if c["topLeft"]:
            tile_x += 2
        if c["bottomRight"]:
            tile_y += 2
        if c["bottomLeft"]:
            tile_y += 1
    if borders == 1:
        if not c["right"] and (c["topLeft"] or c["bottomLeft"]):
            tile_y = 4
            tile_x = -1 + c["bottomLeft"] + c["topLeft"] * 2
        if not c["left"] and (c["topRight"] or c["bottomRight"]):
            tile_y = 5
            tile_x = -1 + c["bottomRight"] + c["topRight"] * 2
        if not c["down"] and (c["topLeft"] or c["topRight"]):
            tile_y = 6
            tile_x = -1 + c["topLeft"] + c["topRight"] * 2
        if not c["up"] and (c["bottomLeft"] or c["bottomRight"]):
            tile_y = 7
            tile_x = -1 + c["bottomLeft"] + c["bottomRight"] * 2
    if borders == 2:
        if (c["up"] and c["left"] and c["topLeft"]) or (c["down"] and c["left"] and c["bottomLeft"]) or \
                (c["up"] and c["right"] and c["topRight"]) or (c["down"] and c["right"] and c["bottomRight"]):
            tile_x += 3
    return tile_x + 8 * tile_y


def ct_sheet(kind, tile, size=16):
    """Build a connected sheet. kind: 'omni' (8x8), 'horizontal' or 'vertical' (2x2). tile(ctx) -> 16x16 image."""
    if kind == "omni":
        sheet = new(size * 8, size * 8)
        done = set()
        for c in ct_contexts():
            i = omni_index(c)
            if i in done or not 0 <= i < 64:
                continue
            done.add(i)
            sheet.paste(tile(c), ((i % 8) * size, (i // 8) * size))
        return sheet
    sheet = new(size * 2, size * 2)
    for a in (False, True):
        for b in (False, True):
            if kind == "horizontal":
                c = dict(up=False, down=False, left=b, right=a, topLeft=False, topRight=False, bottomLeft=False,
                         bottomRight=False)
                i = (1 if a else 0) + (2 if b else 0)
            else:
                c = dict(up=a, down=b, left=False, right=False, topLeft=False, topRight=False, bottomLeft=False,
                         bottomRight=False)
                i = (1 if a else 0) + (2 if b else 0)
            sheet.paste(tile(c), ((i % 2) * size, (i // 2) * size))
    return sheet


NO_CT = dict(up=False, down=False, left=False, right=False, topLeft=False, topRight=False, bottomLeft=False,
             bottomRight=False)


def edge_distance(c, x, y, size=16):
    """Distance from (x,y) to the nearest open (unconnected) edge or inner corner notch, and that edge's side.

    Returns (d, side) with side in {'up','down','left','right'}; d is large when no border is near.
    """
    best = (99, None)
    s = size - 1
    for side, d in (("up", y), ("down", s - y), ("left", x), ("right", s - x)):
        if not c[side] and d < best[0]:
            best = (d, side)
    # inner corner notches: both edges connected but the diagonal is not
    for corner, (ex, ey), sides in (("topLeft", (0, 0), ("up", "left")), ("topRight", (s, 0), ("up", "right")),
                                     ("bottomLeft", (0, s), ("down", "left")),
                                     ("bottomRight", (s, s), ("down", "right"))):
        if c[sides[0]] and c[sides[1]] and not c[corner]:
            d = max(abs(x - ex), abs(y - ey))
            if d < best[0]:
                # the notch reads as an inner corner: shade it like the side facing the light the other way
                dx, dy = abs(x - ex), abs(y - ey)
                side = sides[0] if dy >= dx else sides[1]
                # a notch's visible edge faces inward: swap lit/shaded
                flip = {"up": "down", "down": "up", "left": "right", "right": "left"}[side]
                best = (d, flip)
    return best
