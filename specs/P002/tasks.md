Converged 2026-12-21

# P002 Specs and the constitution: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P002.01 [ASTRA] [T1] Flag the type any in source text
- [x] P002.02 [ASTRA] [T1] Ignore comments and strings when checking
- [x] P002.03 [SOL] [T1] Flag classes and enums
- [x] P002.04 [ASTRA] [T1] Flag random numbers and dates in core
- [x] P002.05 [ASTRA] [T1] Refuse imports that leave the core
- [x] P002.06 [SOL] [T1] Run the checker over the whole source
- [x] P002.07 [SOL] [T0] Wire the checker into npm run check
- [x] P002.08 [SOL] [T1] Suggest npm run check for source changes (repaired)
- [x] P002.09 [SOL] [T5] Create the spec template
- [x] P002.10 [SOL] [T5] Create the tasks template
- [x] P002.11 [SOL] [T1] Find the first unticked pocket block
- [x] P002.12 [SOL] [T0] Print the next pocket from the specs folder
- [x] P002.13 [SOL] [T1] Tick a pocket in a task file
- [x] P002.14 [SOL] [T1] Refuse to tick out of order
- [x] P002.15 [SOL] [T1] Tick from the command line
- [x] P002.16 [SOL] [T1] Count done and blocked pockets
- [x] P002.17 [SOL] [T1] List checks run in the phase report
- [x] P002.18 [SOL] [T5] Write the BLOCKED.md template
- [x] P002.19 [SOL] [T5] Write the converge checklist template
- [x] P002.20 [SOL] [T5] Write the glossary of game words
- [x] P002.21 [SOL] [T5] Add builder words to the glossary
- [x] P002.22 [SOL] [T1] Lint the format of one task file
- [x] P002.23 [SOL] [T1] Make the linter name each fault
- [x] P002.24 [SOL] [T0] Lint all one hundred phases
- [x] P002.25 [SOL] [T2] Phase gate: confirm phase 2 is complete

### P002.01  Flag the type any in source text   [ASTRA] [T1]
Goal:   A function reports each line where the type any is used in a source file.
Read:   AGENTS.md, docs/ARCHITECTURE.md
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: flags any type" with three short bad snippets and one good one. 2. Export checkSource(path, text) returning a list of path, line number and rule name. 3. Flag any used after a colon, after as, or inside angle brackets. 4. Keep it text based, with no new package.
Check:  npm run test:one -- "constitution: flags any"
Expect: 1 pass, 0 fail
If stuck: The ordinary English word any must not be flagged, so match only the three type positions.

### P002.02  Ignore comments and strings when checking   [ASTRA] [T1]
Goal:   Banned words inside comments and quoted text no longer count as faults.
Read:   tools/constitution-check.ts
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: ignores comments and strings", with banned words in both and in one template placeholder that must be reported. 2. Blank out line comments, block comments and quoted text before matching rules. 3. Keep every newline, so reported line numbers stay right. 4. Keep the code inside backtick placeholders visible to the rules.
Check:  npm run test:one -- "constitution: ignores comments"
Expect: 1 pass, 0 fail
If stuck: A double slash inside a quoted address is not a comment, so remove strings and comments in one pass.

### P002.03  Flag classes and enums   [SOL] [T1]
Goal:   The checker reports any class or enum declaration.
Read:   tools/constitution-check.ts
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: flags class and enum" with exported, abstract and const forms. 2. Add a class rule for a declaration that starts a statement. 3. Add an enum rule that also catches const enum and declare enum. 4. Keep property names that merely contain these words allowed.
Check:  npm run test:one -- "constitution: flags class"
Expect: 1 pass, 0 fail
If stuck: Require a space and a capital or name after the keyword, so a field called className passes.

### P002.04  Flag random numbers and dates in core   [ASTRA] [T1]
Goal:   Math.random and Date are refused under src/core and allowed elsewhere.
Read:   tools/constitution-check.ts, src/core/rng.ts
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: core has no random or Date" with one core and one web path. 2. Add the two rules only when the path starts with src/core/. 3. Match Date as a whole word, so update and validate pass. 4. Name each rule so the output says which one broke.
Check:  npm run test:one -- "constitution: core has no random"
Expect: 1 pass, 0 fail
If stuck: The comment at the top of the random number file mentions both words and must not be flagged.

### P002.05  Refuse imports that leave the core   [ASTRA] [T1]
Goal:   A core file that imports anything outside src/core is reported.
Read:   tools/constitution-check.ts, docs/ARCHITECTURE.md
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: core imports stay inside core" with three good and two bad imports. 2. Read import paths before strings are blanked, and resolve each against the file folder. 3. Report package imports and any resolved path outside src/core/. 4. Include type imports and re-exports in the same rule.
Check:  npm run test:one -- "constitution: core imports stay"
Expect: 1 pass, 0 fail
If stuck: A file in src/core/data may import from one folder up, which is still inside core.

### P002.06  Run the checker over the whole source   [SOL] [T1]
Goal:   The script lists faults from every .ts file under a folder, exits 1 on any, and reports src as OK.
Read:   tools/constitution-check.ts, docs/COMMANDS.md
Change: tools/constitution-check.ts, test/app/constitution.test.ts, docs/COMMANDS.md
Do:     1. Write the test "constitution: scan fails on a planted fault": spawn the script on a temporary folder, then with no argument. 2. Add a main that walks every .ts file under the given folder, or src. 3. Print path, line and rule and exit 1, else print constitution OK and exit 0. 4. Add one row for the script under Tools in docs/COMMANDS.md.
Check:  npm run test:one -- "constitution: scan fails"
Expect: 1 pass, 0 fail
If stuck: Run main only when the file is called directly; report real faults in src without fixing them.

### P002.07  Wire the checker into npm run check   [SOL] [T0]
Goal:   npm run check type-checks the project and then enforces the constitution.
Read:   package.json, docs/COMMANDS.md
Change: package.json, docs/COMMANDS.md
Do:     1. Add the script check: npm run typecheck, then node tools/constitution-check.ts. 2. Join them with two ampersands so the first failure stops the run. 3. Add a check row to docs/COMMANDS.md with its measured seconds. 4. Run the command list test to confirm the row is present.
Check:  npm run check
Expect: constitution OK and exit code 0
If stuck: The command list test fails if the script name in the doc lacks backticks.

### P002.08  Suggest npm run check for source changes   [SOL] [T1]
Goal:   npm run which prints npm run check whenever a source file changed.
Read:   tools/which-tests.ts, test/app/which-tests.test.ts
Change: tools/which-tests.ts, test/app/which-tests.test.ts, test/tools/which-tests.test.ts
Do:     1. Write the test "which-tests: source change asks for check" using one app file. 2. When a changed file starts with src/ and ends in .ts, print npm run check. 3. Drop the separate typecheck line in that case, since check already runs it. 4. Update the earlier three-sample test to match the new lines, so all which-tests tests pass.
Check:  npm run test:one -- "which-tests: "
Expect: 3 pass, 0 fail
If stuck: Changes under test or tools only still need the typecheck line.

### P002.09  Create the spec template   [SOL] [T5]
Goal:   A new phase spec can be started by copying one short file.
Read:   specs/P002/spec.md
Change: specs/_template/spec.md
Do:     1. Create specs/_template/spec.md with a title line holding the phase number and name. 2. Add headings Why, Stories, Success and Not in this phase, spelled as in the phase 2 spec. 3. Under each heading write one line saying what goes there. 4. Ask for three stories and three to five measurable success lines.
Check:  LOOK: open specs/_template/spec.md; four headings Why, Stories, Success and Not in this phase are visible.
Expect: The template shows the four headings with one hint line each.
If stuck: Copy the heading spelling from the existing spec exactly, so that later tools can find them.

### P002.10  Create the tasks template   [SOL] [T5]
Goal:   A new task file can be started with one correctly shaped sample pocket.
Read:   docs/POCKET_PROTOCOL.md, specs/P002/tasks.md
Change: specs/_template/tasks.md
Do:     1. Create specs/_template/tasks.md in the same layout as the phase 2 task file. 2. Include one sample checklist line and its block with Goal, Read, Change, Do, Check and Expect. 3. Include If stuck, a tag and a tier in the sample block. 4. Use the id P000.01 so it can never be mistaken for real work.
Check:  LOOK: open specs/_template/tasks.md; one sample pocket P000.01 with a checklist line is visible.
Expect: The sample has the same field names as the phase 2 file.
If stuck: Do not copy a ticked line; the sample must start unticked.

### P002.11  Find the first unticked pocket block   [SOL] [T1]
Goal:   A function returns only the text block of the first unticked pocket in a task file.
Read:   specs/_template/tasks.md, docs/POCKET_PROTOCOL.md
Change: tools/next-pocket.ts, test/app/next-pocket.test.ts
Do:     1. Write the test "next-pocket: returns first unticked block" using a three-pocket sample string. 2. Export nextPocket(text) returning a block, or nothing when all are ticked. 3. Find the first line starting with dash, empty box, then take that pocket id. 4. Return only the block with that id, stopping before the next heading.
Check:  npm run test:one -- "next-pocket: returns first"
Expect: 1 pass, 0 fail
If stuck: The last block has no following heading, so end of file must also stop it.

### P002.12  Print the next pocket from the specs folder   [SOL] [T0]
Goal:   One command prints the first unticked pocket block of the first unfinished phase, and nothing else.
Read:   tools/next-pocket.ts, .agents/skills/pocket-runner/SKILL.md
Change: tools/next-pocket.ts
Do:     1. Walk specs folders whose name is P and three digits, in number order. 2. Skip a phase whose tasks.md starts with Converged. 3. Print the first unticked block, or print all phases done. 4. Accept an optional phase folder name to look in only that phase.
Check:  node tools/next-pocket.ts
Expect: One block starting with ### P002.12, and no other text.
If stuck: Sorting names as text works only because every number has three digits; ignore the template folder.

### P002.13  Tick a pocket in a task file   [SOL] [T1]
Goal:   A function marks one named pocket as done and changes nothing else.
Read:   specs/_template/tasks.md, tools/next-pocket.ts
Change: tools/tick.ts, test/app/tick.test.ts
Do:     1. Write the test "tick: ticks one pocket" comparing the whole file text before and after. 2. Export tick(text, id) returning a union: ok with new text, or a reason. 3. Replace only the empty box on that pocket line with a ticked box. 4. Return a reason for an unknown id or an already ticked one.
Check:  npm run test:one -- "tick: ticks one"
Expect: 1 pass, 0 fail
If stuck: Match the full id followed by a space, so that .01 never matches another number.

### P002.14  Refuse to tick out of order   [SOL] [T1]
Goal:   A pocket cannot be ticked while an earlier one in the same file is unticked.
Read:   tools/tick.ts, test/app/tick.test.ts
Change: tools/tick.ts, test/app/tick.test.ts
Do:     1. Write the test "tick: refuses when previous is unticked". 2. Before ticking, look at every checklist line above the requested one. 3. Refuse and name the first unticked id found there. 4. Allow the first pocket of a file and lines added after the gate.
Check:  npm run test:one -- "tick: refuses"
Expect: 1 pass, 0 fail
If stuck: Check all earlier lines, not only the one just before, or a gap could stay hidden.

### P002.15  Tick from the command line   [SOL] [T1]
Goal:   The command ticks a given pocket in its task file, or prints the refusal and exits 1.
Read:   tools/tick.ts
Change: tools/tick.ts, test/app/tick.test.ts, docs/COMMANDS.md
Do:     1. Write the test "tick: command ticks a copy": spawn the script on a temporary specs folder, one good id and one unknown. 2. Take an id and an optional specs folder; open that phase tasks.md. 3. Write the file only when tick returns ok; otherwise print the reason and exit 1. 4. Run main only when called directly, and add next-pocket and tick rows to docs/COMMANDS.md.
Check:  npm run test:one -- "tick: command ticks"
Expect: 1 pass, 0 fail
If stuck: Never tick a real pocket from the test; pass the temporary folder.

### P002.16  Count done and blocked pockets   [SOL] [T1]
Goal:   A function reports how many pockets of a phase are done, open and blocked.
Read:   tools/next-pocket.ts, specs/_template/tasks.md
Change: tools/phase-report.ts, test/app/phase-report.test.ts
Do:     1. Write the test "phase-report: counts done and blocked" with two ticked, one open and a blocked note. 2. Export report(tasksText, blockedText) returning done, open and blocked ids. 3. Treat a pocket as blocked when BLOCKED.md names its id and it is unticked. 4. An empty blocked text means nothing is blocked.
Check:  npm run test:one -- "phase-report: counts"
Expect: 1 pass, 0 fail
If stuck: A ticked pocket named in an old blocked note is done, not blocked.

### P002.17  List checks run in the phase report   [SOL] [T1]
Goal:   The report names each different check command used by the ticked pockets of a phase.
Read:   tools/phase-report.ts, specs/_template/tasks.md
Change: tools/phase-report.ts, test/app/phase-report.test.ts, docs/COMMANDS.md
Do:     1. Write the test "phase-report: lists checks of ticked pockets" with a repeated command. 2. Collect the Check line of each ticked block and count repeats. 3. Add a main that takes a phase folder name and prints done, open, blocked and checks. 4. Add the script to the Tools rows in docs/COMMANDS.md.
Check:  npm run test:one -- "phase-report: lists checks"
Expect: 1 pass, 0 fail
If stuck: LOOK and YOU checks are sentences, so group them under those two words.

### P002.18  Write the BLOCKED.md template   [SOL] [T5]
Goal:   A stuck builder has one short form that records everything the owner needs.
Read:   AGENTS.md, docs/POCKET_PROTOCOL.md
Change: specs/_template/BLOCKED.md
Do:     1. Create specs/_template/BLOCKED.md with headings for pocket id, check command and expected result. 2. Add a heading for what was seen in each of the three tries, five lines each. 3. Add one heading for the best guess at the cause. 4. Add one heading for the single question the owner or Astra must answer.
Check:  LOOK: open specs/_template/BLOCKED.md; headings for pocket id, check and expected, three tries, guess and question are visible.
Expect: The form shows the pocket id, the tries, the guess and the question.
If stuck: Keep it under twenty lines, so that filling it costs very little.

### P002.19  Write the converge checklist template   [SOL] [T5]
Goal:   The phase gate has a short checklist that can be copied into any phase.
Read:   docs/POCKET_PROTOCOL.md, docs/TESTING.md
Change: specs/_template/converge.md
Do:     1. Create specs/_template/converge.md with a box for running what npm run which prints. 2. Add a box for pointing each success line at code or a test. 3. Add a box for appending missing work as new lines only. 4. Add boxes for the Converged date and the phase report command.
Check:  LOOK: open specs/_template/converge.md; five unticked boxes are visible.
Expect: Five boxes, in the order the gate is done.
If stuck: Do not add checks that the protocol does not ask for.

### P002.20  Write the glossary of game words   [SOL] [T5]
Goal:   A one-page glossary explains the game words the builder will meet in pockets.
Read:   src/core/types.ts, src/core/data/strings.ts, docs/IZZAT.md
Change: docs/GLOSSARY.md
Do:     1. Create docs/GLOSSARY.md with a Game words table: word, plain meaning, code name. 2. Cover josh, gussa, tiranga, hawai, roshni, dawai, goli, saathi and the weapons. 3. Cover the eight enemy kinds and the seven goal kinds by their code names. 4. Take meanings only from the files read; never open the books.
Check:  LOOK: open docs/GLOSSARY.md; the Game words table has rows for all the named words, 7 weapons, 8 enemies and 7 goals.
Expect: A table with every id from the listed groups.
If stuck: Use no real place, unit or operation name in any meaning.

### P002.21  Add builder words to the glossary   [SOL] [T5]
Goal:   The glossary also explains the working words used in the plan.
Read:   docs/GLOSSARY.md, docs/POCKET_PROTOCOL.md, docs/TESTING.md
Change: docs/GLOSSARY.md
Do:     1. Add a Builder words table below the game words. 2. Explain pocket, phase, gate, tier, golden, fingerprint, sim, converge and blocked. 3. Explain the three tags SOL, ASTRA and YOU in one line each. 4. Keep every meaning to one plain sentence.
Check:  LOOK: open docs/GLOSSARY.md; the Builder words table has all nine words and the three tags.
Expect: Two tables, with one sentence per word.
If stuck: The owner reads this too, so avoid programming terms inside the meanings.

### P002.22  Lint the format of one task file   [SOL] [T1]
Goal:   A function accepts a well-formed task file.
Read:   specs/_template/tasks.md, specs/P002/tasks.md
Change: tools/spec-lint.ts, test/app/spec-lint.test.ts
Do:     1. Write the test "spec-lint: accepts a good file" that builds a 25 pocket sample in code. 2. Export lint(phase, text) returning a list of problems. 3. Require a checklist line and a block for each id from .01 to .25. 4. Require Goal, Read, Change, Do, Check, Expect, If stuck, a tag and a tier.
Check:  npm run test:one -- "spec-lint: accepts"
Expect: 1 pass, 0 fail
If stuck: Allow extra lines .26 and above, which phase gates may append.

### P002.23  Make the linter name each fault   [SOL] [T1]
Goal:   Broken task files produce one clear message per fault with the pocket id.
Read:   tools/spec-lint.ts
Change: tools/spec-lint.ts, test/app/spec-lint.test.ts
Do:     1. Write the test "spec-lint: names faults": missing field, repeated id, bad tag, line without block, block without line, four files. 2. Report a checklist line with no block, and a block with no line. 3. Report more than three Read files or more than three Change files. 4. Include the pocket id at the start of every message.
Check:  npm run test:one -- "spec-lint: names faults"
Expect: 1 pass, 0 fail
If stuck: A Read line may be empty for some pockets, which is not a fault.

### P002.24  Lint all one hundred phases   [SOL] [T0]
Goal:   One command checks every phase folder and says which files are badly formed.
Read:   tools/spec-lint.ts, docs/COMMANDS.md
Change: tools/spec-lint.ts, docs/COMMANDS.md
Do:     1. Loop over phases 1 to 100 and require spec.md and tasks.md in each. 2. Print each fault and exit 1, or print 100 phases OK. 3. Do not edit any spec file; report faults to the owner instead. 4. Add the script to the Tools rows in docs/COMMANDS.md.
Check:  node tools/spec-lint.ts
Expect: 100 phases OK
If stuck: If many files fail the same way, the linter is probably wrong, so compare with the phase 2 file.

### P002.25  Phase gate: confirm phase 2 is complete   [SOL] [T2]
Goal:   Every success line in the phase 2 spec points at code or a test, and tasks.md says Converged.
Read:   specs/P002/spec.md, specs/P002/tasks.md, docs/TESTING.md
Change: specs/P002/tasks.md
Do:     1. Walk the success list in spec.md and point at the code or test that meets each line. 2. Append each piece of missing work as a new line at the end of tasks.md, never editing earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Which may print nothing after commits, so also pass it the files this phase changed, taken from the git log.

## Phase evidence

- `npm run check` passed on the source tree. `test/app/constitution.test.ts` covers a planted fault with its path and line, forbidden types and declarations, nondeterministic core calls, and core imports.
- `node tools/next-pocket.ts` printed only the P002.12 block when checked at that step. The parser has a fixture in `test/app/next-pocket.test.ts`.
- `test/app/tick.test.ts` verifies ordering, rejected operations and an isolated command-line update. From P002.16 the real checklist used that tool.
- `node tools/spec-lint.ts` reported 100 phases OK. `test/app/spec-lint.test.ts` covers malformed cards. The scan checks structure, not whether every proposed change is valid.
