# S035 UBGL aur 84 mm: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S035.01 [STD] [T1] Add blast numbers to the launcher rows
- [ ] S035.02 [STD] [T1] Fall off damage from the centre
- [ ] S035.03 [MAX] [T1] Let hard cover stop a blast
- [ ] S035.04 [STD] [T1] Break soft cover with a blast
- [ ] S035.05 [STD] [T1] Reserve hard targets for the 84 mm
- [ ] S035.06 [MAX] [T1] Fly the shell along an arc
- [ ] S035.07 [MAX] [T1] Fire the under-barrel launcher
- [ ] S035.08 [MAX] [T1] Carry and fire the 84 mm
- [ ] S035.09 [STD] [T1] Keep launches inside the sight limit
- [ ] S035.10 [MAX] [T1] Punish whoever stands behind
- [ ] S035.11 [MAX] [T1] Refuse shots that would hurt civilians
- [ ] S035.12 [MAX] [T1] Prove the 40 mm clears cover
- [ ] S035.13 [MAX] [T1] Aim by dragging a ground marker
- [ ] S035.14 [MAX] [T5] Show arc and blast circle first
- [ ] S035.15 [STD] [T1] Show rounds and the launch button
- [ ] S035.16 [MAX] [T5] Model both launchers in 3D
- [ ] S035.17 [MAX] [T5] Burst, smoke and back-blast on screen
- [ ] S035.18 [MAX] [T5] Animate the two reloads
- [ ] S035.19 [MAX] [T5] Give each launcher its own voice
- [ ] S035.20 [MAX] [T1] Prove every weapon is complete
- [ ] S035.21 [MAX] [T5] Look at all twelve side by side
- [ ] S035.22 [STD] [T1] Pick up tubes and shells as loot
- [ ] S035.23 [MAX] [T1] Teach the test player when to launch
- [ ] S035.24 [STD] [T4] Prove the bot still wins Chowki 7
- [ ] S035.25 [STD] [T2] Phase gate: UBGL aur 84 mm

### S035.01  Add blast numbers to the launcher rows   [STD] [T1]
Goal:   The launcher rows in code give blast radius 6 and 8 m, shell speed, hard-target power and back-blast reach.
Read:   src/core2/data/weapons.ts, docs/v2/weapon-ubgl.md, docs/v2/weapon-rocket.md
Change: src/core2/data/weapons.ts, test/core2/launcher.test.ts
Do:     1. Write the test "launcher: blast numbers": UBGL radius 6, speed 60, antiHard false; 84 mm radius 8, speed 120, antiHard true. 2. 84 mm back-blast: 4 m, 60 degree cone, 60 damage, 30 off a wall, noise 140. 3. Add these to src/core2/data/weapons.ts beside the existing launcher rows. 4. Leave the table fields unchanged, so the older weapon table test stays green.
Check:  npm run test:one -- "launcher: blast numbers"
Expect: 1 pass, 0 fail
If stuck: The back-blast numbers are chosen here; the design gives none.

### S035.02  Fall off damage from the centre   [STD] [T1]
Goal:   A blast deals its full damage at the centre, falling in a straight line to zero at its radius.
Read:   src/core2/damage.ts, src/core2/ai/grenade.ts, src/core2/data/weapons.ts
Change: src/core2/blast.ts, src/core2/ai/grenade.ts, test/core2/blast.test.ts
Do:     1. Write the test "blast: 40 mm does 120, 60, 0 at 0, 3, 6 m". 2. Move the grenade falloff into blastDamage(damage, radius, metres) in src/core2/blast.ts and let grenade.ts call it. 3. Apply to every foe and the soldier through the damage function, so vests count; grenade tests stay green.
Check:  npm run test:one -- "blast: 40 mm does 120"
Expect: 1 pass, 0 fail
If stuck: Measure to the body centre, not its edge.

### S035.03  Let hard cover stop a blast   [MAX] [T1]
Goal:   Anyone with stone, sandbag, earth or steel cover between him and the blast centre takes no damage from it.
Read:   src/core2/blast.ts, src/core2/los.ts, design2/cover.json
Change: src/core2/blast.ts, test/core2/blast.test.ts
Do:     1. Write the test "blast: sandbag wall between blocks, open side does not". 2. Trace from centre to target at body height with the line-of-sight function of src/core2/los.ts. 3. A burst that lands beyond low cover hurts the man behind it.
Check:  npm run test:one -- "blast: sandbag wall between blocks"
Expect: 1 pass, 0 fail
If stuck: The centre height is 0.3 m; low cover is 1.0 m.

### S035.04  Break soft cover with a blast   [STD] [T1]
Goal:   Wood, tin, ice and thin wall cover loses health from a blast and disappears at zero.
Read:   src/core2/blast.ts, design2/cover.json, src/core2/cover.ts
Change: src/core2/blast.ts, test/core2/blast.test.ts
Do:     1. Write the test "blast: crate breaks, rock stays". 2. Cover health loses the blast damage at its nearest point; crate 120, log pile 200, hut wall 250. 3. Emit a broke event; broken cover no longer blocks sight or bullets.
Check:  npm run test:one -- "blast: crate breaks"
Expect: 1 pass, 0 fail
If stuck: Health 0 in the table means unbreakable, not already broken.

### S035.05  Reserve hard targets for the 84 mm   [STD] [T1]
Goal:   Anything flagged hard target is destroyed by an 84 mm hit and unharmed by a 40 mm one.
Read:   src/core2/blast.ts, src/core2/types.ts, src/core2/cover.ts, src/core2/data/weapons.ts
Change: src/core2/blast.ts, src/core2/types.ts, test/core2/blast.test.ts
Do:     1. Write the test "blast: hard target survives 40 mm, dies to 84 mm". 2. Add a hardTarget flag to foes and cover: bunkers, gun nests, vehicles. 3. Read antiHard from the launcher rows: 84 mm true, 40 mm false.
Check:  npm run test:one -- "blast: hard target survives"
Expect: 1 pass, 0 fail
If stuck: Men behind a hard target are not protected by the flag itself.

### S035.06  Fly the shell along an arc   [MAX] [T1]
Goal:   A shell flies from the muzzle to the chosen ground point along an arc, clamped to range, and bursts on the first tall thing in the way.
Read:   src/core2/blast.ts, src/core2/los.ts, src/core2/types.ts, src/core2/step.ts
Change: src/core2/launcher.ts, src/core2/replay.ts, src/core2/step.ts, test/core2/launcher.test.ts
Do:     1. Write the test "launcher: clamps to 150 m and bursts on a high wall". 2. Pure arc: points by time from start to target; speeds 60 and 120 m/s from the launcher rows. 3. Cover lower than the arc is passed over; taller cover ends the flight there. 4. Add optional Input2 field launch (target point) in types.ts, stored and compared in replay.ts; at the end call the blast rule and emit launch and burst events.
Check:  npm run test:one -- "launcher: clamps to 150 m"
Expect: 1 pass, 0 fail
If stuck: Draw no random numbers for flight.

### S035.07  Fire the under-barrel launcher   [MAX] [T1]
Goal:   With an under-barrel launcher on an INSAS or AK, a second trigger fires one 40 mm shell and reloads it in 2.8 seconds.
Read:   src/core2/launcher.ts, src/core2/reload.ts, docs/v2/weapon-ubgl.md, design2/attachments.json
Change: src/core2/launcher.ts, src/core2/types.ts, src/core2/step.ts, test/core2/launcher.test.ts
Do:     1. Write the test "launcher: ubgl one shell, 2.8 s reload, rifle keeps its rounds". 2. Long-gun record gets an optional under field with value ubgl; only insas and ak accept it. 3. Input2 launch fires it; needs a 40 mm round in the pack or chamber. 4. Rifle magazine is untouched; a roll cancels the reload.
Check:  npm run test:one -- "launcher: ubgl one shell"
Expect: 1 pass, 0 fail
If stuck: The general attachment system arrives next phase: one field only.

### S035.08  Carry and fire the 84 mm   [MAX] [T1]
Goal:   The 84 mm takes a long slot, settles 0.9 s standing still, fires only on a launch input and reloads in 4.5 s.
Read:   src/core2/launcher.ts, src/core2/slots.ts, src/core2/fire.ts, src/core2/step.ts
Change: src/core2/launcher.ts, src/core2/step.ts, src/core2/fire.ts, test/core2/launcher.test.ts
Do:     1. Write the test "launcher: 84 mm long slot, settle 0.9 s, reload 4.5 s": it fills a long slot; 300 ticks facing a foe give 0 launches, one input gives 1, none while running or rolling. 2. Moving restarts settle; it cannot fire while running or rolling. 3. Empty tube reloads only from 84mm rounds carried; the row's move 0.3 is the walking accuracy factor for aim.ts, so add no speed rule. 4. Exclude both launchers from automatic fire and from auto sidearm choice.
Check:  npm run test:one -- "launcher: 84 mm long slot"
Expect: 1 pass, 0 fail
If stuck: Crouched or standing both fire; do not invent a new stance.

### S035.09  Keep launches inside the sight limit   [STD] [T1]
Goal:   A launch target is clamped to the lower of weapon range and sight limit: 140 m for the 84 mm, the rifle sight for 40 mm.
Read:   src/core2/launcher.ts, src/core2/aim.ts, docs/v2/VIEW.md, src/core2/data/weapons.ts
Change: src/core2/launcher.ts, test/core2/launcher.test.ts
Do:     1. Write the test "launcher: target clamps to the sight limit": 40 mm on iron 80 m, on 4x 150 m; 84 mm 140 m. 2. Use sightLimit of src/core2/aim.ts: iron 80, 2x 140, 4x 220 m; the 84 mm has its own 2x. 3. The 40 mm uses the sight of the rifle it is on. 4. The clamped point is what the shell flies to and what the circle shows.
Check:  npm run test:one -- "launcher: target clamps to the sight limit"
Expect: 1 pass, 0 fail
If stuck: The player may never hit what cannot be shown.

### S035.10  Punish whoever stands behind   [MAX] [T1]
Goal:   Firing the 84 mm hurts anyone within 4 m behind it and makes noise heard 140 m away.
Read:   src/core2/launcher.ts, src/core2/noise.ts, src/core2/blast.ts, docs/v2/weapon-rocket.md
Change: src/core2/launcher.ts, test/core2/launcher.test.ts
Do:     1. Write the test "launcher: back-blast 4 m hurts, 4.5 m safe, noise 140". 2. Back-blast: 60 damage in a 60 degree cone behind, 4 m long. 3. A wall within 2 m behind turns 30 damage on the soldier. 4. Emit the 140 m noise at the soldier and a 150 m blast noise at impact.
Check:  npm run test:one -- "launcher: back-blast 4 m"
Expect: 1 pass, 0 fail
If stuck: The 60 and 30 are chosen here; keep them in the launcher row.

### S035.11  Refuse shots that would hurt civilians   [MAX] [T1]
Goal:   A launch whose blast circle or back-blast holds a civilian or surrendered enemy is refused with a reason event.
Read:   src/core2/launcher.ts, docs/v2/IZZAT2.md, src/core2/types.ts
Change: src/core2/launcher.ts, src/core2/types.ts, test/core2/launcher.test.ts
Do:     1. Write the test "launcher: civilian in circle refuses the shot". 2. Check the clamped impact point, the radius and the back cone before spending the round. 3. Emit refused with reason civilian or surrendered; keep the round.
Check:  npm run test:one -- "launcher: civilian in circle"
Expect: 1 pass, 0 fail
If stuck: Scenarios may have no civilians yet: use a test fixture.

### S035.12  Prove the 40 mm clears cover   [MAX] [T1]
Goal:   On a test range, one 40 mm shell landing behind a low sandbag wall kills two unarmoured riflemen crouched there.
Read:   src/core2/scenarios/range.ts, src/core2/launcher.ts, src/core2/blast.ts, design2/enemies.json
Change: test/core2/launcher.test.ts, src/core2/blast.ts, src/core2/launcher.ts
Do:     1. Write the test "launcher: one shell behind sandbags kills two". 2. Two riflemen with 100 health, 0.6 m apart, 30 m away behind a low sandbag wall. 3. Burst between them within 0.5 m; also show a shell short of the wall hurts neither.
Check:  npm run test:one -- "launcher: one shell behind sandbags"
Expect: 1 pass, 0 fail
If stuck: 120 falls to 100 at 1 m: keep the burst closer.

### S035.13  Aim by dragging a ground marker   [MAX] [T1]
Goal:   Pressing and dragging the launcher button moves a target marker, release fires, and dragging back cancels.
Read:   src/app2/controls2.ts, src/core2/launcher.ts, design2/screens.json, src/app2/look.ts
Change: src/app2/controls2.ts, design2/screens.json, test/app2/launcher.test.ts
Do:     1. Write the test "launcher: drag sets target, release fires, return cancels": with look east, a drag up aims east and look does not turn. 2. Drag length maps to distance up to the clamped limit; direction is read relative to look. 3. Release inside 24 units of the button cancels; with the 84 mm this button is the trigger. 4. Key T and the gamepad stick aim too.
Check:  npm run test:one -- "launcher: drag sets target"
Expect: 1 pass, 0 fail
If stuck: Square the drag length so near ranges are not cramped.

### S035.14  Show arc and blast circle first   [MAX] [T5]
Goal:   While aiming, the 3D view shows the arc and blast circle, red when refused, and the 84 mm back-blast cone.
Read:   src/render/field2/fx2.ts, src/web/play2.ts, src/core2/launcher.ts, src/app2/look.ts
Change: src/render/field2/fx2.ts, src/web/play2.ts, tools/see.ts
Do:     1. Register see-scene v2-launcher-aim in src/web/scenes.ts, two joined panels: 40 mm at 40 m behind sandbags; 84 mm refused, a wall close behind. 2. Draw the arc as a dotted line and the circle flat on the ground, 6 m or 8 m; red when refused. 3. While aiming, turn and zoom through src/app2/look.ts so the marker shows; draw the back-blast cone for the 84 mm.
Check:  SEE: npm run see -- v2-launcher-aim --size 1280x720; left: dotted arc, 6 m circle, soldier in frame; right: red 8 m circle and back-blast cone behind the soldier
Expect: both panels as named
If stuck: Use the same arc function as the rules.

### S035.15  Show rounds and the launch button   [STD] [T1]
Goal:   The HUD shows a launcher button with its round count and reload progress only when a launcher is usable.
Read:   src/app2/hud2.ts, src/render/hud2.ts, src/core2/launcher.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, test/app2/launcher.test.ts
Do:     1. Write the test "launcher: hud button shows rounds and reload, hidden without launcher". 2. View field: none, ubgl or rocket with rounds, progress and refused reason. 3. Add three-language keys in src/core/data/strings.ts for the refusal and "Gola khatam".
Check:  npm run test:one -- "launcher: hud button shows rounds"
Expect: 1 pass, 0 fail
If stuck: Do not move the normal weapon bar.

### S035.16  Model both launchers in 3D   [MAX] [T5]
Goal:   The 40 mm tube sits under the INSAS and AK, and the 84 mm rests on the shoulder in hand, on the back when slung.
Read:   src/render/field2/weapons.ts, src/render/field2/soldier.ts
Change: src/render/field2/weapons.ts, src/render/field2/soldier.ts
Do:     1. Register see-scene v2-launcher-models in src/web/scenes.ts: three soldiers, INSAS with tube, 84 mm shouldered, 84 mm slung. 2. Build simple shapes: short fat tube with trigger; long tube with flared back and grip. 3. Keep hands on the grips in stand and crouch.
Check:  SEE: npm run see -- v2-launcher-models --size 1280x720; tube under the rifle barrel, long tube on a shoulder, same tube across a back, no part floating apart
Expect: three poses correct
If stuck: Check the slung tube does not cut through the pack.

### S035.17  Burst, smoke and back-blast on screen   [MAX] [T5]
Goal:   A 40 mm burst and an 84 mm burst look clearly different, with flash, debris and dust behind the 84 mm.
Read:   src/render/field2/fx2.ts, src/web/play2.ts
Change: src/render/field2/fx2.ts, src/web/play2.ts
Do:     1. Register watch scenario v2-launcher-fire in src/web/scenes.ts with one shot of each. 2. Show shell trail, flash, ring of dust sized to the radius, broken crate pieces. 3. Short camera shake honouring the shake setting; no gore.
Check:  WATCH: npm run watch -- v2-launcher-fire 10 --size 1280x720; two shells fly, the second burst is wider than the first, crate breaks, dust appears behind the 84 mm
Expect: all four seen
If stuck: Pool particles; bursts must not drop frames.

### S035.18  Animate the two reloads   [MAX] [T5]
Goal:   The soldier visibly loads the 40 mm in 2.8 seconds and the 84 mm in 4.5 seconds.
Read:   src/render/field2/soldier.ts, src/render/field2/weapons.ts
Change: src/render/field2/soldier.ts, src/render/field2/weapons.ts
Do:     1. Register watch scenario v2-launcher-reload in src/web/scenes.ts running both reloads. 2. Name the animations reload_ubgl and reload_rocket; drive them from reload progress. 3. Show the shell in the hand entering the tube.
Check:  WATCH: npm run watch -- v2-launcher-reload 8 --size 1280x720; 40 mm reload moves for about 2.8 s, then 84 mm for about 4.5 s, a shell in hand each time
Expect: both reloads seen
If stuck: A cancelled reload returns the arms to rest.

### S035.19  Give each launcher its own voice   [MAX] [T5]
Goal:   Fire, burst and reload of the UBGL and the 84 mm are six distinct sounds.
Read:   src/audio/guns.ts, src/web/mixer.ts
Change: src/audio/guns.ts, src/web/mixer.ts
Do:     1. Register hear-cue launcher:all in src/web/cues.ts with fire, burst and reload of each. 2. UBGL: hollow low thunk; 84 mm: heavier boom with a rushing tail. 3. Add both ids to the gun sound table and play from events.
Check:  HEAR: npm run hear -- launcher:all; six sounds in order, the fourth a rushing boom longer than the first, two different reload clicks
Expect: six distinct sounds
If stuck: Keep peaks under the compressor limit.

### S035.20  Prove every weapon is complete   [MAX] [T1]
Goal:   A test proves at least 12 weapons in at least 8 classes, each with a built 3D model, HUD icon, fire sound and reload animation.
Read:   src/render/field2/weapons.ts, src/audio/guns.ts, src/render/hud2.ts, src/render/field2/soldier.ts
Change: src/render/field2/weapons.ts, src/render/hud2.ts, src/audio/guns.ts, test/app2/weapons-complete.test.ts
Do:     1. Write the test "weapons: 12 in 8 classes each with model, icon, sounds, reload". 2. Read design2/weapons.json; every id must exist in the code table with the same class. 3. Build each model and count meshes; look up HUD icon drawer, sound recipe and reload animation name. 4. Khukri sounds are the melee cues and its reload is the word none; add whatever another weapon lacks.
Check:  npm run test:one -- "weapons: 12 in 8 classes"
Expect: 1 pass, 0 fail
If stuck: A placeholder box does not count: require three meshes or more.
Criteria: D1.1, D1.4

### S035.21  Look at all twelve side by side   [MAX] [T5]
Goal:   All twelve weapon models and their icons are distinct in one picture.
Read:   src/render/field2/weapons.ts, src/render/hud2.ts
Change: src/render/field2/weapons.ts, src/render/hud2.ts
Do:     1. Register see-scene v2-lineup in src/web/scenes.ts: twelve models in a grid with their HUD icons below. 2. Draw launcher icons: under-barrel tube and shoulder tube. 3. Fix any two that look alike by silhouette.
Check:  SEE: npm run see -- v2-lineup --size 1920x1080; twelve models and twelve icons counted, no two outlines the same, none clipped
Expect: 12 and 12, distinct
If stuck: Vary length, magazine shape and stock before adding detail.
Criteria: D1.4

### S035.22  Pick up tubes and shells as loot   [STD] [T1]
Goal:   The soldier can pick up the 84 mm, fit an under-barrel launcher from loot, and carry up to 4 and 2 shells.
Read:   src/core2/launcher.ts, src/core2/inventory.ts, src/core2/items.ts, design2/items.json
Change: src/core2/inventory.ts, src/core2/items.ts, test/core2/launcher.test.ts
Do:     1. Write the test "launcher: loot fits ubgl and caps shells at 4 and 2". 2. Taking att_ubgl with an INSAS or AK in hand sets its under field; otherwise it stays on the ground. 3. Taking rocket uses a long slot; 40mm and 84mm rounds obey carry limits and weight.
Check:  npm run test:one -- "launcher: loot fits ubgl"
Expect: 1 pass, 0 fail
If stuck: A dropped rifle keeps its under-barrel launcher.

### S035.23  Teach the test player when to launch   [MAX] [T1]
Goal:   The test player destroys a hard target with a launcher and never fires where its own blast would hurt it.
Read:   src/core2/bot2.ts, src/core2/launcher.ts, src/core2/scenarios/range.ts
Change: src/core2/bot2.ts, src/core2/scenarios/range.ts, test/core2/launcher.test.ts
Do:     1. Write the test "launcher: bot destroys a hard target and never self-harms". 2. Add a range variant with a bunker fixture and three men behind sandbags. 3. Launch only beyond radius plus 4 m and when the shot is not refused.
Check:  npm run test:one -- "launcher: bot destroys a hard target"
Expect: 1 pass, 0 fail
If stuck: If the arc hits cover, move sideways and retry.

### S035.24  Prove the bot still wins Chowki 7   [STD] [T4]
Goal:   After the launchers, the test player still wins Chowki 7 on at least 8 of seeds 1 to 10.
Read:   src/core2/bot2.ts, src/core2/scenarios/chowki7.ts, tools/play2.ts
Change: src/core2/bot2.ts
Do:     1. Run play2 on chowki7 for seeds 1 to 10 and print the win line. 2. Fix any drop below 8 in the bot; Chowki 7 has no launcher. 3. Run play2 again after the last change.
Check:  npm run play2 -- chowki7 1-10
Expect: wins 8/10 or more
If stuck: Golden values are checked by the phase gate.

### S035.25  Phase gate: UBGL aur 84 mm   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S035/spec.md, specs/S035/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S035/tasks.md, docs/v2/SCORE.md, specs/S035/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
