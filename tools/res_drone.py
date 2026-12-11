"""Recon drone models: the body and one rotor as block models (drawn by DroneRenderer), and the item model with all
four rotors in place; the Drone Dock, and the cargo parachute canopy (drawn by CargoDropRenderer). Coordinates are model pixels, the drone centred on (8, 8) and facing south (+z), where the
camera is. The arm tips here must match ARM_NEAR / ARM_FAR / ROTOR_Y in DroneRenderer.java.
"""
from mdl import el, model, b, NS

ARM_NEAR, ARM_FAR = 2.5, 13.5
MOTOR_TOP = 8
# the prop disc sits right on the motor bell
ROTOR_Y = MOTOR_TOP
TIPS = [(ARM_NEAR, ARM_NEAR), (ARM_FAR, ARM_FAR), (ARM_FAR, ARM_NEAR), (ARM_NEAR, ARM_FAR)]

BODY_TEX = {"body": b("drone_body"), "arm": b("drone_arm"), "lens": b("drone_lens"), "particle": b("drone_body")}
ROTOR_TEX = {"rotor": b("drone_rotor"), "particle": b("drone_rotor")}


def body_elements():
    els = [
        el((5, 3, 4), (11, 6, 12), "#body", name="frame"),
        el((6, 6, 5), (10, 7.5, 11), "#arm", name="battery"),
        # diagonal arms, crossing under the frame
        el((7.5, 4.5, 0.5), (8.5, 5.5, 15.5), "#arm", rot=(45, "y", (8, 5, 8)), name="arm_a"),
        el((7.5, 4.5, 0.5), (8.5, 5.5, 15.5), "#arm", rot=(-45, "y", (8, 5, 8)), name="arm_b"),
        # camera pod at the front, lens facing south
        el((6.5, 3.5, 12), (9.5, 5.5, 13.5), {"north": "#body", "east": "#body", "south": "#lens", "west": "#body",
                                              "up": "#body", "down": "#body"}, name="camera"),
        # landing legs
        el((5.5, 0, 5), (6.5, 3, 6), "#arm", name="leg_nw"),
        el((9.5, 0, 5), (10.5, 3, 6), "#arm", name="leg_ne"),
        el((5.5, 0, 10), (6.5, 3, 11), "#arm", name="leg_sw"),
        el((9.5, 0, 10), (10.5, 3, 11), "#arm", name="leg_se"),
    ]
    for i, (x, z) in enumerate(TIPS):
        els.append(el((x - 1, 4, z - 1), (x + 1, MOTOR_TOP, z + 1), "#body", name=f"motor_{i}"))
    return els


def rotor_elements(at=(8, 0, 8)):
    """The prop as one flat disc; both blades are painted on it (drone_rotor.png), so nothing overlaps."""
    x, y, z = at
    return [el((x - 5, y, z - 5), (x + 5, y + 0.5, z + 5), "#rotor", faces=("up", "down"), name="prop")]


DISPLAY = {
    "gui": {"rotation": [30, 225, 0], "translation": [0, 1, 0], "scale": [0.9, 0.9, 0.9]},
    "ground": {"rotation": [0, 0, 0], "translation": [0, 3, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 0, 0], "translation": [0, 0, 0], "scale": [0.8, 0.8, 0.8]},
    "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_lefthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.5, 0.5, 0.5]},
    "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]},
    "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 2, 0], "scale": [0.55, 0.55, 0.55]},
}


DOCK_TEX = {"frame": b("drone_dock_frame"), "rim": b("drone_dock_rim"), "floor": b("drone_dock_floor"),
            "particle": b("drone_dock_frame"), "gearbox": "create:block/gearbox"}
# the package stands on the floor (DroneDockRenderer.CRADLE_FLOOR) and its top stays under the cross bars
DOCK_FLOOR, DOCK_TOP = 1, 14


def dock_elements():
    rim_faces = {f: "#frame" for f in ("north", "east", "south", "west", "down")}
    rim_faces["up"] = "#rim"
    els = [el((0, 0, 0), (16, DOCK_FLOOR, 16), {"north": "#frame", "east": "#frame", "south": "#frame",
                                                 "west": "#frame", "up": "#floor", "down": "#gearbox"},
              cull={"down": "down"}, name="floor")]
    for x0, z0 in ((0, 0), (13, 0), (0, 13), (13, 13)):
        els.append(el((x0, DOCK_FLOOR, z0), (x0 + 3, DOCK_TOP - 2, z0 + 3), "#frame", name="post"))
    # side rails half way up, and the rim the drone lands on
    els += [el((3, 6, 0), (13, 7, 1), "#frame", name="rail_n"), el((3, 6, 15), (13, 7, 16), "#frame", name="rail_s"),
            el((0, 6, 3), (1, 7, 13), "#frame", name="rail_w"), el((15, 6, 3), (16, 7, 13), "#frame", name="rail_e")]
    top = DOCK_TOP - 2
    els += [el((0, top, 0), (16, DOCK_TOP, 3), rim_faces, name="rim_n"),
            el((0, top, 13), (16, DOCK_TOP, 16), rim_faces, name="rim_s"),
            el((0, top, 3), (3, DOCK_TOP, 13), rim_faces, name="rim_w"),
            el((13, top, 3), (16, DOCK_TOP, 13), rim_faces, name="rim_e"),
            # cross bars over the cradle: the drone's legs stand on them
            el((3, DOCK_TOP - 1, 7.5), (13, DOCK_TOP, 8.5), rim_faces, name="bar_x"),
            el((7.5, DOCK_TOP - 1, 3), (8.5, DOCK_TOP, 7.5), rim_faces, name="bar_z_n"),
            el((7.5, DOCK_TOP - 1, 8.5), (8.5, DOCK_TOP, 13), rim_faces, name="bar_z_s")]
    return els


def parachute_elements():
    """A stepped dome 2 blocks across (the renderer scales it up), skirt at y = 0, centred on (8, 8)."""
    layers = [(-8, 0, 2), (-6, 2, 4), (-2, 4, 5.5), (3, 5.5, 6.5)]
    els = []
    for i, (lo, y0, y1) in enumerate(layers):
        hi = 16 - lo
        full = [0, 0, 16, 16]
        band = [0, 7, 16, 9]
        uv = {"up": full, "down": full, "north": band, "south": band, "east": band, "west": band}
        els.append(el((lo, y0, lo), (hi, y1, hi), "#canopy", uv=uv, name=f"canopy_{i}"))
    return els


def all_models():
    out = {
        "block/drone/body": model(BODY_TEX, body_elements(), render_type="minecraft:cutout"),
        "block/drone/rotor": model(ROTOR_TEX, rotor_elements(), render_type="minecraft:cutout"),
    }
    item_elements = body_elements()
    for x, z in TIPS:
        item_elements += rotor_elements((x, ROTOR_Y, z))
    out["item/recon_drone"] = model({**BODY_TEX, **ROTOR_TEX, "particle": b("drone_body")}, item_elements,
                                    render_type="minecraft:cutout", extra={"display": DISPLAY})
    out["block/drone_dock"] = model(DOCK_TEX, dock_elements(), render_type="minecraft:cutout")
    out["block/drone/parachute"] = model({"canopy": b("parachute"), "particle": b("parachute")},
                                         parachute_elements(), render_type="minecraft:cutout")
    out["item/drone_tablet"] = {"parent": "minecraft:item/handheld",
                                "textures": {"layer0": f"{NS}:item/drone_tablet"}}
    return out
