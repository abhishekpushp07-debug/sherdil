# P085 Server: quiet sign-in: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P085.01 [SOL] [T0] Add the Supabase client library
- [ ] P085.02 [ASTRA] [T1] Define the small auth client and fake
- [ ] P085.03 [ASTRA] [T1] Build the Supabase client from config
- [ ] P085.04 [ASTRA] [T1] Keep the session in platform storage
- [ ] P085.05 [ASTRA] [T1] Implement anonymous sign-in
- [ ] P085.06 [ASTRA] [T1] Reuse an existing session first
- [ ] P085.07 [SOL] [T1] Sign in on the first online launch
- [ ] P085.08 [SOL] [T1] Store the player id in the save
- [ ] P085.09 [ASTRA] [T1] Create the players row
- [ ] P085.10 [SOL] [T1] Retry a failed row without new identity
- [ ] P085.11 [SOL] [T1] Compute the retry delays
- [ ] P085.12 [ASTRA] [T1] Retry with those delays
- [ ] P085.13 [SOL] [T1] Retry at once when network returns
- [ ] P085.14 [SOL] [T1] Stay fully offline without errors
- [ ] P085.15 [ASTRA] [T1] Never let sign-in block the game
- [ ] P085.16 [ASTRA] [T1] Choose the real client in the platform
- [ ] P085.17 [SOL] [T1] Start sign-in after the first screen
- [ ] P085.18 [ASTRA] [T1] Refresh the session in the background
- [ ] P085.19 [ASTRA] [T1] Recover when the session is lost
- [ ] P085.20 [SOL] [T1] Prove no personal data is sent
- [ ] P085.21 [ASTRA] [T2] Add delete_me to the schema
- [ ] P085.22 [SOL] [T5] Tell the owner how to add delete_me
- [ ] P085.23 [ASTRA] [T1] Run delete-my-data from the app
- [ ] P085.24 [SOL] [T5] Add the delete button to settings
- [ ] P085.25 [SOL] [T2] Phase gate: confirm phase 85 is complete

### P085.01  Add the Supabase client library   [SOL] [T0]
Goal:   The supabase-js package is installed at a fixed version and the project still type-checks.
Read:   package.json, src/platform/config.ts
Change: package.json
Do:     1. Add @supabase/supabase-js to dependencies with an exact version. 2. Install it so the lock file updates. 3. Add no other package. 4. Run the type check.
Check:  npm run typecheck
Expect: exit code 0
If stuck: This is the one new dependency the plan allows; do not add helpers beside it.

### P085.02  Define the small auth client and fake   [ASTRA] [T1]
Goal:   Sign-in code depends on a four-call client type, and tests use a controllable fake.
Read:   src/platform/net.ts
Change: src/platform/net.ts, test/app/fake-client.ts, test/app/signin.test.ts
Do:     1. Write the test "signin fake: records every call in order". 2. Add AuthClient with getSession, signInAnonymously, createPlayer and deleteMe, each returning ok or fail. 3. Add a fake that can succeed, fail or never answer. 4. Keep the types free of anything from supabase-js.
Check:  npm run test:one -- "signin fake: records"
Expect: 1 pass, 0 fail
If stuck: Use unions with a kind field, not thrown errors, for expected failures.

### P085.03  Build the Supabase client from config   [ASTRA] [T1]
Goal:   makeSupabase returns a client when the config is on and null when it is off.
Read:   src/platform/config.ts, src/platform/net.ts
Change: src/platform/net-supabase.ts, test/app/signin.test.ts
Do:     1. Write the test "signin client: off config gives null", also checking an on config gives a client. 2. Add makeSupabase(config, storage) returning a client or null. 3. Set persistSession and autoRefreshToken true, detectSessionInUrl false, storage key sher-choti-auth. 4. Create no client at import time.
Check:  npm run test:one -- "signin client: off config"
Expect: 1 pass, 0 fail
If stuck: Only src/platform may import supabase-js.

### P085.04  Keep the session in platform storage   [ASTRA] [T1]
Goal:   The sign-in session is stored through the same storage layer as the save.
Read:   src/platform/net-supabase.ts, src/platform/storage.ts
Change: src/platform/net-supabase.ts, test/app/signin.test.ts
Do:     1. Write the test "signin storage: a session survives a new adapter". 2. Add authStorage(storage) with getItem, setItem and removeItem. 3. Pass it to the client. 4. Use the in-memory storage in the test.
Check:  npm run test:one -- "signin storage: a session"
Expect: 1 pass, 0 fail
If stuck: On Android the browser storage can be cleared, so never use localStorage directly.

### P085.05  Implement anonymous sign-in   [ASTRA] [T1]
Goal:   The Supabase client reads a session, signs in anonymously and can delete the caller, returning fail on errors.
Read:   src/platform/net-supabase.ts, src/platform/net.ts, test/app/fake-client.ts
Change: src/platform/net-supabase.ts, test/app/signin.test.ts
Do:     1. Write the test "signin adapter: errors become fail results", covering all three calls. 2. Implement getSession, signInAnonymously, and deleteMe as rpc delete_me followed by signOut. 3. Catch thrown errors and returned errors alike. 4. Test with a hand-made object shaped like the calls used.
Check:  npm run test:one -- "signin adapter: errors"
Expect: 1 pass, 0 fail
If stuck: Call auth.signInAnonymously with no options, so no user data is sent.

### P085.06  Reuse an existing session first   [ASTRA] [T1]
Goal:   ensureSession never creates a second identity while a session exists.
Read:   src/platform/net.ts, test/app/fake-client.ts
Change: src/app/signin.ts, test/app/signin.test.ts
Do:     1. Write the test "signin reuse: an existing session skips sign-in". 2. Add ensureSession(client) returning the player id or fail. 3. Call getSession first. 4. Return its id when present.
Check:  npm run test:one -- "signin reuse: an"
Expect: 1 pass, 0 fail
If stuck: A failed session read is not the same as no session; return fail then.

### P085.07  Sign in on the first online launch   [SOL] [T1]
Goal:   With no session and a network, one anonymous sign-in happens.
Read:   src/app/signin.ts, test/app/fake-client.ts
Change: src/app/signin.ts, test/app/signin.test.ts
Do:     1. Write the test "signin first: two calls at once sign in once". 2. Sign in only when getSession says there is none. 3. Share one in-flight promise between callers. 4. Clear it after it settles.
Check:  npm run test:one -- "signin first: two"
Expect: 1 pass, 0 fail
If stuck: Two launches of the flow at once would otherwise create two players.

### P085.08  Store the player id in the save   [SOL] [T1]
Goal:   applyPlayerId puts a new id in the save once, and the save gains serverOff, false by default.
Read:   src/app/save.ts, docs/SAVE_FORMAT.md, test/app/signin.test.ts
Change: src/app/save.ts, docs/SAVE_FORMAT.md, test/app/signin.test.ts
Do:     1. Write the test "signin save: the id is written once", also loading an old save and reading the doc row. 2. Add applyPlayerId(save, id) in save.ts; return the same save when the id already matches. 3. Add serverOff, false in newSave; validate gives false unless the value is true. 4. Add serverOff to docs/SAVE_FORMAT.md, keeping the save version unchanged.
Check:  npm run test:one -- "signin save: the id"
Expect: 1 pass, 0 fail
If stuck: validate fills old saves, so no migration step is needed; the merge rule comes in phase 86.

### P085.09  Create the players row   [ASTRA] [T1]
Goal:   After sign-in the app calls createPlayer once with id, name and language.
Read:   src/platform/net-supabase.ts, src/platform/net.ts, server/schema.sql
Change: src/platform/net-supabase.ts, src/app/signin.ts, test/app/signin.test.ts
Do:     1. Write the test "signin row: created after sign-in with name and language". 2. Implement createPlayer as an upsert that ignores duplicates. 3. Send only id, name and lang. 4. Store the id with applyPlayerId and the existing save write on the latest save, then call createPlayer.
Check:  npm run test:one -- "signin row: created"
Expect: 1 pass, 0 fail
If stuck: Send birth year nowhere here; the column is optional.

### P085.10  Retry a failed row without new identity   [SOL] [T1]
Goal:   If the row fails, the next attempt keeps the same id and tries the row again.
Read:   src/app/signin.ts, test/app/fake-client.ts
Change: src/app/signin.ts, test/app/signin.test.ts
Do:     1. Write the test "signin again: a failed row does not sign in twice". 2. Return a signin status of done or retry. 3. Treat a failed createPlayer as retry. 4. Let the next attempt reuse the session.
Check:  npm run test:one -- "signin again: a"
Expect: 1 pass, 0 fail
If stuck: An existing row must count as success, or retries never end.

### P085.11  Compute the retry delays   [SOL] [T1]
Goal:   Delays grow from 2 seconds, doubling, and stop growing at 5 minutes.
Read:   src/app/signin.ts
Change: src/app/signin.ts, test/app/signin.test.ts
Do:     1. Write the test "signin backoff: 2, 4, 8 and a 300 second cap". 2. Add retryDelay(attempt) in milliseconds. 3. Start attempt 1 at 2000. 4. Cap at 300000 with no random part.
Check:  npm run test:one -- "signin backoff: 2"
Expect: 1 pass, 0 fail
If stuck: A very large attempt number must still return the cap, not infinity.

### P085.12  Retry with those delays   [ASTRA] [T1]
Goal:   A background loop keeps trying after failures and stops after success.
Read:   src/app/signin.ts
Change: src/app/signin.ts, test/app/signin.test.ts
Do:     1. Write the test "signin retry: succeeds on the third try and stops". 2. Add startSignin(deps) with an injected timer. 3. Schedule the next try from retryDelay after each retry result. 4. Keep at most one timer waiting.
Check:  npm run test:one -- "signin retry: succeeds"
Expect: 1 pass, 0 fail
If stuck: Catch everything inside the loop; an unhandled rejection would stop it silently.

### P085.13  Retry at once when network returns   [SOL] [T1]
Goal:   Coming back online triggers an immediate attempt and resets the delay.
Read:   src/app/signin.ts, src/platform/index.ts
Change: src/app/signin.ts, src/platform/index.ts, test/app/signin.test.ts
Do:     1. Write the test "signin online: the event retries immediately". 2. Add an onOnline subscription to the platform layer. 3. On the event, cancel the waiting timer and try. 4. Do nothing once signed in.
Check:  npm run test:one -- "signin online: the"
Expect: 1 pass, 0 fail
If stuck: The event can fire several times; the shared in-flight promise must absorb it.

### P085.14  Stay fully offline without errors   [SOL] [T1]
Goal:   With no network or no config the game keeps working and never shows an error.
Read:   src/app/signin.ts, test/app/fake-client.ts
Change: test/app/signin.test.ts, src/app/signin.ts
Do:     1. Write the test "signin offline: a hundred failures change nothing". 2. Run the loop against an always failing fake with a fake timer. 3. Expect playerId null and the save unchanged. 4. With config off, expect no timer at all.
Check:  npm run test:one -- "signin offline: a"
Expect: 1 pass, 0 fail
If stuck: A client that is null must end the flow, not retry.

### P085.15  Never let sign-in block the game   [ASTRA] [T1]
Goal:   Starting sign-in returns at once even when the server never answers.
Read:   src/app/signin.ts, test/app/fake-client.ts
Change: src/app/signin.ts, test/app/signin.test.ts
Do:     1. Write the test "signin nonblocking: start returns while the server hangs". 2. Make startSignin return without a promise to await. 3. Give each attempt a ten second limit. 4. Treat a timeout as retry.
Check:  npm run test:one -- "signin nonblocking: start"
Expect: 1 pass, 0 fail
If stuck: Do not await sign-in anywhere in the launch path.

### P085.16  Choose the real client in the platform   [ASTRA] [T1]
Goal:   The platform exposes the Supabase client as auth when configured, and null when off.
Read:   src/platform/index.ts, src/platform/net-supabase.ts, src/platform/net.ts
Change: src/platform/index.ts, src/platform/net-supabase.ts, test/app/signin.test.ts
Do:     1. Write the test "signin platform: auth is null when off", with an off and an on config. 2. Add pickAuth(config, storage) returning the Supabase auth client or null. 3. Call it once from readConfig and expose the result as auth. 4. Keep the other net calls on the fake and load nothing at import.
Check:  npm run test:one -- "signin platform: auth is null"
Expect: 1 pass, 0 fail
If stuck: Phases 86 to 88 will reuse this one client; do not create a second.

### P085.17  Start sign-in after the first screen   [SOL] [T1]
Goal:   main.ts starts sign-in after the first frame and never waits for it.
Read:   src/app/signin.ts, src/web/main.ts, src/platform/index.ts
Change: src/web/main.ts, test/app/signin.test.ts
Do:     1. Write the test "signin launch: main starts without awaiting", reading main.ts for startSignin and no await before it. 2. Call startSignin after the first frame is drawn. 3. Pass the platform client, save access, timer and onOnline. 4. Add no screen, spinner or message.
Check:  npm run test:one -- "signin launch: main starts"
Expect: 1 pass, 0 fail
If stuck: If the app entry moved out of src/web/main.ts, stop and report its name.

### P085.18  Refresh the session in the background   [ASTRA] [T1]
Goal:   Token refresh starts when the app is visible and stops when it is hidden.
Read:   src/platform/net-supabase.ts, src/platform/index.ts
Change: src/platform/net-supabase.ts, src/platform/index.ts, test/app/signin.test.ts
Do:     1. Write the test "signin refresh: visible starts and hidden stops" with a fake auth object. 2. Add bindRefresh(auth, onVisibility) calling startAutoRefresh or stopAutoRefresh. 3. Connect it in index.ts to the platform's visibility hook. 4. Ignore refresh errors; the next visible moment tries again.
Check:  npm run test:one -- "signin refresh: visible"
Expect: 1 pass, 0 fail
If stuck: On phones timers sleep in the background, which is why visibility matters.

### P085.19  Recover when the session is lost   [ASTRA] [T1]
Goal:   A lost session leads to a new sign-in and a reset cloud version, keeping local progress.
Read:   src/app/signin.ts, src/app/save.ts
Change: src/app/signin.ts, test/app/signin.test.ts
Do:     1. Write the test "signin lost: new id resets cloudVersion only". 2. When the new id differs from save.playerId, set cloudVersion to 0. 3. Keep stars, coins, medals and owned items. 4. Do not sign in again while a refresh merely fails offline.
Check:  npm run test:one -- "signin lost: new"
Expect: 1 pass, 0 fail
If stuck: A stale cloudVersion under a new player would break cloud save later.

### P085.20  Prove no personal data is sent   [SOL] [T1]
Goal:   A test shows sign-in sends no email, phone number or device id.
Read:   src/app/signin.ts, src/platform/net-supabase.ts, test/app/fake-client.ts
Change: test/app/signin.test.ts
Do:     1. Write the test "signin privacy: only id, name and lang are sent". 2. Record every argument the fake receives during a full flow. 3. Compare the players payload keys exactly. 4. Check signInAnonymously receives no arguments.
Check:  npm run test:one -- "signin privacy: only"
Expect: 1 pass, 0 fail
If stuck: Compare the whole key list, so a later added field fails the test.

### P085.21  Add delete_me to the schema   [ASTRA] [T2]
Goal:   A signed-in player can remove all of their own rows with one function, and nobody else's.
Read:   server/schema.sql, server/test.ts
Change: server/schema.sql, server/test.ts
Do:     1. Write the server test "delete_me: removes only the caller's rows". 2. Add delete_me as security definer with empty search_path, deleting the caller's players row. 3. Rely on cascade for saves, scores, claims and events. 4. Grant it to authenticated only and refuse a null caller.
Check:  npm run test:server
Expect: all server tests pass
If stuck: Revoke from public and anon explicitly; new functions are open by default.

### P085.22  Tell the owner how to add delete_me   [SOL] [T5]
Goal:   docs/SERVER_SETUP.md explains how to add the new function to the already running project.
Read:   docs/SERVER_SETUP.md, server/schema.sql
Change: docs/SERVER_SETUP.md
Do:     1. Add a short Hinglish step for SQL Editor. 2. Copy only the delete_me function with its revoke and grant lines into the step. 3. Say not to run the whole schema again. 4. Ask him to reply when he sees Success.
Check:  LOOK: open docs/SERVER_SETUP.md and see the delete_me step with its SQL block and the warning not to rerun schema.sql.
Expect: one new step with the SQL
If stuck: The delete button cannot work on the real project until the owner runs this.

### P085.23  Run delete-my-data from the app   [ASTRA] [T1]
Goal:   deleteMyData calls the server, then clears the ids, sets serverOff and stops sign-in, with screen words.
Read:   src/app/signin.ts, src/app/save.ts, src/core/data/strings.ts
Change: src/app/signin.ts, src/core/data/strings.ts, test/app/signin.test.ts
Do:     1. Write the test "signin delete: success clears id and blocks re-creation", also checking the four strings. 2. Call deleteMe; on fail change nothing. 3. On ok clear playerId and cloudVersion and set save.serverOff true. 4. Make startSignin do nothing when serverOff is true. 5. Add delete, confirm, done and needs internet strings in three languages.
Check:  npm run test:one -- "signin delete: success"
Expect: 1 pass, 0 fail
If stuck: save.serverOff already exists from pocket 8, so add no new save field here.

### P085.24  Add the delete button to settings   [SOL] [T5]
Goal:   The settings delete button asks first, then calls deleteMyData and shows the result.
Read:   src/app/settings.ts, design/screens.json, src/web/main.ts
Change: src/app/settings.ts, design/screens.json, src/web/main.ts
Do:     1. Add the button above the version text, using the delete strings from pocket 23. 2. First tap asks to confirm; a second tap within five seconds calls deleteMyData. 3. Show done or needs internet, and hide the button when there is no player id. 4. In main.ts give the settings controller the deleteMyData call.
Check:  LOOK: npm run build, open once online, go offline, tap delete twice in Settings: confirm words, then needs internet.
Expect: the confirm text, then needs internet, with nothing deleted
If stuck: Test only offline, so no real player row is removed by the LOOK.

### P085.25  Phase gate: confirm phase 85 is complete   [SOL] [T2]
Goal:   Every success line of phase 85 points at code or a test, and tasks.md says Converged.
Read:   specs/P085/spec.md, specs/P085/tasks.md
Change: specs/P085/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, mark the phase Converged with today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.
