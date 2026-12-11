"""QA contact sheets: our textures x8 beside related Create textures (reference/create_assets, git-ignored).

Usage: python3 -I art/tools/qa_sheet.py <repo_root> <out.png> <ours...> [-- <create textures...>]
Names are paths under textures/ without .png, e.g. block/duralumin_casing.
"""
import os
import sys

from PIL import Image, ImageDraw


def load(path):
    im = Image.open(path).convert("RGBA")
    if im.height > im.width:  # animated strip: first frame
        im = im.crop((0, 0, im.width, im.width))
    return im


def sheet(root, ours, theirs, out, scale=8, cols=6):
    own = os.path.join(root, "src", "main", "resources", "assets", "create_ballistix", "textures")
    ref = os.path.join(root, "reference", "create_assets", "textures")
    tiles = [(n, os.path.join(own, n + ".png")) for n in ours] + \
            [("create:" + n, os.path.join(ref, n + ".png")) for n in theirs]
    cell = 16 * scale
    rows = (len(tiles) + cols - 1) // cols
    img = Image.new("RGBA", (cols * (cell + 8) + 8, rows * (cell + 22) + 8), (48, 48, 52, 255))
    d = ImageDraw.Draw(img)
    for i, (name, p) in enumerate(tiles):
        x = 8 + (i % cols) * (cell + 8)
        y = 8 + (i // cols) * (cell + 22)
        if os.path.exists(p):
            t = load(p)
            k = cell // max(t.width, t.height)
            t = t.resize((t.width * k, t.height * k), Image.NEAREST)
            bg = Image.new("RGBA", t.size, (120, 120, 128, 255))
            bg.alpha_composite(t)
            img.paste(bg, (x, y))
        d.text((x, y + cell + 4), name.split("/")[-1][:22], fill=(230, 230, 230, 255))
    os.makedirs(os.path.dirname(out), exist_ok=True)
    img.save(out)


if __name__ == "__main__":
    root = sys.argv[1]
    out = sys.argv[2]
    args = sys.argv[3:]
    if "--" in args:
        i = args.index("--")
        ours, theirs = args[:i], args[i + 1:]
    else:
        ours, theirs = args, []
    sheet(root, ours, theirs, out)
