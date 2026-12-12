"""Isometric preview renderer for block/item model JSON (preview only, not shipped).

Reads Minecraft and Create resources from local Gradle JARs or CB_REFERENCE/<namespace>_assets.
Missing textures and dynamic items fail explicitly. This orthographic view does not apply GUI transforms,
lighting shaders, block entity renderers or connected-texture logic. Use the client for those.
"""
import json, math, os
from functools import lru_cache
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.join(HERE, "..")
OURS = os.path.join(REPO, "src", "main", "resources", "assets", "create_ballistix")
REF = Path(os.getenv("CB_REFERENCE", Path(REPO) / "reference"))


@lru_cache(None)
def archive(ns):
    cache = Path(os.getenv("GRADLE_USER_HOME", Path.home() / ".gradle")) / "caches"
    props = dict(line.split("=", 1) for line in (Path(REPO) / "gradle.properties").read_text().splitlines()
                 if "=" in line and not line.startswith("#"))
    mc = props["minecraft_version"]
    if ns == "minecraft":
        path = cache / "neoformruntime" / "artifacts" / f"minecraft_{mc}_client.jar"
    elif ns == "create":
        base = cache / "modules-2/files-2.1/com.simibubi.create" / f"create-{mc}" / props["create_version"]
        path = next(base.glob("*/*-slim.jar"), None)
    elif ns == "neoforge":
        base = cache / "modules-2/files-2.1/net.neoforged/neoforge" / props["neo_version"]
        path = next(base.glob("*/*-universal.jar"), None)
    else:
        path = None
    if not path or not path.is_file():
        raise FileNotFoundError(f"Need a local {ns} JAR or CB_REFERENCE/{ns}_assets")
    return ZipFile(path)


def resource(ns, path):
    folder = Path(OURS) if ns == "create_ballistix" else REF / f"{ns}_assets"
    if (folder / path).is_file():
        return (folder / path).read_bytes()
    if ns == "create_ballistix":
        raise FileNotFoundError(f"{ns}:{path}")
    try:
        return archive(ns).read(f"assets/{ns}/{path}")
    except KeyError:
        raise FileNotFoundError(f"{ns}:{path}") from None


BUILTIN = {"minecraft:builtin/generated": {"generated": True}}


_tex_cache = {}


def load_model(rl):
    if ":" not in rl:
        rl = "minecraft:" + rl
    if rl in BUILTIN:
        return dict(BUILTIN[rl])
    ns, path = rl.split(":", 1)
    if path == "builtin/entity":
        raise ValueError(f"{rl} needs an in-game renderer")
    return json.loads(resource(ns, "models/" + path + ".json"))


def resolve(rl):
    """Returns (elements, textures dict, generated flag)."""
    m = load_model(rl)
    textures = dict(m.get("textures", {}))
    elements = m.get("elements")
    generated = m.get("generated", False)
    parent = m.get("parent")
    seen = {rl}
    if m.get("loader") or m.get("children"):
        raise ValueError(f"{rl} needs an in-game renderer")
    while parent:
        if parent in seen:
            raise ValueError(f"Model inheritance cycle at {parent}")
        seen.add(parent)
        pm = load_model(parent)
        if pm.get("loader") or pm.get("children"):
            raise ValueError(f"{parent} needs an in-game renderer")
        for k, v in pm.get("textures", {}).items():
            textures.setdefault(k, v)
        if elements is None:
            elements = pm.get("elements")
        generated = generated or pm.get("generated", False)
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
    img = Image.open(BytesIO(resource(ns, "textures/" + path + ".png"))).convert("RGBA")
    if img.height > img.width:
        try:
            meta = json.loads(resource(ns, "textures/" + path + ".png.mcmeta"))
        except FileNotFoundError:
            meta = {}
        if "animation" in meta:
            img = img.crop((0, 0, img.width, meta["animation"].get("height", img.width)))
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


def rot_point(p, axis, ang, origin, rescale=False):
    a = math.radians(ang)
    c, s = math.cos(a), math.sin(a)
    x, y, z = (p[i] - origin[i] for i in range(3))
    if rescale:
        x, y, z = (v if name == axis else v / c for name, v in zip("xyz", (x, y, z)))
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
            link = fd["texture"]
            tr = tex_ref(textures, link) if link.startswith("#") else link
            if tr is None:
                raise ValueError(f"{rl} has no texture for {fd}")
            img = load_tex(tr)
            uv = fd.get("uv") or auto_uv(face, f, t)
            rotn = fd.get("rotation", 0)
            u0, v0, u1, v1 = uv
            nu = max(1, int(round(abs(u1 - u0) * img.width / 16)))
            nv = max(1, int(round(abs(v1 - v0) * img.height / 16)))
            if rotn in (90, 270):
                nu, nv = nv, nu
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
                    py = min(img.height - 1, max(0, int(vv * img.height / 16.0)))
                    col = img.getpixel((px, py))
                    if col[3] < 128:
                        continue
                    pts = []
                    for (a, bb) in ((s0, w0), (s1, w0), (s1, w1), (s0, w1)):
                        p = face_point(face, f, t, a, bb)
                        if r:
                            p = rot_point(p, r["axis"], r["angle"], r["origin"], r.get("rescale", False))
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
            if "layer0" not in textures:
                raise ValueError(f"{rl} needs an in-game renderer")
            out = Image.new("RGBA", (size, size))
            for layer in range(5):
                name = f"layer{layer}"
                if name in textures:
                    img = load_tex(tex_ref(textures, name))
                    out.alpha_composite(img.resize((size - 2 * pad,) * 2, Image.Resampling.NEAREST), (pad, pad))
            return out
        quads += q
    if not quads:
        raise ValueError(f"No static geometry for {parts}")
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


if __name__ == "__main__":
    import argparse

    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("model", help="Resource ID, e.g. create_ballistix:item/nozzle_lathe")
    parser.add_argument("output", type=Path)
    parser.add_argument("--size", type=int, default=256)
    args = parser.parse_args()
    args.output.parent.mkdir(parents=True, exist_ok=True)
    render([(args.model, (0, 0, 0))], args.size).save(args.output)
