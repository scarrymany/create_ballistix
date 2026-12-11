"""Extract reference palettes from Create's textures (reference/create_assets, not committed).

Usage: python3 -I art/tools/extract_palettes.py <repo_root>
Writes art/palettes/create_<group>.gpl and art/palettes/create_palettes.png.
Only colour values are stored (no pixels of Create's textures).
"""
import colorsys
import os
import sys
from collections import Counter

from PIL import Image, ImageDraw

ROOT = sys.argv[1] if len(sys.argv) > 1 else "."
TEX = os.path.join(ROOT, "reference", "create_assets", "textures")
OUT = os.path.join(ROOT, "art", "palettes")

GROUPS = {
    "andesite": ["item/andesite_alloy.png", "block/andesite_block.png"],
    "brass": ["item/brass_ingot.png", "item/brass_sheet.png", "block/brass_block.png"],
    "copper": ["item/copper_sheet.png", "block/copper_casing.png"],
    "iron": ["item/iron_sheet.png"],
    "industrial_iron": ["block/industrial_iron_block.png"],
    "zinc": ["item/zinc_ingot.png", "block/zinc_block.png"],
    "casing_wood": ["block/andesite_casing.png", "block/brass_casing.png"],
    "railway_dark": ["block/railway_casing.png"],
    "accent_red": ["item/electron_tube.png", "block/redstone_link.png" if os.path.exists(os.path.join(TEX, "block/redstone_link.png")) else "item/electron_tube.png"],
    "precision": ["item/precision_mechanism.png"],
}


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def colors_of(path, keep=None):
    im = Image.open(path).convert("RGBA")
    cnt = Counter(px[:3] for px in im.getdata() if px[3] > 0)
    items = cnt.most_common(keep)
    return [c for c, _ in items]


def red_blue_accents():
    reds, blues = Counter(), Counter()
    for sub in ("block", "item"):
        d = os.path.join(TEX, sub)
        for f in os.listdir(d):
            if not f.endswith(".png"):
                continue
            im = Image.open(os.path.join(d, f)).convert("RGBA")
            for px in im.getdata():
                if px[3] == 0:
                    continue
                h, s, v = colorsys.rgb_to_hsv(*(x / 255 for x in px[:3]))
                if s > 0.45 and v > 0.25:
                    if h < 0.03 or h > 0.93:
                        reds[px[:3]] += 1
                    elif 0.55 < h < 0.70:
                        blues[px[:3]] += 1
    return [c for c, _ in reds.most_common(10)], [c for c, _ in blues.most_common(10)]


def write_gpl(name, cols):
    cols = sorted(set(cols), key=lum)
    with open(os.path.join(OUT, f"create_{name}.gpl"), "w") as fh:
        fh.write(f"GIMP Palette\nName: Create reference - {name}\nColumns: 8\n#\n")
        for c in cols:
            fh.write(f"{c[0]:3d} {c[1]:3d} {c[2]:3d}\t#{c[0]:02x}{c[1]:02x}{c[2]:02x}\n")
    return cols


def main():
    os.makedirs(OUT, exist_ok=True)
    result = {}
    for name, files in GROUPS.items():
        cols = []
        for f in files:
            p = os.path.join(TEX, f)
            if os.path.exists(p):
                cols += colors_of(p, 12)
        result[name] = write_gpl(name, cols)
    reds, blues = red_blue_accents()
    result["accent_red_all"] = write_gpl("accent_red_all", reds)
    result["accent_blue_all"] = write_gpl("accent_blue_all", blues)

    sw = 16
    width = sw * max(len(v) for v in result.values()) + 140
    img = Image.new("RGB", (width, sw * len(result)), (30, 30, 36))
    d = ImageDraw.Draw(img)
    for row, (name, cols) in enumerate(result.items()):
        d.text((2, row * sw + 3), name, fill=(220, 220, 220))
        for i, c in enumerate(cols):
            d.rectangle([140 + i * sw, row * sw, 140 + i * sw + sw - 1, row * sw + sw - 1], fill=c)
    img.save(os.path.join(OUT, "create_palettes.png"))
    for k, v in result.items():
        print(k, " ".join("#%02x%02x%02x" % c for c in v))


if __name__ == "__main__":
    main()
