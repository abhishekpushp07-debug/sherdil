# P084 Server: project and schema: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P084.01 [SOL] [T1] Add the two server config fields
- [ ] P084.02 [ASTRA] [T1] Refuse a secret key in the config
- [ ] P084.03 [YOU] [T5] Owner creates the server project
- [ ] P084.04 [YOU] [T5] Owner copies the URL and public key
- [ ] P084.05 [SOL] [T1] Put the two values in the config
- [ ] P084.06 [ASTRA] [T1] Detect secrets in a piece of text
- [ ] P084.07 [ASTRA] [T1] Scan every repository file
- [ ] P084.08 [SOL] [T5] Run the secret scan with the project checks
- [ ] P084.09 [SOL] [T5] Ignore local secret files
- [ ] P084.10 [ASTRA] [T2] Test the schema under Supabase default rights
- [ ] P084.11 [YOU] [T5] Owner applies the database schema
- [ ] P084.12 [ASTRA] [T2] Compute mission bounds from game data
- [ ] P084.13 [SOL] [T5] Make the server tests use the bounds tool
- [ ] P084.14 [ASTRA] [T2] Prove real runs fit the bounds
- [ ] P084.15 [ASTRA] [T2] Write the bounds as SQL
- [ ] P084.16 [YOU] [T5] Owner fills the mission bounds
- [ ] P084.17 [YOU] [T5] Owner turns on anonymous sign-ins
- [ ] P084.18 [SOL] [T5] Run the local server tests again
- [ ] P084.19 [ASTRA] [T5] Start the smoke script with sign-in
- [ ] P084.20 [SOL] [T1] Add the read-only smoke checks
- [ ] P084.21 [ASTRA] [T1] Create the one test player
- [ ] P084.22 [ASTRA] [T1] Confirm direct writes are refused
- [ ] P084.23 [SOL] [T5] Write the owner's setup guide
- [ ] P084.24 [SOL] [T5] Record one full run against the real project
- [ ] P084.25 [SOL] [T2] Phase gate: confirm phase 84 is complete

### P084.01  Add the two server config fields   [SOL] [T1]
Goal:   config.ts holds an empty URL and public key, and reports the server as off.
Read:   docs/DATABASE.md, src/platform/index.ts
Change: src/platform/config.ts, test/app/config.test.ts
Do:     1. Write the test "server config: empty fields mean off". 2. Add SERVER_URL and SERVER_PUBLIC_KEY as empty strings. 3. Add readConfig(url, key) returning off, or on with both values. 4. Treat a half-filled pair or a non-https URL as off.
Check:  npm run test:one -- "server config: empty"
Expect: 1 pass, 0 fail
If stuck: Do not read environment variables; the phone build has none.

### P084.02  Refuse a secret key in the config   [ASTRA] [T1]
Goal:   A secret or service key placed in the public field is rejected and never used.
Read:   src/platform/config.ts
Change: src/platform/config.ts, test/app/config.test.ts
Do:     1. Write the test "server key: a secret key is rejected". 2. Reject keys starting sb_secret_. 3. Decode an old style token's middle part and reject role service_role. 4. Accept sb_publishable_ keys and anon tokens.
Check:  npm run test:one -- "server key: a secret"
Expect: 1 pass, 0 fail
If stuck: Build the fake keys in the test from pieces so the secret scan stays quiet.

### P084.03  Owner creates the server project   [YOU] [T5]
Goal:   The owner has a Supabase project in the Mumbai region.
Read:   docs/DATABASE.md
Change: -
Do:     1. Tell him: "supabase.com kholiye, sign in kijiye, aur \"New project\" dabaiye." 2. Tell him: "Project name sher-choti rakhiye; \"Database Password\" banaiye, apne paas likhiye, mujhe mat bhejiye." 3. Tell him: "Region mein \"South Asia (Mumbai)\" chuniye." 4. Tell him: "\"Create new project\" dabaiye aur taiyaar hone tak rukiye."
Check:  YOU: the project sher-choti is open in the dashboard and its region reads South Asia (Mumbai).
Expect: the owner says the project is ready
If stuck: If a paid plan is offered, tell him to stay on the free one and ask before paying anything.

### P084.04  Owner copies the URL and public key   [YOU] [T5]
Goal:   The owner has sent the Project URL and the public key, and nothing secret.
Read:   src/platform/config.ts
Change: -
Do:     1. Tell him: "Project mein upar \"Connect\" dabaiye aur \"Project URL\" copy karke bhejiye." 2. Tell him: "Settings, phir \"API Keys\" mein \"Publishable key\" copy karke bhejiye. Yahi public anon key hai." 3. Tell him: "\"Secret key\" ya service_role wali key kabhi mat bhejiye."
Check:  YOU: a URL ending in supabase.co and a key starting sb_publishable_ are in the chat.
Expect: both values received
If stuck: If a secret key arrives by mistake, ask him to delete it in the dashboard and do not use it.

### P084.05  Put the two values in the config   [SOL] [T1]
Goal:   The config reads as on with the owner's URL and public key.
Read:   src/platform/config.ts
Change: src/platform/config.ts, test/app/config.test.ts
Do:     1. Write the test "server filled: the shipped config is on". 2. Paste the owner's URL into SERVER_URL. 3. Paste the publishable key into SERVER_PUBLIC_KEY. 4. Run both config tests together.
Check:  npm run test:one -- "server filled: the"
Expect: 1 pass, 0 fail
If stuck: Copy exactly; a trailing slash or space breaks every request.

### P084.06  Detect secrets in a piece of text   [ASTRA] [T1]
Goal:   findSecrets flags service keys, secret keys and database connection passwords.
Read:   src/platform/config.ts
Change: tools/secret-scan.ts, test/app/secret-scan.test.ts
Do:     1. Write the test "secret scan: finds a service token and a secret key". 2. Add findSecrets(text) returning line numbers and kinds. 3. Match sb_secret_ keys, service_role tokens and postgres addresses containing a password. 4. Never print the matched value.
Check:  npm run test:one -- "secret scan: finds"
Expect: 1 pass, 0 fail
If stuck: The word service_role alone in SQL or docs is not a secret.

### P084.07  Scan every repository file   [ASTRA] [T1]
Goal:   Running the tool checks all tracked and new files and fails on any secret.
Read:   tools/secret-scan.ts
Change: tools/secret-scan.ts, test/app/secret-scan.test.ts
Do:     1. Write the test "secret files: a planted secret gives a failing result". 2. List files with git ls-files, including untracked ones that are not ignored. 3. Skip node_modules and binary files. 4. Exit with code 1 and print path, line and kind.
Check:  npm run test:one -- "secret files: a planted"
Expect: 1 pass, 0 fail
If stuck: Keep the scanning function separate from the script part so the test can import it.

### P084.08  Run the secret scan with the project checks   [SOL] [T5]
Goal:   npm run secret-scan runs the scan, and any existing check script calls it.
Read:   package.json, tools/secret-scan.ts
Change: package.json
Do:     1. Add the script secret-scan running tools/secret-scan.ts. 2. Add it to the check script if one exists. 3. Run it once and read the output. 4. Do not add any new dependency.
Check:  LOOK: run npm run secret-scan: it reports no findings; package.json lists it, and any check script calls it.
Expect: no findings from the npm script
If stuck: If it flags a test's fake key, split that string in the test instead of skipping the file.

### P084.09  Ignore local secret files   [SOL] [T5]
Goal:   Git ignores .env files and the smoke session file.
Read:   .gitignore
Change: .gitignore
Do:     1. Add .env and .env.* to .gitignore. 2. Add .smoke-session.json. 3. Confirm no such file is already tracked with git ls-files. 4. Run the scan once more.
Check:  LOOK: run git check-ignore .env .env.local .smoke-session.json; all three names are printed back.
Expect: three ignored file names
If stuck: Ignoring a file does not untrack it; if one is tracked, stop and report it.

### P084.10  Test the schema under Supabase default rights   [ASTRA] [T2]
Goal:   The server tests still pass when new tables and functions are granted to visitors by default, as Supabase does.
Read:   server/test.ts, server/local-stub.sql, server/schema.sql
Change: server/local-stub.sql, server/test.ts, server/schema.sql
Do:     1. Add default privileges in the stub granting tables and functions to anon and authenticated. 2. Add a test that a visitor cannot call claim_daily, save_put or submit_score. 3. Add a test that nobody can insert into scores directly. 4. Fix only the grants in the schema if a test fails.
Check:  npm run test:server
Expect: all server tests pass
If stuck: Row security, not table grants, is what must block writes here.

### P084.11  Owner applies the database schema   [YOU] [T5]
Goal:   The real project has every table and function from server/schema.sql.
Read:   server/schema.sql
Change: -
Do:     1. Tell him: "Left mein \"SQL Editor\" kholiye aur nayi query banaiye." 2. Tell him: "server/schema.sql ka poora text paste kijiye, sirf ek baar." 3. Tell him: "\"Run\" dabaiye; \"Success. No rows returned\" dikhna chahiye."
Check:  YOU: Success. No rows returned, and Table Editor lists players, saves, scores, daily_claims, config, events and mission_bounds.
Expect: seven tables listed
If stuck: An already exists error means it ran before; ask for a screenshot and do not drop anything.

### P084.12  Compute mission bounds from game data   [ASTRA] [T2]
Goal:   boundsFor returns 21 rows of mission, shortest seconds, most kills and clock type.
Read:   server/test.ts, src/core/data/missions.ts
Change: tools/bounds.ts, server/test.ts
Do:     1. Write the server test "bounds: 21 rows with positive limits". 2. Copy the calculation from server/test.ts into an exported boundsFor in tools/bounds.ts. 3. Add Endless as mission 21 with 0 seconds, 100000 kills and fixed clock true. 4. Keep the script part from running on import.
Check:  npm run test:server
Expect: all server tests pass
If stuck: Do not change the formula while moving it.

### P084.13  Make the server tests use the bounds tool   [SOL] [T5]
Goal:   The tests load exactly the rows the real project will get.
Read:   server/test.ts, tools/bounds.ts
Change: server/test.ts
Do:     1. Replace the local loop with rows from boundsFor. 2. Remove the separate insert for mission 21. 3. Run the server tests. 4. Confirm the refused and accepted score cases are unchanged.
Check:  LOOK: run npm run test:server: all pass; server/test.ts calls boundsFor and has no own bounds loop or mission 21 insert.
Expect: passing tests that use boundsFor
If stuck: Column order is mission, min_seconds, max_kills, fixed_clock.

### P084.14  Prove real runs fit the bounds   [ASTRA] [T2]
Goal:   A bot win in several missions never exceeds the kill limit or beats the shortest time.
Read:   server/test.ts, tools/bounds.ts, src/core/run.ts
Change: server/test.ts, tools/bounds.ts
Do:     1. Write the server test "bounds: bot runs stay inside the limits". 2. Run runMission on missions 1, 3, 10, 15 and 20 with seed 1999. 3. Check kills against max_kills, and time against min_seconds for unfixed missions. 4. If one exceeds, raise the formula in bounds.ts with a short reason.
Check:  npm run test:server
Expect: all server tests pass
If stuck: Bosses that summon enemies can push kills above the wave count.

### P084.15  Write the bounds as SQL   [ASTRA] [T2]
Goal:   Running the tool writes server/bounds.sql, which can be run any number of times.
Read:   tools/bounds.ts, server/schema.sql
Change: tools/bounds.ts, server/bounds.sql, server/test.ts
Do:     1. Write the server test "bounds sql: loading twice leaves 21 rows", loading the written server/bounds.sql file. 2. Generate insert statements with on conflict do update. 3. Have the script write server/bounds.sql when run directly. 4. Run node tools/bounds.ts, then the server tests.
Check:  npm run test:server
Expect: all server tests pass
If stuck: Numbers come only from our data, so plain statements are safe.

### P084.16  Owner fills the mission bounds   [YOU] [T5]
Goal:   The real mission_bounds table has 21 rows.
Read:   server/bounds.sql
Change: -
Do:     1. Tell him: "\"SQL Editor\" mein nayi query mein server/bounds.sql ka text paste karke \"Run\" dabaiye." 2. Tell him: "\"Table Editor\" mein mission_bounds kholiye." 3. Tell him: "Ginti 21 honi chahiye; screenshot bhejiye."
Check:  YOU: Table Editor shows 21 rows in mission_bounds.
Expect: 21 rows
If stuck: This needs the schema pocket done first; a missing table error means it was not.

### P084.17  Owner turns on anonymous sign-ins   [YOU] [T5]
Goal:   The project accepts sign-ins with no email or phone number.
Read:   docs/DATABASE.md
Change: -
Do:     1. Tell him: "Left mein \"Authentication\" kholiye, phir \"Sign In / Providers\"." 2. Tell him: "\"Allow anonymous sign-ins\" ko on kijiye." 3. Tell him: "\"Save changes\" dabaiye aur screenshot bhejiye."
Check:  YOU: the Allow anonymous sign-ins switch is on and saved.
Expect: the switch shows on
If stuck: If the label differs, ask for a screenshot of the page instead of guessing.

### P084.18  Run the local server tests again   [SOL] [T5]
Goal:   The local server tests pass, and docs/SERVER_SETUP.md records the date and pass count.
Read:   server/test.ts, package.json
Change: docs/SERVER_SETUP.md
Do:     1. Run npm run test:server. 2. Start docs/SERVER_SETUP.md with one line giving the date and pass count. 3. Note that these tests use a local database, not the real project. 4. If any test fails, stop and report.
Check:  LOOK: run npm run test:server, then open docs/SERVER_SETUP.md: its first line gives today's date and the same pass count.
Expect: a dated line with the pass count
If stuck: PGlite needs no account or network, so a failure is in our files.

### P084.19  Start the smoke script with sign-in   [ASTRA] [T5]
Goal:   The script signs in anonymously to the real project and reuses that test player next time.
Read:   src/platform/config.ts, docs/DATABASE.md
Change: tools/server-smoke.ts
Do:     1. Read URL and public key from config.ts; stop clearly if off. 2. With plain fetch, post an empty body to /auth/v1/signup with the apikey header. 3. Keep the refresh token in .smoke-session.json and reuse it. 4. Print ok or failed and whether the session was reused, never a token.
Check:  LOOK: run node tools/server-smoke.ts twice: both print sign-in ok, and the second says reused.
Expect: sign-in ok, then sign-in ok reused
If stuck: An error about anonymous sign-ins being disabled means the owner's switch is still off.

### P084.20  Add the read-only smoke checks   [SOL] [T1]
Goal:   The script confirms config, mission bounds and boards can be read.
Read:   tools/server-smoke.ts, server/schema.sql
Change: tools/server-smoke.ts
Do:     1. Read config and mission_bounds through /rest/v1. 2. Expect exactly 21 bounds rows. 3. Call /rest/v1/rpc/board for time, mission 3. 4. Exit with code 1 on any wrong answer.
Check:  node tools/server-smoke.ts
Expect: lines reading bounds ok and board ok
If stuck: An empty board list is a correct answer on a new project.

### P084.21  Create the one test player   [ASTRA] [T1]
Goal:   The script creates its own players row and can read only that row.
Read:   tools/server-smoke.ts, server/schema.sql
Change: tools/server-smoke.ts
Do:     1. Insert the signed-in id into players with the name Smoke Test, ignoring duplicates. 2. Read players and expect exactly one row. 3. Confirm the row's id matches the session. 4. Write nothing else to the project.
Check:  node tools/server-smoke.ts
Expect: a line reading player ok
If stuck: Send the user's access token as bearer, with the public key as apikey.

### P084.22  Confirm direct writes are refused   [ASTRA] [T1]
Goal:   The script shows that the real project rejects a direct insert into scores and saves.
Read:   tools/server-smoke.ts, server/schema.sql
Change: tools/server-smoke.ts
Do:     1. Try a direct insert into scores with the test session. 2. Try a direct insert into saves. 3. Expect both refused; report failed loudly if either succeeds. 4. Do not call the writing functions.
Check:  node tools/server-smoke.ts
Expect: lines reading scores locked and saves locked
If stuck: If an insert succeeds, stop and report: row security is not on.

### P084.23  Write the owner's setup guide   [SOL] [T5]
Goal:   docs/SERVER_SETUP.md tells the owner every step in simple Hinglish, in order.
Read:   docs/SERVER_SETUP.md, docs/DATABASE.md, src/platform/config.ts
Change: docs/SERVER_SETUP.md
Do:     1. Number the steps: project, keys, schema, bounds, anonymous sign-ins. 2. Use the exact words shown on each screen. 3. Say which key is safe to share and which never is. 4. Add one line on rerunning bounds.sql after mission numbers change.
Check:  LOOK: open docs/SERVER_SETUP.md and see five numbered Hinglish steps with a warning about the secret key.
Expect: five steps and one warning
If stuck: Do not paste any real password or secret into the guide.

### P084.24  Record one full run against the real project   [SOL] [T5]
Goal:   The whole smoke script passes on the real project and the guide records when.
Read:   tools/server-smoke.ts, docs/SERVER_SETUP.md
Change: docs/SERVER_SETUP.md
Do:     1. Run the smoke script once from a clean checkout. 2. Confirm it prints sign-in, bounds, board, player and locked lines, all ok. 3. Add the date and result under a Checked heading in the guide. 4. Write no key or token into the guide.
Check:  LOOK: run node tools/server-smoke.ts: every line ends ok; docs/SERVER_SETUP.md shows today's date under Checked.
Expect: all ok lines and a dated Checked entry
If stuck: A free project can pause when unused; if requests fail, ask the owner to open the dashboard.

### P084.25  Phase gate: confirm phase 84 is complete   [SOL] [T2]
Goal:   Every success line of phase 84 points at code or a test, and tasks.md says Converged.
Read:   specs/P084/spec.md, specs/P084/tasks.md
Change: specs/P084/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, mark the phase Converged with today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If the gate runs a slow check, a file under src/core changed in this phase: make sure that was intended.
