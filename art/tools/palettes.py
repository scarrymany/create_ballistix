"""Ballistix palettes (dark -> light ramps), built to Create's rules: warm, muted, small steps between tones, and the
darkest step is a mid-dark shade of the material itself, never near-black.

Run as a script to export art/palettes/ballistix_*.gpl and art/palettes/ballistix_palettes.png.
"""
import os
import sys


def h(s):
    s = s.lstrip("#")
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


def ramp(*hexes):
    return [h(x) for x in hexes]


# Pale aluminium with a faint warm cast, a little lighter and creamier than Create's andesite alloy.
DURALUMIN = ramp("#4d4b48", "#5e5c58", "#706d68", "#85827b", "#9a978f", "#afaca3", "#c4c1b7", "#d9d6cc", "#ebe9e1")
# Dark warm steel, close to Create's industrial iron but browner.
TUNGSTEN = ramp("#262224", "#2f2a2b", "#383233", "#433c3c", "#4e4646", "#5a5150", "#685d5a", "#776b66", "#8a7d76")
# Wolframite crystals: muted brown-black with grey steel glints.
WOLFRAMITE = ramp("#2a2320", "#3a302b", "#4b3e37", "#5d4e44", "#716052", "#857565", "#9a9590", "#bdb9b2")
# Bauxite: muted terracotta, between Create's crimsite and ochrum.
BAUXITE = ramp("#5a2e24", "#6a372a", "#7a4130", "#8a4b36", "#99573e", "#a76447", "#b47252", "#c0815f", "#cb916f")
# Nitre: cream saltpetre crystals.
NITRE = ramp("#8c877a", "#a29d8f", "#b6b1a3", "#c7c3b5", "#d6d3c6", "#e2e0d5", "#eceae1", "#f6f5ef")
# Hazard stripes: a muted, brassy yellow and a warm charcoal.
HAZARD_YELLOW = ramp("#6f4a22", "#8e6430", "#b08440", "#c9a04f", "#ddb85f", "#ecd17a")
HAZARD_DARK = ramp("#2c2a2b", "#353233", "#3e3a3b", "#484344")
# Rocket marking red: Create's brick-red accents.
ROCKET_RED = ramp("#4f1f1f", "#652626", "#7c2e2b", "#933832", "#a8443a", "#bb5445", "#cc6a57")
# Fluids
ROCKET_FUEL = ramp("#5c2f05", "#82450a", "#a9610f", "#cd8116", "#e8a326", "#f7c44a", "#ffe08a")
PROPELLANT = ramp("#5a5653", "#726e6a", "#8b8782", "#a4a09a", "#bdb9b3", "#d4d1cb", "#e8e6e1")
# Heat / glow (emissive overlays)
GLOW = ramp("#6b1a05", "#a3300a", "#d65512", "#f5841f", "#ffb43c", "#ffdd7a", "#fff6c9")
# Muted green for circuit boards
CIRCUIT = ramp("#1f3a32", "#29493f", "#335a4c", "#3f6c5a", "#4d7f69", "#5f927a", "#78a88f")

ALL = {
    "duralumin": DURALUMIN, "tungsten": TUNGSTEN, "wolframite": WOLFRAMITE, "bauxite": BAUXITE,
    "nitre": NITRE, "hazard_yellow": HAZARD_YELLOW, "hazard_dark": HAZARD_DARK, "rocket_red": ROCKET_RED,
    "rocket_fuel": ROCKET_FUEL, "propellant": PROPELLANT, "glow": GLOW, "circuit": CIRCUIT,
}

# Create reference ramps (colour values measured from Create's textures; used for parts that should read as Create brass etc.)
BRASS = ramp("#602f24", "#76462d", "#995a3d", "#b57849", "#d3a155", "#fbcc68", "#ffeb94", "#fff9c7", "#fffef5")
ZINC = ramp("#213b3f", "#31544e", "#506d63", "#788273", "#929b87", "#a5c0a0", "#b9e9c1", "#d6ffdc")
ANDESITE = ramp("#2b3635", "#4a5451", "#5e6963", "#6d7d73", "#829789", "#a9afa1", "#c9caba", "#e6e6db")
IRON = ramp("#353535", "#585858", "#727272", "#a8a8a8", "#d8d8d8", "#ffffff")
CASING_WOOD = ramp("#301e0e", "#3a2411", "#442b15", "#4f3218", "#5a3e1e", "#70522e", "#82613a")
COPPER = ramp("#6d3421", "#8a4129", "#9c4e31", "#b26247", "#c87456", "#d67b5b", "#e3826c", "#fc9982")


def export(root):
    from PIL import Image, ImageDraw
    out = os.path.join(root, "art", "palettes")
    os.makedirs(out, exist_ok=True)
    for name, cols in ALL.items():
        with open(os.path.join(out, f"ballistix_{name}.gpl"), "w") as fh:
            fh.write(f"GIMP Palette\nName: Ballistix - {name}\nColumns: {len(cols)}\n#\n")
            for c in cols:
                fh.write(f"{c[0]:3d} {c[1]:3d} {c[2]:3d}\t#{c[0]:02x}{c[1]:02x}{c[2]:02x}\n")
    sw = 16
    img = Image.new("RGB", (120 + sw * 9, sw * len(ALL)), (30, 30, 36))
    d = ImageDraw.Draw(img)
    for row, (name, cols) in enumerate(ALL.items()):
        d.text((2, row * sw + 3), name, fill=(220, 220, 220))
        for i, c in enumerate(cols):
            d.rectangle([120 + i * sw, row * sw, 120 + i * sw + sw - 1, row * sw + sw - 1], fill=c)
    img.save(os.path.join(out, "ballistix_palettes.png"))


if __name__ == "__main__":
    export(sys.argv[1] if len(sys.argv) > 1 else ".")
