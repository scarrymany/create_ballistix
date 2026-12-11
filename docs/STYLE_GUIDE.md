# Create: Ballistix — style guide (derived from Create 6.0 textures)

Measured with `art/tools/extract_palettes.py` on Create's own textures (`reference/create_assets`, git-ignored).
Create's assets are All Rights Reserved: we store **only colour values** (`art/palettes/create_*.gpl`) and our own rules.
Every Ballistix texture is drawn by our generators in `art/tools/` from `art/palettes/ballistix_*.gpl`.

## Sizes
- Blocks 16x16 (669 of Create's block textures); 32x32 sheets for multi-part Blockbench models (179); 64/128 for big models.
- Items 16x16 (110 of 122). Omnidirectional connected textures: 128x128 (8x8 tiles). Vertical/horizontal CT: 32x32 (2x2).
- GUI sheets 256x256.

## Palettes
- 7–19 colours per 16x16 block texture, 8–9 per item. Ramps of 8–9 steps, strongly hue-shifted:
  - Brass: `#602f24 → #fffef5` — shadows red-brown, lights pale yellow.
  - Zinc: `#213b3f → #d6ffdc` — shadows teal, lights mint.
  - Andesite alloy: `#2b3635 → #e6e6db`; Iron sheet: `#353535 → #ffffff` (neutral).
  - Casing wood: `#301e0e → #82613a`; Copper: `#6d3421 → #fc9982`; Industrial iron `#2b2b2e → #989797` (warm grey).
- Ballistix ramps (`art/tools/palettes.py`): duralumin (cold blue-grey, distinct from iron), tungsten (graphite with warm cast),
  wolframite (brown-black + steel glints), bauxite (red-orange), nitre (warm whites), hazard yellow/dark, rocket red, fuel amber,
  propellant grey, glow (emissive), circuit green.

## Shading rules
- Light comes from the **top-left**. Top and left edges take the 2nd–3rd lightest step, bottom and right edges the darkest.
- Outline = darkest step of the material's own ramp (never pure black). Items outline only the bottom/right side fully;
  the lit top/left outline uses a mid-dark step.
- Soft contrast inside surfaces: neighbouring pixels differ by 1 ramp step; 2+ steps only for edges, rivets and seams.
- Specular highlights: 1–3 near-white pixels on the top-left of convex shapes.
- Noise is clustered (2–4 px patches), never single-pixel salt-and-pepper.

## Construction
- **Casings**: 1 px outer frame (lit top-left, dark bottom-right) + 1 px inner frame ring of the frame material, inset panel
  (wood planks for andesite/brass, dark metal for railway). The frame material identifies the tier. CT removes the frame on
  connected sides and leaves inner-corner notches.
- **Plates/sheets**: flat tilted rhombus in 3/4 view, thick bright top edge, dark 1 px underside.
- **Ingots**: slanted bar in 3/4 view, ~11x7 px footprint, 3 visible faces (top lightest, front mid, end dark).
- **Crushed ores**: 3–5 pebbles in a pile, each pebble with its own highlight; material colour on dark rock.
- **Ores**: stone base + clustered blobs of 3–4 ore colours, each blob with a 1 px dark shadow below/right. We render ores as a
  two-layer model (vanilla `minecraft:block/stone` / `deepslate` / `sandstone` referenced by ResourceLocation + our overlay),
  so no vanilla pixels are copied either.
- **Bolts and rivets**: 1 px light + 1 px dark diagonal pair; rivet rows every 3–4 px along seams.
- **Seams between plates**: 1 px dark line with a 1 px light line on its lower/right side.
- **Hazard stripes**: 45° bands, 3 px yellow / 3 px dark, yellow uses a 3-step ramp, dark uses a 2-step ramp.

## Models
- Blockbench JSON, elements on a 0.5 px grid, `texture_size` 32 for detailed parts; frames 2 px thick; gears rotated 22.5°/45°.
- Shared Create textures are referenced, not redrawn: `create:block/axis`, `create:block/axis_top`, `create:block/gearbox`,
  `create:block/andesite_casing`, `create:block/brass_casing`.
- Moving parts are separate partial models (`block/<name>/<part>.json`).
- Item display: `gui` rotation `[30, 45, 0]`, scale `0.625` (vanilla block default) — Create uses the same.

## QA loop
For each key texture: `art/tools/qa_sheet.py <id>` puts our texture x8 next to 4–6 related Create textures
(`art/qa/<id>.png`, git-ignored). Check palette, contrast, outline thickness, light direction, noise and silhouette; iterate.
