# S006 Goli aur reload: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [x] S006.01 [STD] [T1] Put seven calibres in data
- [x] S006.02 [STD] [T1] Give each weapon only its calibre
- [x] S006.26 [STD] [T1] Initialize independent starting ammunition reserves
- [x] S006.03 [STD] [T1] Carry a counted reserve
- [x] S006.27 [STD] [T1] Define base carry capacity and reserve weight
- [x] S006.04 [STD] [T1] Weigh the carried rounds
- [x] S006.28 [STD] [T1] Initialize independent weapon slots and magazines
- [x] S006.29 [STD] [T1] Verify the loaded default gun in the busy-hands fixture
- [x] S006.05 [STD] [T1] Carry two long guns, sidearm, khukri (repaired)
- [x] S006.06 [STD] [T1] Spend rounds from the magazine
- [x] S006.07 [STD] [T1] Swap by weapon weight
- [x] S006.30 [STD] [T1] Keep optional swap controls in replays
- [x] S006.08 [STD] [T1] Swap weapons with one input
- [x] S006.31 [STD] [T1] Keep movement stamina active during a swap
- [x] S006.09 [STD] [T1] Keep the sidearm the fastest answer
- [x] S006.32 [MAX] [T1] Measure reload stages in whole ticks
- [x] S006.33 [STD] [T1] Keep optional reload controls in replays
- [x] S006.10 [MAX] [T1] Reload in three stages
- [x] S006.34 [STD] [T1] Keep movement stamina active during a reload
- [x] S006.11 [STD] [T1] Cancel a reload cleanly (repaired)
- [x] S006.12 [STD] [T1] Keep one in the chamber
- [x] S006.35 [MAX] [T1] Keep targets visible between single rounds
- [x] S006.13 [MAX] [T1] Load shell by shell
- [x] S006.14 [STD] [T1] Commit a belt past half
- [x] S006.36 [STD] [T1] Initialize difficulty and assisted-fire settings
- [x] S006.15 [STD] [T1] Reload by himself on empty (repaired)
- [x] S006.16 [STD] [T1] Warn at a quarter magazine (repaired)
- [x] S006.17 [MAX] [T1] Draw the sidearm when dry
- [x] S006.37 [STD] [T1] Keep optional drop controls in replays
- [x] S006.18 [STD] [T1] Drop a weapon on the ground (repaired)
- [x] S006.38 [STD] [T1] Preserve the requested pickup item in replays
- [x] S006.19 [STD] [T1] Take a gun with one input (repaired)
- [x] S006.20 [STD] [T1] Keep replays true to ammunition (repaired)
- [x] S006.21 [STD] [T1] Keep the test player supplied
- [x] S006.22 [MAX] [T5] Show ammunition and its warning
- [x] S006.39 [MAX] [T0] Set the ₹15,000 Android baseline
- [x] S006.40 [STD] [T1] Check an hour of phone frame timings
- [ ] S006.23 [STD] [T2] Keep the range check passing
- [ ] S006.24 [STD] [T3] Re-record golden runs on purpose
- [ ] S006.25 [STD] [T2] Phase gate: Goli aur reload

### S006.01  Put seven calibres in data   [STD] [T1]
Goal:   Core2 has exactly seven calibres with weight a round and carry limit from design2/ammo.json.
Read:   design2/ammo.json, src/core2/data/weapons.ts
Change: src/core2/data/index.ts, src/core2/ammo.ts, src/core2/data/weapons.ts, test/core2/ammo.test.ts
Do:     1. Write the test "ammo: seven calibres match the table": 9mm, 5.56, 7.62, 12b, .338, 40mm, 84mm with weights and limits equal to the file. 2. Type the Cal union and CALIBRES in data/index.ts; src/core2/ammo.ts re-exports them. 3. Make the cal field of WEAPONS2 use Cal.
Check:  npm run test:one -- "ammo: seven calibres match the table"
Expect: 1 pass, 0 fail
If stuck: 12b carry is 30 at 1.2 each; 84mm 2 at 20 each.
Criteria: D3.1

### S006.02  Give each weapon only its calibre   [STD] [T1]
Goal:   accepts is true only for a weapon's own calibre, for every gun and calibre.
Read:   src/core2/ammo.ts, src/core2/data/weapons.ts
Change: src/core2/ammo.ts, test/core2/ammo.test.ts
Do:     1. Write the test "ammo: a weapon takes only its calibre": for every gun and every calibre, accepts() is true only for its own. 2. Export accepts(weaponId, cal) and calOf(weaponId). 3. Add one // @ts-expect-error line passing a string that is not a Cal.
Check:  npm run test:one -- "ammo: a weapon takes only its calibre"
Expect: 1 pass, 0 fail
If stuck: Khukri has no calibre and accepts nothing.
Criteria: D3.2

### S006.03  Carry a counted reserve   [STD] [T1]
Goal:   The soldier holds rounds by calibre, never above the carry limit.
Read:   src/core2/ammo.ts, src/core2/types.ts, src/core2/world.ts
Change: src/core2/ammo.ts, src/core2/types.ts, src/core2/world.ts, test/core2/ammo.test.ts
Do:     1. Write the test "ammo: reserve stops at the carry limit": a new world holds 90 of 5.56 and 26 of 9mm; adding 200 to 100 keeps 150 and returns 150 left over. 2. Add soldier.ammo as a record over Cal; createWorld2 starts him with 90 of 5.56 and 26 of 9mm. 3. Export addAmmo(soldier, cal, n) returning the leftover.
Check:  npm run test:one -- "ammo: reserve stops at the carry limit"
Expect: 1 pass, 0 fail
If stuck: All seven keys exist, zero by default.
Criteria: D3.3

### S006.04  Weigh the carried rounds   [STD] [T1]
Goal:   Reserve ammunition weight raises soldier.load as a share of capacity 75.
Read:   src/core2/ammo.ts, src/core2/stamina.ts, design2/gear.json
Change: src/core2/ammo.ts, src/core2/step.ts, test/core2/ammo.test.ts, test/core2/stamina.test.ts
Do:     1. Write the test "ammo: rounds weigh on the load": reserve only 100 of 5.56 is load 0.67 after a step; 130 is 0.87 and a sprint costs 15. 2. Export ammoWeight(soldier) and set soldier.load each tick to weight / 75. 3. Count reserve rounds only, as phase 8 does; magazines and guns do not weigh. 4. In test/core2/stamina.test.ts the "heavy weapon and overload" test now sets 5.56 reserve, others zero, not load: 122 rounds give 0.81, 120 give 0.8.
Check:  npm run test:one -- "ammo: rounds weigh on the load"
Expect: 1 pass, 0 fail
If stuck: Set the other calibres to zero in the test.
Criteria: D3.3

### S006.05  Carry two long guns, sidearm, khukri   [STD] [T1]
Goal:   The soldier has two long slots, one sidearm and the khukri, and refuses the wrong kind.
Read:   design2/player.json, src/core2/data/weapons.ts, src/core2/types.ts, src/core2/world.ts
Change: src/core2/slots.ts, src/core2/data/index.ts, test/core2/slots.test.ts
Do:     1. Write the test "slots: two long, one sidearm, one khukri": starts with INSAS in hand, pistol sidearm; third long gun refused; pistol only in sidearm; khukri selectable; MMG sets heavy. 2. soldier.gun stays the gun in hand. Add soldier.hand (long0, long1, side, khukri) and soldier.stowed for the other slots. 3. Guns gain mag; createWorld2 starts with INSAS in hand and a pistol in the sidearm slot. 4. Export putGun(soldier, gun) and set soldier.heavy when any carried gun weighs 34 or more.
Check:  npm run test:one -- "slots: two long, one sidearm, one khukri"
Expect: 1 pass, 0 fail
If stuck: Sidearm is pistol only. The held slot is empty in stowed, so a gun exists once.
Criteria: D1.3

### S006.06  Spend rounds from the magazine   [STD] [T1]
Goal:   Each shot takes one round from the magazine, and an empty gun emits one dry event.
Read:   src/core2/fire.ts, src/core2/slots.ts
Change: src/core2/fire.ts, src/core2/types.ts, test/core2/reload.test.ts
Do:     1. Write the test "reload: firing empties the magazine": INSAS with empty reserve fires 20 rounds, then none, with one dry event. 2. Fire takes a round per shot and stops at 0. 3. Emit {type:"dry", weapon} once when it runs out.
Check:  npm run test:one -- "reload: firing empties the magazine"
Expect: 1 pass, 0 fail
If stuck: Starting guns have a full magazine.

### S006.07  Swap by weapon weight   [STD] [T1]
Goal:   Swapping takes 0.4 s for the lightest and 0.9 s for the heaviest weapon.
Read:   src/core2/slots.ts, design2/player.json, src/core2/data/weapons.ts
Change: src/core2/slots.ts, test/core2/slots.test.ts
Do:     1. Write the test "slots: swap time follows weight": weight 8 gives 0.4 s, 60 gives 0.9 s, khukri 0.4, MMG about 0.85. 2. swapSeconds(w) = 0.4 + clamp((weight - 8) / 52, 0, 1) x 0.5. 3. Use the weight of the weapon being drawn.
Check:  npm run test:one -- "slots: swap time follows weight"
Expect: 1 pass, 0 fail
If stuck: Convert to ticks by rounding up.
Criteria: D9.1

### S006.08  Swap weapons with one input   [STD] [T1]
Goal:   An Input2 swap changes the hand after the swap time, with no firing meanwhile.
Read:   src/core2/slots.ts, src/core2/step.ts, src/core2/move.ts
Change: src/core2/slots.ts, src/core2/types.ts, src/core2/step.ts, test/core2/slots.test.ts
Do:     1. Write the test "slots: swapping blocks fire until done": swap to the sidearm: 12 ticks without a shot, then pistol shots. 2. Add Input2.swap (slot or null) and soldier.action swap {to, ticksLeft}. 3. canFire is already false while soldier.action is not "none". A swap to an empty slot is ignored. 4. At the end move soldier.gun into stowed, the chosen gun into his hand, and reset aim settle.
Check:  npm run test:one -- "slots: swapping blocks fire until done"
Expect: 1 pass, 0 fail
If stuck: Settle of the new weapon runs after the swap, not during it.
Criteria: D9.1

### S006.09  Keep the sidearm the fastest answer   [STD] [T1]
Goal:   Drawing the sidearm is shorter than one reload step of every long gun.
Read:   src/core2/slots.ts, src/core2/data/weapons.ts
Change: src/core2/slots.ts, test/core2/slots.test.ts
Do:     1. Write the test "slots: sidearm draw beats every long reload": for all long guns swapSeconds(pistol) 0.4 is less than the reload time. 2. Loop over WEAPONS2 long guns, including launchers. 3. Fix swapSeconds only if the test fails; never edit reload numbers.
Check:  npm run test:one -- "slots: sidearm draw beats every long reload"
Expect: 1 pass, 0 fail
If stuck: The shortest reload is the shotgun shell at 0.55 s.
Criteria: D9.2

### S006.10  Reload in three stages   [MAX] [T1]
Goal:   Reload takes the weapon time through start, mid and end, then fills the magazine from reserve.
Read:   src/core2/fire.ts, src/core2/ammo.ts, src/core2/types.ts
Change: src/core2/reload.ts, src/core2/types.ts, src/core2/step.ts, test/core2/reload.test.ts
Do:     1. Write the test "reload: stages and time": INSAS reload 2.4 s is 72 ticks: events reload_start, reload_mid, reload_done; mag full only at done. 2. src/core2/reload.ts: Input2.reload starts soldier.action reload {stage, ticksLeft}; call it from the fire entry of SYSTEMS, adding no new system. 3. start to 30%, mid to 80%, then end. Take only what reserve and capacity allow. 4. Refuse with a full mag, empty reserve or busy action.
Check:  npm run test:one -- "reload: stages and time"
Expect: 1 pass, 0 fail
If stuck: Events are for sound and HUD later. Replay support comes later in this phase.
Criteria: D5.1

### S006.11  Cancel a reload cleanly   [STD] [T1]
Goal:   A roll or swap cancels reload and leaves magazine and reserve unchanged.
Read:   src/core2/reload.ts, src/core2/slots.ts
Change: src/core2/reload.ts, src/core2/slots.ts, src/core2/step.ts, test/core2/reload.test.ts
Do:     1. Write the test "reload: roll or swap cancels unchanged": at each stage a swap gives reload_cancel and equal counts; setting action roll, then 90 ticks, also moves no rounds. 2. Export cancelReload(world): boolean with a reload_cancel event; a swap goes ahead only when it returns true. 3. A roll replaces soldier.action, so nothing is moved. Comment that phase 9 roll calls cancelReload first.
Check:  npm run test:one -- "reload: roll or swap cancels unchanged"
Expect: 1 pass, 0 fail
If stuck: Rounds move only at the done moment, so cancel moves nothing.
Criteria: D5.1

### S006.12  Keep one in the chamber   [STD] [T1]
Goal:   Reloading a closed-bolt magazine gun with a round left ends with capacity plus one.
Read:   src/core2/reload.ts, src/core2/data/weapons.ts
Change: src/core2/reload.ts, src/core2/data/weapons.ts, test/core2/reload.test.ts
Do:     1. Write the test "reload: one stays in the chamber": INSAS with 1 round reloads to 21, from 0 to 20; MMG from 1 ends at 100. 2. Add chamber true for pistol, smg, insas, ak, carbine, dmr. 3. Fill to mag + 1 only when mag was above 0.
Check:  npm run test:one -- "reload: one stays in the chamber"
Expect: 1 pass, 0 fail
If stuck: The extra round comes from reserve too.
Criteria: D5.2

### S006.13  Load shell by shell   [MAX] [T1]
Goal:   Shotgun and sniper load one round at a time and can fire between rounds.
Read:   src/core2/reload.ts, src/core2/fire.ts
Change: src/core2/reload.ts, src/core2/fire.ts, src/core2/data/weapons.ts, test/core2/reload.test.ts
Do:     1. Write the test "reload: single rounds allow firing mid-reload": shotgun from 0: one round each 0.55 s; a ready target mid-reload gets a shot and reload stops. 2. Flag perRound on shotgun and sniper; reload time is per round (0.55, 0.9). 3. With mag above 0 and fire conditions met, cancel the reload and fire. 4. Otherwise continue until full or reserve is empty.
Check:  npm run test:one -- "reload: single rounds allow firing mid-reload"
Expect: 1 pass, 0 fail
If stuck: No chamber bonus for these two.
Criteria: D5.3

### S006.14  Commit a belt past half   [STD] [T1]
Goal:   The belt gun reload takes 6 s and ignores cancels after 3 s.
Read:   src/core2/reload.ts
Change: src/core2/reload.ts, src/core2/data/weapons.ts, test/core2/reload.test.ts
Do:     1. Write the test "reload: belt cannot be cancelled after half": cancel at 2.9 s works; at 3.1 s it continues to 100 rounds. 2. Add belt true for lmg. 3. cancelReload returns false for a belt past half, so the swap is refused.
Check:  npm run test:one -- "reload: belt cannot be cancelled after half"
Expect: 1 pass, 0 fail
If stuck: A refused swap must not queue itself.

### S006.15  Reload by himself on empty   [STD] [T1]
Goal:   With autoReload on, an empty gun reloads at once; off, it waits for the button.
Read:   src/core2/reload.ts, src/core2/types.ts, src/core2/world.ts
Change: src/core2/step.ts, test/core2/reload.test.ts
Do:     1. Write the test "reload: auto reload follows the setting": on: reload starts the tick after dry; off: nothing until Input2.reload. 2. Add world.settings {autoReload, autoSidearm} and world.difficulty (default jawan). 3. autoReload default true for rangroot and jawan, false for commando and sherdil. 4. createWorld2 takes optional {difficulty, settings}; the test builds rangroot and commando worlds.
Check:  npm run test:one -- "reload: auto reload follows the setting"
Expect: 1 pass, 0 fail
If stuck: Keep createWorld2(scenario, seed) working without options.
Criteria: D5.4

### S006.16  Warn at a quarter magazine   [STD] [T1]
Goal:   Crossing 25 percent of the magazine emits one low_mag event per magazine.
Read:   src/core2/fire.ts, src/core2/types.ts
Change: src/core2/fire.ts, src/core2/types.ts, src/core2/data/index.ts, test/core2/reload.test.ts
Do:     1. Write the test "reload: low magazine warns once": INSAS warns when 5 rounds remain, once; again after a reload. 2. Emit {type:"low_mag", weapon, left} when mag first drops to floor(capacity / 4) or less. 3. Capacity 1 weapons never warn.
Check:  npm run test:one -- "reload: low magazine warns once"
Expect: 1 pass, 0 fail
If stuck: Shotgun capacity 5 warns at 1.
Criteria: D5.4

### S006.17  Draw the sidearm when dry   [MAX] [T1]
Goal:   With autoSidearm on, a dry long gun with a target gives way to a loaded sidearm.
Read:   src/core2/reload.ts, src/core2/slots.ts
Change: src/core2/slots.ts, src/core2/step.ts, test/core2/slots.test.ts
Do:     1. Write the test "slots: dry gun draws the sidearm only by rule": draws with a visible target; not with the setting off, with no target, or with an empty sidearm. 2. On dry: if autoSidearm, a target exists and the sidearm has rounds, start the swap. 3. It beats auto reload. 4. Never swap back by itself.
Check:  npm run test:one -- "slots: dry gun draws the sidearm only by rule"
Expect: 1 pass, 0 fail
If stuck: One assert per branch; four branches.

### S006.18  Drop a weapon on the ground   [STD] [T1]
Goal:   One input drops the held gun as an item that keeps its rounds.
Read:   src/core2/slots.ts, src/core2/world.ts, src/core2/types.ts
Change: src/core2/slots.ts, src/core2/world.ts, src/core2/step.ts, test/core2/slots.test.ts
Do:     1. Write the test "slots: a dropped gun keeps its rounds": drop INSAS with 7 rounds: ground item with mag 7, pistol next in hand; the khukri cannot be dropped. 2. Add Input2.drop (boolean); create the item with addItem at the soldier, with the gun state attached. 3. The khukri cannot be dropped; dropping leaves the khukri or next gun in hand.
Check:  npm run test:one -- "slots: a dropped gun keeps its rounds"
Expect: 1 pass, 0 fail
If stuck: Cancel any reload first.
Criteria: D9.3

### S006.19  Take a gun with one input   [STD] [T1]
Goal:   One input picks up a gun within 2 metres, swapping with the held one if full.
Read:   src/core2/slots.ts, src/core2/step.ts
Change: src/core2/slots.ts, src/core2/step.ts, src/core2/world.ts, test/core2/slots.test.ts
Do:     1. Write the test "slots: take a gun mid-fight": both long slots full: take swaps the held gun for the ground one in one tick, rounds kept; 3 m away nothing happens. 2. Add Input2.take (item id or null); range 2 m. 3. A free matching slot takes it; else the held or first matching gun drops in its place. 4. Nothing pauses and no menu state exists.
Check:  npm run test:one -- "slots: take a gun mid-fight"
Expect: 1 pass, 0 fail
If stuck: Phase 8 extends take to other items; keep it a union-friendly function.
Criteria: D9.3

### S006.20  Keep replays true to ammunition   [STD] [T1]
Goal:   Fingerprint and replay cover slots, magazines, reserve and the new inputs.
Read:   src/core2/fingerprint.ts, src/core2/replay.ts, src/core2/types.ts
Change: src/core2/fingerprint.ts, src/core2/replay.ts, src/core2/world.ts, test/core2/replay.test.ts
Do:     1. Write the test "replay: swaps and reloads replay the same": a log with reload, swap, drop and take matches; one round less changes the fingerprint. 2. Hash slots, ammo and action. 3. Compare reload, swap, drop, take and mode in the input log.
Check:  npm run test:one -- "replay: swaps and reloads replay the same"
Expect: 1 pass, 0 fail
If stuck: Item ids must match between runs for take to replay.

### S006.21  Keep the test player supplied   [STD] [T1]
Goal:   With auto reload off, the fight bot reloads and keeps firing past its first magazine.
Read:   src/core2/bot2.ts, src/core2/reload.ts
Change: src/core2/bot2.ts, test/core2/bot.test.ts
Do:     1. Write the test "bot: keeps firing past one magazine": autoReload off, mag 3: it emits reload_done and clears all range foes. 2. Press reload when the mag is empty and reserve remains. 3. Swap to the sidearm when both are empty on the long gun.
Check:  npm run test:one -- "bot: keeps firing past one magazine"
Expect: 1 pass, 0 fail
If stuck: Work with autoReload off.

### S006.22  Show ammunition and its warning   [MAX] [T5]
Goal:   The debug picture shows rounds, reserve and a warning at a quarter magazine.
Read:   src/render/debug2.ts, src/web/scenes.ts, src/core/data/strings.ts
Change: src/render/debug2.ts, src/web/scenes.ts, src/core/data/strings.ts
Do:     1. Add strings hud2.lowAmmo ("Goli kam", "गोली कम", "Low ammo") and hud2.reload in three languages. 2. debug2 draws weapon name, mag / reserve, and the warning when mag is at or below a quarter. 3. Register see-scene "lowammo" in src/web/scenes.ts: range with INSAS mag 4.
Check:  SEE: npm run see -- lowammo --tick 1; in the lower third the text INSAS, the count 4 / 90, and the words "Goli kam" in red
Expect: picture meets every criterion
If stuck: The real HUD comes in phase 19; keep this small.
Criteria: D5.4

### S006.23  Keep the range check passing   [STD] [T2]
Goal:   range2 --check still passes for all nine guns now that guns have magazines.
Read:   tools/range2.ts, src/core2/reload.ts
Change: tools/range2.ts, test/core2/range2.test.ts
Do:     1. Write the test "range2: trials never run dry": an lmg and a pistol trial at long range end in a kill, not a timeout. 2. Inside the tool give the gun 10000 rounds before each trial and turn autoReload off. 3. Run node tools/range2.ts all --check.
Check:  node tools/range2.ts all --check
Expect: 27 rows, 9 weapons, all OK, exit 0
If stuck: Reload time is not part of the expected numbers; the tool never reloads.

### S006.24  Re-record golden runs on purpose   [STD] [T3]
Goal:   test/golden2.json holds the new core2 fingerprints after ammunition and slots, and golden2 passes.
Read:   test/golden2.test.ts, test/golden2.json
Change: test/golden2.json
Do:     1. Run npm run golden2 first and note which runs moved; each must be explained by this phase. 2. Run it once with UPDATE_GOLDEN=1 to rewrite test/golden2.json. 3. Run npm run golden2 again without the variable, twice.
Check:  npm run golden2
Expect: pass 2, fail 0
If stuck: If a run moves for an unexplained reason, stop and report it instead of recording.

### S006.25  Phase gate: Goli aur reload   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S006/spec.md, specs/S006/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S006/tasks.md, docs/v2/SCORE.md, specs/S006/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.

### S006.26  Initialize independent starting ammunition reserves   [STD] [T1]
Supplement before S006.03. No separate scorecard credit.
Goal:   Every new world has a fresh reserve with all seven calibre keys and the specified starting counts.
Read:   src/core2/data/index.ts, src/core2/types.ts, src/core2/world.ts, test/core2/world.test.ts
Change: src/core2/data/index.ts, src/core2/world.ts, test/core2/world.test.ts
Do:     1. Extend the exact soldier expectation and test reserve independence on world creation. 2. Store 90 of 5.56, 26 of 9mm and zero for each other calibre in shared data. 3. Give each new soldier a copy and add the optional complete reserve slot through the types register.
Check:  npm run test:one -- "world: createWorld2 places the scenario"
Expect: 1 pass, 0 fail
If stuck: Keep the exact comparison and all earlier world assertions.

### S006.27  Define base carry capacity and reserve weight   [STD] [T1]
Supplement before S006.04. No separate scorecard credit.
Goal:   Reserve weight is available through a pure helper, and starting carry capacity matches the gear design.
Read:   design2/gear.json, src/core2/data/index.ts, src/core2/ammo.ts
Change: src/core2/data/index.ts, src/core2/ammo.ts, test/core2/ammo.test.ts
Do:     1. Test the 75 capacity against the no-pack design value. 2. Test reserve weight for all seven calibres, missing and mixed stock, and ignore loaded rounds and weapon weight. 3. Keep the calculation stable at the table's precision without mutating inventory. Step integration belongs to S006.04.
Check:  npm run test:one -- "ammo: base capacity and reserve weight follow the design"
Expect: 1 pass, 0 fail

### S006.28  Initialize independent weapon slots and magazines   [STD] [T1]
Supplement before S006.05. No separate scorecard credit.
Goal:   A new world owns its four-slot state and its loaded firearms.
Read:   src/core2/types.ts, src/core2/world.ts, src/core2/data/weapons.ts, test/core2/world.test.ts
Change: src/core2/slots.ts, src/core2/types.ts, src/core2/world.ts, test/core2/world.test.ts
Do:     1. Extend the exact world fixture to verify slot positions, authored magazines, and independence across worlds. 2. Initialize an INSAS in long0 and a stowed pistol in side. Keep the held slot empty in stowed. 3. Represent the permanent khukri slot without a firearm or fire mode. Keep bare test and diagnostic soldiers compatible. Slot manipulation belongs to S006.05.
Check:  npm run test:one -- "world: createWorld2 places the scenario"
Expect: 1 pass, 0 fail

### S006.29  Verify the loaded default gun in the busy-hands fixture   [STD] [T1]
Supplement before S006.05. No separate scorecard credit.
Goal:   The busy-hands fixture verifies the exact initial gun including its loaded magazine.
Read:   test/core2/fire.test.ts, src/core2/slots.ts
Change: test/core2/fire.test.ts
Do:     Run the existing busy-hands test first. Include the authored INSAS magazine in its exact default gun comparison, and verify mutation of one world's gun leaves the other world's gun unchanged. Keep unarmed, ready and busy-hands assertions intact.
Check:  npm run test:one -- "fire: busy hands cannot fire"
Expect: 1 pass, 0 fail

### S006.30  Keep optional swap controls in replays   [STD] [T1]
Supplement before S006.08. No separate scorecard credit.
Goal:   A replay records and reapplies swap-only input changes while preserving sparse neutral and mode snapshots.
Read:   src/core2/types.ts, src/core2/replay.ts, test/core2/replay.test.ts
Change: src/core2/types.ts, src/core2/replay.ts, test/core2/replay.test.ts
Do:     1. Test changed swap requests, held controls and release through recording and JSON playback alongside mode. 2. Add optional Input2.swap as slot or null, normalize null and omission as neutral, and keep compile-time coverage of input fields. Live swapping belongs to S006.08.
Check:  npm run test:one -- "replay: swap changes keep sparse snapshots"
Expect: 1 pass, 0 fail

### S006.31  Keep movement stamina active during a swap   [STD] [T1]
Supplement after S006.08. No separate scorecard credit.
Goal:   Swapping blocks fire while sprint drain and ordinary movement recovery continue.
Read:   src/core2/stamina.ts, src/core2/slots.ts, src/core2/step.ts
Change: src/core2/stamina.ts, test/core2/stamina.test.ts
Do:     1. Verify live sprint drain and ordinary refill during the held swap action. 2. Apply the same gait-based stamina rules during a swap, preserving existing roll and climb behavior.
Check:  npm run test:one -- "stamina: swapping keeps movement costs"
Expect: 1 pass, 0 fail

### S006.32  Measure reload stages in whole ticks   [MAX] [T1]
Supplement before S006.10. No separate scorecard credit.
Goal:   Each reload uses the weapon duration and shared stage fractions without adding ticks at the transitions.
Read:   src/core2/data/index.ts, src/core2/data/weapons.ts, test/core2/reload.test.ts
Change: src/core2/data/index.ts, src/core2/reload.ts, test/core2/reload.test.ts
Do:     1. Test INSAS stage boundaries at 22 and 58 elapsed ticks out of 72, exact boundaries, fractional ticks and no reload time. 2. Put the 30% and 80% fractions in typed data. Derive duration in ticks and the current stage from cumulative elapsed ticks. Live controls and transfers belong to S006.10.
Check:  npm run test:one -- "reload: weapon duration and stage boundaries"
Expect: 1 pass, 0 fail

### S006.33  Keep optional reload controls in replays   [STD] [T1]
Supplement before S006.10. No separate scorecard credit.
Goal:   Reload-only input changes replay accurately, including a held press and its release.
Read:   src/core2/types.ts, src/core2/replay.ts, test/core2/replay.test.ts
Change: src/core2/types.ts, src/core2/replay.ts, test/core2/replay.test.ts
Do:     1. Test recording a reload press, hold and release through a JSON round trip. 2. Add optional boolean Input2.reload; treat false and omission as neutral while preserving earlier sparse controls and compile-time input field coverage. Live reload behavior belongs to S006.10.
Check:  npm run test:one -- "replay: reload presses and releases keep sparse snapshots"
Expect: 1 pass, 0 fail

### S006.34  Keep movement stamina active during a reload   [STD] [T1]
Supplement after S006.10. No separate scorecard credit.
Goal:   Movement costs and recovery during a reload match the same gait with free hands.
Read:   src/core2/stamina.ts, src/core2/reload.ts, src/core2/step.ts
Change: src/core2/stamina.ts, test/core2/stamina.test.ts
Do:     1. Compare live stamina with and without an active reload, checking ordinary refill and the first tick of sprint drain even if a later fire step cancels the reload. 2. Apply gait-based stamina during reload, preserving swap, roll and climb behavior.
Check:  npm run test:one -- "stamina: reloading keeps movement costs"
Expect: 1 pass, 0 fail

### S006.35  Keep targets visible between single rounds   [MAX] [T1]
Supplement before S006.13. No separate scorecard credit.
Goal:   Automatic aim can acquire a visible target while loading one round at a time.
Read:   src/core2/aim.ts, src/core2/data/weapons.ts, src/core2/fire.ts, src/core2/reload.ts
Change: src/core2/aim.ts, src/core2/data/weapons.ts, test/core2/reload.test.ts
Do:     1. Test live untapped acquisition during an empty shotgun or sniper reload. Keep empty guns, swaps and magazine reloads from firing. 2. Flag just the shotgun and sniper for per-round loading outside the raw weapon table. 3. Allow those reloads to aim while keeping other busy actions blocked. Transfers and firing interruptions belong to S006.13.
Check:  npm run test:one -- "reload: automatic aim during single round loading"
Expect: 1 pass, 0 fail

### S006.36  Initialize difficulty and assisted-fire settings   [STD] [T1]
Supplement before S006.15. No separate scorecard credit.
Goal:   Every world has typed difficulty and a fresh settings record.
Read:   src/core2/types.ts, src/core2/world.ts, test/core2/types.test.ts, test/core2/reload.test.ts
Change: src/core2/types.ts, src/core2/world.ts, test/core2/types.test.ts, test/core2/reload.test.ts
Do:     1. Verify the default Jawan world, all four difficulty defaults, partial overrides and input/world copy independence. 2. Add required world difficulty and settings, preserving two-argument creation and accepting optional third-argument overrides. Auto sidearm defaults to off. 3. Update the existing typed world fixture. Reload behavior belongs to S006.15.
Check:  npm run test:one -- "reload: world settings follow difficulty"
Expect: 1 pass, 0 fail

### S006.37  Keep optional drop controls in replays   [STD] [T1]
Supplement before S006.18. No separate scorecard credit.
Goal:   Replays preserve a drop press, hold and release without adding a neutral drop field to existing logs.
Read:   src/core2/types.ts, src/core2/replay.ts, test/core2/replay.test.ts
Change: src/core2/types.ts, src/core2/replay.ts, test/core2/replay.test.ts
Do:     1. Test drop-only changes alongside mode, swap and reload through a sparse JSON round trip. 2. Add optional boolean Input2.drop with false treated as omission, preserving compile-time input coverage. Live drop should react only to a new press in S006.18.
Check:  npm run test:one -- "replay: drop presses and releases keep sparse snapshots"
Expect: 1 pass, 0 fail

### S006.38  Preserve the requested pickup item in replays   [STD] [T1]
Supplement before S006.19. No separate scorecard credit.
Goal:   Replay keeps the explicitly requested item ID and a sparse neutral release.
Read:   src/core2/types.ts, src/core2/data/index.ts, src/core2/replay.ts, test/core2/replay.test.ts
Change: src/core2/types.ts, src/core2/data/index.ts, src/core2/replay.ts, test/core2/replay.test.ts
Do:     1. Test recording and replaying a requested item even when another item is nearer, with unchanged held requests, a new ID and a neutral release. 2. Add optional Input2.take as item ID or null, preserving typed coverage and sparse replay. 3. Store the specified 2 m pickup distance in typed data. Live pickup belongs to S006.19.
Check:  npm run test:one -- "replay: take keeps the requested item id"
Expect: 1 pass, 0 fail

### S006.39  Set the ₹15,000 Android baseline   [MAX] [T0]
Owner supplement before S006.23. No separate scorecard credit.
Goal:   Scope the game to sustained, engaging 3D play on an affordable Android phone.
Read:   AGENTS.md, docs/v2/CHECKS.md
Change: AGENTS.md, docs/v2/PHONE.md, docs/v2/CHECKS.md
Do:     1. Define the device, evidence, test stages and scope tradeoffs. 2. Link the requirements from the builder and check instructions. Leave actual phone and player tests pending.
Check:  LOOK: Follow both links to PHONE.md. Verify the exact-variant price ceiling, both physical milestones, hour-long frame and control evidence, heat and memory checks, restart and resume, separate engagement review, scope cuts and pending status. Confirm that a simulated run cannot pass.
Expect: Every requirement is present. This check verifies the written contract only.

### S006.40  Check an hour of phone frame timings   [STD] [T1]
Supplement before S006.23. No separate scorecard credit.
Goal:   Screen an hour of newly presented game frames for below-target minutes and stalls.
Read:   docs/v2/PHONE.md
Change: tools/phone-frames.ts, test/app2/phone-frames.test.ts, docs/v2/PHONE.md
Do:     1. Test steady, throttled, stalled and invalid traces, including capture boundaries. 2. Add an offline CLI that reports minute counts, early and late FPS, gap percentiles and stalls. 3. Document trace provenance, uninterrupted capture, and timing-only verdicts.
Check:  npm run test:one -- "phone frames: screens an hour of presentation timing"
Expect: 1 pass, 0 fail. Synthetic traces verify checker behavior only.
