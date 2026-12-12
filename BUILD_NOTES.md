# Build notes for the local agent

For the 1.2.1 artwork, see the [visual review and regeneration steps](docs/VISUAL_REVIEW.md),
[object coverage](docs/visual_coverage.csv) and [technical coverage](docs/visual_technical.csv).
The review uses Create 6.0.10-281 and includes the client and server checks from 2026-12-12.

This addon was written in a sandbox that could not download Minecraft, NeoForge or Create. The first local
build (2026-12-11) needed one compile fix and three resource fixes (see CHANGELOG.md); `build`,
`runGameTestServer` and `runClient` now run cleanly. The notes below are kept for whoever works on it next.

What *was* run in the sandbox:
- every resource generator (textures, models, blockstates, loot, recipes, tags, worldgen, lang, sounds, Ponder and
  GameTest structures), with the output committed;
- the 40 JUnit tests of the flight model and ballistic solver (`src/test/java/.../physics`), compiled with plain
  `javac` against JUnit 5.10.2: **40 passed, 0 failed**. That package has no Minecraft imports.

## 1. First build
```
./gradlew --refresh-dependencies dependencies --configuration compileClasspath   # resolves the Create build
./gradlew build                 # compile + JUnit tests (physics)
./gradlew runGameTestServer     # 21 GameTests in gametest/CBGameTests; exits non-zero on a failure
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
| `python -I art/tools/gen_textures.py` | 163 PNG textures under `assets/create_ballistix/textures` and the project logo |
| `python -I tools/gen_resources.py --visual-only` | blockstates, block and item models |
| `python -I tools/check_visuals.py` | checks asset references, registry coverage and both CSV files against the sources |
| `python3 tools/gen_resources.py` | blockstates, block/item models, loot tables, recipes, tags, worldgen, damage types, `sounds.json`, particles, en_us/ru_ru/uk_ua lang, Ponder `.nbt` scenes and the GameTest `platform.nbt` |
| `python3 art/tools/gen_sounds.py` | the 21 synthesised `.ogg` sounds |
| `python3 tools/gen_recipe_docs.py` | `docs/RECIPES.md` |
| `python3 tools/preview_sheets.py <dir>` | preview contact sheets (not part of the mod) |

Without `--visual-only`, `gen_resources.py` regenerates its files completely and fails loudly on a missing texture or a missing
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
| Create | 6.0.10 (`create_version=6.0.10-281`) |
| Ponder | 1.0.82 |
| Flywheel | 1.0.6 |
| Registrate | MC1.21-1.3.0+67 |
| JEI | 19.21.0.247 |
| CC: Tweaked | 1.116.1 |
| EMI, Jade | not verified; check maven.terraformersmc.com and Modrinth's maven |

## 4. Likely compile hotspots in the original sandbox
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
7. **Client effects**: `ParticleEngine#createParticle`, `Particle#setParticleSpeed`/`scale`/`setLifetime` in
   `ClientFx#blockSpray`, and the `SimpleSoundInstance` constructors in `ClientFx`.

Fix forward and keep the behaviour. If a fix needs a gameplay change, record it in DECISIONS.md.

## 5. Checks left open in the original sandbox
- The game itself: client start, textures and models in game, block shapes, renderers, Ponder scenes, sounds.
- The 7 GameTests (written, not run).
- Dedicated server start (check that no client class is touched from common code).
- Balance: the numbers follow the spec and the server config, and were only checked in the pure-Java model.

## 5a. Effects to tune in game
Launch, flight and impact effects were written and the sounds checked by spectrogram, but nothing was seen or heard
in game. Tune these first, in this order (numbers are in the files named):
1. **Smoke sprites and tints** (`CreateBallistixClient#particles`): smoke, dust and the fireball reuse vanilla's
   `big_smoke` and `explosion` sprites with a tint. Check the colours against grass, sand and stone, and the sizes
   and growth (`Style`) of `plume_smoke`, `ignition_smoke`, `column_smoke` and `shock_dust`.
2. **Trail density** (`RocketFx.TRAIL_STEP`, 0.7 blocks): one unbroken line is the goal. Raise the step if frame
   rate drops on long flights; `maxEffectParticles` in the client config is the hard cap.
3. **Pad cloud** (`RocketFx#padBlast`, `ClientFx.padCloud(.., 180)`): how thick the cloud is while the clamps hold
   and how long it keeps rolling after liftoff.
4. **Engine sound crossfade** (`RocketSound#tick`): near roar fades out over `engineSoundRange`, far rumble fades in
   from 24 to 120 blocks. Listen at 30, 150 and 400 blocks. Doppler is clamped to 0.75..1.3.
5. **Blast sound layers** (`ClientFx#explosion`, the `band(..)` calls): crack under ~160 blocks, full blast under
   ~240, dull boom from 60 to 768, distant roll beyond 180. Check the hand-off at 150 and 350 blocks, and that at
   700 blocks the roll arrives about 2 seconds after the flash.
6. **Shake** (`ClientFx#explosion` `shakeAmount`, `RocketFx` 96-block pad rumble) and **flash** (`flash` decay in
   `ClientFx#tick`). Both scale with the client config.
7. **Block spray** (`ClientFx#blockSpray`): count, speed and chunk size of the ground pieces thrown up.
8. **Debris arcs** (`CraterJob`): falling blocks are now thrown harder for larger warheads; check they land around
   the crater and not far outside it.
9. **Lingering column and fire** (`ClientFx` `Emitter`): how long the smoke stands (400 ticks plus 40 per power)
   and how many fire patches burn (3, or 8 for incendiary).

## 6. After it builds
- Play through `docs/GAMEPLAY.md` once and note anything odd in `KNOWN_ISSUES.md`.
- Update `PROGRESS.md` and `CHANGELOG.md`.

## 7. Update 1.2.0 (branch `claude/update-1.2.0`)
Written in the sandbox again, without Minecraft: every changed Java file passes a parse-only `javac`, every Create,
NeoForge and own symbol it calls was looked up in the sources, the models were checked by `tools/check_models.py`
and by preview. GameTests: 21 in `CBGameTests` (9 new).

First built on the PC on 2026-12-11: `gradlew build` passed without changes, all 21 GameTests pass,
the dedicated server starts and the client reaches the title screen with no Ballistix resource or mixin errors.
The in-game checklist below has not been played through yet.

### Why it was not built in the sandbox
The sandbox can reach Maven Central and the Gradle plugin portal, but not `maven.neoforged.net`,
`maven.createmod.net`, `libraries.minecraft.net` or Mojang's launcher metadata, so NeoGradle cannot fetch NeoForge,
Minecraft or Create, and neither `gradlew build` nor `runGameTestServer` can run there. The first real build is on
the PC: `./gradlew build` then `./gradlew runGameTestServer`.

### What the review before hand-over checked
- `javac` attribution of the whole source tree against Create's own sources (Minecraft missing): no unresolved
  symbol on our classes or Create's; the only errors left are Minecraft and NeoForge types that were not on the path.
- Every lang key used in Java exists in en, ru and uk (521 keys each, same set), including the dynamic ones
  (`screen.defence.kind.*`, `osd.vision.*`, `drone.mode.*`, `launcher.*`).
- Every sound has a `sounds.json` entry, an `.ogg` and a subtitle; every particle has a JSON and a client provider;
  every packet is registered; every new block has a blockstate, item model and loot table; every recipe ingredient
  is a real item; every new entity has a renderer and a name.
- Client classes are only reached through `CBClientHooks` behind `executeOnClientOnly` or client-bound packets.
- Fixed in the review: the console screen lowercased its track kinds with the default locale (broke on Turkish);
  the console did not resync when only its count of linked radars or launchers changed; the launcher's goggles read
  the server config without the Ponder guard; the console's Ponder fallback zone (128) differed from the config
  default (96).

### Calls to check first if the build fails
1. `RenderType.textBackground()` vertex chain (`setColor(int)`, `setLight`) in `AirDefenceConsoleRenderer` and the
   scope screen.
2. `Entity#igniteForSeconds`, `BaseFireBlock.canBePlacedAt`, `BlockState#isFlammable` in `RocketDebrisEntity`.
3. `Level#holderLookup`, `FriendlyByteBuf#writeVector3f` in the intercept and photo packets.
4. `PacketDistributor.sendToPlayersNear` in `InterceptorEntity`.
5. Ponder `modifyBlockEntityNBT` in `CBPonderScenes#airDefence`: the console and launcher read their NBT with
   `clientPacket = true` there, so only the fields written for clients are set.
6. From the drone work: `MapColor.byId`, `Screenshot.takeScreenshot`, `MapItemSavedData.createFresh`,
   `RenderLevelStageEvent.Stage.AFTER_LEVEL`, and the target of `MinecraftMixin`.
7. `OrientedRotatingVisual` with `Direction.SOUTH -> DOWN` and `CachedBuffers.partialFacing(.., Direction.DOWN)` in
   `DroneJammerRenderer`: the half shaft must point down into the plinth.
8. `SmartBlockEntity#initialize` / `#invalidate` in `DroneJammerBlockEntity` (the jammer registry). If a jammer
   keeps jamming after it is broken, the registry missed the removal.

### In game, in this order
1. **Air defence loop**: radar dish on a shaft, console and a launcher within 16 blocks, launcher on 64 RPM and
   loaded. Fire a rocket at a point inside the zone: the scope shows it red with an impact cross, the launcher turns
   and fires, the interceptor meets it, the rocket breaks into burning debris. Fire one that lands outside the zone:
   it stays grey and nothing fires. One fired from a controller within 64 blocks of the console shows blue.
2. **Decoys**: a rocket with a Decoy Dispenser below the warhead fires flares when an interceptor closes in; about
   half the interceptors should be fooled (`decoyChance`).
3. **Late intercept**: a rocket stopped under 32 blocks still blows up where it lands.
4. **Scrap**: debris leaves Rocket Scrap; a Crushing Wheel gives nuggets.
5. **Shrapnel**: stand a zombie 10 blocks from a high-explosive hit in the open and one behind a wall. The open one
   is hurt, the covered one is not. Death message: "was cut down by shrapnel".
6. **Drone Jammer**: on 32 RPM it covers 16 blocks, on 256 RPM 64. Fly a drone towards it: the picture breaks up
   near the edge and the link drops further in, and the drone flies home. Redstone switches it off. Goggles show the
   radius. Break the jammer and check that drones fly normally again.
7. **Effects**: the engine sound changes from solid to liquid at staging; a glowing tail at night only; dust falls
   from a roof over you after a close hit (none outdoors); a few wreckage pieces after a ground hit.
8. **Ponder**: the air defence scene plays without errors in the main menu (the server config is not loaded there;
   the code falls back to defaults).
