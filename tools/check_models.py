"""Geometry checks for every generated block/item model.

  grid      element corners off the 0.5 px grid
  uv        invalid face rotations, empty rectangles or projections outside the texture
  zfight    two faces on the same plane, facing the same way, overlapping (they flicker in game);
            elements textured only with #overlay are left out (ore overlays)
  clip      a face of one element lying inside another element's volume while still visible (clipping seam)
  float     elements that touch nothing else in the model (parts that hang in the air)
  mirror    models listed in SYMMETRIC whose elements do not mirror across x=8 and z=8
Rotated elements use a separating axis test, including rescale and coplanar faces.
Usage: python3 tools/check_models.py [--quiet]
Exit code 1 if anything is found.
"""
import json, os, sys, math, itertools

HERE = os.path.dirname(os.path.abspath(__file__))
MODELS = os.path.join(HERE, "..", "src", "main", "resources", "assets", "create_ballistix", "models")
EPS = 1e-4

# segments are drawn as a stack and must look the same from every side
SYMMETRIC = {"block/nose_cone", "block/guidance_module", "block/he_warhead", "block/incendiary_warhead",
             "block/cluster_warhead", "block/bunker_buster_warhead", "block/mining_charge_warhead",
             "block/liquid_fuel_tank", "block/liquid_rocket_engine", "block/fin_section", "block/stage_separator",
             "block/solid_rocket_motor_empty", "block/solid_rocket_motor_uncured", "block/solid_rocket_motor_cured"}
# the porthole sits on the front only: mirrored across x=8, not z=8
FRONT_ONLY = {"block/guidance_module"}
# separate pieces are fine here (partials moved by a renderer, glow overlays)
ALLOW_FLOAT = {"block/telemetry_receiver/light", "block/nozzle_lathe/spindle"}
FACE_AXIS = {"north": (2, -1), "south": (2, 1), "west": (0, -1), "east": (0, 1), "down": (1, -1), "up": (1, 1)}


def dot(a, b):
    return sum(x * y for x, y in zip(a, b))


def cross(a, b):
    return tuple(a[i] * b[j] - a[j] * b[i] for i, j in ((1, 2), (2, 0), (0, 1)))


def oriented(e):
    """World centre, unit axes and half-extents, including the model baker's rescale flag."""
    r = e.get("rotation", {})
    a = math.radians(r.get("angle", 0))
    ca, sa = math.cos(a), math.sin(a)
    k = "xyz".index(r.get("axis", "x"))
    u, v = (k + 1) % 3, (k + 2) % 3
    basis = [[int(i == j) for j in range(3)] for i in range(3)]
    basis[u][u], basis[u][v] = ca, sa
    basis[v][v], basis[v][u] = ca, -sa
    scale = [1 / ca if r.get("rescale") and i != k else 1 for i in range(3)]
    pivot = r.get("origin", [0] * 3)
    lo, hi = e["from"], e["to"]
    offset = [((x + y) / 2 - p) * s for x, y, p, s in zip(lo, hi, pivot, scale)]
    center = [p + dot(col, offset) for p, col in zip(pivot, zip(*basis))]
    half = [(y - x) * s / 2 for x, y, s in zip(lo, hi, scale)]
    return center, basis, half


def gap(a, b, directions=None):
    """Separating axis test for two boxes, or a pair of coplanar face rectangles."""
    ac, aa, ah = a
    bc, ba, bh = b
    delta = [x - y for x, y in zip(ac, bc)]
    if directions is None:
        directions = aa + ba + [cross(x, y) for x in aa for y in ba]
    closest = -math.inf
    for direction in directions:
        length = math.sqrt(dot(direction, direction))
        if length < EPS:
            continue
        d = abs(dot(delta, direction))
        for axis, extent in zip(aa + ba, ah + bh):
            d -= abs(dot(axis, direction)) * extent
        closest = max(closest, d / length)
        if closest > EPS:
            break
    return closest


def panels(e, box):
    center, axes, half = box
    for face in e["faces"]:
        dim, sign = FACE_AXIS[face]
        normal = [v * sign for v in axes[dim]]
        mid = [x + n * half[dim] for x, n in zip(center, normal)]
        plane = [i for i in range(3) if i != dim]
        yield face, normal, (mid, [axes[i] for i in plane], [half[i] for i in plane])


def inset_end(e, box, host):
    """An open-ended strut may enter a body only if the whole cap is hidden inside it."""
    center, axes, half = box
    origin, basis, radii = host
    for name in FACE_AXIS.keys() - e["faces"].keys():
        axis, sign = FACE_AXIS[name]
        offset = [x - y + sign * half[axis] * v for x, y, v in zip(center, origin, axes[axis])]
        # Compare the projection of the entire rectangle with each of the six host planes.
        for normal, limit in zip(basis, radii):
            radius = sum(abs(dot(a, normal)) * h for i, (a, h) in enumerate(zip(axes, half)) if i != axis)
            if abs(dot(offset, normal)) + radius >= limit - EPS:
                break
        else:
            return True
    return False


def rotated_checks(a, b, elements, boxes):
    distance = gap(boxes[a], boxes[b])
    if distance > EPS:
        return
    ea, eb = elements[a], elements[b]
    for fa, normal, r in panels(ea, boxes[a]):
        for fb, n, s in panels(eb, boxes[b]):
            if dot(normal, n) < 1 - EPS or abs(dot(normal, r[0]) - dot(normal, s[0])) > EPS:
                continue
            if gap(r, s, r[1] + s[1]) < -EPS:
                yield f"zfight: {a} {fa} and {b} {fb} share a face plane"
    if distance < -EPS and not inset_end(ea, boxes[a], boxes[b]) and not inset_end(eb, boxes[b], boxes[a]):
        yield f"clip: {a} {ea.get('name')} and {b} {eb.get('name')} overlap by {-distance:.3f} px"


def overlap_2d(r1, r2):
    return max(0, min(r1[1], r2[1]) - max(r1[0], r2[0])) * max(0, min(r1[3], r2[3]) - max(r1[2], r2[2]))


def faces(e):
    f, t = e["from"], e["to"]
    out = []
    for name in e.get("faces", {}):
        ax, sgn = FACE_AXIS[name]
        u, v = [k for k in range(3) if k != ax]
        coord = t[ax] if sgn > 0 else f[ax]
        out.append((name, ax, sgn, coord, (f[u], t[u], f[v], t[v])))
    return out


def check(name, m):
    els = m.get("elements")
    if not els:
        return []
    hits = []
    for i, e in enumerate(els):
        for side, face in e["faces"].items():
            uv = face.get("uv")
            if uv is not None:
                if min(uv) < 0 or max(uv) > 16 or uv[0] == uv[2] or uv[1] == uv[3]:
                    hits.append(f"uv: element {i} {side} has {uv}")
            else:
                axis, sign = FACE_AXIS[side]
                if any(e["from"][j] < 0 or e["to"][j] > 16 for j in range(3) if j != axis):
                    hits.append(f"uv: element {i} {side} projects outside 0..16")
            if face.get("rotation", 0) not in (0, 90, 180, 270):
                hits.append(f"uv: element {i} {side} has invalid face rotation")
        for c in e["from"] + e["to"]:
            if abs(c * 2 - round(c * 2)) > EPS:
                hits.append(f"grid: element {i} has {c}")
                break
    # an overlay (ore spots over stone) is drawn on purpose over its base: cutout, same plane, depth test LEQUAL
    overlay = lambda e: all(f.get("texture") == "#overlay" for f in e["faces"].values())
    flat = [i for i, e in enumerate(els) if (not e.get("rotation") or not e["rotation"].get("angle"))
            and not overlay(e)]
    for a, b in itertools.combinations(flat, 2):
        ea, eb = els[a], els[b]
        for (na, ax, s, c, ra) in faces(ea):
            for (nb, bx, sb, cb, rb) in faces(eb):
                if ax == bx and s == sb and abs(c - cb) < EPS and overlap_2d(ra, rb) > EPS:
                    hits.append(f"zfight: elements {a} and {b} share the {na} face plane at {c}")
        for (x, y) in ((ea, eb), (eb, ea)):
            fx, tx = x["from"], x["to"]
            fy, ty = y["from"], y["to"]
            for (n, ax, s, c, r) in faces(x):
                u, v = [k for k in range(3) if k != ax]
                inside = fy[ax] + EPS < c < ty[ax] - EPS
                if inside and overlap_2d(r, (fy[u], ty[u], fy[v], ty[v])) > EPS:
                    # only a clip if the face sticks out of the other box (part in, part out)
                    fully = fy[u] <= r[0] + EPS and r[1] <= ty[u] + EPS and fy[v] <= r[2] + EPS and r[3] <= ty[v] + EPS
                    if not fully:
                        ia, ib = els.index(x), els.index(y)
                        hits.append(f"clip: {n} face of element {ia} cuts through element {ib}")
    boxes = [oriented(e) for e in els]
    for a, b in itertools.combinations(range(len(els)), 2):
        if (a not in flat or b not in flat) and not overlay(els[a]) and not overlay(els[b]):
            hits.extend(rotated_checks(a, b, els, boxes))
    if name not in ALLOW_FLOAT and len(els) > 1:
        seen, stack = {0}, [0]
        while stack:
            k = stack.pop()
            for j in range(len(els)):
                if j not in seen and gap(boxes[k], boxes[j]) <= EPS:
                    seen.add(j)
                    stack.append(j)
        loose = sorted(set(range(len(els))) - seen)
        if loose:
            hits.append(f"float: elements {loose} touch nothing connected to element 0")
    if name in SYMMETRIC:
        def key(e, mx, mz):
            f, t = e["from"], e["to"]
            xs = sorted((16 - f[0], 16 - t[0])) if mx else [f[0], t[0]]
            zs = sorted((16 - f[2], 16 - t[2])) if mz else [f[2], t[2]]
            r = e.get("rotation") or {}
            ang = r.get("angle", 0)
            ax = r.get("axis")
            if (mx and ax == "z") or (mz and ax == "x"):
                ang = -ang
            if mx and mz and ax == "y":
                pass
            elif (mx or mz) and ax == "y":
                ang = -ang
            return (round(xs[0], 3), round(f[1], 3), round(zs[0], 3), round(xs[1], 3), round(t[1], 3), round(zs[1], 3),
                    ax or "", round(ang, 2))
        base = sorted(key(e, False, False) for e in els)
        for mx, mz in ((True, False),) + (() if name in FRONT_ONLY else ((False, True),)):
            if sorted(key(e, mx, mz) for e in els) != base:
                hits.append(f"mirror: not symmetric across {'x=8' if mx else 'z=8'}")
    return hits


def main():
    quiet = "--quiet" in sys.argv
    total = 0
    count = 0
    for root, _, files in os.walk(MODELS):
        for fn in sorted(files):
            if not fn.endswith(".json"):
                continue
            p = os.path.join(root, fn)
            name = os.path.relpath(p, MODELS)[:-5].replace(os.sep, "/")
            with open(p, encoding="utf-8") as model_file:
                hits = check(name, json.load(model_file))
            count += 1
            # dedupe
            hits = list(dict.fromkeys(hits))
            if hits:
                total += len(hits)
                print(name)
                for h in hits[: (5 if quiet else 999)]:
                    print("   ", h)
    if not count:
        sys.exit("No model files found. Generate the visual resources first.")
    print(f"{count} model files, {total} problems")
    sys.exit(1 if total else 0)


if __name__ == "__main__":
    main()
