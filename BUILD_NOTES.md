# Build notes for the local agent

This addon was written in an environment that could not download Minecraft, NeoForge or Create, so it has
**never been compiled**. Everything below is what the next agent needs to take it to a working jar.

## First build
```
./gradlew --refresh-dependencies dependencies --configuration compileClasspath   # resolves Create build number
./gradlew runData        # generates src/generated/resources (blockstates, models, loot, lang, tags, recipes, worldgen)
./gradlew build          # compile + unit tests
./gradlew runGameTestServer
./gradlew runClient
```
Commit `src/generated/resources` after `runData` succeeds.

## Versions (from Create's gradle.properties, tag mc1.21.1-6.0.10)
| thing | version |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.219 |
| ModDevGradle | 2.0.141 |
| Parchment | 2024.11.17 |
| Create | 6.0.10 (`create-1.21.1:6.0.10-<build>:slim`) |
| Ponder | 1.0.82+mc1.21.1 |
| Flywheel | 1.0.6 |
| Registrate | MC1.21-1.3.0+67 |
| JEI | 19.21.0.247 |
| CC: Tweaked | 1.116.1 |
| EMI, Jade | unverified — check the mavens |

## Likely compile hotspots
Listed in order of how likely they are to need a fix; all were checked against sources but not compiled.
1. **Vanilla method names under Parchment** (`Level#explode` overloads, `ServerLevel#sendParticles`,
   `Entity#setDeltaMovement`) — written from memory of 1.21.1 Mojang mappings.
2. **Flywheel visuals** (`content/**/…Visual.java`): Flywheel 1.0 API (`AbstractBlockEntityVisual`,
   `InstanceTypes.ORIENTED`, `Models.partial`). If a visual fails to compile, delete it and keep the
   BER fallback that every animated block also has; set `visual(...)` off in `CBBlockEntities`.
3. **JEI/EMI category constructors** — `CreateRecipeCategory.Info` shape.
4. **CC: Tweaked** `@LuaFunction` peripherals — API package `dan200.computercraft.api`.
5. **Jade** plugin annotations (`@WailaPlugin`) — package `snownee.jade.api`.
6. **Datagen worldgen** (`CBWorldgen`) — `BiomeModifiers.AddFeaturesBiomeModifier` constructor.

## What could not be verified here
- Client run, textures in game, Ponder scenes rendering, GameTests, dedicated server boot.
- Sound files: `sounds.json` entries point at our `.ogg` files; the `.ogg`s are synthesised by
  `art/tools/gen_sounds.py` (no copyrighted audio). Re-run it if a file is missing.
