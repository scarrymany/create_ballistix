# Changelog

## 1.0.0 - 2026-12-11
First version, for Minecraft 1.21.1, NeoForge 21.1.219 and Create 6.0.10.

### Added
- Wolframite, nitre and bauxite worldgen; tungsten and duralumin with ingots, nuggets, sheets and storage blocks.
- Decorative cut bauxite, duralumin and tungsten casings, duralumin framed glass, launch plating.
- Machines: Propellant Caster, Curing Chamber, Nozzle Lathe, with new recipe types (casting, curing, lathing).
- Fluids: Rocket Fuel and Propellant Slurry.
- Rocket segments: liquid engine, solid motor, fuel tank, stage separator, fins, five warheads, guidance module,
  nose cone. Rockets are built block by block on a 3x3 Launch Pad and may have up to three stages.
- Launch site: launch rail, umbilical mast, launch clamp, launch controller, targeting computer with eight target
  slots, target designator, blast deflector, silo hatch, radar dish, telemetry receiver, warning siren.
- Ballistic flight with drag, staging, guidance and a firing solution; shockwave explosions that respect
  protection mods and the `ballistixBlockDamage` game rule.
- Goggle tooltips, Ponder scenes, JEI and EMI categories, Jade tooltips, Display Link sources, CC: Tweaked
  peripherals.
- Packed Rocket: pick a finished rocket up off its pad with a Wrench and stand it on another pad.
- English, Russian and Ukrainian.
- Launch, flight and impact effects: an ignition flash, a pad cloud that keeps rolling after liftoff, an unbroken
  smoke trail, near and far engine sounds heard late by distance with Doppler, and blasts with a crack, a body, a
  distant boom and roll by distance, a fast shock-dust ring, thrown ground chunks, a lingering smoke column and fire.
- All sounds are synthesised by `art/tools/gen_sounds.py` (44.1 kHz).
- JUnit tests for the flight model and solver; GameTests for rocket validation, fuel, controller pairing and
  explosion protection.

### Fixed in the first local build
- Bauxite layers worldgen was missing Create's required `size` field, so no world could load.
- Rocket Fuel and Propellant Slurry looked for textures under `fluid/`; they now use their `block/` textures.
- The Nozzle Lathe spindle and item models had a faceless element and failed to load.
- Create pinned to 6.0.10-281.
