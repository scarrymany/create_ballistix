"""Measure Create palettes in the configured Gradle JAR or CB_REFERENCE/create_assets.

Usage: python -I art/tools/extract_palettes.py [repo_root] [--check]
Writes art/palettes/create_<group>.gpl and art/palettes/create_palettes.png.
Only colour values are stored. With --check nothing is written.
"""
import argparse
import colorsys
import os
import sys
from collections import Counter
from io import BytesIO
from pathlib import Path

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "tools"))
from preview import archive

GROUPS = {
    "andesite": ["item/andesite_alloy.png", "block/andesite_block.png"],
    "brass": ["item/brass_ingot.png", "item/brass_sheet.png", "block/brass_block.png"],
    "copper": ["item/copper_sheet.png", "block/copper_casing.png"],
    "iron": ["item/iron_sheet.png"],
    "industrial_iron": ["block/industrial_iron_block.png"],
    "zinc": ["item/zinc_ingot.png", "block/zinc_block.png"],
    "casing_wood": ["block/andesite_casing.png", "block/brass_casing.png"],
    "railway_dark": ["block/railway_casing.png"],
    "accent_red": ["item/electron_tube.png", "block/redstone_link.png"],
    "precision": ["item/precision_mechanism.png"],
}


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def source(root):
    folder = Path(os.getenv("CB_REFERENCE", root / "reference")) / "create_assets/textures"
    if folder.is_dir():
        return {p.relative_to(folder).as_posix(): p for p in folder.glob("*/*.png")}
    jar = archive("create")
    prefix = "assets/create/textures/"
    return {key[len(prefix):]: BytesIO(jar.read(key)) for key in jar.namelist()
            if key.startswith((prefix + "block/", prefix + "item/")) and key.endswith(".png")
            and key[len(prefix):].count("/") == 1}


def pixels(path):
    with Image.open(path) as image:
        im = image.convert("RGBA")
    return im.get_flattened_data() if hasattr(im, "get_flattened_data") else im.getdata()


def colors_of(path, keep=None):
    cnt = Counter(px[:3] for px in pixels(path) if px[3] > 0)
    items = cnt.most_common(keep)
    return [c for c, _ in items]


def red_blue_accents(textures):
    reds, blues = Counter(), Counter()
    for sub in ("block", "item"):
        for name, path in sorted(textures.items()):
            if not name.startswith(sub + "/"):
                continue
            for px in pixels(path):
                if px[3] == 0:
                    continue
                h, s, v = colorsys.rgb_to_hsv(*(x / 255 for x in px[:3]))
                if s > 0.45 and v > 0.25:
                    if h < 0.03 or h > 0.93:
                        reds[px[:3]] += 1
                    elif 0.55 < h < 0.70:
                        blues[px[:3]] += 1
    return [c for c, _ in reds.most_common(10)], [c for c, _ in blues.most_common(10)]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("root", nargs="?", default=Path("."), type=Path)
    parser.add_argument("--check", action="store_true", help="Verify the GPL ramps without writing files")
    args = parser.parse_args()
    out = args.root / "art/palettes"
    textures = source(args.root)
    result = {}
    for name, files in GROUPS.items():
        result[name] = [c for f in files if f in textures for c in colors_of(textures[f], 12)]
    result["accent_red_all"], result["accent_blue_all"] = red_blue_accents(textures)
    if not all(result.values()):
        raise ValueError("Incomplete Create texture source")
    if not args.check:
        out.mkdir(parents=True, exist_ok=True)
    for name, cols in result.items():
        cols = result[name] = sorted(set(cols), key=lambda c: (lum(c), c))
        content = f"GIMP Palette\nName: Create reference - {name}\nColumns: 8\n#\n"
        content += "".join(f"{r:3d} {g:3d} {b:3d}\t#{r:02x}{g:02x}{b:02x}\n" for r, g, b in cols)
        path = out / f"create_{name}.gpl"
        if args.check:
            if path.read_text(encoding="utf8") != content:
                raise ValueError(f"Palette mismatch: {path}")
        else:
            path.write_text(content, encoding="utf8")

    if args.check:
        print(f"{len(result)} Create palettes match")
        return

    sw = 16
    width = sw * max(len(v) for v in result.values()) + 140
    img = Image.new("RGB", (width, sw * len(result)), (30, 30, 36))
    d = ImageDraw.Draw(img)
    for row, (name, cols) in enumerate(result.items()):
        d.text((2, row * sw + 3), name, fill=(220, 220, 220))
        for i, c in enumerate(cols):
            d.rectangle([140 + i * sw, row * sw, 140 + i * sw + sw - 1, row * sw + sw - 1], fill=c)
    img.save(out / "create_palettes.png")
    for k, v in result.items():
        print(k, " ".join("#%02x%02x%02x" % c for c in v))


if __name__ == "__main__":
    main()
