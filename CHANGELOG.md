# Changelog

## 1.1.0 - 2026-12-11

### Added
- Recon Drone and Drone Tablet. The drone flies on one of 40 analogue 5.8 GHz channels (bands A, B, E, F, R);
  right-click it with a tablet to tune it. From the tablet: take off and circle, strike a point, return home, land.
- First-person drone camera with an OSD (channel, link, battery, altitude, speed, home distance, compass, timer).
  The picture degrades with distance, walls, other drones on nearby channels, hits and nearby blasts.
- The drone can carry any of the five warheads and is shot down by damage; an empty battery drops it.
- Drone Dock: set a drone on it, put a Create package in its cradle, enter X and Z and send. The drone climbs, cruises
  over the terrain (loading chunks on the way, up to 3000 blocks by default), drops the package on a red parachute
  and flies back to land on the dock. The sender is told when the package is dropped and when the drone is back.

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
