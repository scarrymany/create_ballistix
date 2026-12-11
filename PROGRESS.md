# Progress

Legend: [x] done and checked in the sandbox, [~] written but not compiled or run, [ ] not started.
Nothing that depends on Minecraft could be compiled in the sandbox (see BUILD_NOTES.md), so code is [~] at best.

## Phases
- [x] 1. Study: CREATE_STUDY.md, STYLE_GUIDE.md, palettes
- [~] 2. Scaffold: Gradle, neoforge.mods.toml, Registrate, configs, network
- [~] 3. Resources: ores, ingots, fluids, worldgen (JSON done)
- [~] 4. Decor: cut bauxite, casings, framed glass, launch plating
- [~] 5. Machines: Propellant Caster, Curing Chamber, Nozzle Lathe
- [~] 6. Rocket segments, validator, blueprint
- [~] 7. Launch infrastructure: pad, rail, mast, clamp, controller, computer, siren, hatch, radar, receiver
- [x] 8. Flight physics (pure Java; 40 JUnit tests pass)
- [~] 9. Flight effects: plumes, smoke, debris, camera
- [~] 10. Explosions: ray-cast blast, shockwave, cluster, bunker buster, incendiary, mining
- [x] 11. Textures (148), models, blockstates, previews
- [~] 12. Integrations: Goggles, Ponder (7 scenes), JEI, EMI, Jade, CC: Tweaked, Display Link
- [x] 13. Localisation en_us / ru_ru / uk_ua (316 keys each, checked for parity and placeholders)
- [~] 14. Tests: JUnit physics [x], GameTests written [~]
- [x] 15. Docs (README, GAMEPLAY, RECIPES, CC_API, DECISIONS, BUILD_NOTES, CHANGELOG)

## Coverage (checked by script against the generated files)
All 40 blocks of the spec have a block class, blockstate, block and item model, textures, loot table, a recipe
(except the four natural ores and bauxite, which come from worldgen) and names in all three languages. Every
machine, rocket segment and launch block is linked to a Ponder scene; the decorative blocks are not.

All 8 items of the spec have a model, texture, recipe and names. Extra items: tungsten and duralumin nuggets,
the Nozzle Blank, the Rocket Nozzle, the incomplete Guidance Circuit, and buckets for Rocket Fuel and Propellant
Slurry.

## First local build (2026-12-11)
- [x] Compiles against Create 6.0.10-281, NeoForge 21.1.219; 40 JUnit tests pass.
- [x] 7 GameTests pass on a dedicated test server.
- [x] Client loads to the title screen with no resource errors.
- [ ] Play-through of docs/GAMEPLAY.md.

## Update 1.2.0 (branch `claude/update-1.2.0`, written blind)
- [~] Drone fixes (camera shake, body turning, F5, dock landing), hand flight, slow descent, RPM charging, night and
  thermal camera, photos.
- [~] Air defence: console with sky scope, interceptor launcher, interceptors, decoy dispenser, burning debris,
  rocket scrap, Ponder scene.
- [~] Drone Jammer.
- [~] Shrapnel, rocket wreckage, night tail, ceiling dust, engine sound switch at staging.
- [~] 10 new GameTests (22 in all).
- [ ] New rocket types and size variants: the types are still being chosen.
- [ ] First build and play-through (BUILD_NOTES.md section 7).
