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

The nights can be played again: probe, patch and starts are in [WATCH-nights](WATCH-nights).

## Motion

Reported ready, not judged on film yet: the crouch (M9) in `399d942f`, the foes' raise (M3) in `ab622492`, the foes' recoil and hits (M6, M7) in `36cc5808`. M09 is repairing M1, M10 the soldier's part of M5 to M8 and M10.

| # | Film and second | What is seen | Cause | Owner |
|---|---|---|---|---|
| M1 | follow0, 7.40 to 9.03 s and every crouch | The crouched soldier floats and treads on the spot, no boot on the ground. **Spoils the fight** | In `Legs.fit()` the loop that raises the heel is off for `Gait.STILL`, so the whole boot is lifted | M09, M01 |
| M2 | all | The dead stay on their feet. **Spoils the fight** | No fall exists | M02 |
| M3 | follow7, 6.17 s | A foe's gun jumps between belly and shoulder in one frame, 35 degrees, 41 times. **Spoils the fight** | Foes have no raise | M02 |
| M4 | player, 7.17 s | A warning at 20 m can hardly be noticed: the man is 36 to 50 of 720 pixels high | The raise takes one frame and there is no other sign | M02 for the raise; Codex for a sign on the screen (N032) and a sound (N031) |
| M5 | follow0, 6.30 to 6.73 s and 7.43 to 9.07 s | The rifle goes through the sandbags, 215 of 361 ticks | `hold` knows nothing of cover, and he stands 0.8 m from it | M10, M01 |
| M6 | follow0, 5.13 and 9.30 s | No recoil at all, for foes neither | No kick exists | M10 |
| M7 | follow0, 7.27 s | Hit for 17 health, he does not react. Foes 4 (9.30 s) and 6 (11.27 s) lose 59 and do not either | No reaction exists | M10, M02 |
| M8 | follow7, 7.67 to 8.93 s | Standing foes are statues, all in the same pose | After `hold` the head points along the gun, so glances are lost; no breath is visible | M02, M10 |
| M9 | follow0, 6.17 s | He drops and rises without weight, the head falls 11.7 cm in the first tick | `stride.toward(goal, 0.3)` takes its largest step first | M01, M09 |
| M10 | follow0, 7.70 and 9.53 s | The soldier's gun drops in one frame, 33 degrees | The film had to choose how far the gun is raised, because no code says it; the app will have the same gap | M10 |
| M11 | follow7, 16 s, foe 5 | In a fast turn the left hand leaves the gun by up to 3 cm. Only on a close look | The gun turns faster than the hips | M10 |
| M12 | follow7, 9.53 s | A flash on a lowered gun | Our drawing | M05 |

Pictures of M1, M5, M9 and M6, from top to bottom: [WATCH-faults-soldier.jpg](WATCH-faults-soldier.jpg).

**Good, leave it alone:** planted boots slide at most 0.08 cm, steps fit the speed, heel strike and toe-off are right, feet step round in a turn, the hips follow the gun, and the right palm stays on the grip in every frame.
