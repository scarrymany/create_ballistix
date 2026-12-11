"""Isometric preview renderer for block/item model JSON (preview only, not shipped).

Resolves create_ballistix models from src/main/resources, create: models/textures from the local
reference copy (git-ignored), vanilla parents from small built-ins and vanilla textures as flat stand-ins.
"""
import json, math, os, random
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.join(HERE, "..")
OURS = os.path.join(REPO, "src", "main", "resources", "assets", "create_ballistix")
CREATE = os.path.join(REPO, "reference", "create_assets")

BUILTIN = {
    "minecraft:block/block": {},
    "minecraft:block/cube": {"elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {
        f: {"texture": "#" + f} for f in ("down", "up", "north", "south", "west", "east")}}]},
    "minecraft:block/cube_all": {"parent": "minecraft:block/cube", "textures": {
        f: "#all" for f in ("particle", "down", "up", "north", "south", "west", "east")}},
    "minecraft:block/cube_column": {"parent": "minecraft:block/cube", "textures": {
        "particle": "#side", "down": "#end", "up": "#end", "north": "#side", "south": "#side", "west": "#side",
        "east": "#side"}},
    "minecraft:item/generated": {"generated": True},
    "minecraft:item/handheld": {"generated": True},
    "neoforge:item/bucket": {"generated": True},
}
VANILLA_TINT = {"stone": (125, 125, 125), "deepslate": (77, 77, 82), "deepslate_top": (80, 80, 84),
                "sandstone": (216, 203, 155), "sandstone_top": (222, 210, 165), "sandstone_bottom": (214, 200, 150),
                "stripped_dark_oak_log_top": (96, 76, 49), "red_concrete": (142, 33, 33),
                "orange_concrete": (224, 97, 1), "yellow_concrete": (241, 175, 21), "blue_concrete": (45, 47, 143),
                "brown_concrete": (96, 60, 32), "lime_concrete": (94, 168, 24)}
_tex_cache = {}


def norm(rl, kind):
    if ":" not in rl:
        rl = "minecraft:" + rl
    ns, path = rl.split(":", 1)
    return ns, path


def load_model(rl):
    if ":" not in rl:
        rl = "minecraft:" + rl
    if rl in BUILTIN:
        return dict(BUILTIN[rl])
    ns, path = rl.split(":", 1)
    base = {"create_ballistix": OURS, "create": CREATE}.get(ns)
    if base is None:
        raise FileNotFoundError(rl)
    for cand in (os.path.join(base, "models", path + ".json"),):
        if os.path.exists(cand):
            return json.load(open(cand))
    raise FileNotFoundError(rl)


def resolve(rl):
    """Returns (elements, textures dict, generated flag)."""
    m = load_model(rl)
    textures = dict(m.get("textures", {}))
    elements = m.get("elements")
    generated = m.get("generated", False)
    parent = m.get("parent")
    if m.get("loader") == "neoforge:fluid_container":
        generated = True
    while parent:
        pm = load_model(parent)
        for k, v in pm.get("textures", {}).items():
            textures.setdefault(k, v)
        if elements is None:
            elements = pm.get("elements")
        generated = generated or pm.get("generated", False)
        if elements is None and parent.startswith("create_ballistix:") and "elements" not in pm:
            pass
        parent = pm.get("parent")
    return elements or [], textures, generated


def tex_ref(textures, key, depth=0):
    v = textures.get(key.lstrip("#"))
    if v is None or depth > 10:
        return None
    if v.startswith("#"):
        return tex_ref(textures, v, depth + 1)
    return v


def load_tex(rl):
    if rl in _tex_cache:
        return _tex_cache[rl]
    if ":" not in rl:
        rl = "minecraft:" + rl
    ns, path = rl.split(":", 1)
    img = None
    if ns in ("create_ballistix", "create"):
        base = OURS if ns == "create_ballistix" else CREATE
        p = os.path.join(base, "textures", path + ".png")
        if os.path.exists(p):
            img = Image.open(p).convert("RGBA")
            if img.height > img.width:  # animated strip: first frame
                img = img.crop((0, 0, img.width, img.width))
    if img is None:
        name = path.split("/")[-1]
        c = VANILLA_TINT.get(name, (200, 0, 200))
        rnd = random.Random(name)
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                d = rnd.randint(-12, 12)
                img.putpixel((x, y), tuple(max(0, min(255, ch + d)) for ch in c) + (255,))
    _tex_cache[rl] = img
    return img


def auto_uv(face, f, t):
    x0, y0, z0 = f
    x1, y1, z1 = t
    return {"down": [x0, 16 - z1, x1, 16 - z0], "up": [x0, z0, x1, z1],
            "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0], "south": [x0, 16 - y1, x1, 16 - y0],
            "west": [z0, 16 - y1, z1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0]}[face]


def face_point(face, f, t, s, u):
    x0, y0, z0 = f
    x1, y1, z1 = t
    dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
    return {"north": (x1 - s * dx, y1 - u * dy, z0), "south": (x0 + s * dx, y1 - u * dy, z1),
            "west": (x0, y1 - u * dy, z0 + s * dz), "east": (x1, y1 - u * dy, z1 - s * dz),
            "up": (x0 + s * dx, y1, z0 + u * dz), "down": (x0 + s * dx, y0, z1 - u * dz)}[face]


NORMALS = {"north": (0, 0, -1), "south": (0, 0, 1), "west": (-1, 0, 0), "east": (1, 0, 0), "up": (0, 1, 0),
           "down": (0, -1, 0)}
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}


def rot_point(p, axis, ang, origin):
    a = math.radians(ang)
    c, s = math.cos(a), math.sin(a)
    x, y, z = (p[i] - origin[i] for i in range(3))
    if axis == "x":
        y, z = y * c - z * s, y * s + z * c
    elif axis == "y":
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + origin[0], y + origin[1], z + origin[2])


def state_rot(p, xr, yr):
    # blockstate rotation: x first, then y; both clockwise looking from +axis... matches MC (y: north->east)
    if xr:
        p = rot_point(p, "x", -xr, (8, 8, 8))
    if yr:
        p = rot_point(p, "y", -yr, (8, 8, 8))
    return p


def quads_for(rl, offset=(0, 0, 0), xr=0, yr=0, extra=None):
    elements, textures, generated = resolve(rl)
    out = []
    for e in elements:
        f, t = e["from"], e["to"]
        r = e.get("rotation")
        for face, fd in e["faces"].items():
            tr = tex_ref(textures, fd["texture"])
            if tr is None:
                continue
            img = load_tex(tr)
            uv = fd.get("uv") or auto_uv(face, f, t)
            rotn = fd.get("rotation", 0)
            u0, v0, u1, v1 = uv
            nu = max(1, int(round(abs(u1 - u0))))
            nv = max(1, int(round(abs(v1 - v0))))
            sc = img.width / 16.0
            n = NORMALS[face]
            if r:
                n = rot_point(n, r["axis"], r["angle"], (0, 0, 0))
            if xr:
                n = rot_point(n, "x", -xr, (0, 0, 0))
            if yr:
                n = rot_point(n, "y", -yr, (0, 0, 0))
            if n[1] > 0.5:
                light = 1.0
            elif n[1] < -0.5:
                light = 0.5
            elif abs(n[2]) >= abs(n[0]):
                light = 0.8
            else:
                light = 0.62
            if e.get("shade") is False:
                light = 1.0
            for i in range(nu):
                for j in range(nv):
                    s0, s1 = i / nu, (i + 1) / nu
                    w0, w1 = j / nv, (j + 1) / nv
                    sm, wm = (s0 + s1) / 2, (w0 + w1) / 2
                    ss, ww = sm, wm
                    for _ in range(rotn // 90):
                        ss, ww = ww, 1 - ss
                    uu = u0 + (u1 - u0) * ss
                    vv = v0 + (v1 - v0) * ww
                    px = min(img.width - 1, max(0, int(uu * sc)))
                    py = min(img.height - 1, max(0, int(vv * sc)))
                    col = img.getpixel((px, py))
                    if col[3] < 128:
                        continue
                    pts = []
                    for (a, bb) in ((s0, w0), (s1, w0), (s1, w1), (s0, w1)):
                        p = face_point(face, f, t, a, bb)
                        if r:
                            p = rot_point(p, r["axis"], r["angle"], r["origin"])
                        p = state_rot(p, xr, yr)
                        p = (p[0] + offset[0] * 16, p[1] + offset[1] * 16, p[2] + offset[2] * 16)
                        pts.append(p)
                    if extra:
                        pts = [extra(p) for p in pts]
                    out.append((pts, tuple(int(ch * light) for ch in col[:3]) + (255,)))
    return out, generated, textures


def project(p, scale):
    c30, s30 = math.cos(math.radians(30)), math.sin(math.radians(30))
    x, y, z = p
    return ((x - z) * c30 * scale, (-y + (x + z) * s30) * scale)


def render(parts, size=256, pad=10):
    """parts: list of (model rl, offset (bx,by,bz), xr, yr). Returns an RGBA image."""
    quads = []
    for part in parts:
        rl, off = part[0], part[1]
        xr = part[2] if len(part) > 2 else 0
        yr = part[3] if len(part) > 3 else 0
        q, generated, textures = quads_for(rl, off, xr, yr)
        if generated and not q:
            img = load_tex(tex_ref(textures, "layer0") or "minecraft:missing").resize((size - 2 * pad,) * 2,
                                                                                         Image.NEAREST)
            out = Image.new("RGBA", (size, size))
            out.alpha_composite(img, (pad, pad))
            return out
        quads += q
    if not quads:
        return Image.new("RGBA", (size, size))
    # painter's algorithm on the quad centroid along the view direction (camera at +x +y +z)
    def depth(q):
        pts = q[0]
        return sum(p[0] + p[1] + p[2] for p in pts) / 4
    quads.sort(key=depth)
    pts2 = [project(p, 1) for q in quads for p in q[0]]
    minx = min(p[0] for p in pts2); maxx = max(p[0] for p in pts2)
    miny = min(p[1] for p in pts2); maxy = max(p[1] for p in pts2)
    scale = (size - 2 * pad) / max(maxx - minx, maxy - miny)
    ox = pad + ((size - 2 * pad) - (maxx - minx) * scale) / 2 - minx * scale
    oy = pad + ((size - 2 * pad) - (maxy - miny) * scale) / 2 - miny * scale
    SS = 2
    img = Image.new("RGBA", (size * SS, size * SS))
    d = ImageDraw.Draw(img)
    for pts, col in quads:
        poly = [((project(p, scale)[0] + ox) * SS, (project(p, scale)[1] + oy) * SS) for p in pts]
        d.polygon(poly, fill=col, outline=col)
    return img.resize((size, size), Image.LANCZOS)


def sheet(entries, cols=6, cell=200, title=None, bg=(38, 41, 48)):
    from PIL import ImageFont
    rows = (len(entries) + cols - 1) // cols
    head = 36 if title else 0
    out = Image.new("RGBA", (cols * cell, rows * (cell + 22) + head), bg + (255,))
    d = ImageDraw.Draw(out)
    try:
        font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf", 13)
        tfont = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 20)
    except OSError:
        font = tfont = ImageFont.load_default()
    if title:
        d.text((12, 8), title, fill=(235, 235, 235), font=tfont)
    for i, (label, parts) in enumerate(entries):
        x, y = (i % cols) * cell, (i // cols) * (cell + 22) + head
        im = render(parts, cell)
        out.alpha_composite(im, (x, y))
        w = d.textlength(label, font=font)
        d.text((x + (cell - w) / 2, y + cell + 2), label, fill=(210, 210, 210), font=font)
    return out
