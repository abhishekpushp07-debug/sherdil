# P086 Server: cloud save: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P086.01 [SOL] [T1] Detect when a save really changed
- [ ] P086.02 [SOL] [T1] Wait five seconds before pushing
- [ ] P086.03 [SOL] [T1] Skip pushing an unchanged save
- [ ] P086.04 [SOL] [T1] Add save_put to the net layer
- [ ] P086.05 [SOL] [T1] Push with the version the phone knows
- [ ] P086.06 [SOL] [T1] Keep a failed push pending
- [ ] P086.07 [ASTRA] [T1] Start a push after each local save
- [ ] P086.08 [SOL] [T1] Store the new version without pushing again
- [ ] P086.09 [SOL] [T1] Allow only one push in flight
- [ ] P086.10 [SOL] [T1] Merge stars as the larger value
- [ ] P086.11 [SOL] [T1] Merge coins and totals
- [ ] P086.12 [ASTRA] [T1] Merge best records correctly
- [ ] P086.13 [SOL] [T1] Merge owned items as a union
- [ ] P086.14 [SOL] [T1] Merge medals without rewriting dates
- [ ] P086.15 [SOL] [T1] Keep the phone's settings in a merge
- [ ] P086.16 [SOL] [T1] Merge the remaining save fields
- [ ] P086.17 [ASTRA] [T1] Check the server copy before merging
- [ ] P086.18 [SOL] [T1] Add the cloud save fetch call
- [ ] P086.19 [ASTRA] [T1] Merge and retry after a stale push
- [ ] P086.20 [SOL] [T1] Pull the server save at launch
- [ ] P086.21 [SOL] [T1] Run the pull without delaying start
- [ ] P086.22 [SOL] [T1] Assert the save stays under 60 kB
- [ ] P086.23 [SOL] [T1] Refuse to send an oversized save
- [ ] P086.24 [SOL] [T1] Stop a conflict after two rounds
- [ ] P086.25 [SOL] [T2] Phase gate: cloud save works and cannot spin

### P086.01  Detect when a save really changed   [SOL] [T1]
Goal:   Two saves that differ only in cloudVersion or updatedAt give the same fingerprint, and any progress change gives a different one.
Read:   src/app/save.ts, docs/SAVE_FORMAT.md
Change: src/app/cloud.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: fingerprint ignores bookkeeping fields" with fixed inputs and watch it fail. 2. Add fingerprint(save) returning a stable string with keys sorted at every level. 3. Leave cloudVersion and updatedAt out of that string. 4. Cover one changed star and one changed setting in the same test.
Check:  npm run test:one -- "cloud: fingerprint ignores bookkeeping fields"
Expect: 1 pass, 0 fail
If stuck: If updatedAt stays in, every write looks new and the phone pushes forever.

### P086.02  Wait five seconds before pushing   [SOL] [T1]
Goal:   A push becomes due only 5 seconds after the most recent local save, and a new save restarts the wait.
Read:   src/app/cloud.ts
Change: src/app/cloud.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: push waits 5 s after the last save" with fixed inputs and watch it fail. 2. Add a PushState type holding the last sent fingerprint and the due time. 3. Add noteSave(state, save, now) setting the due time to now plus 5000. 4. Add isDue(state, now); time is always passed in as a number.
Check:  npm run test:one -- "cloud: push waits 5 s after the last save"
Expect: 1 pass, 0 fail
If stuck: Do not use a real timer in the test; pass the clock in.

### P086.03  Skip pushing an unchanged save   [SOL] [T1]
Goal:   Saving again with the same content leaves nothing waiting to be pushed.
Read:   src/app/cloud.ts
Change: src/app/cloud.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: unchanged save is never pushed" with fixed inputs and watch it fail. 2. Make noteSave clear the due time when the fingerprint equals the last sent one. 3. Add noteSent(state, fingerprint) that records what the server now holds. 4. Test the case where a change is made and undone inside the five seconds.
Check:  npm run test:one -- "cloud: unchanged save is never pushed"
Expect: 1 pass, 0 fail
If stuck: Compare with the last sent fingerprint, not with the previous local save.

### P086.04  Add save_put to the net layer   [SOL] [T1]
Goal:   net.savePut sends a version and a save, and reports stored, stale or offline.
Read:   src/platform/net.ts, src/platform/net-supabase.ts, server/schema.sql
Change: src/platform/net.ts, src/platform/net-supabase.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: savePut maps a negative number to stale" with a fake rpc function. 2. Retype phase 10's savePut(version, data) to return stored with version, stale with server version, or offline. 3. In net-supabase.ts call save_put with p_version and p_data; a negative is stale, an error offline. 4. Keep the fake answering offline; pocket 21 chooses the real call in index.ts.
Check:  npm run test:one -- "cloud: savePut maps a negative"
Expect: 1 pass, 0 fail
If stuck: A stale reply is minus the server version, so flip the sign once and only once.

### P086.05  Push with the version the phone knows   [SOL] [T1]
Goal:   A due push calls savePut with cloudVersion and records the version the server returns.
Read:   src/app/cloud.ts, src/platform/net.ts
Change: src/app/cloud.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: push sends the known version" with fixed inputs and watch it fail. 2. Add push(net, save, state) sending save.cloudVersion with the whole save. 3. On stored, return the save with the new cloudVersion and call noteSent. 4. Use a fake net object in the test that records its arguments.
Check:  npm run test:one -- "cloud: push sends the known version"
Expect: 1 pass, 0 fail
If stuck: A first upload works with version 0 because the server ignores the number when no row exists.

### P086.06  Keep a failed push pending   [SOL] [T1]
Goal:   An offline or thrown push keeps the change waiting and changes nothing in the save.
Read:   src/app/cloud.ts
Change: src/app/cloud.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: a failed push stays pending" with fixed inputs and watch it fail. 2. Treat an offline result as not sent and leave the last sent fingerprint alone. 3. Set the next due time 30 seconds later so a dead network is not hammered. 4. Check the returned save is identical to the input.
Check:  npm run test:one -- "cloud: a failed push stays pending"
Expect: 1 pass, 0 fail
If stuck: Catch a rejected promise too; a fake that throws must not escape push.

### P086.07  Start a push after each local save   [ASTRA] [T1]
Goal:   Every local save write reaches the cloud module, and main.ts pushes when due without awaiting.
Read:   src/app/cloud.ts, src/app/save.ts, src/web/main.ts
Change: src/app/save.ts, src/web/main.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: each write reaches the listener", also reading main.ts for noteSave, isDue and unawaited push. 2. Let the write function in save.ts accept one listener that receives the written save. 3. In main.ts call noteSave from the listener and check isDue once a second. 4. Start push without await, only with a player id and save.serverOff false.
Check:  npm run test:one -- "cloud: each write reaches"
Expect: 1 pass, 0 fail
If stuck: Importing the net layer into save.ts would tie storage to the network; pass a listener instead.

### P086.08  Store the new version without pushing again   [SOL] [T1]
Goal:   Writing the confirmed cloudVersion to the phone does not schedule another upload.
Read:   src/app/cloud.ts, src/app/save.ts
Change: src/app/cloud.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: stored version does not restart a push" with fixed inputs and watch it fail. 2. Apply the new cloudVersion on top of the newest local save, not the copy that was sent. 3. Keep progress made while the request was travelling and leave it due for the next push. 4. Cover both the quiet case and the changed-while-sending case.
Check:  npm run test:one -- "cloud: stored version does not restart a push"
Expect: 1 pass, 0 fail
If stuck: Writing back the sent copy would erase coins earned during the request.

### P086.09  Allow only one push in flight   [SOL] [T1]
Goal:   A second due time that arrives while a push is running does not start another request.
Read:   src/app/cloud.ts
Change: src/app/cloud.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: one push at a time" with fixed inputs and watch it fail. 2. Add a busy flag to PushState that push sets before the call. 3. Make isDue return false while busy. 4. Clear the flag after success, stale, offline and thrown errors alike.
Check:  npm run test:one -- "cloud: one push at a time"
Expect: 1 pass, 0 fail
If stuck: If any path forgets to clear the flag, cloud save stops until the app restarts.

### P086.10  Merge stars as the larger value   [SOL] [T1]
Goal:   A pure merge function keeps the higher star count for every mission from either save.
Read:   docs/DATABASE.md, docs/SAVE_FORMAT.md
Change: src/app/merge.ts, test/app/merge.test.ts
Do:     1. Write the test "merge: stars take the larger" with fixed inputs and watch it fail. 2. Create mergeSaves(phone, server) that returns a new Save and changes neither input. 3. For stars take the union of mission ids and the larger value for each. 4. Include a mission present on only one side.
Check:  npm run test:one -- "merge: stars take the larger"
Expect: 1 pass, 0 fail
If stuck: Mission ids come back from JSON as strings, so read keys the same way on both sides.

### P086.11  Merge coins and totals   [SOL] [T1]
Goal:   Coins and every number in totals keep the larger value, and the star mission lists are joined.
Read:   src/app/merge.ts
Change: src/app/merge.ts, test/app/merge.test.ts
Do:     1. Write the test "merge: coins and totals take the larger" with fixed inputs and watch it fail. 2. Take the larger coins and totals numbers, and join totals.quickMissions and totals.healthyMissions without repeats. 3. Merge totals.byKind kind by kind over the union of keys. 4. Check that two calls with swapped inputs give the same coins and totals.
Check:  npm run test:one -- "merge: coins and totals take the larger"
Expect: 1 pass, 0 fail
If stuck: Adding the two sides together would double coins on every sync.

### P086.12  Merge best records correctly   [ASTRA] [T1]
Goal:   Each mission keeps the better time and kill count from either side, and Endless keeps the longer run.
Read:   src/app/progress.ts, docs/DATABASE.md, src/app/merge.ts
Change: src/app/merge.ts, test/app/merge.test.ts, docs/DATABASE.md
Do:     1. Write the test "merge: best records keep the better run", also requiring the words "goal missions" in DATABASE.md. 2. Keep the larger endlessBest and, per mission, the larger kills. 3. Read how progress.ts picks best seconds; use the same direction, smaller for goal missions. 4. Treat zero or missing as no record. 5. Correct the merge sentence in DATABASE.md so it says smaller time on goal missions.
Check:  npm run test:one -- "merge: best records keep the better run"
Expect: 1 pass, 0 fail
If stuck: Taking the larger seconds on a timed goal mission would keep the slower run.

### P086.13  Merge owned items as a union   [SOL] [T1]
Goal:   Every uniform, gun colour and helmet bought on either phone stays owned.
Read:   src/app/merge.ts, docs/SAVE_FORMAT.md
Change: src/app/merge.ts, test/app/merge.test.ts
Do:     1. Write the test "merge: owned items are joined" with fixed inputs and watch it fail. 2. Join owned.uniforms, owned.guns and owned.helmets without repeats. 3. Keep the order stable so the fingerprint does not change on a second merge. 4. Keep wearing from the phone.
Check:  npm run test:one -- "merge: owned items are joined"
Expect: 1 pass, 0 fail
If stuck: Merging the same pair twice must give the same lists, or the phone will push in a loop.

### P086.14  Merge medals without rewriting dates   [SOL] [T1]
Goal:   All medals from both sides survive and a medal held on both keeps its first date.
Read:   src/app/merge.ts
Change: src/app/merge.ts, test/app/merge.test.ts
Do:     1. Write the test "merge: medals keep the earliest date" with fixed inputs and watch it fail. 2. Join the medal maps from both saves. 3. When an id is on both sides keep the earlier ISO date string. 4. Cover one medal on each side and one shared medal with two dates.
Check:  npm run test:one -- "merge: medals keep the earliest date"
Expect: 1 pass, 0 fail
If stuck: ISO dates compare correctly as plain strings; no Date object is needed.

### P086.15  Keep the phone's settings in a merge   [SOL] [T1]
Goal:   Every setting, including shake and comfort, is the phone's after a merge.
Read:   src/app/merge.ts, src/app/save.ts, docs/SAVE_FORMAT.md
Change: src/app/merge.ts, test/app/merge.test.ts
Do:     1. Write the test "merge: settings come from the phone" with fixed inputs and watch it fail. 2. Copy lang, blood, sound, music, vibrate, shake, comfort and adsPersonal from the phone save. 3. Copy birthYear from the phone, falling back to the server only when the phone has none. 4. Make the two inputs differ in every setting inside the test.
Check:  npm run test:one -- "merge: settings come from the phone"
Expect: 1 pass, 0 fail
If stuck: A false value is a real choice; do not replace it with the server value using ||.

### P086.16  Merge the remaining save fields   [SOL] [T1]
Goal:   Daily, marks, seen, ids, name, serverOff, version and times each merge by a written rule.
Read:   src/app/merge.ts, src/app/save.ts, docs/DATABASE.md
Change: src/app/merge.ts, test/app/merge.test.ts, docs/DATABASE.md
Do:     1. Write the test "merge: every field has a rule": different sides, same keys as newSave, and DATABASE.md mentions marks. 2. Daily: take the later lastDay record, the larger claims, and keep the phone's unsentDay. 3. Marks: per mission, quick and healthy are true if either side has them. 4. Join seen; keep phone playerId, name, serverOff; take server cloudVersion and newer updatedAt. 5. Write these rules and the marks, totals-list and settings rules into DATABASE.md's merge section.
Check:  npm run test:one -- "merge: every field has a rule"
Expect: 1 pass, 0 fail
If stuck: Spreading the phone save and forgetting a field passes by accident, so assert each value.

### P086.17  Check the server copy before merging   [ASTRA] [T1]
Goal:   A server copy is repaired by validate before merging, and a copy from a newer app version is never merged or overwritten.
Read:   src/app/cloud.ts, src/app/save.ts
Change: src/app/cloud.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: a newer server save is left alone" with fixed inputs and watch it fail. 2. Add readServerSave(raw) returning a tagged result: usable, newer or broken. 3. Use validate from save.ts for usable copies and check v first. 4. Make newer and broken stop all pushing for this session.
Check:  npm run test:one -- "cloud: a newer server save is left alone"
Expect: 1 pass, 0 fail
If stuck: Pushing over a newer save from an updated phone would destroy that progress.

### P086.18  Add the cloud save fetch call   [SOL] [T1]
Goal:   net.loadSave returns found with version and data, none, or offline.
Read:   src/platform/net.ts, src/platform/net-supabase.ts, server/schema.sql
Change: src/platform/net.ts, src/platform/net-supabase.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: loadSave tells no row from an error" with a fake select function. 2. Retype phase 10's loadSave call to return found with version and raw data, none, or offline. 3. In net-supabase.ts select version and data from saves; row rules limit this to the own row. 4. Turn any thrown or returned error into offline and keep the fake answering offline.
Check:  npm run test:one -- "cloud: loadSave tells no row"
Expect: 1 pass, 0 fail
If stuck: No row is a normal answer, so do not treat an empty result as an error.

### P086.19  Merge and retry after a stale push   [ASTRA] [T1]
Goal:   When the server refuses a version, the phone fetches, merges, saves locally and pushes the merged save once more.
Read:   src/app/cloud.ts, src/app/merge.ts, src/platform/net.ts
Change: src/app/cloud.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: a stale version is merged and retried" with fixed inputs and watch it fail. 2. On stale call loadSave and pass the data through readServerSave. 3. Merge with mergeSaves and set cloudVersion to the fetched version. 4. Push the merged save once and return it for local writing. 5. The fake net answers stale first and stored second.
Check:  npm run test:one -- "cloud: a stale version is merged and retried"
Expect: 1 pass, 0 fail
If stuck: Retry with the version from the fetch, not the number inside the stored JSON.

### P086.20  Pull the server save at launch   [SOL] [T1]
Goal:   At launch a server version above cloudVersion is merged into the phone save, otherwise nothing changes.
Read:   src/app/cloud.ts, src/app/merge.ts
Change: src/app/cloud.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: pull happens when the server is higher" with fixed inputs and watch it fail. 2. Add pull(net, save) that calls loadSave once. 3. Merge only when the server version is greater than save.cloudVersion. 4. Return the same save object for equal, lower, none and offline.
Check:  npm run test:one -- "cloud: pull happens when the server is higher"
Expect: 1 pass, 0 fail
If stuck: A fresh phone has cloudVersion 0, so any server row must be pulled.

### P086.21  Run the pull without delaying start   [SOL] [T1]
Goal:   main.ts pulls after sign-in without waiting, merges at apply time, and index.ts uses the real calls.
Read:   src/app/cloud.ts, src/web/main.ts, src/platform/index.ts
Change: src/web/main.ts, src/platform/index.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: launch pull is not awaited", reading main.ts and index.ts for pull, mergeSaves, savePut, loadSave. 2. In index.ts choose the real savePut and loadSave when auth is configured. 3. Call pull after sign-in without awaiting it before the first frame. 4. If a mission is running, keep the pulled save and apply it when it ends. 5. Merge it with the current local save at apply time, then write.
Check:  npm run test:one -- "cloud: launch pull is not"
Expect: 1 pass, 0 fail
If stuck: Replacing the save during a mission would lose that mission's coins when it ends.

### P086.22  Assert the save stays under 60 kB   [SOL] [T1]
Goal:   A save with every mission, medal, item and seen line filled is measured below 60000 bytes.
Read:   src/app/save.ts, docs/SAVE_FORMAT.md
Change: src/app/cloud.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: the largest save is under 60 kB" with fixed inputs and watch it fail. 2. Add saveBytes(save) counting the UTF-8 bytes of the JSON. 3. Build the fullest save from the mission, medal and shop tables, with large numbers everywhere. 4. Assert the count is under 60000.
Check:  npm run test:one -- "cloud: the largest save is under 60 kB"
Expect: 1 pass, 0 fail
If stuck: String length counts characters, not bytes, so use TextEncoder.

### P086.23  Refuse to send an oversized save   [SOL] [T1]
Goal:   A save over 60000 bytes is never uploaded and the game carries on with the phone copy.
Read:   src/app/cloud.ts
Change: src/app/cloud.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: an oversized save is not sent" with fixed inputs and watch it fail. 2. Check saveBytes inside push before any network call. 3. Return a tagged tooLarge result and clear the due time. 4. Assert the fake net received no call.
Check:  npm run test:one -- "cloud: an oversized save is not sent"
Expect: 1 pass, 0 fail
If stuck: Leaving it due would make the phone try the same upload every second.

### P086.24  Stop a conflict after two rounds   [SOL] [T1]
Goal:   A server that always answers stale receives at most two uploads, then the phone waits for the next local change.
Read:   src/app/cloud.ts
Change: src/app/cloud.ts, test/app/cloud.test.ts
Do:     1. Write the test "cloud: conflict stops after 2 rounds" with fixed inputs and watch it fail. 2. Make the fake net return stale every time and count its savePut calls. 3. Return a gaveUp result after the second refusal and do not reschedule. 4. Still keep the merged save locally.
Check:  npm run test:one -- "cloud: conflict stops after 2 rounds"
Expect: 1 pass, 0 fail
If stuck: A retry written as recursion without a counter is the usual way this spins.

### P086.25  Phase gate: cloud save works and cannot spin   [SOL] [T2]
Goal:   Every success line of phase 86 points at code or a test, and the phase is marked Converged.
Read:   specs/P086/spec.md, specs/P086/tasks.md
Change: specs/P086/tasks.md
Do:     1. Walk the success list in this phase's spec.md and point at the code or test for each line. 2. Append any missing work as new lines at the end of this phase's tasks.md. 3. Write Converged and today's date at the top of tasks.md when nothing is missing. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not tick a success line from memory; open the named test or function and see it.
