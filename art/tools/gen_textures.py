"""Generate every Ballistix texture into src/main/resources/assets/create_ballistix/textures.

Usage: python3 -I art/tools/gen_textures.py [repo_root]
"""
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import px  # noqa: E402

MODULES = ["tex_materials", "tex_items", "tex_rocket", "tex_machines", "tex_launch", "tex_misc", "tex_drone"]


def main():
    root = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..")
    out = os.path.join(root, "src", "main", "resources", "assets", "create_ballistix", "textures")
    sources = {}
    for m in MODULES:
        mod = __import__(m)
        mod.build()
        for name, (img, meta) in mod.T.items():
            if name in sources:
                raise ValueError(f"{name} defined by {m} and {sources[name]}")
            sources[name] = m
            if name == "_logo":
                px.save(img, os.path.join(root, "src", "main", "resources", "logo.png"))
            else:
                px.save(img, os.path.join(out, name + ".png"), meta)
    print(f"{len(sources)} textures generated")


if __name__ == "__main__":
    main()
