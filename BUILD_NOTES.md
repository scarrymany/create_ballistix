# Build notes for the local agent

This addon was written in a sandbox that could not download Minecraft, NeoForge or Create (their mavens were
blocked), so the mod itself has **never been compiled**. This file is what the next agent needs to take the
branch `claude/create-ballistix` to a working jar.

What *was* run in the sandbox:
- every resource generator (textures, models, blockstates, loot, recipes, tags, worldgen, lang, sounds, Ponder and
  GameTest structures), with the output committed;
- the 40 JUnit tests of the flight model and ballistic solver (`src/test/java/.../physics`), compiled with plain
  `javac` against JUnit 5.10.2: **40 passed, 0 failed**. That package has no Minecraft imports.

## 1. First build
```
./gradlew --refresh-dependencies dependencies --configuration compileClasspath   # resolves the Create build
./gradlew build                 # compile + JUnit tests (physics)
./gradlew runGameTestServer     # 7 GameTests in gametest/CBGameTests; exits non-zero on a failure
./gradlew runClient
```
There is **no `runData` step**. All resources are written by Python generators straight into
`src/main/resources` and are committed (see D-02 in DECISIONS.md). Do not add a datagen run: Registrate would
emit default blockstates and an `en_us.json` that clash with ours.

If `test` fails before running a single test because of the FML/NeoForge test bootstrap, delete the
`unitTest { ... }` block in `build.gradle`. The physics tests do not need Minecraft.

## 2. Regenerating resources (only if you change them)
Run from the repository root. Python 3.10+ with Pillow and numpy (`pip install pillow numpy`);
`gen_sounds.py` also needs `ffmpeg` built with libvorbis.

| command | writes |
|---|---|
| `python3 art/tools/gen_textures.py` | the 148 PNG textures in `assets/create_ballistix/textures` |
| `python3 tools/gen_resources.py` | blockstates, block/item models, loot tables, recipes, tags, worldgen, damage types, `sounds.json`, particles, en_us/ru_ru/uk_ua lang, Ponder `.nbt` scenes and the GameTest `platform.nbt` |
| `python3 art/tools/gen_sounds.py` | the 21 synthesised `.ogg` sounds |
| `python3 tools/gen_recipe_docs.py` | `docs/RECIPES.md` |
| `python3 tools/preview_sheets.py <dir>` | preview contact sheets (not part of the mod) |

`gen_resources.py` regenerates its files completely and fails loudly on a missing texture or a missing
ru/uk translation of a Ponder line. Ponder text is written in `CBPonderScenes.java`; the lang files are built
from it, so edit the Java and rerun the generator.

`reference/`, `art/reference_sheet.png` and `art/qa/` are git-ignored copies of Create's assets used only for
comparison. They are **All Rights Reserved** and must never be committed.

## 3. Versions (from Create's own gradle.properties, tag mc1.21.1-6.0.10)
| thing | version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.219 |
| ModDevGradle | 2.0.141 |
| Gradle | 8.14.3 |
| Parchment | 2024.11.17 |
| Create | 6.0.10 (`create_version=6.0.10-+`; pin the build number after the first resolve) |
| Ponder | 1.0.82 |
| Flywheel | 1.0.6 |
| Registrate | MC1.21-1.3.0+67 |
| JEI | 19.21.0.247 |
| CC: Tweaked | 1.116.1 |
| EMI, Jade | not verified; check maven.terraformersmc.com and Modrinth's maven |

## 4. Likely compile hotspots
Everything was written against the cloned sources of Create 6.0.10, Ponder, Flywheel, Registrate, NeoForge 21.1
and EMI 1.1.22, but not compiled. In rough order of risk:
1. **Vanilla names under Parchment**: `Level#explode` overloads, `ServerLevel#sendParticles`, the `Explosion`
   constructor, the chunk ticket API, `GameTestHelper` methods in `CBGameTests`.
2. **JEI**: `CreateRecipeCategory.Info` and `addFluidSlot` in `compat/jei`.
3. **EMI**: `compat/emi/BallistixEMI` (Mojang names on NeoForge: `ResourceLocation`, `Component`,
   `DataComponentPatch`).
4. **CC: Tweaked** peripherals in `compat/cc` (`dan200.computercraft.api`).
5. **Jade** plugin in `compat/jade` (`snownee.jade.api`).
6. **Generic inference** around `CBRecipeTypes#getType()`; add explicit type witnesses if javac complains.

Fix forward and keep the behaviour. If a fix needs a gameplay change, record it in DECISIONS.md.

## 5. Not verified here
- The game itself: client start, textures and models in game, block shapes, renderers, Ponder scenes, sounds.
- The 7 GameTests (written, not run).
- Dedicated server start (check that no client class is touched from common code).
- Balance: the numbers follow the spec and the server config, and were only checked in the pure-Java model.

## 6. After it builds
- Pin `create_version` and the EMI/Jade versions in `gradle.properties`.
- Play through `docs/GAMEPLAY.md` once and note anything odd in `KNOWN_ISSUES.md`.
- Update `PROGRESS.md` and `CHANGELOG.md`.
