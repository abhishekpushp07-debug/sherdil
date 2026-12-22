# The first night: how it fits together

Pure Kotlin, package `app.sherdil.firstnight`. `n039` holds the mission, the map and the outcome. `n041` adds the armoury and the two devices. `n043` adds the radio, the roof and the ending.

## What the host calls

```kotlin
val night = Attempt(chowki7(), Rules.BASE.withDirector(), seed, options)  // start kit and mission state included
night.step(input)        // one tick
night.world              // draw it, and read its events
night.view()             // step, metres, seconds left, hut health, spots, the Uthao button
night.retry()            // Jawan and Commando: the last step. Sherdil: a new operation.
night.result()           // when the run has ended
```

`Mission.start(seed, options)` gives a bare `World`, and `Rules.withMission(mission)` adds the mission's rules to any others. `Night.of(world)` is the mission's `Part`.

## Decisions

| Question | Answer |
|---|---|
| Which button places a device, takes the radio and lights the fire? | The one that picks things up. Everything the player can use has an id, and holding the button sends `Input.take = id`. No new input field, so replays already carry it. When two things are in reach the nearer one gets the button. |
| When does each step end? | Reach: within 3 m of the armoury marker. Plant: both spots filled, 60 still ticks each. Defend: 210 s with the hut standing and both spots filled. Collect: the named radio only. Mark: on the roof, within 2 m of the fire, 90 ticks held still and unhurt. |
| What if the 60 seconds run out? | The encounter starts once. The empty spots stay usable, and at 210 s the clock waits at zero, with the hut still in danger, until they are filled. |
| Who loses? | The soldier at 0 health, or the hut at 0. A loss always beats a success on the same tick. Each hostile within 4 m of the hut's walls costs it 4 health a second. |
| Which floor is he on? | The mission keeps `onRoof`. The stairs change it. Below the fire he is on the ground floor, whatever the map distance says. |
| Who are the fifteen? | Ids 101 to 115 for the whole run. Two guards walk at the armoury. South: 1 pehredar, 3 bandookchi at 0 s. South-east: 1 and 4 at 70 s. West: 1 bandookchi and 3 dhaava enter at 0 s, wait in the saddle, and advance at 140 s. A man who falls early never comes back. |
| How do they enter? | At their own entry, only when it is 25 m or more from the soldier and out of his clear sight within 150 m. Otherwise they wait. N027 can take this over through `arrive`. |
| How do foes know where to go? | `Night.of(world).orders[foe]` names a goal. It says nothing about the soldier. |

## Until other phases land

| Stand-in | Lives in | Replaced by |
|---|---|---|
| Foes who walk to their orders, look and shoot | test fixtures of `n039`, never in the game | `Rules.withDirector()`, N027 |
| Bag, pack and weights | `Kit.kt` | N011 |
| Protected side of cover | `Death.kt` | N012 `insideArc` |

## What Codex needs to provide

| Need | Why | Failing example |
|---|---|---|
| Terrain that answers `height` and `surface` for the ids and places in `Chowki7.kt`, within 1 cm | feet, eyes and bullets share one ground | a mesh stair that ends beside `ROOF_LANDING` leaves the soldier on the ground floor, so the fire never offers itself |
| The west fence section drawn from cover `WEST_FENCE` | it must vanish on the tick that opens the path | drawing it from a timer keeps a fence on screen that men walk through |
| Playing `Uthao` as a held button | one held finger places a device | sending `take` for a single tick never finishes a 60 tick hold |
