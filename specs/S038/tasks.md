# S038 Hath-gola, dhuaan, chakachaundh: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S038.01 [STD] [T1] List the throwables with carry and weight
- [ ] S038.02 [MAX] [T1] Compute a throw arc by drag length
- [ ] S038.03 [MAX] [T1] Bounce once off walls and ground
- [ ] S038.04 [MAX] [T1] Spend a grenade and fly it in the world
- [ ] S038.05 [MAX] [T1] Fuse the frag and let it cook
- [ ] S038.06 [STD] [T1] Burst every frag through one blast rule
- [ ] S038.07 [MAX] [T1] A hit drops the pulled frag
- [ ] S038.08 [STD] [T1] Make a soft throw noise and a loud blast
- [ ] S038.09 [MAX] [T1] Make foes flee grenades they see
- [ ] S038.10 [MAX] [T1] Raise a smoke cloud that blocks sight
- [ ] S038.11 [MAX] [T1] Smoke puts foes into blind fire
- [ ] S038.12 [MAX] [T1] Blind and deafen foes with a stun
- [ ] S038.13 [STD] [T1] Let the stun catch the soldier too
- [ ] S038.14 [STD] [T1] Hold carry limits and pick the kind
- [ ] S038.15 [MAX] [T1] Cap the throw drag and pull the pin
- [ ] S038.16 [MAX] [T1] Lay out the arc preview and circle
- [ ] S038.17 [MAX] [T5] Draw the arc and landing circle
- [ ] S038.18 [MAX] [T5] Draw grenades, burst and smoke cloud
- [ ] S038.19 [MAX] [T5] White the screen when stunned
- [ ] S038.20 [MAX] [T5] Prove a cooked frag in motion
- [ ] S038.21 [MAX] [T5] Show a smoke escape and a room stun
- [ ] S038.22 [MAX] [T5] Voice pin, bounce, burst and hiss
- [ ] S038.23 [STD] [T1] Name the grenades in three languages
- [ ] S038.24 [MAX] [T1] Test player throws frag and smoke
- [ ] S038.25 [STD] [T2] Phase gate: Hath-gola, dhuaan, chakachaundh

### S038.01  List the throwables with carry and weight   [STD] [T1]
Goal:   Frag, smoke, stun and fire bottle exist as throwable data with carry limits and weights.
Read:   docs/v2/GEAR.md, design2/throwables.json, src/core2/data/items.ts
Change: src/core2/data/throwables.ts, test/core2/throw.test.ts
Do:     1. Write the test "throw: frag smoke stun and fire bottle exist": frag carry 4 weight 5, smoke 3/4, stun 3/4, firebottle 2/5; stone 99/0. 2. Add src/core2/data/throwables.ts as a union with carry and weight for all nine rows. 3. Pick-up uses the rows already in src/core2/data/items.ts; assert the four ids resolve there.
Check:  npm run test:one -- "throw: frag smoke stun and fire bottle exist"
Expect: 1 pass, 0 fail
If stuck: C4, claymore, decoy, flare and stone behaviour is S039.
Criteria: E4.1

### S038.02  Compute a throw arc by drag length   [MAX] [T1]
Goal:   A throw has a deterministic arc whose landing distance follows drag length up to 28 m.
Read:   src/core2/types.ts, src/core/geom.ts, docs/v2/GEAR.md, src/core2/ai/grenade.ts
Change: src/core2/throw.ts, test/core2/throw.test.ts, src/core2/ai/grenade.ts
Do:     1. Write the test "throw: drag length sets range up to 28 m": drag 0, half, full give 0, 14, 28 m. 2. Add src/core2/throw.ts with a pure function returning arc points per tick from start, direction and drag share. 3. Include height so low cover can be cleared. 4. Make src/core2/ai/grenade.ts (phase 14) fly on this arc: 0.9 s, its 1.5 m scatter on the target. Assert an enemy grenade follows the arc points.
Check:  npm run test:one -- "throw: drag length sets range up to 28 m"
Expect: 1 pass, 0 fail
If stuck: Same function must feed the preview and the real throw.
Criteria: E4.2

### S038.03  Bounce once off walls and ground   [MAX] [T1]
Goal:   A thrown object bounces once off ground or high cover and then comes to rest.
Read:   src/core2/throw.ts, src/core2/cover.ts, src/core2/ai/grenade.ts
Change: src/core2/throw.ts, test/core2/throw.test.ts
Do:     1. Write the test "throw: one bounce off a high wall": thrown at a wall 10 m off: comes back, never passes. 2. Reflect velocity on high cover at 40% speed. 3. On open ground bounce once at 90% of the distance; rest exactly at the asked point. 4. Keep the phase 14 landing test green (within 1.5 m).
Check:  npm run test:one -- "throw: one bounce off a high wall"
Expect: 1 pass, 0 fail
If stuck: Low cover below arc height is passed over.
Criteria: E4.2

### S038.04  Spend a grenade and fly it in the world   [MAX] [T1]
Goal:   The soldier's throw consumes one item and joins phase 14's grenade list, resting where the arc said.
Read:   src/core2/throw.ts, src/core2/ai/grenade.ts, src/core2/step.ts, src/core2/types.ts
Change: src/core2/throw.ts, src/core2/ai/grenade.ts, src/core2/types.ts, test/core2/throw.test.ts
Do:     1. Write the test "throw: release spends one and lands where previewed": 2 frags, one throw: count 1; rest equals arc end. 2. Act on the existing Input2.throw (dx, dy) from phase 20; add an optional pin flag. 3. Add owner and kind to the live list in src/core2/ai/grenade.ts; no second list. 4. Refuse while rolling, healing or climbing; assert the roll case.
Check:  npm run test:one -- "throw: release spends one and lands where previewed"
Expect: 1 pass, 0 fail
If stuck: step2 already advances the grenade list.
Criteria: E4.2

### S038.05  Fuse the frag and let it cook   [MAX] [T1]
Goal:   One 3.5 second fuse starts at pin pull for both sides; the soldier can cook it up to 3 seconds.
Read:   src/core2/throw.ts, src/core2/ai/grenade.ts, src/core2/data/throwables.ts, docs/v2/GEAR.md
Change: src/core2/throw.ts, src/core2/ai/grenade.ts, test/core2/throw.test.ts
Do:     1. Write the test "throw: frag fuse 3.5 s cooks up to 3 s": held 0 s bursts 3.5 s later; 3 s: 0.5. 2. Start the fuse in src/core2/ai/grenade.ts at pin pull; foes pull at release. 3. Auto-release after 3 s of holding. 4. Assert a foe's frag still bursts 3.5 s after its release.
Check:  npm run test:one -- "throw: frag fuse 3.5 s cooks up to 3 s"
Expect: 1 pass, 0 fail
If stuck: The fuse runs in ticks, never wall time.
Criteria: E4.3

### S038.06  Burst every frag through one blast rule   [STD] [T1]
Goal:   Both sides' frags burst through phase 35's blast: 150 to 0 at 6 m, hard cover blocks, crates break.
Read:   src/core2/ai/grenade.ts, src/core2/blast.ts, src/core2/damage.ts, docs/v2/GEAR.md
Change: src/core2/ai/grenade.ts, src/core2/throw.ts, test/core2/throw.test.ts
Do:     1. Write the test "throw: frag does 150 at centre and 0 at 6 m": own and foe frag: raw 150, 75, 0 alike. 2. Replace phase 14's own falloff in src/core2/ai/grenade.ts with the call into src/core2/blast.ts. 3. Keep difficulty scaling for enemy frags only; the soldier's never harms civilians. 4. Assert stone wall 2 m ahead of a man saves him; a crate 0.5 m from burst breaks. 5. Keep the phase 14 blast test green.
Check:  npm run test:one -- "throw: frag does 150 at centre and 0 at 6 m"
Expect: 1 pass, 0 fail
If stuck: Crate health 120; raw damage at 0.5 m is 137.
Criteria: E4.1

### S038.07  A hit drops the pulled frag   [MAX] [T1]
Goal:   Damage to anyone holding a pulled frag drops it at their feet with the remaining fuse.
Read:   src/core2/throw.ts, src/core2/ai/grenade.ts, src/core2/ai/flank.ts, src/core2/damage.ts
Change: src/core2/throw.ts, src/core2/ai/grenade.ts, test/core2/throw.test.ts
Do:     1. Write the test "throw: a hit drops the pulled frag at his feet": soldier hit at 2 s of cooking: frag at feet, 1.5 s left. 2. Apply to the soldier the rule phase 14 has for a foe's wind-up, in one shared function. 3. Assert death while holding also drops it. 4. Assert a hit before the pin only cancels the throw.
Check:  npm run test:one -- "throw: a hit drops the pulled frag at his feet"
Expect: 1 pass, 0 fail
If stuck: One rule for both sides; do not copy the foe code.

### S038.08  Make a soft throw noise and a loud blast   [STD] [T1]
Goal:   A grenade bounce makes a 6 m noise, a frag burst 150 m, a stun burst 60 m.
Read:   src/core2/ai/grenade.ts, src/core2/noise.ts, src/core2/blast.ts
Change: src/core2/ai/grenade.ts, src/core2/noise.ts, test/core2/throw.test.ts
Do:     1. Write the test "throw: landing noise small and frag noise 150 m": landing heard at 5 m, not 7. 2. Add bounce 6 and stun 60 to the phase 11 Sound union in src/core2/noise.ts. 3. Frag uses its existing blast 150; remove any duplicate phase 14 burst noise. 4. Assert frag heard at 149 m, stun at 59 not 61, each listener alone.
Check:  npm run test:one -- "throw: landing noise small and frag noise 150 m"
Expect: 1 pass, 0 fail
If stuck: A foe hears the landing point, not the soldier.
Criteria: E4.1

### S038.09  Make foes flee grenades they see   [MAX] [T1]
Goal:   A foe that sees a live frag nearby runs from it, or dives if too late to escape.
Read:   src/core2/ai/states.ts, src/core2/ai/combat.ts, src/core2/ai/senses.ts, src/core2/ai/grenade.ts
Change: src/core2/ai/states.ts, src/core2/ai/combat.ts, src/core2/types.ts, test/core2/throw.test.ts
Do:     1. Write the test "throw: foe who sees a frag runs or dives": foe 3 m away: 3 s fuse, runs past 6 m. 2. Assert with 0.5 s left he is prone, and a foe facing away stays. 3. Add an evade state for a seen live grenade within 8 m. 4. React after the foe's reaction time; run if time covers the distance, else dive.
Check:  npm run test:one -- "throw: foe who sees a frag runs or dives"
Expect: 1 pass, 0 fail
If stuck: The dive animation arrives in a later phase; rules only.
Criteria: E4.3

### S038.10  Raise a smoke cloud that blocks sight   [MAX] [T1]
Goal:   A smoke grenade's 6 m radius cloud blocks sight both ways for 15 seconds.
Read:   src/core2/los.ts, src/core2/throw.ts, src/core2/data/throwables.ts, src/core2/ai/grenade.ts
Change: src/core2/los.ts, src/core2/ai/grenade.ts, test/core2/throw.test.ts
Do:     1. Write the test "throw: smoke blocks sight both ways for 15 s": blocked from either end at 14 s, clear 15.1. 2. On landing, a smoke in src/core2/ai/grenade.ts becomes a cloud: radius 6, end tick. 3. Make src/core2/los.ts block segments crossing a cloud.
Check:  npm run test:one -- "throw: smoke blocks sight both ways for 15 s"
Expect: 1 pass, 0 fail
If stuck: Smoke stops sight only; bullets still pass. Its hiss is a sound cue, made later.
Criteria: E4.4

### S038.11  Smoke puts foes into blind fire   [MAX] [T1]
Goal:   A fighting foe cut off by smoke becomes lost and fires phase 13's blind bursts at the last-known point.
Read:   src/core2/ai/combat.ts, src/core2/ai/states.ts, src/core2/los.ts, src/core2/ai/senses.ts
Change: test/core2/throw.test.ts
Do:     1. Write the test "throw: smoke sends a foe into phase 13 blind fire": cloud between them: lost after 1 s. 2. Assert 1 to 2 bursts aim at lastKnown at chance x 0.15; a soldier 5 m away is never hit. 3. Assert a foe who never saw him holds fire, and alert follows 6 s unseen. 4. Add no flag or timer; if red, fix the Read files so smoke counts as lost sight.
Check:  npm run test:one -- "throw: smoke sends a foe into phase 13 blind fire"
Expect: 1 pass, 0 fail
If stuck: Smoke blocks sight, not bullets; phase 13 already owns blind fire.
Criteria: E4.4

### S038.12  Blind and deafen foes with a stun   [MAX] [T1]
Goal:   A stun burst disables every foe within 7 m who faces it for 4 seconds.
Read:   src/core2/ai/grenade.ts, src/core2/ai/states.ts, src/core2/ai/senses.ts, src/core2/throw.ts
Change: src/core2/ai/grenade.ts, src/core2/ai/states.ts, src/core2/ai/senses.ts, test/core2/throw.test.ts
Do:     1. Write the test "throw: stun holds facing foes for 4 s": facing at 6 m: 4 s; 7.5 m: none. 2. Faces it means burst within 90 degrees either side of facing, with line of sight. 3. Stunned foes stumble, cannot fire and ignore sight and noise; assert. 4. Assert back turned or wall between: unaffected.
Check:  npm run test:one -- "throw: stun holds facing foes for 4 s"
Expect: 1 pass, 0 fail
If stuck: A wall between burst and foe protects him.
Criteria: E4.4

### S038.13  Let the stun catch the soldier too   [STD] [T1]
Goal:   A soldier facing a stun within 7 m cannot choose targets or fire for 4 seconds.
Read:   src/core2/ai/grenade.ts, src/core2/aim.ts, src/core2/throw.ts
Change: src/core2/ai/grenade.ts, src/core2/aim.ts, test/core2/throw.test.ts
Do:     1. Write the test "throw: stun blinds the soldier who faces it": facing burst at 5 m: blinded 4 s, no target, no fire; facing away: nothing. 2. Set a blinded timer on the soldier. 3. Make target choice in src/core2/aim.ts return none while blinded.
Check:  npm run test:one -- "throw: stun blinds the soldier who faces it"
Expect: 1 pass, 0 fail
If stuck: He can still move and crouch.
Criteria: E4.4

### S038.14  Hold carry limits and pick the kind   [STD] [T1]
Goal:   Per-item carry limits and a four-kind rule decide what the soldier holds, and he selects which to throw.
Read:   src/core2/inventory.ts, src/core2/slots.ts, src/core2/data/throwables.ts
Change: src/core2/inventory.ts, test/core2/throw.test.ts
Do:     1. Write the test "throw: fifth frag refused and four kinds carried": fifth frag refused; fifth kind refused, with reasons. 2. Enforce per-item carry and four kinds in src/core2/inventory.ts. 3. Add an Input2 select-throwable action. 4. Select smoke, throw: assert a smoke flies and its count drops.
Check:  npm run test:one -- "throw: fifth frag refused and four kinds carried"
Expect: 1 pass, 0 fail
If stuck: Weights count toward pack capacity.
Criteria: E4.1

### S038.15  Cap the throw drag and pull the pin   [MAX] [T1]
Goal:   The phase 20 Grenade drag now reaches 28 m, and holding it 0.4 s pulls a frag's pin.
Read:   src/app2/controls2.ts, src/core2/throw.ts, src/app2/layout.ts
Change: src/app2/controls2.ts, test/app2/controls2.test.ts, test/app2/throw-controls.test.ts
Do:     1. Write the test "throw: drag aims, release throws, drag back cancels": 120 units 28 m, 60 units 14 m. 2. Update the phase 20 test "ctl: grenade drags to aim, releases to throw" from 30/15 m to 28/14. 3. Set pin after 0.4 s hold on a frag. 4. Before the pin, release on the button cancels; after it, lobs 3 m ahead.
Check:  npm run test:one -- "throw: drag aims, release throws, drag back cancels"
Expect: 1 pass, 0 fail
If stuck: The drag itself exists; change its cap, add the hold. Key G already throws.
Criteria: E4.2

### S038.16  Lay out the arc preview and circle   [MAX] [T1]
Goal:   While aiming, a preview gives arc points, the bounce point and the effect circle radius.
Read:   src/core2/throw.ts, src/core2/data/throwables.ts, src/app2/hud2.ts
Change: src/app2/throwpreview.ts, test/app2/throw-controls.test.ts
Do:     1. Write the test "throw: preview shows arc, bounce and effect circle": end equals rest; circles 6, 6, 7 m. 2. Add src/app2/throwpreview.ts built on the arc function. 3. Assert the bounce point lies on the wall it hits. 4. Include cook time left for a held frag.
Check:  npm run test:one -- "throw: preview shows arc, bounce and effect circle"
Expect: 1 pass, 0 fail
If stuck: Never compute a second arc formula.
Criteria: E4.2

### S038.17  Draw the arc and landing circle   [MAX] [T5]
Goal:   The aimed arc, its bounce and the blast circle are drawn on the ground.
Read:   src/app2/throwpreview.ts, src/render/hud2.ts, src/render/field2/fx2.ts
Change: src/render/field2/fx2.ts, src/render/hud2.ts
Do:     1. Draw a dotted arc in 3D and a ring of the effect radius. 2. Register see-scene "throw-aim" in src/web/scenes.ts: frag aimed to bounce off a wall. 3. Open the picture and judge arc and ring.
Check:  SEE: npm run see -- throw-aim; a dotted arc runs from soldier to wall, bends once there; one flat ring surrounds its end
Expect: Arc and ring visible.
If stuck: Ring must read on snow.
Criteria: E4.2

### S038.18  Draw grenades, burst and smoke cloud   [MAX] [T5]
Goal:   The three grenades, the frag burst and the smoke cloud look distinct.
Read:   src/render/field2/fx2.ts, src/render/field2/items.ts, src/core2/ai/grenade.ts
Change: src/render/field2/fx2.ts, src/render/field2/items.ts
Do:     1. Model three small grenade shapes. 2. Draw burst flash, dust and a thick cloud of radius 6 m. 3. Register see-scene "throw-fx" in src/web/scenes.ts with a soldier behind the cloud.
Check:  SEE: npm run see -- throw-fx; three grenades differ in outline; one flash with dust; no part of the soldier behind the cloud shows
Expect: All visible.
If stuck: Keep overdraw low on phones.

### S038.19  White the screen when stunned   [MAX] [T5]
Goal:   A stunned soldier sees a white screen that fades over four seconds.
Read:   src/app2/hud2.ts, src/render/hud2.ts, src/core2/ai/grenade.ts
Change: src/app2/hud2.ts, src/render/hud2.ts
Do:     1. Add stun opacity to the HUD view: full 1 s, fading to 0 at 4 s. 2. Draw it below the buttons and bars. 3. Register watch-scenario "stun-blind" in src/web/scenes.ts: a stun at second 0.
Check:  WATCH: npm run watch -- stun-blind 5; at 0.5 s the ground cannot be made out; at 3 s it shows faintly; at 4.5 s clear
Expect: Three stages seen.
If stuck: No strobing; one smooth fade.
Criteria: E4.4

### S038.20  Prove a cooked frag in motion   [MAX] [T5]
Goal:   A cooked frag bursts beside foes who had no time to run.
Read:   src/core2/throw.ts, src/core2/ai/grenade.ts, src/core2/scenario.ts, src/core2/ai/states.ts
Change: src/core2/scenarios/grenades.ts
Do:     1. Add src/core2/scenarios/grenades.ts: two foes behind low cover. 2. Script: cook 2.5 s and throw; later an uncooked throw beside them. 3. Register "frag" in src/core2/scenarios/index.ts and as a watch-scenario in src/web/scenes.ts.
Check:  WATCH: npm run watch -- frag 14; first burst comes within 1 s of landing and foes fall or flinch; at the second both are clear
Expect: Both seen with seconds.
If stuck: Fix flight timing, not damage, if foes always escape.
Criteria: E4.3

### S038.21  Show a smoke escape and a room stun   [MAX] [T5]
Goal:   Smoke covers a crossing and a stun freezes a room.
Read:   src/core2/scenarios/grenades.ts, src/core2/ai/grenade.ts, src/core2/ai/combat.ts
Change: src/core2/scenarios/grenades.ts
Do:     1. Add script "smoke-stun": smoke across open ground, soldier runs through, then stun into a hut with two foes. 2. Register it in src/core2/scenarios/index.ts and src/web/scenes.ts. 3. Watch the clip and note the seconds.
Check:  WATCH: npm run watch -- smoke-stun 25; soldier never flinches while three or more enemy tracers miss; after the stun neither foe fires for 4 s
Expect: Both happen in clip.
If stuck: Seeded; change seed only if geometry is wrong.
Criteria: E4.4

### S038.22  Voice pin, bounce, burst and hiss   [MAX] [T5]
Goal:   The cue file plays five distinct grenade sounds.
Read:   src/audio/guns.ts, src/core2/ai/grenade.ts
Change: src/audio/guns.ts
Do:     1. Synthesise pin ting, metal bounce, deep frag, smoke hiss, sharp stun crack with ringing. 2. Register hear-cue "grenades" in src/web/cues.ts playing them 1 s apart. 3. Render and listen.
Check:  HEAR: npm run hear -- grenades; five distinct sounds in order: ting, clank, deep boom, hiss, crack with a ring
Expect: All five heard.
If stuck: No audio files; keep ringing short.

### S038.23  Name the grenades in three languages   [STD] [T1]
Goal:   Grenade names and hints exist in three languages, and the Grenade button shows kind and count.
Read:   src/core/data/strings.ts, src/app2/hud2.ts, docs/v2/GEAR.md
Change: src/app2/hud2.ts, test/app2/throw-strings.test.ts
Do:     1. Write the test "strings: grenades have names and hints in three languages": Hath-gola, Dhuaan, Chakachaundh, drag and cook hints. 2. Add keys to src/core/data/strings.ts. 3. Put selected kind and count on the Grenade button in the HUD view. 4. Assert frag x2 reads kind frag, count 2.
Check:  npm run test:one -- "strings: grenades have names and hints in three languages"
Expect: 1 pass, 0 fail
If stuck: Hints show only for the first three throws.

### S038.24  Test player throws frag and smoke   [MAX] [T1]
Goal:   The test player uses frags against covered foes and smoke to escape.
Read:   src/core2/bot2.ts, src/core2/throw.ts, src/core2/los.ts
Change: src/core2/bot2.ts, test/core2/throw.test.ts
Do:     1. Write the test "bot2: throws a frag at foes behind cover": two foes behind stone wall, one frag: bot throws over; hurt and in the open: throws smoke. 2. Throw a frag when a target stays unhittable for 4 s within 28 m. 3. Throw smoke when below 40 health with no cover within 5 m.
Check:  npm run test:one -- "bot2: throws a frag at foes behind cover"
Expect: 1 pass, 0 fail
If stuck: Never throw if the burst would reach himself.
Criteria: E4.1

### S038.25  Phase gate: Hath-gola, dhuaan, chakachaundh   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S038/spec.md, specs/S038/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S038/tasks.md, docs/v2/SCORE.md, specs/S038/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
