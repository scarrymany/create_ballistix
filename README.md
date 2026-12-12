<div align="center">

<img src="docs/assets/Ballistix-Wide.png" width="100%" alt="Create: Ballistix banner with a player holding a parcel and a delivery drone hovering nearby">

# Create: Ballistix

**Rocketry for [Create](https://github.com/Creators-of-Create/Create): mine it, machine it, stack it on a pad, aim it, fly a drone over the crater.**

[![Release](https://img.shields.io/github/v/release/scarrymany/create_ballistix?style=for-the-badge&label=release&color=e8b248&labelColor=161b22)](https://github.com/scarrymany/create_ballistix/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/scarrymany/create_ballistix/total?style=for-the-badge&color=cd6640&labelColor=161b22)](https://github.com/scarrymany/create_ballistix/releases)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-5c8c46?style=for-the-badge&labelColor=161b22)](https://www.minecraft.net)
[![NeoForge](https://img.shields.io/badge/NeoForge-21.1.219%2B-f08a3a?style=for-the-badge&labelColor=161b22)](https://neoforged.net)
[![Create](https://img.shields.io/badge/Create-6.0.10%2B-4d8fd6?style=for-the-badge&labelColor=161b22)](https://github.com/Creators-of-Create/Create)
[![License](https://img.shields.io/badge/license-MIT-6ec8e6?style=for-the-badge&labelColor=161b22)](LICENSE)

<img src="docs/assets/launch.gif" width="100%" alt="ASCII animation: a rocket lifts off its pad, flies a ballistic arc and hits the target, then a drone takes off from its dock, drops a package on a red parachute and flies back">

[Features](#features) &nbsp;·&nbsp; [Getting started](#getting-started) &nbsp;·&nbsp; [Dependencies](#dependencies) &nbsp;·&nbsp; [Drone controls](#drone-controls) &nbsp;·&nbsp; [Documentation](#documentation) &nbsp;·&nbsp; [Building](#building)

</div>

---

## Features

| | |
|---|---|
| **Materials** | Wolframite, nitre and bauxite in the world. Tungsten from a blast furnace or Create washing, Duralumin mixed in a heated basin, two new casings. |
| **Fuels** | Rocket Fuel for liquid engines and Propellant Slurry for solid motors, both brewed in Create basins. |
| **Machines** | The Nozzle Lathe turns nozzles and motor shells, the Propellant Caster fills them like a Spout, and the Curing Chamber bakes them on a Blaze Burner. |
| **Rockets** | Built block by block on a 3x3 Launch Pad, 3 to 24 blocks tall and up to three stages: engines or motors, tanks, separators, fins, guidance, warhead and nose cone. |
| **Launch site** | Umbilical Mast, Launch Clamps, Launch Rails, Blast Deflector, Silo Hatch and a Warning Siren for the countdown. |
| **Aiming** | The Launch Controller checks fuel, thrust to weight and range up to 4000 blocks. The Targeting Computer holds eight targets picked by redstone, and the Target Designator marks blocks 512 blocks away. |
| **Warheads** | HE, Incendiary, Cluster, Bunker Buster and Mining Charge. Blasts spread over several ticks, and their shockwave travels at about 17 blocks per tick and breaks glass further out. |
| **Tracking** | Follow the rocket with its own camera (**N**). Telemetry Receiver and Radar Dish feed Goggles, Display Boards and redstone. |
| **Recon drone** | A quadcopter on 40 analogue 5.8 GHz channels with an FPV camera, an OSD and real interference from range, walls, other channels, hits and blasts. It can circle, strike or carry a warhead. |
| **Drone Dock** | Puts a Create package on a drone and sends it up to 3000 blocks away. The package comes down on a red parachute and the drone flies back to its dock. |
| **Integrations** | Ponder scenes for every machine, JEI and EMI categories, Jade tooltips and a CC: Tweaked Lua API. |

## Getting started

1. Install **NeoForge 21.1.219** or newer for **Minecraft 1.21.1**.
2. Put **[Create 6.0.10+](https://modrinth.com/mod/create)** and the latest **[create_ballistix jar](https://github.com/scarrymany/create_ballistix/releases/latest)** in `mods`.
3. The mod is needed on both the client and the server.

In game, hold **W** over any Ballistix item to open its Ponder scene. The [gameplay guide](docs/GAMEPLAY.md) goes from ore to impact.

## Dependencies

<div align="center">
<img src="docs/assets/dependencies.gif" width="100%" alt="Dependencies as a Create drivetrain: the brass gears of the required mods, Minecraft 1.21.1, NeoForge 21.1.219+ and Create 6.0.10+ (bundles Ponder and Flywheel), mesh one by one and turn the copper Create: Ballistix gear, then the steel gears of the optional mods JEI, EMI, Jade and CC: Tweaked hook onto it">
</div>

| Mod | Version | | What Ballistix uses it for |
|---|---|---|---|
| [NeoForge](https://neoforged.net) | 21.1.219+ | required | mod loader |
| [Create](https://modrinth.com/mod/create) | 6.0.10+ (6.0.x) | required | kinetics, fluids, packages, Ponder and Flywheel rendering |
| [JEI](https://modrinth.com/mod/jei) | 19.21+ | optional | recipe categories for the lathe, caster and curing chamber |
| [EMI](https://modrinth.com/mod/emi) | 1.1+ | optional | the same categories for EMI |
| [Jade](https://modrinth.com/mod/jade) | 15+ | optional | block tooltips for machines and the launch site |
| [CC: Tweaked](https://modrinth.com/mod/cc-tweaked) | 1.116+ | optional | Lua API for the Launch Controller and Targeting Computer ([docs](docs/CC_API.md)) |

## Drone controls

<details>
<summary><b>Tablet, camera and dock in one table</b></summary>

| Where | Input | Does |
|---|---|---|
| World | Use a **Drone Tablet** on a drone | tunes the drone to the tablet's channel |
| World | Use a **warhead** on a landed drone | hangs it underneath |
| World | Sneak-use a landed drone, empty hand | picks it up |
| Tablet | Surveil / Home / Land / Strike | the drone's commands. Strike accepts coordinates or your designator's mark |
| Camera | Mouse, wheel | aim the gimbal, zoom |
| Camera | W / S, A / D | orbit radius, orbit direction |
| Camera | Space / Shift | climb, descend |
| Camera | **G** / **H** / **V** | circle the point you look at, strike it, leave the camera |
| Dock | Use a Create package on it | loads the cradle |
| Dock | Use it | opens the screen: drop point X / Z and Send |
| Dock | Sneak-use, empty hand | takes the package back |

Video reaches 192 blocks (`linkRange`), the dock 3000 blocks (`cargoRange`); both are in the `[drone]` section of
`create_ballistix-server.toml`. Keys are rebindable under *Controls > Create: Ballistix*.
</details>

## Documentation

| | |
|---|---|
| [Gameplay guide](docs/GAMEPLAY.md) | from ore to impact, plus the drone and the dock |
| [Recipes](docs/RECIPES.md) | every recipe, generated from the data files |
| [CC: Tweaked API](docs/CC_API.md) | peripherals, methods and an example program |
| [Changelog](CHANGELOG.md) | what changed in each release |
| [Known issues](KNOWN_ISSUES.md) | what is untested or behaves oddly |
| [Design decisions](DECISIONS.md) · [Progress](PROGRESS.md) | why things are the way they are |
| [Build notes](BUILD_NOTES.md) · [Create study](docs/CREATE_STUDY.md) · [Style guide](docs/STYLE_GUIDE.md) | for contributors |
| [Visual review](docs/VISUAL_REVIEW.md) · [Objects](docs/visual_coverage.csv) · [Technical variants](docs/visual_technical.csv) | artwork, coverage and preview commands |

## Building

Requires JDK 21.

```sh
./gradlew build               # jar in build/libs
./gradlew runGameTestServer   # every GameTest, on a headless server
./gradlew runClient           # dev client with JEI
```

Textures, models, sounds, language files and the README art are generated by Python scripts and committed, so
there is no `runData` step. Change the generator, not the output. See [BUILD_NOTES.md](BUILD_NOTES.md).

```sh
python -I art/tools/gen_textures.py      # textures and logo (Pillow)
python -I tools/gen_resources.py         # add --visual-only for models and blockstates only
python -I art/tools/gen_readme_art.py    # docs/assets/*.gif (needs Pillow and pyfiglet)
```

## Licence

Code: [MIT](LICENSE). Textures, models and sounds in this repository were made for this addon by its generators
and are under the same licence. Create's own assets are not included. The addon refers to some of them (shafts,
cogs, andesite casing) by resource location. The mod icons in `docs/assets/dependencies.gif` belong to their
projects and are shown only to name them.
