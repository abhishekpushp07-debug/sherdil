Converged 2026-12-22

# P051 Night, storm, shells and rocks: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P051.01 [SOL] [T1] Test that night limits weapon aiming (repaired)
- [x] P051.02 [SOL] [T1] Test that night limits saathi aiming (repaired)
- [x] P051.03 [SOL] [T1] Move the hidden-enemy rule into one function (repaired)
- [x] P051.04 [SOL] [T1] Test flare timing on a night mission (repaired)
- [x] P051.05 [SOL] [T1] Test that roshni lifts night vision (repaired)
- [x] P051.06 [SOL] [T1] Test soldier speed in a blizzard (repaired)
- [x] P051.07 [SOL] [T1] Test enemy speed in a blizzard (repaired)
- [x] P051.08 [SOL] [T1] Test blizzard vision with and without night (repaired)
- [x] P051.09 [SOL] [T1] Test shell numbers for every shelled mission (repaired)
- [x] P051.10 [SOL] [T1] Test shell landing spread and damage (repaired)
- [x] P051.11 [SOL] [T1] Test boulder spawn and speed (repaired)
- [x] P051.12 [SOL] [T1] Test that a boulder damages once (repaired)
- [x] P051.13 [SOL] [T1] Test that boulders break on cover (repaired)
- [x] P051.14 [SOL] [T1] Test the march rule and aggro distance (repaired)
- [x] P051.15 [SOL] [T1] Test march spawn side (repaired)
- [x] P051.16 [SOL] [T1] Name the darkness states for drawing
- [x] P051.17 [SOL] [T5] Check the night and storm gradient
- [x] P051.18 [SOL] [T1] Make snow streaks a tested function
- [x] P051.19 [SOL] [T5] Check the snow streaks on screen
- [x] P051.20 [SOL] [T1] Make warning circles grow safely
- [x] P051.21 [SOL] [T5] Give the boulder a clear shadow
- [x] P051.22 [SOL] [T1] Cue sounds for flares and red circles
- [x] P051.23 [SOL] [T1] Cue sounds for boulders and wind
- [x] P051.24 [SOL] [T1] Play the weather sounds in game
- [x] P051.26 [SOL] [T1] Trace the live weather cue boundary
- [x] P051.25 [SOL] [T2] Phase gate: weather

### P051.01  Test that night limits weapon aiming   [SOL] [T1]
Goal:   A test proves no gun fires at an enemy farther than the night vision radius.
Read:   src/core/combat.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: night stops aiming past vision" in test/rules/weather.test.ts. 2. On mission 5 keep one sipahi 300 px east of the soldier and remove all others. 3. Call fireWeapons once without step and assert no fire event. 4. Move it to 200 px, set p.cd.insas to 0, call again and assert one fire event.
Check:  npm run test:one -- "weather: night stops aiming past vision"
Expect: 1 pass, 0 fail
If stuck: Do not call step, because the enemy walks into sight and the soldier then fires.

### P051.02  Test that night limits saathi aiming   [SOL] [T1]
Goal:   A test proves the saathi also cannot aim past the night vision radius.
Read:   src/core/combat.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: night limits saathi aim" in test/rules/weather.test.ts. 2. On mission 5 put one rifle saathi on its slot and one enemy 260 px from the saathi. 3. Call updateSaathi once and assert no shot was added. 4. Move the enemy to 200 px from the saathi, set its cd to 0 and assert one shot.
Check:  npm run test:one -- "weather: night limits saathi aim"
Expect: 1 pass, 0 fail
If stuck: Sight is measured from the saathi here, so take both distances from its position.

### P051.03  Move the hidden-enemy rule into one function   [SOL] [T1]
Goal:   The drawing code asks one tested function whether night or storm hides an enemy.
Read:   src/render/draw.ts, src/core/combat.ts
Change: src/render/weather.ts, src/render/draw.ts, test/rules/weather.test.ts
Do:     1. Write the test "weather: far enemy is hidden at night" in test/rules/weather.test.ts. 2. In it also assert the text of src/render/draw.ts contains isHidden(. 3. Add isHidden(w, e) in weather.ts: beyond vision plus 30 px, except bunker and boss. 4. Use isHidden in drawWorld and delete the old inline test there.
Check:  npm run test:one -- "weather: far enemy is hidden at night"
Expect: 1 pass, 0 fail
If stuck: Keep the 30 px margin, or enemies will pop in late at the edge.

### P051.04  Test flare timing on a night mission   [SOL] [T1]
Goal:   A test proves a flare starts every 32 seconds on mission 5 and lasts 6 seconds.
Read:   src/core/goals.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: flare fires on time and ends" in test/rules/weather.test.ts. 2. Call updateScript each tick on a fresh mission 5 world, without moving enemies. 3. Assert no flare at 31 seconds, one flare event at 32, and darkness again after 38.
Check:  npm run test:one -- "weather: flare fires on time and ends"
Expect: 1 pass, 0 fail
If stuck: Small float error adds up, so allow one tick either side of each time.

### P051.05  Test that roshni lifts night vision   [SOL] [T1]
Goal:   A test proves reveal time restores full sight at night but not in a storm.
Read:   src/core/combat.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: roshni lifts the night" in test/rules/weather.test.ts. 2. On mission 5 set p.reveal to 12 and assert vision returns 9999. 3. On mission 18 do the same and assert vision equals the blizzard value, 280.
Check:  npm run test:one -- "weather: roshni lifts the night"
Expect: 1 pass, 0 fail
If stuck: Do not change vision(); the storm limit is meant to stay.

### P051.06  Test soldier speed in a blizzard   [SOL] [T1]
Goal:   A test proves the soldier walks at the mission's blizzard speed factor.
Read:   src/core/sim.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: blizzard slows the soldier" in test/rules/weather.test.ts. 2. For missions 8, 14 and 18 step once with full right stick from open ground. 3. Assert the distance equals base speed times the mission factor times one tick.
Check:  npm run test:one -- "weather: blizzard slows the soldier"
Expect: 1 pass, 0 fail
If stuck: Ice or an obstacle changes speed, so place the soldier on clear ground first.

### P051.07  Test enemy speed in a blizzard   [SOL] [T1]
Goal:   A test proves walking enemies move at the mission's blizzard speed factor.
Read:   src/core/foes.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: blizzard slows the enemy" in test/rules/weather.test.ts. 2. For missions 8, 14 and 18 place one sipahi 200 px away on clear ground. 3. Step once and assert its distance moved equals speed times factor times one tick.
Check:  npm run test:one -- "weather: blizzard slows the enemy"
Expect: 1 pass, 0 fail
If stuck: Separation pushes enemies apart, so keep only one enemy in the world.

### P051.08  Test blizzard vision with and without night   [SOL] [T1]
Goal:   A test proves storm vision holds by day and the smaller limit wins when both apply.
Read:   src/core/combat.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: storm vision takes the smaller limit" in test/rules/weather.test.ts. 2. Assert vision is 300 on mission 8 and 360 on mission 14. 3. Assert mission 18 gives 280 both with and without a flare.
Check:  npm run test:one -- "weather: storm vision takes the smaller limit"
Expect: 1 pass, 0 fail
If stuck: A flare only lifts the night limit, never the storm limit.

### P051.09  Test shell numbers for every shelled mission   [SOL] [T1]
Goal:   A test proves each shelled mission drops the right count, radius, damage and fuse.
Read:   src/core/goals.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: shelling matches each mission table" in test/rules/weather.test.ts. 2. Loop over every mission with shelling and call updateScript until the first volley. 3. Assert blast count, radius, damage and fuse equal that mission's modifiers record.
Check:  npm run test:one -- "weather: shelling matches each mission table"
Expect: 1 pass, 0 fail
If stuck: The fuse counts down only in updateBlasts, so it still equals the table here.

### P051.10  Test shell landing spread and damage   [SOL] [T1]
Goal:   A test proves shells land within 200 px and hurt the soldier at most once each.
Read:   src/core/combat.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: shells land near and hit once" in test/rules/weather.test.ts. 2. Make one volley on mission 7 and assert both offsets are within 200 px. 3. Put the soldier inside one blast, run its fuse out, and assert one damage amount. 4. Put the soldier outside and assert no damage.
Check:  npm run test:one -- "weather: shells land near and hit once"
Expect: 1 pass, 0 fail
If stuck: Two blasts can overlap, so clear the list and add your own for damage checks.

### P051.11  Test boulder spawn and speed   [SOL] [T1]
Goal:   A test proves boulders appear on schedule, above the soldier, at the mission speed.
Read:   src/core/goals.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: boulders roll on the clock" in test/rules/weather.test.ts. 2. For missions 9 and 19 call updateScript until the first rock shot appears. 3. Assert time equals every, y is 760 px above, and x stays within the map. 4. Assert vel.y equals the mission speed and vel.x is zero.
Check:  npm run test:one -- "weather: boulders roll on the clock"
Expect: 1 pass, 0 fail
If stuck: The x position is random within 300 px and clamped 40 px from the edges.

### P051.12  Test that a boulder damages once   [SOL] [T1]
Goal:   A test proves one boulder takes its damage once while it rolls through the soldier.
Read:   src/core/combat.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: a boulder hurts only once" in test/rules/weather.test.ts. 2. Place one rock shot just above the soldier on mission 9, with obstacles cleared. 3. Call updateShots for two seconds and assert health fell by the boulder damage times scale.dmg.
Check:  npm run test:one -- "weather: a boulder hurts only once"
Expect: 1 pass, 0 fail
If stuck: Copy the mission before clearing obstacles, or other tests see the change.

### P051.13  Test that boulders break on cover   [SOL] [T1]
Goal:   A test proves rocks, posts and trucks stop a boulder but sandbags and wire do not.
Read:   src/core/combat.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: a boulder breaks on cover" in test/rules/weather.test.ts. 2. Build a copied mission with one obstacle directly between a boulder and the soldier. 3. For rock, post and truck assert the boulder is gone and health is full. 4. For sandbag and wire assert the soldier is hurt.
Check:  npm run test:one -- "weather: a boulder breaks on cover"
Expect: 1 pass, 0 fail
If stuck: COVER value 1 breaks boulders; the sandbag's 0.5 does not count.

### P051.14  Test the march rule and aggro distance   [SOL] [T1]
Goal:   A test proves marching enemies head for the far edge and turn on a near soldier.
Read:   src/core/foes.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: march walks down and turns close" in test/rules/weather.test.ts. 2. On mission 6 place a sipahi 300 px to one side and assert it walks down. 3. Place it 100 px away and assert it walks toward the soldier. 4. Push one past the exit line and assert leaks rose by one.
Check:  npm run test:one -- "weather: march walks down and turns close"
Expect: 1 pass, 0 fail
If stuck: The turn distance is MARCH_AGGRO, 120 px, so test well either side of it.

### P051.15  Test march spawn side   [SOL] [T1]
Goal:   A test proves bridge missions spawn every walking enemy at the far end.
Read:   src/core/foes.ts, test/rules/weather.test.ts
Change: test/rules/weather.test.ts
Do:     1. Write the test "weather: march enemies come from far end" in test/rules/weather.test.ts. 2. Step missions 6 and 16 for 20 seconds, picking card 0 whenever cards open. 3. Record each new enemy's first position, leaving out enemies with fixed true. 4. Assert each recorded one starts within 10 px of y 20.
Check:  npm run test:one -- "weather: march enemies come from far end"
Expect: 1 pass, 0 fail
If stuck: Enemies placed by the map have fixed set to true, so leave them out.

### P051.16  Name the darkness states for drawing   [SOL] [T1]
Goal:   One tested function says whether the screen is clear, night, storm or flare-lit.
Read:   src/render/weather.ts, src/render/draw.ts, test/app/weather.test.ts
Change: src/render/weather.ts, src/render/draw.ts, test/app/weather.test.ts
Do:     1. Write the test "weather: darkness picks night, storm or flare" in test/app/weather.test.ts. 2. In it also assert the text of src/render/draw.ts contains darkness(. 3. Add darkness(w) returning a union with kind clear, night, storm or flare and radius. 4. Make drawWorld draw the gradient or warm tint from that result, keeping tintAlpha.
Check:  npm run test:one -- "weather: darkness picks night, storm or flare"
Expect: 1 pass, 0 fail
If stuck: Mission 18 is night and storm together; a flare there leaves storm.

### P051.17  Check the night and storm gradient   [SOL] [T5]
Goal:   The dark gradient hides the far field while the soldier's surroundings stay clear.
Read:   src/render/draw.ts, src/render/weather.ts
Change: src/render/draw.ts
Do:     1. Run npm run build and open out/sher-choti.html. 2. Start mission 5, then mission 8, using the dev save import if they are locked. 3. Adjust only the two gradient stops if the soldier's surroundings look dim.
Check:  LOOK: npm run build, open missions 5 and 8 (import a save if locked): a clear circle surrounds the soldier, dark edges then white.
Expect: a clear circle around the soldier, dark by night and white in storm
If stuck: The gradient starts at 0.55 of vision; do not change vision itself.

### P051.18  Make snow streaks a tested function   [SOL] [T1]
Goal:   Streak positions come from one function that moves every streak down and to the right.
Read:   src/render/draw.ts, test/app/weather.test.ts
Change: src/render/weather.ts, src/render/draw.ts, test/app/weather.test.ts
Do:     1. Write the test "weather: snow streaks move down and right" in test/app/weather.test.ts. 2. In it also assert the text of src/render/draw.ts contains streak(. 3. Move the streak maths into streak(i, tick) in weather.ts with the same numbers. 4. Draw 70 streaks in drawWorld from that function.
Check:  npm run test:one -- "weather: snow streaks move down and right"
Expect: 1 pass, 0 fail
If stuck: Streaks wrap at the edges, so compare ticks where streak zero does not wrap.

### P051.19  Check the snow streaks on screen   [SOL] [T5]
Goal:   Seventy white streaks fall at different speeds without hiding enemies or warning circles.
Read:   src/render/weather.ts, src/render/draw.ts
Change: src/render/weather.ts
Do:     1. Run npm run build and open out/sher-choti.html. 2. Start mission 8 and watch for ten seconds. 3. Lower only the streak opacity if a red circle is hard to see.
Check:  LOOK: npm run build, open mission 8: white streaks move down-right at different speeds.
Expect: moving streaks, with enemies still easy to spot
If stuck: Do not add more streaks; 70 is the design number.

### P051.20  Make warning circles grow safely   [SOL] [T1]
Goal:   The filled part of each warning circle grows from the centre to the edge as its fuse burns.
Read:   src/render/draw.ts, test/app/weather.test.ts
Change: src/render/weather.ts, src/render/draw.ts, test/app/weather.test.ts
Do:     1. Write the test "weather: warning fill grows from zero to full" in test/app/weather.test.ts. 2. In it also assert the text of src/render/draw.ts contains warnFill(. 3. Add warnFill(blast) in weather.ts: one minus fuse over total, clamped to 0 and 1. 4. Use it in drawWorld and keep the outline size constant.
Check:  npm run test:one -- "weather: warning fill grows from zero to full"
Expect: 1 pass, 0 fail
If stuck: A fuse just below zero must not draw a circle bigger than the radius.

### P051.21  Give the boulder a clear shadow   [SOL] [T5]
Goal:   Each boulder casts a shadow ahead of it so the player sees where it is going.
Read:   src/render/draw.ts
Change: src/render/draw.ts
Do:     1. In the rock branch of drawWorld, replace the small shadow disc with a flat ellipse. 2. Place it 14 px below the boulder, one radius wide, at 25 percent black. 3. Run npm run build and start mission 9.
Check:  LOOK: npm run build, open mission 9: every rolling boulder has a dark oval just below it.
Expect: a rock with a soft oval shadow under its leading side
If stuck: Draw the shadow before the rock, or it covers the stone.

### P051.22  Cue sounds for flares and red circles   [SOL] [T1]
Goal:   weatherCues names flare on its event and warn once for each new red circle.
Read:   src/core/types.ts, src/core/combat.ts
Change: src/audio/weather-cues.ts, test/app/weather-cues.test.ts
Do:     1. Write the test "cues: flare and new red circle": one warn per blast added before or after updateBlasts. 2. In it also assert a second call on the same tick returns nothing. 3. Add weatherCues(w, state) returning cues and a new state holding tick and heard them blasts. 4. Return flare on the flare event, and warn when a them blast is not yet heard.
Check:  npm run test:one -- "cues: flare and new red circle"
Expect: 1 pass, 0 fail
If stuck: Shelling adds blasts after updateBlasts and enemies before it, so never judge newness by fuse.

### P051.23  Cue sounds for boulders and wind   [SOL] [T1]
Goal:   The same function names boulder once per new rock shot and wind every 60 storm ticks.
Read:   src/audio/weather-cues.ts, test/app/weather-cues.test.ts
Change: src/audio/weather-cues.ts, test/app/weather-cues.test.ts
Do:     1. Write the test "cues: new boulder and storm wind" in test/app/weather-cues.test.ts. 2. Return boulder when a rock shot still has its full life of 9. 3. Return wind when tick divides by 60 on blizzard missions, never on others. 4. Assert a repeated call on the same tick returns neither.
Check:  npm run test:one -- "cues: new boulder and storm wind"
Expect: 1 pass, 0 fail
If stuck: While cards are up the tick does not move, so the stored tick must block repeats.

### P051.24  Play the weather sounds in game   [SOL] [T1]
Goal:   playWeather plays flare, warn, boulder and wind cues once each, and main.ts calls it.
Read:   src/web/audio.ts, src/web/main.ts, design/sfx.json
Change: src/web/audio.ts, src/web/main.ts, test/app/weather-cues.test.ts
Do:     1. Write the test "cues: played once in game" with a fake globalThis.AudioContext counting sources. 2. Also assert playEvents plays no flare and main.ts contains playWeather( or watch(. 3. Copy warn, boulder and wind rows into SFX, add playWeather(w, state), and drop the old flare branch. 4. In main.ts call playWeather after each step, next to playEvents, keeping its state per mission.
Check:  npm run test:one -- "cues: played once"
Expect: 1 pass, 0 fail.
If stuck: play swallows errors, so the fake needs every audio method or nothing is counted.

### P051.25  Phase gate: weather   [SOL] [T2]
Goal:   Every success line of this phase points at code or a test, and the phase is marked Converged.
Read:   specs/P051/spec.md, specs/P051/tasks.md
Change: specs/P051/tasks.md
Do:     1. Walk each success line in spec.md and point at the code or test that meets it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line without a pointer is missing work, so add a new pocket line for it.

### P051.26  Trace the live weather cue boundary   [SOL] [T1]
Goal:   Check that the weather observer hears events after the full simulation step.
Read:   test/app/weather-cues.test.ts
Change: test/app/weather-cues.test.ts
Do:     Run four authored weather scripts in isolation and verify no duplicates on the next step.
Check:  npm run test:one -- "cues: real scripts"
Expect: Each script emits the expected cues once
If stuck: Keep the same indicators in both game views.

## Phase evidence

- test/rules/weather.test.ts covers weapon and companion sight, the flare clock, Roshni, wind, shelling, falling rocks and march. Boulders hit once and break on rock, post or truck. The 15 relocated checks keep these fixtures together.
- test/app/weather.test.ts checks the tactical gradient states, streak motion and warning growth. At 360 × 640 the mission 5 clear and outer radii were 137.5 and 287.5 logical px. Mission 8 used 165 and 345. Two frames each contained 70 white strokes moving down and right at different speeds. A staged warning stayed visible in snow.
- A Mission 9 capture showed both rolling rocks with a 24 × 12 radius oval placed 14 px lower. The 3D weather suite covers flare response and snow. The WebGL blast ring test checks fuse growth and edge contrast.
- test/app/weather-cues.test.ts verifies cue identity, same-tick suppression and the sound graph, including simultaneous Roshni and scripted illumination. A further test ran the actual step loop with combat spawns disabled for missions 5, 7, 8 and 9. Each weather event arrived once.
