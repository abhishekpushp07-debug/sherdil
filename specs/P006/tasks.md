Converged 2026-12-22

# P006 Data validation: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P006.01 [SOL] [T1] Make test:one run only the named test
- [x] P006.02 [SOL] [T1] Start the data validator with a problem list
- [x] P006.03 [SOL] [T1] Check every weapon has eight levels
- [x] P006.04 [SOL] [T1] Check weapon numbers only improve with level
- [x] P006.05 [SOL] [T1] Check enemies have positive hp and radius
- [x] P006.06 [SOL] [T1] Check every mission starts inside its map
- [x] P006.07 [SOL] [T1] Check obstacles lie inside the map
- [x] P006.08 [SOL] [T1] Check wave timings are sensible
- [x] P006.09 [SOL] [T1] Check supply drops are in time order
- [x] P006.10 [SOL] [T1] Check radio keys exist in three languages
- [x] P006.11 [SOL] [T1] Check mission par values are positive
- [x] P006.12 [SOL] [T1] Check crates, enemies and goals are on the map
- [x] P006.13 [SOL] [T1] Check star unlock thresholds can be reached
- [x] P006.14 [SOL] [T1] Check the first ten mission rewards
- [x] P006.15 [SOL] [T1] Check star rewards and later mission rewards
- [x] P006.16 [SOL] [T1] Check every string has three languages
- [x] P006.17 [SOL] [T1] Write the deny word list
- [x] P006.18 [SOL] [T1] Reject denied words in game strings
- [x] P006.19 [SOL] [T1] Check the simple design files
- [x] P006.20 [SOL] [T1] Check daily, medal and shop files
- [x] P006.21 [SOL] [T1] Check screen boxes fit the screen
- [x] P006.22 [SOL] [T1] Check the sound recipes
- [x] P006.23 [SOL] [T1] Wire the validator as npm run validate
- [x] P006.24 [SOL] [T1] Make which-tests ask for validation (repaired)
- [x] P006.25 [SOL] [T2] Phase gate: converge phase 6

### P006.01  Make test:one run only the named test   [SOL] [T1]
Goal:   A test proves that npm run test:one finds a named app test and runs only it.
Read:   tools/one.ts, test/app/strings.test.ts
Change: test/app/testone.test.ts
Do:     1. Write the test "testone: app tests are found" in test/app/testone.test.ts. 2. Spawn tools/one.ts with "strings: every key" and assert exit 0 and "# pass 1". 3. Delete NODE_TEST_CONTEXT from the spawned environment. 4. Change nothing in tools/one.ts or package.json; report a failure instead.
Check:  npm run test:one -- "testone: app tests are found"
Expect: 1 pass, 0 fail
If stuck: P001.03 already made test:one do this; do not add a second runner.

### P006.02  Start the data validator with a problem list   [SOL] [T1]
Goal:   The validator returns an empty problem list for clean data and can print each problem on one line.
Read:   src/core/types.ts, tools/sim.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: clean data has no problems": validateAll() is empty, and one Problem formats as one line. 2. Add type Problem with table, id and message fields. 3. Export validateAll returning a Problem list from the real tables, and formatProblem(p). 4. When run directly, print each problem and exit 1 if the list is not empty.
Check:  npm run test:one -- "validate: clean data has no problems"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Importing the file from a test must not run the command line part.

### P006.03  Check every weapon has eight levels   [SOL] [T1]
Goal:   A weapon with a missing or extra level is reported by its id.
Read:   src/core/data/arsenal.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: weapons have eight levels": a missing level and an extra level are reported by id. 2. Add checkWeapons that takes the weapon table as an argument. 3. Report any weapon whose levels length differs from MAX_WEAPON_LEVEL. 4. Call checkWeapons from validateAll.
Check:  npm run test:one -- "validate: weapons have eight levels"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Take the table as an argument, or the test cannot feed it a broken one.

### P006.04  Check weapon numbers only improve with level   [SOL] [T1]
Goal:   A level that is weaker than the level before it is reported with weapon and level.
Read:   src/core/data/arsenal.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: weapon stats are monotone": break each of damage, count, area, pierce and cooldown once. 2. Report damage, count, area or pierce that goes down between two levels. 3. Report cooldown that goes up between two levels. 4. Put the weapon id and the level number in the message.
Check:  npm run test:one -- "validate: weapon stats are monotone"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Cooldown improves downward, the opposite of the other four numbers.

### P006.05  Check enemies have positive hp and radius   [SOL] [T1]
Goal:   An enemy with zero or negative hp or radius is reported by kind.
Read:   src/core/data/enemies.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: enemies have hp and radius": break hp, radius and speed, and accept the real table. 2. Add checkEnemies that takes the enemy table as an argument. 3. Report hp or radius that is zero, negative or not a finite number. 4. Report negative speed, but allow zero because bunkers never move.
Check:  npm run test:one -- "validate: enemies have hp and radius"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Bunkers have speed zero on purpose.

### P006.06  Check every mission starts inside its map   [SOL] [T1]
Goal:   A start point outside the map is reported with the mission id.
Read:   src/core/data/missions.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: start is inside the map" using a deliberately broken copy of the data. 2. Add checkMissions that takes a list of missions as an argument. 3. Report a start point outside zero to size width or zero to size height. 4. Call it from validateAll for MISSIONS and ENDLESS.
Check:  npm run test:one -- "validate: start is inside the map"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The y axis grows downward and both edges count as inside.

### P006.07  Check obstacles lie inside the map   [SOL] [T1]
Goal:   An obstacle whose centre is off the map is reported with mission id and obstacle number.
Read:   src/core/data/missions.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: obstacles are inside the map" using a deliberately broken copy of the data. 2. Extend checkMissions to look at every obstacle centre. 3. Report a centre outside the map size. 4. Include the obstacle position in the message.
Check:  npm run test:one -- "validate: obstacles are inside the map"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Check the centre only, because a big ice patch may hang over an edge.

### P006.08  Check wave timings are sensible   [SOL] [T1]
Goal:   A wave that never runs or spawns forever in one tick is reported.
Read:   src/core/data/missions.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: waves have from below to": break from, every and batch once each. 2. Report any wave where from is not smaller than to. 3. Report any wave where every is zero or negative. 4. Report any wave where batch is below one.
Check:  npm run test:one -- "validate: waves have from below to"
Expect: the named test is listed as passing, with 0 fail.
If stuck: A wave with every equal to zero would freeze the game, so test that case.

### P006.09  Check supply drops are in time order   [SOL] [T1]
Goal:   Drops listed out of time order are reported with the mission id.
Read:   src/core/data/missions.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: drops are sorted by time": unsorted drops, a negative time and unsorted radio lines. 2. Report a drop whose time is smaller than the drop before it. 3. Report a drop with a negative time. 4. Do the same ordering check for radio lines.
Check:  npm run test:one -- "validate: drops are sorted by time"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The rules read drops one by one with a pointer, so a late entry blocks the rest.

### P006.10  Check radio keys exist in three languages   [SOL] [T1]
Goal:   A radio key with no text in any language is reported.
Read:   src/core/data/missions.ts, src/core/data/strings.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: radio keys exist in all languages": a missing key, a blank text, and the real data passes. 2. Extend checkMissions to take the strings table as a second argument. 3. Report a radio key that is not in the table. 4. Report a radio key with an empty text in any of the three slots.
Check:  npm run test:one -- "validate: radio keys exist in all languages"
Expect: the named test is listed as passing, with 0 fail.
If stuck: tr returns the key itself when text is missing, so read STRINGS directly.

### P006.11  Check mission par values are positive   [SOL] [T1]
Goal:   A mission with a zero par value is reported.
Read:   src/core/data/missions.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: par values are positive": break seconds, kills and hpLoss, and the real missions pass. 2. Report par seconds, kills or hpLoss that is zero or negative. 3. Skip ENDLESS, whose par values are zero on purpose. 4. If the real data fails, stop and report it.
Check:  npm run test:one -- "validate: par values are positive"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Do not change mission numbers to quiet the validator; report a real problem instead.

### P006.12  Check crates, enemies and goals are on the map   [SOL] [T1]
Goal:   A box, placed enemy or goal point off the map is reported.
Read:   src/core/data/missions.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: placed things are inside the map": break a box, enemy, stop, casualty, base, zone and summit. 2. Check every box and placed enemy position against the map size. 3. Check deliver stops, rescue casualties, rescue base and the hold zone. 4. Use one switch on the objective kind with every case listed.
Check:  npm run test:one -- "validate: placed things are inside the map"
Expect: the named test is listed as passing, with 0 fail.
If stuck: A climb goal has only a height, so check summitY against the map height.

### P006.13  Check star unlock thresholds can be reached   [SOL] [T1]
Goal:   A star unlock needing more stars than the game offers is reported.
Read:   src/core/data/missions.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: star unlocks are reachable": too high, zero and out of order thresholds. 2. Add checkUnlocks that takes the unlock list and mission list as arguments. 3. Report a threshold above three times the number of missions. 4. Report thresholds that are zero or not in rising order.
Check:  npm run test:one -- "validate: star unlocks are reachable"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Endless gives no stars, so do not count it.

### P006.14  Check the first ten mission rewards   [SOL] [T1]
Goal:   A change to the reward chain of missions one to ten is reported.
Read:   src/core/data/missions.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: reward chain matches the owner list" using a deliberately broken copy of the data. 2. Write the expected list: lmg, grenade, mortar, rifle, marksman, bayonet, bofors, jacket, gunner and medic, endless. 3. Compare each of missions 1 to 10 with the list, in order. 4. Report the mission id, the expected reward and the found reward.
Check:  npm run test:one -- "validate: reward chain matches the owner list"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Mission nine gives two saathi at once, so compare the whole list.

### P006.15  Check star rewards and later mission rewards   [SOL] [T1]
Goal:   Wrong star unlocks or a non-coin reward after mission ten is reported.
Read:   src/core/data/missions.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: star rewards and coin rewards" using a deliberately broken copy of the data. 2. Expect sniper at 6 stars, helmet at 10 and dawai at 14. 3. Expect every mission from 11 to 20 to reward coins above zero. 4. Report each mismatch with the mission id or star count.
Check:  npm run test:one -- "validate: star rewards and coin rewards"
Expect: the named test is listed as passing, with 0 fail.
If stuck: ENDLESS has a zero coin reward on purpose, so leave it out.

### P006.16  Check every string has three languages   [SOL] [T1]
Goal:   A key with a missing or blank language text is reported.
Read:   src/core/data/strings.ts, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: strings have three texts": a short row and a blank text, and the real table passes. 2. Add checkStrings that takes a strings table as an argument. 3. Report a row that does not have exactly three entries. 4. Report any entry that is empty after trimming spaces.
Check:  npm run test:one -- "validate: strings have three texts"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The table type promises three, so the broken test copy needs a cast through unknown.

### P006.17  Write the deny word list   [SOL] [T1]
Goal:   docs/DENY_WORDS.txt lists words the game text must never contain, one per line.
Read:   docs/IZZAT.md
Change: docs/DENY_WORDS.txt, test/app/validate.test.ts
Do:     1. Write the test "validate: deny list loads": at least twenty words, and neither india nor insas. 2. Add real person, unit, operation, organisation, battle and foreign country names, one lower case word per line. 3. Allow comment lines that start with a hash, and leave out India. 4. Leave out weapon names the game already uses, such as INSAS and Bofors.
Check:  npm run test:one -- "validate: deny list loads"
Expect: the named test is listed as passing, with 0 fail.
If stuck: A common word such as a surname can block normal Hindi text, so keep entries specific.

### P006.18  Reject denied words in game strings   [SOL] [T1]
Goal:   Game text containing a listed word is reported with its key and language.
Read:   src/core/data/strings.ts, docs/DENY_WORDS.txt, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: denied words are reported" using a deliberately broken copy of the data. 2. Load the list and pass it into checkStrings as an argument. 3. Match whole words only, ignoring upper and lower case. 4. Report key, language number and the word found, and test with a made-up word.
Check:  npm run test:one -- "validate: denied words are reported"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The usual word boundary fails on Hindi letters, so split on Unicode non-letters and keep marks.

### P006.19  Check the simple design files   [SOL] [T1]
Goal:   A broken entry in animations, boards or music is reported with file and position.
Read:   design/music.json, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: design lists have their fields" using a deliberately broken copy of the data. 2. Add checkDesign that takes a file name and parsed JSON. 3. Require name and exactly for animations; board, rule and value for boards. 4. Require name, where, bpm above zero, notes and layers for music.
Check:  npm run test:one -- "validate: design lists have their fields"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Parsed JSON is unknown, so narrow it with checks and never use any.

### P006.20  Check daily, medal and shop files   [SOL] [T1]
Goal:   A wrong daily amount, repeated medal id or negative price is reported.
Read:   design/daily.json, design/shop.json, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: rewards and shop are sound" using a deliberately broken copy of the data. 2. Expect daily days 1 to 7 with coins 100, 150, 200, 250, 300, 400, 700. 3. Require unique medal ids with name, how and coins of zero or more. 4. Require unique shop ids and non-negative coins and stars in all three groups.
Check:  npm run test:one -- "validate: rewards and shop are sound"
Expect: the named test is listed as passing, with 0 fail.
If stuck: The shop file is an object with three lists, not one list.

### P006.21  Check screen boxes fit the screen   [SOL] [T1]
Goal:   A screen element outside the 720 by 1280 screen is reported.
Read:   design/screens.json, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: screen boxes are on screen" using a deliberately broken copy of the data. 2. Require unique screen ids and an elements list for each screen. 3. Allow only the kinds text, icon, button, panel, bar and list. 4. Report a box with negative position or size, or past 720 by 1280.
Check:  npm run test:one -- "validate: screen boxes are on screen"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Compare x plus w with 720, not x alone.

### P006.22  Check the sound recipes   [SOL] [T1]
Goal:   A sound with a silly length, loudness or repeated name is reported.
Read:   design/sfx.json, tools/validate-data.ts
Change: tools/validate-data.ts, test/app/validate.test.ts
Do:     1. Write the test "validate: sound recipes are sound" using a deliberately broken copy of the data. 2. Require unique names and all eight fields on each row. 3. Require secs and maxPerSecond above zero. 4. Require gain above zero and at most one.
Check:  npm run test:one -- "validate: sound recipes are sound"
Expect: the named test is listed as passing, with 0 fail.
If stuck: Read one row first and keep the field names exactly as written.

### P006.23  Wire the validator as npm run validate   [SOL] [T1]
Goal:   npm run validate reads the real tables and design files and prints data ok on today's data.
Read:   package.json, tools/validate-data.ts
Change: package.json, tools/validate-data.ts, docs/COMMANDS.md
Do:     1. Add the script validate to package.json so it runs node tools/validate-data.ts. 2. Make validateAll read the eight design files the earlier pockets check, and the deny word list. 3. Print "data ok" and exit 0, or print every problem and exit 1. 4. Add a validate row with its name in backticks to docs/COMMANDS.md.
Check:  npm run validate
Expect: it prints data ok and exits with code 0.
If stuck: Resolve file paths from the tool file, not from the current folder.

### P006.24  Make which-tests ask for validation   [SOL] [T1]
Goal:   Changing a data file makes npm run which print npm run validate.
Read:   tools/which-tests.ts
Change: tools/which-tests.ts, test/app/validate.test.ts, test/tools/which-tests.test.ts
Do:     1. Write the test "validate: which asks for it" that runs which-tests with a data file path. 2. Print npm run validate for changes under src/core/data, design or the deny list. 3. Keep the existing lines for other files unchanged. 4. Run npm run which on one design file to confirm the new line appears.
Check:  npm run test:one -- "validate: which asks for it"
Expect: the named test is listed as passing, with 0 fail.
If stuck: which-tests takes file names as arguments, so the test needs no git changes.

### P006.25  Phase gate: converge phase 6   [SOL] [T2]
Goal:   Every success line of this phase points at real code or a test, and the phase file is marked Converged.
Read:   specs/P006/spec.md, specs/P006/tasks.md, docs/TESTING.md
Change: specs/P006/tasks.md
Do:     1. Walk the success list in spec.md and point at the code or test for each line. 2. Append any missing work as new lines at the end of tasks.md without editing old lines. 3. Mark the phase Converged with the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not mark it Converged while any success line still has nothing to point at.

## Phase evidence

- `npm run validate` reported `data ok` for weapons, enemies, missions, campaign and star rewards, translations, exclusions and all eight design files. Shop IDs are unique within each inventory category.
- The corruption tests in `test/app/validate.test.ts` check item-specific errors, missing language text and Unicode whole-word exclusions. The list is confined to the development tools.
- The selector test covers data, design, the exclusion list and an unrelated file. Running `npm run which -- design/music.json` selected the fast suite and the validation command.
