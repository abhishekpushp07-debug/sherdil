# P098 Safety check: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P098.01 [SOL] [T1] Write the secret scanner with a test
- [ ] P098.02 [ASTRA] [T5] Scan the whole tree and history
- [ ] P098.03 [YOU] [T5] Clear every secret found
- [ ] P098.04 [SOL] [T5] Block secret files from being committed
- [ ] P098.05 [SOL] [T5] Audit dependencies for known problems
- [ ] P098.06 [SOL] [T5] Find packages nothing uses
- [ ] P098.07 [SOL] [T2] Remove the unused packages
- [ ] P098.08 [SOL] [T5] Write the licence list
- [ ] P098.09 [ASTRA] [T1] Write live row-security test with two players
- [ ] P098.10 [YOU] [T5] Run row security against the real project
- [ ] P098.11 [ASTRA] [T2] Write rate limit tests for three functions
- [ ] P098.12 [ASTRA] [T2] Add the limiter and guard cloud save
- [ ] P098.13 [ASTRA] [T2] Guard score posting with the limiter
- [ ] P098.14 [ASTRA] [T2] Guard the daily claim with the limiter
- [ ] P098.15 [ASTRA] [T1] Write the migration and handle refusal quietly
- [ ] P098.16 [YOU] [T5] Apply limits to the real project
- [ ] P098.17 [ASTRA] [T2] Test that an edited save cannot cheat boards
- [ ] P098.18 [ASTRA] [T2] Close the holes the tamper test found
- [ ] P098.19 [SOL] [T1] Build the real-name scanner
- [ ] P098.20 [SOL] [T5] Run the name scan and fix hits
- [ ] P098.21 [SOL] [T5] Check all game strings against izzat
- [ ] P098.22 [SOL] [T5] Check store pictures and words against izzat
- [ ] P098.23 [SOL] [T5] Decide how crashes are reported
- [ ] P098.24 [SOL] [T5] Write the security page
- [ ] P098.25 [SOL] [T2] Phase gate: converge phase 98

### P098.01  Write the secret scanner with a test   [SOL] [T1]
Goal:   A small tool finds key-like text in any given string and reports file and line, masked.
Read:   package.json
Change: tools/scan-secrets.ts, test/app/secrets.test.ts
Do:     1. Write the test "secrets: a fake key is found and masked", joining the made-up key from two halves. 2. Add a pure scan function for private keys, service keys, tokens and password assignments. 3. Print only file, line and the first four characters of a match. 4. List the public anonymous server key as allowed, never the service key.
Check:  npm run test:one -- "secrets: a fake key"
Expect: 1 pass, 0 fail
If stuck: A whole fake key written in the test would trip the scanner on its own file.

### P098.02  Scan the whole tree and history   [ASTRA] [T5]
Goal:   The scanner lists tree and history hits, masked, and findings.md has a row for each.
Read:   tools/scan-secrets.ts, .gitignore
Change: tools/scan-secrets.ts, specs/P098/findings.md
Do:     1. Add a mode that scans tracked files, then added lines of every commit from git log. 2. Also flag any keystore, env or service-account file that was ever committed. 3. Run it and write each hit in findings.md with commit, path, line and masked start. 4. Never write a full secret anywhere, including in your report.
Check:  LOOK: run node tools/scan-secrets.ts --history and compare each printed hit with specs/P098/findings.md.
Expect: every hit has a masked row with commit, path and line
If stuck: A key removed today is still in history and still leaked.

### P098.03  Clear every secret found   [YOU] [T5]
Goal:   Each hit is marked false, or has a task line for its file and an owner confirmation for its key.
Read:   specs/P098/findings.md
Change: specs/P098/findings.md, specs/P098/tasks.md, .gitignore
Do:     1. Mark false hits with a reason; for each real tree hit add a task line naming the file to clean. 2. Never rewrite git history without the owner's clear yes. 3. Kaho: "In files ki keys ab safe nahi. Nayi key banao, purani disable karo. Key mujhe mat bhejna." 4. Write his answer and date beside each real hit; with no real hit, tell him that.
Check:  YOU: he writes "purani key band" for every real hit, or "theek hai" when you report none.
Expect: every hit is false, or has a task line and his confirmation
If stuck: Replacing the key is the fix; deleting the line is not.

### P098.04  Block secret files from being committed   [SOL] [T5]
Goal:   Env files, keystores, signing property and service-account files are ignored by git.
Read:   .gitignore
Change: .gitignore
Do:     1. Add ignore lines for env files, keystore and jks files, and keystore.properties. 2. Add ignore lines for *service-account*.json and local.properties. 3. Run git ls-files and report any tracked file that now matches. 4. Keep existing lines as they are.
Check:  LOOK: run git check-ignore -v release.jks .env keystore.properties my-service-account.json android/local.properties.
Expect: five lines, one naming an ignore rule for each file
If stuck: Ignoring does not remove an already tracked file.

### P098.05  Audit dependencies for known problems   [SOL] [T5]
Goal:   Every high or critical warning is fixed or written down with why it is harmless.
Read:   package.json
Change: package.json, specs/P098/findings.md
Do:     1. Run `npm audit` and write package, severity and whether it ships to players. 2. Update only within the same major version where a fix exists. 3. Ask the owner before any major upgrade or removal of a named package. 4. Run the tests once after any update, and undo an update that breaks them.
Check:  LOOK: run npm audit and compare each high or critical line with specs/P098/findings.md.
Expect: every remaining high or critical package has a row saying why it is harmless
If stuck: Build-only tools never reach the phone; say so rather than forcing a risky upgrade.

### P098.06  Find packages nothing uses   [SOL] [T5]
Goal:   A tool names each dependency used or unused, and findings.md lists the unused ones.
Read:   package.json
Change: tools/unused-deps.ts, specs/P098/findings.md
Do:     1. Read the dependency names and search src, tools, server, test and config files for each. 2. Count package.json scripts and native Android plugins as use. 3. Print used or unused beside each name. 4. Copy the unused names into findings.md with where you looked, and remove nothing in this pocket.
Check:  LOOK: run node tools/unused-deps.ts and compare with specs/P098/findings.md.
Expect: each package printed as unused is listed there with where you looked
If stuck: Type packages and Android plugins are used without any import line, so check each unused name twice.

### P098.07  Remove the unused packages   [SOL] [T2]
Goal:   No package is reported unused, and everything still type-checks, tests and builds.
Read:   specs/P098/findings.md, package.json
Change: package.json, specs/P098/findings.md
Do:     1. Remove only the names listed as unused in findings.md, one npm uninstall command each. 2. Run npm run typecheck, npm test and npm run build once after all removals. 3. Put back any package whose removal breaks one, and note why in findings.md. 4. Add no new package.
Check:  node tools/unused-deps.ts
Expect: no package marked unused, or only ones noted as needed
If stuck: If the list in findings.md is empty, change nothing, say so in your report and tick the pocket.

### P098.08  Write the licence list   [SOL] [T5]
Goal:   One document names every shipped package with its version and licence.
Read:   package.json
Change: tools/licences.ts, docs/LICENCES.md
Do:     1. Read installed package files for name, version and licence, including what they pull in. 2. Separate packages that ship in the app from build-only ones. 3. Mark any missing or strong copyleft licence for the owner. 4. Write the table to docs/LICENCES.md, with today's date and a short note on anything marked.
Check:  node tools/licences.ts
Expect: docs/LICENCES.md is written and the tool prints how many packages it listed
If stuck: Android libraries carry licences too, so list the Capacitor and ads ones even without an npm entry.

### P098.09  Write live row-security test with two players   [ASTRA] [T1]
Goal:   A script holds every forbidden read and write test, and stops clearly when its two settings are missing.
Read:   server/test.ts, server/schema.sql
Change: tools/rls-live.ts
Do:     1. Read the project address and anonymous key from environment variables only; fail clearly if missing. 2. Sign in two anonymous players and give both a name starting TEST. 3. Check A cannot read B's row, save or claims, nor insert scores or saves directly. 4. Print pass or fail per check, exit non-zero on fail, then run npm run typecheck.
Check:  node tools/rls-live.ts
Expect: with no settings it names both missing variables and exits non-zero
If stuck: Use plain fetch; add no client library. Never use the service key.

### P098.10  Run row security against the real project   [YOU] [T5]
Goal:   Every row-security check passes on the real project, and findings.md records the lines.
Read:   tools/rls-live.ts, docs/DATABASE.md
Change: specs/P098/findings.md
Do:     1. Kaho: "Apne computer ke terminal mein project URL aur anon key variables set karo. Mujhe ya chat mein mat bhejo." 2. Kaho: "Phir 'node tools/rls-live.ts' chalao aur sirf pass ya fail wali lines yahan paste karo." 3. Record the date and each pasted line in findings.md; on any fail stop and name the rule. 4. Kaho: "Dashboard se dono TEST players delete kar do."
Check:  YOU: he pastes the script's pass or fail lines, with no key.
Expect: every pasted line says pass and is copied into findings.md
If stuck: A blocked read returns an empty list, not an error; never use the service key.

### P098.11  Write rate limit tests for three functions   [ASTRA] [T2]
Goal:   Failing tests state the per-minute limits for save, score and daily claim.
Read:   server/test.ts, server/schema.sql
Change: server/test.ts
Do:     1. Write the test "rate: the eleventh save in a minute is refused". 2. Add tests: the 31st score and the 6th daily claim in one minute are refused. 3. Check a second player is not affected by the first player's calls. 4. Run them and see them fail.
Check:  npm run test:server
Expect: the old tests pass and the new rate tests fail
If stuck: Earlier tests spend calls for players A and B; use new player ids.

### P098.12  Add the limiter and guard cloud save   [ASTRA] [T2]
Goal:   Saving more than ten times a minute is refused by the database itself.
Read:   server/schema.sql, server/test.ts
Change: server/schema.sql
Do:     1. Add table private.calls keyed by player, function and minute, with no client access. 2. Add private.throttle(name, limit) that counts this call and raises "rate limited" above limit. 3. Call it from save_put with limit 10, after the signed-in check. 4. Delete that player's counter rows older than one hour inside the helper.
Check:  npm run test:server
Expect: the save limit test passes
If stuck: Schema changes need the Postgres skill's rules: empty search_path and full names.

### P098.13  Guard score posting with the limiter   [ASTRA] [T2]
Goal:   A player can post at most thirty scores a minute.
Read:   server/schema.sql, server/test.ts
Change: server/schema.sql
Do:     1. Call private.throttle from submit_score with limit 30, right after the signed-in check. 2. Place it before any bounds check so refused values also count. 3. Change no scoring rule, bound or return value in that function. 4. Run the server tests and confirm the save limit test still passes.
Check:  npm run test:server
Expect: the score limit test passes, only the claim test fails
If stuck: A refused value returns false without an error, so its counter row is kept and still counts.

### P098.14  Guard the daily claim with the limiter   [ASTRA] [T2]
Goal:   A player can call the daily claim at most five times a minute.
Read:   server/schema.sql, server/test.ts
Change: server/schema.sql
Do:     1. Call private.throttle from claim_daily with limit 5, right after the signed-in check. 2. Keep today's return values: the coins on the first claim, and 0 when already claimed. 3. Revoke execute on the helper from public, anon and authenticated. 4. Run all server tests and confirm the earlier two limit tests still pass.
Check:  npm run test:server
Expect: all server tests pass
If stuck: The three functions run with their owner's rights, so they can call a helper that players cannot.

### P098.15  Write the migration and handle refusal quietly   [ASTRA] [T1]
Goal:   The migration file holds the limiter, and a refused call is treated as offline by the adapter.
Read:   server/schema.sql, src/platform/net-supabase.ts
Change: server/migrations/002_rate_limit.sql, src/platform/net-supabase.ts, test/app/ratelimit.test.ts
Do:     1. Write the test "net: a rate limited reply is retried later, not shown" with a hand-made client. 2. Assert savePut, submitScore and claimDaily give offline, with one request each. 3. Make the adapter do that if the test fails, never retrying in a loop. 4. Copy the new table, helper and three functions into the migration, and assert their names in the test.
Check:  npm run test:one -- "net: a rate limited"
Expect: 1 pass, 0 fail
If stuck: If the adapter lives in another file, stop and name it.

### P098.16  Apply limits to the real project   [YOU] [T5]
Goal:   The real project refuses the eleventh save and row security still passes.
Read:   server/migrations/002_rate_limit.sql, tools/rls-live.ts
Change: tools/rls-live.ts, specs/P098/findings.md
Do:     1. Add a check to tools/rls-live.ts that eleven quick saves end in one refusal. 2. Kaho: "Pehle backup lo. SQL Editor mein server/migrations/002_rate_limit.sql paste karke 'Run' dabao." 3. Kaho: "Apne terminal mein 'node tools/rls-live.ts' chalao aur lines yahan paste karo, key nahi." 4. Record the pasted lines and date in findings.md, and ask him to delete the TEST players.
Check:  YOU: he pastes the script lines, including a pass for the rate limit check.
Expect: all pasted lines say pass and are recorded
If stuck: Back up first; the free plan may keep no automatic copy.

### P098.17  Test that an edited save cannot cheat boards   [ASTRA] [T2]
Goal:   Impossible values from a hand-edited save are refused by the server.
Read:   server/test.ts, server/schema.sql, docs/SAVE_FORMAT.md
Change: server/test.ts
Do:     1. Write the test "tamper: edited save values never reach a board". 2. Post an impossible time, kills, endless seconds, star total, unknown board and mission. 3. Also post negative numbers, NaN and Infinity on every board. 4. Check the boards read the same before and after.
Check:  npm run test:server
Expect: the tamper test runs and any accepted value is named
If stuck: Postgres treats NaN as larger than every number, so a lower-limit check lets it through.

### P098.18  Close the holes the tamper test found   [ASTRA] [T2]
Goal:   Every impossible value in the tamper test is refused.
Read:   server/schema.sql, server/test.ts
Change: server/schema.sql, server/migrations/002_rate_limit.sql, specs/P098/tasks.md
Do:     1. Refuse NaN, Infinity and negative values at the top of submit_score. 2. Refuse fractions for kills and stars, and keep every existing bound exactly as it is. 3. Put the same function into the migration and add a task line for the owner to run it again. 4. Note in that line that believable made-up scores cannot be stopped.
Check:  npm run test:server
Expect: all server tests pass
If stuck: Server bounds catch the impossible, not the merely dishonest, so say that honestly in the report.

### P098.19  Build the real-name scanner   [SOL] [T1]
Goal:   A tool reports any deny-list word in code, design files and store text.
Read:   docs/DENY_WORDS.txt
Change: tools/content-scan.ts, test/app/content-scan.test.ts
Do:     1. Write the test "content: a denied word is found whatever its case" with a made-up word. 2. Match whole words from docs/DENY_WORDS.txt in any of the three scripts. 3. Scan src, design, docs/store and the Android string files, skipping the list itself. 4. Print file, line and word; exit non-zero on a hit.
Check:  npm run test:one -- "content: a denied word"
Expect: 1 pass, 0 fail
If stuck: Hindi letters need their own word boundary check.

### P098.20  Run the name scan and fix hits   [SOL] [T5]
Goal:   Each denied word the scan finds is replaced in game strings or has a task line for its file.
Read:   docs/DENY_WORDS.txt, docs/IZZAT.md, src/core/data/strings.ts
Change: src/core/data/strings.ts, specs/P098/findings.md, specs/P098/tasks.md
Do:     1. Run node tools/content-scan.ts and read every reported line. 2. Replace each hit in strings.ts with invented or plain words. 3. For a hit in another file add a task line naming file, line and word; do not edit it here. 4. Record the final count and date in findings.md.
Check:  LOOK: run node tools/content-scan.ts and compare what remains with specs/P098/tasks.md.
Expect: 0 hits, or every remaining hit has its own task line
If stuck: Image file names and code comments count too, so read every reported path before fixing.

### P098.21  Check all game strings against izzat   [SOL] [T5]
Goal:   Every string in all three languages has been read against the ten rules.
Read:   docs/IZZAT.md, src/core/data/strings.ts
Change: src/core/data/strings.ts, specs/P098/findings.md
Do:     1. Read strings in groups and mark any that name people, places, faiths or nations. 2. Mark cruelty, gore, civilians as targets and insults to any people. 3. Reword only marked strings, keeping the same meaning in all three languages. 4. List each change with its key and rule number.
Check:  LOOK: open specs/P098/findings.md and see ten rules each marked pass or with the fixed keys.
Expect: ten rules with a verdict each
If stuck: Never invent a new story line while rewording.

### P098.22  Check store pictures and words against izzat   [SOL] [T5]
Goal:   Icon, splash, story pictures and any store drafts obey the ten rules.
Read:   docs/IZZAT.md, tools/shots.ts
Change: specs/P098/findings.md
Do:     1. Run `node tools/shots.ts stills` and open each picture, then the icon and splash. 2. Check the flag is upright with saffron on top and nothing covers it. 3. Check no civilians, no enemy flags or dress markers, no bleeding on our soldiers. 4. Write one line per picture; report any failure with its drawing file.
Check:  LOOK: open out/fig and findings.md and see one pass or fail line for every still picture.
Expect: a verdict line for every picture
If stuck: Store text written later must be checked again in phase 99.

### P098.23  Decide how crashes are reported   [SOL] [T5]
Goal:   The crash reporting choice is written with its reason and its privacy effect.
Read:   docs/RELEASE.md, package.json
Change: specs/P098/crash.md
Do:     1. Compare two choices: the store console's built-in crash page, or an added crash library. 2. Recommend the built-in page: no new package, no extra data collected. 3. Say what it misses: script errors inside the web view, covered by the existing error event. 4. Say the owner may overrule it, and tell them so in your report.
Check:  LOOK: open specs/P098/crash.md and see one choice, one reason and the data it collects.
Expect: a half-page decision
If stuck: Adding a library changes the data safety form in phase 99.

### P098.24  Write the security page   [SOL] [T5]
Goal:   One page says what was checked, what was found and what risk remains.
Read:   specs/P098/findings.md, specs/P098/crash.md, docs/DATABASE.md
Change: docs/SECURITY.md
Do:     1. List each check with its command, date and result. 2. Record the rate limits, row security rules, crash choice and where keys live. 3. List remaining risks, including believable fake scores and history leaks. 4. Say what to do if a key leaks, in five short steps.
Check:  LOOK: open docs/SECURITY.md and see every check with a date and a list of remaining risks.
Expect: one page with results and open risks
If stuck: Never write a key, password or test player token on the page.

### P098.25  Phase gate: converge phase 98   [SOL] [T2]
Goal:   Every success line in the spec points at a real file or test, and missing work is written down as new pockets.
Read:   specs/P098/spec.md, docs/POCKET_PROTOCOL.md, AGENTS.md
Change: specs/P098/tasks.md
Do:     1. Walk each success line in specs/P098/spec.md and name the test, file or owner answer behind it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test, file or owner answer behind it is missing work, not a pass.
