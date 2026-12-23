# The fights on film: what two judges found

`native/watch` plays a real scene and draws it with the game's own bodies. Run it from `native`, with `LC_ALL=C.UTF-8`:
`rules/gradlew -p watch film --args="breaking follow4 5 17 <folder>"`. The cameras are `high`, `follow<id>` (0 is the soldier), `player` and `close`.

**breaking:** N026's `breakingScene()` with `steadyPlayer()`, `Rules.BASE.withDirector()`, seed 14, seconds 5 to 17, code at `b4690a01`. Frame number = tick - 150. Causes were counted over seeds 1 to 24.
**Chowki 7:** 240 nights on `claude/sherdil-next` at `5f98cca8`, no film yet.

## Behaviour

| # | Where | What is seen | Cause | Owner | State |
|---|---|---|---|---|---|
| B1 | Chowki 7, 160 nights | The enemy fires no round and gives no warning. All 2,080 attackers die, the soldier keeps 100 health | At night he sees 170 m and fires to 80 m, a rifleman sees 22.5 m | M03 | Decision 52, being built |
| B2 | Chowki 7 | No calls, nobody covers anybody, morale breaks man by man | N039 gives the men no `SquadPlan` | M19, M15 | Decision 53 |
| B3 | Chowki 7, south slope | The attackers find no cover for about 80 m | The post stands 4 m higher and looks over every piece | M19 | Being repaired |
| B4 | breaking, 2.20, 11.40, 11.47, 13.13, 13.30, 14.80 s | A warning ends without a shot when he ducks. 178 of 299 were past half | Decision 35 is not built, `Combat.kt` 123 and 242 | M13 | Being built |
| B5 | breaking, all | Every ordinary burst is one round | The burst stops when he ducks | M13 | Decision 48, being built |
| B6 | breaking, 13.5 to 19.7 s, man 8 | He sees the soldier and does nothing. 52 such spans of 3 s or more | In the open he takes the pause of a man in cover, standing | M13 | Being built |
| B7 | breaking, 0 to 5 s | Men are shot without a round back. 89 of 130 dead never fired | They walk upright under lamps towards a man they cannot see | M13 | Decision 49 |
| B8 | breaking, 7.47 s, men 2 and 4 | One walks through the other, 0.00 m. In 12 of 24 seeds | Nobody's route looks at other men | M13, M15 | Decision 50 |
| B9 | Chowki 7, Jawan, seed 8, 182.5 s, man 115 | He stands in the open 4.5 m from free cover | A man who finds no cover once never looks again | M13 | Built, not yet pushed |
| B10 | Chowki 7 with the 40 m sight of decision 52, 4,028 dead attackers | 8 of 100 dead fired. 82 of 100 were never near enough to see him | He fires to 40 m, a rifleman sees 22.5 m. The flash of his shots gives nobody away, by decision 41 | M19, M03 | Squads first, then cover and light near the trench |
| B11 | breaking at `518f138e`, all 24 seeds | Seven men lie down in the open for 13.7 s (median) and wait to be shot | `Combat.kt` 140: under fire without cover he lies flat, and nothing gets him up again | M13 | Reported |
| B12 | Chowki 7 at `f61b5e348` with `c7ab3580`, Jawan, 20 nights each | Nothing reaches a man who stays in the trench: 0 flanks, 0 grenades, 0 rushes that arrive | N024 `quarry()` wants a place the man SAW; in the dark they only hear him | Lead to decide, M14 | Open |
| B13 | same nights | The player in the open wins 18 of 20; 192 of 227 dead attackers never saw him | Gun 40 m, eyes 22.5 m | M13 (decision 59) | Open. The fine slope of `3d32764e9` does not change it with varied starts (34 and 33 of 40) |
| B14 | same nights | The planted devices never go off for the shelf, the tank and the one who knows the map | Nobody comes within 12 m and their 60 degree cone | M19 | Open |
| B15 | chowki7-waits8 (seed 8), 222.17 s, then every 6.4 s from 234.37 to at least 260 s | Six men (107, 109, 110, 111, 114, 115) leave cover in the same tick, step out and kneel again within a second. None of them warns or fires between 234 and 262 s | Not found yet; Alert men seem to share one clock | M13 | Open (`WATCH-chowki7-waits8-together.jpg`). **Repaired** at `dc34790fe`: in the same night no tick has even three men starting together |
| B16 | chowki7-waits (seed 1), 67.6 to 75.9 s, 78.1 s | Men 105 and 106 stand in the same place, to 10 cm, for 205 ticks; later 105 runs through 104. In `varies` 104, 105 and 106 die in one heap for that reason | Nothing keeps two men apart | M13 | Open (`WATCH-chowki7-varies-fall105.jpg`) |
| B17 | Chowki 7 at `12bc9c5d8`, Jawan, 40 varied starts | A beginner who follows the text wins 10 (at the hut) or 15 (at the marks) of 40; the same beginner in the dark yard wins 30, the open player beside the hut 0 | After the devices are placed no marker leads him on. The text sends him into the light of the hut's lamp, seen from 45 m instead of 22.5 | M19 | Cure being built: marker and text lead to the trench. With decision 59 alone the beginner by the marks wins 5 of 40: more living men wait on the way to the radio, so 59 needs decision 62 |
| B18 | first mission, no film | The soldier can bandage himself since `193fe065`, but no text and no moment tells the player. An honest beginner never does it, and the tables must say so | The hint is not planned in any pocket; the bar (N032) and the button (N033) are | M18 asks the lead | Open |
| B19 | Chowki 7, 397 held nights of M19 | The signal hut, which the text tells him to save, was damaged in 3 of them | Every shot a man hears makes him drop his order and search for 30 to 45 s, so the West group hardly ever reaches it | M19 | A trial with two men who go on to the hut comes after marker, 62, 59 and healing |

The nights can be played again: probe, patch and starts are in [WATCH-nights](WATCH-nights).

## Motion

Judged twice: at `c24de689`, and at `0972334e` with M02's raise (`ab622492`) and M01's crouch (`399d942f`). The foes' recoil and hits (`36cc5808`) were judged at `699e447e0`.

| # | Film and second | What is seen | Cause | Owner | State |
|---|---|---|---|---|---|
| M1 | follow0, 7.40 to 9.03 s and every crouch | The crouched soldier floats and treads on the spot, no boot on the ground. **Spoils the fight** | In `Legs.fit()` the loop that raises the heel is off for `Gait.STILL`, so the whole boot is lifted | M09, M01 | **Repaired behind cover**, `399d942f`: 0 of 2,040 samples without a loaded boot, before 893. M09 repairs the open ground |
| M2 | all | The dead stay on their feet. **Spoils the fight** | No fall exists | M02 | **They fall** since `4a1222a02` (`WATCH-breaking-fall1.jpg`). **Repaired** for men who stand, walk or run: dignified, no jump. The legs stay too drawn up, and two dead look like copies |
| M3 | follow7, 6.17 s | A foe's gun jumps between belly and shoulder in one frame, 35 degrees, 41 times. **Spoils the fight** | Foes have no raise | M02 | **Repaired**, `ab622492`: 0 jumps over 15 degrees, before 42 |
| M4 | player, 7.17 s | A warning at 20 m can hardly be noticed: the man is 36 to 50 of 720 pixels high | The raise takes one frame and there is no other sign | M02 for the raise; Codex for a sign on the screen (N032) and a sound (N031) | Better: he raises over 9 ticks. Still lost at real size, needs the sign |
| M5 | follow0, 6.30 to 6.73 s and 7.43 to 9.07 s | The rifle goes through the sandbags, 215 of 361 ticks | `hold` knows nothing of cover, and he stands 0.8 m from it | M10, M01 | Open: now 239 of 361 ticks, but less deep, 27 percent of the gun, before 44. At `dc4fe613` with `aa9368cf5`: 42 cm deep at rest, up to 53 walking, the largest visible fault left (`WATCH-wall-gun.jpg`). M10 builds a carry close to the chest |
| M6 | follow0, 5.13 and 9.30 s | No recoil at all, for foes neither | No kick exists | M10 | **Foes repaired**, `36cc5808`. Soldier being built. Soldier at `dc4fe613`: from the side the kick is right; from the player's place only the flash shows, helmet and shoulder move less than 1 pixel and the muzzle is hidden by his head during the burst (`WATCH-breaking-player-recoil.jpg`). Decision 74: the camera goes up 0.15 to 0.2 degrees for each shot; Codex builds it, our film camera shows it first |
| M7 | follow0, 7.27 s | Hit for 17 health, he does not react. Foes 4 (9.30 s) and 6 (11.27 s) lose 59 and do not either | No reaction exists | M10, M02 | Foes: there, but too small. From the front the dip of the gun bows him forward and cancels the push; a man lying in the rules gets none; it is over in 0.3 s. Soldier open |
| M8 | follow7, 7.67 to 8.93 s | Standing foes are statues, all in the same pose | After `hold` the head points along the gun, so glances are lost; no breath is visible | M02, M10 | Open |
| M9 | follow0, 6.17 s | He drops and rises without weight, the head falls 11.7 cm in the first tick | `stride.toward(goal, 0.3)` takes its largest step first | M01, M09 | Rising repaired. Dropping starts softer, but the rules give it 5 ticks for 51 cm, so he still looks pulled down |
| M10 | follow0, 7.70 and 9.53 s | The soldier's gun drops in one frame, 33 degrees | The film had to choose how far the gun is raised, because no code says it; the app will have the same gap | M10 | Open: 8 jumps. **Repaired** at `dc4fe613`: 0 of 8 jumps left, raising and lowering take 10 ticks |
| M11 | follow7, 16 s, foe 5 | In a fast turn the left hand leaves the gun by up to 3 cm. Only on a close look | The gun turns faster than the hips | M10 | **Repaired** by FoeBody: gun and hips at most 11 degrees apart |
| M12 | follow7, 9.53 s | A flash on a lowered gun | Our drawing | M05 | Half: 12.80 s remains. **Repaired**: no flash on a lowered gun in any tick |
| M13 | follow0, 9.47 and 11.33 s | He fires with the muzzle at 0.97 m, inside the 1.0 m wall | The drop now starts while the rules still let him shoot | M10, M01 | New |
| M14 | follow0, every crouch | His helmet stands 13 cm above the wall while he is protected | `BehindTest` measures the pose before `hold`, and `hold` probably straightens his back | M10, M01 | New. At `dc4fe613` with `aa9368cf5`: at rest **repaired**, 2.7 cm below the edge; walking still 5 to 7 cm above |
| M15 | hits/follow5, 14.17 s (tick 425), men 5 and 6 | The first running step throws a leg 0.42 m sideways | `Legs.kt`: the boot still points 78 degrees across his way when it lifts, and tips over its toes | M09 | New |
| M16 | hits, men 1 to 4 | Men who lie in the rules are drawn squatting, so they look like larger targets | `Stride.kt` has no lying yet, `CROUCH, PRONE -> CROUCH_STILL` | M09 (N019.19 to .21) | Known, open. **Repaired**: lying down, lying and rising exist since `da9312e74`, with weight and without a jump of head or hips (`WATCH-lie-down.jpg`) |
| M17 | shuffle, all | Ducked along a wall his feet touch the ground 10 times a second at 1.3 m/s, 13 cm each, and the right knee jumps 15 cm in a tick. **It flutters** | `Behind.kt`: a boot never passes the other, so only tiny steps are possible | M01 | New, the lead decides. **Repaired** at `aa9368cf5`: 5 footfalls a second, 26 cm steps, knee 7.7 cm in a tick (`WATCH-wall-before-after.jpg`) |
| M18 | crouch-slope-east, ticks 336 to 339 and 391 to 397 | On a 25 % slope, turning from across to uphill, the left leg flies out behind him for 3 ticks, knee 62 cm in one tick; turning about, no boot carries him for 6 ticks | `Legs.kt`, turning on a slope | M09 | Open at `75b043b9` (`WATCH-crouch-turn90.jpg`). The hopping of the crouch itself is **repaired**: samples without a loaded boot 303 to 9 on flat ground, 1005 to 0 facing uphill |
| M19 | crouch, ticks 403 to 415 | Turning about, gun and head arrive long before the legs: the gun is partly behind his trunk, the support arm stretched sideways | Hold and walk do not wait for each other | M10, M09 | Open (`WATCH-crouch-turn180.jpg`) |
| M20 | breaking, ticks 30, 94, 330; chowki7-waits8, tick 2412 | With M01's prone pose a man shot while lying lifts his hips, slides back more than a metre to his boots and folds up there. An elbow moves 70 to 79 cm in one tick. **Not dignified** | `Fall.choose()` always lays the hips beside the boots | M02 | Open, before both are merged (`WATCH-fall-prone.jpg`) |
| M21 | lie, lie-dead, from tick 42 | A lying man has gun and hands under the snow, gun up to 47 cm, fingers up to 35, and his face in the snow: eyes at 0.16 m, the rules say 0.30 | In the game a lying man still gets the standing hold, which replaces M01's arms and back | M10 (soldier), M02 (foes) | Open (`WATCH-lie-down.jpg`, `WATCH-lie-or-dead.jpg`). With `dc4fe613` the eyes are at 0.08 m |
| M22 | shuffle-turn, from tick 99 | Walking left along the wall, his left hand is up to 14 cm beside the fore-end | The hips turn 58 degrees left, the gun stays on the wall | M10, M01 | Open, measured without `d435f55d` (`WATCH-wall-turn.jpg`). With `dc4fe613` 10.7 cm |
| M23 | shuffle-turn, ticks 97 and 99 | Stopping and turning round behind the wall, the right knee moves 20 to 22 cm in one tick. Hardly seen at real speed | Walk along the wall | M01 | Open, small |
| M24 | lie-slope | Lying on a 25 % slope he is as level as on flat ground, chest and head partly in the hill | The lying pose does not know the slope | M01 | Open (`WATCH-lie-slope.jpg`) |
| M25 | lie, ticks 115 to 125 | Rising, he is drawn at full height up to 10 ticks before the rules count him as standing. A foe counts as lying at once and is drawn so 13 ticks later | The rules change the height in one tick | M07 | Decision 76: the height in the rules follows the change over its ticks |
| M26 | reload, ticks 88 to 101 | The hand does not freeze, but it creeps the new magazine home, 10 cm in 14 ticks, without a knock at the end | Timing of the hand | M10 | Open, small (`WATCH-reload-hands0.jpg`) |
| M27 | reload | The gun was empty, and nobody pulls the bolt afterwards | `changeBox()` in `Handling.kt` has no such step; it needs time from the rules | M10 | Decision 75: fitted into the present time of the reload |
| M28 | not filmed, found by M10's own reviewer at `e0647a33` | Reloading while ducked, his hands miss gun and pouch by up to 12 cm; with the sniper rifle the right hand hangs in the air. The rocket's tube goes into his neck | The new carry close to the chest | M10 | Being repaired. At `dc4fe613` it was right for most weapons |

Pictures of M1, M5, M9 and M6, from top to bottom: [WATCH-faults-soldier.jpg](WATCH-faults-soldier.jpg). Pictures of M13, M5, M10 with M12, and M9 at `0972334e`: [WATCH-faults-soldier2.jpg](WATCH-faults-soldier2.jpg).

**Good, leave it alone:** planted boots slide at most 0.08 cm, steps fit the speed, heel strike and toe-off are right, feet step round in a turn, the hips follow the gun, and the right palm stays on the grip in every frame.

**Which night the chowki7 sheets show:** `FirstNight` on Jawan at `e6da438d9`, before the armoury door, decision 58 and the new map of M19 were merged. The fan of lines in the first picture of each `high` sheet, and the pixel height in some `player` captions, are faults of the film tool.
