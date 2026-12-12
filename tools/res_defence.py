"""Independent moving groups keep the pivots from the client renderers."""
from mdl import HORIZONTAL, b, entry, variants, y_south
from parts import FLOOR, box, in_hand, mesh, view


def miniature(x=8, y=8, z=8, tilt=None):
    def part(name, lo, hi, mat, **kw):
        def offset(p):
            return (p[0]+x, p[1]+y, p[2]+z)
        return box(name, offset(lo), offset(hi), mat, rot=tilt, **kw)

    wrap = {face: [3, 7, 12, 9] for face in ("east", "west")}
    wrap.update({face: [7, 3, 9, 12] for face in ("up", "down")})
    return [
        part("end", (-1, -1, -6.5), (1, 1, -5), "iron", back="gun"),
        part("body", (-1, -1, -5), (1, 1, 4), "interceptor_shell", uv=wrap),
        part("cap", (-1, -1, 4), (1, 1, 6), "paint", front="paint"),
        part("tip", (-.5, -.5, 6), (.5, .5, 7), "brass"),
        part("left tab", (-2, -.5, -6), (-1, .5, -3), "iron", top="paint"),
        part("right tab", (1, -.5, -6), (2, .5, -3), "iron", top="paint"),
    ]


def interceptor():
    display = view(1.22, 0, 45, -37, held=in_hand(37, 14, .58, y=2.7))
    display["fixed"] = {"rotation": [-34, 53, 0], "scale": [1.1] * 3}
    display["ground"] = {"rotation": [0, 54, 0], "translation": [0, 3, 0], "scale": [.43] * 3}
    for hand in ("right", "left"):
        display[f"thirdperson_{hand}hand"] = {"rotation": [35, 68, 0], "translation": [0, 2, 0], "scale": [.57] * 3}
    name = "interceptor_launcher/missile"
    return {"block/" + name: mesh(miniature(), "dur"),
            "item/interceptor": {"parent": b(name), "display": display}}


def launcher():
    # Turret and rack turn separately. The lower rim clears the rear edge all the way
    # through its travel. The visual cassette carries four instances of the same miniature.
    base = [
        box("plinth", (1, 0, 1), (15, 3, 15), "rim", top="plate", bottom="gear", cull=FLOOR),
    ]
    turret = [box("table", (0, 3, 3), (16, 4, 13), "iron", top="plate")]
    for x in (0, 14.5):
        turret.append(box("cheek", (x, 4, 6), (x+1.5, 13, 10), "iron", ends="launcher_cheek"))
    tilt = (-22.5, "x", (8, 11, 8))

    def rack(rot=None):
        return [
            box("port side", (1.5, 7.5, 3), (2.5, 14.5, 13), "edge", ends="rim", rot=rot),
            box("starboard side", (13.5, 7.5, 3), (14.5, 14.5, 13), "edge", ends="rim", rot=rot),
            box("rear", (1.5, 7.5, 2.5), (14.5, 14.5, 3), "gun", back="launcher_cover", rot=rot),
            box("cover", (2.5, 13.5, 3), (13.5, 14.5, 13), "iron", top="launcher_cover", rot=rot),
            box("shelf", (2.5, 10.5, 3), (13.5, 11.5, 13), "iron", front="edge", rot=rot),
            box("floor", (2.5, 7.5, 3), (13.5, 8.5, 13), "gun", front="edge", rot=rot),
            box("separator", (7.5, 8.5, 3), (8.5, 10.5, 13), "iron", rot=rot),
            box("separator", (7.5, 11.5, 3), (8.5, 13.5, 13), "iron", rot=rot),
        ]

    item = base + turret + rack(tilt)
    for x in (5, 11):
        for y in (9.5, 12.5):
            item.extend(miniature(x, y, 10, tilt))
    return {"block/interceptor_launcher/block": mesh(base, "rim"),
            "block/interceptor_launcher/turret": mesh(turret, "iron"),
            "block/interceptor_launcher/rack": mesh(rack(), "iron"),
            "item/interceptor_launcher": mesh(item, "rim", display=view(.63, -.22, 36, 26))}


def console():
    # The renderer projects its live scope on z = 9.032, (x,y) = (8,12), diameter 7.
    out = {}
    for folder, picture in (("block", "scope"), ("item", "scope_item")):
        body = [
            box("foot", (2, 0, 2), (14, 1, 14), "iron", cull=FLOOR),
            box("pedestal", (3, 1, 3), (13, 5, 13), "copper", bottom="plate"),
            box("console", (1, 5, 1), (15, 7, 15), "iron", top="scope_dials"),
            box("cradle", (3, 7, 2), (13, 8, 9), "brass"),
            box("picture tube", (3, 8, 2), (13, 16, 9), "shell", front=picture, back="computer_back", top="gun"),
            box("bezel brow", (4, 16, 5), (12, 17, 10), "brass", top="brasscase"),
            box("dial", (9, 7, 10), (13, 8, 14), "tube", top="copper"),
            box("selector", (3, 7, 11), (7, 8, 13), "paint"),
        ]
        for x in (2, 13):
            body.append(box("ring clamp", (x, 7, 4), (x+1, 15, 10), "brass", ends="brasscase"))
        out[folder + "/air_defence_console"] = mesh(body, "iron", display=view(.68, -.2, 31, 25))
    return out


def jammer():
    body = [
        box("socket", (1, 0, 1), (15, 5, 15), "rim", bottom="gear", cull=FLOOR),
        box("deck", (0, 5, 0), (16, 6, 16), "iron", top="plate"),
        box("winding", (4, 6, 4), (12, 12, 12), "jammer_coil"),
        box("clamp", (3, 12, 3), (13, 13, 13), "iron", top="plate"),
        box("insulator", (5, 13, 5), (11, 15, 11), "dur", top="rim"),
        box("stud", (6, 15, 6), (10, 16, 10), "brass"),
    ]
    for x in (1, 12):
        for z in (1, 12):
            body.extend([
                box("sleeve", (x, 6, z), (x+3, 9, z+3), "gun"),
                box("whip", (x+1, 9, z+1), (x+2, 16, z+2), "dur"),
            ])
    return {"block/drone_jammer": mesh(body, "casing", display=view(.647, .22, 38, 26))}


def all_models():
    out = {}
    for f in (interceptor, launcher, console, jammer):
        out.update(f())
    return out


def states(put_state, put_model):
    put_state("interceptor_launcher", variants({"": entry(b("interceptor_launcher/block"))}))
    put_state("decoy_dispenser", variants({"": entry(b("decoy_dispenser"))}))
    put_model("item/decoy_dispenser", {"parent": b("decoy_dispenser")})
    put_state("air_defence_console", variants({f"facing={f}": entry(b("air_defence_console"), y=y_south(f))
                                               for f in HORIZONTAL}))
    put_state("drone_jammer", variants({"": entry(b("drone_jammer"))}))
    put_model("item/drone_jammer", {"parent": b("drone_jammer")})
