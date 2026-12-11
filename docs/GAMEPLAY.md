# Gameplay guide

From ore to impact. Every number here is a default of the server config (`create_ballistix-server.toml`) and
can be changed without a rebuild. Exact recipes are in [RECIPES.md](RECIPES.md); the in-game Ponder scenes
(hold W over an item) show the same steps.

## 1. Materials
- **Wolframite** ore (stone and deepslate, with a bonus vein in mountains) gives Raw Wolframite. Tungsten melts
  too hot for a furnace: use a **Blast Furnace**, or crush the ore and wash the crushed wolframite with a fan
  through water for nuggets.
- **Nitre** ore (also in badlands) gives Nitre, the oxidiser for both fuels.
- **Bauxite** is a stone layer. Mix three bauxite with copper and a zinc nugget in a heated Basin for
  **Duralumin**, then press it into sheets. Bauxite also cuts into decorative blocks on a Stonecutter.
- **Duralumin Casing** and **Tungsten Casing** are made like Create casings: use the ingot on Andesite Casing.

## 2. Fuels
- **Rocket Fuel**: nitre, blaze powder and water in a superheated Basin. Liquid engines burn 20 mB per tick.
- **Propellant Slurry**: nitre, coal, slime and lava in a heated Basin. It goes into solid motors.

## 3. Machines
- **Nozzle Lathe**: shaft at the back, at least 64 RPM; faster spins finish sooner. It turns a Nozzle Blank into
  a Rocket Nozzle, and a nozzle plus two duralumin sheets into an empty Solid Rocket Motor.
- **Propellant Caster**: sits over a Depot or Belt like a Spout and needs rotation. Pipe slurry in from any side;
  each empty motor below takes 1000 mB and comes out *uncured*.
- **Curing Chamber**: two blocks tall, on a heated Blaze Burner. Holds four items; a motor cures in 60 s heated,
  20 s superheated. Insert with funnels or chutes, extract from below.

## 4. Building a rocket
Place nine **Launch Pads** in a 3x3 square; they join into one pad. Build the rocket upward from the center
block, bottom to top:

```
Nose Cone            (optional, less drag)
Guidance Module      (optional, steers onto the target)
Warhead              (exactly one)
Fin Section(s)       (optional, keep an unguided rocket stable)
-- top stage --      engines/motors at the bottom, tanks above
Stage Separator      (optional, up to 3 stages)
-- lower stage --    Liquid Rocket Engine + Liquid Fuel Tanks, or Solid Rocket Motors
```
A rocket is 3 to 24 blocks tall. Each stage needs an engine or a motor. Without fins a rocket starts to tumble
after about 40 blocks of flight; with guidance it corrects instead.

Around the pad:
- **Umbilical Mast** next to the tanks pumps Rocket Fuel into the whole tank column (250 mB per tick).
- **Launch Clamps** hold the rocket until the engines reach full thrust.
- **Launch Rails** keep it straight for the first blocks (2 blocks of climb per rail).
- **Blast Deflector** up to three blocks under the pad: without one the exhaust sets fire to things around the
  pad; with one the ignition smoke is thrown out the way it faces.
- **Silo Hatch**: leaves over a silo, opened by turning their hinge shafts. A closed hatch blocks the launch.

## 5. Aiming and launching
- **Launch Controller**: within six blocks of the pad. Its screen and goggle tooltip list every check: fuel,
  cured motors, segment order, thrust to weight (at least 1.15), range (up to 4000 blocks) and target.
- **Targeting Computer**: next to or linked with the controller. Eight target slots; the redstone level it
  receives (0 to 7) picks the active one.
- **Target Designator**: right-click a block up to 512 blocks away to mark it, then use it on the computer to
  store the mark.
- **Warning Siren**: next to or linked with the controller, sounds during the countdown.
- Start the countdown (10 s by default) with the Launch button or a redstone pulse. At zero the clamps let go and
  the rocket flies the computed ballistic path. Press **N** to follow it with the camera.

Linking: use a Targeting Computer, Telemetry Receiver or Warning Siren item on the controller first, then place
it anywhere nearby.

## 6. Watching the flight
- **Telemetry Receiver**: altitude, speed, fuel and time to impact of the last launch. Read it with Goggles or
  put it on a Display Board with a Display Link (sources: Flight Telemetry, Launch Status, Radar Contacts).
- **Radar Dish**: on a shaft from below, at least 32 RPM. Range grows with speed (up to 512 blocks). It sends a
  redstone signal that grows as a rocket gets closer.

## 7. Warheads
| warhead | effect |
|---|---|
| HE | the standard blast (power 6) |
| Incendiary | small crater, lots of fire |
| Cluster | a blast, then 14 bomblets scattered along the flight path |
| Bunker Buster | bores through up to 14 solid blocks before going off; tungsten stops it |
| Mining Charge | every broken block drops as an item; no damage to entities |

Explosions spread over several ticks with a per-tick block budget, send a shockwave outward at about 17
blocks per tick (people behind cover take less), and shatter glass and leaves further out. Protection mods can
veto blocks through the usual explosion events. `/gamerule ballistixBlockDamage false` or the server config
switch `breakBlocks` keeps blocks intact.

## 8. ComputerCraft
See [CC_API.md](CC_API.md).

## 9. Recon drone
- Place a **Recon Drone** on a block. Right-click it with a **Drone Tablet** to tune it to the tablet's channel:
  40 analogue 5.8 GHz channels in bands A, B, E, F and R. Use the tablet to open its screen. It shows the
  strongest drone on its channel, other signals nearby, battery, mode and distance.
- **Commands**: Surveil (take off and circle), Home, Land and Strike. Strike takes coordinates or the mark of a
  Target Designator in your inventory, up to 512 blocks from the drone.
- **Camera**: a first-person feed with an OSD (channel, link, battery, altitude, speed, home distance, compass,
  timer). Move the mouse to aim the gimbal and scroll to zoom. W/S change the orbit radius, A/D its direction,
  Space and Shift the height. **G** circles the point you look at, **H** strikes it, **V** leaves the camera.
- **The link** reaches 192 blocks and fades with distance. Each block between pilot and drone weakens it, water
  more so. Drones on the same or a nearby channel jam each other. Hits and nearby blasts add static. If the drone
  is lost for 5 seconds while it circles, it flies home.
- **Battery**: 10 minutes of flight. A landed drone recharges in 2 minutes. An empty battery or 6 points of
  damage bring it down.
- **Warheads**: use any Ballistix warhead on a landed drone to hang it underneath. A Strike then dives onto the
  point. Sneak-use with an empty hand picks the drone up again.

## 10. Drone Dock
1. Place a **Drone Dock** and set a landed drone on top of it.
2. Use a **Create package** on the dock to put it in the cradle. Any of the cardboard box styles works.
3. Use the dock to open its screen, enter the X and Z of the drop point and press **Send**. The screen shows the
   distance and the battery the trip needs, and says what is missing if it cannot launch.
4. The drone climbs straight up and flies over the terrain, keeping its chunks loaded. Over the drop point it
   hovers and lets the package down on a red parachute. It lands as a normal Create package that anyone can
   open.
5. The drone flies back and lands on the dock. The sender gets a message when the package is dropped and another
   when the drone is home.

The dock reaches 3000 blocks by default (`cargoRange` in the `[drone]` section of the server config). A drone
carrying a warhead cannot take cargo. Sneak-use the dock with an empty hand to take the package back.

## 11. Air defence
1. Put a Radar Dish on a shaft (32 RPM or more), an Air Defence Console and one or more Interceptor Launchers within
   16 blocks of the console. Each launcher takes a shaft from below; 64 RPM turns it briskly.
2. Load Interceptors by hand, or from a funnel or chute.
3. Right-click the console to open the scope and set the zone radius. Rockets that would land inside the zone are
   threats (red) and get interceptors; others are grey, and rockets fired from a Launch Controller within 64 blocks
   of the console are yours (blue) and never engaged.
4. A redstone signal on a launcher puts it on safe. The console gives a full signal while it tracks a threat, for
   sirens.
5. Downed rockets fall as burning debris and leave Rocket Scrap; crush it for nuggets.
6. To get your own rockets through, put a Decoy Dispenser under the warhead: it fires flares that can pull
   interceptors away.

## 12. Drone Jammer
Give it a shaft from below. At 32 RPM it covers 16 blocks, at 256 RPM 64 (server config). Drones inside lose their
link and fly home; near the edge their picture breaks up. Power it with redstone to switch it off for your own
flights.
