# S031 Hathiyaar: Commando Carbine 5.56: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S031.01 [STD] [T1] Test its numbers against the table
- [ ] S031.02 [STD] [T1] Test hit chance at three distances
- [ ] S031.03 [STD] [T1] Test its firing rhythm
- [ ] S031.04 [STD] [T1] Test time to kill at its own range
- [ ] S031.05 [STD] [T1] Test its reload
- [ ] S031.06 [STD] [T1] Test what it takes and carries
- [ ] S031.07 [STD] [T1] Test how it handles
- [ ] S031.08 [STD] [T1] Test how far it is heard
- [ ] S031.09 [STD] [T1] Test its fire modes
- [ ] S031.10 [STD] [T1] Test what it shoots through
- [ ] S031.11 [STD] [T1] Test its head hits
- [ ] S031.12 [MAX] [T1] Test its own trick: fastest onto a new target
- [ ] S031.13 [MAX] [T5] Finish its 3D model
- [ ] S031.14 [MAX] [T5] Show it held and slung
- [ ] S031.15 [MAX] [T5] Make its firing sound
- [ ] S031.16 [STD] [T5] Make its second sounds
- [ ] S031.17 [MAX] [T5] Add flash, tracer and kick
- [ ] S031.18 [MAX] [T5] Animate its reload
- [ ] S031.19 [MAX] [T5] Draw its icon on the HUD
- [ ] S031.20 [STD] [T1] Test it in an enemy's hands
- [ ] S031.21 [STD] [T1] Write its words in three languages
- [ ] S031.22 [STD] [T2] Measure it on the firing range
- [ ] S031.23 [MAX] [T1] Teach the test player to use it
- [ ] S031.24 [STD] [T1] Count its kills
- [ ] S031.25 [STD] [T2] Phase gate: Hathiyaar: Commando Carbine 5.56

### S031.01  Test its numbers against the table   [STD] [T1]
Goal:   A test proves the Commando Carbine 5.56 in code has the design numbers: magazine 30, damage 25, accuracy 0.72, settle 0.26 s, reload 2.0 s, noise 78 m. It also proves it differs from the other two rifles by 20% or more in at least two of rate of fire, magazine, reload and damage.
Read:   design2/weapons.json, src/core2/data/weapons.ts
Change: test/core2/weapons/carbine.test.ts, src/core2/data/weapons.ts
Do:     1. Write the test "carbine: numbers match design". 2. In the test read the row with id "carbine" from design2/weapons.json and the record the typed table in src/core2/data/weapons.ts gives for it. 3. Assert every field is equal: mag, dmg, rpm, burst, acc, r_opt, r_max, settle, reload, bloom, recover, move, fire_at, noise, weight, head, pen, modes, sight. 4. For each other rifle in the table, count how many of rpm, mag, reload and dmg differ by 20% or more of the smaller value: assert the count is 2 or more. 5. If a field differs, correct the typed table, never the JSON.
Check:  npm run test:one -- "carbine: numbers match design"
Expect: 1 pass, 0 fail
If stuck: Only the test reads the JSON; src/core2 never imports it.
Criteria: D2.3, D2.2

### S031.02  Test hit chance at three distances   [STD] [T1]
Goal:   A test proves the Commando Carbine 5.56's hit chance, crouched and still at an exposed target with no bloom, is 0.83 at 35 m, 0.56 at 62.5 m and 0.29 at 90 m.
Read:   docs/v2/ACCURACY.md, src/core2/aim.ts
Change: test/core2/weapons/carbine.test.ts
Do:     1. Write the test "carbine: hit chance by distance". 2. Call the hit-chance function in src/core2/aim.ts for the three distances with stance crouched (x1.15), still, bloom 0, target exposed. 3. Assert 0.83, 0.56 and 0.29 to two decimals, and 0 at 104 m.
Check:  npm run test:one -- "carbine: hit chance by distance"
Expect: 1 pass, 0 fail
If stuck: The chance is clamped to 0.95 at the top.

### S031.03  Test its firing rhythm   [STD] [T1]
Goal:   A test proves the Commando Carbine 5.56 fires 4 round(s) then pauses 0.3 s: 30 shots in six seconds at a close target, give or take one.
Read:   src/core2/fire.ts, src/core2/scenarios/range.ts
Change: test/core2/weapons/carbine.test.ts
Do:     1. Write the test "carbine: firing rhythm". 2. On the range scenario put a dummy that cannot die (health 100000) at 17 m, soldier crouched, fastest mode, auto-reload off. 3. Step 180 ticks counted from the first shot event: assert 29 to 31 shots. 4. Assert the gap between rounds inside a burst is 0.077 s to the nearest tick, and the pause between bursts 0.3 s to the nearest tick.
Check:  npm run test:one -- "carbine: firing rhythm"
Expect: 1 pass, 0 fail
If stuck: The first shot waits for the settle time; start counting at the first shot.

### S031.04  Test time to kill at its own range   [STD] [T1]
Goal:   A test proves the Commando Carbine 5.56 needs about 1.2 s for a 100-health, vest-1 dummy at 35 m, and is faster there than Carbine 9 mm.
Read:   src/core2/fire.ts, src/core2/damage.ts, src/core2/scenarios/range.ts
Change: test/core2/weapons/carbine.test.ts
Do:     1. Write the test "carbine: time to kill at its band". 2. On 20 seeds, time from first sight to death of a standing dummy (100 health, vest 1) at 35 m, soldier crouched and still. 3. Assert the median is within 30% of 1.2 s. 4. Run the same for smg at 35 m and assert each median is longer.
Check:  npm run test:one -- "carbine: time to kill at its band"
Expect: 1 pass, 0 fail
If stuck: A dummy does not shoot back or move; AI is not part of this test.
Criteria: D1.2

### S031.05  Test its reload   [STD] [T1]
Goal:   A test proves the Commando Carbine 5.56 reloads in 2.0 s, keeps one in the chamber, and that a roll cancels it.
Read:   src/core2/reload.ts
Change: test/core2/weapons/carbine.test.ts
Do:     1. Write the test "carbine: reload". 2. Fire until 5 rounds are left, reload: assert it takes 2.0 s and ends with 31 rounds. 3. Start a reload and roll at half time: assert the magazine is unchanged and the reload must start again. 4. Assert the reserve fell by exactly what went into the weapon.
Check:  npm run test:one -- "carbine: reload"
Expect: 1 pass, 0 fail
If stuck: Reserve ammunition must fall by exactly what went into the weapon.

### S031.06  Test what it takes and carries   [STD] [T1]
Goal:   A test proves the Commando Carbine 5.56 accepts only 5.56 rounds, that 150 of them can be carried, and that each weighs 0.5.
Read:   src/core2/ammo.ts, design2/ammo.json
Change: test/core2/weapons/carbine.test.ts
Do:     1. Write the test "carbine: takes only 5.56". 2. Try to load each of the seven calibres: assert only 5.56 is accepted. 3. Assert the carry limit for 5.56 is 150 rounds and one round weighs 0.5. 4. Ammunition types (AP, subsonic and the rest) are tested in phase 37; do not test them here.
Check:  npm run test:one -- "carbine: takes only 5.56"
Expect: 1 pass, 0 fail
If stuck: Calibre names are the keys of "calibres" in design2/ammo.json.

### S031.07  Test how it handles   [STD] [T1]
Goal:   A test proves the Commando Carbine 5.56 settles for 0.26 s before a first shot, will not fire under a hit chance of 0.38, and keeps 0.8 of its accuracy when walking; and that it never picks a target beyond its sight limit of 80 m.
Read:   src/core2/aim.ts, src/core2/fire.ts, docs/v2/VIEW.md
Change: test/core2/weapons/carbine.test.ts
Do:     1. Write the test "carbine: handling". 2. A new target appears at 35 m: assert the first shot leaves 0.26 s later, to the nearest tick. 3. Move the target out 1 m at a time until the chance is under 0.38: assert no shot in 3 s there. Turn goli roko on at close range: assert no shot. 4. Assert the walking factor is 0.8 and the running factor 0.4; sprinting never fires. 5. Assert its sight limit is 80 m (iron): a standing foe at 85 m in the open is never picked as a target, and one at 75 m is.
Check:  npm run test:one -- "carbine: handling"
Expect: 1 pass, 0 fail
If stuck: The sight limit bounds target choice only, never the hit-chance function.

### S031.08  Test how far it is heard   [STD] [T1]
Goal:   A test proves a shot from the Commando Carbine 5.56 is heard at 75 m and not at 81 m.
Read:   src/core2/noise.ts, src/core2/ai/senses.ts
Change: test/core2/weapons/carbine.test.ts
Do:     1. Write the test "carbine: noise". 2. Place idle foes at 75 m and 81 m behind walls, and a dummy 5 m ahead to fire at; fire once. 3. Assert the nearer foe holds a "heard at" memory of the shooter's position and the farther one holds none. 4. The suppressor is tested in phase 36; do not test it here.
Check:  npm run test:one -- "carbine: noise"
Expect: 1 pass, 0 fail
If stuck: Walls block sight, not sound, in this rule.

### S031.09  Test its fire modes   [STD] [T1]
Goal:   A test proves the Commando Carbine 5.56 has exactly these fire modes: auto, burst, single, and that single mode spends fewer rounds than its fastest mode in the same time.
Read:   src/core2/fire.ts, src/core2/types.ts
Change: test/core2/weapons/carbine.test.ts
Do:     1. Write the test "carbine: fire modes". 2. Assert the gun's mode list is auto, burst, single. Send Input2.mode for a mode it lacks: assert the gun's mode is unchanged. 3. Fire 3 s in single and 3 s in auto at a dummy 5 m away: assert single spent fewer rounds, and that its highest bloom in those 3 s was lower.
Check:  npm run test:one -- "carbine: fire modes"
Expect: 1 pass, 0 fail
If stuck: Phase 5 applies Input2.mode to the held gun; the mode belongs to the weapon instance.

### S031.10  Test what it shoots through   [STD] [T1]
Goal:   A test proves the Commando Carbine 5.56, penetration class 1, passes wood, tin and ice at half damage, and never passes sandbag, stone or earth.
Read:   src/core2/damage.ts, design2/cover.json, src/core2/fire.ts, src/core2/los.ts
Change: test/core2/weapons/carbine.test.ts
Do:     1. Write the test "carbine: penetration". 2. Automatic fire never shoots at a man it cannot see, so test the rule itself: for each cover material call the function that resolves a shot crossing cover (src/core2/damage.ts, phase 7) with this weapon, a body hit, and cover that cannot break. 3. Assert the damage that reaches a man behind it is 12.5 for the materials this class passes and 0 for the rest. 4. Then one case in play: a foe peeking over wooden low cover, hit on the part behind the wood: assert that hit does 12.5.
Check:  npm run test:one -- "carbine: penetration"
Expect: 1 pass, 0 fail
If stuck: Material classes are in design2/cover.json under "materials".

### S031.11  Test its head hits   [STD] [T1]
Goal:   A test proves 10% of the Commando Carbine 5.56's hits are head hits, and that standing still does not change that.
Read:   src/core2/damage.ts, docs/v2/ACCURACY.md
Change: test/core2/weapons/carbine.test.ts
Do:     1. Write the test "carbine: head hits". 2. Over 4,000 seeded hits at 35 m while walking assert the head share is within 2.5 points of 10%. 3. Mark the soldier still: assert the share is unchanged. Scopes that raise it arrive in phase 36. 4. Assert a head hit does 2.2 times the damage before any helmet.
Check:  npm run test:one -- "carbine: head hits"
Expect: 1 pass, 0 fail
If stuck: Use the seeded dice of the rules, not a random source of your own.

### S031.12  Test its own trick: fastest onto a new target   [MAX] [T1]
Goal:   A test proves the Commando Carbine 5.56 fastest onto a new target.
Read:   src/core2/fire.ts, src/core2/damage.ts, docs/v2/weapon-carbine.md
Change: test/core2/weapons/carbine.test.ts, src/core2/fire.ts, src/core2/damage.ts
Do:     1. Write the test "carbine: fastest onto a new target". 2. Assert its settle time, 0.26 s, is the lowest of the three rifles in the table. 3. With two dummies 20 degrees apart at 30 m, kill the first: assert the first shot at the second leaves within 0.30 s. 4. If the rules cannot express this yet, add the smallest rule that does, with no effect on other weapons.
Check:  npm run test:one -- "carbine: fastest onto a new target"
Expect: 1 pass, 0 fail
If stuck: This is what makes the weapon itself; do not weaken the numbers to pass.

### S031.13  Finish its 3D model   [MAX] [T5]
Goal:   The Commando Carbine 5.56's 3D model, first made in phase 18, has its final shape and shows where attachments go.
Read:   docs/v2/weapon-carbine.md, src/render/field2/weapons.ts
Change: src/render/field2/weapons.ts
Do:     1. Bring the model "carbine" in src/render/field2/weapons.ts to its final shape from simple shapes, under 400 triangles, true to its class: Short, fast and flat. Snaps onto a new target quicker than any rifle. 2. Give it named mount points for its slots: muzzle, sight, mag, grip. 3. Register the see-scene "weapon:carbine" in src/web/scenes.ts: left, the model alone with each mount point drawn as a small marker; right, the model beside the INSAS at the same scale.
Check:  SEE: npm run see -- weapon:carbine; the picture has a left and a right view; on the left model each of these parts can be pointed at: a barrel, a magazine, a stock and a front sight; exactly 4 mount markers are drawn on it; and on the right two different weapons stand side by side
Expect: Two views; every named part present; the marker count holds.
If stuck: Judge it at the size it has in play, not zoomed in.
Criteria: D1.4

### S031.14  Show it held and slung   [MAX] [T5]
Goal:   The soldier holds the Commando Carbine 5.56 correctly standing, crouched and prone, and carries it slung when it is not in his hands.
Read:   src/render/field2/soldier.ts, src/render/field2/weapons.ts
Change: src/render/field2/soldier.ts
Do:     1. Set hand and shoulder positions for "carbine" in the three stances. 2. Show it on the back or hip when it is the weapon not in use. 3. Register the see-scene "soldier:carbine" in src/web/scenes.ts with four views side by side: stand, crouch, prone, slung.
Check:  SEE: npm run see -- soldier:carbine; four views are present, in the first three both hands touch the weapon and the muzzle points the way he faces, and in the fourth the weapon sits on his back or hip without passing through the pack
Expect: Four views; no hand floating; no clipping.
If stuck: Prone is where hands usually miss: check it first.

### S031.15  Make its firing sound   [MAX] [T5]
Goal:   The Commando Carbine 5.56 has its own firing sound that fits this description: Short, fast and flat. Snaps onto a new target quicker than any rifle.
Read:   src/audio/sfx.ts, docs/v2/weapon-carbine.md, src/audio/guns.ts
Change: src/audio/guns.ts
Do:     1. Add a three-layer recipe (crack, body, tail) to src/audio/guns.ts. 2. Tune "carbine" to its description and its noise number (78 m): louder weapons get a longer tail. 3. Register the hear-cue "gun:carbine" in src/web/cues.ts: three single shots half a second apart, then its natural burst, then the guns of earlier phases one shot each for comparison.
Check:  HEAR: npm run hear -- gun:carbine; three separate shots then a burst are heard, each shot has a sharp start and a tail that dies away, and its shot differs in pitch or length from every earlier gun played after it
Expect: Shots, burst and comparison heard as described.
If stuck: If two guns sound alike, change the body layer's pitch, not the volume.
Criteria: D2.1

### S031.16  Make its second sounds   [STD] [T5]
Goal:   The Commando Carbine 5.56 has a reload sound in stages lasting 2.0 s and an empty click.
Read:   src/audio/guns.ts, design2/weapons.json
Change: src/audio/guns.ts
Do:     1. Make no suppressed version: no suppressor fits the Commando Carbine 5.56. 2. Add "gun:carbine:reload" with a sound for each stage (out, in, charge), 2.0 s long in all, and "gun:carbine:empty". 3. Register the hear-cue "gun:carbine:extras" in src/web/cues.ts: it plays them in order with half-second gaps.
Check:  HEAR: npm run hear -- gun:carbine:extras; three reload stages in the order out, in, charge, which together last about 2.0 s, then one short dry click
Expect: All sounds present, in that order, and the reload about the right length.
If stuck: The reload's length must equal the reload time in the table.

### S031.17  Add flash, tracer and kick   [MAX] [T5]
Goal:   Firing the Commando Carbine 5.56 shows its own muzzle flash, tracer, spent case and kick, sized to the weapon.
Read:   src/render/field2/fx2.ts, src/render/valley/effect-combat.ts, src/core2/scenarios/range.ts
Change: src/render/field2/fx2.ts
Do:     1. Add the fire effect for "carbine": flash size and length, a tracer every third round, case ejection, model kick and a small camera kick. 2. Scale all four by the weapon's damage and noise; with reduce motion there is no camera kick. 3. Register the watch-scenario "range:carbine" in src/web/scenes.ts: the soldier fires at a dummy at 35 m; the camera stands 4 m to his right; the world steps once every four frames, so six seconds of clip show 1.5 s of firing.
Check:  WATCH: npm run watch -- range:carbine 6; on the contact sheet at least three frames show a flash at the muzzle, at least two show a tracer between muzzle and target, a case is seen beside the soldier, and the weapon is higher in a firing frame than in a resting one
Expect: Flash, tracer, case and kick each seen.
If stuck: The flash must sit on the model's muzzle mount point in every stance.
Criteria: D2.1

### S031.18  Animate its reload   [MAX] [T5]
Goal:   The soldier visibly reloads the Commando Carbine 5.56 in the time the rules take: 2.0 s.
Read:   src/render/field2/soldier.ts, src/render/valley/movement.ts, src/core2/reload.ts
Change: src/render/field2/soldier.ts
Do:     1. Add a reload animation for "carbine": magazine out, magazine in, charge. 2. Drive it from the reload state in the rules so cancelling stops it at once; scale it to the reload time, never a fixed clip. 3. Register the watch-scenario "reload:carbine" in src/web/scenes.ts: he starts with three rounds in the gun, fires dry, reloads, fires again, first crouched then prone, with automatic reload on and a dummy 5 m away.
Check:  WATCH: npm run watch -- reload:carbine 8; the off hand leaves the weapon and returns, the first shot after the reload comes in the frame after the hand returns and not before, and both the crouched and the prone reload are shown
Expect: Hand leaves and returns; firing resumes only after; both stances shown.
If stuck: Never play a fixed-length clip: scale it to the reload time.

### S031.19  Draw its icon on the HUD   [MAX] [T5]
Goal:   The weapon bar shows a recognisable icon for the Commando Carbine 5.56 with its calibre and rounds.
Read:   src/render/hud2.ts, src/app2/hud2.ts
Change: src/render/hud2.ts, src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud2: weapon bar shows carbine" and make it pass: with the Commando Carbine 5.56 in hand the HUD view gives icon id "carbine", the label 5.56 and magazine / reserve; the icon table has a drawing for "carbine". 2. Draw the icon "carbine" as a side silhouette in the same style as the others. 3. Register the see-scene "icons:carbine" in src/web/scenes.ts: the weapon bar with the Commando Carbine 5.56 in hand, and below it one row of every weapon icon drawn so far, each with its id written under it, all in one colour.
Check:  SEE: npm run see -- icons:carbine; the weapon bar shows an icon, the text 5.56 and two numbers; in the row the icon labelled carbine is a side view of a gun, and no other icon in the row has the same outline
Expect: Bar complete; the icon reads as a gun; no two outlines alike.
If stuck: The icon must differ from the others when printed in one colour.
Criteria: D1.4

### S031.20  Test it in an enemy's hands   [STD] [T1]
Goal:   A test proves an enemy firing the Commando Carbine 5.56 uses the same accuracy rule with his skill: a skill 0.6 man hits a standing soldier at 35 m 43% of the time.
Read:   src/core2/ai/combat.ts, src/core2/aim.ts
Change: test/core2/weapons/carbine.test.ts
Do:     1. Write the test "carbine: in enemy hands". 2. Give a foe with skill 0.6 the Commando Carbine 5.56; stand a soldier dummy in the open at 35 m. 3. Over 400 shots assert his hit rate is within 0.05 of 0.43. 4. Assert his first shot waited his reaction time after he became aware.
Check:  npm run test:one -- "carbine: in enemy hands"
Expect: 1 pass, 0 fail
If stuck: Enemy damage is multiplied by the difficulty table; accuracy is not.

### S031.21  Write its words in three languages   [STD] [T1]
Goal:   The Commando Carbine 5.56 has a name, a one-line description and a use tip in Hinglish, Hindi and English, each short enough for its card.
Read:   docs/v2/weapon-carbine.md, src/core/data/strings.ts
Change: test/app2/strings2.test.ts
Do:     1. Write the test "strings2: weapon carbine". 2. Add weapon.carbine.name, weapon.carbine.line and weapon.carbine.tip in three languages to the strings register; the tip says when to use it, from its role line. 3. Assert all nine entries are non-empty, the name is 24 characters or fewer, line and tip 70 or fewer.
Check:  npm run test:one -- "strings2: weapon carbine"
Expect: 1 pass, 0 fail
If stuck: Count characters with the spread operator so Hindi marks count properly.

### S031.22  Measure it on the firing range   [STD] [T2]
Goal:   The firing-range tool measures the Commando Carbine 5.56's hit rate at five distances within 10% of what the accuracy rule predicts.
Read:   tools/range2.ts, docs/v2/ACCURACY.md, src/core2/aim.ts
Change: docs/asbuilt/gun-carbine.md
Do:     1. Run node tools/range2.ts carbine --check. 2. Paste the printed table into docs/asbuilt/gun-carbine.md under the heading Measured. 3. If a row is outside 10%, find whether the rule or the dice is wrong (src/core2/aim.ts) before touching any number.
Check:  node tools/range2.ts carbine --check
Expect: Exit code 0; five rows inside 10%.
If stuck: A failure here after the earlier tests passed usually means bloom is applied twice.

### S031.23  Teach the test player to use it   [MAX] [T1]
Goal:   The test player holds the Commando Carbine 5.56 when the target is in its band and changes to another carried weapon when that one would kill faster.
Read:   src/core2/bot2.ts, src/core2/slots.ts, src/core2/aim.ts
Change: src/core2/bot2.ts, test/core2/bot2.test.ts
Do:     1. Write the test "bot2: knows the carbine". 2. Give bot2 the Commando Carbine 5.56 and a pistol: with a target at 35 m assert it holds the Commando Carbine 5.56. 3. With the magazine empty and a target at 8 m assert it draws the pistol instead of reloading in the open. 4. As the rule, compare each carried weapon's expected time to kill at the target's distance, from the weapon table.
Check:  npm run test:one -- "bot2: knows the carbine"
Expect: 1 pass, 0 fail
If stuck: The bot reads the same tables as the rules; no numbers of its own.

### S031.24  Count its kills   [STD] [T1]
Goal:   A test proves kills, shots and hits with the Commando Carbine 5.56 are counted under its own name for the result screen and for mastery.
Read:   src/core2/damage.ts, src/core2/fire.ts, src/core2/types.ts
Change: test/core2/weapons/carbine.test.ts, src/core2/damage.ts, src/core2/fire.ts
Do:     1. Write the test "carbine: its kills are counted". 2. Kill three dummies with the Commando Carbine 5.56 and one with the khukri. 3. Assert the world's statistics show 3 kills and the true numbers of shots fired and hits under "carbine", and 1 kill under "khukri". 4. Count from shot, hit and kill events; if the statistics do not exist yet, add them to the world as a record keyed by weapon id.
Check:  npm run test:one -- "carbine: its kills are counted"
Expect: 1 pass, 0 fail
If stuck: Count from kill events, not from health reaching zero in two places.

### S031.25  Phase gate: Hathiyaar: Commando Carbine 5.56   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S031/spec.md, specs/S031/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S031/tasks.md, docs/v2/SCORE.md, specs/S031/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
