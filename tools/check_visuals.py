"""Cross-check Ballistix visual IDs, references and optional client/JAR output.

Run after gen_textures.py and gen_resources.py --visual-only. See docs/VISUAL_REVIEW.md.
"""
import argparse
import csv
import json
import re
import sys
from collections import Counter, defaultdict
from pathlib import Path
from zipfile import ZipFile

from PIL import Image, ImageChops

sys.path.insert(0, str(Path(__file__).resolve().parent))
import preview

ROOT = Path(__file__).resolve().parents[1]
ASSETS = Path(preview.OURS)
JAVA = ROOT / "src/main/java/com/scarrymany/createballistix/registry"
NS = "create_ballistix"


def java(name):
    return (JAVA / f"CB{name}.java").read_text(encoding="utf8")


def registry():
    """Read the Registrate declarations including the block/item convenience methods."""
    blocks = java("Blocks")
    direct = re.findall(r'\.block\("(\w+)"([^;]+);', blocks)
    sections = set(re.findall(r'(?:segment|warhead)\("(\w+)"', blocks))
    fluids = set(re.findall(r'\.fluid\("(\w+)"', java("Fluids")))
    block_items = {n for n, body in direct if ".simpleItem()" in body or ".item(" in body}
    items = set(re.findall(r'(?:\.item|ingredient)\("(\w+)"', java("Items")))
    return {
        "block": {n for n, _ in direct} | sections | fluids,
        "item": block_items | sections | items | {n + "_bucket" for n in fluids},
        "be": set(re.findall(r'\.blockEntity\("(\w+)"', java("BlockEntities"))),
        "entity": set(re.findall(r'\.entity\("(\w+)"', java("Entities"))),
        "particle": set(re.findall(r'simple\("(\w+)"', java("Particles"))),
        "fluid": fluids | {"flowing_" + n for n in fluids},
    }


def compare(label, expected, actual):
    if expected != actual:
        raise ValueError(f"{label} missing {sorted(expected - actual)}, extra {sorted(actual - expected)}")


def models_in(data):
    if isinstance(data, dict):
        for key, value in data.items():
            if key in ("model", "parent"):
                yield value
            else:
                yield from models_in(value)
    elif isinstance(data, list):
        for value in data:
            yield from models_in(value)


def require(link, folder, suffix):
    ns, name = link.split(":", 1) if ":" in link else ("minecraft", link)
    if folder == "models" and name.startswith("builtin/"):
        return
    preview.resource(ns, f"{folder}/{name}.{suffix}")


def assets(ids):
    for group, folder in (("block", "blockstates"), ("item", "models/item"), ("particle", "particles")):
        compare(folder, ids[group], {p.stem for p in (ASSETS / folder).glob("*.json")})

    partials = set(re.findall(r'block\("([\w/]+)"', java("PartialModels")))
    models = {f"{NS}:block/{name}" for name in partials}
    models.update(f"{NS}:item/{name}" for name in ids["item"])
    # The lathe sheet also renders the workpiece as a separate static assembly.
    models.add(f"{NS}:block/nozzle_lathe/preview_blank")
    for folder in ("blockstates", "models"):
        for path in sorted((ASSETS / folder).rglob("*.json")):
            data = json.loads(path.read_text(encoding="utf8"))
            models.update(models_in(data))
            for link in data.get("textures", {}).values():
                if not link.startswith("#"):
                    require(link, "textures", "png")
    for link in sorted(models):
        require(link, "models", "json")
    compare("model references", {link.split(":")[1] for link in models if link.startswith(NS + ":")},
            {p.relative_to(ASSETS / "models").with_suffix("").as_posix() for p in (ASSETS / "models").rglob("*.json")})

    shifts = re.findall(r'(?:omni\(|ct\(AllCTTypes\.\w+, )"(\w+)"', java("SpriteShifts"))
    for name in shifts:
        for suffix in ("", "_connected"):
            require(f"{NS}:block/{name}{suffix}", "textures", "png")
    for name in ids["fluid"]:
        if not name.startswith("flowing_"):
            for suffix in ("still", "flow"):
                require(f"{NS}:block/{name}_{suffix}", "textures", "png")
    for name in ids["particle"]:
        for link in json.loads((ASSETS / "particles" / f"{name}.json").read_text())["textures"]:
            ns, texture = link.split(":")
            require(f"{ns}:particle/{texture}", "textures", "png")
    print(f"{len(partials)} partials, {len(shifts)} CT bindings, {len(set(shifts))} connected sheets")
    return partials


def check_coverage(objects, technical, ids):
    """Verify table contents against source files, independently of any test world."""
    references = defaultdict(set)
    for row in objects:
        key = row["id"]
        expected = {r for r in ("block", "item") if key in ids[r]}
        compare(key + " registries", expected, set(row["registries"].split("+")))
        for field in ("models", "textures"):
            references[field].update(filter(None, row[field].split(" | ")))
        if "block" in expected and row["blockstate"] != f"blockstates/{key}.json":
            raise ValueError(f"Wrong blockstate for {key}")
        if not 2 <= len(set(row["analogues"].split(" | "))) <= 3:
            raise ValueError(f"Check Create references for {key}")
        for link in row["java"].split(" | "):
            if not link.startswith("Create/MC ") and not (JAVA.parent / link).is_file():
                raise ValueError(f"{key}: unknown source {link}")

    counts = Counter()
    for row in technical:
        if row["owner"] not in ids["block"] | ids["item"]:
            raise ValueError(f"Unknown owner for {row['id']}")
        if row["type"] == "state":
            counts[row["owner"]] += 1
        if row["type"] == "particle":
            for resource in row["resources"].split(" | "):
                if resource.startswith(NS + ":textures/"):
                    references["textures"].add(resource.split("/", 1)[1])
    for obj in objects:
        if int(obj["state_count"]) != counts[obj["id"]]:
            raise ValueError(f"State count mismatch for {obj['id']}")
    for folder, names in references.items():
        root = ASSETS / folder
        compare(folder + " in coverage", {p.relative_to(root).as_posix() for p in root.rglob("*") if p.is_file()}, names)
    print(f"{len(objects)} objects, {len(technical)} technical rows, {sum(counts.values())} states in coverage")


def check_slots(path, items):
    """Isolated client samples have a seven-pixel margin on each side of a GUI slot."""
    names = (path / "inspection.txt").read_text(encoding="utf8").splitlines()
    own = {s for s in items if s.startswith(NS + ":")}
    compare("isolated slots", own, {s for s in names if s.startswith(NS + ":")})
    if len(names) != len(set(names)):
        raise ValueError("Duplicate isolated slot")
    for scale, prefix, cols, rows in ((1, "66", 46, 28), (7, "64", 6, 4)):
        size = 30 * scale
        background = Image.new("RGB", (size, size), "#8b8b8b")
        for start in range(0, len(names), cols * rows):
            page = path / f"{prefix}-{start}.png"
            with Image.open(page) as capture:
                image = capture.convert("RGB")
            for i, name in enumerate(names[start:start + cols * rows]):
                if name not in own:
                    continue
                x, y = i % cols * size, i // cols * size
                tile = image.crop((x, y, x + size, y + size))
                box = ImageChops.difference(tile, background).getbbox()
                if not box or min(box[0], box[1], size - box[2], size - box[3]) < 7 * scale:
                    raise ValueError(f"{name}: empty or overflowing slot at {scale}x in {page.name}: {box}")
        print(f"{len(own)} isolated GUI slots fit at {scale}x")


def check_packed(sheet):
    """The test client draws a 4 x 8 array of dynamic items with GUI scale 8."""
    with Image.open(sheet) as capture:
        page = capture.convert("RGB")
    side = 16 * 8
    empty = Image.new("RGB", (side, side), "#8b8b8b")
    outer = Image.new("RGB", page.size, "#353336")
    padding = []
    for i in range(32):
        x, y = 76 + (i % 8) * 160, 96 + (i // 8) * 160
        area = (x, y, x + side, y + side)
        box = ImageChops.difference(page.crop(area), empty).getbbox()
        if not box:
            raise ValueError(f"Empty dynamic item in slot {i} of {sheet.name}")
        padding.append(min(box[0], box[1], side - box[2], side - box[3]))
        page.paste("#353336", area)
    if ImageChops.difference(page, outer).getbbox():
        raise ValueError(f"Dynamic item crosses the slot boundary in {sheet.name}")
    print(f"{len(padding)} dynamic samples at 8x, minimum margin {min(padding)} px")


def check_captures(path, ids, objects, technical):
    actual = defaultdict(set)
    for line in (path / "registry.txt").read_text().splitlines():
        kind, key = line.split()
        actual[kind].add(key)
    compare("registries", set(ids), set(actual))
    for k, names in ids.items():
        compare("client " + k, names, actual[k])
    states = []
    for line in (path / "states.txt").read_text().splitlines():
        match = re.match(r"Block\{" + NS + r":(\w+)\}(?:\[([^\]]*)\])? ", line)
        if not match or "missing=false" not in line:
            raise ValueError("Unknown or missing baked model: " + line)
        states.append(f"{match[1]}[{match[2] or 'default'}]")
    if not states or len(states) != len(set(states)):
        raise ValueError("Empty or duplicate client states")
    compare("client states", {r["id"] for r in technical if r["type"] == "state"}, set(states))
    items = set((path / "ids.txt").read_text().splitlines())
    compare("client items", ids["item"], {s.split(":")[1].split("@")[0] for s in items if s.startswith(NS + ":")})
    for row in objects:
        for link in row["analogues"].split(" | "):
            # Fluids and encased drives are world-only references.
            if link not in items and "item" in row["registries"]:
                raise ValueError(f"{row['id']}: absent reference {link}")
    print(f"{len(states)} baked block states, {len(items)} client inventory samples")
    if (path / "inspection.txt").is_file():
        check_slots(path, items)
    # A raw replay keeps all shots together. The local gallery groups them by use.
    scenes = path.parent / "scenes" if (path.parent / "scenes").is_dir() else path
    if (scenes / "40-lengths.png").is_file():
        check_packed(scenes / "40-lengths.png")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--captures", type=Path, help="Client dump with registry.txt, states.txt and ids.txt")
    parser.add_argument("--jar", type=Path, help="Compare packaged resources byte for byte")
    args = parser.parse_args()
    ids = registry()
    catalog = ids["block"] | ids["item"]
    print({k: len(v) for k, v in ids.items()}, f"{len(catalog)} unique block/item IDs")
    partials = assets(ids)
    tables = {}
    ct = set(re.findall(r'(\w+) = (?:omni|ct)\(', java("SpriteShifts")))
    for file, expected in (("visual_coverage.csv", {"object": catalog}),
                           ("visual_technical.csv", {**{k: ids[k] for k in ("be", "entity", "fluid", "particle")},
                                                     "partial": partials, "ct": ct})):
        with (ROOT / "docs" / file).open(encoding="utf-8-sig", newline="") as f:
            tables[file] = entries = list(csv.DictReader(f))
        keys = {(r["type"], r["id"]) for r in entries}
        if len(keys) != len(entries):
            raise ValueError(f"Duplicate rows in {file}")
        for kind, names in expected.items():
            compare(file + "/" + kind, names, {n for k, n in keys if k == kind})
    objects, technical = tables["visual_coverage.csv"], tables["visual_technical.csv"]
    check_coverage(objects, technical, ids)
    if args.captures:
        check_captures(args.captures, ids, objects, technical)
    if args.jar:
        with ZipFile(args.jar) as jar:
            if jar.testzip() or len(jar.namelist()) != len(set(jar.namelist())):
                raise ValueError("Corrupt or duplicate entries in JAR")
            files = [p for p in ASSETS.rglob("*") if p.is_file()]
            prefix = f"assets/{NS}/"
            compare("JAR assets", {p.relative_to(ASSETS).as_posix() for p in files},
                    {k[len(prefix):] for k in jar.namelist() if k.startswith(prefix) and not k.endswith("/")})
            for p in files:
                key = f"assets/{NS}/" + p.relative_to(ASSETS).as_posix()
                if jar.read(key) != p.read_bytes():
                    raise ValueError("Wrong JAR content: " + key)
            print(f"{len(files)} assets match {args.jar.name}")


if __name__ == "__main__":
    main()
