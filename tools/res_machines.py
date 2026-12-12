"""Production machines, interfaces, site furniture and indicators in renderer-local space."""
from parts import FLOOR, SIDES, box, in_hand, mesh, raised, view


def turn180(els):
    """The same elements turned half round the block's vertical axis (for item models of partials)."""
    out = []
    swap = {"north": "south", "south": "north", "east": "west", "west": "east", "up": "up", "down": "down"}
    for e in els:
        f, t = e["from"], e["to"]
        n = dict(e)
        n["from"] = [16 - t[0], f[1], 16 - t[2]]
        n["to"] = [16 - f[0], t[1], 16 - f[2]]
        n["faces"] = {swap[k]: dict(v) for k, v in e["faces"].items()}
        for face, data in n["faces"].items():
            data.pop("cullface", None)
            if face in ("up", "down"):
                data["rotation"] = (180 + data.get("rotation", 0)) % 360
        out.append(n)
    return out


# ---------------------------------------------------------------- consoles

def controller():
    out = {}
    for suffix in ("", "_powered"):
        panel = "launch_controller_panel" + ("_lit" if suffix else "")
        body = [
            box("stand", (0, 0, 0), (16, 2, 16), "iron", top="plate", cull=FLOOR),
            box("oak case", (1, 2, 1), (15, 7, 15), "launch_controller_side", front="launch_controller_front"),
            box("switch board", (0, 7, 0), (16, 8, 16), "edge", top="launch_controller_top"),
            box("dials", (1, 8, 4), (15, 15.5, 7), "iron", top="brasscase", back="computer_back",
                front=panel, uv={"south": [1, 2, 15, 10]}, rot=(-22.5, "x", (8, 8, 4))),
            box("recess", (5, 8, 9), (11, 9, 13), "dark"),
            box("key", (6, 9, 9), (10, 11, 13), "paint", top=panel, uv={"up": [6, 11, 10, 15]},
                shade=False if suffix else None),
        ]
        for x in (0, 15):
            body.append(box("hinge", (x, 8, 3), (x+1, 11, 6), "iron", top="edge"))
        for x in (4, 11):
            body.append(box("guard", (x, 8, 8), (x+1, 12, 14), "edge", top="dur"))
        out["block/launch_controller" + suffix] = mesh(body, "rim", display=view(.637, .4, 31, 32))
    return out


def computer():
    # Shallow tilted reader with a brass side hinge. Keep the corners clear of the keys.
    tilt = (-22.5, "x", (8, 10, 4.5))
    body = [
        box("foot", (1, 0, 1), (15, 1, 15), "iron", cull=FLOOR),
        box("card drawer", (1, 1, 1), (15, 5, 15), "rim", front="computer_drawer"),
        box("lid", (0, 5, 0), (16, 6, 16), "edge", top="computer_deck"),
        box("key bed", (2, 6, 10), (14, 7, 15), "dark", top="targeting_computer_keys"),
        box("reader shell", (2, 6, 4), (14, 14, 7), "shell", front="targeting_computer_screen",
            back="computer_back", top="edge", rot=tilt),
        box("sun shade", (1.5, 14, 3.5), (14.5, 15, 8), "edge", top="rim", rot=tilt),
    ]
    for x in (1,14):
        body.append(box("pivot cheek", (x, 6, 4), (x+1, 11, 8), "brass", top="brasscase",
                        ends="computer_back", uv={f: [0, 12, 4, 16] for f in ("east", "west")}))
    return {"block/targeting_computer": mesh(body, "rim", display=view(.665, .45, 34, 26))}


# ---------------------------------------------------------------- pad furniture

def deflector():
    # At 45 degrees, rescale keeps the lower surface between (y, z) = (13, 3) and (3, 13).
    body = [
        box("base", (0, 0, 0), (16, 3, 16), "iron", top="plate", cull=FLOOR),
        box("back", (0, 3, 0), (16, 16, 3), "iron", back="shell", top="plate"),
        box("incline", (2, 8, 3), (14, 9, 13), "iron", top="blast_deflector",
            rot=(45, "x", (8, 8, 8), True)),
        box("lip", (2, 3, 14), (14, 4, 16), "gun", top="edge"),
    ]
    for x in (0, 14):
        for z, h in ((3, 14), (6, 11), (9, 8), (12, 5)):
            body.append(box("cheek", (x, 3, z), (x+2, h, z+3), "gun", top="edge", ends="shell"))
    return {"block/blast_deflector": mesh(body, "iron", display=view(.633, .03, 37, 27))}


def clamp():
    arm = "launch_clamp_arm"
    base = [box("foot", (0, 0, 0), (16, 2, 8), "iron", top="plate", cull=FLOOR)]
    for x in (2, 11):
        base.append(box("hinge", (x, 2, 1), (x+3, 7, 7), "iron", ends="nozzle_lathe_chuck",
                        uv={s: [5, 5, 11, 10] for s in ("east", "west")}))
    # Facing north in the renderer. The moving pivot stays centred on (8, 4, 12).
    jaw = [
        box("roller", (5, 3, 11), (11, 5, 13), "tube"),
        box("upright", (5, 5, 10), (11, 12, 14), "gun", ends=arm),
        box("cross bar", (5, 12, 1), (11, 15, 14), arm, top="brasscase"),
        box("shoe", (4, 9, -1), (12, 15, 1), "iron", back="gun"),
        box("pad", (5, 10, -2), (11, 14, -1), "launch_clamp_pad"),
    ]
    return {"block/launch_clamp/block": mesh(base, "iron"),
            "block/launch_clamp/jaw": mesh(jaw, arm),
            "item/launch_clamp": mesh(base + turn180(jaw), "iron", display=view(.647, .2, -57, 22))}


def mast():
    # Leave the front of the next storey open when the arm folds into it.
    post, pipe = "umbilical_mast_tower", "umbilical_mast_hose"
    body = [
        box("rear bridge", (2, 0, 2), (14, 3, 6), "iron", top="plate", cull=FLOOR),
        box("riser", (6, 3, 3), (10, 16, 6), pipe, top="copper"),
        box("valve", (5, 5, 6), (11, 10, 7), "gun", front="umbilical_mast_valve",
            uv={"south": [5, 5, 11, 11]}),
        box("crown", (4, 15, 2), (12, 16, 3), "iron", top="plate"),
    ]
    for x, foot in ((4, 2), (10, 11)):
        body.extend([
            box("base leg", (foot, 0, 6), (foot+3, 3, 13), "iron", top="plate", cull=FLOOR),
            box("upright", (x, 3, 3), (x+2, 16, 6), post, top="plate"),
            box("bearing", (x, 10, 6), (x+2, 14, 10), "iron", ends="nozzle_lathe_chuck",
                uv={s: [1, 1, 5, 5] for s in ("east", "west")}),
        ])
    arm = [
        box("hinge pin", (6, 11, 7), (10, 13, 9), "tube"),
        box("boom", (6.5, 11, 9), (9.5, 13, 15), "umbilical_mast_arm"),
        box("line", (7, 13, 9), (9, 14, 15), "tube"),
        box("coupler", (6, 10, 15), (10, 14, 17), "tube", top="copper"),
        box("rubber", (6.5, 10.5, 17), (9.5, 13.5, 18), "gun"),
    ]
    return {"block/umbilical_mast/block": mesh(body, "iron"),
            "block/umbilical_mast/arm": mesh(arm, pipe),
            "item/umbilical_mast": mesh(body + arm, "iron", display=view(.685, .1, 49, 23))}


def hatch():
    # The shaft has a square section. At 45 degrees it needs a six-pixel opening.
    case = "silo_hatch_housing"
    body = [box("upper sleeve", (4, 11, 0), (12, 12, 16), case),
            box("lower sleeve", (4, 4, 0), (12, 5, 16), case)]
    for x in (4, 11):
        body.append(box("sleeve", (x, 5, 0), (x+1, 11, 16), case))
    for x in (0, 12):
        for z in (0, 14):
            body.append(box("lintel", (x, 9, z), (x+4, 12, z+2), "iron", top="edge"))
    for x in (0, 14):
        body.append(box("side", (x, 9, 2), (x+2, 12, 14), "iron", top="plate"))
    leaf = [box("cover", (0, 12, 0), (16, 15, 16), case, top="silo_hatch_leaf", bottom="plate"),
            box("handle", (6, 15, 2), (10, 16, 3), "brass")]
    for x in (2, 12):
        leaf.extend([
            box("rib", (x, 15, 1), (x+2, 16, 16), "edge", top="iron"),
            box("knuckle", (x, 12, 16), (x+2, 14, 17), "tube"),
        ])
    axle = [box("shaft", (6, 6, 0), (10, 10, 16), "axis", front="cap", back="cap",
                uv={s: ([6, 0, 10, 16], 90) for s in ("east", "west")})]
    # Visible end bearings on the stationary inventory shaft.
    for z in (0, 15):
        for x, y, X, Y in ((5, 5, 11, 6), (5, 10, 11, 11), (5, 6, 6, 10), (10, 6, 11, 10)):
            axle.append(box("bearing", (x, y, z), (X, Y, z+1), "gun"))
    # Recessed back of each bearing. The rotating shaft is supplied by the kinetic renderer.
    bush = [box("inner race", (5, 5, z), (11, 11, z+.5), "gun", only=("north", "south")) for z in (1, 14.5)]
    return {"block/silo_hatch/block": mesh(body + bush, "iron"),
            "block/silo_hatch/leaf": mesh(leaf, case),
            "item/silo_hatch": mesh(body + leaf + axle, case, display=view(.63, -1.5, 142, 35))}


def radar():
    base = [
        box("socket", (1, 0, 1), (15, 3, 15), "rim", top="radar_dish_base", bottom="gear", cull=FLOOR),
        box("bearing", (4, 3, 4), (12, 5, 12), "iron", top="plate"),
    ]
    tilt = (-22.5, "x", (8, 14, 9))
    bowl = [
        box("collar", (5, 5, 5), (11, 6, 11), "tube", top="copper", drop=("down",)),
        box("stem", (6, 6, 6), (10, 14, 7.5), "iron", top="edge"),
        box("fork", (5, 12, 5.5), (6, 16, 8), "iron", ends="brass", rot=tilt),
        box("fork", (10, 12, 5.5), (11, 16, 8), "iron", ends="brass", rot=tilt),
    ]
    # A single 16 px dial cut to an octagon, tilted together with its lip and centre.
    for x, y, X, Y in ((0, 10, 2, 18), (2, 8, 4, 20), (4, 6, 12, 22), (12, 8, 14, 20), (14, 10, 16, 18)):
        bowl.append(box("reflector", (x, y, 8), (X, Y, 9), "edge", front="radar_dish_mesh",
                        back="rim", rot=tilt, uv={"south": [x, 22-Y, X, 22-y],
                                                  "north": [16-X, 22-Y, 16-x, 22-y]}))
    for x, y, X, Y in ((0, 10, 1, 18), (4, 6, 12, 7), (4, 21, 12, 22), (15, 10, 16, 18)):
        bowl.append(box("rolled rim", (x, y, 9), (X, Y, 10), "iron", top="dur", rot=tilt))
    bowl.extend([
        box("socket", (6, 12, 9), (10, 16, 10), "radar_dish_feed", rot=tilt),
        box("spoke", (7, 13, 10), (9, 15, 14), "iron", rot=tilt),
        box("tip", (6.5, 12.5, 14), (9.5, 15.5, 16), "tube", front="radar_dish_feed",
            uv={"south": [6, 6, 10, 10]}, rot=tilt),
    ])
    return {"block/radar_dish/block": mesh(base, "rim"),
            "block/radar_dish/dish": mesh(bowl, "dur"),
            "item/radar_dish": mesh(base + bowl, "rim", display=view(.564, -1.15, 35, 23, held=in_hand(-8, 0, .34, y=1)))}


def telemetry():
    body = [
        box("foot", (2, 0, 2), (14, 1, 14), "iron", cull=FLOOR),
        box("receiver", (2, 1, 2), (14, 5, 14), "casing", top="brasscase"),
        box("chuck", (5, 5, 5), (11, 6, 11), "iron", top="plate"),
        box("aerial", (7, 6, 7), (9, 15, 9), "tube"),
    ]
    for y, x in ((7, 4), (10, 3), (13, 2)):
        for x0, x1 in ((x, 7), (9, 16-x)):
            body.append(box("tine", (x0, y, 7.5), (x1, y+1, 8.5), "telemetry_antenna",
                            uv={s: [x0, 15-y+1, x1, 16-y+1] for s in ("south", "north")}))
    lens = "telemetry_light"
    body.append(box("lamp", (6.5, 15, 6.5), (9.5, 18, 9.5), lens, uv=[1, 1, 5, 4]))
    light = [box("light", (6, 15, 6), (10, 18.5, 10), lens, uv=[1, 6, 5, 10],
                 shade=False, drop=("down",))]
    return {"block/telemetry_receiver/block": mesh(body, "casing"),
            "block/telemetry_receiver/light": mesh(light, lens),
            "item/telemetry_receiver": mesh(body, "casing", display=view(.73, -.4, 28, 21))}


def siren():
    base = [
        box("shoe", (3, 0, 3), (13, 3, 13), "iron", top="plate", bottom="gear", cull=FLOOR),
        box("gland", (5, 3, 5), (11, 4, 11), "brass"),
    ]
    head = [
        box("drum", (5, 4, 4), (11, 11, 10), "paint", back="computer_back", drop=("down",)),
        box("throat", (6, 5, 10), (10, 9, 12), "brass"),
        box("bell", (4, 3, 12), (12, 11, 15), "brass", front="warning_siren_head",
            uv={"south": [4, 4, 12, 12]}),
        box("lamp ring", (4, 11, 3), (12, 12, 11), "iron", top="plate"),
        box("beacon", (5, 12, 4), (11, 16, 10), "warning_siren_lens", top="paint",
            uv={s: [5, 0, 11, 4] for s in SIDES}),
        box("cap", (6, 16, 5), (10, 17, 9), "iron"),
    ]
    return {"block/warning_siren/block": mesh(base, "iron"),
            "block/warning_siren/head": mesh(head, "paint"),
            "item/warning_siren": mesh(base + head, "iron", display=view(.76, .3, 34, 20))}


# ---------------------------------------------------------------- machines


def lathe_models():
    base, bed, head = "nozzle_lathe_base", "nozzle_lathe_bed", "nozzle_lathe_head"
    chuck = "nozzle_lathe_chuck"
    fixed = [
        box("bed casting", (0, 0, 0), (16, 3, 16), base, top=bed, bottom="plate", cull=FLOOR),
        box("headstock", (3, 3, 1), (13, 13, 4), head, back="gear", top="rim"),
        box("cross slide", (3, 4, 8), (14, 5, 10), "iron", top="plate"),
        box("carriage", (3, 4, 12), (13, 5, 15), "edge"),
        box("tailstock", (5, 5, 12), (11, 10, 15), "rim", top="edge"),
        box("quill", (7, 7, 11), (9, 9, 12), "edge"),
        box("wheel", (6, 6, 15), (10, 10, 16), "tube", front=chuck,
            uv={"south": [1,1,5,5]}),
        box("rocker", (12, 5, 8), (14, 9, 10), "gun", top="brass"),
        box("slide handle", (14, 6, 8), (15.5, 7.5, 10), "paint"),
        box("tool", (11, 7.5, 8), (12, 8.5, 9), "edge"),
    ]
    for x in (3,11):
        fixed.append(box("way", (x, 3, 4), (x+2, 4, 15), "edge", top="alloy"))
    spindle = [
        box("drive", (6, 6, 0), (10, 10, 1), "axis", back="cap", drop=("south",),
            uv={s: ([6, 0, 10, 1], 90) for s in ("east", "west")}),
        box("collet", (6, 5, 4), (10, 11, 6), "iron", front=chuck, drop=("north",)),
        box("collet", (5, 6, 4), (6, 10, 6), "iron", front=chuck, drop=("north",)),
        box("collet", (10, 6, 4), (11, 10, 6), "iron", front=chuck, drop=("north",)),
    ]
    for x,y,w,h in ((7,10,2,1), (7,5,2,1), (5,7,1,2), (10,7,1,2)):
        spindle.append(box("jaw", (x,y,6), (x+w,y+h,7.5), "edge", front="dur"))
    blank = [box("stock", (6,6,6), (10,10,9), "brass", drop=("north",)),
             box("turned end", (6.5,6.5,9), (9.5,9.5,11), "tube")]
    return {"block/nozzle_lathe/block": mesh(fixed, base),
            "block/nozzle_lathe/spindle": mesh(spindle, chuck),
            "block/nozzle_lathe/preview_blank": mesh(blank, "brass"),
            "item/nozzle_lathe": mesh(fixed+spindle+blank, base, display=view(.665, 1.25, -56, 28, held=in_hand(12, 4, y=3)))}


def caster():
    # X shaft. North and south are identical because placement only selects the axis.
    side, top = "propellant_caster_side", "propellant_caster_top"
    axis, nozzle, base = "propellant_caster_axis", "propellant_caster_nozzle", "propellant_caster_bottom"
    body = [
        box("valve body", (1, 6, 2), (15, 14, 14), side, ends=axis, bottom=base),
        box("copper lid", (1, 14, 1), (15, 16, 15), "copper", top=top),
        box("inlet lip", (5, 16, 5), (11, 17, 11), "tube", top=top),
        box("lower flange", (2, 5, 1), (14, 6, 15), "iron", bottom=base),
        box("guide bush", (4, 3.5, 4), (12, 5, 12), nozzle, bottom=base),
        box("seal", (5, 2.5, 5), (11, 3.5, 11), "dark", bottom=base),
    ]
    for x in (0, 13):
        for z in (1, 14):
            body.append(box("cheek", (x, 6, z), (x+3, 14, z+1), "edge"))
    # At the renderer's maximum 13 px travel the stem still touches the guide.
    def piston(offset):
        return [
            box("plunger stem", (6.5, 2.5-offset, 6.5), (9.5, 2.5 if offset else 15.5, 9.5), "edge",
                drop=("up",), uv={s: [6, 12 if offset else 2, 9, 15] for s in ("north", "south", "east", "west")}),
            box("metering head", (5.5, 1-offset, 5.5), (10.5, 2.5-offset, 10.5), nozzle, bottom=base,
                uv={s: [5, 5, 10, 6.5] for s in ("north", "south", "east", "west")}),
            box("tip", (6.5, -offset, 6.5), (9.5, 1-offset, 9.5), "dark", bottom=base),
        ]
    stubs = [box("shaft end", (x, 6, 6), (x+1, 10, 10), "axis", ends="cap",
                 uv={s: ([6, 0, 10, 1], 90) for s in ("up", "down", "north", "south")})
             for x in (0,15)]
    return {"block/propellant_caster/block": mesh(body, side),
            "block/propellant_caster/nozzle": mesh(piston(0), nozzle),
            "item/propellant_caster": mesh(body + piston(3) + stubs, side, display=view(.625, .36, 37, 27, held=in_hand(-13, -12, .342, y=3.95)))}


def curing():
    side, lid = "curing_chamber_side", "curing_chamber_top"
    out = {}
    for suffix in ("", "_lit"):
        lower = [
            box("sole", (0, 0, 0), (16, 2, 16), "iron", top="plate", bottom="plate", cull=FLOOR),
            box("jacket", (1, 2, 1), (15, 15, 13), side, front="dark"),
            box("recessed door", (2, 2, 13), (14, 14, 15), "gun",
                front="curing_chamber_front" + suffix, shade=False if suffix else None),
            box("door hinge", (1, 4, 13), (2, 12, 15.5), "edge"),
            box("latch", (13, 6, 15), (15, 10, 16), "brass"),
            box("sill", (0, 15, 0), (16, 16, 16), "iron", top="plate", bottom="plate"),
        ]
        upper = [
            box("shoulder", (1, 0, 1), (15, 2, 15), "tube", top="copper", drop=("down",)),
            box("hood", (2, 2, 2), (14, 11, 14), side, front="curing_chamber_front_upper" + suffix),
            box("hood rim", (1, 11, 1), (15, 12, 15), "iron", top=lid),
            box("vent", (4, 12, 4), (12, 14, 12), "gun", top=lid),
        ]
        out["block/curing_chamber/lower" + suffix] = mesh(lower, side)
        out["block/curing_chamber/upper" + suffix] = mesh(upper, side)
        if not suffix:
            whole = lower + raised(upper, 16)
            display = view(.43, -2.95, 30, 18, held=in_hand(-7, -8, .278, y=1.4))
            for hand in ("left", "right"):
                display["thirdperson_" + hand + "hand"] = {
                    "rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [.29] * 3}
            display["fixed"] = {"translation": [0, -3, 0], "scale": [.41] * 3}
            out["block/curing_chamber/item"] = mesh(whole, side, display=display)
    return out


def all_models():
    out = {}
    for f in (controller, computer, deflector, clamp, mast, hatch, radar, telemetry, siren, caster, curing, lathe_models):
        out.update(f())
    return out
