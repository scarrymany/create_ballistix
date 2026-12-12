"""Compare native pixels, using Create from the local Gradle cache or CB_REFERENCE.

Usage: python -I art/tools/qa_sheet.py <repo_root> <out.png> <ours...> [-- <create textures...>]
Names are relative to textures/ without .png, for example block/duralumin_casing.
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw


def sheet(root, ours, theirs, out, scale=8, cols=6):
    sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "tools"))
    from preview import load_tex

    own = Path(root) / "src/main/resources/assets/create_ballistix/textures"
    tiles = []
    for name in ours:
        path = own / (name + ".png")
        with Image.open(path) as source:
            im = source.convert("RGBA")
        if im.height > im.width and path.with_suffix(".png.mcmeta").is_file():
            im = im.crop((0, 0, im.width, im.width))
        tiles.append((name, im))
    for name in theirs:
        tiles.append(("create:" + name, load_tex("create:" + name)))
    if not tiles:
        raise ValueError("Supply at least one texture")
    cell = 16 * scale
    cols = min(cols, len(tiles))
    rows = (len(tiles) + cols - 1) // cols
    img = Image.new("RGBA", (cols * (cell + 8) + 8, rows * (cell + 22) + 8), (48, 48, 52, 255))
    d = ImageDraw.Draw(img)
    for i, (name, t) in enumerate(tiles):
        x = 8 + (i % cols) * (cell + 8)
        y = 8 + (i // cols) * (cell + 22)
        if not t.getbbox():
            raise ValueError(f"Empty texture {name}")
        k = cell / max(t.size)
        if k >= 1:
            k = int(k)
        size = tuple(max(1, int(v * k)) for v in t.size)
        t = t.resize(size, Image.Resampling.NEAREST)
        bg = Image.new("RGBA", (cell, cell), (120, 120, 128, 255))
        bg.alpha_composite(t, ((cell - t.width) // 2, (cell - t.height) // 2))
        img.paste(bg, (x, y))
        colour = (255, 204, 120, 255) if name.startswith("create:") else (230, 230, 230, 255)
        d.text((x, y + cell + 4), name.split("/")[-1][:22], fill=colour)
    Path(out).parent.mkdir(parents=True, exist_ok=True)
    img.save(out)


if __name__ == "__main__":
    root, out, *args = sys.argv[1:]
    i = args.index("--") if "--" in args else len(args)
    sheet(root, args[:i], args[i + 1:], out)
