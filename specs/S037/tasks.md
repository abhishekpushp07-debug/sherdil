# S037 Khaas goli: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S037.01 [STD] [T1] List five special ammunition types
- [ ] S037.02 [MAX] [T1] A magazine holds one ammunition type
- [ ] S037.03 [STD] [T1] Each weapon remembers its own round
- [ ] S037.04 [STD] [T1] Carry, pick up and drop typed ammunition
- [ ] S037.05 [MAX] [T1] Armour-piercing halves armour and loses damage
- [ ] S037.06 [STD] [T1] Armour-piercing gains one penetration class
- [ ] S037.07 [STD] [T1] Subsonic rounds are quieter and weaker
- [ ] S037.08 [MAX] [T1] Suppressed subsonic is unheard beyond eight metres
- [ ] S037.09 [STD] [T1] Tracer settles faster after the first shot
- [ ] S037.10 [MAX] [T1] Tracer suppresses more and reveals the shooter
- [ ] S037.11 [STD] [T1] Slug fires one heavy ball
- [ ] S037.12 [STD] [T1] Incendiary shell burns its target
- [ ] S037.13 [MAX] [T1] Incendiary shell sets wood, tents and grass alight
- [ ] S037.14 [MAX] [T1] Armour-piercing passes a shield at 40%
- [ ] S037.15 [STD] [T1] Prove every type against vest two
- [ ] S037.16 [MAX] [T1] Prove AP against the Bhaari's plates
- [ ] S037.17 [STD] [T1] Prove every type against the Dhaal wala
- [ ] S037.18 [MAX] [T1] Lay out the quick ammo wheel
- [ ] S037.19 [STD] [T1] Open the wheel from the ammo counter
- [ ] S037.20 [MAX] [T5] Draw the ammo wheel and loaded badge
- [ ] S037.21 [MAX] [T5] Draw tracer streaks and incendiary flames
- [ ] S037.22 [MAX] [T5] Voice subsonic and incendiary rounds
- [ ] S037.23 [STD] [T1] Play each special round's own shot
- [ ] S037.24 [MAX] [T1] Test player picks AP against armour
- [ ] S037.25 [STD] [T2] Phase gate: Khaas goli

### S037.01  List five special ammunition types   [STD] [T1]
Goal:   Five listed calibres accept exactly the types in design2/ammo.json; 40mm and 84mm accept ball by rule.
Read:   docs/v2/GEAR.md, design2/ammo.json, src/core2/ammo.ts
Change: src/core2/data/ammo.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: five special rounds and their calibres": 9mm, 5.56, 7.62, 12b, .338 accepted types equal design2/ammo.json. 2. Assert 9mm ball, subsonic; 5.56 ball, ap, tracer; 7.62 adds subsonic; 12b ball, incendiary, slug; .338 ball, ap. 3. Add src/core2/data/ammo.ts: type union, calibres, tiers; by rule 40mm and 84mm are ball only; assert both. 4. Add a guard refusing a type the calibre lacks.
Check:  npm run test:one -- "ammo types: five special rounds and their calibres"
Expect: 1 pass, 0 fail
If stuck: The test reads the JSON; src/core2 never imports it.
Criteria: D4.1

### S037.02  A magazine holds one ammunition type   [MAX] [T1]
Goal:   Each weapon loads one chosen type; changing it is a normal reload that returns unused rounds to the reserve.
Read:   src/core2/ammo.ts, src/core2/reload.ts, src/core2/data/ammo.ts, src/core2/types.ts
Change: src/core2/reload.ts, src/core2/ammo.ts, src/core2/types.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: changing type is a reload that keeps rounds": ak, 17 ball, choose ap: 2.6 s; 30 ap, reserve gains 17. 2. Store one loaded type on the weapon and reserve counts per calibre and type. 3. Add an Input2 choose-ammo action, reloading only if that type is in reserve. 4. Assert every magazine round is ap: no ball left inside, chamber included.
Check:  npm run test:one -- "ammo types: changing type is a reload that keeps rounds"
Expect: 1 pass, 0 fail
If stuck: Choosing the loaded type does nothing; an empty reserve is refused with a reason.
Criteria: D4.3

### S037.03  Each weapon remembers its own round   [STD] [T1]
Goal:   The chosen type belongs to the weapon and survives swapping and dropping.
Read:   src/core2/slots.ts, src/core2/inventory.ts, src/core2/ammo.ts, src/core2/types.ts
Change: src/core2/inventory.ts, src/core2/slots.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: each weapon keeps its chosen type": ak set ap, insas tracer; swap twice; both unchanged; drop ak, pick up: still ap. 2. Keep loaded type and loaded rounds on the weapon instance, not the slot. 3. On drop, store both on the ground item.
Check:  npm run test:one -- "ammo types: each weapon keeps its chosen type"
Expect: 1 pass, 0 fail
If stuck: Reserve stays with the soldier, not the weapon.
Criteria: D4.3

### S037.04  Carry, pick up and drop typed ammunition   [STD] [T1]
Goal:   Typed rounds are picked up, dropped and weighed, sharing one carry limit per calibre.
Read:   src/core2/items.ts, src/core2/inventory.ts, src/core2/data/ammo.ts, design2/items.json
Change: src/core2/inventory.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: carry limit is shared per calibre": 7.62 totals 150 across four types, weight 0.6. 2. Check that the ammo_<cal>_<type> rows of src/core2/data/items.ts match design2/items.json; add no second table. 3. Sum all types of a calibre against its limit.
Check:  npm run test:one -- "ammo types: carry limit is shared per calibre"
Expect: 1 pass, 0 fail
If stuck: Stack limits equal the carry limit: 9mm 120, 5.56 and 7.62 150, 12b 30, .338 20.
Criteria: D4.3

### S037.05  Armour-piercing halves armour and loses damage   [MAX] [T1]
Goal:   An AP hit does 95% damage and worn armour absorbs half its usual share.
Read:   src/core2/damage.ts, src/core2/data/ammo.ts, docs/v2/GEAR.md
Change: src/core2/damage.ts, src/core2/fire.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: ap halves armour and does 95%": ak vest2 body: ball 20.4, ap 25.84; helmet2 head: 44.88, 56.848. 2. Pass the loaded type with each shot event in src/core2/fire.ts. 3. In src/core2/damage.ts scale damage by 0.95 and halve the absorb share for ap. 4. Assert durability drops by exactly what was absorbed.
Check:  npm run test:one -- "ammo types: ap halves armour and does 95%"
Expect: 1 pass, 0 fail
If stuck: Durability drops by the damage actually absorbed, so AP also wears armour less.
Criteria: D4.2, D4.4

### S037.06  Armour-piercing gains one penetration class   [STD] [T1]
Goal:   AP rounds pass materials one class higher, so a 5.56 AP goes through a thin wall.
Read:   src/core2/damage.ts, src/core2/cover.ts, src/core2/data/ammo.ts
Change: src/core2/damage.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: ap penetration plus one": insas thin wall: ball 0, ap 12.825; sandbag stops both. 2. Add 1 to the weapon's class for ap, capped at 3. 3. Keep thresholds: wood, tin, ice 1; thin wall 2; steel 3; sandbag, stone, earth never.
Check:  npm run test:one -- "ammo types: ap penetration plus one"
Expect: 1 pass, 0 fail
If stuck: Passing damage is 50%.
Criteria: D4.2

### S037.07  Subsonic rounds are quieter and weaker   [STD] [T1]
Goal:   Subsonic rounds halve noise, cut both ranges by 15% and damage by 10%.
Read:   src/core2/data/ammo.ts, src/core2/aim.ts, src/core2/attach.ts, src/core2/fire.ts
Change: src/core2/attach.ts, src/core2/fire.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: subsonic noise half range -15% damage -10%": smg noise 55 to 27.5, r_opt 12.75, r_max 34, damage 18.9. 2. Extend the derive function in src/core2/attach.ts to take the loaded ammo type. 3. Carry the lower noise and damage on the shot event.
Check:  npm run test:one -- "ammo types: subsonic noise half range -15% damage -10%"
Expect: 1 pass, 0 fail
If stuck: Derive stays pure; never edit the weapon table.
Criteria: D4.2

### S037.08  Suppressed subsonic is unheard beyond eight metres   [MAX] [T1]
Goal:   A suppressed subsonic shot reaches no ear farther than 8 m.
Read:   src/core2/noise.ts, src/core2/attach.ts, src/core2/ai/senses.ts
Change: src/core2/attach.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: suppressed subsonic unheard beyond 8 m": dmr with both: foe at 9 m gets no heard memory, at 7 m does; without subsonic 22.5 m. 2. When suppressor and subsonic are both on, cap the derived noise radius at 8 m. 3. Assert the pistol stays at 5.625 m, already under the cap.
Check:  npm run test:one -- "ammo types: suppressed subsonic unheard beyond 8 m"
Expect: 1 pass, 0 fail
If stuck: Impact noise near the target is separate and unchanged.
Criteria: C6.2

### S037.09  Tracer settles faster after the first shot   [STD] [T1]
Goal:   With tracers, settling again on an already-shot target takes 30% less time.
Read:   src/core2/fire.ts, src/core2/types.ts, src/core2/data/ammo.ts
Change: src/core2/fire.ts, src/core2/types.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: tracer settle -30% after first shot": ak 0.38 s; after a reload, same target 0.266 s; new 0.38. 2. Keep in the aim state the id of the target already fired on with tracer. 3. In src/core2/fire.ts apply 0.7 to settle only for that id; reset on target change.
Check:  npm run test:one -- "ammo types: tracer settle -30% after first shot"
Expect: 1 pass, 0 fail
If stuck: Settle restarts after busy hands, so a reload gives the second settle.
Criteria: D4.2

### S037.10  Tracer suppresses more and reveals the shooter   [MAX] [T1]
Goal:   Tracer fire suppresses 50% harder and every foe who sees the streak learns where the soldier is.
Read:   src/core2/suppress.ts, src/core2/ai/senses.ts, src/core2/ai/states.ts, src/core2/data/ammo.ts
Change: src/core2/suppress.ts, src/core2/ai/senses.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: tracer suppresses 1.5 times and reveals": two near rounds: ball 0.4, tracer 0.6; watching foe learns position. 2. In phase 14's one place that raises suppression, multiply tracer by 1.5 on top of the weapon weight. 3. On a tracer shot, set lastKnown (phase 12) to the shooter for every foe who sees the streak. 4. Assert MMG tracer counts 3x, and a foe facing away or behind a wall learns nothing.
Check:  npm run test:one -- "ammo types: tracer suppresses 1.5 times and reveals"
Expect: 1 pass, 0 fail
If stuck: Sight uses the line-of-sight function; smoke and walls hide the streak.
Criteria: D4.2

### S037.11  Slug fires one heavy ball   [STD] [T1]
Goal:   A slug replaces pellets with one 95-damage ball reaching 25 and 50 m that passes wood.
Read:   src/core2/data/ammo.ts, src/core2/attach.ts, src/core2/fire.ts
Change: src/core2/attach.ts, src/core2/fire.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: slug one 95 ball at 25 and 50 m": one roll, 95, 25/50 m, pen 1; crate passes 47.5. 2. Let derive replace damage, ranges and penetration for slug. 3. Roll one hit for a slug in src/core2/fire.ts. 4. Assert ball shell is stopped by the crate, and choke with slug stays 25/50.
Check:  npm run test:one -- "ammo types: slug one 95 ball at 25 and 50 m"
Expect: 1 pass, 0 fail
If stuck: A choke does not change slug ranges.
Criteria: D4.2

### S037.12  Incendiary shell burns its target   [STD] [T1]
Goal:   A target hit by an incendiary shell burns for 8 a second during 4 seconds.
Read:   src/core2/damage.ts, src/core2/data/ammo.ts, src/core2/step.ts
Change: src/core2/burn.ts, src/core2/step.ts, src/core2/types.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: incendiary burns 8 a second for 4 s": 32 more over 4 s; second hit restarts, never stacks. 2. Add src/core2/burn.ts: burning status with time left, ticked from src/core2/step.ts. 3. Assert burn ignores a vest, can kill, and names the shooter as cause. 4. Ignite on every incendiary hit.
Check:  npm run test:one -- "ammo types: incendiary burns 8 a second for 4 s"
Expect: 1 pass, 0 fail
If stuck: Use fixed tick time, no Date.
Criteria: D4.2

### S037.13  Incendiary shell sets wood, tents and grass alight   [MAX] [T1]
Goal:   An incendiary impact starts a 4 second fire on wood cover, tents and dry grass, but not stone.
Read:   src/core2/burn.ts, src/core2/cover.ts, src/core2/scenario.ts
Change: src/core2/burn.ts, src/core2/scenario.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: incendiary lights wood tent and dry grass": crate, tent, dry grass burn 4 s; stone does not. 2. Add flammable zones tagged tent or drygrass to scenario data. 3. Impact on wood or such a zone adds a fire patch, 1 m radius, 4 s. 4. Assert a man standing in a patch loses 8 a second.
Check:  npm run test:one -- "ammo types: incendiary lights wood tent and dry grass"
Expect: 1 pass, 0 fail
If stuck: Keep fire patches in World2; S039 reuses them.
Criteria: D4.2

### S037.14  Armour-piercing passes a shield at 40%   [MAX] [T1]
Goal:   Against a raised shield ball rounds stop, and AP rounds pass at 40% damage.
Read:   src/core2/damage.ts, src/core2/data/ammo.ts, docs/v2/enemy-dhaalwala.md
Change: src/core2/shield.ts, src/core2/damage.ts, src/core2/types.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "ammo types: ap passes a raised shield at 40%": ak front, 500 shield: ball 0, ap 12.92. 2. Add src/core2/shield.ts: pure function for 120 degree arc, durability loss, passed damage. 3. Call it from src/core2/damage.ts before armour; a foe's shield is data. 4. Assert shield loses 34 to ball, 19.38 to ap; a side shot ignores it.
Check:  npm run test:one -- "ammo types: ap passes a raised shield at 40%"
Expect: 1 pass, 0 fail
If stuck: Shots from outside the arc ignore the shield.
Criteria: D4.4

### S037.15  Prove every type against vest two   [STD] [T1]
Goal:   Against a level 2 vest each ammunition type kills in its table-derived number of body hits.
Read:   src/core2/damage.ts, src/core2/attach.ts, src/core2/burn.ts, src/core2/data/ammo.ts
Change: test/core2/ammo-arena.test.ts
Do:     1. Write the test "ammo arena: ball and ap on a level 2 vest": 100 hp, vest2, hits to kill, head chance zero. 2. AK: ball 5, ap 4, tracer 5, subsonic 6. SMG: ball 8, subsonic 9. 3. Shotgun: ball 2, slug 2, incendiary 1 after its 4 s burn. 4. Fight each case with the scenario helpers inside r_opt; fix only a Read file if one is wrong.
Check:  npm run test:one -- "ammo arena: ball and ap on a level 2 vest"
Expect: 1 pass, 0 fail
If stuck: Damage x 0.6 through vest2; AP x 0.95 x 0.8; burn ignores the vest.
Criteria: D4.4

### S037.16  Prove AP against the Bhaari's plates   [MAX] [T1]
Goal:   Plated armour answers AP by the data: front and back hits differ and AP halves both shares.
Read:   docs/v2/enemy-bhaari.md, src/core2/damage.ts, src/core2/data/ammo.ts
Change: src/core2/damage.ts, src/core2/types.ts, test/core2/ammo-arena.test.ts
Do:     1. Write the test "ammo arena: ap against heavy plates front and back": front: ball 10.2, ap 20.995; back: 23.8, 27.455. 2. Add optional front and back plate shares, 0.7 and 0.3, replacing the vest on that foe, chosen by shot angle. 3. Assert 420 hp dies from the front in 42 ball hits, 21 ap. 4. Assert tracer equals ball and a front slug does 28.5.
Check:  npm run test:one -- "ammo arena: ap against heavy plates front and back"
Expect: 1 pass, 0 fail
If stuck: Back is outside the front 180 degrees; durability is unlimited for plates here.
Criteria: D4.4

### S037.17  Prove every type against the Dhaal wala   [STD] [T1]
Goal:   In a staged fight only AP hurts a shield-bearer from the front.
Read:   src/core2/shield.ts, src/core2/damage.ts, src/core2/burn.ts, src/core2/data/ammo.ts
Change: test/core2/ammo-arena.test.ts
Do:     1. Write the test "ammo arena: only ap gets through the shield": front, 500 shield: only ap lowers foe hp. 2. Fire three rounds each of ball, tracer, subsonic, slug, incendiary and ap at the front. 3. Assert hp stays 100 for all but ap, and no burn starts through the shield. 4. Fix a leak only in a Read file.
Check:  npm run test:one -- "ammo arena: only ap gets through the shield"
Expect: 1 pass, 0 fail
If stuck: Fix shield.ts in an earlier pocket's file only if a type leaks.
Criteria: D4.4

### S037.18  Lay out the quick ammo wheel   [MAX] [T1]
Goal:   The quick wheel lists the held weapon's loadable types with counts in thumb reach, with names in three languages.
Read:   src/app2/layout.ts, src/core2/data/ammo.ts, docs/v2/SCREENS.md, src/core/data/strings.ts
Change: src/app2/ammowheel.ts, test/app2/ammowheel.test.ts
Do:     1. Write the test "ammo wheel: shows only types this weapon can load": ak with ball, ap, tracer: three; pistol with ball: one. 2. Add src/app2/ammowheel.ts: sectors with count, letter and tier colour above the ammo counter, returning a choose-ammo input. 3. Assert sectors are right of centre and 9 mm or more in both layouts. 4. Add name and one-line effect for six types in three languages to src/core/data/strings.ts; assert non-empty. 5. In the same test assert each type has a unique letter and colour: S grey, K blue, D green, R grey, A blue, L green.
Check:  npm run test:one -- "ammo wheel: shows only types this weapon can load"
Expect: 1 pass, 0 fail
If stuck: Release outside every sector cancels.
Criteria: D4.3

### S037.19  Open the wheel from the ammo counter   [STD] [T1]
Goal:   Holding the ammo counter opens the wheel while play continues, and releasing on a type loads it.
Read:   src/app2/controls2.ts, src/app2/ammowheel.ts
Change: src/app2/controls2.ts, test/app2/ammowheel.test.ts
Do:     1. Write the test "ammo wheel: holding the counter opens and release picks": hold 0.3 s, slide to ap, release: one choose-ammo input. 2. Assert a short tap still reloads and key Y picks the next loadable type. 3. Track the holding pointer separately from the move stick in src/app2/controls2.ts. 4. Map key Y; T belongs to the launcher.
Check:  npm run test:one -- "ammo wheel: holding the counter opens and release picks"
Expect: 1 pass, 0 fail
If stuck: The other thumb must still move him.
Criteria: D4.3

### S037.20  Draw the ammo wheel and loaded badge   [MAX] [T5]
Goal:   The open wheel and the ammo counter are drawn, each type with its letter and tier colour.
Read:   src/app2/ammowheel.ts, src/app2/hud2.ts, src/render/hud2.ts
Change: src/app2/hud2.ts, src/render/hud2.ts
Do:     1. Put the open wheel's sectors and the loaded type's badge into the HUD view in src/app2/hud2.ts. 2. Draw the wheel and the counter badge in src/render/hud2.ts. 3. Register see-scene "ammo-wheel" in src/web/scenes.ts: AK holding AP, wheel open. 4. Open the picture and check each sector.
Check:  SEE: npm run see -- ammo-wheel --size 1280x576; three sectors show letter, colour and count; the ammo counter carries the AP badge; nothing overlaps
Expect: Wheel and badge visible.
If stuck: Letter carries the meaning where colours repeat.
Criteria: D4.3

### S037.21  Draw tracer streaks and incendiary flames   [MAX] [T5]
Goal:   Tracer shots leave a bright streak and incendiary hits leave visible flames.
Read:   src/render/field2/fx2.ts, src/core2/burn.ts
Change: src/render/field2/fx2.ts
Do:     1. Draw a thick coloured streak for each tracer-ammo shot, unlike the ordinary ball tracer, and flames for each fire patch. 2. Register see-scene "ammo-fx" in src/web/scenes.ts: one tracer shot and one ball shot side by side at dusk, and a burning crate. 3. Open the picture and judge both effects.
Check:  SEE: npm run see -- ammo-fx; the tracer-ammo streak is clearly thicker and another colour than the ball shot's; three orange flames sit on the crate
Expect: Both visible in the picture.
If stuck: Pool the meshes; no allocation per shot.
Criteria: D4.2

### S037.22  Voice subsonic and incendiary rounds   [MAX] [T5]
Goal:   The cue file plays subsonic, slug and incendiary shots distinctly from their plain rounds.
Read:   src/audio/guns.ts, src/core2/data/ammo.ts
Change: src/audio/guns.ts
Do:     1. Add subsonic: softer, no supersonic crack. 2. Add a deeper slug boom and an incendiary shot with hiss tail. 3. Register hear-cue "ammo" in src/web/cues.ts: each plain shot, then its special. 4. Render and listen.
Check:  HEAR: npm run hear -- ammo; subsonic lacks the crack, slug is deeper than pellets, incendiary ends in a hiss
Expect: All three differences audible.
If stuck: Code synthesis only.
Criteria: D4.2

### S037.23  Play each special round's own shot   [STD] [T1]
Goal:   A shot event carrying a special type picks that round's sound in the game.
Read:   src/audio/guns.ts, src/core2/types.ts, src/core2/data/ammo.ts, src/web/play2.ts
Change: src/audio/guns.ts, test/app2/gunsound.test.ts
Do:     1. Write the test "sound: special rounds pick their cue": subsonic, slug, incendiary give ammo:<type>; ball, ap, tracer give gun:<id>. 2. Extend cueFor in src/audio/guns.ts with the ammunition type on the shot event. 3. Assert suppressed subsonic still gives gun:<id>:quiet.
Check:  npm run test:one -- "sound: special rounds pick their cue"
Expect: 1 pass, 0 fail
If stuck: src/web/play2.ts already plays whatever cueFor returns.
Criteria: D4.2

### S037.24  Test player picks AP against armour   [MAX] [T1]
Goal:   The test player changes ammunition when armour or a shield is in front.
Read:   src/core2/bot2.ts, src/core2/ammo.ts, src/core2/data/ammo.ts
Change: src/core2/bot2.ts, test/core2/ammo-types.test.ts
Do:     1. Write the test "bot2: loads ap for plates and ball after": bot2 with ak, ball and ap, facing a plated foe switches to ap; no armoured foe left, switches back. 2. Choose ap when the target has a shield or vest3 and ap is in reserve. 3. Switch only when out of immediate fire or behind cover.
Check:  npm run test:one -- "bot2: loads ap for plates and ball after"
Expect: 1 pass, 0 fail
If stuck: Do not switch every tick; wait for the reload to finish.
Criteria: D4.3

### S037.25  Phase gate: Khaas goli   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S037/spec.md, specs/S037/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S037/tasks.md, docs/v2/SCORE.md, specs/S037/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
