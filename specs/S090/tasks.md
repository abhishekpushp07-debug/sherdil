# S090 Kirdaar, radio aur chitthiyan: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S090.01 [MAX] [T1] Play one radio line at a time
- [ ] S090.02 [STD] [T1] Queue radio lines behind combat
- [ ] S090.03 [MAX] [T5] Show speaker portrait and line panel
- [ ] S090.04 [MAX] [T5] Give each speaker a radio voice tone
- [ ] S090.05 [MAX] [T1] React to what the player does
- [ ] S090.06 [STD] [T1] Write forty reactive radio lines
- [ ] S090.07 [MAX] [T1] Check and finish radio lines for operations 1 to 5
- [ ] S090.08 [MAX] [T1] Check and finish radio lines for operations 6 to 10
- [ ] S090.09 [MAX] [T1] Check and finish radio lines for operations 11 to 15
- [ ] S090.10 [MAX] [T1] Check and finish radio lines for operations 16 to 20
- [ ] S090.11 [MAX] [T1] Pay off Bhola's letter and Chhotu's kite
- [ ] S090.12 [STD] [T1] Add the soldier-lines setting
- [ ] S090.13 [STD] [T1] Give the soldier his own short lines
- [ ] S090.14 [MAX] [T5] Tell the fair ground through objects
- [ ] S090.15 [MAX] [T5] Place school, pony shed and empty flagpole
- [ ] S090.16 [STD] [T1] Define sixty collectibles
- [ ] S090.17 [MAX] [T1] Write story pages for operations 1 to 7
- [ ] S090.18 [MAX] [T1] Write story pages for operations 8 to 14
- [ ] S090.19 [MAX] [T1] Write story pages for operations 15 to 20
- [ ] S090.20 [MAX] [T1] Pick up collectibles and mark caches
- [ ] S090.21 [MAX] [T1] Place all sixty on walkable spots
- [ ] S090.22 [MAX] [T1] Change later missions from found intel
- [ ] S090.23 [STD] [T1] Save finds and build the journal page data
- [ ] S090.24 [MAX] [T5] Draw the journal
- [ ] S090.25 [STD] [T2] Phase gate: Kirdaar, radio aur chitthiyan

### S090.01  Play one radio line at a time   [MAX] [T1]
Goal:   radio2.ts from Operation 1 picks by priority, honours cooldown and once, drops stale lines and keeps muted speakers silent, still one at a time.
Read:   src/app2/radio2.ts, docs/v2/PEOPLE.md, src/core2/types.ts
Change: src/core2/radio.ts, src/core2/data/radio.ts, src/app2/radio2.ts, test/core2/radio.test.ts
Do:     1. Write the test "radio: one line at a time by priority with cooldown" through radio2's radioStep: 3 before 1, repeat blocked 30 s, muted skipped, 12 s old dropped. 2. radio.ts: pure pickLine(queue, now, muted) by priority 3 highest then age; data/radio.ts holds defaults: priority 1, cooldown 30 s, stale 12 s. 3. Make radio2.ts call pickLine; give its lines optional priority, cooldown and once. Keep the 3 s length, the tell rule and the HUD line. 4. Do not build a second player; existing scenario lines must still play.
Check:  npm run test:one -- "radio: one line at a time"
Expect: 1 pass, 0 fail
If stuck: Pure code: time comes from dt, never from a clock.

### S090.02  Queue radio lines behind combat   [STD] [T1]
Goal:   While a shot was fired in the last 3 s, priority 1 and 2 lines wait and priority 3 lines play; waiting lines then follow.
Read:   src/app2/radio2.ts, src/core2/radio.ts, src/core2/world.ts, src/core2/types.ts
Change: src/core2/radio.ts, src/app2/radio2.ts, test/core2/radio.test.ts
Do:     1. Write the test "radio: talk waits for combat to end, warnings do not" through radio2's radioStep: at 2.9 s waiting, at 3.0 s playing, priority 3 plays. 2. Combat means a shot fired by or at the soldier in the last 3 s; radio2 keeps that time from world events. 3. pickLine skips priority 1 and 2 during combat; waiting lines do not go stale while combat lasts. 4. Radio state stays in radio2, outside the world, fingerprint2 and the random stream.
Check:  npm run test:one -- "radio: talk waits for combat"
Expect: 1 pass, 0 fail
If stuck: Radio must not change enemy behaviour or the random stream.

### S090.03  Show speaker portrait and line panel   [MAX] [T5]
Goal:   In landscape, a panel near the top shows one speaker portrait, the name and one line, clear of the soldier and buttons.
Read:   docs/v2/PEOPLE.md, src/core2/radio.ts, src/app2/layout.ts, src/render/hud2.ts
Change: src/app2/radiohud.ts, test/app2/radiohud.test.ts, src/render/hud2.ts, src/web/play2.ts
Do:     1. Write the test "radiohud: the panel clears soldier and buttons in both layouts" for landscape and square; square avoids the centre crease band. 2. Pure radioPanel(layout, line): top area under the objective. 3. Draw seven portraits by code, each a different headgear and colour; Sargana is a mask on a differently tinted panel. 4. Register the see-scene radio in src/web/scenes.ts, showing Guru.
Check:  SEE: npm run see -- radio; one panel in the top third with one portrait, the name Guru, one line; soldier and fire buttons fully uncovered
Expect: all criteria visible
If stuck: Portraits are flat shapes; no photo, no real uniform badge.
Criteria: I3.1

### S090.04  Give each speaker a radio voice tone   [MAX] [T5]
Goal:   Each of the seven speakers opens with its own 0.6 s tone after a short radio click.
Read:   docs/v2/PEOPLE.md, src/core2/radio.ts, src/web/play2.ts
Change: src/audio/radio.ts, src/web/play2.ts
Do:     1. Create src/audio/radio.ts: per speaker a synth recipe (pitch in Hz, wave, syllables a second, filter), 0.6 s, after a 0.1 s squelch. 2. Pitch Hz: guru 110, meera 260, tashi 180, bhola 220, chhotu 340, sargana 90, arjun 150. 3. Play it when a line starts; respect the sound setting. 4. Register the hear-cue radio-cast in src/web/cues.ts: the seven in that order, 0.5 s apart.
Check:  HEAR: npm run hear -- radio-cast; seven separate sounds each starting with a click; the fifth is highest in pitch, the sixth lowest; no clipping
Expect: seven tones counted
If stuck: These are tone voices, not speech; do not add recordings.
Criteria: I3.1

### S090.05  React to what the player does   [MAX] [T1]
Goal:   First silent kill, alarm raised, health under 30, 30 seconds hidden, an enemy surrender and a long head shot each trigger a radio line.
Read:   src/core2/radio.ts, src/core2/data/radio.ts, src/core2/step.ts, src/core2/types.ts
Change: src/core2/radio.ts, test/core2/radio.test.ts
Do:     1. Write the test "radio: six play events each queue a matching line" feeding each event once, plus one case inside its cooldown. 2. Facts from world events: first silent kill, alarm, health below 30, hidden 30 s with a foe within 40 m, surrender, head shot beyond 80 m. 3. Cooldowns: low health 45 s, hiding 90 s, great shot 60 s, surrender 30 s; first silent kill once per mission. 4. Priority: low health and alarm 3, the other four 2. 5. A scenario's own line for the same trigger wins; these reactive lines play only where it has none, so nothing is said twice.
Check:  npm run test:one -- "radio: six play events"
Expect: 1 pass, 0 fail
If stuck: If an event does not exist in the world yet, derive it from state change between steps.
Criteria: I3.2

### S090.06  Write forty reactive radio lines   [STD] [T1]
Goal:   At least 40 reactive lines exist in three languages, at least 6 for each event, and one event never plays the same line twice running.
Read:   docs/v2/PEOPLE.md, src/core2/data/radio.ts, src/core2/radio.ts
Change: src/core2/data/radio.ts, src/core/data/strings.ts, test/core2/radio.test.ts, src/core2/radio.ts
Do:     1. Write the test "radio: forty reactive lines rotate without repeating": count 40 or more, 6 per event, three strings per key, rotation. 2. Write 7 lines each for silent kill, alarm, low health; 7 for hiding; 6 each for surrender and great shot. 3. Spread speakers: Guru and Meera most, Tashi on shots, Bhola on hiding. 4. Pick by a counter per event in radio state, not by random.
Check:  npm run test:one -- "radio: forty reactive lines"
Expect: 1 pass, 0 fail
If stuck: No line may praise harming a surrendered man.
Criteria: I3.2

### S090.07  Check and finish radio lines for operations 1 to 5   [MAX] [T1]
Goal:   Each of operations 1 to 5 keeps its own radio.opNN lines, at least 8 in three languages, and Sargana speaks in operations 4 and 5.
Read:   src/app2/radio2.ts, src/core2/data/radio.ts, docs/v2/PEOPLE.md, src/core2/scenarios/index.ts
Change: src/core2/data/radio.ts, test/core2/radio.test.ts, src/core/data/strings.ts, src/app2/radio2.ts
Do:     1. Write the test "radio: operations 1 to 5": each scenario lists 8 or more radio.opNN lines with known speaker, existing trigger, three strings; Sargana heard in 4 and 5. 2. Do not rewrite or copy the scenario lines. Fix only missing languages or a speaker that PEOPLE.md forbids there. 3. Where Sargana is missing in operations 4 and 5, add radio.sargana.opNN rows to data/radio.ts with a step trigger; soft, certain, never shouting. 4. In radio2.ts merge data/radio.ts rows for the running operation with the scenario's lines.
Check:  npm run test:one -- "radio: operations 1 to 5"
Expect: 1 pass, 0 fail
If stuck: Lines were written with each operation in phases 65 to 84; keep their keys.
Criteria: I3.1, I3.4

### S090.08  Check and finish radio lines for operations 6 to 10   [MAX] [T1]
Goal:   Each of operations 6 to 10 keeps its own radio.opNN lines, at least 8 in three languages, and Sargana speaks in operations 6 and 10.
Read:   src/app2/radio2.ts, src/core2/data/radio.ts, docs/v2/PEOPLE.md, src/core2/scenarios/index.ts
Change: src/core2/data/radio.ts, test/core2/radio.test.ts, src/core/data/strings.ts
Do:     1. Write the test "radio: operations 6 to 10": each scenario lists 8 or more radio.opNN lines with known speaker, existing trigger, three strings; Sargana heard in 6 and 10. 2. Do not rewrite or copy the scenario lines. Fix only missing languages or a speaker that PEOPLE.md forbids there. 3. Where Sargana is missing in operations 6 and 10, add radio.sargana.opNN rows to data/radio.ts with a step trigger; soft, certain, never shouting.
Check:  npm run test:one -- "radio: operations 6 to 10"
Expect: 1 pass, 0 fail
If stuck: Lines were written with each operation in phases 65 to 84; keep their keys.
Criteria: I3.1

### S090.09  Check and finish radio lines for operations 11 to 15   [MAX] [T1]
Goal:   Each of operations 11 to 15 keeps its own radio.opNN lines, at least 8 in three languages, and Sargana speaks in operations 11 and 13.
Read:   src/app2/radio2.ts, src/core2/data/radio.ts, docs/v2/PEOPLE.md, src/core2/scenarios/index.ts
Change: src/core2/data/radio.ts, test/core2/radio.test.ts, src/core/data/strings.ts
Do:     1. Write the test "radio: operations 11 to 15": each scenario lists 8 or more radio.opNN lines with known speaker, existing trigger, three strings; Sargana heard in 11 and 13. 2. Do not rewrite or copy the scenario lines. Fix only missing languages or a speaker that PEOPLE.md forbids there. 3. Where Sargana is missing in operations 11 and 13, add radio.sargana.opNN rows to data/radio.ts with a step trigger; soft, certain, never shouting. 4. Assert also that Bhola speaks in no line after operation 11.
Check:  npm run test:one -- "radio: operations 11 to 15"
Expect: 1 pass, 0 fail
If stuck: Lines were written with each operation in phases 65 to 84; keep their keys.
Criteria: I3.1

### S090.10  Check and finish radio lines for operations 16 to 20   [MAX] [T1]
Goal:   Each of operations 16 to 20 keeps its own radio.opNN lines, at least 8 in three languages, and Sargana speaks in operations 17 and 20.
Read:   src/app2/radio2.ts, src/core2/data/radio.ts, docs/v2/PEOPLE.md, src/core2/scenarios/index.ts
Change: src/core2/data/radio.ts, test/core2/radio.test.ts, src/core/data/strings.ts
Do:     1. Write the test "radio: operations 16 to 20": each scenario lists 8 or more radio.opNN lines with known speaker, existing trigger, three strings; Sargana heard in 17 and 20. 2. Do not rewrite or copy the scenario lines. Fix only missing languages or a speaker that PEOPLE.md forbids there. 3. Where Sargana is missing in operations 17 and 20, add radio.sargana.opNN rows to data/radio.ts with a step trigger; soft, certain, never shouting. 4. Assert also that no Bhola line exists here and all operation lines total 160 or more.
Check:  npm run test:one -- "radio: operations 16 to 20"
Expect: 1 pass, 0 fail
If stuck: Lines were written with each operation in phases 65 to 84; keep their keys.
Criteria: I3.1

### S090.11  Pay off Bhola's letter and Chhotu's kite   [MAX] [T1]
Goal:   Bhola sets up a letter before operation 11 and it is read after operation 12; Chhotu's kite question in operation 2 is answered in Act 5.
Read:   docs/v2/PEOPLE.md, docs/v2/mission-11.md, docs/v2/mission-19.md, src/core2/data/radio.ts
Change: src/core2/data/radio.ts, test/core2/radio.test.ts, src/core/data/strings.ts
Do:     1. Write the test "radio: both arcs set up early and pay off": two Bhola letter lines in operations 1-8; Guru line at operation 12 end. 2. Also assert: one Chhotu kite question in operation 2, his question and Arjun's reply of four words or fewer in 19, one line in 20. 3. Operation 11 end: Bhola's last line breaks off with a dash, then clicks only, as mission-11.md tells; never show him hurt. 4. Operation 12 end: Guru reads one warm line of the letter. Chhotu speaks via Meera's set and is never in danger.
Check:  npm run test:one -- "radio: both arcs set up early"
Expect: 1 pass, 0 fail
If stuck: Chhotu is an allowed extra speaker in operations 2 and 20.
Criteria: I3.3

### S090.12  Add the soldier-lines setting   [STD] [T1]
Goal:   A Settings row turns soldier lines on or off, it defaults to on, and old saves load with it on.
Read:   src/app/save.ts, src/app/settings.ts, design/screens.json, test/app2/journal.test.ts
Change: src/app/save.ts, src/app/settings.ts, design/screens.json, test/app2/journal.test.ts
Do:     1. Write the test "journal: soldier lines setting defaults on and old saves migrate", including the row toggling it off and on. 2. Add save field soldierLines boolean: newSave true, repaired in the v1 reader and validate, checked in validV1. 3. Add the settings action and row, toggled like shake, rows not overlapping. 4. Add the row label string in three languages.
Check:  npm run test:one -- "journal: soldier lines setting"
Expect: 1 pass, 0 fail
If stuck: Follow the skip-hold settings row added in phase 23.
Criteria: I4.4

### S090.13  Give the soldier his own short lines   [STD] [T1]
Goal:   Arjun has 8 lines of five words or fewer for key moments, and none speak when the setting is off.
Read:   src/core2/data/radio.ts, src/core2/radio.ts, src/web/play2.ts, src/app/save.ts
Change: src/core2/data/radio.ts, src/core2/radio.ts, test/core2/radio.test.ts, src/web/play2.ts
Do:     1. Write the test "radio: Arjun has eight short lines and can be muted": count 8, five words or fewer, none with arjun muted. 2. Two lines each for first kill, magazine empty, getting up after a revive, step done. 3. play2 passes muted ["arjun"] to radioStep when save.soldierLines is false. 4. Add the eight strings in three languages.
Check:  npm run test:one -- "radio: Arjun has eight short lines"
Expect: 1 pass, 0 fail
If stuck: Other speakers never depend on this setting.
Criteria: I4.4

### S090.14  Tell the fair ground through objects   [MAX] [T5]
Goal:   The fair ground shows tipped stalls, rows of shoes, a slack red kite and a pony bell, and a caption appears beside an object.
Read:   docs/v2/IZZAT2.md, src/core2/scenarios/op02.ts, src/render/field2/cover.ts, src/web/play2.ts
Change: src/core2/scenarios/op02.ts, src/render/field2/cover.ts, src/web/play2.ts
Do:     1. Add prop entries to op02 data: kind, position, caption key (optional scenario field). 2. Model at least 3 tipped stalls with torn bunting, 12 pairs of shoes in two rows, one kite, one bell, from simple shapes. 3. Standing within 2 m shows the caption for 3 s; add four captions in three languages. 4. Register the see-scene v2-fair in src/web/scenes.ts with the soldier beside the kite.
Check:  SEE: npm run see -- v2-fair --size 2400x1080; 3 tipped stalls, 2 rows of shoes, 1 red kite, 1 bell, 1 caption line; no bodies or blood
Expect: all counted
If stuck: Objects only, never people.
Criteria: I4.1

### S090.15  Place school, pony shed and empty flagpole   [MAX] [T5]
Goal:   A school, a pony shed and an empty flagpole each have props and a caption, visible side by side in one scene.
Read:   docs/v2/IZZAT2.md, src/core2/scenarios/chowki7.ts, src/core2/scenarios/op02.ts, src/render/field2/cover.ts
Change: src/core2/scenarios/chowki7.ts, src/core2/scenarios/op02.ts, src/render/field2/cover.ts, src/core/data/strings.ts
Do:     1. School in op02: 6 small desks, a slate, a bell; caption about lessons stopped. 2. Pony shed in op02: empty stalls, a hanging wool cap, a bridle; caption names Kishan. 3. Chowki 7: a bare flagpole with a loose rope, no cloth on the ground; add three captions in three languages. 4. Register the see-scene v2-places in src/web/scenes.ts: the three groups side by side with captions drawn.
Check:  SEE: npm run see -- v2-places --size 2400x1080; three groups: desks with slate; stalls with cap; bare upright pole with rope; three captions
Expect: three groups seen
If stuck: The captioned school and shed live in op02; see that scene too.
Criteria: I4.1

### S090.16  Define sixty collectibles   [STD] [T1]
Goal:   Sixty collectibles exist, three in each of 20 operations, typed letter, tag, map or tape, each with a unique id and page key.
Read:   docs/v2/MISSIONS.md, docs/v2/PEOPLE.md, src/core2/types.ts
Change: src/core2/data/collectibles.ts, test/core2/collect.test.ts
Do:     1. Write the test "collect: sixty pieces, three per operation, four kinds". 2. Row: id cNN.k, operation 1..20, kind union, x, y in metres, pageKey, mark union none|cache|shortcut. 3. Use 20 letters, 15 tags, 15 maps, 10 tapes. 4. Give 12 rows mark cache or shortcut, all of kind map or letter.
Check:  npm run test:one -- "collect: sixty pieces"
Expect: 1 pass, 0 fail
If stuck: Positions may be placeholders here; the placement pocket fixes them.
Criteria: H9.1

### S090.17  Write story pages for operations 1 to 7   [MAX] [T1]
Goal:   Every collectible of operations 1 to 7 has a title and a body of 25 to 60 words in three languages.
Read:   docs/v2/PEOPLE.md, docs/v2/MISSIONS.md, docs/v2/IZZAT2.md, src/core2/data/collectibles.ts
Change: src/core/data/strings.ts, test/core2/collect.test.ts
Do:     1. Write the test "collect: pages for operations 1 to 7 are filled": title under 5 words, body 25 to 60 words, three languages. 2. Each page: title under 5 words and body 25 to 60 words in Hinglish, Hindi, English. 3. Letters are Bhola or villagers, tags name our missing, maps show routes, tapes are radio talk. 4. No real place, unit, religion or country; no wounds described. 5. The test also asserts each Hindi entry is in Devanagari and the three language entries of a page differ from each other.
Check:  npm run test:one -- "collect: pages for operations 1 to 7"
Expect: 1 pass, 0 fail
If stuck: Split long writing by operation; the test lists missing keys.
Criteria: H9.2

### S090.18  Write story pages for operations 8 to 14   [MAX] [T1]
Goal:   Every collectible of operations 8 to 14 has a title and a body of 25 to 60 words in three languages.
Read:   docs/v2/PEOPLE.md, docs/v2/MISSIONS.md, docs/v2/IZZAT2.md, src/core2/data/collectibles.ts
Change: src/core/data/strings.ts, test/core2/collect.test.ts
Do:     1. Write the test "collect: pages for operations 8 to 14 are filled": title under 5 words, body 25 to 60 words, three languages. 2. Each page: title under 5 words and body 25 to 60 words in Hinglish, Hindi, English. 3. Letters are Bhola or villagers, tags name our missing, maps show routes, tapes are radio talk. 4. No real place, unit, religion or country; no wounds described. 5. The test also asserts each Hindi entry is in Devanagari and the three language entries of a page differ from each other.
Check:  npm run test:one -- "collect: pages for operations 8 to 14"
Expect: 1 pass, 0 fail
If stuck: Split long writing by operation; the test lists missing keys.
Criteria: H9.2

### S090.19  Write story pages for operations 15 to 20   [MAX] [T1]
Goal:   Every collectible of operations 15 to 20 has a title and a body of 25 to 60 words in three languages.
Read:   docs/v2/PEOPLE.md, docs/v2/MISSIONS.md, docs/v2/IZZAT2.md, src/core2/data/collectibles.ts
Change: src/core/data/strings.ts, test/core2/collect.test.ts
Do:     1. Write the test "collect: pages for operations 15 to 20 are filled": title under 5 words, body 25 to 60 words, three languages. 2. Each page: title under 5 words and body 25 to 60 words in Hinglish, Hindi, English. 3. Letters are Bhola or villagers, tags name our missing, maps show routes, tapes are radio talk. 4. No real place, unit, religion or country; no wounds described. 5. The test also asserts each Hindi entry is in Devanagari and the three language entries of a page differ from each other.
Check:  npm run test:one -- "collect: pages for operations 15 to 20"
Expect: 1 pass, 0 fail
If stuck: Split long writing by operation; the test lists missing keys.
Criteria: H9.2

### S090.20  Pick up collectibles and mark caches   [MAX] [T1]
Goal:   A collectible within 2 m can be picked up once, is listed in the run's finds, and a marked one adds a map point.
Read:   src/core2/world.ts, src/core2/items.ts, src/core2/scenario.ts, src/core2/step.ts
Change: src/core2/world.ts, src/core2/items.ts, src/core2/scenario.ts, test/core2/collect.test.ts
Do:     1. Write the test "collect: pick up once and marked ones reveal a map point" on a fixture map, picking up through step2 with the take input. 2. Add to World in world.ts: finds {id,x,y}[], found: string[] and findMarks {id,x,y}[]; createWorld2 starts them empty. 3. Scenario creation fills finds with the operation's three, weight 0, apart from inventory items. 4. The take action within 2 m moves the id from finds to found and emits found; a cache or shortcut find adds its point to findMarks.
Check:  npm run test:one -- "collect: pick up once and marked ones"
Expect: 1 pass, 0 fail
If stuck: Keep them out of design2/items.json; its table is tested for equality.
Criteria: H9.1, H9.3

### S090.21  Place all sixty on walkable spots   [MAX] [T1]
Goal:   All sixty collectibles sit on spots outside cover that the nav grid reaches from each operation's start.
Read:   src/core2/data/collectibles.ts, src/core2/ai/nav.ts, src/core2/scenario.ts
Change: src/core2/data/collectibles.ts, test/core2/collect.test.ts
Do:     1. Write the test "collect: all sixty are walkable in their operations": load 20 scenarios, assert 60 checked, each reachable and not inside cover. 2. Set x and y per scenario: off the main path, behind or beside cover. 3. Keep the three of one operation at least 30 m apart.
Check:  npm run test:one -- "collect: all sixty are walkable"
Expect: 1 pass, 0 fail
If stuck: If a map is too small for 30 m, use 15 m and say so in the test.
Criteria: H9.1

### S090.22  Change later missions from found intel   [MAX] [T1]
Goal:   With Baaz's logbook an operation 9 enemy starts tagged, and with the ledger page Barood surrenders at 30 percent health, not 15.
Read:   src/core2/data/collectibles.ts, src/core2/scenario.ts, src/core2/boss.ts, docs/v2/mission-09.md
Change: src/core2/data/collectibles.ts, src/core2/scenario.ts, src/core2/boss.ts, test/core2/collect.test.ts
Do:     1. Write the test "collect: intel flags reveal the nest and offer Barood surrender", each with and without the flag. 2. Give c04.1 flag "logbook" and c13.2 flag "ledger". 3. Scenario load takes the found list: with logbook one op09 machine-gun or marksman foe starts tagged on the map. 4. With ledger, Barood's capture threshold is 0.30 health instead of 0.15; stun or surround still needed.
Check:  npm run test:one -- "collect: intel flags reveal"
Expect: 1 pass, 0 fail
If stuck: Flags enter the world at creation so replays stay deterministic.
Criteria: I4.3

### S090.23  Save finds and build the journal page data   [STD] [T1]
Goal:   finishRun, which play2 calls at run end, saves found ids once, and they survive restart and old saves.
Read:   src/core2/data/collectibles.ts, src/app/save.ts, src/web/play2.ts, src/app2/result2.ts
Change: src/app2/result2.ts, test/app2/journal.test.ts, src/app/save.ts, src/web/play2.ts
Do:     1. Write the test "journal: finds survive old saves and show by operation": finishRun on a world with one find saves it once; old saves load empty. 2. Add save field found: string[], default empty, checked in validV1 and validate; unknown ids dropped. 3. In result2.ts add finishRun(save, world), returning save and result lines; reuse an end-of-run function if one exists. Later rewards join it. 4. play2 calls finishRun once at each run end, win or loss, stores the save and shows "Journal me juda".
Check:  npm run test:one -- "journal: finds survive old saves"
Expect: 1 pass, 0 fail
If stuck: save_put rejects data over 60000 bytes; store ids only.
Criteria: H9.4

### S090.24  Draw the journal   [MAX] [T5]
Goal:   A find taken in play shows on the journal's collectibles page, with operation rows of found and missing slots and one open story page.
Read:   src/app2/journal2.ts, src/web/journal.ts, src/web/main.ts, test/app2/journal.test.ts
Change: src/app2/journal2.ts, src/web/journal.ts, src/web/main.ts, test/app2/journal.test.ts
Do:     1. In journal2.ts add pure journalView(found): 20 rows, 60 slots, missing ones "?"; assert the counts in the journal test. 2. Add page finds to the journal tabs from phase 23, beside Films. 3. Draw list and page view for landscape and square, scrolling the operation rows. 4. Register the watch scenario find-run in src/web/scenes.ts: bot takes one find, ends the run through play2, then the journal page opens.
Check:  WATCH: npm run watch -- find-run 40; "Journal me juda" appears at the run end; the page then shows one filled slot, other slots "?", a title and 3 or more body lines
Expect: all criteria visible
If stuck: Devanagari lines are taller: test the page in Hindi too.
Criteria: H9.2, H9.4

### S090.25  Phase gate: Kirdaar, radio aur chitthiyan   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S090/spec.md, specs/S090/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S090/tasks.md, docs/v2/SCORE.md, specs/S090/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
