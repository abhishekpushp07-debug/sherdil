Converged 2026-12-22

# P074 Blood, sparks and blasts: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P074.01 [SOL] [T1] Move paint helpers into their own file
- [x] P074.02 [SOL] [T1] Move effect state into fx.ts
- [x] P074.03 [SOL] [T1] Move effect drawing into fx.ts
- [x] P074.04 [SOL] [T1] Put blood amounts in one table
- [x] P074.05 [SOL] [T1] Spray and stain from the table
- [x] P074.06 [SOL] [T1] Keep drone and bunker bloodless
- [x] P074.07 [SOL] [T1] Keep our soldiers bloodless
- [x] P074.08 [SOL] [T1] Switch blood off at once
- [x] P074.09 [SOL] [T5] Wire the blood setting to effects (repaired)
- [x] P074.10 [SOL] [T1] Cap stains at 220
- [x] P074.11 [SOL] [T1] Fade stains over 25 seconds
- [x] P074.12 [SOL] [T1] Pose the blast disc and core
- [x] P074.13 [SOL] [T1] Shake the screen by blast size (repaired)
- [x] P074.14 [ASTRA] [T1] Add a shake comfort field to the save
- [x] P074.15 [SOL] [T5] Add the shake switch to settings (repaired)
- [x] P074.26 [SOL] [T1] Check shake persistence, live feedback and five switches
- [x] P074.27 [SOL] [T1] Apply shake settings to fresh runs and paused battles
- [x] P074.16 [SOL] [T1] Time the hurt flash
- [x] P074.17 [ASTRA] [T1] Reuse sparks from a fixed pool
- [x] P074.18 [SOL] [T1] Burst a ring at level up
- [x] P074.19 [SOL] [T1] Burst when the boss shield falls
- [x] P074.20 [SOL] [T5] Check the shield burst on screen
- [x] P074.21 [SOL] [T1] Count effects in a heavy fight
- [x] P074.22 [SOL] [T1] Check effect counts fade to zero
- [x] P074.23 [ASTRA] [T1] Forbid rules from reading effects
- [x] P074.24 [SOL] [T1] Prove effects leave the run unchanged
- [x] P074.25 [SOL] [T2] Phase gate: blood, sparks and blasts

### P074.01  Move paint helpers into their own file   [SOL] [T1]
Goal:   The colour table and small drawing helpers live in paint.ts and draw.ts re-exports them.
Read:   src/render/draw.ts
Change: src/render/paint.ts, src/render/draw.ts, test/app/paint.test.ts
Do:     1. Write the test "paint: draw re-exports the helpers": each helper from draw.ts is the same object as in paint.ts. 2. Move Ctx, PAL, disc, box, line, text and hash into src/render/paint.ts unchanged. 3. Import them back into draw.ts and re-export them there. 4. Change no colour, size or function body while moving.
Check:  npm run test:one -- "paint: draw re-exports"
Expect: 1 pass, 0 fail.
If stuck: This step exists so that fx.ts and draw.ts never need to import from each other.

### P074.02  Move effect state into fx.ts   [SOL] [T1]
Goal:   Fx, fxNew and fxStep live in fx.ts and behave exactly as before.
Read:   src/render/draw.ts, src/render/paint.ts
Change: src/render/draw.ts, src/render/fx.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: a kill leaves one stain and sparks" in test/app/fx.test.ts. 2. Move Decal, Spark, Fx, fxNew and fxStep into src/render/fx.ts without edits. 3. Re-export them from draw.ts. 4. Assert one sipahi kill gives one stain and six sparks.
Check:  npm run test:one -- "fx: a kill leaves one stain and sparks"
Expect: 1 pass, 0 fail
If stuck: Change no number in this pocket; it is a pure move.

### P074.03  Move effect drawing into fx.ts   [SOL] [T1]
Goal:   Stains, sparks, blasts and hurt glow are drawn by fx.ts functions that drawWorld calls.
Read:   src/render/draw.ts, src/render/fx.ts, test/app/fx.test.ts
Change: src/render/draw.ts, src/render/fx.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: draw functions paint effects" with a fake context; assert draw.ts contains drawStains(, drawBursts( and drawHurt(. 2. Move the drawing code, unchanged, into those three functions in fx.ts; rails go in drawBursts. 3. Call them at the same places in drawWorld, keeping the draw order.
Check:  npm run test:one -- "fx: draw functions paint"
Expect: 1 pass, 0 fail.
If stuck: Stains go under walkers; sparks and blasts go above them.

### P074.04  Put blood amounts in one table   [SOL] [T1]
Goal:   One table gives spray count and stain size for every enemy kind.
Read:   src/render/fx.ts, src/core/data/enemies.ts
Change: src/render/fx.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: blood table per enemy kind" in test/app/fx.test.ts. 2. Add BLOOD: a record over EnemyKind with spray and stain, or null. 3. Use spray 6 and stain 9 plus 0.7 times radius; drone and bunker null.
Check:  npm run test:one -- "fx: blood table per enemy kind"
Expect: 1 pass, 0 fail
If stuck: Make it a full Record so a new enemy kind fails to compile.

### P074.05  Spray and stain from the table   [SOL] [T1]
Goal:   A kill adds exactly the drops and the stain that its table row says.
Read:   src/render/fx.ts
Change: src/render/fx.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: kill follows the blood table" in test/app/fx.test.ts. 2. Make fxStep read BLOOD for the killed kind. 3. Keep the grey sparks for kinds whose row is null. 4. Assert each human kind adds its spray count and one stain.
Check:  npm run test:one -- "fx: kill follows the blood table"
Expect: 1 pass, 0 fail
If stuck: Keep the seeded hash for angles, so two runs look alike.

### P074.06  Keep drone and bunker bloodless   [SOL] [T1]
Goal:   Killing a drone or bunker adds grey sparks only.
Read:   src/render/fx.ts
Change: src/render/fx.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: no blood for drone or bunker" in test/app/fx.test.ts. 2. Feed one drone kill and one bunker kill into fresh effects. 3. Assert no stains and no spark with the blood colour. 4. Assert six grey sparks each. 5. Kill a sipahi as a control and assert one stain appears.
Check:  npm run test:one -- "fx: no blood for drone or bunker"
Expect: 1 pass, 0 fail
If stuck: Compare against PAL.blood, not a typed colour string.

### P074.07  Keep our soldiers bloodless   [SOL] [T1]
Goal:   Hurting the soldier adds no stain and no red spray.
Read:   src/render/fx.ts
Change: src/render/fx.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: our soldiers never bleed" in test/app/fx.test.ts. 2. Feed hurt events of several sizes into fresh effects. 3. Assert stains and sparks stay empty while the hurt glow is set. 4. The code should already pass; change fx.ts only if it fails.
Check:  npm run test:one -- "fx: our soldiers never bleed"
Expect: 1 pass, 0 fail
If stuck: This is Izzat rule 4; the glow at the screen edge is not blood.

### P074.08  Switch blood off at once   [SOL] [T1]
Goal:   Turning blood off removes stains and red drops already on screen and stops new ones.
Read:   src/render/fx.ts, src/app/settings.ts, test/app/fx.test.ts
Change: src/render/fx.ts, src/app/settings.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: blood switch clears old blood" in test/app/fx.test.ts. 2. Move the body of applyBlood from settings.ts into setBlood(fx, on) in fx.ts. 3. Make applyBlood call setBlood, so there is one rule. 4. Assert old red is gone and later kills add only grey sparks.
Check:  npm run test:one -- "fx: blood switch clears old blood"
Expect: 1 pass, 0 fail
If stuck: Grey sparks should still show, so the player sees the hit.

### P074.09  Wire the blood setting to effects   [SOL] [T5]
Goal:   Switching blood off in the middle of a mission removes all red on screen.
Read:   src/web/main.ts, src/app/settings.ts, src/render/fx.ts
Change: src/app/pause.ts, src/web/main.ts, src/web/valley.ts
Do:     1. Run npm run build, play until stains show, then switch blood off in settings. 2. Resume and check no red remains and new kills leave none. 3. If so, change nothing and report that. 4. If not, make main.ts create effects with fxNew(save.blood) and apply the toggle to them.
Check:  LOOK: npm run build, switch blood off mid-run and resume: all red is gone and none returns.
Expect: no red on the snow after switching off
If stuck: The settings phase already wired this; this pocket confirms it with the new fx.ts.

### P074.10  Cap stains at 220   [SOL] [T1]
Goal:   The stain list never holds more than 220, dropping the oldest first.
Read:   src/render/fx.ts
Change: src/render/fx.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: stains never exceed 220" in test/app/fx.test.ts. 2. Name the limit STAIN_CAP = 220 in fx.ts. 3. Feed 500 kills and assert the length is 220. 4. Assert the oldest stain seeds are the ones gone.
Check:  npm run test:one -- "fx: stains never exceed 220"
Expect: 1 pass, 0 fail
If stuck: Apply the cap after adding, so one busy tick cannot exceed it.

### P074.11  Fade stains over 25 seconds   [SOL] [T1]
Goal:   A stain fades steadily and is removed at 25 seconds.
Read:   src/render/fx.ts
Change: src/render/fx.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: stains fade out in 25 seconds" in test/app/fx.test.ts. 2. Add stainAlpha(age): 0.75 times one minus age over 25, never below zero. 3. Use it in drawStains. 4. Step 26 seconds of ticks and assert the list is empty.
Check:  npm run test:one -- "fx: stains fade out in 25 seconds"
Expect: 1 pass, 0 fail
If stuck: Adding 1/30 many times drifts, so allow one tick of slack.

### P074.12  Pose the blast disc and core   [SOL] [T1]
Goal:   One function gives disc size, core size and fade for a blast's age.
Read:   src/render/fx.ts
Change: src/render/fx.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: blast grows and core shrinks" in test/app/fx.test.ts. 2. Add boomPose(age, r): disc from half to full radius over 0.4 s. 3. Core starts at 0.4 radius and shrinks to zero; alpha falls to zero. 4. Draw blasts from it.
Check:  npm run test:one -- "fx: blast grows and core shrinks"
Expect: 1 pass, 0 fail
If stuck: Clamp age so the last frame never draws a negative radius.

### P074.13  Shake the screen by blast size   [SOL] [T1]
Goal:   Blasts and hits shake by fixed sizes, never when shake is off, and settings.shake has strings.
Read:   src/render/fx.ts, test/app/fx.test.ts, src/core/data/strings.ts
Change: src/render/draw.ts, src/render/fx.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: shake depends on size": 5 px blast, 9 px big, 4 px hit, shrinking each tick. 2. Also assert shake stays zero when fx.shakeOn is false, and settings.shake has three languages. 3. Name the three sizes; big means radius over 100, and keep the larger value. 4. Add shakeOn to Fx, true in fxNew, and add the string.
Check:  npm run test:one -- "fx: shake depends on size"
Expect: 1 pass, 0 fail
If stuck: Several blasts at once must not add up past 9 px.

### P074.14  Add a shake comfort field to the save   [ASTRA] [T1]
Goal:   The save holds a shake switch, on by default, and old saves load with it on.
Read:   src/app/save.ts, docs/SAVE_FORMAT.md
Change: src/app/save.ts, docs/SAVE_FORMAT.md, test/app/save.test.ts
Do:     1. Write the test "save: missing shake loads as on" in test/app/save.test.ts. 2. Add shake: boolean to Save and newSave. 3. Make validate repair a missing or wrong value to true.
Check:  npm run test:one -- "save: missing shake loads as on"
Expect: 1 pass, 0 fail
If stuck: Keep version 1; a repaired default needs no migration step.

### P074.15  Add the shake switch to settings   [SOL] [T5]
Goal:   Settings has a shake switch, and turning it off keeps the screen perfectly still.
Read:   design/screens.json, src/app/settings.ts, src/web/main.ts
Change: design/screens.json, src/app/settings.ts, src/render/settings.ts
Do:     1. Add one toggle row with content settings.shake; move only what it would overlap. 2. Add its action in settings.ts and save it like the other toggles. 3. In main.ts set fx.shakeOn from save.shake at run start and after the toggle.
Check:  LOOK: npm run build, turn shake off and take a hit: the screen does not move.
Expect: a still screen with the red glow still showing
If stuck: The string and fx.shakeOn already exist from the shake size pocket.

### P074.16  Time the hurt flash   [SOL] [T1]
Goal:   A hit lights a red edge glow that fades away in 0.35 seconds.
Read:   src/render/fx.ts
Change: src/render/fx.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: hurt glow lasts 0.35 seconds" in test/app/fx.test.ts. 2. Add hurtAlpha(hurt): 0.55 times hurt over 0.35. 3. Use it in drawHurt. 4. Assert one hurt event fades to zero after 11 ticks. 5. Assert a second hit midway restores full glow, not more.
Check:  npm run test:one -- "fx: hurt glow lasts 0.35 seconds"
Expect: 1 pass, 0 fail
If stuck: Repeated hits reset the glow to full; they never stack.

### P074.17  Reuse sparks from a fixed pool   [ASTRA] [T1]
Goal:   Sparks live in a fixed pool of 300 that reuses the oldest instead of allocating.
Read:   src/render/fx.ts, test/app/fx.test.ts, test/app/settings.test.ts
Change: src/render/fx.ts, test/app/fx.test.ts, test/app/settings.test.ts
Do:     1. Write the test "fx: spark pool never grows past 300" in test/app/fx.test.ts. 2. Replace the filtered spark array with 300 reused records and a next index. 3. Skip dead records when updating and drawing; update setBlood to match. 4. Make older spark tests, here and in settings, count only records with life above zero.
Check:  npm run test:one -- "fx: spark pool never grows past 300"
Expect: 1 pass, 0 fail
If stuck: Earlier spark tests count live records, so update them to count life above zero.

### P074.18  Burst a ring at level up   [SOL] [T1]
Goal:   A levelup event adds 16 josh sparks in a ring, and main.ts passes the soldier's position.
Read:   src/render/fx.ts, src/web/main.ts, test/app/fx.test.ts
Change: src/render/fx.ts, test/app/fx.test.ts, src/web/main.ts
Do:     1. Write the test "fx: level-up ring has 16 sparks"; also assert main.ts contains a fxStep( call passing p.pos. 2. Add burstRing(fx, pos, 16, PAL.josh) with evenly spaced angles. 3. Give fxStep an optional soldier position and burst on a levelup event. 4. In main.ts pass it, and keep stepping effects while cards are up.
Check:  npm run test:one -- "fx: level-up ring has 16 sparks"
Expect: 1 pass, 0 fail
If stuck: The world freezes for cards, so effects must keep ticking for the ring to move.

### P074.19  Burst when the boss shield falls   [SOL] [T1]
Goal:   fxWatch bursts 24 sparks once when the last bunker falls, and main.ts calls it.
Read:   src/render/fx.ts, src/web/main.ts, src/core/foes.ts
Change: src/render/fx.ts, test/app/fx.test.ts, src/web/main.ts
Do:     1. Write the test "fx: shield fall bursts 24 sparks"; also assert main.ts contains fxWatch(. 2. Add fxWatch(fx, w) that remembers bossShielded from the last tick. 3. On true to false with a boss alive, burst 24 grey sparks. 4. In main.ts call it after fxStep.
Check:  npm run test:one -- "fx: shield fall bursts 24 sparks"
Expect: 1 pass, 0 fail
If stuck: A mission with no boss must never burst.

### P074.20  Check the shield burst on screen   [SOL] [T5]
Goal:   The dashed grey ring vanishes in a burst of sparks when the last bunker falls.
Read:   src/render/fx.ts, src/render/draw.ts, src/web/main.ts
Change: src/render/fx.ts
Do:     1. Run npm run build, open ?dev=1, import missions 1 to 9 won and start mission 10. 2. Destroy every bunker while watching the commander. 3. Raise only spark speed or life if the burst is hard to see.
Check:  LOOK: npm run build, play mission 10 and break the last bunker: the ring bursts into grey sparks.
Expect: one short burst around the commander
If stuck: The commander may be off screen, so walk near first.

### P074.21  Count effects in a heavy fight   [SOL] [T1]
Goal:   A test proves stains, sparks, blasts and lines all stay within fixed limits.
Read:   src/render/fx.ts
Change: src/render/fx.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: all effect lists stay capped" in test/app/fx.test.ts. 2. Feed 1,000 kills, booms and rails in one tick. 3. Cap booms at 60 and rails at 40, dropping the oldest. 4. Assert all four counts are within their caps.
Check:  npm run test:one -- "fx: all effect lists stay capped"
Expect: 1 pass, 0 fail
If stuck: Count only live sparks in the pool.

### P074.22  Check effect counts fade to zero   [SOL] [T1]
Goal:   A test proves every effect is gone once the fighting stops.
Read:   src/render/fx.ts
Change: src/render/fx.ts, test/app/fx.test.ts
Do:     1. Write the test "fx: a quiet field has no effects" in test/app/fx.test.ts. 2. Fill effects with kills, booms, rails and a hurt event. 3. Step 26 seconds with no events. 4. Assert no stains, live sparks, booms, rails, glow or shake remain. 5. Keep the radio line out of this check; it has its own timer.
Check:  npm run test:one -- "fx: a quiet field has no effects"
Expect: 1 pass, 0 fail
If stuck: Shake shrinks by multiplying and never reaches exactly zero, so assert it is below 0.5.

### P074.23  Forbid rules from reading effects   [ASTRA] [T1]
Goal:   The constitution check reports any src/core file that imports rendering or calls effects.
Read:   tools/constitution-check.ts, test/app/constitution.test.ts
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: core cannot use effects" with a bad import, an fxStep call and a clean file. 2. Add a named rule: no file under src/core may import from src/render. 3. Also flag fxStep or fxNew under src/core, naming the file and line. 4. Run node tools/constitution-check.ts and expect a clean tree.
Check:  npm run test:one -- "constitution: core cannot use effects"
Expect: 1 pass, 0 fail.
If stuck: The older outside-import rule may already cover the first half; keep one rule.

### P074.24  Prove effects leave the run unchanged   [SOL] [T1]
Goal:   A test proves a run has the same result with effects fed or ignored.
Read:   src/render/fx.ts, src/core/run.ts, src/core/bot.ts
Change: test/app/fx.test.ts
Do:     1. Write the test "fx: effects never change the fingerprint" in test/app/fx.test.ts. 2. Run mission 10 twice with seed 1999 and bot input, for 90 seconds. 3. Feed fxStep and fxWatch in only one run, then compare both fingerprints.
Check:  npm run test:one -- "fx: effects never change the fingerprint"
Expect: 1 pass, 0 fail
If stuck: Effects must use hash for variety, never the world's random generator.

### P074.25  Phase gate: blood, sparks and blasts   [SOL] [T2]
Goal:   Every success line of this phase points at code or a test, and the phase is marked Converged.
Read:   specs/P074/spec.md, specs/P074/tasks.md
Change: specs/P074/tasks.md
Do:     1. Walk each success line in spec.md and point at the code or test that meets it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line without a pointer is missing work, so add a new pocket line for it.

### P074.26  Check shake persistence, live feedback and five switches   [SOL] [T1]
Goal:   Ensure all five options fit and disabling movement preserves damage feedback.
Read:   test/app/settings-art.test.ts, test/app/settings.test.ts
Change: test/app/settings-art.test.ts, test/app/settings.test.ts
Do:     Exercise a hit on both sides of the switch, reload a save and check all five rows.
Check:  npm run test:one -- "settings shake: stops movement immediately and keeps the hurt glow"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.

### P074.27  Apply shake settings to fresh runs and paused battles   [SOL] [T1]
Goal:   Keep both comfort settings independent through pause, resume and restart.
Read:   src/app/pause.ts, src/web/main.ts, test/app/pause.test.ts
Change: src/app/pause.ts, src/web/main.ts, test/app/pause.test.ts
Do:     Pass both switches through the settings hooks and apply the saved values whenever a run starts.
Check:  npm run test:one -- "pause: blood and shake can be switched independently mid-run"
Expect: 1 pass, 0 fail
If stuck: Keep the same indicators in both game views.

## Verification

- P074.04–.07 and .16 cover the enemy table, bloodless drones and bunkers, and the separate edge warning for our soldier. See the named cases in test/app/fx.test.ts.
- P074.08–.09 and .26–.27 cover setBlood, the paused 3D redraw, and independent saved switches. In a Chromium Mission 1 replay, switching off cleared existing marks. The next kill painted six grey sparks with no red paint.
- P074.10–.11 and .17 enforce 220 stains for at most 25 seconds and a reusable 300-slot spark pool. P074.21–.22 bound and expire the remaining combat effects.
- P074.19–.20 show the dashed shield on tick 6026, 24 new grey sparks on 6027 and the expanding ring eight ticks later. Mission 10 used the expected loadout, seed 1999, bot input and the game's overhead renderer.
- P074.23–.24 keep effects out of core and compare fingerprints through 90 seconds with effects enabled and removed.
