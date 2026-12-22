Converged 2026-12-22

# P016 The save system: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P016.01 [SOL] [T5] Define the Save type from the format document
- [x] P016.02 [SOL] [T1] Add newSave with safe starting values
- [x] P016.03 [SOL] [T1] Validate the shape, language and switches
- [x] P016.04 [SOL] [T1] Validate coins, endless best and other numbers
- [x] P016.05 [SOL] [T1] Validate the stars and best records
- [x] P016.06 [SOL] [T1] Validate totals and per-enemy kill counts
- [x] P016.07 [SOL] [T1] Validate owned items and what is worn
- [x] P016.08 [SOL] [T1] Validate medals, daily claim and seen list
- [x] P016.09 [ASTRA] [T1] Read the main save with backup fallback
- [x] P016.10 [ASTRA] [T1] Report broken and newer saves safely
- [x] P016.11 [ASTRA] [T1] Write with a backup copy first
- [x] P016.12 [SOL] [T1] Debounce writes and flush on leaving
- [x] P016.13 [ASTRA] [T1] Add the migrate step chain (repaired)
- [x] P016.14 [SOL] [T1] Build the migration test harness
- [x] P016.26 [SOL] [T1] Distinguish reset from first launch in the save samples
- [x] P016.15 [SOL] [T1] Make sure stars never go down
- [x] P016.16 [SOL] [T1] Keep coins from ever going negative
- [x] P016.17 [SOL] [T1] Never overwrite a medal date
- [x] P016.18 [SOL] [T1] Update totals when a mission ends
- [x] P016.19 [SOL] [T1] Export the save as text in dev
- [x] P016.20 [SOL] [T5] Add dev keys for export and import
- [x] P016.21 [ASTRA] [T1] Survive a full or blocked storage
- [x] P016.22 [SOL] [T1] Add the two save notice strings (repaired)
- [x] P016.27 [ASTRA] [T1] Verify that repaired saves can be written again
- [x] P016.23 [ASTRA] [T5] Port the game to the new save (repaired)
- [x] P016.24 [SOL] [T5] Save at the end of each mission
- [x] P016.25 [SOL] [T2] Phase gate: the save system

### P016.01  Define the Save type from the format document   [SOL] [T5]
Goal:   The Save type and the two storage key names exist in code with the fields of the format document.
Read:   docs/SAVE_FORMAT.md, src/core/types.ts
Change: src/app/save.ts
Do:     1. Create the save module with the Save type, copying every field name and comment from the format document. 2. Import EnemyKind from the core types for totals.byKind and Lang from the strings module for lang. 3. Export SAVE_KEY as sher-choti-save-v1 and BACKUP_KEY as the same name ending in -bak.
Check:  LOOK: after npm run typecheck passes, compare src/app/save.ts with docs/SAVE_FORMAT.md; every field name and both keys are there.
Expect: no field is missing or extra
If stuck: Do not add fields that the document does not list; later pockets rely on this exact shape.

### P016.02  Add newSave with safe starting values   [SOL] [T1]
Goal:   newSave returns a complete fresh save with zero progress and all switches on.
Read:   src/app/save.ts, design/shop.json, src/core/data/enemies.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save: new save is empty": zero coins, stars and kills, switches true, lang 0, adsPersonal false, free items worn. 2. Add newSave(nowIso) with blood, sound, music and vibrate true, lang 0 and adsPersonal false. 3. Set owned and wearing to the first uniform, gun colour and helmet ids in the shop design.
Check:  npm run test:one -- "save: new save is empty"
Expect: 1 pass, 0 fail
If stuck: The time must be passed in as text, so the test gives the same result every run.

### P016.03  Validate the shape, language and switches   [SOL] [T1]
Goal:   validate turns any value into a usable save and repairs a bad language or switch without losing other fields.
Read:   src/app/save.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save validate: flags": null, a number, blood as text and lang 7 give a usable repaired save. 2. Add validate(raw, nowIso) that starts from newSave and copies only fields of the right type. 3. Repair lang unless it is 0, 1 or 2, and each switch unless it is a true or false value.
Check:  npm run test:one -- "save validate: flags"
Expect: 1 pass, 0 fail
If stuck: Treat arrays and null as not being objects, or they slip through the object check.

### P016.04  Validate coins, endless best and other numbers   [SOL] [T1]
Goal:   Bad or negative numbers are replaced one by one while good ones are kept.
Read:   src/app/save.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save validate: numbers": good coins stay; negative coins, text endlessBest, infinite cloudVersion, birthYear 1800 and numeric playerId are repaired. 2. Keep coins, endlessBest and cloudVersion only if finite and zero or more; floor coins and cloudVersion. 3. Keep birthYear only as a whole number from 1900 to 2100, otherwise null; keep playerId only if text.
Check:  npm run test:one -- "save validate: numbers"
Expect: 1 pass, 0 fail
If stuck: Not-a-number passes a plain type check, so test with Number.isFinite instead.

### P016.05  Validate the stars and best records   [SOL] [T1]
Goal:   Stars and best times keep every good mission entry and drop only the bad ones.
Read:   src/app/save.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save validate: records": stars 9 and -1, a word as id and a text best time; good entries stay. 2. Keep a star entry only for mission ids 1 to 21, clamped to the whole numbers 0 to 3. 3. Keep a best entry only when both seconds and kills are finite numbers of zero or more.
Check:  npm run test:one -- "save validate: records"
Expect: 1 pass, 0 fail
If stuck: Record keys arrive from JSON as text, so convert with Number before checking the range.

### P016.06  Validate totals and per-enemy kill counts   [SOL] [T1]
Goal:   Damaged totals are repaired field by field, including every enemy kind.
Read:   src/app/save.ts, src/core/data/enemies.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save validate: totals" with byKind missing two enemies and runs set to a word. 2. Repair runs, wins, kills and seconds to zero when not finite or negative. 3. Build byKind from ENEMY_KINDS, copying each good count and using zero for the rest.
Check:  npm run test:one -- "save validate: totals"
Expect: 1 pass, 0 fail
If stuck: Loop over the list of enemy kinds, not over the saved object, or unknown keys sneak in.

### P016.07  Validate owned items and what is worn   [SOL] [T1]
Goal:   The soldier always wears something he owns, and owned lists hold only text ids.
Read:   src/app/save.ts, design/shop.json
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save validate: items": an unowned worn uniform is replaced, repeats drop, an unknown owned id stays. 2. Keep only text ids without repeats in the three owned lists, and always include the free first item. 3. If a worn id is not in its owned list, replace it with the first item of that group.
Check:  npm run test:one -- "save validate: items"
Expect: 1 pass, 0 fail
If stuck: Do not delete an unknown owned id; a newer shop may have added it.

### P016.08  Validate medals, daily claim and seen list   [SOL] [T1]
Goal:   Medal dates, the daily streak and seen lines survive repair, and junk entries are dropped.
Read:   src/app/save.ts, docs/SAVE_FORMAT.md
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save validate: medals and daily": numeric medal date, text streak day and a repeated seen line are repaired. 2. Keep medal entries whose value is text, and seen entries that are text, without repeats. 3. Repair daily.lastDay to text or null, and streakDay and claims to whole numbers of zero or more. 4. Keep updatedAt if it is text, otherwise use the given time.
Check:  npm run test:one -- "save validate: medals and daily"
Expect: 1 pass, 0 fail
If stuck: An empty medals object is valid and must not be replaced by anything else.

### P016.09  Read the main save with backup fallback   [ASTRA] [T1]
Goal:   loadSave returns the main save, or the backup when the main copy cannot be parsed.
Read:   src/app/save.ts, src/platform/storage.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save load: backup": broken main plus good backup, a good main, and two empty keys. 2. Add loadSave(storage, nowIso) returning a result with a kind of ok, backup or fresh. 3. Parse the main key, then the backup key, and pass whatever parses through validate. 4. Return fresh with no notice when both keys are empty.
Check:  npm run test:one -- "save load: backup"
Expect: 1 pass, 0 fail
If stuck: JSON.parse throws on broken text, so catch it for each key separately.

### P016.10  Report broken and newer saves safely   [ASTRA] [T1]
Goal:   Two broken copies give a fresh save with a notice, and a save from a newer app is left untouched.
Read:   src/app/save.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save load: newer version": a v 2 save stays byte for byte, and two broken copies give kind reset. 2. Add a result kind newer when v is a number above 1; return no save to write. 3. Add a result kind reset when text exists in either key but neither can be read.
Check:  npm run test:one -- "save load: newer version"
Expect: 1 pass, 0 fail
If stuck: A newer save must never reach validate, which would strip its new fields and damage it.

### P016.11  Write with a backup copy first   [ASTRA] [T1]
Goal:   Every write first copies the old save to the backup key and then stores the new one.
Read:   src/app/save.ts, src/platform/storage.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save write: backup": the second write leaves the first in the backup key, and broken text is never copied there. 2. Add writeSave(storage, save, nowIso) that stamps updatedAt and stores the save as JSON. 3. Copy the main value to the backup key only when it parses, so a broken copy never replaces a good one.
Check:  npm run test:one -- "save write: backup"
Expect: 1 pass, 0 fail
If stuck: Copy the old text before writing the new one; the other order saves the same value twice.

### P016.12  Debounce writes and flush on leaving   [SOL] [T1]
Goal:   Many changes close together cause one write, and leaving the app writes at once.
Read:   src/app/save.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save saver: debounce": with a fake timer, three changes give one write and flush writes a waiting one now. 2. Add createSaver(write, schedule) with change(save) waiting 500 ms and flush() writing now. 3. Test that flush with nothing waiting writes nothing. 4. Test that two changes spaced a second apart give two separate writes.
Check:  npm run test:one -- "save saver: debounce"
Expect: 1 pass, 0 fail
If stuck: Take the timer as an argument; a real timeout makes the test slow and flaky.

### P016.13  Add the migrate step chain   [ASTRA] [T1]
Goal:   Preserve complete v1 fields, restore the v1 marker when absent, and upgrade the known legacy prototype through its pure version step.
Read:   src/app/save.ts, docs/SAVE_FORMAT.md
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save migrate: v1 identity": a v 1 object and one with no v come back with the same fields. 2. Add a step table keyed by source version, including the existing v0 prototype step, and migrate(raw) that applies steps in order. 3. Treat missing v as version 1 for complete records and use the legacy converter for the unversioned prototype, and call migrate inside loadSave before validate.
Check:  npm run test:one -- "save migrate: v1 identity"
Expect: 1 pass, 0 fail
If stuck: Stop with the newer result before migrating when v is above the current version.

### P016.14  Build the migration test harness   [SOL] [T1]
Goal:   Every sample save in one file loads with its expected stars and coins.
Read:   src/app/save.ts, test/app/save.test.ts
Change: test/app/save-samples.json, test/app/save.test.ts
Do:     1. Write the test "save samples: all load": load every entry of the samples file and check stars and coins. 2. Add three samples: a full version 1 save, a prototype save with stars, blood and lang, and junk. 3. Store beside each sample the stars and coins expected after loading.
Check:  npm run test:one -- "save samples: all load"
Expect: 1 pass, 0 fail
If stuck: The prototype shape has no v field and only three fields; copy it exactly.

### P016.15  Make sure stars never go down   [SOL] [T1]
Goal:   Recording a worse result leaves the best stars and best time as they were.
Read:   src/app/save.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save rule: stars": three stars then one stay three; a slower, weaker best changes nothing. 2. Add recordStars(save, mission, stars) returning a new save with the higher value. 3. Add recordBest(save, mission, seconds, kills) keeping the shorter winning time and the higher kills.
Check:  npm run test:one -- "save rule: stars"
Expect: 1 pass, 0 fail
If stuck: Return a new object each time; changing the old one breaks the test and later undo.

### P016.16  Keep coins from ever going negative   [SOL] [T1]
Goal:   Spending more than the player has is refused and earning a bad amount changes nothing.
Read:   src/app/save.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save rule: coins" spending 100 from 50 and adding a negative amount. 2. Add addCoins(save, amount) that ignores amounts that are not whole positive numbers. 3. Add spendCoins(save, amount) returning a result of kind ok with the new save, or kind short. 4. Also test that spending exactly the balance leaves zero coins.
Check:  npm run test:one -- "save rule: coins"
Expect: 1 pass, 0 fail
If stuck: Spending exactly the whole balance is allowed and leaves zero.

### P016.17  Never overwrite a medal date   [SOL] [T1]
Goal:   A medal keeps the first date it was earned, however many times it is awarded.
Read:   src/app/save.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save rule: medal date" awarding pehli_jeet on two different dates. 2. Add awardMedal(save, id, isoDate) returning the same save when the id already has a date. 3. Otherwise return a new save with that date added. 4. Also test that awarding a second medal keeps the first one.
Check:  npm run test:one -- "save rule: medal date"
Expect: 1 pass, 0 fail
If stuck: Check that the key exists, not that the date is truthy, and copy the medals object.

### P016.18  Update totals when a mission ends   [SOL] [T1]
Goal:   A finished mission adds one run, any win, its kills, seconds and kills by enemy kind.
Read:   src/app/save.ts, src/core/types.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save totals: mission end": one win and one loss add runs, wins, kills, seconds and per-enemy counts. 2. Add applyTotals(save, result, byKind) using RunResult for won, kills and seconds. 3. Add each enemy count from byKind to the saved count for that kind. 4. Do not touch stars or coins here.
Check:  npm run test:one -- "save totals: mission end"
Expect: 1 pass, 0 fail
If stuck: The per-kind counts live in world.stats, not in the run result.

### P016.19  Export the save as text in dev   [SOL] [T1]
Goal:   A developer can turn the current save into one line of text.
Read:   src/app/save.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save export: round trip": exported text reads back equal; junk and a v 2 text return bad. 2. Add exportText(save) and importText(text, nowIso) returning kind ok with a save, or kind bad. 3. Pass imported data through migrate and validate, and refuse a newer version.
Check:  npm run test:one -- "save export: round trip"
Expect: 1 pass, 0 fail
If stuck: Importing junk must return bad, not a fresh save that silently replaces progress.

### P016.20  Add dev keys for export and import   [SOL] [T5]
Goal:   In the desktop browser one key shows the save text and another loads pasted text.
Read:   src/web/main.ts, src/app/save.ts, src/platform/index.ts
Change: src/web/main.ts
Do:     1. Only when isDev(location.search) is true, add the keys E and I. 2. On E, load with loadSave from the platform storage and show exportText in window.prompt. 3. On I, ask for text, run importText, and on ok writeSave and reload the page.
Check:  LOOK: after npm run build open out/sher-choti.html?dev=1, press E, change coins to 77, press I and paste; after reload E shows coins 77.
Expect: the save text starts with {"v":1 and keeps coins 77
If stuck: main.ts still has its old save code here, so read the save through loadSave, not from that object.

### P016.21  Survive a full or blocked storage   [ASTRA] [T1]
Goal:   When a storage set throws, writeSave returns failed and the saver writes the value on a later try.
Read:   src/app/save.ts, src/platform/storage.ts
Change: src/app/save.ts, test/app/save.test.ts
Do:     1. Write the test "save quota: keeps playing": a throwing set gives failed; once set works, flush writes the kept value. 2. Make writeSave catch the error and return kind failed, otherwise kind ok. 3. Make the saver keep the unsaved value and retry it on the next change or flush.
Check:  npm run test:one -- "save quota: keeps playing"
Expect: 1 pass, 0 fail
If stuck: A failed backup copy must not stop the attempt to write the main key.

### P016.22  Add the two save notice strings   [SOL] [T1]
Goal:   Lines for a reset save and an update request exist in all three languages.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, test/app/save.test.ts, design/data.json
Do:     1. Write the test "save notices: three languages": save.reset and save.update each have three non-empty lines. 2. Add key save.reset saying the old progress could not be read and a new game has started. 3. Add key save.update asking the player to update the app to open this progress.
Check:  npm run test:one -- "save notices: three languages"
Expect: 1 pass, 0 fail
If stuck: Keep each line short, under 70 letters, so it fits a phone without shrinking much.

### P016.23  Port the game to the new save   [ASTRA] [T5]
Goal:   The running game loads and writes through the save module and shows the reset notice.
Read:   src/web/main.ts, src/app/save.ts, src/platform/storage.ts
Change: src/web/main.ts, src/platform/storage.ts, test/app/storage.test.ts
Do:     1. Replace the local Save type, load and persist with loadSave and createSaver using the platform storage. 2. Show save.reset once after a reset result, and save.update with no writing after a newer result. 3. Flush the saver when the page is hidden, using the pause hook the app already has.
Check:  LOOK: src/web/main.ts has no localStorage call; after npm run build, open with ?dev=1, set the save key to "x", delete the backup, reload; save.reset shows.
Expect: no direct storage call and the reset line shows once
If stuck: With a newer result, play on a temporary new save and block every write.

### P016.24  Save at the end of each mission   [SOL] [T5]
Goal:   A finished mission is stored once and is still there after a reload.
Read:   src/web/main.ts, src/app/save.ts
Change: src/web/main.ts, src/app/save.ts, test/app/save.test.ts
Do:     1. Write and run the test "save end: applies once": finishMission(save, result, byKind) records totals, best, and stars on a win. 2. Add finishMission using applyTotals, recordStars and recordBest. 3. Call it in main.ts only where the world first ends, then flush. 4. Leave settings changes using change() on the saver.
Check:  LOOK: after npm run build open out/sher-choti.html?dev=1, lose mission 1 once, reload and press E; totals.runs has risen by exactly 1.
Expect: one run recorded, still there after reload
If stuck: The end check runs every frame, so guard it or one mission is counted many times.

### P016.25  Phase gate: the save system   [SOL] [T2]
Goal:   Every success line of this phase points at real code or a real test, and the phase is marked Converged.
Read:   specs/P016/spec.md, specs/P016/tasks.md
Change: specs/P016/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new numbered lines at the end of the phase tasks file. 3. Write Converged and today's date at the top of that tasks file. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier pocket lines; new work goes only at the end of the list.

### P016.26  Distinguish reset from first launch in the save samples   [SOL] [T1]
Goal:   Unreadable storage requires a reset notice. A new player gets no warning.
Read:   src/app/save.ts, test/app/save-samples.json, test/app/save.test.ts
Change: test/app/save-samples.json
Do:     Align the malformed sample with the reset status from P016.10. Keep intact profiles unchanged and retain all field assertions.
Check:  npm run test:one -- "save samples: all load"
Expect: 1 pass, 0 fail
If stuck: Check the two-empty-slots case separately in save load: backup.

### P016.27  Verify that repaired saves can be written again   [ASTRA] [T1]
Goal:   Preserve usable fields when a partial profile contains values that the strict writer would reject.
Read:   src/app/save.ts, test/app/save.test.ts, docs/SAVE_FORMAT.md
Change: src/app/save.ts, test/app/save.test.ts
Do:     Distinguish empty junk from a recoverable profile. Repair invalid dates, impossible counts and missing fields for storage without changing complete profiles.
Check:  npm run test:one -- "save load: repaired profile is writable"
Expect: 1 pass, 0 fail
If stuck: Keep the field validator and the storage acceptance rules independently testable.

## Phase evidence
- finishMission matches recordResult for wins, losses and Endless. Chromium counted one primary write on a loss, one run after reload, and matching developer export. A victory with 11 upgrades persisted three stars and 397 kills through reload. An older driver that skipped the initial frame stopped with 26 seconds left. The current fixed-step driver exercised all 11 upgrade taps.
- A real browser profile with a broken primary loaded the previous three stars. Three settings changes coalesced and left the original good backup intact. Hiding the page flushed a language change immediately.
- The save rule tests protect high scores, nonnegative balances and medal dates. The sample loader covers both old inventory IDs and the unversioned prototype. The strict raw decoder rejects missing fields, while the loader can repair a missing marker.
- The browser checks covered reset notification, no write on opening damaged data, developer import and export of 77 coins, and read-only handling for a newer save. Bad imports leave both slots alone. Ordinary play has no import or export shortcuts.
- Quota and blocked storage tests exercise failed writes, latest-value retry, stale tabs and readback. The live browser fallback remains in memory when storage access is blocked. Test devices for this phase were emulated in Chromium.
