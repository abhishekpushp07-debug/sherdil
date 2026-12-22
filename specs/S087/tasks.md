# S087 Toofan, gola-baari, hawai rasad: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S087.01 [STD] [T1] Run the six storm phases on a clock
- [ ] S087.02 [STD] [T1] Move the wall between circles
- [ ] S087.03 [STD] [T5] Show the next circle before the wall moves
- [ ] S087.04 [STD] [T1] Damage rises with each phase
- [ ] S087.05 [STD] [T1] Cut vision and add cold inside
- [ ] S087.06 [MAX] [T1] Send squads to the next circle
- [ ] S087.07 [STD] [T1] Kill squads caught outside
- [ ] S087.08 [MAX] [T5] Raise the white wall in 3D
- [ ] S087.09 [MAX] [T5] Sound the storm, horn and shells
- [ ] S087.10 [MAX] [T5] Watch the wall arrive
- [ ] S087.11 [STD] [T5] Show storm time and distance
- [ ] S087.12 [STD] [T1] Mark shelling ten seconds ahead
- [ ] S087.13 [STD] [T1] Warn each shell on the ground
- [ ] S087.14 [STD] [T1] Shelter under roofs and hard cover
- [ ] S087.15 [STD] [T1] Kill foes and break soft cover
- [ ] S087.16 [MAX] [T5] Show the shelling
- [ ] S087.17 [STD] [T1] Drop supplies at 3, 6 and 9
- [ ] S087.18 [STD] [T1] Fill the crate from its own table
- [ ] S087.19 [MAX] [T1] Make the nearest squad contest it
- [ ] S087.20 [MAX] [T5] Watch the crate come down
- [ ] S087.21 [STD] [T1] Call a drop with the flare gun
- [ ] S087.22 [STD] [T1] Put missions 13 and 18 under storm
- [ ] S087.23 [STD] [T5] Say storm and drop lines in three languages
- [ ] S087.24 [MAX] [T1] Play a whole match with storm
- [ ] S087.25 [STD] [T2] Phase gate: Toofan, gola-baari, hawai rasad

### S087.01  Run the six storm phases on a clock   [STD] [T1]
Goal:   From landing the storm waits and shrinks six times with the table's seconds, ending closed at 800 s.
Read:   design2/royale.json, src/core2/data/royale.ts, src/core2/royale/populate.ts
Change: src/core2/royale/storm.ts, src/core2/data/royale.ts, test/core2/storm.test.ts
Do:     1. Write the test "storm: six phases wait and shrink by the table" in test/core2/storm.test.ts. 2. Type the six rows in data/royale.ts (wait, shrink, damage, share); assert equal to design2/royale.json. 3. Wait/shrink seconds: 120/90, 90/80, 70/70, 60/60, 45/45, 30/40. State union: waiting, shrinking, closed, with phase number. 4. stormAt(plan, seconds) is pure; assert 119.9 waiting, 120 shrinking, 210 waiting phase 2, 800 closed.
Check:  npm run test:one -- "storm: six phases wait and shrink by the table"
Expect: 1 pass, 0 fail
If stuck: The clock starts at landed, not at the helicopter.
Criteria: B4.1

### S087.02  Move the wall between circles   [STD] [T1]
Goal:   During a shrink the circle's centre and radius move evenly from the current circle to the planned next one.
Read:   src/core2/royale/storm.ts, src/core2/royale/populate.ts, src/core2/step.ts, docs/v2/ORDER.md
Change: src/core2/royale/storm.ts, src/core2/step.ts, docs/v2/ORDER.md, test/core2/storm.test.ts
Do:     1. Write the test "storm: wall slides evenly to the next circle" in test/core2/storm.test.ts. 2. Linear blend of centre and radius over the shrink; plan radii from populate.ts (1443 down by shares). 3. Assert halfway values and that the next circle always stays inside the moving one. 4. Export isOutside(state, point). Add the storm system to step2 and ORDER.md; emit circleShown at each wait start, wallMoves at shrink start.
Check:  npm run test:one -- "storm: wall slides evenly to the next circle"
Expect: 1 pass, 0 fail
If stuck: Nesting holds if centre offset is at most the radius difference.

### S087.03  Show the next circle before the wall moves   [STD] [T5]
Goal:   When a wait starts, the next circle is on the big map for the whole wait before the wall moves.
Read:   src/core2/royale/storm.ts, src/app2/bigmap.ts, src/web/play2.ts, src/render/hud2.ts
Change: src/app2/bigmap.ts, src/web/play2.ts, src/render/hud2.ts, test/app2/storm-hud.test.ts
Do:     1. Write the test "storm: next circle is on the map before the wall moves": bigmap view carries current and next circles at second 1, 119 and 211. 2. src/web/play2.ts passes the storm state to the big map and HUD views. 3. Draw wall solid and next circle white dashed, on the big map and in the corner map in src/render/hud2.ts. 4. Register see-scene storm_map: royale seed 7 at second 30, corner map tapped. Run the test.
Check:  SEE: npm run test:one -- "storm: next circle is on the map before the wall moves" && npm run see -- storm_map; the test passes and the big map shows a solid wall circle with a smaller white dashed next circle inside
Expect: test passes, two circles shown
If stuck: Corner HUD map shows the same two circles.
Criteria: B4.1

### S087.04  Damage rises with each phase   [STD] [T1]
Goal:   Outside the circle the soldier loses 1, 2, 3, 5, 8 or 10 health a second by phase, and nothing inside.
Read:   src/core2/royale/storm.ts, src/core2/damage.ts, design2/royale.json
Change: src/core2/royale/storm.ts, src/core2/step.ts, test/core2/storm.test.ts
Do:     1. Write the test "storm: damage a second follows the phase" in test/core2/storm.test.ts. 2. Put him 1 m outside for 10 s in each phase: lose 10, 20, 30, 50, 80, 100. 1 m inside: 0. 3. Damage ignores armour; phase 6 damage applies after closed. 4. Death cause storm for the death screen.
Check:  npm run test:one -- "storm: damage a second follows the phase"
Expect: 1 pass, 0 fail
If stuck: Phase 1 wall starts off the map's middle edges; test with a small built plan.
Criteria: B4.2

### S087.05  Cut vision and add cold inside   [STD] [T1]
Goal:   Outside the circle the soldier's sight limit and every foe's sight fall to 0.4, and the soldier's warmth falls 1 a second.
Read:   src/core2/royale/storm.ts, src/core2/vision.ts, src/core2/aim.ts, src/core2/cold.ts
Change: src/core2/vision.ts, src/core2/aim.ts, src/core2/cold.ts, test/core2/storm.test.ts
Do:     1. Write the test "storm: vision drops to 0.4 and cold counts" in test/core2/storm.test.ts. 2. Outside: sightLimit x0.4 (iron 80 gives 32, so no auto-fire at 40 m); a foe with 45 m vision sees 18 m. 3. Cold 1.0 a second outside; roof or fire stops cold, not storm damage. 4. With blizzard take the smaller factor, never both.
Check:  npm run test:one -- "storm: vision drops to 0.4 and cold counts"
Expect: 1 pass, 0 fail
If stuck: Do not multiply twice with blizzard: take the smaller factor.
Criteria: B4.3

### S087.06  Send squads to the next circle   [MAX] [T1]
Goal:   Squads, grouped or live, set out for a point in the next circle after a seeded delay of 0 to 30 seconds.
Read:   src/core2/royale/populate.ts, src/core2/royale/storm.ts, src/core2/ai/squad.ts
Change: src/core2/royale/populate.ts, src/core2/ai/squad.ts, test/core2/storm.test.ts
Do:     1. Write the test "storm: squads walk into the next circle" in test/core2/storm.test.ts. 2. After circleShown pick a cover point inside, per squad from seed; delay 0 to 30 s; use the coarse route. 3. Live squads run when outside, still fighting; assert 14 of 16 are inside by wallMoves end in phase 1.
Check:  npm run test:one -- "storm: squads walk into the next circle"
Expect: 1 pass, 0 fail
If stuck: Targets must be legal ground, never water.
Criteria: B4.4

### S087.07  Kill squads caught outside   [STD] [T1]
Goal:   Enemies outside the wall take the same damage as the soldier, can die of it, and lower Dushman bache.
Read:   src/core2/royale/populate.ts, src/core2/royale/storm.ts, src/core2/damage.ts
Change: src/core2/royale/populate.ts, src/core2/royale/storm.ts, test/core2/storm.test.ts
Do:     1. Write the test "storm: caught enemies take damage and die" in test/core2/storm.test.ts. 2. Grouped members and live foes lose the phase damage once a second. 3. Hold one squad outside in phase 3: 100 health men die in 34 s; enemiesLeft drops by the squad size.
Check:  npm run test:one -- "storm: caught enemies take damage and die"
Expect: 1 pass, 0 fail
If stuck: A storm death adds no kill to the soldier's count.
Criteria: B4.4

### S087.08  Raise the white wall in 3D   [MAX] [T5]
Goal:   The wall stands as a tall moving sheet of white snow, seen from inside and outside, and outside looks dim and thick.
Read:   src/render/field2/world.ts, src/render/field2/fx2.ts, src/core2/royale/storm.ts, tools/see.ts
Change: src/render/field2/fx2.ts, src/render/field2/world.ts
Do:     1. Draw vertical noise sheets 25 m tall along every arc of the circle within 320 m of the soldier. 2. Outside: fog distance x0.4 and denser snow. 3. Register see-scenes storm_edge and storm_inside in src/web/scenes.ts.
Check:  SEE: npm run see -- storm_edge && npm run see -- storm_inside; edge: a tall white wall crosses the ground, clear on one side, dim on the other; inside: snow streaks and ground hidden in the upper half of the picture; soldier visible in both
Expect: wall unmistakable
If stuck: At radius over 300 m the arc is nearly straight; build it by angle.
Criteria: B4.1

### S087.09  Sound the storm, horn and shells   [MAX] [T5]
Goal:   Cues exist for the wall's rising howl, its start horn, a falling shell whistle, the burst and the crate thud.
Read:   src/web/mixer.ts, src/web/play2.ts, src/core2/royale/storm.ts
Change: src/web/mixer.ts, src/web/play2.ts
Do:     1. Add to src/web/mixer.ts a looping howl (0 past 80 m from the wall) and cues wall_horn, shell_whistle, shell_burst, crate_thud. 2. Register them and storm_all in src/web/cues.ts: horn, 6 s approach, whistle, burst, thud. 3. In src/web/play2.ts drive the howl and horn from storm state; export one function per cue for later pockets; stop on pause.
Check:  HEAR: npm run hear -- storm_all; one low horn, wind growing clearly louder, then a falling whistle, a boom and one dull thud, in that order
Expect: five sounds in order
If stuck: Do not mask footsteps below half volume when far.

### S087.10  Watch the wall arrive   [MAX] [T5]
Goal:   A clip shows the wall sweeping over the standing soldier, the view dimming and health falling.
Read:   src/core2/royale/storm.ts, src/core2/scenarios/royale.ts, src/render/field2/fx2.ts
Change: src/core2/scenarios/royale.ts, src/render/field2/fx2.ts
Do:     1. In royale.ts add a variant: soldier 10 m inside, clock preset to the phase 3 shrink. 2. Register watch-scenario storm_arrive in src/web/scenes.ts. 3. Inspect the sheet; fix popping sheets or a wall that jumps. 4. Note the command, clip and the second the wall passes in evidence.md.
Check:  WATCH: npm run watch -- storm_arrive 15 --size 1280x720; the white wall moves steadily nearer, passes over the soldier, the ground beyond him dims and the health bar shortens
Expect: wall passes, health falls
If stuck: Set the clock in the scenario data, not by changing storm timings.
Criteria: B4.1

### S087.11  Show storm time and distance   [STD] [T5]
Goal:   The HUD shows seconds until the wall moves or stops, and metres to the safe circle when outside it.
Read:   src/app2/hud2.ts, src/core2/royale/storm.ts, src/render/hud2.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, test/app2/storm-hud.test.ts
Do:     1. Write the test "storm: hud shows time and distance to safety" in test/app2/storm-hud.test.ts. 2. Under the map: wait or shrink icon and m:ss; outside the next circle show distance and an edge arrow. 3. Red pulse edge outside the wall. Register see-scene storm_hud through openPlay2: soldier outside the next circle. Run the test.
Check:  SEE: npm run see -- storm_hud; a time in minutes and seconds under the map, metres to the circle and one edge arrow are readable
Expect: time, metres, arrow
If stuck: Use shape and text, not only red.

### S087.12  Mark shelling ten seconds ahead   [STD] [T1]
Goal:   Twice a match, at seeded times, a 40 m shelling area appears on the big map view 10 seconds or more before the first shell.
Read:   src/core2/royale/populate.ts, src/core2/step.ts, src/app2/bigmap.ts, docs/v2/ORDER.md
Change: src/core2/royale/shelling.ts, src/core2/step.ts, src/app2/bigmap.ts, test/core2/shelling.test.ts
Do:     1. Write the test "shelling: area shows 10 s before the first shell" in test/core2/shelling.test.ts. 2. Two seeded times between 150 and 600 s, centres inside the current circle. 3. State union idle, marked, firing; emit shellMarked; bigmapView carries the area while marked or firing; assert both. 4. Add the system to step2 and docs/v2/ORDER.md.
Check:  npm run test:one -- "shelling: area shows 10 s before the first shell"
Expect: 1 pass, 0 fail
If stuck: Shell count and size are new numbers; keep them as constants in shelling.ts.
Criteria: B5.1

### S087.13  Warn each shell on the ground   [STD] [T1]
Goal:   For 30 seconds a shell lands every 1.5 seconds, each shown by a ground warning 1.5 seconds before impact.
Read:   src/core2/royale/shelling.ts, src/core2/blast.ts
Change: src/core2/royale/shelling.ts, test/core2/shelling.test.ts
Do:     1. Write the test "shelling: every shell warns 1.5 s before impact" in test/core2/shelling.test.ts. 2. 20 shells, seeded points in the area; each warn event precedes its blast by 45 ticks. 3. Damage 150 at the centre to 0 at 6 m through src/core2/blast.ts; noise 150 m.
Check:  npm run test:one -- "shelling: every shell warns 1.5 s before impact"
Expect: 1 pass, 0 fail
If stuck: Warnings overlap: keep a list, not one slot.
Criteria: B5.2

### S087.14  Shelter under roofs and hard cover   [STD] [T1]
Goal:   A man under a roof or behind stone or sandbags takes nothing from a shell unless it lands within 1 m.
Read:   src/core2/royale/shelling.ts, src/core2/cover.ts, src/core2/zones.ts
Change: src/core2/royale/shelling.ts, test/core2/shelling.test.ts
Do:     1. Write the test "shelling: roof and hard cover save except direct hits" in test/core2/shelling.test.ts. 2. Cases: indoors 3 m away 0; behind stone on the far side 0; open 3 m hurt; indoors 0.5 m hurt. 3. Same rule for soldier and foes.
Check:  npm run test:one -- "shelling: roof and hard cover save except direct hits"
Expect: 1 pass, 0 fail
If stuck: Cover only helps when between the man and the impact.
Criteria: B5.3

### S087.15  Kill foes and break soft cover   [STD] [T1]
Goal:   Shells kill foes, live or grouped, and break wood, tin and ice cover while stone and sandbags stay.
Read:   src/core2/royale/shelling.ts, src/core2/royale/populate.ts, design2/cover.json
Change: src/core2/royale/shelling.ts, src/core2/royale/populate.ts, test/core2/shelling.test.ts
Do:     1. Write the test "shelling: foes die and soft cover breaks" in test/core2/shelling.test.ts. 2. Live foe in the open at 1 m dies; a crate 120, fence 80, tin 100 break; sandbag wall stays. 3. A group in the area loses up to 2 members by seed per barrage; enemiesLeft drops.
Check:  npm run test:one -- "shelling: foes die and soft cover breaks"
Expect: 1 pass, 0 fail
If stuck: Squads that see the mark leave the area first; grouped ones may not.
Criteria: B5.4

### S087.16  Show the shelling   [MAX] [T5]
Goal:   Warning circles fill on the ground and each shell bursts on its circle with flying earth.
Read:   src/render/field2/fx2.ts, src/core2/royale/shelling.ts, src/web/play2.ts
Change: src/render/field2/fx2.ts, src/web/play2.ts, src/core2/scenarios/royale.ts
Do:     1. Draw a ring that fills over 1.5 s, then burst and scorch. 2. Play the shell_whistle and shell_burst functions of pocket 9 on warn and impact. 3. In royale.ts add a variant with shells 8 to 15 m away; register watch-scenario shelling_close in src/web/scenes.ts.
Check:  WATCH: npm run watch -- shelling_close 12 --size 1280x720; three or more rings appear and fill, each followed by a burst at that same spot and a dark scorch
Expect: warnings then bursts
If stuck: The ring must read on snow: dark red with a black edge.

### S087.17  Drop supplies at 3, 6 and 9   [STD] [T1]
Goal:   At 3, 6 and 9 minutes a crate lands on a smoke marker that was announced 20 seconds earlier.
Read:   design2/royale.json, src/core2/royale/populate.ts, src/core2/royale/storm.ts, src/core2/step.ts
Change: src/core2/royale/airdrop.ts, src/core2/step.ts, src/core2/types.ts, test/core2/airdrop.test.ts
Do:     1. Write the test "airdrop: smoke 20 s before drops at 3 6 and 9" in test/core2/airdrop.test.ts. 2. Land times 180, 360, 540 s; smoke events at 160, 340, 520 s. 3. Point from seed: legal ground, inside the current circle, 40 m or more from the soldier. 4. Add to step2.
Check:  npm run test:one -- "airdrop: smoke 20 s before drops at 3 6 and 9"
Expect: 1 pass, 0 fail
If stuck: No roof spots: the crate must land on open ground.
Criteria: A7.1

### S087.18  Fill the crate from its own table   [STD] [T1]
Goal:   Each crate holds one khaas weapon or gear, jacket 3 or helmet 3, and two medkits, all durlabh or khaas.
Read:   src/core2/royale/airdrop.ts, design2/loot.json, design2/items.json
Change: src/core2/royale/airdrop.ts, test/core2/airdrop.test.ts
Do:     1. Write the test "airdrop: crate has only durlabh and khaas" in test/core2/airdrop.test.ts. 2. Pick one of sniper, rocket, designator, flaregun, att_scope8, adrenaline; plus vest3 or helmet3; plus 2 medkit. 3. Sniper comes with 10 ammo_.338_ap; rocket comes loaded, no separate ammo item. 4. Check tiers against design2/items.json over 500 seeds.
Check:  npm run test:one -- "airdrop: crate has only durlabh and khaas"
Expect: 1 pass, 0 fail
If stuck: Ball ammunition is tier aam: never put it in the crate.
Criteria: A7.2

### S087.19  Make the nearest squad contest it   [MAX] [T1]
Goal:   When smoke rises the nearest living squad moves to the crate, takes what is left and uses a better weapon or armour.
Read:   src/core2/royale/airdrop.ts, src/core2/royale/populate.ts, src/core2/ai/squad.ts, src/core2/loot.ts
Change: src/core2/royale/airdrop.ts, src/core2/royale/populate.ts, test/core2/airdrop.test.ts
Do:     1. Write the test "airdrop: nearest squad moves and uses the loot" in test/core2/airdrop.test.ts. 2. On smoke set that squad's goal to the crate; on arrival one man takes weapon and armour. 3. Assert it reaches within 10 m, the man's weapon or armour changes, and his body drops it on death. 4. Test 20 seeds: always at least one squad moving.
Check:  npm run test:one -- "airdrop: nearest squad moves and uses the loot"
Expect: 1 pass, 0 fail
If stuck: If the soldier emptied it first, the squad searches around it.
Criteria: A7.3

### S087.20  Watch the crate come down   [MAX] [T5]
Goal:   A helicopter passes and a parachute crate comes down onto red smoke.
Read:   src/core2/royale/airdrop.ts, src/render/field2/fx2.ts, src/web/play2.ts
Change: src/render/field2/fx2.ts, src/web/play2.ts, src/core2/scenarios/royale.ts
Do:     1. Smoke column from the smoke event; helicopter and parachute timed to the land second. 2. Play rotor_near and crate_thud from the events. 3. In royale.ts add a variant with a drop 20 m ahead; register watch-scenario airdrop_near.
Check:  WATCH: npm run watch -- airdrop_near 24 --size 1280x720; red smoke first, a helicopter passes, a crate under a parachute descends and rests where the smoke rises
Expect: crate lands on smoke
If stuck: Smoke must be visible through snow and above roofs.
Criteria: A7.1

### S087.21  Call a drop with the flare gun   [STD] [T1]
Goal:   One flare gun shot calls a crate to where it lands 25 seconds later, and nearby squads see it.
Read:   src/core2/royale/airdrop.ts, src/core2/launcher.ts, src/core2/royale/populate.ts
Change: src/core2/royale/airdrop.ts, src/core2/launcher.ts, test/core2/airdrop.test.ts
Do:     1. Write the test "airdrop: flare gun calls a crate in 25 s" in test/core2/airdrop.test.ts. 2. Fire; assert crate at flare point after 25 s with the airdrop table; second shot impossible. 3. Every squad within 300 m heads there.
Check:  npm run test:one -- "airdrop: flare gun calls a crate in 25 s"
Expect: 1 pass, 0 fail
If stuck: Flare into water or a wall: move to nearest legal ground.
Criteria: A7.4

### S087.22  Put missions 13 and 18 under storm   [STD] [T1]
Goal:   Operations 13 and 18 declare storm plans that step2 runs with the same storm code, and the test player still wins both.
Read:   src/core2/scenarios/op13.ts, src/core2/scenarios/op18.ts, src/core2/royale/storm.ts, src/core2/step.ts
Change: src/core2/scenarios/op13.ts, src/core2/scenarios/op18.ts, src/core2/step.ts, test/core2/storm.test.ts
Do:     1. Write the test "storm: operations 13 and 18 use the shared storm" in test/core2/storm.test.ts. 2. Optional scenario field storm: circles, waits, shrinks, damage. Operations had none before: add it; step2 runs it when present. 3. op13: one wait 600 s, shrink 300 s, from the whole map to radius 0 at the west edge, damage 5; exit covered after 840 s. 4. op18: circles on the summit 300, 220, 130, 40 m; three phases wait 120 shrink 120, damage 2. 5. Assert isOutside at the exit and bot2 wins 7 of seeds 1 to 10 for each.
Check:  npm run test:one -- "storm: operations 13 and 18 use the shared storm"
Expect: 1 pass, 0 fail
If stuck: If bot2 loses to the wall, teach it to move on; lengthen waits only last.

### S087.23  Say storm and drop lines in three languages   [STD] [T5]
Goal:   Circle, wall, shelling and supply drop events each show a banner in Hinglish, Hindi and English, shelling first when two clash.
Read:   src/core/data/strings.ts, src/app2/hud2.ts, src/core2/royale/storm.ts, src/web/play2.ts
Change: src/core/data/strings.ts, src/app2/hud2.ts, src/web/play2.ts, test/app2/storm-hud.test.ts
Do:     1. Write the test "storm: warnings exist in three languages": circleShown, wallMoves, shellMarked, smoke and crate landed each raise a banner in all three. 2. Lines of at most six words; one banner at a time for 3 s, shelling first on a clash. 3. src/web/play2.ts passes step2's events to the HUD banner. 4. Register see-scene storm_banner through openPlay2: royale seed 7, one second after landing. Run the test.
Check:  SEE: npm run see -- storm_banner; one readable banner announcing the next circle sits near the top without covering the soldier
Expect: circle banner shown
If stuck: Short lines: at most six words each.

### S087.24  Play a whole match with storm   [MAX] [T1]
Goal:   A royale run reports time, storm phase, drops, shells and enemies left, and a run held alive for 600 seconds sees three drops.
Read:   tools/play2.ts, src/core2/bot2.ts, src/core2/scenarios/royale.ts, src/core2/royale/populate.ts
Change: tools/play2.ts, src/core2/bot2.ts, src/core2/scenarios/royale.ts, test/core2/storm.test.ts
Do:     1. Write the test "storm: a full match reports phase and drops" in test/core2/storm.test.ts. 2. bot2 moves toward the next circle and avoids shell rings. 3. Line: royale seed=7 time=Ns storm=P drops=N shells=N left=L result=dead|alive. 4. In the test only, keep the soldier's health full for 600 s: assert drops=3, storm phase 4 or more, shells above 0. 5. Run npm run play2 -- royale 7; copy the line to evidence.md.
Check:  npm run test:one -- "storm: a full match reports phase and drops"
Expect: 1 pass, 0 fail
If stuck: The unkillable helper stays in the test file.
Criteria: G5.1

### S087.25  Phase gate: Toofan, gola-baari, hawai rasad   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S087/spec.md, specs/S087/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S087/tasks.md, docs/v2/SCORE.md, specs/S087/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
