"""Previews of the packed rocket item: in a slot, in third person (both hands) and in first person.

Follows Minecraft's own transform chain, so the display transforms in res_models.PACKED_ROCKET_DISPLAY can be
tuned here without a game client:
  GUI          translate(8,8) scale(16,-16,16) -> display -> translate(-.5) -> renderer
  third person entity flip -> arm pivot -> arm rotation -> rotX(-90) rotY(180) translate(+-1/16,.125,-.625)
               -> display (mirrored for the left hand) -> translate(-.5) -> renderer
  first person translate(+-.56,-.52,-.72) -> display -> translate(-.5) -> renderer
The renderer part copies PackedRocketItemRenderer: centre the stack, scale it to at most 3 blocks.
Usage: python3 tools/preview_held.py OUT_DIR
"""
import math, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from PIL import Image, ImageDraw
import preview
from res_models import PACKED_ROCKET_DISPLAY as DISPLAY

LENGTH = 3
SAMPLE = ["liquid_rocket_engine", "fin_section", "liquid_fuel_tank", "liquid_fuel_tank", "guidance_module",
          "he_warhead", "nose_cone"]


# ---------------------------------------------------------------- 4x4 matrices
def mul(a, b):
    return [[sum(a[i][k] * b[k][j] for k in range(4)) for j in range(4)] for i in range(4)]


def chain(*ms):
    out = ms[0]
    for m in ms[1:]:
        out = mul(out, m)
    return out


def T(x, y, z):
    return [[1, 0, 0, x], [0, 1, 0, y], [0, 0, 1, z], [0, 0, 0, 1]]


def S(x, y=None, z=None):
    y = x if y is None else y
    z = x if z is None else z
    return [[x, 0, 0, 0], [0, y, 0, 0], [0, 0, z, 0], [0, 0, 0, 1]]


def R(axis, deg):
    c, s = math.cos(math.radians(deg)), math.sin(math.radians(deg))
    if axis == "x":
        return [[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]]
    if axis == "y":
        return [[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]]
    return [[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]


def app(m, p):
    return tuple(m[i][0] * p[0] + m[i][1] * p[1] + m[i][2] * p[2] + m[i][3] for i in range(3))


def display(ctx, left=False):
    d = DISPLAY[ctx]
    rx, ry, rz = d.get("rotation", [0, 0, 0])
    tx, ty, tz = [v / 16 for v in d.get("translation", [0, 0, 0])]
    if left:  # ItemTransform.apply mirrors these for the left hand
        ry, rz, tx = -ry, -rz, -tx
    # Quaternionf.rotationXYZ(x, y, z) == Rx * Ry * Rz
    return chain(T(tx, ty, tz), R("x", rx), R("y", ry), R("z", rz), S(*d.get("scale", [1, 1, 1])), T(-.5, -.5, -.5))


# ---------------------------------------------------------------- geometry
_rocket = {}


def rocket_quads(stack=SAMPLE, full=False):
    """Quads of the item renderer's output in its own unit-cube space: (points, rgb). In the hands (full) the
    renderer draws the rocket 1:1; elsewhere it fits it into LENGTH blocks."""
    if full not in _rocket:
        up = (0, 1, 0)
        saved = dict(preview.NORMALS)
        for k in preview.NORMALS:  # keep the colours unshaded; light them after the transform
            preview.NORMALS[k] = up
        n = len(stack)
        k = 1 if full else min(1, LENGTH / n)
        inner = chain(T(.5, .5, .5), S(k), T(0, -n / 2, 0))
        out = []
        for i, name in enumerate(stack):
            q, _, _ = preview.quads_for("create_ballistix:block/" + name, (0, i, 0))
            for pts, col in q:
                out.append(([app(inner, (x / 16 - .5, y / 16, z / 16 - .5)) for x, y, z in pts], col[:3]))
        preview.NORMALS.update(saved)
        _rocket[full] = out
    return _rocket[full]


def boxes_quads(m, boxes):
    """Axis-aligned boxes (px, model space) with flat colours, through matrix m."""
    out = []
    for (x0, y0, z0, x1, y1, z1), col in boxes:
        c = [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1),
             (x0, y1, z1)]
        c = [app(m, (x / 16, y / 16, z / 16)) for x, y, z in c]
        for f in ((0, 1, 2, 3), (5, 4, 7, 6), (4, 0, 3, 7), (1, 5, 6, 2), (3, 2, 6, 7), (4, 5, 1, 0)):
            out.append(([c[i] for i in f], col))
    return out


def normal(pts):
    a, b, c = pts[0], pts[1], pts[2]
    u = [b[i] - a[i] for i in range(3)]
    v = [c[i] - a[i] for i in range(3)]
    n = [u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0]]
    ln = math.sqrt(sum(x * x for x in n)) or 1
    return [x / ln for x in n]


L0 = [.2, 1, -.7]
L1 = [-.2, 1, .7]


def shade(col, n, lights=(L0, L1)):
    acc = 0
    for L in lights:
        ln = math.sqrt(sum(x * x for x in L))
        acc += max(0, abs(sum(n[i] * L[i] / ln for i in range(3))))
    f = min(1, acc * .6 + .4)
    return tuple(int(c * f) for c in col)


def draw(quads, view, size, bg, proj, lights=(L0, L1)):
    """view: matrix world->camera (camera looks down -z). proj: camera point -> screen (x, y) or None."""
    items = []
    for pts, col in quads:
        cp = [app(view, p) for p in pts]
        n = normal(pts)
        depth = sum(p[2] for p in cp) / len(cp)
        items.append((depth, cp, shade(col, n, lights)))
    items.sort(key=lambda t: t[0])
    SS = 2
    img = Image.new("RGBA", (size[0] * SS, size[1] * SS), bg)
    d = ImageDraw.Draw(img)
    for _, cp, col in items:
        poly = [proj(p) for p in cp]
        if any(p is None for p in poly):
            continue
        poly = [(x * SS, y * SS) for x, y in poly]
        d.polygon(poly, fill=col, outline=col)
    return img.resize(size, Image.LANCZOS)


# ---------------------------------------------------------------- views
def gui_view(ctx="gui", slots=3, px=12):
    """The slot at the centre of a slots x slots grid, 16 * px pixels each."""
    m = chain(S(1, 1, 1), display(ctx))
    quads = [([app(m, p) for p in pts], col) for pts, col in rocket_quads()]
    cell = 16 * px
    W = cell * slots
    c0 = cell * (slots // 2)
    proj = lambda p: (c0 + (8 + 16 * p[0]) * px, c0 + (8 - 16 * p[1]) * px)
    img = draw(quads, T(0, 0, 0), (W, W), (139, 139, 139, 255), proj,
               lights=([-.4, .8, .7], [.3, .2, .9]))
    d = ImageDraw.Draw(img)
    for i in range(slots):
        for j in range(slots):
            x, y = i * cell, j * cell
            d.rectangle([x, y, x + cell - 1, y + cell - 1], outline=(55, 55, 55, 255), width=2)
    d.rectangle([c0, c0, c0 + cell - 1, c0 + cell - 1], outline=(255, 255, 255, 255), width=3)
    return img


SKIN, SHIRT, PANTS, HAIR, SHOE = (196, 140, 104), (64, 150, 160), (60, 60, 140), (60, 40, 25), (70, 70, 70)


OVERHEAD = -math.degrees(2.8)  # OverheadCarry: both arms straight up


def player_quads(arm_x=OVERHEAD):
    """A plain figure in model space (y down, px) with both arms raised as OverheadCarry poses them."""
    body = [((-4, -8, -4, 4, 0, 4), SKIN), ((-4.2, -8.2, -4.2, 4.2, -6, 4.2), HAIR),
            ((-4, 0, -2, 4, 12, 2), SHIRT),
            ((-3.9, 12, -2, -0.1, 24, 2), PANTS), ((0.1, 12, -2, 3.9, 24, 2), PANTS)]
    q = boxes_quads(S(1), body)
    for side, pivot, box in ((1, (-5, 2, 0), (-3, -2, -2, 1, 10, 2)), (-1, (5, 2, 0), (-1, -2, -2, 3, 10, 2))):
        m = chain(T(pivot[0] / 16, pivot[1] / 16, pivot[2] / 16), R("x", arm_x))
        x0, y0, z0, x1, y1, z1 = box
        q += boxes_quads(m, [((x0, y0, z0, x1, 4, z1), SHIRT), ((x0, 4, z0, x1, y1, z1), SKIN)])
    return q


def hand_matrix(left, arm_x=OVERHEAD):
    pivot = (5, 2, 0) if left else (-5, 2, 0)
    return chain(T(pivot[0] / 16, pivot[1] / 16, 0), R("x", arm_x), R("x", -90), R("y", 180),
                 T((-1 if left else 1) / 16, .125, -.625),
                 display("thirdperson_lefthand" if left else "thirdperson_righthand", left))


def third_person(yaw_cam=35, pitch_cam=12, both=False, size=(420, 420)):
    entity = chain(R("y", 180), S(-1, -1, 1), S(.9375), T(0, -1.501, 0))  # entity at yaw 0 faces +z
    quads = [([app(entity, p) for p in pts], c) for pts, c in player_quads()]
    hands = (False, True) if both else (False,)
    for left in hands:
        m = chain(entity, hand_matrix(left))
        quads += [([app(m, p) for p in pts], c) for pts, c in rocket_quads(full=True)]
    # orbit camera around the player's chest
    view = chain(R("x", pitch_cam), R("y", -yaw_cam), T(0, -1.1, 0))
    allp = [app(view, p) for pts, _ in quads for p in pts]
    xs = [p[0] for p in allp]; ys = [p[1] for p in allp]
    span = max(max(xs) - min(xs), max(ys) - min(ys)) * 1.08
    sc = size[0] / span
    cx, cy = (max(xs) + min(xs)) / 2, (max(ys) + min(ys)) / 2
    proj = lambda p: (size[0] / 2 + (p[0] - cx) * sc, size[1] / 2 - (p[1] - cy) * sc)
    return draw(quads, view, size, (124, 156, 196, 255), proj)


def first_person(size=(480, 270), fov=70):
    f = 1 / math.tan(math.radians(fov / 2))
    m = chain(T(.56, -.52, -.72), display("firstperson_righthand"))
    quads = [([app(m, p) for p in pts], c) for pts, c in rocket_quads(full=True)]
    arm = chain(T(.56, -.52, -.72), T(0, -.35, .3), R("x", -20))
    quads += boxes_quads(arm, [((-2, -2, -2, 2, 10, 2), SKIN)]) if False else []

    def proj(p):
        if p[2] > -0.05:
            return None
        return (size[0] / 2 + f * p[0] / -p[2] * size[1] / 2, size[1] / 2 - f * p[1] / -p[2] * size[1] / 2)
    return draw(quads, T(0, 0, 0), size, (124, 156, 196, 255), proj, lights=([-.3, .8, .5], [.4, .3, .8]))


def main(out):
    os.makedirs(out, exist_ok=True)
    gui_view().save(os.path.join(out, "held_gui.png"))
    third_person().save(os.path.join(out, "held_third_front.png"))
    third_person(yaw_cam=100, pitch_cam=8).save(os.path.join(out, "held_third_side.png"))
    third_person(yaw_cam=-140, pitch_cam=15, both=False).save(os.path.join(out, "held_third_back.png"))
    first_person().save(os.path.join(out, "held_first.png"))


if __name__ == "__main__":
    main(sys.argv[1] if len(sys.argv) > 1 else "/tmp/held")
