# CC: Tweaked API

Two blocks are peripherals when CC: Tweaked is installed. All methods run on the main thread.

## `ballistix_controller` (Launch Controller)
| method | returns | notes |
|---|---|---|
| `getStatus()` | `state, countdown, message` | `state` is `"idle"`, `"countdown"` or `"launched"`; `countdown` in seconds; `message` is the lang key of the last status message |
| `getRocketInfo()` | table | `mass`, `twr`, `deltaV`, `height`, `stages`, `fuel` (mB), `guided`, `warhead` (`"he"`, `"incendiary"`, `"cluster"`, `"bunker_buster"`, `"mining_charge"`; absent if none), `errors` (list of names below), `target` (`{x,y,z}`, if set), `range` and `flightTime` (s, if a firing solution exists). Empty table when no pad is found |
| `setTarget(x, y, z)` | | overrides the Targeting Computer until cleared |
| `clearTarget()` | | goes back to the Targeting Computer |
| `setCountdown(seconds)` | | |
| `launch()` | `true` or `false, reason` | starts the countdown; `reason` is a lang key |
| `abort()` | | stops a countdown |

Error names: `no_pad`, `no_rocket`, `no_propulsion`, `bad_order`, `empty_stage`, `multiple_warheads`,
`no_warhead`, `too_short`, `too_tall`, `too_many_stages`, `no_fuel`, `uncured_motor`, `low_twr`, `blocked`,
`hatch_closed`, `no_target`, `out_of_range`, `too_close`, `too_many_rockets`.

## `targeting_computer` (Targeting Computer)
Slots are numbered 1 to 8.
| method | returns | notes |
|---|---|---|
| `setTarget(slot, x, y, z [, name])` | | |
| `clearTarget(slot)` | | |
| `getTargets()` | `{[slot] = {x, y, z, name?}}` | only slots that hold a target |
| `selectTarget(slot)` | | holds until the redstone level at the computer changes |
| `getSelected()` | number | the active slot |

## Example
```lua
local c = peripheral.find("ballistix_controller")
c.setTarget(120, 64, -340)
local info = c.getRocketInfo()
if #info.errors == 0 then
  print(("Range %d, flight %.1f s"):format(info.range, info.flightTime))
  print(c.launch())
else
  for _, e in ipairs(info.errors) do print("not ready: " .. e) end
end
```
