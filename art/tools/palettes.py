"""Ballistix palettes (dark -> light ramps), built to Create's rules: 7-9 steps, hue-shifted
shadows (cooler/redder) and highlights (warmer/paler), darkest step used as outline (never pure black).

Run as a script to export art/palettes/ballistix_*.gpl and art/palettes/ballistix_palettes.png.
"""
import os
import sys


def h(s):
    s = s.lstrip("#")
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


def ramp(*hexes):
    return [h(x) for x in hexes]


# Light, cold, slightly blue aluminium alloy — clearly different from Create's neutral iron.
DURALUMIN = ramp("#252a3a", "#343c50", "#485268", "#5f6b82", "#7a879b", "#98a5b5", "#b7c2ce", "#d5dde6", "#eff4f8")
# Dark graphite with a faint warm cast.
TUNGSTEN = ramp("#151316", "#1e1b1e", "#2a2527", "#363031", "#453c3b", "#554a46", "#685a53", "#7f6f65", "#a08f82")
# Dark brown-black ore crystals with steel glints.
WOLFRAMITE = ramp("#140f0e", "#211915", "#30241e", "#433229", "#5a4436", "#76604e", "#8e8f98", "#c3c7d0")
# Red-orange laterite stone (bauxite).
BAUXITE = ramp("#3a1712", "#52211a", "#6b2d20", "#843a26", "#9c4a2f", "#b15c3a", "#c27049", "#d4875d", "#e3a27a")
# White saltpetre crystals.
NITRE = ramp("#6f6a5c", "#8f8a7a", "#ada899", "#c9c5b8", "#dfdcd2", "#efede6", "#fbfaf6", "#ffffff")
# Hazard stripe yellow and its dark partner.
HAZARD_YELLOW = ramp("#6e4e0c", "#9a7212", "#c4961c", "#e2b52c", "#f4d052", "#ffe98c")
HAZARD_DARK = ramp("#141315", "#1e1c1f", "#29262a", "#353135")
# Rocket marking red (close to Create's red accents, slightly orange in the lights).
ROCKET_RED = ramp("#3e0b10", "#5e1216", "#83191b", "#a8231f", "#cc3526", "#e85537", "#f8835e")
# Fluids
ROCKET_FUEL = ramp("#5c2f05", "#82450a", "#a9610f", "#cd8116", "#e8a326", "#f7c44a", "#ffe08a")
PROPELLANT = ramp("#5a5653", "#726e6a", "#8b8782", "#a4a09a", "#bdb9b3", "#d4d1cb", "#e8e6e1")
# Heat / glow (emissive overlays)
GLOW = ramp("#6b1a05", "#a3300a", "#d65512", "#f5841f", "#ffb43c", "#ffdd7a", "#fff6c9")
# Copper-tinged electronics green (guidance circuit board)
CIRCUIT = ramp("#0f2a22", "#163d30", "#1f5341", "#2b6b52", "#3c8566", "#58a27c", "#86c49c")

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
