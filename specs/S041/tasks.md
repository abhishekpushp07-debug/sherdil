# S041 Dhaal: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S041.01 [STD] [T1] Carry the shield as worn gear
- [ ] S041.02 [MAX] [T1] Raise in half a second, lower in 0.3
- [ ] S041.03 [MAX] [T1] Block bullets in the front arc
- [ ] S041.04 [STD] [T1] Wear the shield by damage stopped
- [ ] S041.05 [MAX] [T1] Fire at shields only when it can work
- [ ] S041.06 [STD] [T1] Slow the soldier behind a raised shield
- [ ] S041.07 [MAX] [T1] Allow only pistol or SMG and no roll
- [ ] S041.08 [STD] [T1] Refuse the shield mid-roll
- [ ] S041.09 [STD] [T1] Drop a broken shield in pieces
- [ ] S041.10 [STD] [T1] Play shield sounds from shield events
- [ ] S041.11 [MAX] [T1] Make riflemen flank a raised shield
- [ ] S041.12 [MAX] [T1] Make grenade holders throw at shields
- [ ] S041.13 [MAX] [T1] Run the shield arena
- [ ] S041.14 [MAX] [T1] Show one shield button
- [ ] S041.15 [STD] [T1] Wire the button and a key
- [ ] S041.16 [STD] [T1] Show shield durability on the HUD
- [ ] S041.17 [MAX] [T5] Model the shield on back and arm
- [ ] S041.18 [MAX] [T5] Animate raising and lowering
- [ ] S041.19 [MAX] [T5] Show hits, cracks and breaking
- [ ] S041.20 [MAX] [T5] Cross a street under fire
- [ ] S041.21 [MAX] [T5] Voice clank, hit and break
- [ ] S041.22 [STD] [T1] Name the shield in three languages
- [ ] S041.23 [MAX] [T1] Test player crosses with the shield
- [ ] S041.24 [STD] [T1] Put the shield into the fingerprint
- [ ] S041.25 [STD] [T2] Phase gate: Dhaal

### S041.01  Carry the shield as worn gear   [STD] [T1]
Goal:   A ballistic shield can be picked up, carried on the back and dropped with its durability.
Read:   src/core2/inventory.ts, src/core2/data/gear.ts, src/core2/shield.ts, docs/v2/GEAR.md
Change: src/core2/data/gear.ts, src/core2/inventory.ts, src/core2/types.ts, test/core2/shield.test.ts
Do:     1. Write the test "shield: dhaal is carried on the back with 400": pick up dhaal: worn on back, durability 400, weight 30, tier durlabh; drop keeps durability. 2. Add dhaal to src/core2/data/gear.ts: durability 400, arc 120, speed 0.6, weight 30. 3. Add a shield slot with state stowed.
Check:  npm run test:one -- "shield: dhaal is carried on the back with 400"
Expect: 1 pass, 0 fail
If stuck: The function in shield.ts for foe shields already exists.
Criteria: B3.1

### S041.02  Raise in half a second, lower in 0.3   [MAX] [T1]
Goal:   One input raises the shield in 0.5 seconds and lowers it in 0.3 seconds.
Read:   src/core2/shield.ts, src/core2/step.ts, src/core2/types.ts
Change: src/core2/shield.ts, src/core2/step.ts, src/core2/types.ts, test/core2/shield.test.ts
Do:     1. Write the test "shield: raise 0.5 s and lower 0.3 s": blocking false at 0.49 s, true at 0.5. 2. Add an Input2 toggle-shield action; lowering ends at 0.3 s. 3. Model stowed, raising, raised, lowering as a union with time left. 4. Emit shield-raised when raise starts; assert it once.
Check:  npm run test:one -- "shield: raise 0.5 s and lower 0.3 s"
Expect: 1 pass, 0 fail
If stuck: Cannot raise while rolling, healing or climbing.
Criteria: B3.1

### S041.03  Block bullets in the front arc   [MAX] [T1]
Goal:   A raised shield stops bullets within its 120 degree front arc, which turns with the soldier, ducked or moving.
Read:   src/core2/shield.ts, src/core2/damage.ts, src/core2/move.ts, docs/v2/ACCURACY.md
Change: src/core2/shield.ts, src/core2/damage.ts, src/core2/move.ts, test/core2/shield.test.ts
Do:     1. Write the test "shield: blocks inside 120 degrees only": 0 and 59 degrees stopped; 61 and 180 hit. 2. Route enemy hits on the soldier through the shield function, using his facing; emit shield-blocked. 3. While raised face the current target in src/core2/move.ts. 4. Assert after turning 90 degrees, and while ducked, the arc follows. 5. Enemy hit chance is computed as exposed.
Check:  npm run test:one -- "shield: blocks inside 120 degrees only"
Expect: 1 pass, 0 fail
If stuck: Do not give foes chance 0, or they never fire.
Criteria: B3.2

### S041.04  Wear the shield by damage stopped   [STD] [T1]
Goal:   The shield loses 400 durability by what it stops, and AP passes it at 40%.
Read:   src/core2/shield.ts, src/core2/damage.ts, docs/v2/GEAR.md
Change: src/core2/shield.ts, src/core2/damage.ts, test/core2/shield.test.ts
Do:     1. Write the test "shield: durability falls by stopped damage": three 34 hits leave 298 of 400. 2. Assert 50 damage on 20 left passes 30. 3. AP 7.62 (32.3): man takes 12.92 before vest; shield loses 19.38. 4. Apply difficulty before splitting; vest only to what passes.
Check:  npm run test:one -- "shield: durability falls by stopped damage"
Expect: 1 pass, 0 fail
If stuck: Use the same pass function as foe shields; one code path.
Criteria: B3.2

### S041.05  Fire at shields only when it can work   [MAX] [T1]
Goal:   The soldier holds ball fire at a foe's shield front but fires AP, or from the side.
Read:   src/core2/aim.ts, src/core2/fire.ts, src/core2/shield.ts, docs/v2/ACCURACY.md
Change: src/core2/aim.ts, test/core2/shield.test.ts
Do:     1. Write the test "shield: he shoots a shield front only with AP": ball at front: no shot in 3 s. 2. Set the target factor to 0 for ball at a raised shield's front. 3. With AP keep the factor of an exposed man; assert he fires. 4. Assert ball fires from 90 degrees.
Check:  npm run test:one -- "shield: he shoots a shield front only with AP"
Expect: 1 pass, 0 fail
If stuck: Factor 0 applies to the soldier's auto-fire only.

### S041.06  Slow the soldier behind a raised shield   [STD] [T1]
Goal:   Raised, the soldier moves at 60% speed; stowed, at full speed.
Read:   src/core2/move.ts, src/core2/shield.ts, docs/v2/GEAR.md
Change: src/core2/move.ts, test/core2/shield.test.ts
Do:     1. Write the test "shield: raised speed x0.6 and normal stowed": run 4.2 becomes 2.52 m/s, walk 2.2 becomes 1.32; lowered returns to 4.2. 2. Apply 0.6 in src/core2/move.ts while raising or raised; assert both. 3. Disallow sprint while raised; assert it.
Check:  npm run test:one -- "shield: raised speed x0.6 and normal stowed"
Expect: 1 pass, 0 fail
If stuck: Drain no stamina from the sprint that is refused.
Criteria: B3.3

### S041.07  Allow only pistol or SMG and no roll   [MAX] [T1]
Goal:   A raised shield permits fire only from a pistol or SMG and forbids rolling.
Read:   src/core2/fire.ts, src/core2/slots.ts, src/core2/roll.ts, src/core2/shield.ts
Change: src/core2/fire.ts, src/core2/slots.ts, src/core2/roll.ts, test/core2/shield.test.ts
Do:     1. Write the test "shield: raised fires pistol or smg only": insas in hand: raise draws the pistol. 2. Without pistol draw smg; with neither, nothing fires. 3. Use the normal swap time. 4. Refuse long guns and roll while raised, with reasons; assert each.
Check:  npm run test:one -- "shield: raised fires pistol or smg only"
Expect: 1 pass, 0 fail
If stuck: Lowering does not auto-swap back.
Criteria: B3.3

### S041.08  Refuse the shield mid-roll   [STD] [T1]
Goal:   The shield cannot be raised mid-roll, and raising cancels a running long-gun reload.
Read:   src/core2/shield.ts, src/core2/roll.ts, src/core2/reload.ts
Change: src/core2/shield.ts, src/core2/reload.ts, test/core2/shield.test.ts
Do:     1. Write the test "shield: no raise while rolling": toggle during a roll: stays stowed. 2. Refuse with a reason during a roll or heal-like action. 3. Raise during an insas reload cancels it, magazine unchanged. 4. Assert a pistol reload works while raised.
Check:  npm run test:one -- "shield: no raise while rolling"
Expect: 1 pass, 0 fail
If stuck: Use phase 6's reload cancel.

### S041.09  Drop a broken shield in pieces   [STD] [T1]
Goal:   A shield at zero durability breaks, emits an event and is removed.
Read:   src/core2/shield.ts, src/core2/inventory.ts, src/core2/types.ts
Change: src/core2/shield.ts, src/core2/inventory.ts, src/core2/types.ts, test/core2/shield.test.ts
Do:     1. Write the test "shield: at zero it breaks and is gone": stopping the last point emits shield-broken once; slot empty; speed restored; no ground item. 2. Emit shield-broken with position and facing. 3. Clear the slot and the raised state.
Check:  npm run test:one -- "shield: at zero it breaks and is gone"
Expect: 1 pass, 0 fail
If stuck: A broken shield cannot be repaired or picked up.

### S041.10  Play shield sounds from shield events   [STD] [T1]
Goal:   Raise, block and break events each pick their own shield sound cue.
Read:   src/audio/guns.ts, src/core2/shield.ts, src/core2/types.ts, src/web/play2.ts
Change: src/audio/guns.ts, test/app2/gunsound.test.ts
Do:     1. Write the test "sound: shield events pick their cues": raised, blocked, broken give shield:raise, shield:hit, shield:break. 2. Run a short fight that produces all three events; assert each happens. 3. Extend cueFor in src/audio/guns.ts for the three.
Check:  npm run test:one -- "sound: shield events pick their cues"
Expect: 1 pass, 0 fail
If stuck: src/web/play2.ts already plays whatever cueFor returns. Missing events are fixed in shield.ts.

### S041.11  Make riflemen flank a raised shield   [MAX] [T1]
Goal:   Riflemen facing a raised shield move to fire from outside its arc.
Read:   src/core2/ai/flank.ts, src/core2/ai/combat.ts, src/core2/shield.ts
Change: src/core2/ai/flank.ts, src/core2/ai/combat.ts, test/core2/shield.test.ts
Do:     1. Write the test "shield: rifleman moves to get behind it": two riflemen: within 6 s one leaves the arc. 2. Penalise firing points inside a raised shield's arc in src/core2/ai/flank.ts. 3. The other keeps firing from the front; assert. 4. Keep earlier flank tests green.
Check:  npm run test:one -- "shield: rifleman moves to get behind it"
Expect: 1 pass, 0 fail
If stuck: If no route exists, keep shooting the shield.

### S041.12  Make grenade holders throw at shields   [MAX] [T1]
Goal:   A foe holding a phase 14 grenade throws at a raised shield without waiting six seconds.
Read:   src/core2/ai/flank.ts, src/core2/ai/grenade.ts, src/core2/shield.ts
Change: src/core2/ai/flank.ts, src/core2/ai/grenade.ts, test/core2/shield.test.ts
Do:     1. Write the test "shield: a foe with grenades throws at it": golabaaz 15 m, shield up: throw within 4 s. 2. Treat a raised shield as a second trigger for phase 14's throw in src/core2/ai/flank.ts. 3. Use the grenades foes already carry; add no new count. 4. Assert no throw with shield down in 4 s, or with a squadmate within 6 m of landing.
Check:  npm run test:one -- "shield: a foe with grenades throws at it"
Expect: 1 pass, 0 fail
If stuck: Phase 14 spacing of 8 s between throws still holds.

### S041.13  Run the shield arena   [MAX] [T1]
Goal:   One staged fight shows the arc, AP, blast and rear-shot rules together.
Read:   src/core2/scenario.ts, src/core2/shield.ts, src/core2/blast.ts, src/core2/damage.ts
Change: src/core2/scenarios/street.ts, test/core2/shield.test.ts
Do:     1. Write the test "shield: arena arc edges ap and blast": 59 stopped, 61 hits, AP 40%. 2. Add src/core2/scenarios/street.ts with a shooter per case and a crossing route; register "street" in src/core2/scenarios/index.ts. 3. Assert a frag 3 m in front does 75 and durability stays unchanged. 4. Assert a shot from behind does full damage.
Check:  npm run test:one -- "shield: arena arc edges ap and blast"
Expect: 1 pass, 0 fail
If stuck: Fix positions by angle. Blasts never call the shield function.
Criteria: B3.4

### S041.14  Show one shield button   [MAX] [T1]
Goal:   A single Dhaal button appears only when a shield is carried, in both layouts.
Read:   src/app2/layout.ts, src/app2/controls2.ts, src/core2/shield.ts, docs/v2/SCREENS.md
Change: src/app2/shieldbutton.ts, test/app2/shieldbutton.test.ts
Do:     1. Write the test "shield button: visible only when carried, both layouts": no shield: hidden; carried: one button; raised: lit; no overlap in 1600x720 or 1000x900. 2. Add src/app2/shieldbutton.ts: pure visibility, box and state. 3. Put it in the right arc beside Aad.
Check:  npm run test:one -- "shield button: visible only when carried, both layouts"
Expect: 1 pass, 0 fail
If stuck: At least 9 mm; 24 px clear of centre.
Criteria: B3.1

### S041.15  Wire the button and a key   [STD] [T1]
Goal:   Tapping the button or pressing X sends the shield toggle.
Read:   src/app2/controls2.ts, src/app2/shieldbutton.ts
Change: src/app2/controls2.ts, src/app2/hud2.ts, src/render/hud2.ts, test/app2/shieldbutton.test.ts
Do:     1. Write the test "shield button: tap and key X toggle": tap emits one toggle; X emits one toggle; holding does not repeat. 2. Route the box and key through src/app2/controls2.ts. 3. Draw the button from src/app2/hud2.ts. 4. Draw it in src/render/hud2.ts.
Check:  npm run test:one -- "shield button: tap and key X toggle"
Expect: 1 pass, 0 fail
If stuck: Multi-touch: move stick stays held.
Criteria: B3.1

### S041.16  Show shield durability on the HUD   [STD] [T1]
Goal:   The HUD shows the shield's remaining durability while it is carried.
Read:   src/app2/hud2.ts, src/core2/shield.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, test/app2/shieldbutton.test.ts
Do:     1. Write the test "shield button: bar shows durability share": 298 of 400: 0.745; 99: warning true. 2. Add the bar to the pure HUD view. 3. Draw it around the button, with a crack icon under 100.
Check:  npm run test:one -- "shield button: bar shows durability share"
Expect: 1 pass, 0 fail
If stuck: Colour plus a crack icon under 100.
Criteria: B3.2

### S041.17  Model the shield on back and arm   [MAX] [T5]
Goal:   The shield shows on the back when stowed and in front when raised.
Read:   src/render/field2/soldier.ts, src/core2/shield.ts, src/core2/data/gear.ts
Change: src/render/field2/soldier.ts, src/render/field2/items.ts
Do:     1. Model a tall shield with a slit, plain markings. 2. Attach to back or left arm by state. 3. Register see-scene "shield" in src/web/scenes.ts: ground, stowed, raised.
Check:  SEE: npm run see -- shield; one shield lies flat, one sits on a back, one covers a soldier knees to chin, pistol beside it
Expect: All three visible.
If stuck: No unit badges or words on it.

### S041.18  Animate raising and lowering   [MAX] [T5]
Goal:   Raising and lowering move smoothly and match their timings.
Read:   src/render/field2/soldier.ts, src/core2/shield.ts
Change: src/render/field2/soldier.ts, src/core2/scenarios/street.ts
Do:     1. Blend the arm over 0.5 s up and 0.3 s down. 2. Add script "shield-raise" toggling twice while walking. 3. Register it in src/web/scenes.ts and watch.
Check:  WATCH: npm run watch -- shield-raise 6; each raise takes about 15 frames, each lower about 9; shield never jumps; feet keep alternating
Expect: Two smooth toggles.
If stuck: No teleport of the mesh between states.
Criteria: B3.1

### S041.19  Show hits, cracks and breaking   [MAX] [T5]
Goal:   Hits spark on the shield, cracks grow and it falls in pieces.
Read:   src/render/field2/fx2.ts, src/core2/shield.ts
Change: src/render/field2/fx2.ts, src/render/field2/soldier.ts, src/core2/scenarios/street.ts
Do:     1. Spark on stopped hits; crack texture below half and quarter. 2. On shield-broken drop four pieces. 3. Add script "shield-break" and register it in src/web/scenes.ts.
Check:  WATCH: npm run watch -- shield-break 12; a spark at each hit; one crack set, later more; four pieces fall; soldier holds nothing
Expect: Sparks, cracks, break.
If stuck: Draw cracks in code.

### S041.20  Cross a street under fire   [MAX] [T5]
Goal:   The soldier crosses a street behind the raised shield while firing his pistol.
Read:   src/core2/scenarios/street.ts, src/core2/shield.ts, src/core2/ai/flank.ts
Change: src/core2/scenarios/street.ts
Do:     1. Add script "shield-street": raise, walk across facing two shooters, fire pistol. 2. Include one side shooter. 3. Register it in src/web/scenes.ts and watch.
Check:  WATCH: npm run watch -- shield-street 20; front tracers end on the shield; pistol flashes beside it; a side tracer reaches his body; he finishes standing
Expect: All four seen.
If stuck: Keep the seed where he survives.
Criteria: B3.3

### S041.21  Voice clank, hit and break   [MAX] [T5]
Goal:   The cue file plays three distinct shield sounds.
Read:   src/audio/guns.ts
Change: src/audio/guns.ts
Do:     1. Synthesise raise clank, ringing hit, breaking crunch. 2. Register hear-cue "shield" in src/web/cues.ts: raise, three hits, break. 3. Render and listen.
Check:  HEAR: npm run hear -- shield; a clank, then three ringing hits, then a longer crunch
Expect: Three kinds heard.
If stuck: Vary hit pitch by seed.

### S041.22  Name the shield in three languages   [STD] [T1]
Goal:   Shield label, hints and refusal reasons exist in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts, src/core2/shield.ts
Change: src/app2/shieldbutton.ts, test/app2/shield-strings.test.ts
Do:     1. Write the test "strings: dhaal label hints and refusals in three languages": Dhaal, raise, lower, only pistol or SMG, broken: all three languages. 2. Add keys to src/core/data/strings.ts. 3. Map each refusal reason to a key exhaustively.
Check:  npm run test:one -- "strings: dhaal label hints and refusals in three languages"
Expect: 1 pass, 0 fail
If stuck: Short enough for a toast.

### S041.23  Test player crosses with the shield   [MAX] [T1]
Goal:   The test player uses the shield to cross open ground and lowers it after.
Read:   src/core2/bot2.ts, src/core2/shield.ts, src/core2/scenarios/street.ts
Change: src/core2/bot2.ts, test/core2/shield.test.ts
Do:     1. Write the test "bot2: raises the shield to cross open ground": street scenario: bot raises, faces the shooters, crosses alive, lowers in cover. 2. Raise when exposed to two or more front shooters with no cover within 5 m. 3. Turn toward the nearest threat; lower behind cover.
Check:  npm run test:one -- "bot2: raises the shield to cross open ground"
Expect: 1 pass, 0 fail
If stuck: Flankers break the plan; roll after lowering.
Criteria: B3.1

### S041.24  Put the shield into the fingerprint   [STD] [T1]
Goal:   The core2 fingerprint sees shield state and durability, and a seeded street run repeats.
Read:   src/core2/fingerprint.ts, src/core2/scenarios/street.ts, src/core2/shield.ts
Change: src/core2/fingerprint.ts, test/core2/shield.test.ts
Do:     1. Write the test "shield: seeded street run replays identically": same seed equal; durability differing: unequal. 2. Include shield state and durability in src/core2/fingerprint.ts. 3. If recorded fingerprints change only by the new field, re-record and say so. 4. Run the street twice with one seed.
Check:  npm run test:one -- "shield: seeded street run replays identically"
Expect: 1 pass, 0 fail
If stuck: No Math.random or Date anywhere.

### S041.25  Phase gate: Dhaal   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S041/spec.md, specs/S041/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S041/tasks.md, docs/v2/SCORE.md, specs/S041/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
