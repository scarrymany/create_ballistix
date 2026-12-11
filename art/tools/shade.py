"""Shading helpers for the second texture pass.

The first pass painted flat fills with a few hand-placed tones, which reads as 2012-era pixel art. Create's own
textures use 12-19 tones per block: every plank, band or panel carries a soft gradient across its width, edges are
bevelled by one or two lighter/darker steps, and grain is layered noise rather than single specks.

So textures here are painted as a 16x16 field of floats (0 = darkest, 1 = lightest) and only then quantised onto a
material ramp that has been stretched to ~14 tones. Everything stays on the material's own ramp, never black.
"""
import math
import random

from PIL import Image


# ------------------------------------------------------------------ ramps

def _lin(c):
    return (c / 255.0) ** 2.2


def _gam(v):
    return int(round(255 * max(0.0, min(1.0, v)) ** (1 / 2.2)))


def stretch(ramp, n=14):
    """Interpolate a dark->light ramp to n tones (in linear light, so mid tones don't go muddy)."""
    pts = [tuple(_lin(ch) for ch in c[:3]) for c in ramp]
    out = []
    for i in range(n):
        t = i / (n - 1) * (len(pts) - 1)
        a = int(math.floor(t))
        b = min(a + 1, len(pts) - 1)
        f = t - a
        out.append(tuple(_gam(pts[a][k] * (1 - f) + pts[b][k] * f) for k in range(3)) + (255,))
    return out


# ------------------------------------------------------------------ fields

class Field:
    def __init__(self, w=16, h=16, v=0.5):
        self.w, self.h = w, h
        self.v = [[v] * w for _ in range(h)]

    def __getitem__(self, xy):
        x, y = xy
        return self.v[y][x]

    def __setitem__(self, xy, val):
        x, y = xy
        if 0 <= x < self.w and 0 <= y < self.h:
            self.v[y][x] = val

    def add(self, x, y, d):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.v[y][x] += d

    def each(self):
        for y in range(self.h):
            for x in range(self.w):
                yield x, y

    def map(self, fn):
        for x, y in self.each():
            self.v[y][x] = fn(x, y, self.v[y][x])
        return self

    def rect_add(self, x0, y0, x1, y1, d):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self.add(x, y, d)

    def rect_set(self, x0, y0, x1, y1, val):
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                self[x, y] = val

    def to_image(self, ramp, mask=None, img=None, dither=0.0, seed=0):
        """Quantise onto ramp. dither adds a tiny ordered jitter so long gradients break into Create-like steps."""
        r = random.Random(seed)
        n = len(ramp)
        img = img or Image.new("RGBA", (self.w, self.h), (0, 0, 0, 0))
        for x, y in self.each():
            if mask is not None and not mask(x, y):
                continue
            v = self.v[y][x]
            if dither:
                v += (BAYER[y % 4][x % 4] - 0.5) * dither + (r.random() - 0.5) * dither * 0.3
            i = int(round(max(0.0, min(1.0, v)) * (n - 1)))
            img.putpixel((x, y), ramp[i])
        return img


BAYER = [[0 / 16, 8 / 16, 2 / 16, 10 / 16], [12 / 16, 4 / 16, 14 / 16, 6 / 16],
         [3 / 16, 11 / 16, 1 / 16, 9 / 16], [15 / 16, 7 / 16, 13 / 16, 5 / 16]]


def value_noise(seed, cells=4, w=16, h=16, tile=True):
    """Tileable smooth value noise in [0, 1], cells = lattice cells across the tile."""
    r = random.Random(seed)
    g = [[r.random() for _ in range(cells)] for _ in range(cells)]
    out = Field(w, h)
    for y in range(h):
        for x in range(w):
            fx, fy = x / w * cells, y / h * cells
            x0, y0 = int(fx), int(fy)
            tx, ty = fx - x0, fy - y0
            tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
            a = g[y0 % cells][x0 % cells]
            b = g[y0 % cells][(x0 + 1) % cells]
            c = g[(y0 + 1) % cells][x0 % cells]
            d = g[(y0 + 1) % cells][(x0 + 1) % cells]
            out[x, y] = (a * (1 - tx) + b * tx) * (1 - ty) + (c * (1 - tx) + d * tx) * ty
    return out


def fbm(seed, octaves=((4, .55), (8, .3), (16, .15)), w=16, h=16):
    out = Field(w, h, 0.0)
    for i, (cells, amp) in enumerate(octaves):
        n = value_noise(seed * 31 + i, cells, w, h)
        for x, y in out.each():
            out.add(x, y, n[x, y] * amp)
    return out


def blend(field, other, amount, centre=0.5):
    for x, y in field.each():
        field.add(x, y, (other[x, y] - centre) * amount)
    return field


# ------------------------------------------------------------------ shading primitives

def cyl(t):
    """Cross-section shade of a rounded strip, t in [0,1] across it: dark edges, lit just left of centre."""
    return 0.5 + 0.5 * math.sin(math.pi * min(1.0, max(0.0, t)) ** 0.85) - 0.5


def bevel_box(f, x0, y0, x1, y1, base, lit=0.18, dark=0.2, inner=True):
    """A raised panel: base fill, lit top/left edge, dark bottom/right edge, a softer second step inside."""
    f.rect_set(x0, y0, x1, y1, base)
    for x in range(x0, x1 + 1):
        f.add(x, y0, lit)
        f.add(x, y1, -dark)
    for y in range(y0 + 1, y1):
        f.add(x0, y, lit * 0.8)
        f.add(x1, y, -dark * 0.8)
    if inner and x1 - x0 > 3 and y1 - y0 > 3:
        for x in range(x0 + 1, x1):
            f.add(x, y0 + 1, lit * 0.35)
            f.add(x, y1 - 1, -dark * 0.35)
        for y in range(y0 + 2, y1 - 1):
            f.add(x0 + 1, y, lit * 0.25)
            f.add(x1 - 1, y, -dark * 0.25)


def recess(f, x0, y0, x1, y1, depth=0.2):
    """A sunken panel: shadow on the top/left rim, light catch on the bottom/right rim."""
    for x in range(x0, x1 + 1):
        f.add(x, y0, -depth)
        f.add(x, y1, depth * 0.6)
    for y in range(y0 + 1, y1):
        f.add(x0, y, -depth * 0.8)
        f.add(x1, y, depth * 0.5)


def vgrad(f, x0, y0, x1, y1, top, bottom):
    for y in range(y0, y1 + 1):
        t = (y - y0) / max(1, y1 - y0)
        for x in range(x0, x1 + 1):
            f.add(x, y, top * (1 - t) + bottom * t)


def hgrad(f, x0, y0, x1, y1, left, right):
    for x in range(x0, x1 + 1):
        t = (x - x0) / max(1, x1 - x0)
        for y in range(y0, y1 + 1):
            f.add(x, y, left * (1 - t) + right * t)


def blobs(seed, ramp_len_hint, area=(0, 0, 15, 15), count=10, size=(2, 5)):
    """Return a list of blob pixel sets (rough discs), for ore chunks and stone lumps."""
    r = random.Random(seed)
    x0, y0, x1, y1 = area
    out = []
    for _ in range(count):
        cx, cy = r.uniform(x0, x1), r.uniform(y0, y1)
        rad = r.uniform(*size) / 2
        px = set()
        for y in range(int(cy - rad) - 1, int(cy + rad) + 2):
            for x in range(int(cx - rad) - 1, int(cx + rad) + 2):
                dx, dy = x + .5 - cx, y + .5 - cy
                wob = 0.75 + 0.5 * r.random()
                if dx * dx + dy * dy <= rad * rad * wob:
                    px.add((x, y))
        out.append((cx, cy, rad, px))
    return out
