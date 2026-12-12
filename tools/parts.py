"""Geometry used by the assembled models, in sixteenths of a block.

The default mapping is a continuous projection. Small stamped parts can take a rectangular
patch from a sprite, with a separate patch for each face. No UVs extend past the atlas tile.
"""
from mdl import FACES, b, el, model

SIDES = ("north", "east", "south", "west")
FLOOR = {"down": "down"}

# Material names are local keys, paths are references to the installed dependency.
STOCK = {
    "iron": "create:block/industrial_iron_block", "plate": "create:block/industrial_iron_block_top",
    "dark": "create:block/dark_metal_block", "alloy": "create:block/andesite_block",
    "axis": "create:block/axis", "cap": "create:block/axis_top", "gear": "create:block/gearbox",
    "casing": "create:block/andesite_casing", "brasscase": "create:block/brass_casing",
    "copper": "create:block/copper_casing", "brass": "create:block/brass_block",
    "zinc": "create:block/zinc_block", "railway": "create:block/railway_casing",
    "dur": b("duralumin_block"), "rim": b("duralumin_casing"), "gun": b("tungsten_block"),
    "shell": b("tungsten_casing"), "edge": b("workshop_trim"), "paint": b("workshop_enamel"),
    "tube": b("rocket_pipe"), "seam": b("rocket_band"),
}


def in_hand(yaw=-10, pitch=-6, scale=.37, x=-1, y=2, z=-.5):
    # Minecraft mirrors X and yaw on the off hand. Give both hands the south-facing side.
    first = {"rotation": [pitch, yaw, 0], "translation": [x, y, z], "scale": [scale] * 3}
    return {"firstperson_righthand": first, "firstperson_lefthand": first}


def view(scale=.625, y=0, yaw=45, pitch=30, x=0, held=None):
    """Show the south-facing controls. The vanilla block transform looks at the back."""
    gui = {"rotation": [pitch, yaw, 0], "translation": [x, y, 0], "scale": [scale] * 3}
    return {"gui": gui, **(in_hand() if held is None else held)}


def _range(a, z):
    size = min(16, z - a)
    start = min(max(0, a), 16 - size)
    return start, start + size


def projection(face, lo, hi):
    x, y, z = lo
    X, Y, Z = hi
    u, v = {
        "north": ((16 - X, 16 - x), (16 - Y, 16 - y)),
        "south": ((x, X), (16 - Y, 16 - y)),
        "west": ((z, Z), (16 - Y, 16 - y)),
        "east": ((16 - Z, 16 - z), (16 - Y, 16 - y)),
        "up": ((x, X), (z, Z)),
        "down": ((x, X), (16 - Z, 16 - z)),
    }[face]
    u0, u1 = _range(*u)
    v0, v1 = _range(*v)
    return [u0, v0, u1, v1]


def box(name, lo, hi, material, *, top=None, bottom=None, front=None, back=None, ends=None,
        drop=(), only=FACES, rot=None, uv=None, shade=None, cull=None):
    """A named component. 'front' is south, 'ends' are east and west. UV rectangles use 0..16."""
    keys = dict.fromkeys(only, material)
    for side, key in zip(("up", "down", "south", "north", "east", "west"),
                         (top, bottom, front, back, ends, ends)):
        if key and side in keys:
            keys[side] = key
    faces = {f: "#" + key for f, key in keys.items() if key and f not in drop}
    mapping = dict(uv) if isinstance(uv, dict) else dict.fromkeys(faces, uv) if uv else {}
    if min(lo) < 0 or max(hi) > 16:
        for face in faces:
            mapping.setdefault(face, projection(face, lo, hi))
    return el(lo, hi, faces, rot=rot, name=name, uv=mapping, shade=shade, cull=cull)


def _hidden(e, face, solids):
    # Subtract the footprints of touching cuboids. Even a half-pixel strip left
    # exposed at a stepped joint means the face has to stay.
    axis, plus = {"west": (0, False), "east": (0, True), "down": (1, False),
                  "up": (1, True), "north": (2, False), "south": (2, True)}[face]
    at = e["to" if plus else "from"][axis]
    u, v = [i for i in range(3) if i != axis]
    free = [(e["from"][u], e["from"][v], e["to"][u], e["to"][v])]
    for other in solids:
        if other is e or other.get("rotation") != e.get("rotation"):
            continue
        if other["from" if plus else "to"][axis] != at:
            continue
        lo, hi = other["from"], other["to"]
        remain = []
        for x, y, X, Y in free:
            a, b = max(x, lo[u]), max(y, lo[v])
            c, d = min(X, hi[u]), min(Y, hi[v])
            if a >= c or b >= d:
                remain.append((x, y, X, Y))
                continue
            if a > x:
                remain.append((x, y, a, Y))
            if c < X:
                remain.append((c, y, X, Y))
            if b > y:
                remain.append((a, y, c, b))
            if d < Y:
                remain.append((a, d, c, Y))
        if not remain:
            return True
        free = remain
    return False


def mesh(elements, particle, *, paints=None, display=None, layer=None, trim=True):
    """Build one rigid assembly. Renderers assemble moving groups independently."""
    if trim:
        elements = [dict(e, faces={f: d for f, d in e["faces"].items() if not _hidden(e, f, elements)})
                    for e in elements]
        elements = [e for e in elements if e["faces"]]
    keys = {fd["texture"][1:] for e in elements for fd in e["faces"].values()}
    material = {**STOCK, **(paints or {})}

    def path(key):
        value = material.get(key, key)
        return value if ":" in value else b(value)

    tex = {k: path(k) for k in sorted(keys)}
    tex["particle"] = path(particle)
    return model(tex, elements, render_type=layer, extra={"display": display} if display else None)


def raised(elements, height):
    """Move a block level into a multi-storey item without re-projecting the UVs."""
    from copy import deepcopy
    out = deepcopy(elements)
    for e in out:
        for face, data in e["faces"].items():
            data.setdefault("uv", projection(face, e["from"], e["to"]))
            data.pop("cullface", None)
        for bound in ("from", "to"):
            e[bound][1] += height
        if "rotation" in e:
            e["rotation"]["origin"][1] += height
    return out
