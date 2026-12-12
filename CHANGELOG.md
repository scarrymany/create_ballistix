# Changelog

## 1.2.1 - 2026-12-12

### Changed
- Redesigned the workshop machines, consoles, building blocks, modular parts, drone and dock.
- Redrew the inventory icons, fluid surfaces, bucket contents and interfaces. Manufacturing stages now have distinct silhouettes.
- Adjusted the in-hand views and the inventory scale of assembled items.

### Fixed
- Placing Launch Plating blocks next to each other could crash the client while it connected the textures.
- Drone cargo and suspension lines now meet the package model at each size.
- Inventory models stay inside their slots. Long help text on the Targeting Computer stays inside its panel.

This release keeps the existing block and item IDs, recipes, world data and gameplay rules. It adds no dependencies.

## 1.2.0 - 2026-12-11

### Added
- Air defence. The **Air Defence Console** links to Radar Dishes and Interceptor Launchers within 16 blocks, shows
  every rocket on a sky scope (course, predicted impact point, threat or not) and sends launchers after rockets that
  would come down inside its zone; the zone radius is set on the scope. Full redstone signal while a threat is
  tracked, and a comparator reads the number of threats.
- **Interceptor Launcher**: a kinetic turret with four **Interceptors**, loaded by hand, funnel or chute; a faster
  shaft slews it faster, redstone puts it on safe. Interceptors lead their target, turn at a limited rate and burst
  on a proximity fuse.
- **Decoy Dispenser** rocket segment: fires flares that can pull an interceptor away.
- A rocket shot down breaks into burning debris that tumbles, smokes, can light dry grass and leaves **Rocket
  Scrap**; a Crushing Wheel turns scrap back into iron, duralumin and a little tungsten. A warhead stopped low can
  still go off when it lands.
- **Drone Jammer**: a kinetic electronic warfare station. Inside its radius a drone loses its link and flies home;
  near the edge its picture breaks up. A faster shaft covers a wider area (a quarter of `jammerMaxRange` at 32 RPM,
  all of it at 256); redstone switches it off.
- Drone: hand flight (B), a slow descent on a flat battery, night and thermal camera modes (J), photos (K) that
  come out as a locked map, and the Drone Dock charges faster with a faster shaft.
- Blasts throw **shrapnel** that hurts mobs and players through open air; high explosive throws the most, cluster
  and bunker buster less, incendiary and mining charges none (`shrapnelScale` in the server config).
- A rocket that hits the ground leaves a few pieces of wreckage.
- At night a burning rocket draws a glowing tail.
- A close hit shakes dust down from the ceiling when you are indoors.
- Ponder scene for air defence; GameTests for the decoy dispenser, interceptor lead and turn rate, launcher
  aiming, shrapnel by warhead and jammer range.

### Fixed
- The engine sound now switches between the solid motor and the liquid engine when a later stage lights.
- Drone: the camera no longer shakes after a nearby blast once the link is gone, the mouse turns only the camera
  and never the pilot, the feed stays in first person (F5 is ignored), and landing lines up over the dock first.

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
