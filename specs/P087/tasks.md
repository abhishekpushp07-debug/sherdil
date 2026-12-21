# P087 Server: record boards: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P087.01 [SOL] [T1] Choose the board from the mission
- [ ] P087.02 [SOL] [T1] Turn a finished run into scores
- [ ] P087.03 [SOL] [T1] Add the stars board score
- [ ] P087.04 [ASTRA] [T1] Share the score bounds with the phone
- [ ] P087.05 [SOL] [T1] Check a score before sending
- [ ] P087.06 [SOL] [T1] Add submit_score to the net interface
- [ ] P087.07 [SOL] [T1] Add pending scores to the save
- [ ] P087.08 [SOL] [T1] Queue one best score per board
- [ ] P087.09 [SOL] [T1] Limit the offline queue to twenty
- [ ] P087.10 [SOL] [T1] Drop weekly scores from past weeks
- [ ] P087.11 [SOL] [T1] Send the queue and handle refusals
- [ ] P087.12 [SOL] [T1] Survive a thrown network error
- [ ] P087.13 [SOL] [T1] Submit mission scores on a win
- [ ] P087.14 [SOL] [T1] Submit Endless and stars scores
- [ ] P087.15 [SOL] [T1] Send waiting scores when back online
- [ ] P087.16 [SOL] [T1] Keep the queue when saves merge
- [ ] P087.17 [ASTRA] [T1] Make board reads and name save real
- [ ] P087.18 [ASTRA] [T2] Add an own-rank server function
- [ ] P087.19 [SOL] [T1] Show the server's own rank
- [ ] P087.20 [SOL] [T1] Treat a board as fresh for five minutes
- [ ] P087.21 [SOL] [T1] Cache the own rank with the rows
- [ ] P087.22 [SOL] [T5] Connect own rank and check the board screen
- [ ] P087.23 [ASTRA] [T2] Write the query plan check
- [ ] P087.24 [YOU] [T5] Run the index check on the real project
- [ ] P087.25 [SOL] [T2] Phase gate: record boards

### P087.01  Choose the board from the mission   [SOL] [T1]
Goal:   Fixed-clock missions map to the kills board, other missions to the time board, and mission 21 to both endless boards.
Read:   src/core/data/missions.ts, server/schema.sql, design/boards.json
Change: src/app/boards.ts, test/app/boards.test.ts
Do:     1. Write the test "boards: board choice follows the mission" with fixed inputs and watch it fail. 2. Add boardsFor(mission) returning the board names the server accepts; create boards.ts if it is missing. 3. Check mission id 21 first, then survive or hold for kills, else time. 4. Assert every mission in MISSIONS against the rule.
Check:  npm run test:one -- "boards: board choice follows the mission"
Expect: 1 pass, 0 fail
If stuck: Endless has a survive goal, so checking the goal kind first gives it a kills board.

### P087.02  Turn a finished run into scores   [SOL] [T1]
Goal:   A win gives one score with the right value, a mission loss gives none, and an Endless end gives two.
Read:   src/app/boards.ts, src/core/types.ts
Change: src/app/boards.ts, test/app/boards.test.ts
Do:     1. Write the test "boards: a loss sends no mission score", also checking one score for a win and two for Endless. 2. Add scoresFromRun(result) returning board, mission and value entries. 3. Use seconds with one decimal for time and kills for the kills board. 4. Send Endless time to endless and endless_week even though the run is lost.
Check:  npm run test:one -- "boards: a loss sends no mission score"
Expect: 1 pass, 0 fail
If stuck: Endless can never be won, so do not require won for mission 21.

### P087.03  Add the stars board score   [SOL] [T1]
Goal:   When total stars rise, one stars score with mission 0 is produced.
Read:   src/app/boards.ts, docs/SAVE_FORMAT.md
Change: src/app/boards.ts, test/app/boards.test.ts
Do:     1. Write the test "boards: stars board sends the total" with fixed inputs and watch it fail. 2. Add starScore(before, after) summing stars over missions in each save. 3. Return a stars entry for mission 0 only when the total increased. 4. Return nothing for replays that add no star.
Check:  npm run test:one -- "boards: stars board sends the total"
Expect: 1 pass, 0 fail
If stuck: The server allows at most 60, so count only missions 1 to 20.

### P087.04  Share the score bounds with the phone   [ASTRA] [T1]
Goal:   One pure function in the app gives each mission its shortest time and most kills, and the server fill tool imports it.
Read:   src/core/data/missions.ts, tools/bounds.ts, server/test.ts
Change: src/app/boards.ts, test/app/boards.test.ts, tools/bounds.ts
Do:     1. Write the test "boards: bounds match the game data" with fixed inputs and watch it fail. 2. Move boundsFor from tools/bounds.ts into src/app/boards.ts without changing its arithmetic. 3. Import it back into tools/bounds.ts, including the mission 21 row. 4. Assert mission 1, mission 3 and mission 21 values in the test.
Check:  npm run test:one -- "boards: bounds match the game data"
Expect: 1 pass, 0 fail
If stuck: Copy the formula exactly; a different rounding makes the phone and server disagree.

### P087.05  Check a score before sending   [SOL] [T1]
Goal:   A score the server would refuse is dropped on the phone and never sent.
Read:   src/app/boards.ts, server/schema.sql
Change: src/app/boards.ts, test/app/boards.test.ts
Do:     1. Write the test "boards: pre-check refuses impossible values" with fixed inputs and watch it fail. 2. Add possible(score) with the same limits as submit_score. 3. Cover time too short, kills too high, endless over 7200 and stars over 60. 4. Also assert one valid value for each board.
Check:  npm run test:one -- "boards: pre-check refuses impossible values"
Expect: 1 pass, 0 fail
If stuck: Time is refused on fixed-clock missions and kills on the others; test both.

### P087.06  Add submit_score to the net interface   [SOL] [T1]
Goal:   net.submitScore sends one score and reports accepted, refused or offline.
Read:   src/platform/net.ts, src/platform/net-supabase.ts, server/schema.sql
Change: src/platform/net.ts, src/platform/net-supabase.ts, test/app/boards.test.ts
Do:     1. Write the test "boards: submitScore maps false to refused" with a fake rpc function. 2. Retype phase 10's submitScore(score) to return accepted, refused or offline; the fake answers offline. 3. In net-supabase.ts call submit_score with p_board, p_mission and p_value. 4. Map false to refused and errors to offline; pocket 17 chooses it in index.ts.
Check:  npm run test:one -- "boards: submitScore maps false"
Expect: 1 pass, 0 fail
If stuck: A true answer also means accepted but not your best, which needs no special handling.

### P087.07  Add pending scores to the save   [SOL] [T1]
Goal:   The save holds a pending list, empty for old saves and repaired when damaged, and merges keep the phone's.
Read:   src/app/save.ts, src/app/merge.ts
Change: src/app/save.ts, src/app/merge.ts, test/app/boards.test.ts
Do:     1. Write the test "boards: save repairs a bad pending list", also checking an old save and a merge. 2. Add pending to the Save type and newSave as an empty list, keeping the save version. 3. Make validate keep only well-formed entries with board, mission, value and week. 4. In mergeSaves set pending to the phone's list; pocket 16 documents it.
Check:  npm run test:one -- "boards: save repairs a bad pending list"
Expect: 1 pass, 0 fail
If stuck: validate fills old saves, so no migration step; without the merge line the merged save fails to type-check.

### P087.08  Queue one best score per board   [SOL] [T1]
Goal:   Queueing a second score for the same board, mission and week keeps only the better one.
Read:   src/app/boards.ts, src/app/records.ts
Change: src/app/boards.ts, test/app/boards.test.ts
Do:     1. Write the test "boards: queue keeps the best entry" with fixed inputs and watch it fail. 2. Add enqueue(list, score) returning a new list. 3. Treat lower as better for time and higher for every other board. 4. Take week from boardQuery in records.ts: this Monday for weekly, else 1970-01-05.
Check:  npm run test:one -- "boards: queue keeps the best entry"
Expect: 1 pass, 0 fail
If stuck: Compare week as well, or a new week would overwrite last week.

### P087.09  Limit the offline queue to twenty   [SOL] [T1]
Goal:   The queue never holds more than 20 entries and drops the oldest first.
Read:   src/app/boards.ts
Change: src/app/boards.ts, test/app/boards.test.ts
Do:     1. Write the test "boards: queue holds at most 20" with fixed inputs and watch it fail. 2. Cut the list to the newest 20 inside enqueue. 3. Move a replaced entry to the end so it counts as new. 4. Assert length and which entry disappeared after 21 adds.
Check:  npm run test:one -- "boards: queue holds at most 20"
Expect: 1 pass, 0 fail
If stuck: Slicing from the start keeps the oldest; take the last 20.

### P087.10  Drop weekly scores from past weeks   [SOL] [T1]
Goal:   A weekly score queued before this Monday in Indian time is removed instead of sent.
Read:   src/app/boards.ts, src/app/records.ts
Change: src/app/boards.ts, test/app/boards.test.ts, src/app/records.ts
Do:     1. Write the test "boards: an old weekly score is dropped" with fixed inputs and watch it fail. 2. Reuse the Indian Monday arithmetic from boardQuery in records.ts, exporting it as weekOf if needed. 3. Add dropStale(list, now) removing only old endless_week entries. 4. Test Sunday 23:59 and Monday 00:01 in Indian time.
Check:  npm run test:one -- "boards: an old weekly score is dropped"
Expect: 1 pass, 0 fail
If stuck: The server stamps the week when it receives, so an old score would enter the new week.

### P087.11  Send the queue and handle refusals   [SOL] [T1]
Goal:   Accepted and refused scores leave the queue, and the first offline answer stops the run and keeps the rest.
Read:   src/app/boards.ts, src/platform/net.ts
Change: src/app/boards.ts, test/app/boards.test.ts
Do:     1. Write the test "boards: flush removes refused scores", also checking accepted leave and offline keeps the rest. 2. Add flush(net, list, now) sending entries one at a time. 3. Remove accepted and refused entries; stop at offline. 4. Drop stale and impossible entries before sending, using a fake net in the test.
Check:  npm run test:one -- "boards: flush removes refused scores"
Expect: 1 pass, 0 fail
If stuck: Keeping a refused score would block the queue for ever.

### P087.12  Survive a thrown network error   [SOL] [T1]
Goal:   An exception from the net call leaves every unsent score queued and nothing crashes.
Read:   src/app/boards.ts
Change: src/app/boards.ts, test/app/boards.test.ts
Do:     1. Write the test "boards: a thrown error keeps the queue" with fixed inputs and watch it fail. 2. Wrap each send so a rejected promise counts as offline. 3. Allow only one flush at a time with a busy flag passed in state. 4. Assert the second call during a flush sends nothing.
Check:  npm run test:one -- "boards: a thrown error keeps the queue"
Expect: 1 pass, 0 fail
If stuck: Two flushes at once send the same entry twice and can restore removed ones.

### P087.13  Submit mission scores on a win   [SOL] [T1]
Goal:   A mission win queues its score, writes the save and then sends without being awaited.
Read:   src/app/boards.ts, src/web/main.ts, test/app/boards.test.ts
Change: src/app/boards.ts, src/web/main.ts, test/app/boards.test.ts
Do:     1. Write the test "boards: a win is queued and sent unawaited", also reading main.ts for queueRun and unawaited flush. 2. Add queueRun(save, result, now) in boards.ts using scoresFromRun and enqueue. 3. In main.ts call it after applyResult, write the save, then call flush without await. 4. Put the flushed list onto the newest save before writing again.
Check:  npm run test:one -- "boards: a win is queued"
Expect: 1 pass, 0 fail
If stuck: Writing the old save after flush would undo anything the player did meanwhile.

### P087.14  Submit Endless and stars scores   [SOL] [T1]
Goal:   A finished Endless run queues both endless scores, and a raised star total queues one stars score.
Read:   src/app/boards.ts, src/app/endless.ts, test/app/boards.test.ts
Change: src/app/boards.ts, src/app/endless.ts, test/app/boards.test.ts
Do:     1. Write the test "boards: endless and stars scores are queued" through queueRun and finishEndless. 2. In queueRun add starScore from the save before and after the result. 3. In finishEndless call queueRun before its single write, with the time defaulting to Date.now(). 4. Check finishEndless runs only after any revive offer is over.
Check:  npm run test:one -- "boards: endless and stars"
Expect: 1 pass, 0 fail
If stuck: finishEndless already writes exactly once, so add no second write.

### P087.15  Send waiting scores when back online   [SOL] [T1]
Goal:   main.ts sends waiting scores after sign-in at launch and again when the network returns.
Read:   src/app/boards.ts, src/platform/net.ts, src/web/main.ts
Change: src/web/main.ts, test/app/boards.test.ts
Do:     1. Write the test "boards: waiting scores send at launch and online", reading main.ts for both flush calls. 2. Call flush once after sign-in at launch and again on the browser online event. 3. Skip both while the save has no player id. 4. Write the save only when the list changed, and show the player nothing.
Check:  npm run test:one -- "boards: waiting scores send"
Expect: 1 pass, 0 fail
If stuck: Sending before sign-in fails and counts as offline, so wait for the player id.

### P087.16  Keep the queue when saves merge   [SOL] [T1]
Goal:   A merge never brings back the server's pending list, and both save documents say so.
Read:   src/app/merge.ts, docs/SAVE_FORMAT.md, docs/DATABASE.md
Change: test/app/merge.test.ts, docs/SAVE_FORMAT.md, docs/DATABASE.md
Do:     1. Write the test "merge: pending scores stay with the phone", with a different server entry that must be absent. 2. In the same test require the word pending in both documents. 3. Add pending, default empty, to the format in SAVE_FORMAT.md. 4. Add to DATABASE.md's merge section that pending is the phone's.
Check:  npm run test:one -- "merge: pending scores stay with the phone"
Expect: 1 pass, 0 fail
If stuck: Joining both lists would send another phone's old scores again.

### P087.17  Make board reads and name save real   [ASTRA] [T1]
Goal:   The board, setName and submitScore calls reach the server, and board values arrive as numbers.
Read:   src/platform/net.ts, src/platform/net-supabase.ts, server/schema.sql
Change: src/platform/net-supabase.ts, src/platform/index.ts, test/app/records.test.ts
Do:     1. Write the test "records adapter: numbers arrive as numbers", also checking setName, errors and index.ts choosing all three. 2. Implement board(query) by calling the board function with p_limit 50 and converting place and value. 3. Implement setName(name) as an update of the own players row. 4. Turn errors into fail and choose board, setName and submitScore in index.ts.
Check:  npm run test:one -- "records adapter: numbers"
Expect: 1 pass, 0 fail
If stuck: Numeric columns can arrive as strings, so convert them once here and nowhere else.

### P087.18  Add an own-rank server function   [ASTRA] [T2]
Goal:   A signed-in player can ask for the place and value of the own row on any board.
Read:   server/schema.sql, server/test.ts
Change: server/schema.sql, server/test.ts
Do:     1. Add a server test: two players, then each asks for the own place. 2. Add my_rank(p_board, p_mission, p_week) as security definer with an empty search_path. 3. Count better values plus one for auth.uid; return no row when there is none. 4. Revoke it from public and anon, then grant it to authenticated only. 5. Return place as an integer and value as numeric, matching the shape board() already returns.
Check:  npm run test:server
Expect: all server tests pass
If stuck: For the time board better means smaller; for the others it means larger.

### P087.19  Show the server's own rank   [SOL] [T1]
Goal:   The own row shows the server's place and value, even when the player is below the top 50.
Read:   src/app/records.ts, src/platform/net.ts
Change: src/app/records.ts, src/platform/net.ts, test/app/records.test.ts
Do:     1. Write the test "records mine: the server rank beats the list match" in test/app/records.test.ts and watch it fail. 2. Add myRank(query) to net.ts returning a row, none or fail; the fake fails. 3. Make loadBoard return the server own row, falling back to ownRow when it fails. 4. Keep the dashes when the player has no score.
Check:  npm run test:one -- "records mine"
Expect: 1 pass, 0 fail
If stuck: Matching by name picks the wrong player when two share a name, so prefer the server answer.

### P087.20  Treat a board as fresh for five minutes   [SOL] [T1]
Goal:   A board read less than 5 minutes ago is shown from the cache without a network call.
Read:   src/app/records.ts, test/app/records.test.ts
Change: src/app/records.ts, test/app/records.test.ts
Do:     1. Write the test "records fresh: a cache under 5 minutes skips the net" and watch it fail. 2. Use the existing readCache and its stored time inside loadBoard. 3. Return source fresh without calling net when the age is under 300000 milliseconds. 4. Assert no net call at 4:59 and one call at 5:00.
Check:  npm run test:one -- "records fresh: a cache under"
Expect: 1 pass, 0 fail
If stuck: A stored time in the future must count as old, or a wrong clock freezes the board.

### P087.21  Cache the own rank with the rows   [SOL] [T1]
Goal:   A cached board brings back the own rank too, online or offline.
Read:   src/app/records.ts, test/app/records.test.ts
Change: src/app/records.ts, test/app/records.test.ts
Do:     1. Write the test "records kept: own rank comes back from the cache" and watch it fail. 2. Store the own row in the same cache entry as the rows. 3. Return it for fresh cache hits and for the offline fallback. 4. Read old entries without an own row as no own rank.
Check:  npm run test:one -- "records kept: own rank"
Expect: 1 pass, 0 fail
If stuck: A new win makes the cached rank old, so drop that entry when a score is accepted.

### P087.22  Connect own rank and check the board screen   [SOL] [T5]
Goal:   index.ts chooses the real myRank, and the offline records screen shows its note without hanging.
Read:   src/platform/index.ts, src/platform/net-supabase.ts, src/platform/net.ts
Change: src/platform/net-supabase.ts, src/platform/index.ts
Do:     1. Implement myRank in net-supabase.ts with my_rank, and choose it in index.ts beside board and setName. 2. Run npm run build and open out/sher-choti.html with the network off. 3. Open records, switch all four tabs and look for the offline note. 4. Report anything that stayed on loading for more than ten seconds.
Check:  LOOK: offline, open records: every tab shows the note within ten seconds; index.ts lists myRank beside board.
Expect: the offline note on each tab and myRank chosen
If stuck: A request with no time limit leaves the loading text up for ever on a bad network.

### P087.23  Write the query plan check   [ASTRA] [T2]
Goal:   A SQL file explains the three board reads, and a local script proves it runs on the real schema.
Read:   server/schema.sql, server/local-stub.sql, server/test.ts
Change: server/explain.sql, tools/explain-local.ts
Do:     1. Write explain.sql with set enable_seqscan off and explain for time, kills and weekly reads. 2. Write tools/explain-local.ts loading stub, schema and explain.sql into PGlite. 3. Print each plan and exit 1 if scores_board_idx is missing from any. 4. Add one comment above each query naming the screen tab that runs it.
Check:  node tools/explain-local.ts
Expect: three plans, each naming scores_board_idx
If stuck: On a tiny table Postgres reads everything unless sequential scans are switched off.

### P087.24  Run the index check on the real project   [YOU] [T5]
Goal:   The owner has added my_rank to the real project and the real plans show the board index.
Read:   server/explain.sql, server/schema.sql
Change: docs/SERVER_SETUP.md
Do:     1. Tell him: "1. Supabase project kholiye, left side mein \"SQL Editor\" dabaiye, \"New query\" chuniye." 2. Give him the my_rank block to paste and say: "Isko paste karke \"Run\" dabaiye; \"Success\" dikhna chahiye." 3. Then: "server/explain.sql paste karke \"Run\" dabaiye aur poora result mujhe bhej dijiye." 4. Add these two steps to SERVER_SETUP.md after he confirms.
Check:  YOU: the result shows the words scores_board_idx.
Expect: he sends a plan naming scores_board_idx
If stuck: Paste only the my_rank block, not the whole schema, because the tables already exist.

### P087.25  Phase gate: record boards   [SOL] [T2]
Goal:   Every success line of phase 87 points at code or a test, and the phase is marked Converged.
Read:   specs/P087/spec.md, specs/P087/tasks.md
Change: specs/P087/tasks.md
Do:     1. Walk the success list in this phase's spec.md and point at the code or test for each line. 2. Append any missing work as new lines at the end of this phase's tasks.md. 3. Write Converged and today's date at the top of tasks.md when nothing is missing. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not tick a success line from memory; open the named test or function and see it.
