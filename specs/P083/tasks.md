Converged 2026-12-22

# P083 Record board screen: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P083.01 [SOL] [T1] Define the four tabs and their missions
- [x] P083.02 [SOL] [T1] Build the server key for a board
- [x] P083.03 [SOL] [T1] Format board times
- [x] P083.04 [SOL] [T1] Format kill and star values
- [x] P083.05 [ASTRA] [T1] Type the board fetch and its fake
- [x] P083.26 [SOL] [T1] Move anonymous Endless lookup to the weekly board
- [x] P083.06 [SOL] [T1] Cache the last list with its time
- [x] P083.07 [SOL] [T1] Load a board and fill the cache
- [x] P083.08 [SOL] [T1] Fall back to the cache when offline
- [x] P083.09 [SOL] [T1] Add the record screen words (repaired)
- [x] P083.10 [SOL] [T1] Step through the picker choices
- [x] P083.11 [SOL] [T1] Read the player's own value from the save
- [x] P083.12 [SOL] [T1] Find the player's rank in the list
- [x] P083.13 [SOL] [T5] Draw the four tabs (repaired)
- [x] P083.14 [SOL] [T5] Draw the mission picker
- [x] P083.15 [SOL] [T5] Draw rank, name and value rows (repaired)
- [x] P083.16 [SOL] [T5] Pin the player's own row (repaired)
- [x] P083.17 [SOL] [T1] Show the offline note with its time (repaired)
- [x] P083.18 [SOL] [T1] Refresh on open and ignore late answers
- [x] P083.19 [SOL] [T5] Make tabs and arrows respond (repaired)
- [x] P083.20 [SOL] [T5] Wire home, Back and reopen (repaired)
- [x] P083.21 [SOL] [T1] Accept names of 3 to 16 characters
- [x] P083.27 [SOL] [T1] Include the nonpersonal name in the fresh profile check
- [x] P083.22 [SOL] [T1] Refuse names on the bad-word list
- [x] P083.28 [SOL] [T1] Apply the same display-name rules to saved imports
- [x] P083.23 [SOL] [T5] Edit the name from your row (repaired)
- [x] P083.24 [ASTRA] [T1] Save the new name and send it (repaired)
- [x] P083.29 [SOL] [T1] Clarify empty cache and retain picker choice types
- [x] P083.30 [SOL] [T1] Verify historical profiles fill the missing name
- [x] P083.31 [SOL] [T1] Verify saved display names before publishing them
- [x] P083.32 [SOL] [T1] Wire record name edits to the guarded profile
- [x] P083.34 [SOL] [T1] Carry all board labels and name feedback into the offline export
- [x] P083.35 [SOL] [T1] Retire the last placeholder after the three live controllers take over
- [x] P083.33 [SOL] [T1] Add visible keyboard focus to the records board
- [x] P083.37 [SOL] [T1] Use the platform calendar for record dates and cached fetch times
- [x] P083.36 [SOL] [T1] Release records drags when the screen is obscured
- [x] P083.38 [SOL] [T1] Keep wheel, touch and keyboard on the same leaderboard rows
- [x] P083.39 [SOL] [T1] Show the selected Kashmir landscape on an empty board
- [x] P083.40 [SOL] [T1] Fill empty boards with personal mission and career results
- [x] P083.25 [SOL] [T2] Phase gate: confirm phase 83 is complete

### P083.01  Define the four tabs and their missions   [SOL] [T1]
Goal:   records.ts lists the four board tabs and which missions each one offers.
Read:   design/boards.json, src/core/data/missions.ts
Change: src/app/records.ts, test/app/records.test.ts
Do:     1. Write the test "records tabs: time and kills lists match the design". 2. Add BoardTab as time, kills, endless or stars. 3. Time offers missions whose objective is not survive or hold; kills offers survive and hold missions. 4. Stars offers no mission; endless offers week or all-time.
Check:  npm run test:one -- "records tabs: time"
Expect: 1 pass, 0 fail
If stuck: Mission 21 is Endless and belongs only to the endless tab.

### P083.02  Build the server key for a board   [SOL] [T1]
Goal:   boardQuery turns a tab and choice into the board name, mission number and week.
Read:   src/app/records.ts, src/platform/clock.ts, docs/DATABASE.md
Change: src/app/records.ts, test/app/records.test.ts
Do:     1. Write the test "records query: the week starts on Monday in IST". 2. Add boardQuery(tab, choice, today) returning board, mission and week. 3. Use endless_week with this Monday's date; every other board uses 1970-01-05. 4. Stars uses mission 0 and endless uses mission 21.
Check:  npm run test:one -- "records query: the week"
Expect: 1 pass, 0 fail
If stuck: A Sunday belongs to the week that began six days earlier.

### P083.03  Format board times   [SOL] [T1]
Goal:   Seconds show as minutes, seconds and one decimal.
Read:   src/app/records.ts, design/boards.json
Change: src/app/records.ts, test/app/records.test.ts
Do:     1. Write the test "records time: 0, 59.96, 75.4 and 3600 seconds". 2. Add formatBoardTime(seconds) returning text like 1:15.4. 3. Round to tenths before splitting into minutes. 4. Keep hours as minutes, so one hour reads 60:00.0.
Check:  npm run test:one -- "records time: 0"
Expect: 1 pass, 0 fail
If stuck: Rounding after the split can print 0:60.0; round first.

### P083.04  Format kill and star values   [SOL] [T1]
Goal:   Kill counts show with Indian digit grouping and stars show as a number out of 60.
Read:   src/app/records.ts
Change: src/app/records.ts, test/app/records.test.ts
Do:     1. Write the test "records kills: 999, 1000 and 123456 are grouped". 2. Add formatKills giving 999, 1,000 and 1,23,456. 3. Add formatValue(tab, value) choosing time, kills or stars text. 4. Write the grouping by hand so every phone shows the same.
Check:  npm run test:one -- "records kills: 999"
Expect: 1 pass, 0 fail
If stuck: The server may send numbers as strings; convert with Number first.

### P083.05  Type the board fetch and its fake   [ASTRA] [T1]
Goal:   net.board returns rows of place, name and value, or a failure, and the offline fake fails.
Read:   src/platform/net.ts, server/schema.sql, test/app/net.test.ts
Change: src/platform/net.ts, test/app/records.test.ts, test/app/net.test.ts
Do:     1. Write the test "records net: the offline fake reports failure". 2. Rename phase 10's topScores to board(query), returning BoardResult: ok with rows, or fail; ask for 50 rows. 3. Update offlineNet, scriptedNet and the net tests to the new name and BoardRow type. 4. Let the fake take the result it should give; real calls arrive in phase 87.
Check:  npm run test:one -- "records net: the offline"
Expect: 1 pass, 0 fail
If stuck: Keep the other four net calls exactly as they are.

### P083.06  Cache the last list with its time   [SOL] [T1]
Goal:   Each board's last good list is stored beside the save with the time it was fetched.
Read:   src/app/records.ts, src/platform/storage.ts
Change: src/app/records.ts, test/app/records.test.ts
Do:     1. Write the test "records cache: a written list reads back with its time". 2. Add writeCache and readCache under the key sher-choti-boards-v1. 3. Keep one entry per board, mission and week, at most 30 entries. 4. Return nothing for broken JSON instead of throwing.
Check:  npm run test:one -- "records cache: a written"
Expect: 1 pass, 0 fail
If stuck: Do not put this inside the save; cloud save has a size limit.

### P083.07  Load a board and fill the cache   [SOL] [T1]
Goal:   A successful fetch returns fresh rows and replaces the cached copy.
Read:   src/app/records.ts, src/platform/net.ts
Change: src/app/records.ts, test/app/records.test.ts
Do:     1. Write the test "records load: fresh rows are cached". 2. Add loadBoard(query, net, storage, now) returning a view with rows, time and source. 3. On ok, write the cache and return source fresh. 4. Cut the list at 50 rows.
Check:  npm run test:one -- "records load: fresh"
Expect: 1 pass, 0 fail
If stuck: Take now as an argument so the test controls the time.

### P083.08  Fall back to the cache when offline   [SOL] [T1]
Goal:   A failed or thrown fetch shows the cached list, or an empty offline view.
Read:   src/app/records.ts, src/platform/net.ts
Change: src/app/records.ts, test/app/records.test.ts
Do:     1. Write the test "records offline: a failed net call shows the cached list". 2. Return source cached with the stored time when the net fails. 3. Return source none when there is no cache. 4. Catch a rejected promise the same way as a fail result.
Check:  npm run test:one -- "records offline: a failed"
Expect: 1 pass, 0 fail
If stuck: A failed fetch must never overwrite a good cache.

### P083.09  Add the record screen words   [SOL] [T1]
Goal:   All new record screen words exist in three languages.
Read:   src/core/data/strings.ts
Change: src/core/data/strings.ts, test/app/records-screen.test.ts
Do:     1. Write the test "records words: every new key has three languages". 2. Add four tab names, week, all-time, your row, loading, no records yet and offline list from. 3. Add name edit, name too short or long, and name not allowed. 4. Write each as Hinglish, Hindi and English, keeping tab names to one short word.
Check:  npm run test:one -- "records words: every new key"
Expect: 1 pass, 0 fail
If stuck: Tab names must fit 160 pixels each, so keep them to one short word.

### P083.10  Step through the picker choices   [SOL] [T1]
Goal:   The picker moves forward and back through the choices of the current tab and wraps.
Read:   src/app/records.ts
Change: src/app/records.ts, test/app/records.test.ts
Do:     1. Write the test "records picker: next wraps to the first mission", also going back and keeping each tab choice. 2. Add step(tab, choice, direction) returning the next choice. 3. Remember the choice of each tab while the screen is open. 4. Give the stars tab a single fixed choice.
Check:  npm run test:one -- "records picker: next"
Expect: 1 pass, 0 fail
If stuck: Mission numbers in one tab are not consecutive, so step by list position.

### P083.11  Read the player's own value from the save   [SOL] [T1]
Goal:   ownValue gives the player's best for the board shown, or none.
Read:   src/app/records.ts, src/app/save.ts
Change: src/app/records.ts, test/app/records.test.ts
Do:     1. Write the test "records own: an unwon mission has no time", also checking kills, both endless choices and star sum. 2. Add ownValue(save, tab, choice) returning a number or null. 3. Time needs stars above zero; kills and all-time endless use saved bests. 4. Stars is the sum of save.stars; weekly endless gives null.
Check:  npm run test:one -- "records own: an unwon"
Expect: 1 pass, 0 fail
If stuck: A best time from a lost run is not a win time.

### P083.12  Find the player's rank in the list   [SOL] [T1]
Goal:   ownRow gives the player's name, value and the rank when a matching row is listed.
Read:   src/app/records.ts
Change: src/app/records.ts, test/app/records.test.ts
Do:     1. Write the test "records rank: a matching name and value gives the place". 2. Add ownRow(rows, name, value) returning name, value and place or null. 3. Match only when both name and value are equal. 4. With no value, show dashes for value and place.
Check:  npm run test:one -- "records rank: a matching"
Expect: 1 pass, 0 fail
If stuck: The board function sends no player id, so never match on name alone.

### P083.13  Draw the four tabs   [SOL] [T5]
Goal:   The record screen shows title, four tabs with one highlighted and Back.
Read:   src/app/records.ts, src/app/screens.ts, src/web/main.ts
Change: src/app/records-screen.ts, test/app/records-screen.test.ts
Do:     1. Draw screen id records with the existing screen routine. 2. Split the tab box into four equal tabs from the string table. 3. Highlight the current tab. 4. Start on the fastest tab.
Check:  LOOK: run npm run build, open out/sher-choti.html, tap Record Board on home, and see four tabs.
Expect: four tabs, the first highlighted
If stuck: Register the screen in main.ts and route the home records button here, or the LOOK cannot open it.

### P083.14  Draw the mission picker   [SOL] [T5]
Goal:   A row under the tabs shows the current choice with arrows on both sides.
Read:   src/app/records-screen.ts, src/app/records.ts
Change: src/app/records-screen.ts
Do:     1. Draw a left arrow, the mission name and a right arrow in the picker box. 2. Show week or all-time on the endless tab. 3. Hide the picker on the stars tab. 4. Shrink a long mission name to fit.
Check:  LOOK: open out/sher-choti.html after npm run build, open Record Board, and see a mission name between two arrows.
Expect: one mission name with two arrows
If stuck: Mission names already have string keys; do not add new ones.

### P083.15  Draw rank, name and value rows   [SOL] [T5]
Goal:   The list shows one row per record with three aligned columns.
Read:   src/app/records-screen.ts, src/app/records.ts, src/platform/net.ts
Change: src/app/records-screen.ts, test/app/records-screen.test.ts
Do:     1. Draw rank at left, name in the middle and formatted value at right. 2. Fit as many rows as the list box holds and scroll by dragging, forwarding pointer moves from main.ts. 3. Show the empty text when there are no rows. 4. Clip drawing to the list box.
Check:  LOOK: open out/sher-choti.html with a temporary fake list of 50 rows, and see rank, name and value columns.
Expect: rows scroll and stay inside the box
If stuck: Remove the temporary fake rows before you finish.

### P083.16  Pin the player's own row   [SOL] [T5]
Goal:   The player's row stays at the bottom however far the list is scrolled.
Read:   src/app/records-screen.ts, src/app/records.ts
Change: src/app/records-screen.ts, test/app/records-screen.test.ts
Do:     1. Draw ownRow in the panel box below the list. 2. Label it with the your row text. 3. Show dashes where value or place is unknown. 4. Give it a colour different from the list rows.
Check:  LOOK: open out/sher-choti.html after npm run build, scroll Record Board, and see your row stay fixed at the bottom.
Expect: your row does not move
If stuck: The panel is separate from the list box, so scrolling must not move it.

### P083.17  Show the offline note with its time   [SOL] [T1]
Goal:   A cached list says it is offline with its fetch time, and a fresh list shows no note.
Read:   src/app/records-screen.ts, src/app/records.ts, test/app/records.test.ts
Change: src/app/records-screen.ts, test/app/records-screen.test.ts
Do:     1. Write the test "records note: cached shows the IST time" for cached, none and fresh. 2. Add offlineNote(view, t) in records.ts: note with date and time, note alone, or nothing. 3. Format the stored time in IST. 4. Draw that text on one line above the rows.
Check:  npm run test:one -- "records note: cached shows"
Expect: 1 pass, 0 fail
If stuck: The built page has only the offline fake, so no cache can be seen by hand yet.

### P083.18  Refresh on open and ignore late answers   [SOL] [T1]
Goal:   Opening or changing a board fetches again, and only the newest answer is kept.
Read:   src/app/records-screen.ts, src/app/records.ts
Change: src/app/records.ts, src/app/records-screen.ts, test/app/records.test.ts
Do:     1. Write the test "records stale: an older answer is dropped", also checking each open or change makes one request. 2. Give each request a rising number and keep only the newest. 3. Show cached rows or the loading text while waiting. 4. Fetch when the screen opens; add no pull gesture.
Check:  npm run test:one -- "records stale: an older"
Expect: 1 pass, 0 fail
If stuck: A slow answer for another tab must not replace the current list.

### P083.19  Make tabs and arrows respond   [SOL] [T5]
Goal:   Tapping a tab or arrow changes the board and reloads it.
Read:   src/app/records-screen.ts, src/app/screens.ts
Change: src/app/records-screen.ts, test/app/records-screen.test.ts
Do:     1. Hit-test the four tabs and the two arrows. 2. Change tab or choice, then call loadBoard. 3. Reset the list scroll to the top. 4. Play the tap sound.
Check:  LOOK: open out/sher-choti.html after npm run build, tap each tab and arrow, and see the heading change each time.
Expect: every tap changes what is shown
If stuck: A drag that scrolls the list must not count as a tap.

### P083.20  Wire home, Back and reopen   [SOL] [T5]
Goal:   Back closes the record screen and reopening keeps the last tab.
Read:   src/app/screens.ts, src/app/records-screen.ts
Change: src/app/records-controller.ts, src/web/main.ts, test/app/records-controller.test.ts
Do:     1. Check the home records button pushes the records screen only once, even on a double tap. 2. Back and the phone's back key pop it. 3. Cancel pending answers when the screen closes. 4. Keep the last chosen tab for this session.
Check:  LOOK: open out/sher-choti.html after npm run build, open Record Board, tap Wapas, reopen, and see the same tab.
Expect: Back returns home and reopening keeps the tab
If stuck: Do not stack two copies of the screen on a double tap.

### P083.21  Accept names of 3 to 16 characters   [SOL] [T1]
Goal:   The save holds a player name, Fauji by default, and checkName refuses names outside 3 to 16 characters.
Read:   src/app/save.ts, docs/SAVE_FORMAT.md, server/schema.sql
Change: src/app/save.ts, docs/SAVE_FORMAT.md, test/app/records.test.ts
Do:     1. Write the test "records name: 2 and 17 characters are refused", also checking newSave, an old save and the doc row. 2. Add checkName(text) in save.ts: trim, join double spaces, count characters, return ok or length. 3. Add save.name, default Fauji in newSave; validate gives Fauji when missing or refused. 4. Add name to docs/SAVE_FORMAT.md, keeping the save version unchanged.
Check:  npm run test:one -- "records name: 2 and"
Expect: 1 pass, 0 fail
If stuck: validate fills old saves so no migration step is needed; count with Array.from like the server does.

### P083.22  Refuse names on the bad-word list   [SOL] [T1]
Goal:   Abusive or reserved words in a name are refused, whatever their capitals or spacing.
Read:   src/app/records.ts, src/app/save.ts
Change: design/bad_words.json, src/app/records.ts, test/app/records.test.ts
Do:     1. Write the test "records words: a listed word with spaces is refused". 2. Create design/bad_words.json with lowercase Hindi, Hinglish and English abusive words and admin. 3. Compare after lowercasing and removing spaces and punctuation. 4. Add checkPlayerName(text) in records.ts: run checkName from save.ts, then return notAllowed for listed words.
Check:  npm run test:one -- "records words: a listed"
Expect: 1 pass, 0 fail
If stuck: Short entries can block innocent names; keep entries at four letters or more.

### P083.23  Edit the name from your row   [SOL] [T5]
Goal:   Tapping your row asks for a new name and shows why a bad one is refused.
Read:   src/app/records-screen.ts, src/app/records.ts, src/platform/index.ts
Change: src/app/records-screen.ts, src/platform/index.ts, test/app/records-screen.test.ts
Do:     1. Add askText(current) to the platform layer using the browser prompt. 2. On tapping your row, ask, then run checkPlayerName. 3. Show the matching message when refused. 4. Keep the old name when the player cancels.
Check:  LOOK: open out/sher-choti.html after npm run build, tap your row, type ab, and see the length message.
Expect: the refusal message appears
If stuck: The prompt call belongs in src/platform, never in src/app.

### P083.24  Save the new name and send it   [ASTRA] [T1]
Goal:   An accepted name survives a reload and is offered to the server.
Read:   src/app/records-screen.ts, src/platform/net.ts, src/app/save.ts
Change: src/app/records.ts, src/platform/net.ts, test/app/records.test.ts
Do:     1. Write the test "records rename: the accepted name reaches the fake net", also reloading the written save. 2. Add net.setName(name) returning ok or fail; the offline fake fails. 3. Write the save first, then call setName without waiting on it. 4. Reload the current board after ok.
Check:  npm run test:one -- "records rename: the accepted"
Expect: 1 pass, 0 fail
If stuck: A failed send must keep the local name and show no error.

### P083.25  Phase gate: confirm phase 83 is complete   [SOL] [T2]
Goal:   Every success line of phase 83 points at code or a test, and tasks.md says Converged.
Read:   specs/P083/spec.md, specs/P083/tasks.md
Change: specs/P083/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, mark the phase Converged with today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.

### P083.26  Move anonymous Endless lookup to the weekly board   [SOL] [T1]
Goal:   Retire the old board lookup without losing the offline Endless view.
Read:   src/app/endless.ts, src/platform/net.ts, test/app/endless.test.ts
Change: src/app/endless.ts, src/platform/net.ts, test/app/endless.test.ts
Do:     Move anonymous Endless lookup to the weekly board.
Check:  npm run test:one -- "endless: offline boards"
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.27  Include the nonpersonal name in the fresh profile check   [SOL] [T1]
Goal:   New profiles should open with a pseudonym and no personal details.
Read:   test/app/save.test.ts
Change: test/app/save.test.ts
Do:     Include the nonpersonal name in the fresh profile check.
Check:  npm run test:one -- "fresh v2 profiles"
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.28  Apply the same display-name rules to saved imports   [SOL] [T1]
Goal:   Importing an older profile cannot bypass the name checks.
Read:   src/app/records.ts, src/app/save.ts, test/app/records.test.ts
Change: src/app/records.ts, src/app/save.ts, test/app/records.test.ts
Do:     Apply the same display-name rules to saved imports.
Check:  npm run test:one -- "records import: refused names"
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.29  Clarify empty cache and retain picker choice types   [SOL] [T1]
Goal:   Keep the picker selection typed and the empty cache distinguishable.
Read:   src/app/records.ts, test/app/records.test.ts
Change: src/app/records.ts, test/app/records.test.ts
Do:     Clarify empty cache and retain picker choice types.
Check:  npm run test:one -- "records cache: a written"
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.30  Verify historical profiles fill the missing name   [SOL] [T1]
Goal:   Adding a name preserves existing saves and all old values.
Read:   test/app/save.test.ts
Change: test/app/save.test.ts
Do:     Verify historical profiles fill the missing name.
Check:  npm run test:one -- "save samples: all"
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.31  Verify saved display names before publishing them   [SOL] [T1]
Goal:   Hold a name change until the two local slots can be verified.
Read:   src/platform/storage.ts, test/app/records-name-write.test.ts
Change: src/platform/storage.ts, test/app/records-name-write.test.ts
Do:     Verify saved display names before publishing them.
Check:  npm run test:one -- "records name write:"
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.32  Wire record name edits to the guarded profile   [SOL] [T1]
Goal:   A refusal should leave both the network and saved name alone.
Read:   src/app/records-controller.ts, src/web/main.ts, test/app/records-controller.test.ts
Change: src/app/records-controller.ts, src/web/main.ts, test/app/records-controller.test.ts
Do:     Wire record name edits to the guarded profile.
Check:  npm run test:one -- "records controller: refused edits"
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.34  Carry all board labels and name feedback into the offline export   [SOL] [T1]
Goal:   Keep the three board translations available in the offline design bundle.
Read:   design/data.json
Change: design/data.json
Do:     Carry all board labels and name feedback into the offline export.
Check:  npm run validate
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.35  Retire the last placeholder after the three live controllers take over   [SOL] [T1]
Goal:   The completed board replaces the old placeholder controller.
Read:   src/web/main.ts
Change: src/web/main.ts
Do:     Retire the last placeholder after the three live controllers take over.
Check:  npm run typecheck
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.33  Add visible keyboard focus to the records board   [SOL] [T1]
Goal:   Reach all tabs, arrows and actions with visible keyboard focus.
Read:   src/app/records-controller.ts, src/app/records-screen.ts, src/web/main.ts
Change: src/app/records-controller.ts, src/app/records-screen.ts, src/web/main.ts
Do:     Add visible keyboard focus to the records board.
Check:  LOOK: Check the built leaderboard with a cached list and an empty tab.
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.37  Use the platform calendar for record dates and cached fetch times   [SOL] [T1]
Goal:   Persist actual fetch times independently of the animation clock.
Read:   src/platform/clock.ts, src/web/main.ts
Change: src/platform/clock.ts, src/web/main.ts
Do:     Use the platform calendar for record dates and cached fetch times.
Check:  node tools/constitution-check.ts
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.36  Release records drags when the screen is obscured   [SOL] [T1]
Goal:   A hidden page must release any in-progress swipe.
Read:   src/app/records-controller.ts, src/web/main.ts, test/app/records-controller.test.ts
Change: src/app/records-controller.ts, src/web/main.ts, test/app/records-controller.test.ts
Do:     Release records drags when the screen is obscured.
Check:  npm run test:one -- "records controller: cancelling a hidden drag"
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.38  Keep wheel, touch and keyboard on the same leaderboard rows   [SOL] [T1]
Goal:   Read large boards using a wheel and resume keyboard navigation at the same row.
Read:   src/app/records-controller.ts, src/web/main.ts, test/app/records-controller.test.ts
Change: src/app/records-controller.ts, src/web/main.ts, test/app/records-controller.test.ts
Do:     Keep wheel, touch and keyboard on the same leaderboard rows.
Check:  npm run test:one -- "records controller: wheel"
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.39  Show the selected Kashmir landscape on an empty board   [SOL] [T1]
Goal:   Give the offline board the matching mission panorama.
Read:   src/app/records-controller.ts, src/app/records-screen.ts, src/web/main.ts
Change: src/app/records-controller.ts, src/app/records-screen.ts, src/web/main.ts
Do:     Show the selected Kashmir landscape on an empty board.
Check:  LOOK: Check the built leaderboard with a cached list and an empty tab.
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

### P083.40  Fill empty boards with personal mission and career results   [SOL] [T1]
Goal:   Use the player’s real results when the local board has no opponents.
Read:   src/app/records-controller.ts, src/app/records-screen.ts, test/app/records-screen.test.ts
Change: src/app/records-controller.ts, src/app/records-screen.ts, test/app/records-screen.test.ts
Do:     Fill empty boards with personal mission and career results.
Check:  npm run test:one -- "records screen: personal history"
Expect: All checks pass
If stuck: Keep the working offline path and narrow the failing case.

## Verification

- test/app/records.test.ts and records-screen.test.ts cover all four tabs, mission and period selection, row formatting, stale dates, personal records, scrolling, name boundaries and the blocked list.
- test/app/records-controller.test.ts exercises race handling, route changes, input cancellation and reloads. records-name-write.test.ts verifies persistence and recovery.
- Checked the offline build in Chromium at 540 × 960. A synthetic 50-entry cache scrolled to the final row while the player's own row stayed visible. Blur released an unfinished drag. Keyboard focus reached the tabs and reopening restored Endless All-time.
- The two-letter name was refused. A fictional accepted name survived a reload. The build makes no live ranking request. Uploads belong to P087.
