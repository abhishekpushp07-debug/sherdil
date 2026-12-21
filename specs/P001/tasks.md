Converged 2026-12-21

# P001 Open the Kit: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P001.01 [SOL] [T5] Pin the Node version in .nvmrc
- [x] P001.02 [SOL] [T0] Install the packages from the lock file
- [x] P001.03 [ASTRA] [T1] Make test:one run only the named test (repaired)
- [x] P001.04 [SOL] [T1] Include app tests in npm test
- [x] P001.05 [SOL] [T5] Record typecheck and test times
- [x] P001.06 [SOL] [T5] Record the golden replay time
- [x] P001.07 [SOL] [T5] Record the server test time
- [x] P001.08 [SOL] [T5] Record the build time and file size
- [x] P001.09 [SOL] [T5] Confirm AGENTS.md loads in a fresh session
- [x] P001.10 [SOL] [T0] Check that the four skills are loadable
- [x] P001.11 [SOL] [T5] Write down that there are no git hooks
- [x] P001.12 [SOL] [T1] Set editor rules and check them
- [x] P001.13 [SOL] [T1] Accept a correct pocket commit message
- [x] P001.14 [SOL] [T1] Reject badly formed commit messages
- [x] P001.15 [SOL] [T5] Run the commit check from the command line
- [x] P001.16 [SOL] [T5] Write the README quickstart
- [x] P001.17 [SOL] [T5] Verify the README on a clean copy
- [x] P001.18 [SOL] [T5] List every npm script in docs
- [x] P001.19 [SOL] [T1] Guard the command list with a test
- [x] P001.20 [SOL] [T1] Detect binary asset files
- [x] P001.21 [SOL] [T1] Run the asset check on the repository
- [x] P001.22 [SOL] [T5] Add the licence file
- [x] P001.23 [SOL] [T5] Ignore Android build output and secrets
- [x] P001.24 [ASTRA] [T1] Verify which-tests on three sample diffs
- [x] P001.25 [SOL] [T2] Phase gate: confirm phase 1 is complete

### P001.01  Pin the Node version in .nvmrc   [SOL] [T5]
Goal:   A file named .nvmrc names the Node major version this project runs on.
Read:   package.json
Change: .nvmrc
Do:     1. Run node -v and note the major number it prints. 2. Create .nvmrc holding only that major number on one line, for example 22. 3. Confirm the version is 22 or newer, because tests run TypeScript files directly. 4. If it is older than 22, stop and report it instead of editing anything.
Check:  LOOK: open .nvmrc and run node -v; both show the same major number.
Expect: The two major numbers match and are at least 22.
If stuck: Do not write the full version with the letter v; one plain number avoids needless mismatches later.

### P001.02  Install the packages from the lock file   [SOL] [T0]
Goal:   All listed packages are installed and the project type-checks with no errors.
Read:   package.json, tsconfig.json
Change: .gitignore
Do:     1. Create .gitignore with two lines, node_modules/ and out/, before any commit is made. 2. Run npm install once and read only the last ten lines of its output. 3. Run git status and confirm node_modules does not appear in the list. 4. Do not add, remove or upgrade any package.
Check:  npm run typecheck
Expect: exit code 0
If stuck: A download error usually comes from the network proxy; report the exact line and do not change package versions.

### P001.03  Make test:one run only the named test   [ASTRA] [T1]
Goal:   npm run test:one runs only real tests matching the name, counts only those, and fails when nothing matches.
Read:   tools/one.ts, package.json, docs/TESTING.md
Change: tools/one.ts, test/app/one.test.ts, package.json
Do:     1. Write the test "one: finds only files holding the name": call filesFor, and spawn one.ts with "rng: same seed" and an unknown name. 2. Export filesFor(name): core, golden, rules, app and test/slow test files whose text holds the name; run main only when called directly. 3. Drop result lines that only name a .test.ts file, and print pass and fail counts from the lines left. 4. Exit 1 when no real test ran; expect "# pass 1" for the rng name and exit 1 for the unknown one.
Check:  npm run test:one -- "one: finds only files"
Expect: 1 pass, 0 fail
If stuck: Delete NODE_TEST_CONTEXT from the spawned env, and build the unknown name from two strings so no file holds it.

### P001.04  Include app tests in npm test   [SOL] [T1]
Goal:   npm test runs the core, rules and app tests, never the golden test, and a test keeps it so.
Read:   package.json
Change: test/app/test-scripts.test.ts, package.json
Do:     1. Write the test "test-scripts: npm test covers app and rules" that reads package.json. 2. Assert the test script names test/core.test.ts, test/rules and test/app, and not golden. 3. Edit the test script only if one of those assertions fails.
Check:  npm run test:one -- "test-scripts: npm test covers"
Expect: 1 pass, 0 fail
If stuck: The script already has these parts; do not rewrite it or drop the rules folder.

### P001.05  Record typecheck and test times   [SOL] [T5]
Goal:   docs/BASELINE.md holds the measured time of the type check and the fast tests.
Read:   docs/TESTING.md
Change: docs/BASELINE.md
Do:     1. Create docs/BASELINE.md with the date, the Node version and a table: command, seconds, result. 2. Run time npm run typecheck and write the real seconds and result in one row. 3. Run time npm test and write the real seconds and test count in a second row. 4. Write measured numbers only; never copy the times from docs/TESTING.md.
Check:  LOOK: open docs/BASELINE.md; the table has two rows with seconds filled in.
Expect: Two rows, each with a command, a number of seconds and the word pass.
If stuck: Use the real time line, not user time, because several processes may run at once.

### P001.06  Record the golden replay time   [SOL] [T5]
Goal:   docs/BASELINE.md shows how long replaying all twenty missions takes on this machine.
Read:   docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run time npm run test:golden once and read only the summary lines. 2. Add one row with the command, the real seconds and pass or fail. 3. If it fails, stop and report; never re-record the golden file here. 4. Do not run it a second time to get a nicer number.
Check:  LOOK: open docs/BASELINE.md; a test:golden row shows seconds and pass.
Expect: A third row for test:golden with a measured time.
If stuck: A failure here means the rules differ from the recorded file, which only the owner of the rules should change.

### P001.07  Record the server test time   [SOL] [T5]
Goal:   docs/BASELINE.md shows the time and result of the database tests.
Read:   docs/BASELINE.md
Change: docs/BASELINE.md
Do:     1. Run time npm run test:server once and read only the summary lines. 2. Add one row with the command, the real seconds, the test count and pass or fail. 3. Note in one line that the database runs in memory and needs no account or network. 4. If it fails to start, copy the first error line into the report and stop.
Check:  LOOK: open docs/BASELINE.md; a test:server row shows five tests passing.
Expect: A fourth row for test:server with a measured time.
If stuck: A missing package error means npm install did not finish, so run that pocket again.

### P001.08  Record the build time and file size   [SOL] [T5]
Goal:   The build time and file size are written in the baseline.
Read:   docs/BASELINE.md, tools/build.ts
Change: docs/BASELINE.md
Do:     1. Run time npm run build and note the size in KB that it prints. 2. Add one row with the command, the real seconds and the size in KB. 3. Open out/sher-choti.html in a browser and report if no first screen draws. 4. Do not commit the out folder.
Check:  LOOK: open docs/BASELINE.md; a build row shows seconds and a size in KB.
Expect: The build row has a number of seconds and a number of KB.
If stuck: A black page usually means a script error, so read the browser console and report its first line.

### P001.09  Confirm AGENTS.md loads in a fresh session   [SOL] [T5]
Goal:   docs/BASELINE.md records honestly whether this session already had the house rules before opening AGENTS.md.
Read:   AGENTS.md
Change: docs/BASELINE.md
Do:     1. Before opening any file for this pocket, state how many pockets per turn and how many tries at a check. 2. Then open AGENTS.md and compare: the answers are one pocket and three tries. 3. Write one line in docs/BASELINE.md: AGENTS.md preloaded yes or no, with the date. 4. Write no if you had to read the file to answer, and report that to the owner.
Check:  LOOK: open docs/BASELINE.md; one line says AGENTS.md preloaded, with yes or no and a date.
Expect: The line is present with an honest yes or no.
If stuck: A no is a finding to report, not a failure to hide; the usual cause is a session started in another folder.

### P001.10  Check that the four skills are loadable   [SOL] [T0]
Goal:   A small script confirms that all four skill files have a name and a description.
Read:   .agents/skills/pocket-runner/SKILL.md
Change: tools/skills-check.ts, docs/BASELINE.md
Do:     1. Write tools/skills-check.ts that reads every .agents/skills/*/SKILL.md. 2. Require a front block with name equal to the folder name and a non-empty description. 3. Print each problem and exit 1, or print the count followed by skills OK. 4. Add one line to docs/BASELINE.md naming the four skills.
Check:  node tools/skills-check.ts
Expect: 4 skills OK
If stuck: The front block sits between two lines of three dashes; read only that part.

### P001.11  Write down that there are no git hooks   [SOL] [T5]
Goal:   The repository has no active git hooks and the conventions file says why.
Read:   docs/POCKET_PROTOCOL.md
Change: docs/CONVENTIONS.md
Do:     1. List .git/hooks and confirm every file there ends in .sample. 2. Create docs/CONVENTIONS.md with a Git hooks section stating there are none. 3. Give the reason in one sentence: each pocket runs its own check, so hooks would pay twice. 4. Do not install any hook tool or package.
Check:  LOOK: open docs/CONVENTIONS.md and list .git/hooks; the Git hooks section gives its reason and only .sample files exist.
Expect: The section says none with one reason, and every hook file ends in .sample.
If stuck: If a real hook exists, do not delete it; report its name to the owner first.

### P001.12  Set editor rules and check them   [SOL] [T1]
Goal:   A function finds tabs, Windows line endings and missing final newlines, and the editor rules are written down.
Read:   docs/CONVENTIONS.md, tsconfig.json
Change: docs/CONVENTIONS.md, tools/style-check.ts, test/app/style-check.test.ts
Do:     1. Write the test "style-check: finds faults" with one bad text per fault, one good text, and a read of the Editor heading. 2. Add an Editor section to docs/CONVENTIONS.md: two spaces, no tabs, LF, UTF-8, final newline. 3. Export findFaults(text) in tools/style-check.ts and add a main over src, test and tools. 4. Run the script once and report real faults without fixing files outside this pocket.
Check:  npm run test:one -- "style-check: finds faults"
Expect: 1 pass, 0 fail
If stuck: Splitting on the newline character keeps the carriage return, which is how you spot Windows endings.

### P001.13  Accept a correct pocket commit message   [SOL] [T1]
Goal:   A function says yes to a commit message written as pocket id, colon, title.
Read:   docs/POCKET_PROTOCOL.md
Change: tools/commit-check.ts, test/app/commit-check.test.ts
Do:     1. Write the test "commit-check: accepts a pocket title" using the message P014.07: Hit-test buttons. 2. Export checkMessage(text) returning a union: ok true, or ok false with a reason. 3. Accept P, three digits, dot, two digits, colon, space and a title. 4. Only the first line of the message is checked.
Check:  npm run test:one -- "commit-check: accepts"
Expect: 1 pass, 0 fail
If stuck: Escape the dot in the pattern, or any character will be accepted there.

### P001.14  Reject badly formed commit messages   [SOL] [T1]
Goal:   Messages with a missing id, an empty title or an overlong first line are refused with a reason.
Read:   tools/commit-check.ts
Change: tools/commit-check.ts, test/app/commit-check.test.ts
Do:     1. Write the test "commit-check: rejects bad messages" with a missing id, an empty title and 73 characters. 2. Return a different short reason for each of the three faults. 3. Allow the suffix golden re-recorded, followed by the reason, inside the title. 4. Keep the first line limit at 72 characters.
Check:  npm run test:one -- "commit-check: rejects"
Expect: 1 pass, 0 fail
If stuck: A title made only of spaces must count as empty, so trim before testing.

### P001.15  Run the commit check from the command line   [SOL] [T5]
Goal:   The script checks a message given as an argument or the latest commit, and fails loudly.
Read:   tools/commit-check.ts, docs/CONVENTIONS.md
Change: tools/commit-check.ts, docs/CONVENTIONS.md
Do:     1. Use the first argument as the message, else read the last subject with git log. 2. Print OK and exit 0, or print the reason and exit 1. 3. Run main only when the file is called directly, so the tests can import it. 4. Add a Commit messages section to docs/CONVENTIONS.md with one good example.
Check:  LOOK: run node tools/commit-check.ts with a good message, a bad one and none; open docs/CONVENTIONS.md for the Commit messages section.
Expect: OK, then a reason with exit 1, then a verdict on the latest commit, and the section has one example.
If stuck: In a repository with no commits git log fails, so catch that and print a plain reason.

### P001.16  Write the README quickstart   [SOL] [T5]
Goal:   README.md shows the four quickstart commands and the path of the built file.
Read:   docs/BASELINE.md, package.json
Change: README.md
Do:     1. Create README.md with one sentence saying what the game is. 2. Add a Quickstart with npm install, npm run typecheck, npm test and npm run build. 3. Say where the built file appears: out/sher-choti.html. 4. Link AGENTS.md and docs/POCKET_PROTOCOL.md for anyone changing code.
Check:  LOOK: open README.md; the Quickstart shows four commands and the built file path.
Expect: Four commands and the path are visible.
If stuck: Keep it under forty lines and use no real place, unit or operation names.

### P001.17  Verify the README on a clean copy   [SOL] [T5]
Goal:   Every quickstart command works in a fresh copy of the repository.
Read:   README.md
Change: README.md
Do:     1. Clone the committed repository into a new temporary folder. 2. Run the four quickstart commands there in order, reading only the last lines of each. 3. Fix any wrong command or missing step in README.md. 4. Add one line saying which Node version the steps were verified on.
Check:  LOOK: run the four README commands in the clone, then open README.md; each exits 0 and a verified-with-Node line is there.
Expect: Four exit codes of 0 and a line naming the Node version.
If stuck: Uncommitted files are not cloned, so commit earlier pockets before you test.

### P001.18  List every npm script in docs   [SOL] [T5]
Goal:   docs/COMMANDS.md explains each script in package.json with its cost and when to run it.
Read:   package.json, docs/BASELINE.md, AGENTS.md
Change: docs/COMMANDS.md
Do:     1. Create docs/COMMANDS.md with a table: script, what it does, seconds, when to run. 2. Add one row for every entry under scripts in package.json. 3. Take seconds from docs/BASELINE.md and write not measured where none exists. 4. Do not list commands that package.json does not have.
Check:  LOOK: open docs/COMMANDS.md beside package.json; every script has a row with what, seconds or not measured, and when.
Expect: The number of rows equals the number of scripts.
If stuck: test:all also runs the slow golden test, so say that clearly in its row.

### P001.19  Guard the command list with a test   [SOL] [T1]
Goal:   A test fails when a script is added to package.json without a line in the command list.
Read:   docs/COMMANDS.md, package.json
Change: test/app/commands.test.ts
Do:     1. Write the test "commands: every npm script is listed" that reads package.json and docs/COMMANDS.md. 2. For each script name, assert the doc has a table cell with that exact name in backticks. 3. Put the missing script name in the failure message. 4. Add backticks to the doc if a row lacks them.
Check:  npm run test:one -- "commands: every npm script"
Expect: 1 pass, 0 fail
If stuck: Match the whole name in backticks, or test would be satisfied by test:one.

### P001.20  Detect binary asset files   [SOL] [T1]
Goal:   Functions find any picture, sound or font file inside the folders they are given.
Read:   docs/CONVENTIONS.md
Change: tools/no-assets.ts, test/app/no-assets.test.ts
Do:     1. Write the test "no-assets: flags binary file names": check png, ttf and ts names, and findAssets on a temporary folder. 2. Export isAsset(path), true for png, jpg, mp3, ogg, wav and ttf. 3. Ignore upper or lower case in the extension. 4. Export findAssets(folders) that walks the folders and returns matching paths.
Check:  npm run test:one -- "no-assets: flags binary"
Expect: 1 pass, 0 fail
If stuck: Also treat jpeg as jpg, so a renamed picture cannot slip through.

### P001.21  Run the asset check on the repository   [SOL] [T1]
Goal:   The script passes on the repository today and exits 1 when a folder holds a media file.
Read:   tools/no-assets.ts, docs/COMMANDS.md
Change: tools/no-assets.ts, test/app/no-assets.test.ts, docs/COMMANDS.md
Do:     1. Write the test "no-assets: command fails on a planted file": spawn the script on a temporary folder, then with no argument. 2. Add a main that scans the folders given, or src and design when none are given. 3. Print each offending path and exit 1, or print no assets and exit 0. 4. Add one line about the script under a Tools heading in docs/COMMANDS.md.
Check:  npm run test:one -- "no-assets: command fails"
Expect: 1 pass, 0 fail
If stuck: Pictures under out are built by scripts and must not be checked.

### P001.22  Add the licence file   [SOL] [T5]
Goal:   A LICENSE file states that all rights are reserved and names no person.
Read:   README.md
Change: LICENSE, README.md
Do:     1. Create LICENSE saying: Copyright 2026, the owner of this repository, all rights reserved. 2. State that no copying or redistribution is allowed without written permission. 3. Note that packages in node_modules keep their own licences. 4. Add one Licence line to README.md pointing at the file.
Check:  LOOK: open LICENSE and README.md; all rights reserved, no personal name, and a Licence line pointing to LICENSE.
Expect: The file exists and the README points to it.
If stuck: Do not choose an open source licence; only the owner may give the code away.

### P001.23  Ignore Android build output and secrets   [SOL] [T5]
Goal:   Android build folders, key files and environment files can never be committed by mistake.
Read:   .gitignore, docs/RELEASE.md
Change: .gitignore
Do:     1. Add android/.gradle/, android/build/, android/app/build/ and android/local.properties. 2. Add .env and .env.*, but keep a .env.example allowed with an exclamation line. 3. Add *.keystore, *.jks and keystore.properties. 4. Run git check-ignore on .env and one keystore name and confirm both are ignored.
Check:  LOOK: run git check-ignore -v .env app.jks a.keystore keystore.properties android/local.properties android/.gradle/a android/build/a android/app/build/a
Expect: Eight lines of output, each naming a .gitignore rule.
If stuck: Do not ignore the whole android folder; its source files are committed in a later phase.

### P001.24  Verify which-tests on three sample diffs   [ASTRA] [T1]
Goal:   Three sample file lists give the expected checks, and an untracked core file in a repository with no commits is seen.
Read:   tools/which-tests.ts, docs/TESTING.md
Change: tools/which-tests.ts, test/app/which-tests.test.ts
Do:     1. Write tests "which-tests: three sample diffs" (core, web, server) and "which-tests: sees untracked files" (temporary git repo). 2. Export checksFor(files) returning the lines, and keep main for direct calls only. 3. Without arguments, also read git ls-files --others --exclude-standard, and cope with no HEAD. 4. Assert the golden line appears for the core samples only.
Check:  npm run test:one -- "which-tests: "
Expect: 2 pass, 0 fail
If stuck: git diff does not list new files; in the second test, spawn the script by its full path inside the temporary folder.

### P001.25  Phase gate: confirm phase 1 is complete   [SOL] [T2]
Goal:   Every success line in the phase 1 spec points at code or a test, and tasks.md says Converged.
Read:   specs/P001/spec.md, specs/P001/tasks.md, docs/TESTING.md
Change: specs/P001/tasks.md
Do:     1. Walk the success list in spec.md and point at the code or test that meets each line. 2. Append each piece of missing work as a new line at the end of tasks.md, never editing earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Which may print nothing after commits, so also pass it the files this phase changed, taken from the git log.

## Phase evidence

- README Quickstart passed in a clean local clone of `2a5dd7a` on Node.js v24.22.3. Install, typecheck, test and build each exited 0. Both offline files built.
- [Baseline](../../docs/BASELINE.md) records typecheck, test, golden, server and build times. [Commands](../../docs/COMMANDS.md) maps script names to use cases. Additional wall times on `705cccd` were 0.65 s for `test:one -- "rng: same seed"`, 0.32 s for `which -- src/core/rng.ts`, 0.71 s for `sim -- 1 1`, 4.47 s for `test:app` and 17.33 s for `test:all` (164 tests passed). These costs depend on inputs.
- `test/app/one.test.ts` verifies a single real named test and rejects an empty match. The named RNG run reported 1 pass and 0 failures.
- `node tools/no-assets.ts` found no media in src or design. `test/app/no-assets.test.ts` exercises both matching and nonmatching folders. The separate art directory holds the original mountain panorama.
- The optional style scan found a missing final newline in the supplied `test/golden.json`. The replay fixture is unchanged.
- `npm run gate` took 9.13 s. TypeScript and all 161 fast tests passed.
