# Known issues

- **Not compiled yet.** The sandbox could not reach the Minecraft, NeoForge or Create mavens. The first
  `./gradlew build` on a normal PC is the real compile; expect a few signature fixes. Hotspots are listed in
  `BUILD_NOTES.md`.
- **GameTests and the client were never run.** Seven GameTests are written; textures, models, renderers, Ponder
  scenes and sounds have only been checked outside the game (preview renders, file checks).
- **Create build number.** `create_version=6.0.10-+` resolves the newest 6.0.10 build; pin it after the first
  resolve.
- **EMI and Jade versions** in `gradle.properties` were not verified.
- **Decorative blocks have no Ponder scene** (ores, storage blocks, cut bauxite, casings, glass, plating). They
  need none to be understood, but the spec's wording could be read as wanting one per block.
- **Balance is untested in play.** Thrust, burn times, blast power and ranges follow the spec and live in the
  server config so they can be tuned without a rebuild.
- **Packed Rocket views are tuned without a client.** `tools/preview_held.py` reproduces the vanilla transform
  chain, but bobbing, arm swing and real lighting are not modelled; nudge the transforms in `res_models.py` if
  the rocket sits a little off in game.
- **Create textures are referenced, not shipped.** If a future Create version renames `axis`, `andesite_casing`
  or `industrial_iron_block`, those parts show the missing texture until the names are updated.
- **Effects are tuned blind.** Particle colours and sizes, sound layer distances, shake and flash were set without
  a client; `BUILD_NOTES.md` section 5a lists what to check first.
- **The engine loop does not switch** from the solid motor sound to the liquid engine sound when a later stage
  lights; it keeps the sound of the stage that was burning when the rocket came into view.
