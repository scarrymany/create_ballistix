"""Modular sections and their platform. All measurements are in texture pixels."""
from parts import box, mesh, view

END = "rocket_hull_end"
HULL = "rocket_hull"
BELL = "rocket_nozzle_bell"
SOCKET = "rocket_nozzle_inside"


def shell(layers, cap=END, foot=END):
    """Stack horizontal sections. Each row describes the upper edge, half-width, corner cut and finish.
    End faces stay on the 16 px tile. Internal flats disappear even across a change in panel width.
    """
    out = []
    y0 = 0
    for i, (y1, radius, cut, mat) in enumerate(layers):
        low, high = 8-radius, 8+radius
        hides = []
        for face, j in (("up", i+1), ("down", i-1)):
            if 0 <= j < len(layers):
                _, other, corner, _ = layers[j]
                if other >= radius and other-corner >= radius-cut:
                    hides.append(face)
        panels = [(low+cut, low, high-cut, high)]
        if cut:
            panels.extend([(low, low+cut, low+cut, high-cut), (high-cut, low+cut, high, high-cut)])
        for x, z, X, Z in panels:
            out.append(box(mat, (x, y0, z), (X, y1, Z), mat, top=cap if y1 == 16 else END,
                           bottom=foot if y0 == 0 else END, drop=hides))
        y0 = y1
    assert y0 == 16
    return out


def facets(name, x, X, y, Y, z, Z, mat, **kw):
    """Four repeated vertical accents on the flat parts of a section."""
    return [
        box(name, (x, y, z), (X, Y, Z), mat, **kw),
        box(name, (16-X, y, 16-Z), (16-x, Y, 16-z), mat, **kw),
        box(name, (z, y, 16-X), (Z, Y, 16-x), mat, **kw),
        box(name, (16-Z, y, x), (16-z, Y, X), mat, **kw),
    ]


def module(layers, *, extra=(), cap=END, foot=END, display=None):
    return mesh(shell(layers, cap, foot) + list(extra), HULL, display=display or view(.735, 0, 39, 26))


def panels():
    # Common joint plane, different large-scale rhythms. Avoid pigment as the only distinction.
    return {
        "he_warhead": module([
            (2, 6, 2, "seam"), (4, 5.5, 1.5, HULL), (12, 6, 1, "he_warhead"),
            (15, 5.5, 1.5, HULL), (16, 6, 2, "seam")]),
        "incendiary_warhead": module([
            (2, 6, 2, "seam"), (3, 5, 1, "iron"), (6, 6, 2, "incendiary_warhead"),
            (7, 5, 1, "iron"), (10, 6, 2, "incendiary_warhead"), (11, 5, 1, "iron"),
            (14, 6, 2, "incendiary_warhead"), (15, 5, 1, "iron"), (16, 6, 2, "seam")]),
        "cluster_warhead": module([
            (2, 6, 2, "seam"), (14, 5, 1, "iron"), (16, 6, 2, HULL)],
            extra=[e for x in (4, 7, 10) for e in facets("flute", x, x+2, 2, 14, 13, 14, "cluster_warhead")]),
        "bunker_buster_warhead": module([
            (2, 6, 2, "seam"), (6, 5, 1, HULL), (14, 6, 0, "bunker_buster_warhead"),
            (16, 6, 2, "seam")]),
        "mining_charge_warhead": module([
            (2, 6, 2, "seam"), (14, 5, 0, "casing"), (16, 6, 2, "seam")],
            extra=facets("inset", 3, 13, 3, 13, 13, 14, "mining_charge_warhead")),
        "decoy_dispenser": module([
            (2, 6, 2, "seam"), (4, 6, 1, HULL), (12, 5, 1, "decoy_dispenser"),
            (14, 6, 1, HULL), (16, 6, 2, "seam")],
            extra=facets("copper strip", 4, 12, 6, 8, 13, 14, "tube")),
    }


def motor(stage):
    side = "solid_rocket_motor_" + stage
    top = "solid_rocket_motor_top_" + stage
    layers = [(2, 5, 1, BELL), (4, 4, 1, "iron")]
    if stage == "empty":
        layers += [(14, 5, 1, side), (16, 6, 2, "seam")]
    elif stage == "uncured":
        layers += [(6, 5, 1, HULL), (11, 6, 2, side), (14, 5, 1, HULL), (16, 6, 2, "tube")]
    else:
        layers += [(7, 6, 1, side), (10, 5, 1, side), (14, 6, 1, side), (16, 6, 2, "seam")]
    return module(layers, cap=top, foot=SOCKET)


def segment_models():
    out = panels()
    out["nose_cone"] = module([
        (2, 6, 2, "seam"), (6, 6, 2, "nose_cone"), (9, 5, 2, "nose_cone"),
        (12, 4, 1, HULL), (14, 3, 1, "nose_cone_tip"), (16, 2, 0, "nose_cone_tip")],
        cap="nose_cone_tip", display=view(.784, .3, 39, 23))
    out["guidance_module"] = module([
        (2, 6, 2, "seam"), (14, 5, 1, "guidance_module"), (16, 6, 2, "seam")], extra=[
            box("lens", (4, 4, 13), (12, 12, 14), "brass", front="rocket_window"),
            box("cheek", (1, 4, 6), (3, 12, 10), "edge", ends="rocket_rail"),
            box("cheek", (13, 4, 6), (15, 12, 10), "edge", ends="rocket_rail"),
        ], display=view(.75, 0, 27, 23))
    out["liquid_fuel_tank"] = module([
        (2, 6, 2, "seam"), (14, 5.5, 1.5, "liquid_fuel_tank"), (16, 6, 2, "tube")])
    out["liquid_rocket_engine"] = module([
        (2, 5, 1, BELL), (4, 4, 1, BELL), (6, 3, 0, "iron"), (8, 5, 1, "tube"),
        (14, 6, 2, "liquid_rocket_engine"), (16, 6, 2, "seam")], foot=SOCKET)
    out["stage_separator"] = module([
        (2, 6, 2, "seam"), (5, 5, 1, HULL), (7, 6.5, 1.5, "stage_separator"),
        (9, 4, 0, "iron"), (11, 6.5, 1.5, "stage_separator"), (14, 5, 1, HULL), (16, 6, 2, "seam")])
    out["fin_section"] = module([
        (2, 6, 2, "seam"), (13, 5, 1, HULL), (16, 6, 2, "seam")],
        extra=facets("root", 7, 9, 2, 12, 13, 14, "fin_section_fin")
            + facets("wing", 7, 9, 1, 9, 14, 15, "fin_section_fin")
            + facets("edge", 7, 9, 0, 6, 15, 16, "fin_section_fin"), display=view(.69, 0, 42, 26))
    for stage in ("empty", "uncured", "cured"):
        out["solid_rocket_motor_" + stage] = motor(stage)
    return {"block/" + name: m for name, m in out.items()}


def pad_models():
    out = {}
    for form in ("center", "edge", "corner"):
        top = "launch_pad_" + form
        side = "launch_pad_side"
        full = {s: s for s in ("north", "east", "south", "west", "down")}
        if form == "center":
            # The grate is recessed one pixel. Give the well real sides so it reads from above.
            els = [box("deck", (0, 0, 0), (16, 15, 16), side, top=top, bottom="launch_pad_bottom", cull=full)]
            for x, z, X, Z in ((0, 0, 16, 3), (0, 13, 16, 16), (0, 3, 3, 13), (13, 3, 16, 13)):
                els.append(box("rim", (x, 15, z), (X, 16, Z), side, top=top,
                               cull={s: s for s in ["up"] + [s for s, v in zip(
                                   ("north", "east", "south", "west"), (z, 16-X, 16-Z, x)) if v == 0]}))
        else:
            els = [box("deck", (0, 0, 0), (16, 16, 16), side, top=top, bottom="launch_pad_bottom",
                       cull={**full, "up": "up"})]
        out["block/launch_pad/" + form] = mesh(els, side)
    return out


def rail_models():
    side = "rocket_rail"
    body = [
        box("left rail", (1, 0, 1), (3, 16, 5), side, front="iron", top="plate", bottom="plate"),
        box("right rail", (13, 0, 1), (15, 16, 5), side, front="iron", top="plate", bottom="plate"),
        box("brace", (3, 0, 2), (13, 16, 3), "launch_rail", only=("north", "south")),
        box("guide", (6, 0, 14), (10, 16, 16), "iron", front=side, top="plate", bottom="plate"),
    ]
    for y in (2, 11):
        body.extend([
            box("tie", (3, y, 3.5), (13, y+2, 5), "iron", top="plate"),
            box("bracket", (7, y, 5), (9, y+2, 14), "edge", top="dur"),
        ])
    return {"block/launch_rail": mesh(body, "iron", layer="minecraft:cutout_mipped", display=view(.68, 0, 42, 24))}


def all_models():
    return {**segment_models(), **pad_models(), **rail_models()}
