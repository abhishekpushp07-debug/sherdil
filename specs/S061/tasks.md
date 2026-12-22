# S061 Jaal aur khatre: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S061.01 [MAX] [T1] Add mines, tripwires and alarm cans
- [ ] S061.02 [STD] [T1] Run traps inside the world step
- [ ] S061.03 [MAX] [T1] Spot traps by distance and stance
- [ ] S061.04 [MAX] [T1] Disarm a seen mine and keep it
- [ ] S061.05 [STD] [T1] Lay your own mines
- [ ] S061.06 [MAX] [T1] Foes avoid theirs, step on yours
- [ ] S061.07 [MAX] [T1] Fuel drums and shell crates chain
- [ ] S061.08 [MAX] [T1] Thin ice cracks and drops
- [ ] S061.09 [MAX] [T1] Avalanche lanes roar, then strike
- [ ] S061.10 [MAX] [T1] Mounted machine-gun, 90 degree arc
- [ ] S061.11 [STD] [T1] Gun overheats after six seconds
- [ ] S061.12 [MAX] [T1] Gunner is exposed from behind
- [ ] S061.13 [MAX] [T1] Foes man guns and avoid hazards
- [ ] S061.14 [MAX] [T4] Trap yard arena prints every number
- [ ] S061.15 [MAX] [T5] Draw mines, wires and cans
- [ ] S061.16 [MAX] [T5] Draw drums, ice, lane and gun
- [ ] S061.17 [MAX] [T5] Watch chain, ice and avalanche
- [ ] S061.18 [MAX] [T5] Sounds for traps and hazards
- [ ] S061.19 [STD] [T1] Disarm, mount and lay buttons
- [ ] S061.20 [STD] [T1] Heat bar, warnings and three languages
- [ ] S061.21 [MAX] [T1] Bot handles traps and drums
- [ ] S061.22 [MAX] [T1] Lure foes onto your mine
- [ ] S061.23 [STD] [T1] Izzat rules hold for hazards
- [ ] S061.24 [STD] [T4] Keep traps cheap to step
- [ ] S061.25 [STD] [T2] Phase gate: Jaal aur khatre

### S061.01  Add mines, tripwires and alarm cans   [MAX] [T1]
Goal:   A scenario places mines, tripwires and alarm cans; a mine does 120 damage within 3 m, a can makes 30 m noise.
Read:   src/core2/types.ts, src/core2/blast.ts, src/core2/scenario.ts
Change: src/core2/traps.ts, src/core2/data/traps.ts, src/core2/scenario.ts, test/core2/traps.test.ts
Do:     1. Write the test "traps: mine hurts, can rings, wire fires once": call the trigger functions: mine 120 at centre, 0 at 3 m; can noise 30 m. 2. Type every hazard number in src/core2/data/traps.ts: mine 120, 3 m; can 30 m; drum 150, 5 m; ice 30, 4 s; avalanche 3 s, 150; gun 90 degrees, 6 s, 3 s. 3. In src/core2/traps.ts add Trap union mine, tripwire (charge or alarm), can, with owner, armed, seen; reuse the cutter's Tripwire data.
Check:  npm run test:one -- "traps: mine hurts"
Expect: 1 pass, 0 fail
If stuck: Charge wire bursts like a mine where crossed; alarm wire only makes noise. The next pocket runs traps in step.
Criteria: B8.1

### S061.02  Run traps inside the world step   [STD] [T1]
Goal:   Each step, any living actor crossing an armed trap triggers it exactly once and an event names trap and actor.
Read:   src/core2/step.ts, src/core2/traps.ts, docs/v2/ORDER.md
Change: src/core2/step.ts, src/core2/traps.ts, docs/v2/ORDER.md, test/core2/traps.test.ts
Do:     1. Write the test "traps: order is move, then trigger, then damage": sprinting across a wire in one tick still triggers; second crossing does nothing. 2. Add the trap system after movement in step.ts and note it in ORDER.md. 3. Test the swept segment from old to new position.
Check:  npm run test:one -- "traps: order is move"
Expect: 1 pass, 0 fail
If stuck: Sprint is 6 m a second, 0.2 m a tick; still use segment tests.
Criteria: B8.1

### S061.03  Spot traps by distance and stance   [MAX] [T1]
Goal:   A trap becomes seen within 4 m when crouch-walking, 1.5 m otherwise, and 6 m with trap sense.
Read:   src/core2/traps.ts, src/core2/los.ts, src/core2/move.ts
Change: src/core2/traps.ts, src/core2/types.ts, test/core2/traps.test.ts
Do:     1. Write the test "traps: seen at 4 m crouched, 1.5 m standing, 6 with skill": also prone counts as crouch-walking; behind a wall stays unseen. 2. Add trapSense boolean to the soldier, default false, for a later skill. 3. Once seen, a trap stays seen; emit trapSeen.
Check:  npm run test:one -- "traps: seen at 4 m"
Expect: 1 pass, 0 fail
If stuck: A crouched soldier standing still counts as crouched; running counts as otherwise.
Criteria: B8.2

### S061.04  Disarm a seen mine and keep it   [MAX] [T1]
Goal:   Holding disarm for 2 s within 1.2 m of a seen mine removes it and puts one mine in the pack.
Read:   design2/items.json, src/core2/data/items.ts, src/core2/traps.ts, src/core2/inventory.ts
Change: src/core2/traps.ts, src/core2/data/items.ts, test/core2/traps.test.ts
Do:     1. Write the test "traps: disarming takes 60 ticks and keeps the mine": unseen mine cannot; release at 59 resets; pack gains mine. 2. Assert the mine row in src/core2/data/items.ts matches design2/items.json (gear, weight 6, achha, stack 4); add it if missing. Add input disarm {trap}. 3. Handle the input inside the trap system already called from step. A hit cancels; a full pack leaves it on the ground. 4. Export canDisarm(world), used by the input itself; assert false for an unseen mine or from 1.3 m.
Check:  npm run test:one -- "traps: disarming takes"
Expect: 1 pass, 0 fail
If stuck: Stepping within 0.5 m still triggers; disarm reach 1.2 m is outside it.
Criteria: B8.3

### S061.05  Lay your own mines   [STD] [T1]
Goal:   A carried mine is laid at the soldier's feet in 2 s and arms after he moves 1 m away.
Read:   src/core2/placed.ts, src/core2/traps.ts, src/core2/data/items.ts
Change: src/core2/traps.ts, src/core2/placed.ts, src/core2/step.ts, test/core2/traps.test.ts
Do:     1. Write the test "traps: a laid mine arms after leaving": 60 ticks to lay; no self trigger while standing; a foe triggers it later. 2. Add placing through the same input family as claymores in src/core2/placed.ts. 3. Owner side ours; it is seen by the soldier.
Check:  npm run test:one -- "traps: a laid mine"
Expect: 1 pass, 0 fail
If stuck: He can still be hurt if he walks back onto it.
Criteria: B8.1

### S061.06  Foes avoid theirs, step on yours   [MAX] [T1]
Goal:   Foe paths keep 1 m from their own side's traps, while the soldier's mines on a path are walked onto.
Read:   src/core2/ai/nav.ts, src/core2/traps.ts
Change: src/core2/ai/nav.ts, src/core2/traps.ts, test/core2/traps.test.ts
Do:     1. Write the test "traps: foe walks round his mine, into ours": corridor with both; 20 seeds. 2. Mark cells within 1 m of traps owned by theirs as blocked for foe paths. 3. Traps owned by ours are invisible to path finding.
Check:  npm run test:one -- "traps: foe walks round"
Expect: 1 pass, 0 fail
If stuck: If blocking closes the only path, allow it at high cost and let him step over safely.
Criteria: B8.4

### S061.07  Fuel drums and shell crates chain   [MAX] [T1]
Goal:   A shot or blasted drum or shell crate explodes and sets off every other within 5 m.
Read:   design2/cover.json, src/core2/blast.ts, src/core2/fire.ts, src/core2/data/traps.ts
Change: src/core2/hazards.ts, src/core2/blast.ts, src/core2/fire.ts, test/core2/hazards.test.ts
Do:     1. Write the test "hazards: four drums chain, a fifth at 8 m survives": first set off by one shot, again by a grenade; spacing 4 m, blasts 5 ticks apart. 2. In src/core2/hazards.ts add Explosive {drum or shells, at, health 1}; rounds in fire.ts and bursts in blast.ts both damage it. 3. Queue chained bursts with a 5 tick delay; each explodes once.
Check:  npm run test:one -- "hazards: four drums chain"
Expect: 1 pass, 0 fail
If stuck: H is new here: create the file. Drums block movement like low cover until they burst.
Criteria: E6.3

### S061.08  Thin ice cracks and drops   [MAX] [T1]
Goal:   Running or blasts on a thin ice patch crack it, and whoever stands there takes 30 damage and needs 4 s to climb out.
Read:   src/core2/zones.ts, src/core2/hazards.ts, src/core2/move.ts, src/core2/data/traps.ts
Change: src/core2/hazards.ts, src/core2/step.ts, src/core2/move.ts, test/core2/hazards.test.ts
Do:     1. Write the test "hazards: running breaks ice, walking does not": blast within 4 m too; 30 damage; 120 ticks no move or shot, then edge; open patch blocks walking. 2. Add thinice patch with state whole, cracking (0.5 s), open. 3. move.ts treats an open patch as blocked; step.ts drops move and fire inputs in water. Register iceCrack and fellIn in types.ts. Foes fall too.
Check:  npm run test:one -- "hazards: running breaks ice"
Expect: 1 pass, 0 fail
If stuck: Run is 4.2 m/s; anything above walk 2.2 m/s cracks. Open patches block walking afterwards.

### S061.09  Avalanche lanes roar, then strike   [MAX] [T1]
Goal:   A blast above a lane starts a 3 s roar, after which everyone in the lane without hard shelter takes 150.
Read:   src/core2/hazards.ts, src/core2/blast.ts, src/core2/cover.ts
Change: src/core2/hazards.ts, src/core2/step.ts, src/core2/scenario.ts, test/core2/hazards.test.ts
Do:     1. Write the test "hazards: avalanche warns 3 s and spares the sheltered": open foe and soldier take 150 at tick 90; behind a boulder takes 0. 2. Add Lane {polygon-free rect, trigger rect above, direction, used}. 3. Hard shelter: stone, sandbag or earth cover within 1.5 m on the uphill side. Each lane falls once; emit roar and slide.
Check:  npm run test:one -- "hazards: avalanche warns"
Expect: 1 pass, 0 fail
If stuck: Armour does not reduce it.

### S061.10  Mounted machine-gun, 90 degree arc   [MAX] [T1]
Goal:   A soldier or foe who mans a mounted gun fires it only within 90 degrees and can leave it at once.
Read:   src/core2/fire.ts, src/core2/data/weapons.ts
Change: src/core2/mounted.ts, src/core2/types.ts, src/core2/step.ts, test/core2/mounted.test.ts
Do:     1. Write the test "mounted: both sides fire inside the arc only": target at 40 degrees hit; at 50 degrees ignored; either side can man it. 2. In src/core2/mounted.ts add Gun {at, facing, user, heat}; inputs mount (within 1.2 m) and dismount. 3. Use lmg numbers from weapons data, unlimited belt, accuracy rule with stance crouched. 4. Export canMount(world), used by the input itself; assert false from 1.3 m or when another mans it.
Check:  npm run test:one -- "mounted: both sides fire"
Expect: 1 pass, 0 fail
If stuck: M is new here. Own long guns stay slung while mounted.
Criteria: E6.1

### S061.11  Gun overheats after six seconds   [STD] [T1]
Goal:   Six seconds of fire overheats a mounted gun, which cannot fire again for 3 s.
Read:   src/core2/mounted.ts
Change: src/core2/mounted.ts, test/core2/mounted.test.ts
Do:     1. Write the test "mounted: heat stops fire at 6 s for 3 s": no shot between ticks 180 and 270; half-used heat falls back while idle. 2. Heat rises 1 per firing second to 6; falls 2 a second when not firing. 3. Emit overheated and cooled.
Check:  npm run test:one -- "mounted: heat stops fire"
Expect: 1 pass, 0 fail
If stuck: Burst pauses count as firing time only while shots are being sent.
Criteria: E6.1

### S061.12  Gunner is exposed from behind   [MAX] [T1]
Goal:   A mounted gunner is shielded by the gun's front plate only inside its arc and fully exposed from behind.
Read:   src/core2/mounted.ts, src/core2/los.ts, src/core2/damage.ts, src/core2/aim.ts
Change: src/core2/mounted.ts, src/core2/damage.ts, src/core2/aim.ts, test/core2/mounted.test.ts
Do:     1. Write the test "mounted: front shot blocked, back shot lands": from the front hit factor is 0.5 and body damage zero; from behind 1.0 and full. 2. Give front fire the peeking factor 0.5 in aim.ts for a mounted target. 3. In damage.ts, body hits from inside the arc stop on the plate; head shots still count. 4. From the side or behind, outside the arc, nothing is reduced.
Check:  npm run test:one -- "mounted: front shot blocked"
Expect: 1 pass, 0 fail
If stuck: Head shots from the front still count.
Criteria: E6.1

### S061.13  Foes man guns and avoid hazards   [MAX] [T1]
Goal:   A foe in combat within 10 m of a free gun mans it, and foes do not walk onto open ice.
Read:   src/core2/ai/combat.ts, src/core2/ai/nav.ts, src/core2/mounted.ts
Change: src/core2/ai/combat.ts, src/core2/ai/nav.ts, test/core2/mounted.test.ts
Do:     1. Write the test "mounted: a foe takes the gun and fires": soldier in arc; gun fires within 3 s; if flanked past arc he dismounts. 2. Add mounting as a combat choice. 3. Block open ice cells and thin ice for running foes.
Check:  npm run test:one -- "mounted: a foe takes"
Expect: 1 pass, 0 fail
If stuck: Only one foe heads for a given gun.
Criteria: E6.1, B8.4

### S061.14  Trap yard arena prints every number   [MAX] [T4]
Goal:   The trap arena prints measured mine damage, spot distances, disarm time, chain count, ice, avalanche and overheat values, all as specified.
Read:   tools/arena.ts, src/core2/traps.ts, src/core2/hazards.ts, src/core2/mounted.ts
Change: tools/arenas/traps.ts, tools/arena.ts, src/core2/scenarios/trapyard.ts
Do:     1. Add trapyard 80 x 100 m: mines, wire, cans, four drums, ice patch, one lane, one gun, three foes, one placed at a mine centre; register trapyard in src/core2/scenarios/index.ts. 2. Write tools/arenas/traps.ts, registered as arena traps in tools/arena.ts, measuring each value by stepping the sim. 3. Expect 120, 4.0, 1.5, 2.0 s, 4 drums, 30, 4 s, 3 s warning, 150, 6 s, 3 s.
Check:  npm run arena -- traps
Expect: every row OK, exit 0
If stuck: Spot distance step 0.1 m.
Criteria: B8.2

### S061.15  Draw mines, wires and cans   [MAX] [T5]
Goal:   Unseen traps are faint and seen ones are outlined: a mine disc, a taut wire with pegs, hanging cans.
Read:   src/render/field2/items.ts, src/core2/traps.ts, src/render/field2/world.ts, src/core2/scenarios/trapyard.ts
Change: src/render/field2/items.ts, src/render/field2/world.ts, src/core2/scenarios/trapyard.ts
Do:     1. Model mine, peg-and-wire and can string with few triangles. 2. Unseen: barely raised snow or earth; seen: bright outline and a small triangle marker. 3. Register the see-scene traps in src/web/scenes.ts. Soldier crouched, a mine 3 m ahead, a far unseen wire and a can string in view.
Check:  SEE: npm run see -- traps --size 2400x1080; mine near the soldier has a bright outline and triangle marker; far wire has no marker; cans hang as a visible string
Expect: seen versus unseen clear
If stuck: Use shape and marker, not colour alone.
Criteria: B8.2

### S061.16  Draw drums, ice, lane and gun   [MAX] [T5]
Goal:   Red-banded drums, cracked dark ice, a marked avalanche slope and a tripod gun are each recognisable.
Read:   src/render/field2/world.ts, src/render/valley/object-surfaces.ts, src/render/valley/object-geometry.ts
Change: src/render/field2/cover.ts, src/render/field2/world.ts, src/core2/scenarios/trapyard.ts
Do:     1. Build drum, shell crate and tripod machine-gun with block and link; heat glow on the barrel. 2. Ice reuses the makeIce colours, with crack lines while cracking and black water when open. 3. Avalanche slope: piled overhanging snow above the lane. Register the see-scene hazards in src/web/scenes.ts. All four side by side ahead of the soldier.
Check:  SEE: npm run see -- hazards --size 2400x1080; drums carry a red band; ice patch clearly darker than the snow; heaped snow overhangs the lane; gun stands on three legs
Expect: four hazards readable
If stuck: The player must be able to tell thin ice before stepping.
Criteria: E6.1, E6.3

### S061.17  Watch chain, ice and avalanche   [MAX] [T5]
Goal:   In motion drums burst one after another, ice splits under a runner and the snow slide sweeps the lane.
Read:   src/render/field2/fx2.ts, src/core2/scenarios/trapyard.ts, src/web/play2.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/trapyard.ts, src/web/play2.ts
Do:     1. Drum burst reuses the existing blast effect with fire; chain shows each delay. 2. Avalanche: snow puff at top during roar, then a rolling front down the lane with camera shake. 3. Register the watch-scenario hazards-run in src/web/scenes.ts. Shoot a drum, run over ice, blast above the lane, with look facing each in turn.
Check:  WATCH: npm run watch -- hazards-run 30; drums burst one after another, soldier falls through cracked ice and climbs out, lane snow moves only after three seconds
Expect: sequence, fall, warned slide
If stuck: Camera shake follows the existing shake setting.
Criteria: E6.3

### S061.18  Sounds for traps and hazards   [MAX] [T5]
Goal:   Mine click, can rattle, ice crack, avalanche roar, drum blast and gun hiss exist as six distinct cues.
Read:   src/web/mixer.ts, src/web/play2.ts, src/audio/sfx.ts, tools/hear.ts
Change: src/audio/hazards.ts, src/web/play2.ts, src/web/cues.ts
Do:     1. In src/audio/hazards.ts add the six synthesised cues. 2. Play from trap, iceCrack, roar, explosion and overheated events; the roar lasts the full 3 s. 3. Register the hear-cue hazards in src/web/cues.ts playing the six in that order. 4. Export one function from src/audio/hazards.ts mapping game events to cue names; play2 and the hear-cue hazards both go through it. 5. The hear-cue hazards feeds it scripted events in the order heard, never calling a recipe directly.
Check:  HEAR: npm run hear -- hazards; six distinct sounds, the roar growing over three seconds, the can rattle clearly metallic
Expect: six cues, roar grows
If stuck: No audio files.

### S061.19  Disarm, mount and lay buttons   [STD] [T1]
Goal:   Buttons offer Nishkriya near a seen mine, Gun sambhalo near a gun and Surang rakho when a mine is selected.
Read:   src/app2/controls2.ts, src/app2/hud2.ts, src/core2/traps.ts, src/core2/mounted.ts
Change: src/app2/controls2.ts, src/app2/hud2.ts, src/app2/look.ts, test/app2/traps.test.ts
Do:     1. Write the test "traps: buttons show only when possible": unseen mine or 1.3 m: nothing; gun occupied or 1.3 m: no mount; mine selected shows Surang rakho. 2. Show buttons from canDisarm and canMount, with a hold ring for disarm; do not repeat their rules. 3. While mounted, hold look inside the gun's arc in src/app2/look.ts; a Chhodo button dismounts. 4. In the same test, holding or tapping each shown button through controls2 puts disarm, mount or the mine lay in Input2.
Check:  npm run test:one -- "traps: buttons show only"
Expect: 1 pass, 0 fail
If stuck: Disarm outranks loot when both are in reach.
Criteria: B8.3

### S061.20  Heat bar, warnings and three languages   [STD] [T1]
Goal:   The HUD shows the gun's heat, an avalanche warning and trap words in Hinglish, Hindi and English.
Read:   src/app2/hud2.ts, src/render/hud2.ts, src/core/data/strings.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, src/core/data/strings.ts, test/app2/traps.test.ts
Do:     1. Write the test "traps: heat, warning and words are there": heat 0 to 1; warning 3 s with arrow; every new row has three languages. 2. Words: Surang, Taar, Barf girne wali hai, Patli barf, Gun garam hai. 3. Draw heat as a bar beside the fire button.
Check:  npm run test:one -- "traps: heat, warning"
Expect: 1 pass, 0 fail
If stuck: Warning text stays off the screen centre.

### S061.21  Bot handles traps and drums   [MAX] [T1]
Goal:   The test player crouches through the yard, disarms a mine, avoids thin ice and kills two foes with one drum.
Read:   src/core2/bot2.ts, src/core2/traps.ts, src/core2/scenarios/trapyard.ts
Change: src/core2/bot2.ts, src/core2/scenarios/trapyard.ts, test/core2/hazards.test.ts
Do:     1. Write the test "hazards: the bot clears the trap yard alive": within 120 s: one mine in pack, ice whole, two foes dead by one chain. 2. Bot crouches near traps, disarms seen mines, never runs on thin ice. 3. Shoot a drum when two foes stand within 4 m of it.
Check:  npm run test:one -- "hazards: the bot clears"
Expect: 1 pass, 0 fail
If stuck: Set the yard's two foes as posted beside the drums.
Criteria: B8.3, E6.3

### S061.22  Lure foes onto your mine   [MAX] [T1]
Goal:   A stone thrown past a laid mine draws a sentry across it and kills or wounds him for 20 seeds.
Read:   src/core2/throw.ts, src/core2/traps.ts, src/core2/ai/states.ts, src/core2/scenarios/trapyard.ts
Change: src/core2/scenarios/trapyard.ts, src/core2/traps.ts, src/core2/ai/states.ts, test/core2/traps.test.ts
Do:     1. Write the test "traps: a stone lure walks the foe onto ours": 20 seeds, foe health below start in all. 2. Script: lay mine between sentry and landing point, throw stone, wait 15 s. 3. Fix path or trigger bugs found; do not special-case the lure.
Check:  npm run test:one -- "traps: a stone lure"
Expect: 1 pass, 0 fail
If stuck: Stone is heard 12 m away; keep the sentry within that of the landing point.
Criteria: B8.4

### S061.23  Izzat rules hold for hazards   [STD] [T1]
Goal:   Hazards set off by the soldier never harm civilians, and foes' traps and hazards still can harm the soldier.
Read:   src/core2/damage.ts, src/core2/traps.ts, src/core2/hazards.ts, docs/v2/IZZAT2.md
Change: src/core2/damage.ts, src/core2/hazards.ts, src/core2/traps.ts, test/core2/hazards.test.ts
Do:     1. Write the test "hazards: our drums and mines spare civilians": civilian beside drum, mine and in lane unhurt when the soldier caused it. 2. Carry the causing side through chain blasts and slides; the source guard in damage.ts then applies. 3. A civilian walking the soldier's mine does not trigger it.
Check:  npm run test:one -- "hazards: our drums and"
Expect: 1 pass, 0 fail
If stuck: Credit a chain to whoever set off the first piece.

### S061.24  Keep traps cheap to step   [STD] [T4]
Goal:   bench2 prints a traps line with step p99 under 4 ms for 100 traps, 40 explosives and 60 foes.
Read:   tools/bench2.ts, src/core2/traps.ts, src/core2/hazards.ts
Change: tools/bench2.ts, src/core2/traps.ts, src/core2/hazards.ts
Do:     1. Add bench2 case traps with those counts, printing `traps: p99 N ms`; exit 1 at 4 or more. 2. Bucket traps by 4 m grid cells for trigger and spotting tests. 3. Check spotting every 2nd tick only.
Check:  npm run bench2
Expect: traps case p99 under 4 ms
If stuck: Two ticks at sprint is 0.4 m, inside the arena tolerance of 0.5 m.

### S061.25  Phase gate: Jaal aur khatre   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S061/spec.md, specs/S061/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S061/tasks.md, docs/v2/SCORE.md, specs/S061/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
