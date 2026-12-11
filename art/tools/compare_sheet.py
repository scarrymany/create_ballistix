"""Side-by-side sheets: each Ballistix texture next to the Create texture it should sit beside in game.

Usage: python3 -I art/tools/compare_sheet.py <out_dir>
Reads Create's textures from reference/create_assets (git-ignored, All Rights Reserved): the sheets are for review
only and must never be committed.
"""
import os
import sys as _sys
_sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, "..", "..")
OURS = os.path.join(ROOT, "src", "main", "resources", "assets", "create_ballistix", "textures")
THEIRS = os.path.join(ROOT, "reference", "create_assets", "textures")
# Ad Astra (MIT code, All Rights Reserved assets): a local clone outside the repo, read only for these sheets
ADASTRA = os.environ.get("ADASTRA_ASSETS", "/home/claude/ref/adastra/src/main/resources/assets/ad_astra/textures")
VANILLA_BASE = {"wolframite_ore_overlay": "stone", "deepslate_wolframite_ore_overlay": "deepslate",
                "nitre_ore_overlay": "sandstone"}

SHEETS = {
    "01_materials": [
        ("block/duralumin_casing", "block/andesite_casing"),
        ("block/tungsten_casing", "block/railway_casing"),
        ("block/duralumin_block", "block/zinc_block"),
        ("block/tungsten_block", "block/industrial_iron_block"),
        ("block/wolframite_ore_overlay", "block/zinc_ore"),
        ("block/deepslate_wolframite_ore_overlay", "block/deepslate_zinc_ore"),
        ("block/nitre_ore_overlay", "block/zinc_ore"),
        ("block/raw_wolframite_block", "block/raw_zinc_block"),
        ("block/bauxite", "block/palettes/stone_types/natural/crimsite_1"),
        ("block/cut_bauxite", "block/palettes/stone_types/cut/crimsite_cut"),
        ("block/cut_bauxite_bricks", "block/palettes/stone_types/brick/crimsite_cut_brick"),
        ("block/polished_cut_bauxite", "block/palettes/stone_types/polished/crimsite_cut_polished"),
        ("block/duralumin_framed_glass", "block/palettes/framed_glass"),
        ("block/duralumin_gearbox", "block/gearbox"),
        ("block/duralumin_encased_cogwheel_side", "block/andesite_encased_cogwheel_side"),
        ("block/launch_plating_top", "block/industrial_iron_block"),
    ],
    "02_items": [
        ("item/tungsten_ingot", "item/zinc_ingot"),
        ("item/duralumin_ingot", "item/andesite_alloy"),
        ("item/duralumin_sheet", "item/iron_sheet"),
        ("item/tungsten_nugget", "item/zinc_nugget"),
        ("item/duralumin_nugget", "item/zinc_nugget"),
        ("item/raw_wolframite", "item/raw_zinc"),
        ("item/crushed_raw_wolframite", "item/crushed_raw_zinc"),
        ("item/nitre", "item/cinder_flour"),
        ("item/guidance_circuit", "item/precision_mechanism"),
        ("item/incomplete_guidance_circuit", "item/incomplete_precision_mechanism"),
        ("item/rocket_nozzle", "item/brass_hand"),
        ("item/rocket_nozzle_blank", "item/andesite_alloy"),
        ("item/target_designator", "item/goggles"),
    ],
    # "aa:" = Ad Astra; "create:" picks Create when a sheet mixes both
    "03_rocket": [
        ("block/rocket_hull", "aa:block/steel_plating"),
        ("block/rocket_band", "aa:block/steel_panel"),
        ("block/rocket_rail", "aa:block/steel_pillar"),
        ("block/rocket_hull_end", "aa:block/steel_plateblock"),
        ("block/nose_cone", "aa:item/rocket_nose_cone"),
        ("block/fin_section_fin", "aa:item/rocket_fin"),
        ("block/rocket_window", "create:block/palettes/framed_glass"),
        ("block/rocket_pipe", "create:block/fluid_tank"),
        ("block/liquid_fuel_tank", "create:block/fluid_tank_window"),
        ("block/rocket_nozzle_bell", "create:block/industrial_iron_block"),
        ("block/he_warhead", "aa:block/steel_factory_block"),
        ("block/guidance_module", "create:block/brass_casing"),
        ("block/stage_separator", "aa:entity/rocket/tier_1_rocket"),
    ],
}


def load(path, vanilla=None):
    p = path + ".png"
    if not os.path.exists(p):
        return None
    img = Image.open(p).convert("RGBA")
    img = img.crop((0, 0, min(img.width, 16), min(img.height, 16))) if img.height > img.width else img
    if img.width > 16 and img.height == img.width:
        img = img.crop((0, 0, 16, 16)) if "connected" in path else img
    return img


def vanilla_base(name):
    # vanilla textures are not in this repo; approximate the stone behind an overlay with a soft noisy tile
    from shade import fbm, stretch, Field
    tones = {"stone": [(88, 88, 88), (110, 110, 110), (125, 125, 125), (140, 140, 140), (152, 152, 152)],
             "deepslate": [(52, 52, 58), (64, 64, 70), (77, 77, 82), (90, 90, 96)],
             "sandstone": [(190, 175, 128), (206, 192, 145), (216, 203, 155), (226, 215, 172)]}
    n = fbm(len(name) * 7, octaves=((4, .4), (8, .35), (16, .25)))
    f = Field()
    for x, y in f.each():
        f[x, y] = .5 + (n[x, y] - .5) * 1.6
    return f.to_image(stretch([c + (255,) for c in tones[name]], 6))


def main(out):
    os.makedirs(out, exist_ok=True)
    S = 8
    cell = 16 * S
    for sheet, pairs in SHEETS.items():
        cols = 4
        rows = (len(pairs) + cols - 1) // cols
        W = cols * (2 * cell + 40)
        H = 40 + rows * (cell + 34)
        im = Image.new("RGB", (W, H), (38, 38, 44))
        d = ImageDraw.Draw(im)
        d.text((10, 12), f"Create: Ballistix ({sheet[3:]}): ours on the left, reference on the right", fill=(230, 230, 230))
        for i, (ours, theirs) in enumerate(pairs):
            x = (i % cols) * (2 * cell + 40) + 10
            y = 40 + (i // cols) * (cell + 34)
            name = ours.split("/")[-1]
            a = load(os.path.join(OURS, ours))
            if name in VANILLA_BASE and a is not None:
                base = vanilla_base(VANILLA_BASE[name])
                base.alpha_composite(a)
                a = base
            if theirs.startswith("aa:"):
                b = load(os.path.join(ADASTRA, theirs[3:]))
            else:
                b = load(os.path.join(THEIRS, theirs.split(":", 1)[-1]))
            for img, ox in ((a, 0), (b, cell + 4)):
                if img is None:
                    d.rectangle([x + ox, y, x + ox + cell - 1, y + cell - 1], outline=(90, 90, 90))
                    continue
                img = img.resize((cell, cell * img.height // img.width), Image.NEAREST)
                im.paste(img, (x + ox, y), img)
            d.text((x, y + cell + 4), name, fill=(220, 220, 220))
            src = "Ad Astra: " if theirs.startswith("aa:") else "Create: "
            d.text((x + cell + 4, y + cell + 18), src + theirs.split("/")[-1], fill=(150, 150, 150))
        im.save(os.path.join(out, f"compare_{sheet}.png"))
        print("wrote", sheet)


if __name__ == "__main__":
    main(sys.argv[1])
