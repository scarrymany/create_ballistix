# Known issues

- **Not play-tested in a world yet.** The mod builds, the 40 JUnit tests and 12 GameTests pass, and the client
  reaches the title screen with no model, texture or sound errors. Textures, models, renderers, Ponder scenes
  and sounds have not been looked at in a world.
- **EMI, Jade and CC: Tweaked** compile against their APIs, but only JEI runs in the dev client.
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
- **Update 1.2.0 was written without compiling or running.** Air defence, the Drone Jammer, shrapnel, wreckage,
  the night tail and ceiling dust were checked only by a Java parser, a symbol audit against the Create and
  NeoForge sources and model previews. `BUILD_NOTES.md` section 7 lists the calls to watch and what to check in game.
- **The Drone Jammer has no Ponder scene yet**, and it jams every drone, your own included, unless it is switched
  off by redstone.
