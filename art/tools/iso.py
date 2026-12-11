"""A tiny signed-distance ray marcher that renders item icons straight to 16x16 (or 32x32) pixel art.

Why: Create's item icons are chunky little 3D objects seen from above-front, lit from the top-left, with an
outline in the material's own darkest tone and a bright ridge where two faces meet. Hand-placing those pixels for
every item gave flat, dated icons. Modelling each item as a few primitives and shading by surface normal gives
consistent light and volume, then the result is quantised onto the material's ramp (so it stays pixel art).

Shapes are functions p -> (distance, material). Materials map to ramps in render().
"""
import math

from PIL import Image

from shade import stretch


# ------------------------------------------------------------------ vector helpers

def v(x, y, z):
    return (x, y, z)


def add(a, b):
    return (a[0] + b[0], a[1] + b[1], a[2] + b[2])


def sub(a, b):
    return (a[0] - b[0], a[1] - b[1], a[2] - b[2])


def mul(a, k):
    return (a[0] * k, a[1] * k, a[2] * k)


def dot(a, b):
    return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]


def cross(a, b):
    return (a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0])


def norm(a):
    l = math.sqrt(dot(a, a)) or 1.0
    return (a[0] / l, a[1] / l, a[2] / l)


# ------------------------------------------------------------------ primitives (return float distance)

def box(c, h, r=0.0):
    def f(p):
        q = (abs(p[0] - c[0]) - h[0] + r, abs(p[1] - c[1]) - h[1] + r, abs(p[2] - c[2]) - h[2] + r)
        out = math.sqrt(sum(max(k, 0) ** 2 for k in q))
        return out + min(max(q), 0) - r
    return f


def cyl(c, radius, half, axis=1, r=0.0):
    """Cylinder along axis (0 x, 1 y, 2 z)."""
    def f(p):
        d = sub(p, c)
        a = d[axis]
        rad = math.sqrt(sum(d[i] ** 2 for i in range(3) if i != axis))
        q = (rad - radius + r, abs(a) - half + r)
        return min(max(q[0], q[1]), 0) + math.sqrt(max(q[0], 0) ** 2 + max(q[1], 0) ** 2) - r
    return f


def cone(c, r0, r1, half, axis=1):
    """Truncated cone along axis: radius r0 at -half, r1 at +half (approximate distance, fine for marching)."""
    def f(p):
        d = sub(p, c)
        a = d[axis]
        rad = math.sqrt(sum(d[i] ** 2 for i in range(3) if i != axis))
        t = min(1, max(0, (a + half) / (2 * half)))
        rr = r0 + (r1 - r0) * t
        k = 1 / math.sqrt(1 + ((r1 - r0) / (2 * half)) ** 2)
        return max((rad - rr) * k, abs(a) - half)
    return f


def sphere(c, radius):
    return lambda p: math.sqrt(dot(sub(p, c), sub(p, c))) - radius


def plane(n, d):
    """Half space dot(p, n) <= d is inside."""
    n = norm(n)
    return lambda p: dot(p, n) - d


def union(*fs):
    return lambda p: min(f(p) for f in fs)


def inter(*fs):
    return lambda p: max(f(p) for f in fs)


def diff(a, b):
    return lambda p: max(a(p), -b(p))


def rot(f, axis, deg, about=(0, 0, 0)):
    a = math.radians(-deg)
    ca, sa = math.cos(a), math.sin(a)

    def g(p):
        x, y, z = sub(p, about)
        if axis == 0:
            y, z = y * ca - z * sa, y * sa + z * ca
        elif axis == 1:
            x, z = x * ca + z * sa, -x * sa + z * ca
        else:
            x, y = x * ca - y * sa, x * sa + y * ca
        return f(add((x, y, z), about))
    return g


def move(f, off):
    return lambda p: f(sub(p, off))


class Scene:
    """Union of (distance fn, material) parts."""

    def __init__(self):
        self.parts = []

    def add(self, f, mat):
        self.parts.append((f, mat))
        return self

    def __call__(self, p):
        best, mat = 1e9, None
        for f, m in self.parts:
            d = f(p)
            if d < best:
                best, mat = d, m
        return best, mat


# ------------------------------------------------------------------ camera and render

LIGHT = norm((-0.55, 0.85, 0.45))


def camera(yaw=40, pitch=32):
    y, p = math.radians(yaw), math.radians(pitch)
    eye = (math.sin(y) * math.cos(p), math.sin(p), math.cos(y) * math.cos(p))
    fwd = mul(eye, -1)
    right = norm(cross(fwd, (0, 1, 0)))
    up = cross(right, fwd)
    return eye, fwd, right, up


def render(scene, mats, size=16, span=2.3, yaw=40, pitch=32, outline=True, ridge=True, centre=(0, 0, 0), rim=.0, spec_k=.3):
    """mats: material -> ramp (dark->light list, will be stretched) or (ramp, bias). Returns RGBA image."""
    eye, fwd, right, up = camera(yaw, pitch)
    px = span / size
    hit = [[None] * size for _ in range(size)]
    for j in range(size):
        for i in range(size):
            o = add(centre, add(mul(right, (i + .5 - size / 2) * px), mul(up, (size / 2 - j - .5) * px)))
            o = add(o, mul(eye, 4))
            t = 0.0
            for _ in range(160):
                p = add(o, mul(fwd, t))
                d, m = scene(p)
                if d < 0.002:
                    e = 0.004
                    n = norm((scene(add(p, (e, 0, 0)))[0] - scene(sub(p, (e, 0, 0)))[0],
                              scene(add(p, (0, e, 0)))[0] - scene(sub(p, (0, e, 0)))[0],
                              scene(add(p, (0, 0, e)))[0] - scene(sub(p, (0, 0, e)))[0]))
                    hit[j][i] = (m, n, t)
                    break
                t += max(d, 0.004)
                if t > 9:
                    break
    ramps = {}
    for k, val in mats.items():
        ramp, bias = (val if isinstance(val, tuple) else (val, 0.0))
        ramps[k] = (stretch(list(ramp) + [lift(ramp[-1], .35), lift(ramp[-1], .6)], 12), bias)
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for j in range(size):
        for i in range(size):
            h = hit[j][i]
            if h is None:
                continue
            m, n, t = h
            ramp, bias = ramps[m]
            lam = max(0.0, dot(n, LIGHT))
            refl = sub(mul(n, 2 * dot(n, LIGHT)), LIGHT)
            spec = max(0.0, dot(refl, eye)) ** 10
            # stepped (toon) light: faces read as flat planes like hand-drawn Create icons
            val = 0.12 + 0.72 * (round(lam * 5) / 5) + spec_k * (spec > .35) * .5 + bias
            if rim:
                val += rim * max(0.0, 1 - abs(dot(n, fwd))) ** 2
            # silhouette: an empty neighbour below/right gets the darkest tone, above/left a dark-mid tone
            if outline:
                def empty(a, b):
                    return not (0 <= a < size and 0 <= b < size) or hit[b][a] is None
                if empty(i + 1, j) or empty(i, j + 1):
                    val = min(val, 0.08)
                elif empty(i - 1, j) or empty(i, j - 1):
                    val = min(val, 0.3)
            if ridge and not outline_px(hit, i, j, size):
                # a convex edge between two faces catches light: compare with the neighbour up-left
                o = hit[j - 1][i] if j > 0 else None
                if o is not None and o[0] == m and dot(o[1], n) < 0.8 and dot(n, LIGHT) > dot(o[1], LIGHT) - 0.05 and o[2] > t - 0.05:
                    val += 0.16
                elif o is not None and o[0] != m and o[2] > t + 0.05:
                    val -= 0.08  # contact shadow where one part sits in front of another
            idx = int(round(max(0.0, min(1.0, val)) * (len(ramp) - 1)))
            img.putpixel((i, j), ramp[idx])
    return img


def lift(c, k):
    """Mix a colour toward a warm white (for the extra highlight tones items need)."""
    w = (250, 246, 236)
    return tuple(int(c[i] + (w[i] - c[i]) * k) for i in range(3)) + (255,)


def outline_px(hit, i, j, size):
    for a, b in ((i + 1, j), (i, j + 1), (i - 1, j), (i, j - 1)):
        if not (0 <= a < size and 0 <= b < size) or hit[b][a] is None:
            return True
    return False
