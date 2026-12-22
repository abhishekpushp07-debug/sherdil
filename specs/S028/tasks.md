# S028 Hathiyaar: 12-bore Pump: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S028.01 [STD] [T1] Test its numbers against the table
- [ ] S028.02 [STD] [T1] Test hit chance at three distances
- [ ] S028.03 [STD] [T1] Test its firing rhythm
- [ ] S028.04 [STD] [T1] Test time to kill at its own range
- [ ] S028.05 [STD] [T1] Test its reload
- [ ] S028.06 [STD] [T1] Test what it takes and carries
- [ ] S028.07 [STD] [T1] Test how it handles
- [ ] S028.08 [STD] [T1] Test how far it is heard
- [ ] S028.09 [STD] [T1] Test its fire modes
- [ ] S028.10 [STD] [T1] Test what it shoots through
- [ ] S028.11 [STD] [T1] Test its head hits
- [ ] S028.12 [MAX] [T1] Test its own trick: nine pellets and a shove
- [ ] S028.13 [MAX] [T5] Finish its 3D model
- [ ] S028.14 [MAX] [T5] Show it held and slung
- [ ] S028.15 [MAX] [T5] Make its firing sound
- [ ] S028.16 [STD] [T5] Make its second sounds
- [ ] S028.17 [MAX] [T5] Add flash, tracer and kick
- [ ] S028.18 [MAX] [T5] Animate its reload
- [ ] S028.19 [MAX] [T5] Draw its icon on the HUD
- [ ] S028.20 [STD] [T1] Test it in an enemy's hands
- [ ] S028.21 [STD] [T1] Write its words in three languages
- [ ] S028.22 [STD] [T2] Measure it on the firing range
- [ ] S028.23 [MAX] [T1] Teach the test player to use it
- [ ] S028.24 [STD] [T1] Count its kills
- [ ] S028.25 [STD] [T2] Phase gate: Hathiyaar: 12-bore Pump

### S028.01  Test its numbers against the table   [STD] [T1]
Goal:   A test proves the 12-bore Pump in code has the design numbers: magazine 5, damage 145, accuracy 0.92, settle 0.25 s, reload 0.55 s, noise 75 m.
Read:   design2/weapons.json, src/core2/data/weapons.ts
Change: test/core2/weapons/shotgun.test.ts, src/core2/data/weapons.ts
Do:     1. Write the test "shotgun: numbers match design". 2. In the test read the row with id "shotgun" from design2/weapons.json and the record the typed table in src/core2/data/weapons.ts gives for it. 3. Assert every field is equal: mag, dmg, rpm, burst, acc, r_opt, r_max, settle, reload, bloom, recover, move, fire_at, noise, weight, head, pen, modes, sight. 4. If a field differs, correct the typed table, never the JSON.
Check:  npm run test:one -- "shotgun: numbers match design"
Expect: 1 pass, 0 fail
If stuck: Only the test reads the JSON; src/core2 never imports it.
Criteria: D2.3

### S028.02  Test hit chance at three distances   [STD] [T1]
Goal:   A test proves the 12-bore Pump's hit chance, crouched and still at an exposed target with no bloom, is 0.95 at 6 m, 0.71 at 11 m and 0.37 at 16 m.
Read:   docs/v2/ACCURACY.md, src/core2/aim.ts
Change: test/core2/weapons/shotgun.test.ts
Do:     1. Write the test "shotgun: hit chance by distance". 2. Call the hit-chance function in src/core2/aim.ts for the three distances with stance crouched (x1.15), still, bloom 0, target exposed. 3. Assert 0.95, 0.71 and 0.37 to two decimals, and 0 at 19 m.
Check:  npm run test:one -- "shotgun: hit chance by distance"
Expect: 1 pass, 0 fail
If stuck: The chance is clamped to 0.95 at the top.

### S028.03  Test its firing rhythm   [STD] [T1]
Goal:   A test proves the 12-bore Pump fires 1 round(s) then pauses 0.8 s: 5 shots in six seconds at a close target, give or take one.
Read:   src/core2/fire.ts, src/core2/scenarios/range.ts
Change: test/core2/weapons/shotgun.test.ts
Do:     1. Write the test "shotgun: firing rhythm". 2. On the range scenario put a dummy that cannot die (health 100000) at 3 m, soldier crouched, fastest mode, auto-reload off. 3. Step 180 ticks counted from the first shot event: assert 4 to 6 shots. 4. It fires one round at a time: assert the gap between shots is 0.8 s, give or take one tick.
Check:  npm run test:one -- "shotgun: firing rhythm"
Expect: 1 pass, 0 fail
If stuck: The first shot waits for the settle time; start counting at the first shot.

### S028.04  Test time to kill at its own range   [STD] [T1]
Goal:   A test proves the 12-bore Pump needs about 0.3 s for a 100-health, vest-1 dummy at 6 m, and is faster there than 9 mm Pistol, Carbine 9 mm.
Read:   src/core2/fire.ts, src/core2/damage.ts, src/core2/scenarios/range.ts
Change: test/core2/weapons/shotgun.test.ts
Do:     1. Write the test "shotgun: time to kill at its band". 2. On 20 seeds, time from first sight to death of a standing dummy (100 health, vest 1) at 6 m, soldier crouched and still. 3. Assert the median is within 30% of 0.3 s. 4. Run the same for pistol, smg at 6 m and assert each median is longer.
Check:  npm run test:one -- "shotgun: time to kill at its band"
Expect: 1 pass, 0 fail
If stuck: A dummy does not shoot back or move; AI is not part of this test.
Criteria: D1.2

### S028.05  Test its reload   [STD] [T1]
Goal:   A test proves the 12-bore Pump reloads in 0.55 s a round, and that a roll keeps the rounds already loaded.
Read:   src/core2/reload.ts
Change: test/core2/weapons/shotgun.test.ts
Do:     1. Write the test "shotgun: reload". 2. Empty it, reload: assert one round is added every 0.55 s and that firing between rounds works. 3. Start a reload and roll after two rounds: assert those two stay loaded. 4. Assert the reserve fell by exactly what went into the weapon.
Check:  npm run test:one -- "shotgun: reload"
Expect: 1 pass, 0 fail
If stuck: Reserve ammunition must fall by exactly what went into the weapon.

### S028.06  Test what it takes and carries   [STD] [T1]
Goal:   A test proves the 12-bore Pump accepts only 12b rounds, that 30 of them can be carried, and that each weighs 1.2.
Read:   src/core2/ammo.ts, design2/ammo.json
Change: test/core2/weapons/shotgun.test.ts
Do:     1. Write the test "shotgun: takes only 12b". 2. Try to load each of the seven calibres: assert only 12b is accepted. 3. Assert the carry limit for 12b is 30 rounds and one round weighs 1.2. 4. Ammunition types (AP, subsonic and the rest) are tested in phase 37; do not test them here.
Check:  npm run test:one -- "shotgun: takes only 12b"
Expect: 1 pass, 0 fail
If stuck: Calibre names are the keys of "calibres" in design2/ammo.json.

### S028.07  Test how it handles   [STD] [T1]
Goal:   A test proves the 12-bore Pump settles for 0.25 s before a first shot, will not fire under a hit chance of 0.45, and keeps 0.9 of its accuracy when walking.
Read:   src/core2/aim.ts, src/core2/fire.ts, docs/v2/VIEW.md
Change: test/core2/weapons/shotgun.test.ts
Do:     1. Write the test "shotgun: handling". 2. A new target appears at 6 m: assert the first shot leaves 0.25 s later, to the nearest tick. 3. Move the target out 1 m at a time until the chance is under 0.45: assert no shot in 3 s there. Turn goli roko on at close range: assert no shot. 4. Assert the walking factor is 0.9 and the running factor 0.45; sprinting never fires.
Check:  npm run test:one -- "shotgun: handling"
Expect: 1 pass, 0 fail
If stuck: The sight limit bounds target choice only, never the hit-chance function.

### S028.08  Test how far it is heard   [STD] [T1]
Goal:   A test proves a shot from the 12-bore Pump is heard at 72 m and not at 78 m.
Read:   src/core2/noise.ts, src/core2/ai/senses.ts
Change: test/core2/weapons/shotgun.test.ts
Do:     1. Write the test "shotgun: noise". 2. Place idle foes at 72 m and 78 m behind walls, and a dummy 5 m ahead to fire at; fire once. 3. Assert the nearer foe holds a "heard at" memory of the shooter's position and the farther one holds none. 4. The suppressor is tested in phase 36; do not test it here.
Check:  npm run test:one -- "shotgun: noise"
Expect: 1 pass, 0 fail
If stuck: Walls block sight, not sound, in this rule.

### S028.09  Test its fire modes   [STD] [T1]
Goal:   A test proves the 12-bore Pump has exactly these fire modes: single.
Read:   src/core2/fire.ts, src/core2/types.ts
Change: test/core2/weapons/shotgun.test.ts
Do:     1. Write the test "shotgun: fire modes". 2. Assert the gun's mode list is single. Send Input2.mode for a mode it lacks: assert the gun's mode is unchanged. 3. Assert it fires one round per trigger cycle whatever mode is asked.
Check:  npm run test:one -- "shotgun: fire modes"
Expect: 1 pass, 0 fail
If stuck: Phase 5 applies Input2.mode to the held gun; the mode belongs to the weapon instance.

### S028.10  Test what it shoots through   [STD] [T1]
Goal:   A test proves the 12-bore Pump, penetration class 0, passes nothing, and never passes sandbag, stone or earth.
Read:   src/core2/damage.ts, design2/cover.json, src/core2/fire.ts, src/core2/los.ts
Change: test/core2/weapons/shotgun.test.ts
Do:     1. Write the test "shotgun: penetration". 2. Automatic fire never shoots at a man it cannot see, so test the rule itself: for each cover material call the function that resolves a shot crossing cover (src/core2/damage.ts, phase 7) with this weapon, a body hit, and cover that cannot break. 3. Assert the damage that reaches a man behind it is 72.5 for the materials this class passes and 0 for the rest. 4. Then one case in play: a foe peeking over wooden low cover, hit on the part behind the wood: assert that hit does 0.
Check:  npm run test:one -- "shotgun: penetration"
Expect: 1 pass, 0 fail
If stuck: Material classes are in design2/cover.json under "materials".

### S028.11  Test its head hits   [STD] [T1]
Goal:   A test proves the 12-bore Pump never scores a head hit: its pellets are spread over the body.
Read:   src/core2/damage.ts, docs/v2/ACCURACY.md
Change: test/core2/weapons/shotgun.test.ts
Do:     1. Write the test "shotgun: head hits". 2. Over 2,000 seeded hits assert zero head-hit events. 3. Assert its damage is never multiplied by 2.2.
Check:  npm run test:one -- "shotgun: head hits"
Expect: 1 pass, 0 fail
If stuck: Use the seeded dice of the rules, not a random source of your own.

### S028.12  Test its own trick: nine pellets and a shove   [MAX] [T1]
Goal:   A test proves the 12-bore Pump nine pellets and a shove.
Read:   src/core2/fire.ts, src/core2/damage.ts, docs/v2/weapon-shotgun.md
Change: test/core2/weapons/shotgun.test.ts, src/core2/fire.ts, src/core2/damage.ts
Do:     1. Write the test "shotgun: nine pellets and a shove". 2. Model nine pellets of 16.1 each, rolled one by one: at 6 m assert 7 or more land on average over 200 shots; at 16 m assert 4 or fewer. 3. Assert a hit with 5 or more pellets staggers the target for 0.4 s (no fire, no movement). 4. If the rules cannot express this yet, add the smallest rule that does, with no effect on other weapons.
Check:  npm run test:one -- "shotgun: nine pellets and a shove"
Expect: 1 pass, 0 fail
If stuck: This is what makes the weapon itself; do not weaken the numbers to pass.

### S028.13  Finish its 3D model   [MAX] [T5]
Goal:   The 12-bore Pump's 3D model, first made in phase 18, has its final shape and shows where attachments go.
Read:   docs/v2/weapon-shotgun.md, src/render/field2/weapons.ts
Change: src/render/field2/weapons.ts
Do:     1. Bring the model "shotgun" in src/render/field2/weapons.ts to its final shape from simple shapes, under 400 triangles, true to its class: Nine pellets of 16, one thump, a shove backwards. Loads one shell at a time. 2. Give it named mount points for its slots: muzzle, mag. 3. Register the see-scene "weapon:shotgun" in src/web/scenes.ts: left, the model alone with each mount point drawn as a small marker; right, the model beside the INSAS at the same scale.
Check:  SEE: npm run see -- weapon:shotgun; the picture has a left and a right view; on the left model each of these parts can be pointed at: a long barrel over a tube, and a pump; exactly 2 mount markers are drawn on it; and on the right two different weapons stand side by side
Expect: Two views; every named part present; the marker count holds.
If stuck: Judge it at the size it has in play, not zoomed in.
Criteria: D1.4

### S028.14  Show it held and slung   [MAX] [T5]
Goal:   The soldier holds the 12-bore Pump correctly standing, crouched and prone, and carries it slung when it is not in his hands.
Read:   src/render/field2/soldier.ts, src/render/field2/weapons.ts
Change: src/render/field2/soldier.ts
Do:     1. Set hand and shoulder positions for "shotgun" in the three stances. 2. Show it on the back or hip when it is the weapon not in use. 3. Register the see-scene "soldier:shotgun" in src/web/scenes.ts with four views side by side: stand, crouch, prone, slung.
Check:  SEE: npm run see -- soldier:shotgun; four views are present, in the first three both hands touch the weapon and the muzzle points the way he faces, and in the fourth the weapon sits on his back or hip without passing through the pack
Expect: Four views; no hand floating; no clipping.
If stuck: Prone is where hands usually miss: check it first.

### S028.15  Make its firing sound   [MAX] [T5]
Goal:   The 12-bore Pump has its own firing sound that fits this description: Nine pellets of 16, one thump, a shove backwards. Loads one shell at a time.
Read:   src/audio/sfx.ts, docs/v2/weapon-shotgun.md, src/audio/guns.ts
Change: src/audio/guns.ts
Do:     1. Add a three-layer recipe (crack, body, tail) to src/audio/guns.ts. 2. Tune "shotgun" to its description and its noise number (75 m): louder weapons get a longer tail. 3. Register the hear-cue "gun:shotgun" in src/web/cues.ts: three single shots half a second apart, then its natural burst, then the guns of earlier phases one shot each for comparison.
Check:  HEAR: npm run hear -- gun:shotgun; three separate shots then a burst are heard, each shot has a sharp start and a tail that dies away, and its shot differs in pitch or length from every earlier gun played after it
Expect: Shots, burst and comparison heard as described.
If stuck: If two guns sound alike, change the body layer's pitch, not the volume.
Criteria: D2.1

### S028.16  Make its second sounds   [STD] [T5]
Goal:   The 12-bore Pump has a reload sound in stages lasting 0.55 s and an empty click.
Read:   src/audio/guns.ts, design2/weapons.json
Change: src/audio/guns.ts
Do:     1. Make no suppressed version: no suppressor fits the 12-bore Pump. 2. Add "gun:shotgun:reload" with a sound for each stage (one shell or round at a time), 0.55 s long in all, and "gun:shotgun:empty". 3. Register the hear-cue "gun:shotgun:extras" in src/web/cues.ts: it plays them in order with half-second gaps.
Check:  HEAR: npm run hear -- gun:shotgun:extras; single loading sounds one after another, then one short dry click
Expect: All sounds present, in that order.
If stuck: The reload's length must equal the reload time in the table.

### S028.17  Add flash, tracer and kick   [MAX] [T5]
Goal:   Firing the 12-bore Pump shows its own muzzle flash, tracer, spent case and kick, sized to the weapon.
Read:   src/render/field2/fx2.ts, src/render/valley/effect-combat.ts, src/core2/scenarios/range.ts
Change: src/render/field2/fx2.ts
Do:     1. Add the fire effect for "shotgun": flash size and length, a tracer every shot, case ejection, model kick and a small camera kick. 2. Scale all four by the weapon's damage and noise; with reduce motion there is no camera kick. 3. Register the watch-scenario "range:shotgun" in src/web/scenes.ts: the soldier fires at a dummy at 6 m; the camera stands 4 m to his right; the world steps once every four frames, so six seconds of clip show 1.5 s of firing.
Check:  WATCH: npm run watch -- range:shotgun 6; on the contact sheet at least three frames show a flash at the muzzle, at least two show a tracer between muzzle and target, a case is seen beside the soldier, and the weapon is higher in a firing frame than in a resting one
Expect: Flash, tracer, case and kick each seen.
If stuck: The flash must sit on the model's muzzle mount point in every stance.
Criteria: D2.1

### S028.18  Animate its reload   [MAX] [T5]
Goal:   The soldier visibly reloads the 12-bore Pump in the time the rules take: 0.55 s a round.
Read:   src/render/field2/soldier.ts, src/render/valley/movement.ts, src/core2/reload.ts
Change: src/render/field2/soldier.ts
Do:     1. Add a reload animation for "shotgun": one hand feeds rounds one at a time. 2. Drive it from the reload state in the rules so cancelling stops it at once; scale it to the reload time, never a fixed clip. 3. Register the watch-scenario "reload:shotgun" in src/web/scenes.ts: he starts with one round in the gun, fires it, loads two rounds, fires again, first crouched then prone, with automatic reload on and a dummy 5 m away.
Check:  WATCH: npm run watch -- reload:shotgun 12; the off hand leaves the weapon and returns, the first shot after the reload comes in the frame after the hand returns and not before, and both the crouched and the prone reload are shown
Expect: Hand leaves and returns; firing resumes only after; both stances shown.
If stuck: Never play a fixed-length clip: scale it to the reload time.

### S028.19  Draw its icon on the HUD   [MAX] [T5]
Goal:   The weapon bar shows a recognisable icon for the 12-bore Pump with its calibre and rounds.
Read:   src/render/hud2.ts, src/app2/hud2.ts
Change: src/render/hud2.ts, src/app2/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud2: weapon bar shows shotgun" and make it pass: with the 12-bore Pump in hand the HUD view gives icon id "shotgun", the label 12b and magazine / reserve; the icon table has a drawing for "shotgun". 2. Draw the icon "shotgun" as a side silhouette in the same style as the others. 3. Register the see-scene "icons:shotgun" in src/web/scenes.ts: the weapon bar with the 12-bore Pump in hand, and below it one row of every weapon icon drawn so far, each with its id written under it, all in one colour.
Check:  SEE: npm run see -- icons:shotgun; the weapon bar shows an icon, the text 12b and two numbers; in the row the icon labelled shotgun is a side view of a gun, and no other icon in the row has the same outline
Expect: Bar complete; the icon reads as a gun; no two outlines alike.
If stuck: The icon must differ from the others when printed in one colour.
Criteria: D1.4

### S028.20  Test it in an enemy's hands   [STD] [T1]
Goal:   A test proves an enemy firing the 12-bore Pump uses the same accuracy rule with his skill: a skill 0.6 man hits a standing soldier at 6 m 55% of the time.
Read:   src/core2/ai/combat.ts, src/core2/aim.ts
Change: test/core2/weapons/shotgun.test.ts
Do:     1. Write the test "shotgun: in enemy hands". 2. Give a foe with skill 0.6 the 12-bore Pump; stand a soldier dummy in the open at 6 m. 3. Over 400 shots assert his hit rate is within 0.05 of 0.55. 4. Assert his first shot waited his reaction time after he became aware.
Check:  npm run test:one -- "shotgun: in enemy hands"
Expect: 1 pass, 0 fail
If stuck: Enemy damage is multiplied by the difficulty table; accuracy is not.

### S028.21  Write its words in three languages   [STD] [T1]
Goal:   The 12-bore Pump has a name, a one-line description and a use tip in Hinglish, Hindi and English, each short enough for its card.
Read:   docs/v2/weapon-shotgun.md, src/core/data/strings.ts
Change: test/app2/strings2.test.ts
Do:     1. Write the test "strings2: weapon shotgun". 2. Add weapon.shotgun.name, weapon.shotgun.line and weapon.shotgun.tip in three languages to the strings register; the tip says when to use it, from its role line. 3. Assert all nine entries are non-empty, the name is 24 characters or fewer, line and tip 70 or fewer.
Check:  npm run test:one -- "strings2: weapon shotgun"
Expect: 1 pass, 0 fail
If stuck: Count characters with the spread operator so Hindi marks count properly.

### S028.22  Measure it on the firing range   [STD] [T2]
Goal:   The firing-range tool measures the 12-bore Pump's hit rate at five distances within 10% of what the accuracy rule predicts.
Read:   tools/range2.ts, docs/v2/ACCURACY.md, src/core2/aim.ts
Change: docs/asbuilt/gun-shotgun.md
Do:     1. Run node tools/range2.ts shotgun --check. 2. Paste the printed table into docs/asbuilt/gun-shotgun.md under the heading Measured. 3. If a row is outside 10%, find whether the rule or the dice is wrong (src/core2/aim.ts) before touching any number.
Check:  node tools/range2.ts shotgun --check
Expect: Exit code 0; five rows inside 10%.
If stuck: A failure here after the earlier tests passed usually means bloom is applied twice.

### S028.23  Teach the test player to use it   [MAX] [T1]
Goal:   The test player holds the 12-bore Pump when the target is in its band and changes to another carried weapon when that one would kill faster.
Read:   src/core2/bot2.ts, src/core2/slots.ts, src/core2/aim.ts
Change: src/core2/bot2.ts, test/core2/bot2.test.ts
Do:     1. Write the test "bot2: knows the shotgun". 2. Give bot2 the 12-bore Pump and an INSAS: with a target at 6 m assert it holds the 12-bore Pump. 3. With a target at 60 m assert it swaps to the INSAS. 4. As the rule, compare each carried weapon's expected time to kill at the target's distance, from the weapon table.
Check:  npm run test:one -- "bot2: knows the shotgun"
Expect: 1 pass, 0 fail
If stuck: The bot reads the same tables as the rules; no numbers of its own.

### S028.24  Count its kills   [STD] [T1]
Goal:   A test proves kills, shots and hits with the 12-bore Pump are counted under its own name for the result screen and for mastery.
Read:   src/core2/damage.ts, src/core2/fire.ts, src/core2/types.ts
Change: test/core2/weapons/shotgun.test.ts, src/core2/damage.ts, src/core2/fire.ts
Do:     1. Write the test "shotgun: its kills are counted". 2. Kill three dummies with the 12-bore Pump and one with the khukri. 3. Assert the world's statistics show 3 kills and the true numbers of shots fired and hits under "shotgun", and 1 kill under "khukri". 4. Count from shot, hit and kill events; if the statistics do not exist yet, add them to the world as a record keyed by weapon id.
Check:  npm run test:one -- "shotgun: its kills are counted"
Expect: 1 pass, 0 fail
If stuck: Count from kill events, not from health reaching zero in two places.

### S028.25  Phase gate: Hathiyaar: 12-bore Pump   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S028/spec.md, specs/S028/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S028/tasks.md, docs/v2/SCORE.md, specs/S028/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
