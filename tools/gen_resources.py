"""Writes every hand-authored JSON resource of Create: Ballistix.

Run from the repository root:  python3 tools/gen_resources.py
Outputs go to src/main/resources (assets/create_ballistix and data/...). Use --visual-only for art changes.
"""
import argparse, json, os, sys
from pathlib import Path

sys.path.insert(0, os.path.dirname(__file__))
ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources")
ASSETS = os.path.join(ROOT, "assets", "create_ballistix")

import res_models


def write(base, rel, obj):
    path = Path(base) / rel
    content = json.dumps(obj, indent=2, ensure_ascii=False) + "\n"
    # Keep the existing line endings and timestamps of unrelated resources.
    if path.is_file() and path.read_text(encoding="utf-8") == content:
        return
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8", newline="\n")


REF = os.getenv("CB_REFERENCE", os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "reference"))
CREATE_TEX = os.path.join(REF, "create_assets", "textures")


def check_textures(out):
    missing = set()
    tex_root = os.path.join(ASSETS, "textures")
    for rel, m in out.items():
        if not rel.startswith("models/"):
            continue
        for v in (m.get("textures") or {}).values():
            if v.startswith("create_ballistix:"):
                path = os.path.join(tex_root, v.split(":", 1)[1] + ".png")
                if not os.path.exists(path):
                    missing.add(v)
            elif v.startswith("create:") and os.path.isdir(CREATE_TEX):
                # Create's own textures, referenced by name; checked against a local copy of Create's
                # assets (reference/, git-ignored) when there is one
                if not os.path.exists(os.path.join(CREATE_TEX, v.split(":", 1)[1] + ".png")):
                    missing.add(v)
    return missing


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--visual-only", action="store_true",
                        help="Write just blockstates and models. Leaves recipes, languages and schematics untouched.")
    args = parser.parse_args()
    modules = [res_models]
    if not args.visual_only:
        import res_data, res_lang, res_misc
        modules += [res_data, res_lang, res_misc]
    n = 0
    for mod in modules:
        mod.build()
        for rel, obj in getattr(mod, "OUT", {}).items():
            write(ASSETS, rel, obj)
            n += 1
        for rel, obj in getattr(mod, "DATA", {}).items():
            write(os.path.join(ROOT, "data"), rel, obj)
            n += 1
        for rel, obj in getattr(mod, "ROOT_OUT", {}).items():
            write(ROOT, rel, obj)
            n += 1
    if not args.visual_only:
        import gen_ponder_schematics
        gen_ponder_schematics.main()
    missing = check_textures(res_models.OUT)
    print(f"{n} resources generated")
    if missing:
        print("MISSING TEXTURES:", *sorted(missing), sep="\n  ")
        sys.exit(1)


if __name__ == "__main__":
    main()
