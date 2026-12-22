# S086 Utarna, loot aur toliyan: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S086.01 [STD] [T1] Draw the helicopter line from the seed
- [ ] S086.02 [STD] [T1] Keep the landing within 150 m
- [ ] S086.03 [STD] [T1] Rope down with only the khukri
- [ ] S086.04 [STD] [T1] Size sixteen squads to sixty men
- [ ] S086.05 [STD] [T1] Compose squads by place tier
- [ ] S086.06 [STD] [T1] Give each squad routines in its place
- [ ] S086.07 [STD] [T1] Roll loot by place tier
- [ ] S086.08 [STD] [T1] Plan the storm circles by seed
- [ ] S086.09 [STD] [T1] Prove matches differ by seed
- [ ] S086.10 [MAX] [T1] Simulate far squads as groups
- [ ] S086.11 [MAX] [T1] Turn a group into foes in time
- [ ] S086.12 [STD] [T1] Fold distant foes back into groups
- [ ] S086.13 [STD] [T1] Count the enemies left
- [ ] S086.14 [STD] [T5] Show Dushman bache on screen
- [ ] S086.15 [STD] [T1] Write landing words in three languages
- [ ] S086.16 [STD] [T5] Show the line and take the tap
- [ ] S086.17 [MAX] [T5] Fly and rope in 3D
- [ ] S086.18 [MAX] [T5] Sound the rotor and rope
- [ ] S086.19 [MAX] [T5] Start a match from the home screen
- [ ] S086.20 [STD] [T1] Land the test player by choice
- [ ] S086.21 [STD] [T1] Arm the test player after landing
- [ ] S086.22 [MAX] [T1] Let the test player beat a squad
- [ ] S086.23 [STD] [T4] Print the match line in play2
- [ ] S086.24 [MAX] [T1] Hold the step budget with sixty enemies
- [ ] S086.25 [STD] [T2] Phase gate: Utarna, loot aur toliyan

### S086.01  Draw the helicopter line from the seed   [STD] [T1]
Goal:   Each seed gives a straight flight line that crosses the whole map, from one edge to another, over 30 seconds.
Read:   src/core2/royale/map.ts, docs/v2/ROYALE.md, src/core2/types.ts
Change: src/core2/royale/landing.ts, src/core2/types.ts, test/core2/royale-landing.test.ts
Do:     1. Write the test "landing: flight line crosses the map from the seed" in test/core2/royale-landing.test.ts. 2. Match phase union: flying, roping, ground. flightLine(seed): entry and exit on opposite edges. 3. Assert flight seconds 30; same seed same line; seeds 1 to 20 give 15 or more lines, each 1500 m or more inside the map.
Check:  npm run test:one -- "landing: flight line crosses the map from the seed"
Expect: 1 pass, 0 fail
If stuck: Use its own Rng stream so loot rolls do not shift.

### S086.02  Keep the landing within 150 m   [STD] [T1]
Goal:   A tapped target is moved to the nearest legal ground within 150 m of the flight line.
Read:   src/core2/royale/landing.ts, src/core2/royale/map.ts
Change: src/core2/royale/landing.ts, test/core2/royale-landing.test.ts
Do:     1. Write the test "landing: tap is held within 150 m of the line" in test/core2/royale-landing.test.ts. 2. Cases: a tap 140 m away kept, 400 m away pulled to 150 m, on the lake moved to legal shore still within 150 m. 3. landingFor(seed, tap) returns that point; no tap before the exit means the point under the helicopter at the end.
Check:  npm run test:one -- "landing: tap is held within 150 m of the line"
Expect: 1 pass, 0 fail
If stuck: If the whole band there is water, slide along the line.

### S086.03  Rope down with only the khukri   [STD] [T1]
Goal:   Choosing a point ropes the soldier down in 4 seconds, and he lands with the khukri, one patti and nothing else.
Read:   src/core2/royale/landing.ts, src/core2/step.ts, src/core2/inventory.ts, docs/v2/ORDER.md
Change: src/core2/royale/landing.ts, src/core2/step.ts, docs/v2/ORDER.md, test/core2/royale-landing.test.ts
Do:     1. Write the test "landing: soldier starts with khukri and one patti" in test/core2/royale-landing.test.ts. 2. Add the land input; flying waits, roping 4 s unhittable and unable to act, then ground. 3. During the 4 s a foe beside the rope neither senses nor hurts him and input does nothing. 4. Then assert no guns, khukri, bandage 1, no armour, no pack. Emit ropeStart and landed; add to step order.
Check:  npm run test:one -- "landing: soldier starts with khukri and one patti"
Expect: 1 pass, 0 fail
If stuck: Foes cannot sense him until he lands.

### S086.04  Size sixteen squads to sixty men   [STD] [T1]
Goal:   Every seed makes sixteen squads of 3 to 5 whose sizes add to exactly sixty.
Read:   src/core2/royale/map.ts, design2/royale.json, src/core2/types.ts
Change: src/core2/royale/populate.ts, test/core2/royale-populate.test.ts
Do:     1. Write the test "populate: sixteen squads of 3 to 5 make sixty" in test/core2/royale-populate.test.ts. 2. squadSizes(seed): start all at 3 (48), add 12 more at random, none above 5. 3. Assert count 16, each 3..5, sum 60, over 500 seeds.
Check:  npm run test:one -- "populate: sixteen squads of 3 to 5 make sixty"
Expect: 1 pass, 0 fail
If stuck: Sher Choti's two squads need at least 3 each, already true.
Criteria: G5.1

### S086.05  Compose squads by place tier   [STD] [T1]
Goal:   A squad's kinds follow its place's tier, and tier 4 squads hold a Sardar, a Bhaari and a Nishanchi.
Read:   src/core2/royale/populate.ts, design2/enemies.json, src/core2/royale/map.ts
Change: src/core2/royale/populate.ts, test/core2/royale-populate.test.ts
Do:     1. Write the test "populate: squad kinds follow the place tier" in test/core2/royale-populate.test.ts. 2. Tier 1: pehredar, bandookchi. Tier 2 adds dhaava, golabaaz. Tier 3 adds one of machinegun, radiowala, dhaalwala, topwala. 3. Tier 4: across Sher Choti's two squads at least one sardar, bhaari, nishanchi; fill bandookchi. 4. Assert over 200 seeds.
Check:  npm run test:one -- "populate: squad kinds follow the place tier"
Expect: 1 pass, 0 fail
If stuck: Phase 88 will replace one squad with the elite; keep composition a function.

### S086.06  Give each squad routines in its place   [STD] [T1]
Goal:   Each squad stands at its start point with patrol, post, fire, sleep or chat routines inside its place.
Read:   src/core2/royale/populate.ts, src/core2/ai/routine.ts, src/core2/royale/map.ts, src/core2/ai/squad.ts
Change: src/core2/royale/populate.ts, src/core2/scenarios/royale.ts, test/core2/royale-populate.test.ts
Do:     1. Write the test "populate: every squad has routines inside its place" in test/core2/royale-populate.test.ts. 2. Use squadStarts from map.ts after the landing is known. 3. At least one post and one patrol of 3 waypoints per squad, all legal and within the 60 m footprint. 4. Wire into scenario royale.
Check:  npm run test:one -- "populate: every squad has routines inside its place"
Expect: 1 pass, 0 fail
If stuck: A squad pushed out by the landing rule patrols around its new spot.

### S086.07  Roll loot by place tier   [STD] [T1]
Goal:   Containers at each place roll from the loot tables of its tier, so two seeds differ in places and contents and one seed repeats exactly.
Read:   src/core2/royale/chunks.ts, src/core2/containers.ts, design2/loot.json
Change: src/core2/royale/populate.ts, src/core2/royale/chunks.ts, test/core2/royale-populate.test.ts
Do:     1. Write the test "populate: loot differs by seed and repeats by seed" in test/core2/royale-populate.test.ts. 2. Place crate, locker, ammo_box, medical_bag, weapon_rack spots by place; rolls 3,3,2,2,1. 3. Seed 5 twice equal with 100 or more items; seeds 5 and 6 differ in spots and items. 4. Assert no khaas item on the ground.
Check:  npm run test:one -- "populate: loot differs by seed and repeats by seed"
Expect: 1 pass, 0 fail
If stuck: Khaas comes only from drops, bosses and secrets.
Criteria: A9.1

### S086.08  Plan the storm circles by seed   [STD] [T1]
Goal:   Each seed fixes six nested next circles from the shares 0.65, 0.6, 0.55, 0.5, 0.45 and 0, each inside the one before.
Read:   design2/royale.json, src/core2/royale/map.ts, src/core2/royale/populate.ts
Change: src/core2/royale/populate.ts, test/core2/royale-populate.test.ts
Do:     1. Write the test "populate: six seeded circles nest inside each other" in test/core2/royale-populate.test.ts. 2. Start circle centre 800,1200 radius 1443. Each radius = previous x share; centre offset at most the radius difference. 3. Keep centres 1 to 5 on legal ground. 4. Assert over 500 seeds; phase 87 reads this plan.
Check:  npm run test:one -- "populate: six seeded circles nest inside each other"
Expect: 1 pass, 0 fail
If stuck: Radii: 1443, 938, 563, 310, 155, 70, then 0.

### S086.09  Prove matches differ by seed   [STD] [T1]
Goal:   Across seeds 1 to 20, landing line, loot, squads and circles all differ, and one seed repeats all four.
Read:   src/core2/royale/landing.ts, src/core2/royale/populate.ts, src/core2/royale/chunks.ts
Change: test/core2/royale-populate.test.ts, src/core2/royale/populate.ts
Do:     1. Write the test "populate: seeds differ in line loot squads and circles" in test/core2/royale-populate.test.ts. 2. Export matchPlan(seed) from populate.ts joining line, squad sizes and kinds, circles and a loot digest. 3. Assert each part takes at least 15 distinct values over 20 seeds. 4. Assert matchPlan(7) deep equals itself.
Check:  npm run test:one -- "populate: seeds differ in line loot squads and circles"
Expect: 1 pass, 0 fail
If stuck: If parts move together, give each its own Rng stream.
Criteria: G10.1

### S086.10  Simulate far squads as groups   [MAX] [T1]
Goal:   Squads beyond 200 m exist as one record of place, state and strength, updated once a second.
Read:   src/core2/royale/populate.ts, src/core2/royale/map.ts, src/core2/ai/lod.ts, src/core2/types.ts
Change: src/core2/royale/populate.ts, src/core2/types.ts, src/core2/step.ts, test/core2/royale-populate.test.ts
Do:     1. Write the test "populate: far squads are groups without foe bodies": soldier at Base Camp, only foes within 200 m are in the world; groups hold the rest. 2. Group {id, pos, routine or moving, members with kind and hp}; step2 updates groups every 30th tick. 3. A moving group follows route(from, to) of src/core2/royale/map.ts, phase 85. 4. In the same test assert a moving group has not moved after 29 ticks and has moved 2.2 m after 30. Run it.
Check:  npm run test:one -- "populate: far squads are groups without foe bodies"
Expect: 1 pass, 0 fail
If stuck: Members keep health and ammunition while grouped.

### S086.11  Turn a group into foes in time   [MAX] [T1]
Goal:   A group becomes foes once within 200 m, or within the soldier's longest sight plus 40 m if larger, never within 25 m.
Read:   src/core2/royale/populate.ts, src/core2/ai/spawn.ts, src/core2/aim.ts, src/core2/royale/map.ts
Change: src/core2/royale/populate.ts, test/core2/royale-populate.test.ts
Do:     1. Write the test "populate: a group becomes foes at 200 m" in test/core2/royale-populate.test.ts. 2. R = max(200, longest sight carried or binoculars + 40). Iron: real from 200 m; 8x carried: from 360 m. 3. Sprint at all 14 places on 5 seeds with and without 8x: none appears nearer than R minus 5 m, none within 25 m. 4. A group farther than R never shoots.
Check:  npm run test:one -- "populate: a group becomes foes at 200 m"
Expect: 1 pass, 0 fail
If stuck: Groups stand at their routine spots when realised: they were always there.

### S086.12  Fold distant foes back into groups   [STD] [T1]
Goal:   Foes farther than R plus 50 m fold back into their group keeping health and deaths, so leaving and returning revives nobody.
Read:   src/core2/royale/populate.ts, src/core2/types.ts
Change: src/core2/royale/populate.ts, test/core2/royale-populate.test.ts
Do:     1. Write the test "populate: leaving and returning keeps the dead dead" in test/core2/royale-populate.test.ts. 2. Kill two, walk past R + 50, return: two fewer, wounded still wounded. 3. Fold only beyond R + 50 (R as in pocket 11); a squad in combat does not fold.
Check:  npm run test:one -- "populate: leaving and returning keeps the dead dead"
Expect: 1 pass, 0 fail
If stuck: Bodies remain as loot points in the chunk delta.

### S086.13  Count the enemies left   [STD] [T1]
Goal:   An enemies-left number starts at 60 and drops once for each man who dies by any cause, in groups or as foes.
Read:   src/core2/royale/populate.ts, src/core2/damage.ts, src/core2/types.ts
Change: src/core2/royale/populate.ts, src/core2/types.ts, test/core2/royale-populate.test.ts
Do:     1. Write the test "populate: enemies left counts every death once" in test/core2/royale-populate.test.ts. 2. enemiesLeft(world) = living foes plus living group members; surrendered men do not count as alive. 3. Kill by bullet, fall into water, a foe's grenade and a group death; assert 56. 4. Emit leftChanged.
Check:  npm run test:one -- "populate: enemies left counts every death once"
Expect: 1 pass, 0 fail
If stuck: Count from the roster, never by incrementing on events.
Criteria: G5.1

### S086.14  Show Dushman bache on screen   [STD] [T5]
Goal:   The HUD shows "Dushman bache" with the live number at top right in landscape and square, only in Akela Sher.
Read:   src/app2/hud2.ts, src/render/hud2.ts, design2/screens.json
Change: src/app2/hud2.ts, src/render/hud2.ts, test/app2/royale-hud.test.ts
Do:     1. Write the test "hud: dushman bache shows the live count": top right in both layouts; absent outside a royale. 2. Add it in src/app2/hud2.ts and draw it in src/render/hud2.ts with a short pulse on a drop. 3. Register see-scene royale_hud through openPlay2: royale seed 7, four enemies marked dead. Run the test.
Check:  SEE: npm run see -- royale_hud; Dushman bache 56 is readable at top right and covers neither the step text nor the soldier
Expect: 56 at top right
If stuck: It must not overlap the objective text or crease.

### S086.15  Write landing words in three languages   [STD] [T1]
Goal:   Akela Sher, enemies left, tap to rope down and landing hints exist in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts, src/app2/hud2.ts
Change: src/core/data/strings.ts, src/app2/hud2.ts, test/app2/royale-hud.test.ts
Do:     1. Write the test "hud: royale words exist in three languages" in test/app2/royale-hud.test.ts. 2. Keys for mode name, Dushman bache, rassi hint, outside-line hint, you-landed line. 3. Use them in hud2; run npm run validate.
Check:  npm run test:one -- "hud: royale words exist in three languages"
Expect: 1 pass, 0 fail
If stuck: Akela Sher is a title: keep it in all three.

### S086.16  Show the line and take the tap   [STD] [T5]
Goal:   While flying the big map shows the line, the 150 m band and the helicopter, and one tap sends the chosen landing.
Read:   src/app2/bigmap.ts, src/core2/royale/landing.ts, src/app2/controls2.ts
Change: src/app2/bigmap.ts, src/app2/controls2.ts, src/web/play2.ts, test/app2/royale-hud.test.ts
Do:     1. Write the test "bigmap: flight tap gives the landing input": view has line, band and helicopter by time; a tap returns land input with landingFor, a pan none. 2. Build that view in src/app2/bigmap.ts and the input in controls2.ts. 3. src/web/play2.ts shows it while flying and passes the tap's land input to step2. 4. Register watch-scenario royale_flight: royale seed 7, one tap inside the band at second 4. Run the test.
Check:  WATCH: npm run watch -- royale_flight 10 --size 1280x720; a line, a band and a moving helicopter show; after the second 4 tap the map closes and the soldier is near the tapped spot
Expect: tap lands there
If stuck: Show where the tap will really land before the soldier ropes.

### S086.17  Fly and rope in 3D   [MAX] [T5]
Goal:   After the tap a helicopter hovers over the point and the soldier slides down a rope to the ground.
Read:   src/render/field2/world.ts, src/render/field2/soldier.ts, src/render/valley/object-machines.ts, src/core2/royale/landing.ts
Change: src/render/field2/world.ts, src/render/field2/soldier.ts
Do:     1. Draw a helicopter with rotor, a rope and a sliding pose during the 4 s roping phase. 2. Camera comes down to the normal follow view on landing; helicopter leaves. 3. Register watch-scenario royale_land in src/web/scenes.ts.
Check:  WATCH: npm run watch -- royale_land 10 --size 1280x720; a helicopter hovers, the soldier slides down the rope, touches ground near the chosen point, the helicopter flies away
Expect: rope landing seen
If stuck: Build the chunk under the point before the soldier appears.

### S086.18  Sound the rotor and rope   [MAX] [T5]
Goal:   The helicopter thumps louder overhead, the rope hisses and boots land with a thud.
Read:   src/web/mixer.ts, tools/hear.ts, src/web/play2.ts
Change: src/web/mixer.ts, src/web/play2.ts
Do:     1. Add cues rotor_near, rope_slide and boots_land; register them and a cue land_all. 2. Play from ropeStart and landed events; rotor fades as it leaves. 3. Stop all three on pause. 4. Register the hear-cue in src/web/cues.ts.
Check:  HEAR: npm run hear -- land_all; a loud rotor thump, then a rough hiss of a sliding rope, then one heavy boot thud; the rotor then fades
Expect: rotor, hiss, thud
If stuck: Pitch the rope hiss well below the rotor slap so both are heard.

### S086.19  Start a match from the home screen   [MAX] [T5]
Goal:   An Akela Sher button on home gives a new seeded match each press and opens the flight map.
Read:   src/web/play2.ts, src/app/home.ts, src/core2/royale/landing.ts
Change: src/web/play2.ts, src/app/home.ts, test/app2/royale-hud.test.ts
Do:     1. Write the test "hud: home offers akela sher": the home action exists and two presses give two seeds. 2. Add the button beside Mission; seed from platform entropy, not core2. 3. play2 handles that action by building royale with the seed and showing the flight map of pocket 16. 4. Register watch-scenario royale_start: home screen, tap Akela Sher at second 2 through option taps. Run the test.
Check:  WATCH: npm run watch -- royale_start 6 --size 1280x720; the home screen shows an Akela Sher button; after the tap the flight map with line and band appears
Expect: button opens flight map
If stuck: Keep old home tests green: npm run test:app.

### S086.20  Land the test player by choice   [STD] [T1]
Goal:   bot2 lands at a tier 1 or 2 place whenever one lies within 150 m of the line, and reaches the ground on 10 of 10 seeds.
Read:   src/core2/bot2.ts, src/core2/royale/landing.ts, src/core2/royale/map.ts
Change: src/core2/bot2.ts, test/core2/royale-landing.test.ts
Do:     1. Write the test "landing: test player lands near a safe place" in test/core2/royale-landing.test.ts. 2. Export botLanding(seed) → {placeId or null, point}: the lowest-tier place, 1 or 2, centred within 150 m of the line, else null and midpoint. 3. Per seed 1 to 10, the test lists such places itself; if any, placeId is one of tier 1 or 2 and point equals landingFor(seed, its centre). 4. Assert phase ground within 1 m of that point, and at least one seed with a non-null placeId.
Check:  npm run test:one -- "landing: test player lands near a safe place"
Expect: 1 pass, 0 fail
If stuck: bot2 sends inputs only; it never edits the world.

### S086.21  Arm the test player after landing   [STD] [T1]
Goal:   After landing bot2 reaches a firearm with rounds within 60 seconds on 10 of 10 seeds.
Read:   src/core2/bot2.ts, src/core2/royale/map.ts, src/core2/containers.ts
Change: src/core2/bot2.ts, test/core2/royale-landing.test.ts
Do:     1. Write the test "landing: test player has a gun within 60 s" in test/core2/royale-landing.test.ts. 2. bot2 goes to the firearm spot of firearmFor, picks it up and ammunition, then helmet or vest nearby. 3. Assert on seeds 1 to 10.
Check:  npm run test:one -- "landing: test player has a gun within 60 s"
Expect: 1 pass, 0 fail
If stuck: 60 m at walking pace is 27 s; check pathing around walls.

### S086.22  Let the test player beat a squad   [MAX] [T1]
Goal:   bot2 lands, arms itself and kills its first whole squad on at least 8 of 10 seeds on Jawan.
Read:   src/core2/bot2.ts, src/core2/royale/populate.ts, src/core2/takecover.ts
Change: src/core2/bot2.ts, test/core2/royale-populate.test.ts
Do:     1. Write the test "populate: test player kills a first squad on 8 of 10" in test/core2/royale-populate.test.ts. 2. bot2: take cover, peek, heal under 50 with patti, khukri unaware men, move to the nearest squad in a tier 1 or 2 place. 3. Stop each run at first squad wiped or death, 300 s limit.
Check:  npm run test:one -- "populate: test player kills a first squad on 8 of 10"
Expect: 1 pass, 0 fail
If stuck: Improve bot2, not enemy numbers.

### S086.23  Print the match line in play2   [STD] [T4]
Goal:   npm run play2 -- royale <seed> plays landing to first squad and prints landed, armed, kills, left and time.
Read:   tools/play2.ts, src/core2/scenarios/royale.ts, src/core2/bot2.ts
Change: tools/play2.ts, test/core2/royale-populate.test.ts
Do:     1. Write the test "populate: play2 line shows landed armed kills left" in test/core2/royale-populate.test.ts. 2. Export the formatter: royale seed=7 landed=1 armed=1 kills=4 left=56 time=182s; assert it on a real run of seed 7. 3. Register nothing new; append to the royale line of pocket 14 of phase 85. 4. Run npm run play2 -- royale 7 and copy the line to evidence.md.
Check:  npm run play2 -- royale 7
Expect: line with landed, armed, kills, left
If stuck: Other squads dying lowers left without adding kills.

### S086.24  Hold the step budget with sixty enemies   [MAX] [T1]
Goal:   A test walks a full populated match on seeds 1 to 3 and finds the step under 4 ms p99.
Read:   tools/bench2.ts, src/core2/royale/populate.ts, src/core2/ai/lod.ts
Change: tools/bench2.ts, src/core2/royale/populate.ts, test/core2/bench.test.ts
Do:     1. Write the test "bench: populated royale holds 4 ms p99" in test/core2/bench.test.ts. 2. royaleWalk uses the real 16 squads and loot; also returns peak live foes. 3. Assert 60 enemies at start, peak live foes above 0, p99 under 4 ms on seeds 1 to 3. 4. If over, stagger group updates and realisation across steps.
Check:  npm run test:one -- "bench: populated royale holds 4 ms p99"
Expect: 1 pass, 0 fail
If stuck: Realising five foes at once is a spike: one per step.

### S086.25  Phase gate: Utarna, loot aur toliyan   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S086/spec.md, specs/S086/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S086/tasks.md, docs/v2/SCORE.md, specs/S086/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
