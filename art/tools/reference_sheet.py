"""Build art/reference_sheet.png: every Create block/item texture at x8 (git-ignored, reference only).

Usage: python3 -I art/tools/reference_sheet.py <repo_root> [scale]
"""
import os
import sys

from PIL import Image, ImageDraw

ROOT = sys.argv[1] if len(sys.argv) > 1 else "."
SCALE = int(sys.argv[2]) if len(sys.argv) > 2 else 8
TEX = os.path.join(ROOT, "reference", "create_assets", "textures")


def main():
    files = []
    for sub in ("block", "item"):
        for dp, _, fs in os.walk(os.path.join(TEX, sub)):
            for f in sorted(fs):
                if f.endswith(".png"):
                    files.append(os.path.join(dp, f))
    cell = 16 * SCALE + 4
    cols = 32
    rows = (len(files) + cols - 1) // cols
    sheet = Image.new("RGBA", (cols * cell, rows * (cell + 10)), (36, 36, 44, 255))
    d = ImageDraw.Draw(sheet)
    for i, f in enumerate(files):
        im = Image.open(f).convert("RGBA")
        w = min(im.size[0], 16)
        im = im.crop((0, 0, w, w)).resize((16 * SCALE, 16 * SCALE), Image.NEAREST)
        x, y = (i % cols) * cell, (i // cols) * (cell + 10)
        sheet.alpha_composite(im, (x, y))
        d.text((x, y + 16 * SCALE + 1), os.path.basename(f)[:20], fill=(200, 200, 200, 255))
    sheet.save(os.path.join(ROOT, "art", "reference_sheet.png"))
    print(len(files), "textures ->", sheet.size)


if __name__ == "__main__":
    main()
