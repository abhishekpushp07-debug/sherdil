# S042 Dawai, taaqat, gir kar uthna: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S042.01 [STD] [T1] List medicine and boosts with numbers
- [ ] S042.02 [MAX] [T1] Bandage gives fifteen in four seconds
- [ ] S042.03 [STD] [T1] First-aid in six, medkit in eight
- [ ] S042.04 [MAX] [T1] Cancel healing by sprint, fire, hit
- [ ] S042.05 [MAX] [T1] Lay out the progress ring
- [ ] S042.06 [STD] [T1] Heal with the smallest fitting item
- [ ] S042.07 [MAX] [T1] Hold Heal to choose from a wheel
- [ ] S042.08 [STD] [T1] Chai heals slowly and speeds feet
- [ ] S042.09 [STD] [T1] Painkiller heals and steadies aim
- [ ] S042.10 [STD] [T1] Keep one of each boost
- [ ] S042.11 [STD] [T1] Pause cold with a heat packet
- [ ] S042.12 [MAX] [T1] Fall downed when adrenaline is carried
- [ ] S042.13 [MAX] [T1] Self-revive in six seconds
- [ ] S042.14 [MAX] [T1] Die without a shot, revive once
- [ ] S042.15 [MAX] [T1] Let foes ignore, then finish
- [ ] S042.16 [STD] [T1] Revive progress only while still
- [ ] S042.17 [STD] [T1] Play medicine and heartbeat cues
- [ ] S042.18 [STD] [T1] Keep the death screen for real death
- [ ] S042.19 [MAX] [T5] Pose healing and crawling soldier
- [ ] S042.20 [MAX] [T5] See the heal wheel and ring
- [ ] S042.21 [MAX] [T5] Show fall, crawl and self-revive
- [ ] S042.22 [MAX] [T5] Voice bandage, sip, shot and heartbeat
- [ ] S042.23 [STD] [T1] Name medicine in three languages
- [ ] S042.24 [MAX] [T1] Test player heals and revives
- [ ] S042.25 [STD] [T2] Phase gate: Dawai, taaqat, gir kar uthna

### S042.01  List medicine and boosts with numbers   [STD] [T1]
Goal:   All seven health items exist with the design's weight, tier, amounts and times.
Read:   docs/v2/GEAR.md, design2/gear.json, src/core2/data/items.ts
Change: src/core2/data/heal.ts, test/core2/heal.test.ts
Do:     1. Write the test "heal: seven health items match the table": weights 2, 6, 12, 5, 1, 2, 1. 2. Assert tiers per design2/gear.json; bandage +15, 4 s, cap 75, carry 5; firstaid 75, 6 s; medkit 100, 8 s. 3. Assert chai 60 s, +1, +6%; painkiller 90 s, +0.7, bloom 0.85; adrenaline 6 s, 30, once; heatpack 90 s. 4. Add src/core2/data/heal.ts, keyed by the ids already in src/core2/data/items.ts.
Check:  npm run test:one -- "heal: seven health items match the table"
Expect: 1 pass, 0 fail
If stuck: Bandage carry limit is 5.

### S042.02  Bandage gives fifteen in four seconds   [MAX] [T1]
Goal:   A bandage restores 15 health over 4 seconds, never above 75.
Read:   src/core2/data/heal.ts, src/core2/step.ts, src/core2/types.ts, docs/v2/GEAR.md
Change: src/core2/heal.ts, src/core2/step.ts, src/core2/types.ts, test/core2/heal.test.ts
Do:     1. Write the test "heal: bandage +15 over 4 s capped 75": from 40: 55 after 4 s; from 70: 75; at 75 refused; count drops by one. 2. Act on phase 20's Input2.heal; add an optional healWith field; put the state in src/core2/heal.ts. 3. Add health evenly across 4 s; spend the item only when it completes. 4. Emit heal-started with the item id.
Check:  npm run test:one -- "heal: bandage +15 over 4 s capped 75"
Expect: 1 pass, 0 fail
If stuck: Interrupted: health already gained stays, item not spent.
Criteria: B1.1, B1.3

### S042.03  First-aid in six, medkit in eight   [STD] [T1]
Goal:   First-aid sets health to 75 after 6 seconds, medkit to 100 after 8.
Read:   src/core2/heal.ts, src/core2/data/heal.ts
Change: src/core2/heal.ts, test/core2/heal.test.ts
Do:     1. Write the test "heal: firstaid to 75 in 6 s": from 10: 10 at 5.9 s, 75 at 6. 2. Assert medkit from 10: 10 at 7.9 s, 100 at 8. 3. Apply the whole amount at completion. 4. Refuse first-aid at 75 or more and medkit at 100.
Check:  npm run test:one -- "heal: firstaid to 75 in 6 s"
Expect: 1 pass, 0 fail
If stuck: No partial health on cancel.
Criteria: B1.1, B1.3

### S042.04  Cancel healing by sprint, fire, hit   [MAX] [T1]
Goal:   Sprinting, blind fire, a launch or throw, rolling or being hit cancels healing; ducking does not.
Read:   src/core2/heal.ts, src/core2/fire.ts, src/core2/damage.ts, src/core2/roll.ts
Change: src/core2/heal.ts, src/core2/fire.ts, test/core2/heal.test.ts
Do:     1. Write the test "heal: sprint fire roll or hit cancels": medkit at 3 s: cancelled, item kept. 2. Cancel on sprint, roll, a damaging hit, and blind-fire, launch or throw inputs. 3. Emit heal-cancelled with a reason. 4. Assert each case, that ducking continues, and no auto-shot while healing.
Check:  npm run test:one -- "heal: sprint fire roll or hit cancels"
Expect: 1 pass, 0 fail
If stuck: Auto-fire is already held while healing (phase 5). A shot stopped by cover is not a hit.
Criteria: B1.2

### S042.05  Lay out the progress ring   [MAX] [T1]
Goal:   The HUD view carries the share of healing done, and it is drawn around the Heal button.
Read:   src/core2/heal.ts, src/app2/controls2.ts, src/app2/hud2.ts, docs/v2/SCREENS.md
Change: src/app2/healbutton.ts, src/app2/hud2.ts, src/render/hud2.ts, test/app2/healbutton.test.ts
Do:     1. Write the test "healbutton: ring fills with heal time": bandage at 2 s: 0.5; medkit: 0.25. 2. Add src/app2/healbutton.ts: pure ring share and item icon on phase 20's Heal button box. 3. Assert cancelled gives no ring. 4. Draw the ring in src/render/hud2.ts.
Check:  npm run test:one -- "healbutton: ring fills with heal time"
Expect: 1 pass, 0 fail
If stuck: Ring share comes from game ticks.
Criteria: B1.2

### S042.06  Heal with the smallest fitting item   [STD] [T1]
Goal:   A tap on Heal uses the smallest carried item that covers the wound.
Read:   src/core2/heal.ts, src/core2/data/heal.ts
Change: src/core2/heal.ts, test/core2/heal.test.ts
Do:     1. Write the test "heal: tap picks the smallest item that fits": hp 62 carries all: bandage; hp 40: firstaid; hp 80: medkit; only bandage at 40: bandage. 2. Add pickHeal(health, carried): bandage if it reaches 75, else firstaid, else medkit. 3. Above 75 only medkit fits.
Check:  npm run test:one -- "heal: tap picks the smallest item that fits"
Expect: 1 pass, 0 fail
If stuck: Return none with a reason when nothing helps.

### S042.07  Hold Heal to choose from a wheel   [MAX] [T1]
Goal:   Holding Heal opens a wheel to choose any carried medicine or boost.
Read:   src/app2/healbutton.ts, src/app2/controls2.ts, src/core2/data/heal.ts
Change: src/app2/healbutton.ts, src/app2/controls2.ts, test/app2/healbutton.test.ts
Do:     1. Write the test "healbutton: hold opens wheel of carried medicine": hold 0.3 s: sectors with counts; release picks; outside cancels; tap still quick-heals. 2. Add wheel sectors to healbutton.ts. 3. Route hold through src/app2/controls2.ts; assert a tap still sends heal once and holding H opens.
Check:  npm run test:one -- "healbutton: hold opens wheel of carried medicine"
Expect: 1 pass, 0 fail
If stuck: Game keeps running while the wheel is open.

### S042.08  Chai heals slowly and speeds feet   [STD] [T1]
Goal:   Chai gives 1 health a second, 6% speed and no cold damage for 60 seconds.
Read:   src/core2/heal.ts, src/core2/data/heal.ts, src/core2/move.ts
Change: src/core2/heal.ts, src/core2/move.ts, src/core2/types.ts, test/core2/heal.test.ts
Do:     1. Write the test "heal: chai 60 s +1 a second +6% speed": from 30: 90 after 60 s; run 4.2 becomes 4.452; cold damage paused; ends at 60 s. 2. Add timed boosts to the soldier in src/core2/heal.ts. 3. Apply the speed factor in src/core2/move.ts; expose coldPaused.
Check:  npm run test:one -- "heal: chai 60 s +1 a second +6% speed"
Expect: 1 pass, 0 fail
If stuck: Regeneration may pass 75, up to 100.
Criteria: B1.4

### S042.09  Painkiller heals and steadies aim   [STD] [T1]
Goal:   A painkiller gives 0.7 health a second and 15% less bloom for 90 seconds.
Read:   src/core2/heal.ts, src/core2/fire.ts, src/core2/data/heal.ts
Change: src/core2/heal.ts, src/core2/fire.ts, test/core2/heal.test.ts
Do:     1. Write the test "heal: painkiller 90 s +0.7 and bloom -15%": from 30: 93 after 90 s; ak bloom per shot 0.045 to 0.03825. 2. Keep fractional health in the state. 3. Multiply bloom per shot by 0.85 while active.
Check:  npm run test:one -- "heal: painkiller 90 s +0.7 and bloom -15%"
Expect: 1 pass, 0 fail
If stuck: Stacks with compensator by multiplying.
Criteria: B1.4

### S042.10  Keep one of each boost   [STD] [T1]
Goal:   One chai and one painkiller can run together; a repeat only refreshes its time.
Read:   src/core2/heal.ts, src/core2/data/heal.ts
Change: src/core2/heal.ts, test/core2/heal.test.ts
Do:     1. Write the test "heal: boosts stack one of each": chai plus painkiller gives 1.7 a second; second chai at 30 s resets to 60 s, still +1. 2. Store at most one timer per boost kind. 3. Pause no timer while healing.
Check:  npm run test:one -- "heal: boosts stack one of each"
Expect: 1 pass, 0 fail
If stuck: Boosts survive being hit.
Criteria: B1.4

### S042.11  Pause cold with a heat packet   [STD] [T1]
Goal:   A heat packet pauses cold damage for 90 seconds.
Read:   src/core2/heal.ts, src/core2/data/heal.ts
Change: src/core2/heal.ts, test/core2/heal.test.ts
Do:     1. Write the test "heal: heatpack pauses cold for 90 s": coldPaused true at 89 s, false at 90 s; no health change. 2. Treat heatpack as a boost that only sets coldPaused. 3. Make chai and heatpack share the coldPaused query. 4. Assert health is unchanged.
Check:  npm run test:one -- "heal: heatpack pauses cold for 90 s"
Expect: 1 pass, 0 fail
If stuck: Cold damage itself arrives later.

### S042.12  Fall downed when adrenaline is carried   [MAX] [T1]
Goal:   At zero health with adrenaline the soldier is downed with 30 health, crawls at 0.5 m/s and cannot fire.
Read:   src/core2/damage.ts, src/core2/move.ts, src/core2/types.ts, docs/v2/GEAR.md
Change: src/core2/downed.ts, src/core2/damage.ts, src/core2/step.ts, test/core2/downed.test.ts
Do:     1. Write the test "downed: zero health with adrenaline means downed": lethal hit: downed, mission still playing. 2. Add src/core2/downed.ts and a life union up, downed, dead; emit downed. 3. Give the downed man 30 health; hits reduce it, zero kills. 4. Change phase 7's lose rule to fire only on dead. 5. Assert crawl 0.5 m/s, fire and heal refused, blast also downs.
Check:  npm run test:one -- "downed: zero health with adrenaline means downed"
Expect: 1 pass, 0 fail
If stuck: The 30 pool is what lets a hit cancel a revive without killing.
Criteria: B9.1

### S042.13  Self-revive in six seconds   [MAX] [T1]
Goal:   Holding revive for 6 seconds restores 30 health, and a hit cancels it.
Read:   src/core2/downed.ts, src/core2/damage.ts, src/core2/heal.ts
Change: src/core2/downed.ts, src/core2/step.ts, src/core2/types.ts, test/core2/downed.test.ts
Do:     1. Write the test "downed: hold 6 s revives to 30, hit cancels": hold 6 s: health 30, shot spent. 2. While downed, held heal input is the revive; emit revived. 3. Assert a hit at 5 s resets progress and keeps the shot. 4. Assert releasing early resets.
Check:  npm run test:one -- "downed: hold 6 s revives to 30, hit cancels"
Expect: 1 pass, 0 fail
If stuck: A hit that empties the 30 kills.
Criteria: B9.2

### S042.14  Die without a shot, revive once   [MAX] [T1]
Goal:   Without adrenaline, or on a second fall in a mission, zero health is death.
Read:   src/core2/downed.ts, src/core2/damage.ts, src/core2/scenario.ts
Change: src/core2/downed.ts, src/core2/types.ts, test/core2/downed.test.ts
Do:     1. Write the test "downed: second fall in a mission is death": revive, carry another, lethal hit: dead. 2. Store a revive-used flag on the mission state; a new mission resets it. 3. Assert no adrenaline: dead at once, one death event, revive input ignored. 4. Keep the death cause as src/core2/damage.ts records it.
Check:  npm run test:one -- "downed: second fall in a mission is death"
Expect: 1 pass, 0 fail
If stuck: Checkpoint reload restores the flag as saved.
Criteria: B9.3, B9.4

### S042.15  Let foes ignore, then finish   [MAX] [T1]
Goal:   Foes hold fire for 2 seconds after he falls, then shoot to finish him.
Read:   src/core2/ai/combat.ts, src/core2/downed.ts
Change: src/core2/ai/combat.ts, test/core2/downed.test.ts
Do:     1. Write the test "downed: foes switch away 2 s then finish": no shot for 2 s, then firing. 2. Add a 2 s hold-off for a downed soldier in src/core2/ai/combat.ts. 3. Downed target factor is prone, 0.70; assert. 4. Assert hits drain his 30 and then kill.
Check:  npm run test:one -- "downed: foes switch away 2 s then finish"
Expect: 1 pass, 0 fail
If stuck: Allies arrive in a later phase; do not add one here.

### S042.16  Revive progress only while still   [STD] [T1]
Goal:   Revive progress counts only while the downed soldier holds still.
Read:   src/core2/downed.ts, src/core2/move.ts
Change: src/core2/downed.ts, test/core2/downed.test.ts
Do:     1. Write the test "downed: crawling resets the revive ring": hold 4 s, move: progress 0; hold again 6 s: up with 30. 2. Reset progress on any crawl movement. 3. Expose progress as a share from 0 to 1 for the ring.
Check:  npm run test:one -- "downed: crawling resets the revive ring"
Expect: 1 pass, 0 fail
If stuck: A blast push is a hit and already resets.

### S042.17  Play medicine and heartbeat cues   [STD] [T1]
Goal:   Heal, downed and revive events pick their own sound cues in the game.
Read:   src/audio/guns.ts, src/core2/heal.ts, src/core2/downed.ts, src/web/play2.ts
Change: src/audio/guns.ts, test/app2/gunsound.test.ts
Do:     1. Write the test "sound: medicine events pick their cues": heal-started gives med:<item>; downed med:heartbeat. 2. Run a short world producing heal-started, downed and revived; assert each event. 3. Extend cueFor in src/audio/guns.ts: seven items, heartbeat on downed, stop on revived or death.
Check:  npm run test:one -- "sound: medicine events pick their cues"
Expect: 1 pass, 0 fail
If stuck: src/web/play2.ts already plays whatever cueFor returns.

### S042.18  Keep the death screen for real death   [STD] [T1]
Goal:   Downed shows a revive button; only real death opens the death screen.
Read:   src/app2/death.ts, src/app2/healbutton.ts, src/app2/hud2.ts, src/core2/downed.ts
Change: src/app2/death.ts, src/app2/healbutton.ts, src/app2/hud2.ts, test/app2/healbutton.test.ts
Do:     1. Write the test "healbutton: downed shows revive, dead shows death": view downed: revive button and no death screen; view dead: death screen with cause. 2. Make src/app2/death.ts open only on dead. 3. Replace Heal with a hold-to-revive button while downed, with ring.
Check:  npm run test:one -- "healbutton: downed shows revive, dead shows death"
Expect: 1 pass, 0 fail
If stuck: Fire buttons hidden while downed.
Criteria: B9.3

### S042.19  Pose healing and crawling soldier   [MAX] [T5]
Goal:   Healing and downed poses read clearly on the soldier.
Read:   src/render/field2/soldier.ts, src/core2/heal.ts, src/core2/downed.ts
Change: src/render/field2/soldier.ts
Do:     1. Add kneel-and-wrap pose and a dragging crawl pose. 2. Register see-scene "heal-poses" in src/web/scenes.ts with a prone aiming man beside them. 3. Open the picture and compare.
Check:  SEE: npm run see -- heal-poses; one kneels with both hands on an arm; one lies on his side, rifle not raised; third lies aiming
Expect: Two poses distinct.
If stuck: No gore.
Criteria: B9.1

### S042.20  See the heal wheel and ring   [MAX] [T5]
Goal:   The progress ring and the open heal wheel are visible on a phone picture.
Read:   src/app2/healbutton.ts, src/app2/hud2.ts, src/render/hud2.ts
Change: src/app2/hud2.ts, src/render/hud2.ts
Do:     1. Put the open heal wheel's sectors into the HUD view in src/app2/hud2.ts. 2. Draw the wheel and a thick ring in src/render/hud2.ts. 3. Register see-scene "heal-ring" in src/web/scenes.ts: medkit half done, wheel open with three items. 4. Open the picture.
Check:  SEE: npm run see -- heal-ring --size 1280x576; a half-closed ring surrounds Heal; three wheel sectors show icons and counts without covering other buttons
Expect: Ring and wheel visible.
If stuck: Half of 8 s is tick 120.
Criteria: B1.2

### S042.21  Show fall, crawl and self-revive   [MAX] [T5]
Goal:   A downed soldier crawls behind cover, revives and stands.
Read:   src/render/field2/soldier.ts, src/core2/downed.ts, src/core2/scenario.ts
Change: src/core2/scenarios/clinic.ts, src/render/field2/soldier.ts
Do:     1. Add src/core2/scenarios/clinic.ts, listed in src/core2/scenarios/index.ts: lethal shot near a wall, shot carried. 2. Script crawl, 6 s hold, stand. 3. Register watch-scenario "revive" in src/web/scenes.ts and note seconds.
Check:  WATCH: npm run watch -- revive 18; he drops, drags himself behind the wall, lies still about six seconds, then stands
Expect: All four seen.
If stuck: Screen edge may dim while downed.
Criteria: B9.2

### S042.22  Voice bandage, sip, shot and heartbeat   [MAX] [T5]
Goal:   The cue file plays distinct medicine sounds and a heartbeat.
Read:   src/audio/guns.ts, src/core2/data/heal.ts
Change: src/audio/guns.ts
Do:     1. Synthesise cloth wrap, sip, injector hiss, slow heartbeat. 2. Register hear-cue "medicine" in src/web/cues.ts in that order. 3. Render and listen.
Check:  HEAR: npm run hear -- medicine; cloth rustle, a sip, a sharp hiss, then heartbeats whose gaps get shorter
Expect: Four sounds heard.
If stuck: Heartbeat stops on revive or death.

### S042.23  Name medicine in three languages   [STD] [T1]
Goal:   Medicine names, hints and refusal reasons exist in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts, src/core2/heal.ts
Change: src/app2/healbutton.ts, test/app2/heal-strings.test.ts
Do:     1. Write the test "strings: medicine names and reasons in three languages": Patti, First-aid, Medkit, Chai, Dard ki goli, Adrenaline, Garmi ka packet, revive, cancelled. 2. Add keys to src/core/data/strings.ts. 3. Map refusal reasons exhaustively in healbutton.ts.
Check:  npm run test:one -- "strings: medicine names and reasons in three languages"
Expect: 1 pass, 0 fail
If stuck: Say why it failed, in one row.

### S042.24  Test player heals and revives   [MAX] [T1]
Goal:   The test player heals behind cover and revives itself when downed.
Read:   src/core2/bot2.ts, src/core2/heal.ts, src/core2/downed.ts, src/core2/scenarios/clinic.ts
Change: src/core2/bot2.ts, test/core2/downed.test.ts
Do:     1. Write the test "bot2: heals in cover and revives when downed": bot at 40 ducks and uses firstaid; downed, it crawls to cover and holds 6 s. 2. Heal only when no foe has line of sight. 3. When downed, crawl to nearest cover, then hold revive.
Check:  npm run test:one -- "bot2: heals in cover and revives when downed"
Expect: 1 pass, 0 fail
If stuck: If no cover in 4 m, revive where it lies.
Criteria: B1.1

### S042.25  Phase gate: Dawai, taaqat, gir kar uthna   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S042/spec.md, specs/S042/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S042/tasks.md, docs/v2/SCORE.md, specs/S042/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
