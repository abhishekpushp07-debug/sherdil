# S095 Awaaz 2.0: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S095.01 [STD] [T1] Put every gun's sound numbers in one table
- [ ] S095.02 [MAX] [T1] Work out pan, loudness and dullness from position
- [ ] S095.03 [MAX] [T1] Send placed sounds through the existing mixer
- [ ] S095.04 [STD] [T5] Add the late echo for far shots
- [ ] S095.05 [MAX] [T1] Turn each recipe into a timed layer plan
- [ ] S095.06 [MAX] [T5] Give suppressed and indoor shots their own tails
- [ ] S095.07 [MAX] [T5] Play every shot event from where it happened
- [ ] S095.08 [MAX] [T5] Add listening cues for direction and distance
- [ ] S095.09 [MAX] [T5] Pass a blind test on eight gun voices
- [ ] S095.10 [MAX] [T5] Give six surfaces their own step sounds
- [ ] S095.11 [MAX] [T5] Play steps and gear rattle in the game
- [ ] S095.12 [MAX] [T5] Give each material its impact and blast
- [ ] S095.13 [STD] [T5] Voice weapon handling, healing, melee and loot
- [ ] S095.14 [MAX] [T5] Give twelve enemy kinds and their states voices
- [ ] S095.15 [MAX] [T5] Hear enemies change state in the arena
- [ ] S095.16 [MAX] [T5] Add mortar, whistle and drone warnings
- [ ] S095.17 [STD] [T5] Add weather wind and the storm wall roar
- [ ] S095.18 [STD] [T1] Keep important sounds when voices run out
- [ ] S095.19 [MAX] [T1] Choose the music layer from the fight's state
- [ ] S095.20 [MAX] [T5] Compose five layers and crossfade over two seconds
- [ ] S095.21 [MAX] [T5] Drive music from the running mission
- [ ] S095.22 [MAX] [T1] Keep sound alive through pause, fold and switch
- [ ] S095.23 [STD] [T1] Prove every game event is voiced or silent
- [ ] S095.24 [MAX] [T5] Listen to one full fight and balance levels
- [ ] S095.25 [STD] [T2] Phase gate: Awaaz 2.0

### S095.01  Put every gun's sound numbers in one table   [STD] [T1]
Goal:   design2/sfx2.json holds crack Hz, body Hz and tail seconds for 9 guns, the recipes in src/audio/guns.ts match it, and every pair differs.
Read:   src/audio/guns.ts, design2/weapons.json
Change: design2/sfx2.json, src/audio/guns.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: nine guns differ in two of three layers": nine recipes exist, each equals its sfx2 row, and every pair differs. 2. Differs means 20% of the larger value in at least two of crack Hz, body Hz, tail seconds. 3. Rows (crack,body,tail): pistol 3200,260,0.18; smg 2400,200,0.12; shotgun 1400,75,0.55; insas 4200,170,0.35; ak 2300,120,0.45; carbine 5600,230,0.28. 4. Also lmg 1800,95,0.50; dmr 3600,110,0.70; sniper 4600,60,1.10. Store under "guns" with gain 0 to 1 per layer. 5. Set the recipes made in the gun phases to these numbers; keep their structure.
Check:  npm run test:one -- "sound: nine guns differ in two of three layers"
Expect: 1 pass, 0 fail
If stuck: Change numbers only if a pair fails, and write the changed row in the test's comment.

### S095.02  Work out pan, loudness and dullness from position   [MAX] [T1]
Goal:   A pure function in src/audio/positional.ts turns listener, source and reach into pan, gain, low-pass cutoff and echo.
Read:   src/audio/sfx.ts, design2/sfx2.json, src/app2/look.ts
Change: src/audio/positional.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: place gives pan gain cutoff and echo": check 10 m right, 10 m left, 40 m behind, 150 m ahead and one source beyond reach (silent). 2. pan = 0.9 x right-offset/max(d,1); gain = clamp(8/max(d,8), 0.06, 1); cutoff = clamp(16000 x 20/max(d,20), 900, 16000); behind: cutoff x0.7. 3. Beyond 100 m add echo: delay min(0.6, 0.12+(d-100)/340) s, gain 0.25. Screen-right and forward come from look; turning look 180 swaps the pan.
Check:  npm run test:one -- "sound: place gives pan gain cutoff and echo"
Expect: 1 pass, 0 fail
If stuck: Screen-right comes from look in src/app2/look.ts, not from the soldier's facing.
Criteria: I5.1

### S095.03  Send placed sounds through the existing mixer   [MAX] [T1]
Goal:   A sound started with a placement plays through a stereo panner and low-pass into the existing compressor, with mute still working.
Read:   src/web/mixer.ts, src/audio/positional.ts, test/app/fake-audio.ts
Change: src/web/mixer.ts, test/app/fake-audio.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: placed voice is panned filtered and muted": start a placed voice on the fake context and read the pan, filter cutoff and gain; 2. then setSound(false) stops it. 3. In src/web/mixer.ts add one function taking a recipe plus placement; chain source, filter, StereoPanner, gain, existing input. 4. If createStereoPanner is missing, connect without it. Disconnect all nodes on ended; add fake panner to the test context.
Check:  npm run test:one -- "sound: placed voice is panned filtered and muted"
Expect: 1 pass, 0 fail
If stuck: Do not build a second AudioContext or a second compressor.
Criteria: I5.1

### S095.04  Add the late echo for far shots   [STD] [T5]
Goal:   A shot placed beyond 100 m plays once directly and once later, quieter and duller, and a near shot plays once.
Read:   src/web/mixer.ts, src/audio/positional.ts
Change: src/web/mixer.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: far shot has one late echo": Run that test too. 2. count sources on the fake context for shots at 40 m and at 180 m, and read the second start time. 3. Schedule the echo at start + delay with 0.25 gain and half the cutoff. 4. An echo never takes a voice slot when the mixer is full; the direct shot wins. 5. Register hear-cue "echo" in src/web/cues.ts: one shot at 40 m, then at 3 s one at 180 m.
Check:  HEAR: npm run hear -- echo; one report at second 0; two at second 3, the second later, quieter and duller
Expect: 1 report, then 2
If stuck: Use the context clock for delay, never setTimeout.
Criteria: I5.1

### S095.05  Turn each recipe into a timed layer plan   [MAX] [T1]
Goal:   Each of the 9 recipes gives a pure plan of crack, body and tail with start times, which the placed mixer voice can play.
Read:   src/audio/guns.ts, design2/sfx2.json, src/web/mixer.ts
Change: src/audio/guns.ts, src/web/mixer.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: each gun shot schedules three layers": all 9 ids give crack at 0 ms, body within 5 ms, tail after body, with sfx2 numbers. 2. Reuse the recipes from the gun phases; add a pure planShot(id, shot) to src/audio/guns.ts, no new recipes. 3. Play the plan in src/web/mixer.ts: crack 25 ms, body 90 ms, tail for the table seconds. 4. Vary pitch plus or minus 3% by shot counter, no Math.random. The test also asserts two counters give different pitch.
Check:  npm run test:one -- "sound: each gun shot schedules three layers"
Expect: 1 pass, 0 fail
If stuck: A 800 rpm burst must stay under the voice cap: reuse one tail for shots closer than 120 ms.
Criteria: I5.2, D2.4

### S095.06  Give suppressed and indoor shots their own tails   [MAX] [T5]
Goal:   Suppressed, indoor and open shots of one gun give three different layer plans, and a point inside a roof area counts as indoor.
Read:   src/audio/guns.ts, design2/sfx2.json, src/core2/prefabs.ts, src/audio/positional.ts
Change: src/audio/guns.ts, design2/sfx2.json, src/audio/positional.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: suppressed and indoor tails differ": open, suppressed and indoor insas plans differ; a point inside a roof area is indoor. Run that test too. 2. Suppressed: crack gain x0.2, body x0.7, tail x0.35, all low-passed at 3000 Hz. 3. Indoor: tail length x0.6 plus reflections at 17, 29 and 41 ms. Outdoor: full tail plus one slap at 0.18 s, gain 0.2. 4. Add indoorAt(roofs, point) in positional.ts using the roof areas placed prefabs keep on the world; listener or shooter inside counts. 5. Store the numbers in design2/sfx2.json. 6. Register hear-cue "shot-places" in src/web/cues.ts: insas open at 0 s, suppressed at 2 s, indoor at 4 s.
Check:  HEAR: npm run hear -- shot-places; the shot at 2 s is far quieter; the shot at 4 s has a short tail with three quick reflections
Expect: 3 clearly different shots
If stuck: Roof areas come from design2/prefabs.json, kept on the world since phase 60; do not add a roof flag to zones.
Criteria: I5.2

### S095.07  Play every shot event from where it happened   [MAX] [T5]
Goal:   Each shot event, ours or theirs, plays its gun's layers at the shooter's position, suppressed and indoor where true.
Read:   src/web/play2.ts, src/audio/positional.ts, src/core2/fire.ts, src/audio/guns.ts
Change: src/web/play2.ts, src/audio/positional.ts, src/core2/fire.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: shot events map to placed gun cues": our insas, enemy ak 60 m left, suppressed pistol, 150 m sniper give four cues. Run that test too. 2. Add optional suppressed to the shot event in the register src/core2/types.ts; set it in src/core2/fire.ts; the test fires one real suppressed shot. 3. Add a pure event-to-cue function in positional.ts: id, placement, suppressed, indoor. Reach is 2 x the weapon's noise metres. 4. In src/web/play2.ts drain events once per step into the mixer, listener turned by look; our own shot plays centred at full gain. 5. Register hear-cue "shot-events" in src/web/cues.ts: our insas 0 s, enemy ak 60 m left 2 s, suppressed pistol 4 s, sniper 150 m 6 s.
Check:  HEAR: npm run hear -- shot-events; second 0 centred; second 2 from the left; second 4 quiet; second 6 heard twice, the echo duller
Expect: 4 shots as listed
If stuck: Events must be read once even when two frames draw the same step.
Criteria: I5.1, I5.2

### S095.08  Add listening cues for direction and distance   [MAX] [T5]
Goal:   A listener tells left from right and near from far on rendered stereo clips of the real placement and gun code.
Read:   tools/hear.ts, src/web/cues.ts, src/audio/positional.ts, src/audio/guns.ts
Change: src/web/cues.ts
Do:     1. Register cue "direction" in src/web/cues.ts: one insas shot at 10 m left, 10 m right, 15 m ahead, 90 m left, 180 m right. 2. Space shots 1.5 s apart, render stereo through the game's placement and layer functions, not copies. 3. Write the clip order to out/hear/direction.key.txt; listen first, write your five answers, then open the key. 4. Also register cue "direction-steps": snow steps walking from left to right at 6 m.
Check:  HEAR: npm run hear -- direction; all five shots match the key for side and near or far, and the far ones are duller with an echo
Expect: 5 of 5 correct
If stuck: If near and far are confused, widen the cutoff range before the gain range, then render again.
Criteria: I5.1

### S095.09  Pass a blind test on eight gun voices   [MAX] [T5]
Goal:   Astra names 8 guns correctly from sound alone on shuffled clips rendered by the game's own gun code.
Read:   src/web/cues.ts, design2/sfx2.json, src/audio/guns.ts
Change: src/web/cues.ts, design2/sfx2.json, src/audio/guns.ts
Do:     1. Register cue "blind-guns" in src/web/cues.ts: pistol, smg, shotgun, insas, ak, carbine, lmg, sniper, three shots each, at 10 m. 2. Order them by a seed argument; write the order to out/hear/blind-guns.key.txt, never to the console. 3. Also register "gun-reference" (same guns, named order). Listen to it once, then to the blind file; write eight names before opening the key. 4. Run with seeds 7 and 19. Tune design2/sfx2.json rows for any confused pair and repeat.
Check:  HEAR: npm run hear -- blind-guns 7; eight of eight guns are named correctly before the key file is opened, also with seed 19
Expect: 8 of 8, both seeds
If stuck: After three failed rounds, write the confused pairs in evidence.md and stop.
Criteria: D2.4

### S095.10  Give six surfaces their own step sounds   [MAX] [T5]
Goal:   Steps on snow, deep snow, wood, rock, grass and water have distinct recipes, and faster movement is louder than slower.
Read:   design2/sfx2.json, src/audio/sfx.ts, src/core2/zones.ts, src/audio/positional.ts
Change: design2/sfx2.json, src/audio/positional.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: steps differ by surface and speed": six surfaces give six different recipes; gain rises prone, crouch, walk, run, sprint. Run that test too. 2. Add "steps": snow 900 Hz soft, deep snow 450 Hz longer, wood 220 Hz knock, rock 2500 Hz click, grass 1600 Hz hiss, water 700 Hz splash. 3. Surface map: snow to snow, deepsnow to deep snow, indoor roof area to wood, rock, road and ice to rock, meadow and forest to grass, water to water. 4. Speed gain: prone 0.15, crouch 0.3, walk 0.55, run 0.8, sprint 1.0. Reach in metres comes from the step event's loudness. 5. Register hear-cue "step-surfaces" in src/web/cues.ts: six surfaces 2 s apart, then snow from prone to sprint.
Check:  HEAR: npm run hear -- step-surfaces; six different step sounds at 0, 2, 4, 6, 8, 10 s; then five steps each louder than the last
Expect: 6 surfaces, 5 rising
If stuck: Surface comes from the step event and zones; if no map has water or deep snow, keep the recipe and cover it by test.
Criteria: I5.2

### S095.11  Play steps and gear rattle in the game   [MAX] [T5]
Goal:   Our and enemy step events play placed surface sounds, and a heavy pack adds a rattle that a light one does not.
Read:   src/audio/positional.ts, src/web/play2.ts, src/core2/inventory.ts
Change: src/audio/positional.ts, src/web/play2.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: heavy pack rattles and enemy steps are placed": carried weight above 60% of capacity adds a rattle cue on every second step. Run that test too. 2. an enemy step 8 m left pans left. 3. Rattle gain = (weight/capacity - 0.6) x 2.5, at most 1. Enemy steps beyond 25 m are dropped. 4. Extend the event-to-cue function and call it from src/web/play2.ts. 5. Register hear-cue "steps-rattle" in src/web/cues.ts: our steps, light pack to 4 s, heavy to 8 s, then an enemy 8 m left.
Check:  HEAR: npm run hear -- steps-rattle; no rattle before second 4; rattle on every second step until 8; then steps from the left
Expect: rattle, then left
If stuck: Never let steps push out a gunshot: give steps the lowest voice priority but one.
Criteria: I5.1, I5.2

### S095.12  Give each material its impact and blast   [MAX] [T5]
Goal:   Bullet impacts on wood, tin, sandbag, stone, ice, earth and flesh, and blasts, each have their own cue placed at the impact.
Read:   design2/sfx2.json, src/audio/positional.ts, design2/cover.json, src/core2/types.ts
Change: design2/sfx2.json, src/audio/positional.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: seven impact materials and blasts have cues": Run that test too. 2. each material maps to a different recipe and a blast maps to a three-layer cue with echo beyond 100 m. 3. Add "impacts": wood 320 Hz, tin 2800 Hz ring 0.25 s, sandbag 180 Hz, stone 3500 Hz, ice 5200 Hz, earth 140 Hz, flesh 260 Hz. 4. A near miss within 1.5 m of us adds a 6 kHz whip, 40 ms, panned to the side it passed. 5. Register hear-cue "impacts" in src/web/cues.ts: wood, tin, sandbag, stone, ice, earth, flesh, blast, 1.5 s apart.
Check:  HEAR: npm run hear -- impacts; eight sounds 1.5 s apart, no two alike, tin rings, the blast at 10.5 s is loudest
Expect: 8 different sounds
If stuck: Flesh impact is a dull thud only; no voice cry from our soldier beyond the existing hurt cue.
Criteria: I5.2

### S095.13  Voice weapon handling, healing, melee and loot   [STD] [T5]
Goal:   reload_start, reload_mid, reload_done, swap, dry, heal, throw, melee, picked and containerOpened each play a distinct cue.
Read:   design2/sfx2.json, src/core2/types.ts, src/core2/step.ts, src/audio/positional.ts
Change: design2/sfx2.json, src/audio/positional.ts, src/core2/step.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: handling events each have their own cue": the ten events in the goal each yield a cue, no two recipes alike. Run that test too. 2. Add missing swap, heal, throw or melee events to types.ts and emit each once in step.ts; the test swaps, heals, throws and swings. 3. Add "handling" rows to design2/sfx2.json, 40 to 300 ms; picked and containerOpened keep the loot cues of phase 45. 4. Route through event-to-cue: centred for us, placed for enemies within 15 m. Run npm run golden2. 5. Register hear-cue "handling" in src/web/cues.ts: the ten events in the goal order, 1 s apart.
Check:  HEAR: npm run hear -- handling; ten sounds at seconds 0 to 9, one per second, no two alike, none missing
Expect: 10 of 10
If stuck: Skipping a name is not allowed; all ten must have an emitter and a cue.
Criteria: I5.2

### S095.14  Give twelve enemy kinds and their states voices   [MAX] [T5]
Goal:   The 12 kinds keep base pitches at least 8 Hz apart, and seven awareness states sound with seven different pitch contours.
Read:   design2/sfx2.json, design2/enemies.json, src/audio/sfx.ts, src/core2/ai/barks.ts
Change: design2/sfx2.json, src/audio/sfx.ts, src/audio/positional.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: enemy voices differ by kind and state": read the pitch each voice in sfx.ts actually plays; 12 kinds differ by 8 Hz or more. 2. Start from each kind's tone in src/audio/sfx.ts; make sfx.ts play the sfx2.json pitch. Run that test too. 3. suspicious, alert, combat, search, lost, flee, surrender have different contours. 4. Base pitch 95 to 200 Hz. Contour: suspicious rises once, alert two sharp notes, combat short bark, search long falling, surrender trembling. 5. Sardar is lowest and slowest, pehredar gravelly, dhaava high and fast. No words; captions already carry meaning. 6. Register hear-cue "kind-voices" in src/web/cues.ts: all 12 kinds say alert, 1.5 s apart, then one bandookchi through seven states.
Check:  HEAR: npm run hear -- kind-voices; twelve barks of different pitch 1.5 s apart, then seven whose pitch shapes all differ
Expect: 12 pitches, 7 shapes
If stuck: Voices must not imitate any real language or chant.
Criteria: I5.2

### S095.15  Hear enemies change state in the arena   [MAX] [T5]
Goal:   Enemy barks play at the speaker's position, and a listener hears suspicious, alert, combat, search and surrender as different.
Read:   src/web/cues.ts, src/web/play2.ts, src/audio/positional.ts, src/core2/ai/barks.ts
Change: src/web/cues.ts, src/web/play2.ts, src/audio/positional.ts
Do:     1. In the event-to-cue function, map each bark event to its kind and state voice; call it from src/web/play2.ts. 2. Register cue "enemy-states" in src/web/cues.ts: one bandookchi barks suspicious, alert, combat, search, surrender, 2 s apart, moving left to right. 3. Register cue "enemy-kinds": all 12 kinds say the alert tone in table order.
Check:  HEAR: npm run hear -- enemy-states; five barks 2 s apart: one rise, two notes, one short, one long fall, one tremble; each further right than the last
Expect: 5 barks, 5 shapes, moving right
If stuck: If two states sound alike, change the contour, not only the pitch.
Criteria: I5.1, I5.2

### S095.16  Add mortar, whistle and drone warnings   [MAX] [T5]
Goal:   A mortar launch thumps at its pit, the falling shell whistles over its target, and a drone whines louder and higher as it nears.
Read:   design2/sfx2.json, src/audio/positional.ts, src/core2/types.ts, src/core2/blast.ts
Change: design2/sfx2.json, src/audio/positional.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: mortar warns and drone rises with nearness": whistle starts 1.5 s before impact at the target point. Run that test too. 2. drone gain and pitch rise from 60 m to 5 m. 3. Also assert that the loop list has one drone voice per living drone and none for a dead one. 4. Thump 60 Hz 0.25 s; whistle 1800 to 500 Hz over the warning; drone 180 Hz at 60 m up to 320 Hz at 5 m. 5. Stop every drone loop when the mission ends. 6. Register hear-cue "warnings" in src/web/cues.ts: mortar thump 0 s, whistle and impact 3 s, a drone closing 60 to 5 m from 6 to 12 s.
Check:  HEAR: npm run hear -- warnings; thump at second 0, falling whistle before the blast at 3, drone rising in pitch and loudness from 6 to 12
Expect: 3 warnings in order
If stuck: The warning must be audible during full combat: give it the priority of a blast.
Criteria: I5.2

### S095.17  Add weather wind and the storm wall roar   [STD] [T5]
Goal:   Wind level follows the six weathers, and the royale storm wall roars louder the nearer its edge is.
Read:   src/web/mixer.ts, design2/weather.json, src/web/play2.ts, src/core2/royale/storm.ts
Change: src/audio/positional.ts, src/web/play2.ts, design2/sfx2.json, test/app2/sound.test.ts
Do:     1. Write the test "sound: wind follows weather and wall roar rises": clear, dusk, night, fog, blizzard, storm give wind levels 0.12, 0.10, 0.08, 0.06, 0.28, 0.34. Run that test too. 2. roar rises from 80 m to 0 m. 3. Reuse the looping wind voice in the mixer for levels; put the numbers in design2/sfx2.json. 4. Add one roar loop panned toward the nearest wall point, gain (80 - d)/80 clamped 0 to 1. 5. Register hear-cue "weather-storm" in src/web/cues.ts: six weathers 3 s each in table order, then the wall from 80 m to 0 from 18 to 24 s.
Check:  HEAR: npm run hear -- weather-storm; wind louder at seconds 12 to 18 than before 12; from 18 a roar grows until second 24
Expect: wind steps, roar grows
If stuck: Stop both loops on mission end and when sound is off.
Criteria: I5.2

### S095.18  Keep important sounds when voices run out   [STD] [T1]
Goal:   With at most 24 voices, a new important sound replaces the least important one, and an unimportant one is dropped.
Read:   src/web/mixer.ts, src/audio/positional.ts
Change: src/web/mixer.ts, src/audio/positional.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: voice priority drops the least important": fill 24 voices with steps, then ask for our shot, a blast and another step. 2. Order high to low: warning, our shot, shot aimed at us, blast, voice, impact, far shot, step, ambient. 3. Put the priority function in positional.ts; the mixer stops the lowest, oldest voice to make room.
Check:  npm run test:one -- "sound: voice priority drops the least important"
Expect: 1 pass, 0 fail
If stuck: Music voices are not counted in the 24.
Criteria: I5.2

### S095.19  Choose the music layer from the fight's state   [MAX] [T1]
Goal:   A pure function in src/audio/music2.ts picks calm, tense, combat, last circle or victory from intensity, squad states, circle and result.
Read:   src/core2/ai/director.ts, src/core2/ai/squad.ts, src/core2/ai/states.ts, src/audio/music.ts
Change: src/audio/music2.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: music state follows fight with no flicker": walk a timeline: patrol, noticed, firefight, lost sight, quiet 6 s, final circle, win; 2. also no switch twice within 3 s. 3. victory on win; last circle in the last two royale circles; combat if a squad fights or director intensity is 60 or more (scale 0 to 100). 4. tense if intensity is 25 or more or anyone is suspicious, alert or searching; calm only after 6 s without these. 5. This function replaces the royale music heat of phase 88; call it from there in the next music pockets.
Check:  npm run test:one -- "sound: music state follows fight with no flicker"
Expect: 1 pass, 0 fail
If stuck: Intensity is the director's 0 to 100 value; pass it through unscaled.
Criteria: I5.3

### S095.20  Compose five layers and crossfade over two seconds   [MAX] [T5]
Goal:   Five music loops play through the existing note player, and a state change crossfades them in 2 s without a gap.
Read:   src/audio/music.ts, src/audio/music2.ts, design/music.json, test/app/fake-music.ts
Change: src/audio/music2.ts, design2/music2.json, test/app2/sound.test.ts
Do:     1. Write the test "sound: music layers crossfade in two seconds": switch calm to combat on the fake context; old gain reaches 0 and new reaches 1 at 2.0 s. 2. Put five loops in design2/music2.json: calm 62 bpm flute and drone, tense 80 ticks, combat 128 drums and bass, circle 140, victory 96 once. Run the named test too. 3. Reuse playNote and envelope from src/audio/music.ts; keep at most two channels sounding during a fade. 4. Register hear-cue "music-layers" in src/web/cues.ts: calm 0 s, tense 6, combat 12, circle 18, victory 24, through the real player.
Check:  HEAR: npm run hear -- music-layers; four changes at 6, 12, 18 and 24 s, each blending about 2 s, five different loops, no gap
Expect: 5 loops, 4 blends
If stuck: Original notes only; copy no existing tune.
Criteria: I5.3

### S095.21  Drive music from the running mission   [MAX] [T5]
Goal:   In the game the music follows the fight from patrol to combat to quiet to victory, and films hand it back afterwards.
Read:   src/web/play2.ts, src/audio/music2.ts, src/film/player.ts, src/web/cues.ts
Change: src/web/play2.ts, src/web/cues.ts, src/audio/music2.ts
Do:     1. In src/web/play2.ts feed the state function each step and hand changes to the music2 player; honour the music setting. 2. When a film starts, stop the layers; when it ends or is skipped, resume the state's layer. 3. Register cue "music-fight" in src/web/cues.ts: 40 s of calm, tense at 8, combat at 16, calm at 24, victory at 32, using the real functions.
Check:  HEAR: npm run hear -- music-fight; changes heard at seconds 8, 16, 24 and 32, each blending about 2 s, no silent gap, printed peak below 1.0
Expect: 4 changes, peak below 1.0
If stuck: If victory cuts off, mark it play-once and do not loop back.
Criteria: I5.3

### S095.22  Keep sound alive through pause, fold and switch   [MAX] [T1]
Goal:   After pause, app switch, fold and unfold the audio resumes with the same music layer and no stuck loops.
Read:   src/web/play2.ts, src/platform/page.ts, src/web/mixer.ts, src/audio/sfx.ts
Change: src/web/play2.ts, src/web/mixer.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: resumes after pause fold and app switch": on the fake context run pause, hidden, visible, resize; assert suspended then running, one wind, one music channel. 2. Use watchPage for away and back; a resize or fold must not create or close any audio node. 3. Looping voices (wind, roar, drone, rattle) stop on pause and restart from state on resume.
Check:  npm run test:one -- "sound: resumes after pause fold and app switch"
Expect: 1 pass, 0 fail
If stuck: A browser may need a touch to resume: retry resume on the next pointer down.
Criteria: I5.4

### S095.23  Prove every game event is voiced or silent   [STD] [T1]
Goal:   Every Event2 type either produces a cue or is named in one explicit silent list, so no new event is missed.
Read:   src/core2/types.ts, src/audio/positional.ts, src/core/assert.ts
Change: src/audio/positional.ts, test/app2/sound.test.ts
Do:     1. Write the test "sound: every event type is voiced or listed silent": iterate one sample of every Event2 type; 2. Key the samples as a Record over every event type so typecheck fails on a missing one; assert at least 15 cued and at most 8 silent. 3. each gives a cue or its type is in the silent list. 4. Make the switch exhaustive with assertNever from src/core/assert.ts so typecheck fails on a new type. 5. Voice any type found unhandled that a player would expect to hear.
Check:  npm run test:one -- "sound: every event type is voiced or listed silent"
Expect: 1 pass, 0 fail
If stuck: The silent list holds only bookkeeping events.
Criteria: I5.2

### S095.24  Listen to one full fight and balance levels   [MAX] [T5]
Goal:   In a 30 s recorded firefight, gunshots, steps, voices and music are all audible and nothing clips.
Read:   src/audio/guns.ts, design2/sfx2.json, src/web/mixer.ts, src/audio/music2.ts
Change: design2/sfx2.json, src/audio/guns.ts, src/web/mixer.ts, design2/music2.json
Do:     1. Register cue "fight-mix" in src/web/cues.ts: 30 s of bot2 on chowki7 through the event-to-cue function and music. 2. Script it: soldier runs on snow alone for seconds 0 to 3, fight from 3, mortar warning at 20, music alone from 27. 3. Write out/hear/fight-mix.key.txt with the second of each step run, shot side, bark, warning and music change. 4. Set music 8 dB under gunshots, duck it 4 dB under a bark or warning; render again. 5. Change a gun gain in both sfx2.json and guns.ts; keep the nine-guns check of pocket 1 green.
Check:  HEAR: npm run hear -- fight-mix; steps heard 0 to 3 s, music heard 0 to 3 and 27 to 30, five shot sides, bark and warning match key, peak below 1.0
Expect: steps, music, voices, shots heard
If stuck: Fix clipping at the source gains before touching the compressor.
Criteria: I5.1, I5.2, I5.3

### S095.25  Phase gate: Awaaz 2.0   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S095/spec.md, specs/S095/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S095/tasks.md, docs/v2/SCORE.md, specs/S095/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
