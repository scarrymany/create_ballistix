"""Drone assemblies. Locations match the renderer's model units, before its 0.75 scale."""
from mdl import NS
from parts import FLOOR, box, in_hand, mesh, view

ARM_NEAR, ARM_FAR, ROTOR_Y = 2.5, 13.5, 8
TIPS = [(x, z) for x in (ARM_NEAR, ARM_FAR) for z in (ARM_NEAR, ARM_FAR)]
CUTOUT = "minecraft:cutout"


def body_elements():
    skin, strut = "drone_body", "drone_arm"
    parts = [
        box("keel", (5, 3, 4), (11, 6, 12), skin, bottom="iron"),
        box("cowl", (5.5, 6, 4.5), (10.5, 7, 11.5), skin, top=skin),
        box("strap", (6, 7, 7), (10, 7.5, 9), "paint"),
        box("camera cradle", (5.5, 3, 12), (10.5, 6, 13), "edge"),
        box("lens", (6, 2.5, 13), (10, 6.5, 14.5), "dark", front="drone_lens",
            uv={"south": [6, 6, 10, 10]}),
    ]
    for x in (5, 9.5):
        parts.append(box("skid", (x, 0, 4), (x+1.5, 1, 12), "edge"))
        for z in (5, 10):
            parts.append(box("strut", (x, 1, z), (x+1.5, 3, z+1), strut))
    for a in (-45, 45):
        # Both open ends of each diagonal are completely inside the shell or motor.
        for z in (1, 11):
            parts.append(box("arm", (7, 4.5, z), (9, 5.5, z+4), strut,
                             rot=(a, "y", (8, 5, 8)), drop=("north", "south")))
    for x, z in TIPS:
        parts += [
            box("motor", (x-1.5, 4, z-1.5), (x+1.5, 6, z+1.5), strut,
                uv={f: [2, 2, 5, 4] for f in ("north","south","east","west")}),
            box("bell", (x-1, 6, z-1), (x+1, ROTOR_Y, z+1), "tube", top="dark",
                uv={f: [6, 6, 8, 8] for f in ("north","south","east","west")}),
        ]
    return parts


def rotor(x=8, y=0, z=8):
    # A narrow blade and solid hub. Map the same patch for all four instances and the live partial.
    return [
        box("propeller", (x-4.5, y, z-1), (x+4.5, y+.5, z+1), "drone_rotor",
            uv={"up": [3, 7, 12, 9], "down": [3, 7, 12, 9],
                "north": [3, 6, 12, 6.5], "south": [3, 6, 12, 6.5],
                "east": [3, 7, 4, 8], "west": [3, 7, 4, 8]}),
        box("hub", (x-1, y+.5, z-1), (x+1, y+1, z+1), "edge", top="drone_rotor",
            uv={"up": [7, 3, 9, 5]}),
    ]


def dock_elements():
    # The package starts at y=1. The two upper rails meet the scaled skids at x=6 and x=10.
    frame, rim = "drone_dock_frame", "drone_dock_rim"
    parts = [box("cradle", (0, 0, 0), (16, 1, 16), frame, top="drone_dock_floor", bottom="gear", cull=FLOOR)]
    for x in (0, 13):
        for z in (0, 13):
            parts.append(box("corner shoe", (x, 1, z), (x+3, 3, z+3), "iron"))
            parts.append(box("column", (x+.5, 3, z+.5), (x+2.5, 12, z+2.5), frame))
        parts.append(box("sill", (x, 12, 0), (x+3, 14, 16), frame, top=rim))
        parts.append(box("parcel stop", (x+.5, 5, 2.5), (x+1.5, 6.5, 13.5), "tube"))
    for z in (0, 13):
        parts.append(box("apron", (3, 12, z), (13, 14, z+3), frame, top=rim))
    for x in (5, 9):
        parts.append(box("landing runner", (x, 13, 3), (x+2, 14, 13), "iron", top=rim))
    return parts


def parachute_elements():
    # The canopy sprite is a 32 px atlas. Every smaller tier samples its centre at the same density.
    segments = []
    for x, y, h in ((-8, 0, 2), (-6, 2, 4), (-2, 4, 6), (3, 6, 7)):
        u = (x+8)/2
        patch = [u, u, 16-u, 16-u]
        mapping = {f: [u, u, 16-u, u+(h-y)/2] for f in ("north", "east", "south", "west")}
        mapping.update(up=patch, down=patch)
        segments.append(box("canopy", (x, y, x), (16-x, h, 16-x), "parachute", uv=mapping))
    return segments


def all_models():
    display = view(.65, 1.6, 31, 34, held=in_hand(-32, 17, .4, -2, 4, -1))
    return {
        "block/drone/body": mesh(body_elements(), "drone_body", layer=CUTOUT),
        "block/drone/rotor": mesh(rotor(), "drone_rotor", layer=CUTOUT),
        "item/recon_drone": mesh(body_elements() + [p for x, z in TIPS for p in rotor(x, ROTOR_Y, z)],
                                 "drone_body", display=display, layer=CUTOUT),
        "block/drone_dock": mesh(dock_elements(), "drone_dock_frame", display=in_hand(-5, 4, .38)),
        "block/drone/parachute": mesh(parachute_elements(), "parachute", layer=CUTOUT),
        "item/drone_tablet": {"parent": "minecraft:item/handheld", "display": in_hand(-59, 5, .51, -1, 2, 0),
                              "textures": {"layer0": f"{NS}:item/drone_tablet"}},
    }
