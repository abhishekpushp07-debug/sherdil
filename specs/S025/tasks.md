# S025 Khukri aur haath ki ladai: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S025.01 [STD] [T1] Write down the melee numbers
- [ ] S025.02 [MAX] [T1] Know when a takedown is possible
- [ ] S025.03 [MAX] [T1] Kill silently from behind
- [ ] S025.04 [STD] [T1] Leave the soldier exposed meanwhile
- [ ] S025.05 [STD] [T1] Pick one of three takedowns by seed
- [ ] S025.06 [MAX] [T1] Swing from the front
- [ ] S025.07 [STD] [T1] Let elite enemies block the swing
- [ ] S025.08 [STD] [T1] Shove with the rifle butt
- [ ] S025.09 [MAX] [T1] Give enemies their own strike
- [ ] S025.10 [STD] [T1] Let a roll beat the wind-up
- [ ] S025.11 [STD] [T1] Prove the angle and distance limits
- [ ] S025.12 [STD] [T1] Count silent kills and keep them quiet
- [ ] S025.13 [STD] [T1] Show the Khukri button only when a blow lands
- [ ] S025.14 [STD] [T1] Give the blade a key
- [ ] S025.15 [MAX] [T5] Animate the three takedowns
- [ ] S025.16 [MAX] [T5] Animate swing, block, shove and strike
- [ ] S025.17 [MAX] [T5] Sound the blade and the blows
- [ ] S025.18 [STD] [T1] Name the moves in three languages
- [ ] S025.19 [STD] [T1] Build the blade camp scenario
- [ ] S025.20 [MAX] [T1] Teach the test player to use the blade
- [ ] S025.21 [MAX] [T5] Watch three takedowns in the blade camp
- [ ] S025.22 [MAX] [T5] Check the Khukri button on an open Fold
- [ ] S025.23 [MAX] [T1] Keep blows fair against each other
- [ ] S025.24 [STD] [T1] Prove close combat replays exactly
- [ ] S025.25 [STD] [T2] Phase gate: Khukri aur haath ki ladai

### S025.01  Write down the melee numbers   [STD] [T1]
Goal:   One table holds khukri 60 damage, 1.6 m and 0.5 s recovery, and every other close-combat number of this phase.
Read:   docs/v2/weapon-khukri.md, src/core2/data/weapons.ts, design2/weapons.json
Change: src/core2/data/melee.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: khukri numbers match the weapon table" against design2/weapons.json. 2. MELEE record in src/core2/data/melee.ts: swing 60, 1.6 m, 0.5 s; takedown 1.5 m, rear 120 degrees, 1.2 s, silent beyond 3 m. 3. Also shove 15, 1.5 m, stagger 0.8 s; enemy strike 20, 1.8 m, wind-up 0.9 s. 4. Read khukri numbers from the weapon rows, do not copy them.
Check:  npm run test:one -- "melee: khukri numbers"
Expect: 1 pass, 0 fail
If stuck: Numbers missing from the weapon row stay in MELEE only.

### S025.02  Know when a takedown is possible   [MAX] [T1]
Goal:   A takedown is offered only for an unaware enemy within 1.5 m and inside the 120 degrees behind him.
Read:   src/core2/melee.ts, src/core2/ai/states.ts, src/core2/ai/senses.ts, src/core2/types.ts
Change: src/core2/melee.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: takedown only unaware, 1.5 m, rear 120" sweeping 1.4, 1.6 m and 59, 61 degrees off his back. 2. Unaware means routine or suspicious and not currently seeing the soldier. 3. Require a clear line: no wall between them. 4. Return the target foe or none; pick the nearest when two qualify.
Check:  npm run test:one -- "melee: takedown only unaware"
Expect: 1 pass, 0 fail
If stuck: Surrendered men and civilians are never targets.
Criteria: C7.1

### S025.03  Kill silently from behind   [MAX] [T1]
Goal:   One Khukri press on an offered takedown starts a 1.2 second action that ends with the enemy dead and heard by nobody beyond 3 m.
Read:   src/core2/melee.ts, src/core2/types.ts, src/core2/step.ts, src/core2/noise.ts
Change: src/core2/melee.ts, src/core2/types.ts, src/core2/step.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: takedown kills after 1.2 s, unheard at 3.1 m". 2. Use the existing Input2 field melee; add soldier action state takedown with remaining time and target. 3. The foe freezes from the first tick and dies at 1.2 s; emit a kill event marked silent. 4. Emit one noise of radius 3 m.
Check:  npm run test:one -- "melee: takedown kills after 1.2 s"
Expect: 1 pass, 0 fail
If stuck: The frozen foe must not shout while the action runs.
Criteria: C7.1, C7.3

### S025.04  Leave the soldier exposed meanwhile   [STD] [T1]
Goal:   During a takedown the soldier cannot move, fire, roll, reload or swap, and can still be shot.
Read:   src/core2/melee.ts, src/core2/step.ts, src/core2/damage.ts, src/core2/data/melee.ts
Change: src/core2/melee.ts, src/core2/step.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: soldier is locked and can be hit during takedown". 2. Ignore movement and action inputs while the takedown state runs. 3. Damage applies as normal with no cover bonus; soldier death cancels the takedown and frees the foe.
Check:  npm run test:one -- "melee: soldier is locked"
Expect: 1 pass, 0 fail
If stuck: Aim and auto-fire must treat takedown like healing.
Criteria: C7.3

### S025.05  Pick one of three takedowns by seed   [STD] [T1]
Goal:   Each takedown carries variant 1, 2 or 3 drawn from the world seed, repeating exactly on replay.
Read:   src/core2/melee.ts, src/core2/types.ts, src/core/rng.ts
Change: src/core2/melee.ts, src/core2/types.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: takedown variant is 1 to 3 and replays the same" over 60 seeds, all three appear. 2. Draw the variant with the world random generator when the takedown starts. 3. Put it on the action state and the start event.
Check:  npm run test:one -- "melee: takedown variant"
Expect: 1 pass, 0 fail
If stuck: Draw once per takedown, never per frame.
Criteria: C7.3

### S025.06  Swing from the front   [MAX] [T1]
Goal:   When no takedown is offered, the Khukri press swings once for 60 damage within 1.6 m and needs 0.5 s to recover.
Read:   src/core2/melee.ts, src/core2/step.ts, src/core2/damage.ts, src/core2/data/melee.ts
Change: src/core2/melee.ts, src/core2/step.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: swing does 60 at 1.6 m, misses at 1.7, recovers 0.5 s". 2. The swing hits the nearest enemy in a 90 degree arc in front. 3. Damage passes through vest and helmet rules like other damage. 4. Noise radius 8 m.
Check:  npm run test:one -- "melee: swing does 60"
Expect: 1 pass, 0 fail
If stuck: A second press during recovery is ignored, not queued.
Criteria: C7.2, E5.1

### S025.07  Let elite enemies block the swing   [STD] [T1]
Goal:   An enemy flagged can-block takes no damage from a frontal swing but can still be hurt from the side or back.
Read:   src/core2/melee.ts, src/core2/types.ts, design2/enemies.json, design2/bosses.json
Change: src/core2/melee.ts, src/core2/types.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: blocker stops a frontal swing, not a side swing". 2. Add a canBlock flag on foes, true for sardar, dhaalwala and bosses. 3. Block when alert or in combat and the blow arrives within 60 degrees of his facing. 4. Emit a blocked event and add 0.3 s to the soldier recovery.
Check:  npm run test:one -- "melee: blocker stops a frontal swing"
Expect: 1 pass, 0 fail
If stuck: Takedowns ignore blocking: an unaware man cannot block.
Criteria: C7.2

### S025.08  Shove with the rifle butt   [STD] [T1]
Goal:   With an empty long-gun magazine and an alert enemy within 1.5 m, the Khukri press shoves instead of swinging: 15 damage, 0.8 s stagger.
Read:   src/core2/melee.ts, src/core2/step.ts, src/core2/reload.ts, src/core2/data/melee.ts
Change: src/core2/melee.ts, src/core2/step.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: empty magazine shove staggers 0.8 s for 15". 2. On the melee press with magazine 0 and a long gun in hand, shove; a takedown, when offered, still wins. 3. A staggered foe cannot fire or strike for 0.8 s. 4. A loaded magazine swings instead; test that too.
Check:  npm run test:one -- "melee: empty magazine shove"
Expect: 1 pass, 0 fail
If stuck: Fire is automatic; only the melee press shoves.
Criteria: E5.2

### S025.09  Give enemies their own strike   [MAX] [T1]
Goal:   An enemy within 1.8 m winds up for 0.9 s and then strikes for 20 damage if the soldier is still within 1.8 m.
Read:   src/core2/melee.ts, src/core2/ai/combat.ts, design2/difficulty.json, src/core2/types.ts
Change: src/core2/melee.ts, src/core2/ai/combat.ts, src/core2/step.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: enemy strike lands after 0.9 s for 20 times difficulty". 2. In combat within 1.8 m the foe stops shooting and starts the wind-up. 3. Damage goes through the usual difficulty multiplier and armour. 4. Emit windup and strike events; 1.2 s before he can strike again.
Check:  npm run test:one -- "melee: enemy strike lands"
Expect: 1 pass, 0 fail
If stuck: A staggered or surrendered foe cannot start a wind-up.
Criteria: E5.3

### S025.10  Let a roll beat the wind-up   [STD] [T1]
Goal:   Rolling before the strike lands takes the soldier out of it without damage.
Read:   src/core2/melee.ts, src/core2/roll.ts, src/core2/data/melee.ts
Change: src/core2/melee.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: roll during wind-up avoids the strike". 2. At strike time, miss when the soldier is rolling or beyond 1.8 m. 3. Standing still or ducking does not avoid it.
Check:  npm run test:one -- "melee: roll during wind-up"
Expect: 1 pass, 0 fail
If stuck: The roll bullet-miss chance does not apply: a strike simply misses.

### S025.11  Prove the angle and distance limits   [STD] [T1]
Goal:   A sweep of positions round a sentry shows takedowns only inside 1.5 m and the rear 120 degrees.
Read:   src/core2/melee.ts, src/core2/ai/states.ts, src/core2/scenario.ts, src/core/geom.ts
Change: test/core2/melee.test.ts, src/core2/melee.ts
Do:     1. Write the test "melee: sweep of 360 degrees offers takedown only behind". 2. Step every 5 degrees at 1.0, 1.45 and 1.55 m. 3. Repeat with the sentry alert: no position may offer it. 4. Print the count of offered positions on failure.
Check:  npm run test:one -- "melee: sweep of 360 degrees"
Expect: 1 pass, 0 fail
If stuck: Fix angle wrap with angleDiff from src/core/geom.ts.
Criteria: C7.1

### S025.12  Count silent kills and keep them quiet   [STD] [T1]
Goal:   A takedown beside a second sentry 5 m away leaves him unaware and adds one silent kill to the result.
Read:   src/core2/melee.ts, src/core2/ai/senses.ts, src/app2/result2.ts, src/core2/noise.ts
Change: src/core2/melee.ts, src/app2/result2.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: second sentry 5 m away stays unaware". 2. Check that the silent flag raises the result silent kill count. 3. If he faces the takedown and can see it, he alerts by sight; test both facings.
Check:  npm run test:one -- "melee: second sentry 5 m"
Expect: 1 pass, 0 fail
If stuck: Sight alerts are correct; only hearing is limited to 3 m.

### S025.13  Show the Khukri button only when a blow lands   [STD] [T1]
Goal:   The Khukri button shows only when a takedown or swing is possible, with a different icon for each.
Read:   src/app2/controls2.ts, src/app2/hud2.ts, src/render/hud2.ts, src/core2/melee.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, src/app2/controls2.ts, test/app2/melee.test.ts
Do:     1. Write the test "melee: button hidden, takedown icon, swing icon". 2. Replace the 2 m rule from the controls phase with the takedown and swing rules of src/core2/melee.ts. 3. Takedown icon is a blade pointing down, swing icon a curved slash; both drawn from shapes. 4. Its older tests stay true: shown at 1.5 m; hidden at 3 m and for dead or surrendered men.
Check:  npm run test:one -- "melee: button hidden"
Expect: 1 pass, 0 fail
If stuck: Keep it in the same arc slot so the thumb learns it.
Criteria: C7.1

### S025.14  Give the blade a key   [STD] [T1]
Goal:   Key K sends the melee input once per press, like the screen button and pad button 11.
Read:   src/app2/controls2.ts
Change: src/app2/controls2.ts, test/app2/melee.test.ts
Do:     1. Write the test "melee: key K sets melee once". 2. Add key K to the keyboard map; E is Nazar and V is hold fire. 3. A held key acts once; repeat events are ignored.
Check:  npm run test:one -- "melee: key K sets melee once"
Expect: 1 pass, 0 fail
If stuck: If K is taken, pick a free key and name it in the test.

### S025.15  Animate the three takedowns   [MAX] [T5]
Goal:   The 3D soldier and foe play three clearly different 1.2 second takedowns without blood.
Read:   src/render/field2/soldier.ts, src/render/field2/foes.ts, src/core2/melee.ts, src/web/play2.ts
Change: src/render/field2/soldier.ts, src/render/field2/foes.ts, src/web/play2.ts
Do:     1. Register watch scenario v2-takedowns in src/web/scenes.ts playing variants 1, 2 and 3 one after another. 2. Variants: neck from behind, pull down backwards, knee then strike; khukri visible in hand. 3. Foe falls and stays; camera eases 10 percent closer and back.
Check:  WATCH: npm run watch -- v2-takedowns 8 --size 1280x720; three takedowns whose poses differ, each about 1.2 s, khukri in hand, each body ends lying flat, no red on screen
Expect: three distinct variants
If stuck: Drive poses from action time so replay matches.
Criteria: C7.3

### S025.16  Animate swing, block, shove and strike   [MAX] [T5]
Goal:   Swing, block, rifle shove and the enemy wind-up each show clearly at play camera distance.
Read:   src/render/field2/soldier.ts, src/render/field2/foes.ts, src/core2/melee.ts, src/web/play2.ts
Change: src/render/field2/soldier.ts, src/render/field2/foes.ts, src/web/play2.ts
Do:     1. Register watch scenario v2-melee-front in src/web/scenes.ts with a swing, a blocked swing, a shove and an enemy strike. 2. The wind-up raises the weapon high for the full 0.9 s with a shout bubble. 3. Staggered foe leans back; block shows a spark.
Check:  WATCH: npm run watch -- v2-melee-front 10 --size 1280x720; four moves in that order, enemy arm stays raised at least 0.8 s, shoved man leans back, spark on the block
Expect: four moves seen
If stuck: Exaggerate arm angles; small motion vanishes at this distance.

### S025.17  Sound the blade and the blows   [MAX] [T5]
Goal:   Takedown, swing, block, shove and wind-up grunt each have their own short sound.
Read:   src/web/mixer.ts, src/web/play2.ts
Change: src/web/mixer.ts, src/web/play2.ts
Do:     1. Register hear-cue melee:all in src/web/cues.ts playing the five one second apart. 2. Takedown muffled and quiet; swing a whoosh; block a metal ring; shove a thud; grunt low. 3. Play each from its melee event.
Check:  HEAR: npm run hear -- melee:all; five sounds in order, the first clearly quietest, the third rings, no clicks
Expect: five distinct sounds
If stuck: No scream: a takedown must sound quiet.

### S025.18  Name the moves in three languages   [STD] [T1]
Goal:   The labels and hint for takedown, swing and shove exist in Hinglish, Hindi and English.
Read:   src/app2/hud2.ts, src/render/hud2.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, test/app2/melee.test.ts
Do:     1. Write the test "melee: labels and hint have three strings". 2. Add keys in src/core/data/strings.ts: "Chupchaap vaar", "Vaar", "Kunda maaro", hint "Peeche se jao, dushman ko pata na chale". 3. The HUD view gives the button label key, and the hint key while a takedown is offered.
Check:  npm run test:one -- "melee: labels and hint"
Expect: 1 pass, 0 fail
If stuck: Keep labels short so they fit the button.

### S025.19  Build the blade camp scenario   [STD] [T1]
Goal:   Scenario blade holds three sentries who can each be approached from behind cover, 25 m apart.
Read:   src/core2/scenario.ts, src/core2/ai/routine.ts, design2/enemies.json
Change: src/core2/scenarios/blade.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: blade has three sentries facing away from cover". 2. Create src/core2/scenarios/blade.ts, 80 x 60 m, three pehredar each with a slow 4 m beat; camp.ts stays as it is. 3. Put low walls so each can be approached unseen; register blade in src/core2/scenarios/index.ts.
Check:  npm run test:one -- "melee: blade has three sentries"
Expect: 1 pass, 0 fail
If stuck: Beats of 4 m keep their backs turned long enough.

### S025.20  Teach the test player to use the blade   [MAX] [T1]
Goal:   The test player crouches up behind all three blade-camp sentries and takes each down without an alert.
Read:   src/core2/bot2.ts, src/core2/scenarios/blade.ts, src/core2/melee.ts
Change: src/core2/bot2.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: bot takes down three sentries with no alert". 2. Bot picks an unaware target, moves crouched to 1 m behind, presses melee. 3. Use it elsewhere only when the foe is unaware and near.
Check:  npm run test:one -- "melee: bot takes down three sentries"
Expect: 1 pass, 0 fail
If stuck: Predict the sentry beat; wait behind cover until he turns.

### S025.21  Watch three takedowns in the blade camp   [MAX] [T5]
Goal:   In the built page the soldier takes down three sentries one after another, unnoticed.
Read:   src/core2/scenarios/blade.ts, src/web/play2.ts, src/render/field2/soldier.ts
Change: src/web/play2.ts, src/render/field2/soldier.ts
Do:     1. Register watch scenario v2-blade in src/web/scenes.ts: bot on scenario blade, seed 1999, 4 game ticks per film tick. 2. Draw through play2 so HUD and buttons show. 3. Fix sliding, wrong facing or bodies sinking.
Check:  WATCH: npm run watch -- v2-blade 40 --size 1280x720; three takedowns from behind, Khukri button on screen before each, eye indicator never shows seen
Expect: three takedowns, no alert
If stuck: Snap positions over 0.2 s at takedown start.
Criteria: C7.1

### S025.22  Check the Khukri button on an open Fold   [MAX] [T5]
Goal:   On the square layout the Khukri button is by the right thumb, off the crease and off the target.
Read:   src/app2/hud2.ts, design2/screens.json, src/render/hud2.ts, src/web/play2.ts
Change: design2/screens.json, src/render/hud2.ts, src/web/play2.ts
Do:     1. Register see-scene v2-blade-offer in src/web/scenes.ts: soldier behind a blade-camp sentry, button offered. 2. Capture at --size 2176x1812. 3. Move or size the button until it passes; capture again.
Check:  SEE: npm run see -- v2-blade-offer --size 2176x1812; Khukri button in the right quarter, at least a fingertip wide, sentry and soldier uncovered, nothing on the centre line
Expect: all four true
If stuck: Change anchors, not the logical view size.

### S025.23  Keep blows fair against each other   [MAX] [T1]
Goal:   On Jawan a standing soldier survives four enemy strikes, and two swings kill an unarmoured rifleman.
Read:   src/core2/melee.ts, src/core2/data/melee.ts, design2/enemies.json
Change: test/core2/melee.test.ts, src/core2/melee.ts, src/core2/data/melee.ts
Do:     1. Write the test "melee: four strikes survived, two swings kill a bandookchi". 2. Strike 20 times 0.5 on Jawan; rifleman health 100 without armour, swing 60. 3. Also check with vest 1 and record the swing count in the test.
Check:  npm run test:one -- "melee: four strikes survived"
Expect: 1 pass, 0 fail
If stuck: Do not change weapon table numbers to pass.

### S025.24  Prove close combat replays exactly   [STD] [T1]
Goal:   Two bot runs of the blade camp with one seed kill three sentries and end with the same fingerprint.
Read:   src/core2/bot2.ts, src/core2/scenarios/blade.ts, src/core2/fingerprint.ts, src/core2/melee.ts
Change: src/core2/melee.ts, src/core2/fingerprint.ts, test/core2/melee.test.ts
Do:     1. Write the test "melee: blade bot run replays to the same fingerprint": two runs, three silent kills each, equal fingerprints. 2. Include the takedown state, variant and stagger in the fingerprint. 3. Run the test by name and fix until it passes.
Check:  npm run test:one -- "melee: blade bot run replays"
Expect: 1 pass, 0 fail
If stuck: Old golden values are checked by the phase gate.

### S025.25  Phase gate: Khukri aur haath ki ladai   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S025/spec.md, specs/S025/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S025/tasks.md, docs/v2/SCORE.md, specs/S025/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
