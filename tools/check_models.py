"""Geometry checks for every generated block/item model.

  grid      element corners off the 0.5 px grid
  zfight    two faces on the same plane, facing the same way, overlapping (they flicker in game);
            elements textured only with #overlay are left out (ore overlays)
  clip      a face of one element lying inside another element's volume while still visible (clipping seam)
  float     elements that touch nothing else in the model (parts that hang in the air)
  mirror    models listed in SYMMETRIC whose elements do not mirror across x=8 and z=8
Rotated elements are checked by their rotated bounding box for touching, and skipped for zfight/clip.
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


def rot_box(e):
    f, t = e["from"], e["to"]
    r = e.get("rotation")
    if not r or not r.get("angle"):
        return f, t
    ax = "xyz".index(r["axis"])
    a = math.radians(r["angle"])
    o = r["origin"]
    pts = []
    for c in itertools.product(*zip(f, t)):
        p = [c[i] - o[i] for i in range(3)]
        i, j = [k for k in range(3) if k != ax]
        ca, sa = math.cos(a), math.sin(a)
        q = list(p)
        q[i], q[j] = p[i] * ca - p[j] * sa, p[i] * sa + p[j] * ca
        pts.append([q[k] + o[k] for k in range(3)])
    return [min(p[k] for p in pts) for k in range(3)], [max(p[k] for p in pts) for k in range(3)]


def touches(a, b, tol=0.01):
    (af, at), (bf, bt) = a, b
    return all(af[k] <= bt[k] + tol and bf[k] <= at[k] + tol for k in range(3))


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
    if name not in ALLOW_FLOAT and len(els) > 1:
        boxes = [rot_box(e) for e in els]
        seen, stack = {0}, [0]
        while stack:
            k = stack.pop()
            for j in range(len(els)):
                if j not in seen and touches(boxes[k], boxes[j]):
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
    for root, _, files in os.walk(MODELS):
        for fn in sorted(files):
            if not fn.endswith(".json"):
                continue
            p = os.path.join(root, fn)
            name = os.path.relpath(p, MODELS)[:-5].replace(os.sep, "/")
            hits = check(name, json.load(open(p)))
            # dedupe
            hits = list(dict.fromkeys(hits))
            if hits:
                total += len(hits)
                print(name)
                for h in hits[: (5 if quiet else 999)]:
                    print("   ", h)
    print(f"{total} problems")
    sys.exit(1 if total else 0)


if __name__ == "__main__":
    main()
