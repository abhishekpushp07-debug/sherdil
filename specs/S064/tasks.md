# S064 Sardar ka dhaancha aur gaadi: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S064.01 [STD] [T1] Turn boss notes into fight data
- [ ] S064.02 [STD] [T1] Change phase by health, time or event
- [ ] S064.03 [MAX] [T1] Give each phase its own behaviour
- [ ] S064.04 [STD] [T1] Allow capture only when data says
- [ ] S064.05 [STD] [T1] Build a two-phase dummy boss arena
- [ ] S064.06 [STD] [T5] Show the boss health bar with marks
- [ ] S064.07 [MAX] [T5] Change the boss's look each phase
- [ ] S064.08 [MAX] [T1] Add the in-mission intro shot
- [ ] S064.09 [MAX] [T1] Add the slow-motion defeat moment
- [ ] S064.10 [MAX] [T5] Watch intro and defeat
- [ ] S064.11 [STD] [T1] Name the bosses in three languages
- [ ] S064.12 [MAX] [T5] Sound the boss sting
- [ ] S064.13 [STD] [T1] Let the soldier enter and leave a jeep
- [ ] S064.14 [MAX] [T1] Drive with the stick
- [ ] S064.15 [STD] [T1] Run over light cover
- [ ] S064.16 [STD] [T1] Damage and wreck the jeep
- [ ] S064.17 [STD] [T1] Let passengers fire while riding
- [ ] S064.18 [MAX] [T1] Make a gun-jeep follow roads
- [ ] S064.19 [STD] [T1] Arm the gunner and stop on driver death
- [ ] S064.20 [MAX] [T5] Draw both jeeps
- [ ] S064.21 [STD] [T5] Add jeep buttons and hints
- [ ] S064.22 [MAX] [T5] Sound the engine
- [ ] S064.23 [MAX] [T1] Survive a sixty-second chase
- [ ] S064.24 [MAX] [T5] Watch the chase
- [ ] S064.25 [STD] [T2] Phase gate: Sardar ka dhaancha aur gaadi

### S064.01  Turn boss notes into fight data   [STD] [T1]
Goal:   All five bosses have structured phases, health and capture flag in data/bosses.ts, equal to design2/bosses.json.
Read:   design2/bosses.json, docs/v2/BOSSES.md
Change: design2/bosses.json, src/core2/data/bosses.ts, src/core2/boss.ts, test/core2/boss.test.ts
Do:     1. Write the test "boss: five bosses load with two or more phases" in test/core2/boss.test.ts. 2. Add to bosses.json fight: phases {when, behaviour, look}; when: start, healthBelow share, seconds n, event name. Keep old fields. 3. Health baaz 260, lohaa 900, saaya 220, barood 240, sargana 600; three phases each; canCapture only barood and sargana. 4. Type the same in data/bosses.ts; the test compares both; src/core2 never imports JSON.
Check:  npm run test:one -- "boss: five bosses load with two or more phases"
Expect: 1 pass, 0 fail
If stuck: Keep the existing text arrays: other checks read them.

### S064.02  Change phase by health, time or event   [STD] [T1]
Goal:   A boss enters its next phase once, in order, when the health, time or event condition is met, and emits bossPhase.
Read:   src/core2/boss.ts, src/core2/step.ts, docs/v2/ORDER.md, src/core2/data/bosses.ts
Change: src/core2/boss.ts, src/core2/step.ts, docs/v2/ORDER.md, test/core2/boss.test.ts
Do:     1. Write the test "boss: phases advance once by health time and event" in test/core2/boss.test.ts. 2. Cases: healthBelow 0.66 at 0.65; seconds 30 at tick 900; event nestSilenced. A huge hit skips no phase: one per tick. 3. Add the boss system to step2 after damage and note it in docs/v2/ORDER.md.
Check:  npm run test:one -- "boss: phases advance once by health time and event"
Expect: 1 pass, 0 fail
If stuck: Phases never go back, even if health is restored.
Criteria: F6.2

### S064.03  Give each phase its own behaviour   [MAX] [T1]
Goal:   The boss's AI settings switch with the phase, so he holds, repositions or charges differently in each.
Read:   src/core2/boss.ts, src/core2/ai/combat.ts, src/core2/ai/states.ts
Change: src/core2/boss.ts, src/core2/ai/combat.ts, test/core2/boss.test.ts
Do:     1. Write the test "boss: behaviour differs from phase to phase" in test/core2/boss.test.ts. 2. Define union Behaviour: hold (stay at post), relocate (move after two shots), charge (close and melee). 3. Let src/core2/ai/combat.ts read an override from the foe's boss state. 4. Run the same seed in three phases; assert moved distances differ as expected.
Check:  npm run test:one -- "boss: behaviour differs from phase to phase"
Expect: 1 pass, 0 fail
If stuck: Boss-specific tricks belong to later boss operations in src/core2/bosses.
Criteria: F6.2

### S064.04  Allow capture only when data says   [STD] [T1]
Goal:   A capturable boss under 15 percent health surrenders when stunned or approached from behind within 3 m, and others never do.
Read:   src/core2/boss.ts, src/core2/ai/morale.ts, src/core2/throw.ts
Change: src/core2/boss.ts, test/core2/boss.test.ts
Do:     1. Write the test "boss: capture needs low health and stun or surround" in test/core2/boss.test.ts. 2. Cases: 14 percent and stunned yes; 16 percent no; 14 percent with soldier 2 m behind yes; baaz never. 3. On capture set the surrender state of src/core2/ai/morale.ts and emit bossDown with how: captured.
Check:  npm run test:one -- "boss: capture needs low health and stun or surround"
Expect: 1 pass, 0 fail
If stuck: Automatic fire must already skip surrendered men; assert it.

### S064.05  Build a two-phase dummy boss arena   [STD] [T1]
Goal:   Scenario dummyboss has a 300-health boss with two phases, and the test player beats him and sees both.
Read:   src/core2/boss.ts, src/core2/scenario.ts, src/core2/bot2.ts
Change: src/core2/scenarios/dummyboss.ts, src/core2/bot2.ts, test/core2/boss.test.ts
Do:     1. Write the test "boss: test player beats the two-phase dummy" in test/core2/boss.test.ts. 2. Arena 60 x 60 m with cover, one boss: 300 health, holds, then charges below half; no other foes. 3. Soldier: INSAS, 120 rounds, 2 patti. Seeds 1 to 10: at least 8 wins and both phases seen. 4. Register dummyboss in src/core2/scenarios/index.ts.
Check:  npm run test:one -- "boss: test player beats the two-phase dummy"
Expect: 1 pass, 0 fail
If stuck: Lower his damage in the scenario rather than changing weapon numbers.
Criteria: F6.2

### S064.06  Show the boss health bar with marks   [STD] [T5]
Goal:   While a boss is alerted the HUD shows his name, health bar and a mark at each health-based phase.
Read:   src/app2/hud2.ts, src/core2/boss.ts, src/render/hud2.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: boss bar has phase marks": below the step text, a mark at each healthBelow share, hidden before meeting and after he is down. 2. Draw it in src/render/hud2.ts; the passed part greys out. 3. Register see-scene boss_bar through openPlay2: dummyboss alerted, at 60 percent health. Run the test.
Check:  SEE: npm run see -- boss_bar; a name, a bar about six tenths full and a mark for each health phase show, clear of the map
Expect: name, bar, marks
If stuck: Bar must clear the map at top left in both layouts.
Criteria: F6.2

### S064.07  Change the boss's look each phase   [MAX] [T5]
Goal:   Each phase shows a different model detail, such as plates falling or a smoking coat, readable from the play camera.
Read:   design2/bosses.json, src/render/field2/foes.ts, src/core2/boss.ts
Change: src/render/field2/foes.ts
Do:     1. In src/render/field2/foes.ts scale a boss 1.15 and add parts by look id: plates, cloak, carbine, smoke, mask. 2. An unknown look id changes coat colour. 3. Register see-scene dummy_both in src/web/scenes.ts: the dummy in phase 1 and 2 side by side.
Check:  SEE: npm run see -- dummy_both; two figures, both taller than a normal foe beside them; one carries plate shapes the other lacks
Expect: two different silhouettes
If stuck: On the follow camera small buckles vanish; change big shapes.
Criteria: F6.2

### S064.08  Add the in-mission intro shot   [MAX] [T1]
Goal:   Meeting a boss turns look toward him, eased, for 3 to 5 seconds with his name, skippable, while the world is paused.
Read:   src/film/player.ts, src/film/timeline.ts, src/core2/boss.ts, src/app2/look.ts
Change: src/film/timeline.ts, src/film/player.ts, src/web/play2.ts, test/app2/bossfilm.test.ts
Do:     1. Write the test "boss film: intro lasts 3 to 5 s and skips" in test/app2/bossfilm.test.ts. 2. bossShot(boss, soldierPos, look) returns 4 s: look eases to his bearing in 1 s, slight push, name caption, eases back. 3. Add an in-mission mode to the player that sets look and draws over the live scene; assert the middle of the shot faces him within 5 degrees. 4. In play2 loop: on bossMet stop stepping, play once per attempt; Skip returns within 0.7 s.
Check:  npm run test:one -- "boss film: intro lasts 3 to 5 s and skips"
Expect: 1 pass, 0 fail
If stuck: Do not step the world during the shot, or replays drift.
Criteria: F6.4

### S064.09  Add the slow-motion defeat moment   [MAX] [T1]
Goal:   When a boss dies or is captured, the game runs slowly for 1.5 seconds with look turned toward him, then resumes.
Read:   src/film/player.ts, src/web/play2.ts, src/app/loop.ts, src/app2/look.ts
Change: src/film/timeline.ts, src/web/play2.ts, test/app2/bossfilm.test.ts
Do:     1. Write the test "boss film: defeat is 1.5 s slow and returns" in test/app2/bossfilm.test.ts. 2. defeatShot: 1.5 s real time at quarter speed, look eases to him, caption; captured shows hands up. Assert the facing. 3. Use loopSpeed from src/app/loop.ts so steps stay whole ticks.
Check:  npm run test:one -- "boss film: defeat is 1.5 s slow and returns"
Expect: 1 pass, 0 fail
If stuck: Restore normal speed even if the player leaves mid-shot.
Criteria: F6.4

### S064.10  Watch intro and defeat   [MAX] [T5]
Goal:   A recorded dummy fight shows the intro shot at the start and the slow defeat at the end.
Read:   src/core2/scenarios/dummyboss.ts, src/web/play2.ts, src/film/player.ts
Change: src/web/play2.ts, src/film/player.ts
Do:     1. Register watch-scenario boss_dummy in src/web/scenes.ts: bot2 fights the dummy boss, seed 1. 2. Make shots play during capture as in the game, slow motion included. 3. Inspect the sheet; fix camera clipping into cover.
Check:  WATCH: npm run watch -- boss_dummy 45 --size 1280x720; the view turns to the boss and his name shows, returns to the soldier, later shows his fall in slow motion for about 1.5 s, then normal speed
Expect: intro and defeat both seen
If stuck: If the fight runs longer than 45 s, lower dummy health.
Criteria: F6.4

### S064.11  Name the bosses in three languages   [STD] [T1]
Goal:   Five boss names, their one-line introductions and Skip appear correctly in Hinglish, Hindi and English and fit.
Read:   src/core2/data/bosses.ts, src/film/timeline.ts, src/core/data/strings.ts
Change: test/app2/bossfilm.test.ts, src/film/timeline.ts
Do:     1. Write the test "boss film: captions exist in three languages" in test/app2/bossfilm.test.ts. 2. Add name and one intro line for baaz, lohaa, saaya, barood, sargana. 3. Check fit in the 720-unit landscape caption band.
Check:  npm run test:one -- "boss film: captions exist in three languages"
Expect: 1 pass, 0 fail
If stuck: Sargana stays masked and nameless beyond that word; no real place.
Criteria: F6.4

### S064.12  Sound the boss sting   [MAX] [T5]
Goal:   Intro and defeat each have their own short synthesised sting.
Read:   src/web/mixer.ts, src/web/play2.ts
Change: src/web/mixer.ts, src/web/play2.ts
Do:     1. Add cues boss_in (low drum and rising brass, 2 s) and boss_down (one deep hit and fade, 1.5 s) to src/web/mixer.ts. 2. Register both and boss_all in src/web/cues.ts. 3. Play them with the two shots; skipping fades in 0.2 s.
Check:  HEAR: npm run hear -- boss_all; first a low drum with a rising tone, then a single deep impact that dies away; both clearly different from gunfire
Expect: two different stings
If stuck: Keep both under rifle volume so combat stays readable.

### S064.13  Let the soldier enter and leave a jeep   [STD] [T1]
Goal:   Within 2.5 m the soldier can enter a jeep, and leaving puts him on free ground beside it.
Read:   src/core2/types.ts, src/core2/step.ts, src/core2/los.ts
Change: src/core2/vehicle.ts, src/core2/data/vehicle.ts, src/core2/step.ts, test/core2/vehicle.test.ts
Do:     1. Write the test "jeep: enter within reach and leave onto free ground" in test/core2/vehicle.test.ts. 2. Vehicle: pos, heading, speed, health 600, seats driver, gunner, two passengers; numbers in data/vehicle.ts. 3. Enter at 2.5 m, refuse at 3 m; leaving picks a free side, else the rear; over 3 m/s no leaving. 4. Add jeep fields to Input2 and Vehicle to World2 in src/core2/types.ts.
Check:  npm run test:one -- "jeep: enter within reach and leave onto free ground"
Expect: 1 pass, 0 fail
If stuck: If both sides are blocked, use the rear.

### S064.14  Drive with the stick   [MAX] [T1]
Goal:   The stick drives the jeep at up to 12 m/s on road and 6 m/s off it, turning like a vehicle.
Read:   src/core2/vehicle.ts, src/core2/data/vehicle.ts, src/core2/zones.ts
Change: src/core2/vehicle.ts, src/core2/data/vehicle.ts, test/core2/vehicle.test.ts
Do:     1. Write the test "jeep: tops 12 on road and 6 off road" in test/core2/vehicle.test.ts. 2. Type in data/vehicle.ts: accelerate 5 m/s², brake 9, turn 1.8 rad/s falling to 1.2 at 12 m/s, reverse 3 m/s. 3. Road zone from src/core2/zones.ts decides the cap; stick back brakes, then reverses; walls stop it. 4. Assert both caps, turn radius about 3.3 m at 6 m/s and 10 m at 12, reverse 3 m/s, and speed 0 at a stone wall.
Check:  npm run test:one -- "jeep: tops 12 on road and 6 off road"
Expect: 1 pass, 0 fail
If stuck: Test at 30 Hz steps: check speed after 4 s.

### S064.15  Run over light cover   [STD] [T1]
Goal:   A jeep faster than 4 m/s flattens fences, crates and tin sheets, and stops against stone, sandbags and trees.
Read:   src/core2/vehicle.ts, src/core2/cover.ts, design2/cover.json
Change: src/core2/vehicle.ts, test/core2/vehicle.test.ts
Do:     1. Write the test "jeep: breaks light cover and stops at stone" in test/core2/vehicle.test.ts. 2. Light: fence, crate, tin_sheet. Breaking costs 10 jeep health and 2 m/s. 3. Stone, sandbag, tree, boulder: stop dead; above 8 m/s lose 40 health.
Check:  npm run test:one -- "jeep: breaks light cover and stops at stone"
Expect: 1 pass, 0 fail
If stuck: Foes hit above 6 m/s are knocked down and take 80.

### S064.16  Damage and wreck the jeep   [STD] [T1]
Goal:   Bullets and blasts lower jeep health, a rocket wrecks it, and at zero it burns, throws the crew out and stays as cover.
Read:   src/core2/vehicle.ts, src/core2/damage.ts, src/core2/blast.ts
Change: src/core2/vehicle.ts, test/core2/vehicle.test.ts
Do:     1. Write the test "jeep: takes damage and ends as a wreck" in test/core2/vehicle.test.ts. 2. Health 600; bullet does its damage x0.3, AP x0.6, blast full; one 84 mm hit destroys it. 3. At 0: crew ejected with 25 damage, jeep becomes cover kind wreck.
Check:  npm run test:one -- "jeep: takes damage and ends as a wreck"
Expect: 1 pass, 0 fail
If stuck: Crew hit chance inside is 0.5 of exposed.

### S064.17  Let passengers fire while riding   [STD] [T1]
Goal:   While riding, passengers but never the driver fire by the accuracy rule at enemies with a clear line inside their sight limit, in any direction.
Read:   src/core2/vehicle.ts, src/core2/fire.ts, src/core2/aim.ts
Change: src/core2/fire.ts, src/core2/aim.ts, test/core2/vehicle.test.ts
Do:     1. Write the test "jeep: passengers auto-fire and driver does not" in test/core2/vehicle.test.ts. 2. A passenger fires at a foe 30 m behind with a clear line, spends rounds and reloads; none at 90 m with iron sights. 3. Goli roko holds; surrendered never targeted; behind a wall no shot. 4. Above 6 m/s use half the weapon move number. The driver never fires.
Check:  npm run test:one -- "jeep: passengers auto-fire and driver does not"
Expect: 1 pass, 0 fail
If stuck: Surrendered men are never targets.

### S064.18  Make a gun-jeep follow roads   [MAX] [T1]
Goal:   An enemy gun-jeep enters at a fair road end, follows the road toward the soldier and then keeps 15 to 35 m from him.
Read:   src/core2/vehicle.ts, src/core2/ai/nav.ts, src/core2/ai/spawn.ts
Change: src/core2/vehicle.ts, test/core2/vehicle.test.ts
Do:     1. Write the test "gunjeep: follows the road and keeps distance" in test/core2/vehicle.test.ts. 2. It appears by the fair-entry rule of spawn.ts: 25 m or more away, no clear line within 150 m; assert both. 3. Steer by waypoints; slow to match inside 25 m. 4. Over the 30 s after first reaching 35 m: distance stays 15 to 35 m and within 3 m of the road.
Check:  npm run test:one -- "gunjeep: follows the road and keeps distance"
Expect: 1 pass, 0 fail
If stuck: If no road end is fair, it waits and retries each second.

### S064.19  Arm the gunner and stop on driver death   [STD] [T1]
Goal:   The gunner fires by the mounted-gun rules, and the gun-jeep stops when its driver dies.
Read:   src/core2/vehicle.ts, src/core2/mounted.ts, src/core2/types.ts
Change: src/core2/vehicle.ts, test/core2/vehicle.test.ts
Do:     1. Write the test "gunjeep: gunner overheats and driver death stops it" in test/core2/vehicle.test.ts. 2. Use src/core2/mounted.ts: 90 degree arc, overheats after 6 s of fire, 3 s to cool. 3. Driver dead: coast to stop under 2 s; gunner stays and can still fire.
Check:  npm run test:one -- "gunjeep: gunner overheats and driver death stops it"
Expect: 1 pass, 0 fail
If stuck: The gunner is a normal foe for hit chance, exposed from behind.

### S064.20  Draw both jeeps   [MAX] [T5]
Goal:   Our jeep and the gun-jeep read clearly apart in 3D, with seated crew, turning wheels and a wreck state.
Read:   src/render/valley/object-structures.ts, src/render/field2/world.ts, src/core2/vehicle.ts
Change: src/render/field2/world.ts, src/render/field2/foes.ts
Do:     1. Build a jeep from the part helpers makeTruck uses; wheels turn with speed; the gun-jeep has a post gun and darker paint. 2. Seat soldier and foe models; a wreck is black with smoke. No flags or marks. 3. Register see-scene jeeps in src/web/scenes.ts: ours, a gun-jeep and a wreck.
Check:  SEE: npm run see -- jeeps; three vehicles: an open jeep with visible driver, a darker one with a mounted gun and gunner, a burnt smoking wreck
Expect: three distinct vehicles
If stuck: Tell the jeeps apart by the gun post silhouette, not colour alone.

### S064.21  Add jeep buttons and hints   [STD] [T5]
Goal:   Beside a jeep an Enter button appears, and while driving the stick drives and an Exit button replaces combat buttons the driver cannot use.
Read:   src/app2/controls2.ts, src/app2/hud2.ts, src/core/data/strings.ts
Change: src/app2/controls2.ts, src/app2/hud2.ts, src/web/play2.ts, test/app2/hud2.test.ts
Do:     1. Write the test "hud: jeep buttons appear only when usable": Enter at 2.5 m; driving shows Exit and jeep health; fire-hold and healing stay as allowed. 2. Add strings Chadho, Utro, Gaadi in Hinglish, Hindi, English. 3. In src/web/play2.ts send the Enter and Exit taps to the vehicle's enter and leave input. 4. Register watch-scenario jeep_buttons: soldier beside a jeep; tap Enter at second 2, Exit at second 7. Run the test.
Check:  WATCH: npm run watch -- jeep_buttons 10 --size 1280x720; Enter shows beside the jeep; after the first tap the soldier is seated with Exit and jeep health; after the second he stands outside
Expect: in, then out
If stuck: Buttons stay off the crease in the square layout.

### S064.22  Sound the engine   [MAX] [T5]
Goal:   The jeep's engine idles, rises with speed and dies when wrecked.
Read:   src/web/mixer.ts, src/web/play2.ts, src/core2/vehicle.ts
Change: src/app2/engine.ts, src/web/mixer.ts, src/web/play2.ts, test/app2/engine.test.ts
Do:     1. Write the test "engine: pitch follows speed and stops": driveEngine(mixer, world, paused) with a fake mixer; pitch rises from 0 to 12 m/s; off on wreck and pause. 2. In mixer.ts add one looping engine voice, a crash hit and engineState() {on, pitch}; play2 calls driveEngine each frame. 3. Register cue jeep_run in src/web/cues.ts; run npm run hear -- jeep_run: idle, rise, crunch. 4. Register watch-scenario jeep_engine through openPlay2, printing engineState in a corner: drive, pause tap at 5, resume, wreck at 9.
Check:  WATCH: npm run watch -- jeep_engine 12 --size 1280x720; the corner pitch number rises while the jeep speeds up, reads off during pause, returns on resume and reads off after the wreck
Expect: pitch follows the jeep
If stuck: One voice updated per frame; never start a new one each step.

### S064.23  Survive a sixty-second chase   [MAX] [T1]
Goal:   In scenario chase the test player drives a road with a gun-jeep behind and is alive after 60 seconds on 8 of 10 seeds.
Read:   src/core2/vehicle.ts, src/core2/bot2.ts, src/core2/scenario.ts
Change: src/core2/scenarios/chase.ts, src/core2/bot2.ts, test/core2/vehicle.test.ts
Do:     1. Write the test "gunjeep: test player survives the chase on 8 of 10" in test/core2/vehicle.test.ts. 2. Scenario: 800 m winding road, our jeep, one passenger ally, gun-jeep at second 3, fences on the road. 3. bot2 enters and drives waypoints; over seeds 1 to 10 alive at second 60 on 8, and the gun-jeep fired in each. 4. Register chase in src/core2/scenarios/index.ts; tune gun damage in the scenario only.
Check:  npm run test:one -- "gunjeep: test player survives the chase on 8 of 10"
Expect: 1 pass, 0 fail
If stuck: At 12 m/s 800 m lasts 66 s; keep the road long enough.

### S064.24  Watch the chase   [MAX] [T5]
Goal:   A clip of the chase shows the camera keeping up, gunfire from both jeeps and fences breaking.
Read:   src/core2/scenarios/chase.ts, src/web/play2.ts, src/app2/look.ts
Change: src/web/play2.ts, src/render/field2/world.ts
Do:     1. Register watch-scenario chase in src/web/scenes.ts with bot2 driving. 2. Script look: ahead, then dragged toward the gun-jeep from second 8 to 16, then ahead. 3. Inspect the sheet; fix pops or clipping.
Check:  WATCH: npm run watch -- chase 30 --size 1280x720; our jeep is in every frame; from second 9 to 15 the gun-jeep is in the picture with muzzle flashes, at least one fence flies apart
Expect: chase readable throughout
If stuck: Show an edge arrow to the gun-jeep when it is off screen.

### S064.25  Phase gate: Sardar ka dhaancha aur gaadi   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S064/spec.md, specs/S064/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S064/tasks.md, docs/v2/SCORE.md, specs/S064/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
