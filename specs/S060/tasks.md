# S060 Din-raat aur mausam: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S060.01 [STD] [T1] Load six weathers from the table
- [ ] S060.02 [STD] [T1] Weather muffles sound
- [ ] S060.03 [STD] [T1] Thin air and storms slow breathing
- [ ] S060.04 [MAX] [T1] Change weather once on schedule
- [ ] S060.05 [MAX] [T1] Garmi meter falls in the cold
- [ ] S060.06 [STD] [T1] Zero garmi hurts one a second
- [ ] S060.07 [MAX] [T1] Fires and roofs stop the cold
- [ ] S060.08 [STD] [T1] Chai and heat pack pause cold
- [ ] S060.09 [MAX] [T4] Arena prints vision and cold numbers
- [ ] S060.10 [MAX] [T5] Draw dusk and night
- [ ] S060.11 [STD] [T5] Draw the orange dusk
- [ ] S060.12 [MAX] [T5] Draw fog that shortens sight
- [ ] S060.13 [MAX] [T5] Draw the driving blizzard
- [ ] S060.14 [STD] [T5] Draw the dark storm
- [ ] S060.15 [MAX] [T5] Lamps and fires matter at night
- [ ] S060.16 [MAX] [T5] Watch a storm roll in
- [ ] S060.17 [MAX] [T5] Show breath and cold on screen
- [ ] S060.18 [MAX] [T5] Wind, thunder and shivering sounds
- [ ] S060.19 [STD] [T1] Show garmi meter and weather
- [ ] S060.20 [STD] [T1] Weather words in three languages
- [ ] S060.21 [MAX] [T1] Foes feel night and cold too
- [ ] S060.22 [MAX] [T1] Bot uses cover of weather
- [ ] S060.23 [STD] [T1] Fingerprint weather and garmi
- [ ] S060.24 [STD] [T4] Measure frame cost in blizzard
- [ ] S060.25 [STD] [T2] Phase gate: Din-raat aur mausam

### S060.01  Load six weathers from the table   [STD] [T1]
Goal:   src/core2/data/weather.ts holds vision, sound, stamina and cold for all six weathers, equal to design2/weather.json, with one vision table left.
Read:   design2/weather.json, src/core2/data/index.ts
Change: src/core2/data/weather.ts, src/core2/data/index.ts, test/core2/weather.test.ts
Do:     1. Write the test "weather: six states match the table": vision 1,.8,.5,.6,.4,.4; sound 1,1,1,.9,.6,.5; stamina 1,1,1,1,.8,.8; cold 0,0,0,0,1,1. 2. Move WEATHER2 from data/index.ts into src/core2/data/weather.ts, add the other three numbers, and re-export it from index.ts. 3. The test compares every number with design2/weather.json; core files never import JSON.
Check:  npm run test:one -- "weather: six states match"
Expect: 1 pass, 0 fail
If stuck: Existing vision tests of phase 4 must stay green.

### S060.02  Weather muffles sound   [STD] [T1]
Goal:   Every noise radius is multiplied by the sound factor, read through one function that vision also uses.
Read:   src/core2/data/weather.ts, src/core2/noise.ts, src/core2/vision.ts, src/core2/ai/senses.ts
Change: src/core2/noise.ts, src/core2/weather.ts, src/core2/vision.ts, test/core2/weather.test.ts
Do:     1. Write the test "weather: a storm halves how far noise carries": INSAS 80 m is 40 in storm, 48 in blizzard, 72 in fog. 2. In src/core2/weather.ts export weatherFactor(world, key); vision.ts and noise.ts both read factors only through it. 3. Apply the sound factor once, where a noise is created. 4. Assert a foe at 50 m hears an INSAS in clear and not in storm.
Check:  npm run test:one -- "weather: a storm halves"
Expect: 1 pass, 0 fail
If stuck: Do not apply it a second time at hearing.
Criteria: G4.4

### S060.03  Thin air and storms slow breathing   [STD] [T1]
Goal:   Stamina refills at 14 a second times the weather factor, and times 0.7 on high altitude scenarios.
Read:   src/core2/stamina.ts, src/core2/weather.ts, src/core2/scenario.ts, src/core2/data/weather.ts
Change: src/core2/stamina.ts, src/core2/scenario.ts, test/core2/weather.test.ts
Do:     1. Write the test "weather: high altitude refills at 70 percent": 9.8 a second; blizzard 11.2; both 7.84. 2. Add highAltitude boolean to the scenario, default false. 3. Multiply only the refill; costs stay as they are.
Check:  npm run test:one -- "weather: high altitude refills"
Expect: 1 pass, 0 fail
If stuck: The 1.5 s lock-out at zero stays unchanged.
Criteria: B6.4

### S060.04  Change weather once on schedule   [MAX] [T1]
Goal:   A scenario may change weather once, at a set time or trigger, blending every factor over 10 seconds.
Read:   src/core2/weather.ts, src/core2/scenario.ts, src/core2/step.ts, src/core2/data/weather.ts
Change: src/core2/weather.ts, src/core2/scenario.ts, src/core2/step.ts, test/core2/weather.test.ts
Do:     1. Write the test "weather: one change blends over ten seconds": clear to blizzard at 60 s: vision 1.0, 0.7 at 65 s, 0.4 at 70 s; never twice. 2. Add shift {to, atSeconds or trigger id} to Scenario2; keep world.weather as the id and add weatherShift {from, to, t}. 3. weatherFactor blends from and to by t. Emit weatherComing {to} at the start and weatherChanged at the end.
Check:  npm run test:one -- "weather: one change blends"
Expect: 1 pass, 0 fail
If stuck: A second trigger after the change does nothing.
Criteria: B7.4

### S060.05  Garmi meter falls in the cold   [MAX] [T1]
Goal:   In a cold scenario the garmi meter starts at 100 and falls outside at the weather's cold rate each second.
Read:   src/core2/weather.ts, src/core2/data/weather.ts, src/core2/scenario.ts, design2/weather.json
Change: src/core2/cold.ts, src/core2/scenario.ts, src/core2/step.ts, test/core2/cold.test.ts
Do:     1. Write the test "cold: blizzard empties garmi in 100 seconds": cold clear scenario with coldRate 0.5 empties in 200 s; non-cold scenario never falls. 2. In src/core2/cold.ts keep garmi on the soldier; rate is weather cold, or the scenario coldRate if larger. 3. Scenario gets cold boolean and coldRate, default false and 0.
Check:  npm run test:one -- "cold: blizzard empties"
Expect: 1 pass, 0 fail
If stuck: Foes do not freeze; only the soldier has the meter.

### S060.06  Zero garmi hurts one a second   [STD] [T1]
Goal:   At zero garmi the soldier loses 1 health each second, ignoring armour, and can die of it.
Read:   src/core2/cold.ts, src/core2/damage.ts
Change: src/core2/cold.ts, src/core2/damage.ts, test/core2/cold.test.ts
Do:     1. Write the test "cold: at zero garmi health drops one a second": vest3 and helmet3: 10 s gives 90 health; from 5 health the soldier dies at 5 s. 2. Add a cold damage source that skips armour and does not cancel healing. 3. Emit coldHurt once a second; register the event in src/core2/types.ts.
Check:  npm run test:one -- "cold: at zero garmi"
Expect: 1 pass, 0 fail
If stuck: Cold must not count as a hit for actions cancelled by being hit.

### S060.07  Fires and roofs stop the cold   [MAX] [T1]
Goal:   Within 3 m of a fire or flare, or under a roof, cold damage stops and garmi climbs back.
Read:   src/core2/cold.ts, src/core2/placed.ts, src/core2/build.ts, src/core2/data/weather.ts
Change: src/core2/cold.ts, src/core2/data/weather.ts, src/core2/build.ts, test/core2/cold.test.ts
Do:     1. Write the test "cold: fire and roof stop damage and refill garmi": 2.9 m from fire adds 10 a second; under a roof adds 5; 3.5 m adds nothing. 2. Use isWarm from src/core2/placed.ts for fires and flares (3 m); do not write a second warmth test. 3. Put +10 and +5 a second in src/core2/data/weather.ts. 4. Read roof areas of placed prefabs; if build.ts drops them, keep them on the world.
Check:  npm run test:one -- "cold: fire and roof"
Expect: 1 pass, 0 fail
If stuck: Lamps give light, not heat.
Criteria: B7.2

### S060.08  Chai and heat pack pause cold   [STD] [T1]
Goal:   Garmi does not fall or hurt while the chai or heat pack pause from healing is running.
Read:   src/core2/cold.ts, src/core2/heal.ts, docs/v2/GEAR.md
Change: src/core2/cold.ts, test/core2/cold.test.ts
Do:     1. Write the test "cold: chai 60 s and heat pack 90 s hold garmi": use each item: value unchanged for that long, falls after; at zero no damage while paused. 2. In cold.ts skip loss and damage while coldPaused from src/core2/heal.ts is true. 3. Do not add timers or item effects; heal.ts already keeps them.
Check:  npm run test:one -- "cold: chai 60 s"
Expect: 1 pass, 0 fail
If stuck: Chai's other boosts are already done by phase 42; do not repeat them.

### S060.09  Arena prints vision and cold numbers   [MAX] [T4]
Goal:   The weather arena measures notice distance and seconds to first cold damage in all six states, matching the table.
Read:   tools/arena.ts, src/core2/weather.ts, src/core2/cold.ts
Change: tools/arenas/weather.ts, tools/arena.ts, src/core2/scenarios/weatheryard.ts
Do:     1. Add weatheryard: open 100 x 100 m, one bandookchi, one fire, one hut, cold; register weatheryard in src/core2/scenarios/index.ts. 2. Write tools/arenas/weather.ts, registered as arena weather in tools/arena.ts: for each state, step to farthest notice and first cold damage. 3. Expect 45, 36, 22.5, 27, 18, 18 m; 100 s in blizzard and storm. Exit 1 beyond 1 m or 1 s.
Check:  npm run arena -- weather
Expect: six rows OK, exit 0
If stuck: Measure by stepping the sim, not by multiplying constants.

### S060.10  Draw dusk and night   [MAX] [T5]
Goal:   Night shows a dark blue sky with a moon, and the light colour follows the weather state.
Read:   src/render/field2/world.ts, src/render/valley/atmosphere.ts, src/render/valley/moon.ts, src/core2/scenarios/weatheryard.ts
Change: src/render/field2/world.ts, src/render/valley/atmosphere.ts, src/core2/scenarios/weatheryard.ts
Do:     1. Drive the field from the weather state using atmosphere() and its light function; add a dusk palette. 2. Night reuses moonlitPass and the existing moon colour. 3. Register the see-scene weather-night in src/web/scenes.ts. Soldier faces the moon, a foe 15 m away, one lamp, one fire; also register weather-clear from the same camera.
Check:  SEE: npm run see -- weather-night --size 2400x1080; dark blue sky with a moon; the foe 15 m away has a readable outline; ground under lamp and fire visibly warmer in colour
Expect: moonlit, readable, warm pools
If stuck: Also capture clear and dusk and judge they differ at a glance. Keep the old game's look unchanged.
Criteria: G4.4

### S060.11  Draw the orange dusk   [STD] [T5]
Goal:   Dusk shows an orange sky and long warm light while the foe at 15 m stays readable.
Read:   src/render/field2/world.ts, src/render/valley/atmosphere.ts, src/core2/scenarios/weatheryard.ts
Change: src/render/valley/atmosphere.ts, src/core2/scenarios/weatheryard.ts
Do:     1. Add a dusk palette to the atmosphere used by the field: orange horizon, darker ground, warm low light. 2. Register the see-scene weather-dusk in src/web/scenes.ts. Same spot and camera as weather-night. 3. Leave the old game's atmosphere values unchanged.
Check:  SEE: npm run see -- weather-dusk --size 2400x1080; orange horizon below a darker upper sky; warm light on ground; foe 15 m away clearly visible against the snow
Expect: orange dusk
If stuck: Change colour and light only; sight numbers already exist.
Criteria: G4.4

### S060.12  Draw fog that shortens sight   [MAX] [T5]
Goal:   Fog hides far things behind a pale wall while the soldier and a 12 m foe stay clear.
Read:   src/render/field2/world.ts, src/render/valley/atmosphere.ts, src/core2/scenarios/weatheryard.ts, src/core2/weather.ts
Change: src/render/field2/world.ts, src/render/valley/atmosphere.ts, src/core2/scenarios/weatheryard.ts
Do:     1. Set fog distance from weatherFactor vision, measured from the soldier, so camera turn and zoom never reveal more. 2. Register the see-scene weather-fog in src/web/scenes.ts. Foes at 12 m and 40 m, a hut at 60 m. 3. Keep clear weather exactly as before.
Check:  SEE: npm run see -- weather-fog --size 2400x1080; foe at 12 m clear; foe at 40 m faint or hidden; hut at 60 m not visible; no snow streaks
Expect: pale fog
If stuck: Fog is grey-white, not dark; dark belongs to the storm.
Criteria: G4.4

### S060.13  Draw the driving blizzard   [MAX] [T5]
Goal:   A blizzard drives thick snow across the view while the soldier and a 12 m foe stay visible.
Read:   src/render/field2/world.ts, src/render/valley/atmosphere.ts, src/render/valley/spindrift.ts, src/core2/scenarios/weatheryard.ts
Change: src/render/field2/world.ts, src/render/valley/spindrift.ts, src/core2/scenarios/weatheryard.ts
Do:     1. Reuse the spindrift field: give snowfall a density, and keep the flakes around the camera as look turns. 2. Register the see-scene weather-blizzard in src/web/scenes.ts. Foes at 12 m and 40 m. 3. The old snowfall call keeps working for the old game.
Check:  SEE: npm run see -- weather-blizzard --size 2400x1080; slanted snow streaks across the whole view; soldier and foe at 12 m visible; foe at 40 m hidden or faint
Expect: three distinct looks
If stuck: Density follows the weather state; no second switch.
Criteria: G4.4

### S060.14  Draw the dark storm   [STD] [T5]
Goal:   A storm has a dim sky, snow and a brief lightning flash every 8 to 15 seconds.
Read:   src/render/field2/world.ts, src/render/valley/atmosphere.ts, src/core2/scenarios/weatheryard.ts
Change: src/render/field2/world.ts, src/render/valley/atmosphere.ts, src/core2/scenarios/weatheryard.ts
Do:     1. Dim sky and ground for storm, keeping the blizzard snow. 2. Add a flash of 0.15 s every 8 to 15 s, timed from the world tick. 3. Register the see-scene weather-storm in src/web/scenes.ts. Foes at 12 m and 40 m.
Check:  SEE: npm run see -- weather-storm --size 2400x1080; sky and ground clearly darker than clear weather; snow streaks present; soldier and foe at 12 m still visible
Expect: dark storm
If stuck: A flash must not turn the screen fully white.
Criteria: G4.4

### S060.15  Lamps and fires matter at night   [MAX] [T5]
Goal:   At night, fog and storm the lit circles stand out and a foe inside one is far easier to see.
Read:   src/render/field2/world.ts, src/render/valley/atmosphere.ts, src/core2/light.ts
Change: src/render/field2/world.ts, src/render/field2/foes.ts, src/core2/scenarios/weatheryard.ts
Do:     1. Dim unlit foes to silhouettes at night; lit foes render at full colour. 2. Keep ground pools visible through fog. 3. Register the see-scene weather-lamp in src/web/scenes.ts. At night, one foe under a lamp and one 14 m outside it.
Check:  SEE: npm run see -- weather-lamp --size 2400x1080; foe under the lamp drawn in full colour; the far foe a dim silhouette; a round light pool with a visible edge
Expect: lit foe stands out
If stuck: Do not make unlit foes invisible; rules decide what the soldier can target.
Criteria: G4.4

### S060.16  Watch a storm roll in   [MAX] [T5]
Goal:   The player sees a change coming: far sky darkens first, then over 10 s fog and snow close in.
Read:   src/render/field2/world.ts, src/render/valley/atmosphere.ts, src/core2/scenarios/weatheryard.ts
Change: src/render/field2/world.ts, src/render/valley/atmosphere.ts, src/core2/scenarios/weatheryard.ts
Do:     1. On weatherComing darken the far sky in the first 3 s, then blend fog, light and snow with the state's t. 2. Register the watch-scenario weather-shift in src/web/scenes.ts. Clear, then blizzard triggered at 5 s. 3. No frame may jump in brightness.
Check:  WATCH: npm run watch -- weather-shift 20; sky darkens before snow, smooth ten second blend, full blizzard by second 15, no sudden pop
Expect: smooth 10 s change
If stuck: Snow density must follow t, not switch on.
Criteria: B7.4

### S060.17  Show breath and cold on screen   [MAX] [T5]
Goal:   A cold soldier breathes white and frost creeps in from screen edges as garmi nears zero.
Read:   src/render/valley/breath.ts, src/render/field2/soldier.ts, src/render/hud2.ts, src/core2/scenarios/weatheryard.ts
Change: src/render/field2/soldier.ts, src/render/hud2.ts, src/core2/scenarios/weatheryard.ts
Do:     1. Reuse the breath effect from src/render/valley/breath.ts in cold scenarios. 2. Frost edge starts below 30 garmi, full at 0, clearing near fire. 3. Register the watch-scenario weather-cold in src/web/scenes.ts. Start at 35 garmi, wait, walk to the fire.
Check:  WATCH: npm run watch -- weather-cold 30; white breath puffs, frost grows from edges, melts away within a few seconds beside the fire
Expect: breath, frost, thaw
If stuck: Frost must never cover the centre third.

### S060.18  Wind, thunder and shivering sounds   [MAX] [T5]
Goal:   Wind, warning gust, thunder and shivering exist as five distinct synthesised cues driven by the weather.
Read:   src/web/mixer.ts, src/web/play2.ts, src/audio/sfx.ts, tools/hear.ts
Change: src/audio/sky.ts, src/web/play2.ts, src/web/cues.ts
Do:     1. In src/audio/sky.ts add wind strength per state, warning gust, thunder and shiver recipes. 2. Drive them from weather state, weatherComing and coldHurt; reuse setWind from src/web/mixer.ts. 3. Register the hear-cue sky in src/web/cues.ts: calm, gust, blizzard wind, thunder, shiver. 4. Export one function from src/audio/sky.ts mapping game events to cue names; play2 and the hear-cue sky both go through it. 5. The hear-cue sky feeds it scripted events in the order heard, never calling a recipe directly.
Check:  HEAR: npm run hear -- sky; quiet wind, a rising gust, loud howling wind, a thunder roll, then short shivering breaths
Expect: five parts, clearly different
If stuck: Wind must not mask footsteps fully.
Criteria: B7.4

### S060.19  Show garmi meter and weather   [STD] [T1]
Goal:   In cold scenarios the HUD shows a garmi bar with its trend, and always a weather icon.
Read:   src/app2/hud2.ts, src/render/hud2.ts, design2/screens.json
Change: src/app2/hud2.ts, src/render/hud2.ts, test/app2/weather.test.ts
Do:     1. Write the test "weather: HUD shows garmi trend and icon": falling, rising by fire, paused with chai; hidden in warm scenarios. 2. Add pure view fields and draw a snowflake bar under health and an icon by the mini-map. 3. Flash below 25.
Check:  npm run test:one -- "weather: HUD shows garmi"
Expect: 1 pass, 0 fail
If stuck: Trend uses an arrow shape, not only colour.
Criteria: B7.2

### S060.20  Weather words in three languages   [STD] [T1]
Goal:   Garmi, each weather name, the warning lines and the cold hints exist in Hinglish, Hindi and English.
Read:   src/core/data/strings.ts, src/app2/hud2.ts
Change: src/core/data/strings.ts, src/app2/hud2.ts, test/app2/weather.test.ts
Do:     1. Write the test "weather: every word has three language rows": Garmi, six names, Toofan aa raha hai, Aag ke paas jao. 2. Add rows and show the warning line for 4 s on weatherComing. 3. Show the cold hint once when garmi first drops below 25.
Check:  npm run test:one -- "weather: every word has"
Expect: 1 pass, 0 fail
If stuck: No real place names.

### S060.21  Foes feel night and cold too   [MAX] [T1]
Goal:   At night foes gather more at fires and carry torches, and in a blizzard idle foes move under roofs or fires.
Read:   src/core2/ai/routine.ts, src/core2/weather.ts, src/core2/light.ts, src/core2/placed.ts
Change: src/core2/ai/routine.ts, src/core2/light.ts, test/core2/weather.test.ts
Do:     1. Write the test "weather: idle foes seek fire in a blizzard": two posted foes reach fire or roof within 30 s; combat foes do not; a night patrol carries a torch. 2. On weatherChanged to blizzard or storm, routine foes within 30 m of warmth swap to fire routine; restore after. 3. Night patrols carry a torch light of radius 4 that follows them.
Check:  npm run test:one -- "weather: idle foes seek"
Expect: 1 pass, 0 fail
If stuck: Torches light the carrier, so a torch patrol is visible at full range.

### S060.22  Bot uses cover of weather   [MAX] [T1]
Goal:   The test player in a blizzard warms at fire when garmi falls below 30 and still clears the yard.
Read:   src/core2/bot2.ts, src/core2/cold.ts, src/core2/scenarios/weatheryard.ts
Change: src/core2/bot2.ts, test/core2/cold.test.ts
Do:     1. Write the test "cold: the bot warms itself and survives": 240 s blizzard run: garmi never stays at zero for 5 s; foe down. 2. Teach bot2: below 30 use chai or heat pack, else walk to nearest warmth until 80. 3. In fog or blizzard approach to within vision factor range before engaging.
Check:  npm run test:one -- "cold: the bot warms"
Expect: 1 pass, 0 fail
If stuck: Give the yard one chai and one heat pack.

### S060.23  Fingerprint weather and garmi   [STD] [T1]
Goal:   Replays of a shifting cold scenario match, and a changed garmi or shift value changes the fingerprint.
Read:   src/core2/fingerprint.ts, src/core2/weather.ts, src/core2/cold.ts, src/core2/scenarios/weatheryard.ts
Change: src/core2/fingerprint.ts, test/core2/weather.test.ts
Do:     1. Write the test "weather: shift and garmi change the fingerprint": two blizzard-shift runs match; altering garmi by 1 or shift t changes the value. 2. Hash weather id, weatherShift and garmi only when a shift or a cold scenario exists, so earlier golden runs stay unchanged. 3. Run npm run golden2; nothing may move.
Check:  npm run test:one -- "weather: shift and garmi"
Expect: 1 pass, 0 fail
If stuck: If golden2 moves, the new fields are hashed for scenarios without them.

### S060.24  Measure frame cost in blizzard   [STD] [T4]
Goal:   The blizzard yard, with a weather change in progress, keeps core step p99 under 4 ms.
Read:   tools/bench2.ts, src/core2/weather.ts, src/core2/cold.ts, src/core2/scenarios/weatheryard.ts
Change: tools/bench2.ts, src/core2/weather.ts, src/core2/cold.ts
Do:     1. Add bench2 case blizzard: 60 foes in blizzard with a shift in progress, 900 ticks. 2. Print one line `blizzard: p99 N ms`; exit 1 at 4 ms or more. 3. Fix any per-tick allocation in weather or cold.
Check:  npm run bench2
Expect: blizzard: p99 under 4 ms
If stuck: Time only the core step; the snow drawing is judged by its capture.

### S060.25  Phase gate: Din-raat aur mausam   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S060/spec.md, specs/S060/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S060/tasks.md, docs/v2/SCORE.md, specs/S060/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
