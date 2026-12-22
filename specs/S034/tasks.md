# S034 Hathiyaar: Sher Nazar .338: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S034.01 [STD] [T1] Test its numbers against the table
- [ ] S034.02 [STD] [T1] Test hit chance at three distances
- [ ] S034.03 [STD] [T1] Test its firing rhythm
- [ ] S034.04 [STD] [T1] Test time to kill at its own range
- [ ] S034.05 [STD] [T1] Test its reload
- [ ] S034.06 [STD] [T1] Test what it takes and carries
- [ ] S034.07 [STD] [T1] Test how it handles
- [ ] S034.08 [STD] [T1] Test how far it is heard
- [ ] S034.09 [STD] [T1] Test its fire modes
- [ ] S034.10 [STD] [T1] Test what it shoots through
- [ ] S034.11 [STD] [T1] Test its head hits
- [ ] S034.12 [MAX] [T1] Test its own trick: one round for anyone but the Bhaari
- [ ] S034.13 [MAX] [T5] Finish its 3D model
- [ ] S034.14 [MAX] [T5] Show it held and slung
- [ ] S034.15 [MAX] [T5] Make its firing sound
- [ ] S034.16 [STD] [T5] Make its second sounds
- [ ] S034.17 [MAX] [T5] Add flash, tracer and kick
- [ ] S034.18 [MAX] [T5] Animate its reload
- [ ] S034.19 [MAX] [T5] Draw its icon on the HUD
- [ ] S034.20 [STD] [T1] Test it in an enemy's hands
- [ ] S034.21 [STD] [T1] Write its words in three languages
- [ ] S034.22 [STD] [T2] Measure it on the firing range
- [ ] S034.23 [MAX] [T1] Teach the test player to use it
- [ ] S034.24 [STD] [T1] Count its kills
- [ ] S034.25 [STD] [T2] Phase gate: Hathiyaar: Sher Nazar .338

### S034.01  Test its numbers against the table   [STD] [T1]
Goal:   A test proves the Sher Nazar .338 in code has the design numbers: magazine 5, damage 220, accuracy 0.9, settle 1.6 s, reload 0.9 s, noise 110 m.
Read:   design2/weapons.json, src/core2/data/weapons.ts
Change: test/core2/weapons/sniper.test.ts, src/core2/data/weapons.ts
Do:     1. Write the test "sniper: numbers match design". 2. In the test read the row with id "sniper" from design2/weapons.json and the record the typed table in src/core2/data/weapons.ts gives for it. 3. Assert every field is equal: mag, dmg, rpm, burst, acc, r_opt, r_max, settle, reload, bloom, recover, move, fire_at, noise, weight, head, pen, modes, sight. 4. If a field differs, correct the typed table, never the JSON.
Check:  npm run test:one -- "sniper: numbers match design"
Expect: 1 pass, 0 fail
If stuck: Only the test reads the JSON; src/core2 never imports it.
Criteria: D2.3

### S034.02  Test hit chance at three distances   [STD] [T1]
Goal:   A test proves the Sher Nazar .338's hit chance, crouched and still at an exposed target with no bloom, is 0.95 at 160 m, 0.70 at 240 m and 0.36 at 320 m.
Read:   docs/v2/ACCURACY.md, src/core2/aim.ts
Change: test/core2/weapons/sniper.test.ts
Do:     1. Write the test "sniper: hit chance by distance". 2. Call the hit-chance function in src/core2/aim.ts for the three distances with stance crouched (x1.15), still, bloom 0, target exposed. 3. Assert 0.95, 0.70 and 0.36 to two decimals, and 0 at 369 m.
Check:  npm run test:one -- "sniper: hit chance by distance"
Expect: 1 pass, 0 fail
If stuck: The chance is clamped to 0.95 at the top.

### S034.03  Test its firing rhythm   [STD] [T1]
Goal:   A test proves the Sher Nazar .338 fires 1 round(s) then pauses 1.8 s: 3 shots in six seconds at a close target, give or take one.
Read:   src/core2/fire.ts, src/core2/scenarios/range.ts
Change: test/core2/weapons/sniper.test.ts
Do:     1. Write the test "sniper: firing rhythm". 2. On the range scenario put a dummy that cannot die (health 100000) at 80 m, soldier crouched, fastest mode, auto-reload off. 3. Step 180 ticks counted from the first shot event: assert 2 to 4 shots. 4. It fires one round at a time: assert the gap between shots is 1.8 s, give or take one tick.
Check:  npm run test:one -- "sniper: firing rhythm"
Expect: 1 pass, 0 fail
If stuck: The first shot waits for the settle time; start counting at the first shot.

### S034.04  Test time to kill at its own range   [STD] [T1]
Goal:   A test proves the Sher Nazar .338 needs about 1.7 s for a 100-health, vest-1 dummy at 160 m, and is faster there than Nishanchi Rifle 7.62.
Read:   src/core2/fire.ts, src/core2/damage.ts, src/core2/scenarios/range.ts
Change: test/core2/weapons/sniper.test.ts
Do:     1. Write the test "sniper: time to kill at its band". 2. On 20 seeds, time from first sight to death of a standing dummy (100 health, vest 1) at 160 m, soldier crouched and still. 3. Assert the median is within 30% of 1.7 s. 4. Run the same for dmr at 160 m and assert each median is longer.
Check:  npm run test:one -- "sniper: time to kill at its band"
Expect: 1 pass, 0 fail
If stuck: A dummy does not shoot back or move; AI is not part of this test.
Criteria: D1.2

### S034.05  Test its reload   [STD] [T1]
Goal:   A test proves the Sher Nazar .338 reloads in 0.9 s a round, and that a roll keeps the rounds already loaded.
Read:   src/core2/reload.ts
Change: test/core2/weapons/sniper.test.ts
Do:     1. Write the test "sniper: reload". 2. Empty it, reload: assert one round is added every 0.9 s and that firing between rounds works. 3. Start a reload and roll after two rounds: assert those two stay loaded. 4. Assert the reserve fell by exactly what went into the weapon.
Check:  npm run test:one -- "sniper: reload"
Expect: 1 pass, 0 fail
If stuck: Reserve ammunition must fall by exactly what went into the weapon.

### S034.06  Test what it takes and carries   [STD] [T1]
Goal:   A test proves the Sher Nazar .338 accepts only .338 rounds, that 20 of them can be carried, and that each weighs 1.5.
Read:   src/core2/ammo.ts, design2/ammo.json
Change: test/core2/weapons/sniper.test.ts
Do:     1. Write the test "sniper: takes only .338". 2. Try to load each of the seven calibres: assert only .338 is accepted. 3. Assert the carry limit for .338 is 20 rounds and one round weighs 1.5. 4. Ammunition types (AP, subsonic and the rest) are tested in phase 37; do not test them here.
Check:  npm run test:one -- "sniper: takes only .338"
Expect: 1 pass, 0 fail
If stuck: Calibre names are the keys of "calibres" in design2/ammo.json.

### S034.07  Test how it handles   [STD] [T1]
Goal:   A test proves the Sher Nazar .338 settles for 1.6 s before a first shot, will not fire under a hit chance of 0.7, and keeps 0.3 of its accuracy when walking; and that it never picks a target beyond its sight limit of 220 m.
Read:   src/core2/aim.ts, src/core2/fire.ts, docs/v2/VIEW.md
Change: test/core2/weapons/sniper.test.ts
Do:     1. Write the test "sniper: handling". 2. A new target appears at 160 m: assert the first shot leaves 1.6 s later, to the nearest tick. 3. Move the target out 1 m at a time until the chance is under 0.7: assert no shot in 3 s there. Turn goli roko on at close range: assert no shot. 4. Assert the walking factor is 0.3 and the running factor 0.15; sprinting never fires. 5. Assert its sight limit is 220 m (x4): a standing foe at 225 m in the open is never picked as a target, and one at 215 m is.
Check:  npm run test:one -- "sniper: handling"
Expect: 1 pass, 0 fail
If stuck: The sight limit bounds target choice only, never the hit-chance function.

### S034.08  Test how far it is heard   [STD] [T1]
Goal:   A test proves a shot from the Sher Nazar .338 is heard at 107 m and not at 113 m.
Read:   src/core2/noise.ts, src/core2/ai/senses.ts
Change: test/core2/weapons/sniper.test.ts
Do:     1. Write the test "sniper: noise". 2. Place idle foes at 107 m and 113 m behind walls, and a dummy 5 m ahead to fire at; fire once. 3. Assert the nearer foe holds a "heard at" memory of the shooter's position and the farther one holds none. 4. The suppressor is tested in phase 36; do not test it here.
Check:  npm run test:one -- "sniper: noise"
Expect: 1 pass, 0 fail
If stuck: Walls block sight, not sound, in this rule.

### S034.09  Test its fire modes   [STD] [T1]
Goal:   A test proves the Sher Nazar .338 has exactly these fire modes: single.
Read:   src/core2/fire.ts, src/core2/types.ts
Change: test/core2/weapons/sniper.test.ts
Do:     1. Write the test "sniper: fire modes". 2. Assert the gun's mode list is single. Send Input2.mode for a mode it lacks: assert the gun's mode is unchanged. 3. Assert it fires one round per trigger cycle whatever mode is asked.
Check:  npm run test:one -- "sniper: fire modes"
Expect: 1 pass, 0 fail
If stuck: Phase 5 applies Input2.mode to the held gun; the mode belongs to the weapon instance.

### S034.10  Test what it shoots through   [STD] [T1]
Goal:   A test proves the Sher Nazar .338, penetration class 3, passes wood, tin, ice, thin wall and steel at half damage, and never passes sandbag, stone or earth.
Read:   src/core2/damage.ts, design2/cover.json, src/core2/fire.ts, src/core2/los.ts
Change: test/core2/weapons/sniper.test.ts
Do:     1. Write the test "sniper: penetration". 2. Automatic fire never shoots at a man it cannot see, so test the rule itself: for each cover material call the function that resolves a shot crossing cover (src/core2/damage.ts, phase 7) with this weapon, a body hit, and cover that cannot break. 3. Assert the damage that reaches a man behind it is 110 for the materials this class passes and 0 for the rest. 4. Then one case in play: a foe peeking over wooden low cover, hit on the part behind the wood: assert that hit does 110.
Check:  npm run test:one -- "sniper: penetration"
Expect: 1 pass, 0 fail
If stuck: Material classes are in design2/cover.json under "materials".

### S034.11  Test its head hits   [STD] [T1]
Goal:   A test proves 35% of the Sher Nazar .338's hits are head hits, rising to 52% when the soldier is still, because of its built-in 4x sight.
Read:   src/core2/damage.ts, docs/v2/ACCURACY.md
Change: test/core2/weapons/sniper.test.ts
Do:     1. Write the test "sniper: head hits". 2. Over 4,000 seeded hits at 160 m while walking assert the head share is within 2.5 points of 35%. 3. Mark the soldier still: assert the share is within 3 points of 52% (4x sight: head chance x1.5 when still). 4. Assert a head hit does 2.2 times the damage before any helmet.
Check:  npm run test:one -- "sniper: head hits"
Expect: 1 pass, 0 fail
If stuck: Use the seeded dice of the rules, not a random source of your own.

### S034.12  Test its own trick: one round for anyone but the Bhaari   [MAX] [T1]
Goal:   A test proves the Sher Nazar .338 one round for anyone but the Bhaari.
Read:   src/core2/fire.ts, src/core2/damage.ts, docs/v2/weapon-sniper.md
Change: test/core2/weapons/sniper.test.ts, src/core2/fire.ts, src/core2/damage.ts
Do:     1. Write the test "sniper: one round for anyone but the Bhaari". 2. Assert one body hit (220) kills a dummy with 130 health and vest 2, and one with 110 health and vest 2. 3. Assert a dummy with 420 health and vest 3 survives a body hit, and that the round passes a steel wreck at half damage. 4. If the rules cannot express this yet, add the smallest rule that does, with no effect on other weapons.
Check:  npm run test:one -- "sniper: one round for anyone but the Bhaari"
Expect: 1 pass, 0 fail
If stuck: This is what makes the weapon itself; do not weaken the numbers to pass.

### S034.13  Finish its 3D model   [MAX] [T5]
Goal:   The Sher Nazar .338's 3D model, first made in phase 18, has its final shape and shows where attachments go.
Read:   docs/v2/weapon-sniper.md, src/render/field2/weapons.ts
Change: src/render/field2/weapons.ts
Do:     1. Bring the model "sniper" in src/render/field2/weapons.ts to its final shape from simple shapes, under 400 triangles, true to its class: A bolt, a breath, a boom that rolls down the valley. 2. Give it named mount points for its slots: muzzle, sight, bipod. 3. Register the see-scene "weapon:sniper" in src/web/scenes.ts: left, the model alone with each mount point drawn as a small marker; right, the model beside the INSAS at the same scale.
Check:  SEE: npm run see -- weapon:sniper; the picture has a left and a right view; on the left model each of these parts can be pointed at: a very long barrel, a scope and a bipod; exactly 3 mount markers are drawn on it; and on the right two different weapons stand side by side
Expect: Two views; every named part present; the marker count holds.
If stuck: Judge it at the size it has in play, not zoomed in.
Criteria: D1.4

### S034.14  Show it held and slung   [MAX] [T5]
Goal:   The soldier holds the Sher Nazar .338 correctly standing, crouched and prone, and carries it slung when it is not in his hands.
Read:   src/render/field2/soldier.ts, src/render/field2/weapons.ts
Change: src/render/field2/soldier.ts
Do:     1. Set hand and shoulder positions for "sniper" in the three stances. 2. Show it on the back or hip when it is the weapon not in use. 3. Register the see-scene "soldier:sniper" in src/web/scenes.ts with four views side by side: stand, crouch, prone, slung.
Check:  SEE: npm run see -- soldier:sniper; four views are present, in the first three both hands touch the weapon and the muzzle points the way he faces, and in the fourth the weapon sits on his back or hip without passing through the pack
Expect: Four views; no hand floating; no clipping.
If stuck: Prone is where hands usually miss: check it first.

### S034.15  Make its firing sound   [MAX] [T5]
Goal:   The Sher Nazar .338 has its own firing sound that fits this description: A bolt, a breath, a boom that rolls down the valley.
Read:   src/audio/sfx.ts, docs/v2/weapon-sniper.md, src/audio/guns.ts
Change: src/audio/guns.ts
Do:     1. Add a three-layer recipe (crack, body, tail) to src/audio/guns.ts. 2. Tune "sniper" to its description and its noise number (110 m): louder weapons get a longer tail. 3. Register the hear-cue "gun:sniper" in src/web/cues.ts: three single shots half a second apart, then its natural burst, then the guns of earlier phases one shot each for comparison.
Check:  HEAR: npm run hear -- gun:sniper; three separate shots then a burst are heard, each shot has a sharp start and a tail that dies away, and its shot differs in pitch or length from every earlier gun played after it
Expect: Shots, burst and comparison heard as described.
If stuck: If two guns sound alike, change the body layer's pitch, not the volume.
Criteria: D2.1

### S034.16  Make its second sounds   [STD] [T5]
Goal:   The Sher Nazar .338 has a suppressed shot, a reload sound in stages lasting 0.9 s and an empty click.
Read:   src/audio/guns.ts, design2/weapons.json
Change: src/audio/guns.ts
Do:     1. Add "gun:sniper:quiet": the same weapon through a suppressor, about a quarter as loud, no crack. Phase 36 will play it. 2. Add "gun:sniper:reload" with a sound for each stage (one shell or round at a time), 0.9 s long in all, and "gun:sniper:empty". 3. Register the hear-cue "gun:sniper:extras" in src/web/cues.ts: it plays them in order with half-second gaps.
Check:  HEAR: npm run hear -- gun:sniper:extras; a shot clearly quieter than the normal one with no crack, then single loading sounds one after another, then one short dry click
Expect: All sounds present, in that order.
If stuck: The reload's length must equal the reload time in the table.

### S034.17  Add flash, tracer and kick   [MAX] [T5]
Goal:   Firing the Sher Nazar .338 shows its own muzzle flash, tracer, spent case and kick, sized to the weapon.
Read:   src/render/field2/fx2.ts, src/render/valley/effect-combat.ts, src/core2/scenarios/range.ts
Change: src/render/field2/fx2.ts
Do:     1. Add the fire effect for "sniper": flash size and length, a tracer every shot, case ejection, model kick and a small camera kick. 2. Scale all four by the weapon's damage and noise; with reduce motion there is no camera kick. 3. Register the watch-scenario "range:sniper" in src/web/scenes.ts: the soldier fires at a dummy at 160 m; the camera stands 4 m to his right; the world steps once every four frames, so six seconds of clip show 1.5 s of firing.
Check:  WATCH: npm run watch -- range:sniper 6; on the contact sheet at least three frames show a flash at the muzzle, at least two show a tracer between muzzle and target, a case is seen beside the soldier, and the weapon is higher in a firing frame than in a resting one
Expect: Flash, tracer, case and kick each seen.
If stuck: The flash must sit on the model's muzzle mount point in every stance.
Criteria: D2.1

### S034.18  Animate its reload   [MAX] [T5]
Goal:   The soldier visibly reloads the Sher Nazar .338 in the time the rules take: 0.9 s a round.
Read:   src/render/field2/soldier.ts, src/render/valley/movement.ts, src/core2/reload.ts
Change: src/render/field2/soldier.ts
Do:     1. Add a reload animation for "sniper": one hand feeds rounds one at a time. 2. Drive it from the reload state in the rules so cancelling stops it at once; scale it to the reload time, never a fixed clip. 3. Register the watch-scenario "reload:sniper" in src/web/scenes.ts: he starts with one round in the gun, fires it, loads two rounds, fires again, first crouched then prone, with automatic reload on and a dummy 5 m away.
Check:  WATCH: npm run watch -- reload:sniper 12; the off hand leaves the weapon and returns, the first shot after the reload comes in the frame after the hand returns and not before, and both the crouched and the prone reload are shown
Expect: Hand leaves and returns; firing resumes only after; both stances shown.
If stuck: Never play a fixed-length clip: scale it to the reload time.

### S034.19  Draw its icon on the HUD   [MAX] [T5]
Goal:   The weapon bar shows a recognisable icon for the Sher Nazar .338 with its calibre and rounds.
Read:   src/render/hud2.ts, src/app2/hud2.ts
Change: src/render/hud2.ts, src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud2: weapon bar shows sniper" and make it pass: with the Sher Nazar .338 in hand the HUD view gives icon id "sniper", the label .338 and magazine / reserve; the icon table has a drawing for "sniper". 2. Draw the icon "sniper" as a side silhouette in the same style as the others. 3. Register the see-scene "icons:sniper" in src/web/scenes.ts: the weapon bar with the Sher Nazar .338 in hand, and below it one row of every weapon icon drawn so far, each with its id written under it, all in one colour.
Check:  SEE: npm run see -- icons:sniper; the weapon bar shows an icon, the text .338 and two numbers; in the row the icon labelled sniper is a side view of a gun, and no other icon in the row has the same outline
Expect: Bar complete; the icon reads as a gun; no two outlines alike.
If stuck: The icon must differ from the others when printed in one colour.
Criteria: D1.4

### S034.20  Test it in an enemy's hands   [STD] [T1]
Goal:   A test proves an enemy firing the Sher Nazar .338 uses the same accuracy rule with his skill: a skill 0.6 man hits a standing soldier at 160 m 54% of the time.
Read:   src/core2/ai/combat.ts, src/core2/aim.ts
Change: test/core2/weapons/sniper.test.ts
Do:     1. Write the test "sniper: in enemy hands". 2. Give a foe with skill 0.6 the Sher Nazar .338; stand a soldier dummy in the open at 160 m. 3. Over 400 shots assert his hit rate is within 0.05 of 0.54. 4. Assert his first shot waited his reaction time after he became aware.
Check:  npm run test:one -- "sniper: in enemy hands"
Expect: 1 pass, 0 fail
If stuck: Enemy damage is multiplied by the difficulty table; accuracy is not.

### S034.21  Write its words in three languages   [STD] [T1]
Goal:   The Sher Nazar .338 has a name, a one-line description and a use tip in Hinglish, Hindi and English, each short enough for its card.
Read:   docs/v2/weapon-sniper.md, src/core/data/strings.ts
Change: test/app2/strings2.test.ts
Do:     1. Write the test "strings2: weapon sniper". 2. Add weapon.sniper.name, weapon.sniper.line and weapon.sniper.tip in three languages to the strings register; the tip says when to use it, from its role line. 3. Assert all nine entries are non-empty, the name is 24 characters or fewer, line and tip 70 or fewer.
Check:  npm run test:one -- "strings2: weapon sniper"
Expect: 1 pass, 0 fail
If stuck: Count characters with the spread operator so Hindi marks count properly.

### S034.22  Measure it on the firing range   [STD] [T2]
Goal:   The firing-range tool measures the Sher Nazar .338's hit rate at five distances within 10% of what the accuracy rule predicts.
Read:   tools/range2.ts, docs/v2/ACCURACY.md, src/core2/aim.ts
Change: docs/asbuilt/gun-sniper.md
Do:     1. Run node tools/range2.ts sniper --check. 2. Paste the printed table into docs/asbuilt/gun-sniper.md under the heading Measured. 3. If a row is outside 10%, find whether the rule or the dice is wrong (src/core2/aim.ts) before touching any number.
Check:  node tools/range2.ts sniper --check
Expect: Exit code 0; five rows inside 10%.
If stuck: A failure here after the earlier tests passed usually means bloom is applied twice.

### S034.23  Teach the test player to use it   [MAX] [T1]
Goal:   The test player holds the Sher Nazar .338 when the target is in its band and changes to another carried weapon when that one would kill faster.
Read:   src/core2/bot2.ts, src/core2/slots.ts, src/core2/aim.ts
Change: src/core2/bot2.ts, test/core2/bot2.test.ts
Do:     1. Write the test "bot2: knows the sniper". 2. Give bot2 the Sher Nazar .338 and a pistol: with a target at 160 m assert it holds the Sher Nazar .338. 3. With the magazine empty and a target at 8 m assert it draws the pistol instead of reloading in the open. 4. As the rule, compare each carried weapon's expected time to kill at the target's distance, from the weapon table.
Check:  npm run test:one -- "bot2: knows the sniper"
Expect: 1 pass, 0 fail
If stuck: The bot reads the same tables as the rules; no numbers of its own.

### S034.24  Count its kills   [STD] [T1]
Goal:   A test proves kills, shots and hits with the Sher Nazar .338 are counted under its own name for the result screen and for mastery.
Read:   src/core2/damage.ts, src/core2/fire.ts, src/core2/types.ts
Change: test/core2/weapons/sniper.test.ts, src/core2/damage.ts, src/core2/fire.ts
Do:     1. Write the test "sniper: its kills are counted". 2. Kill three dummies with the Sher Nazar .338 and one with the khukri. 3. Assert the world's statistics show 3 kills and the true numbers of shots fired and hits under "sniper", and 1 kill under "khukri". 4. Count from shot, hit and kill events; if the statistics do not exist yet, add them to the world as a record keyed by weapon id.
Check:  npm run test:one -- "sniper: its kills are counted"
Expect: 1 pass, 0 fail
If stuck: Count from kill events, not from health reaching zero in two places.

### S034.25  Phase gate: Hathiyaar: Sher Nazar .338   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S034/spec.md, specs/S034/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S034/tasks.md, docs/v2/SCORE.md, specs/S034/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
