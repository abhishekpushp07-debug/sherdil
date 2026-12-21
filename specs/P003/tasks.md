Converged 2026-12-21

# P003 Type contracts: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P003.01 [SOL] [T1] Report exported types without doc comments
- [x] P003.02 [SOL] [T0] Document the basic id types
- [x] P003.03 [SOL] [T0] Document weapon, passive and enemy shapes
- [x] P003.04 [SOL] [T0] Document the mission shapes
- [x] P003.05 [SOL] [T0] Document the live entity shapes
- [x] P003.06 [SOL] [T0] Document events and world state
- [x] P003.07 [ASTRA] [T1] Add the assertNever helper
- [x] P003.08 [ASTRA] [T1] Make weapon firing switch exhaustive
- [x] P003.09 [ASTRA] [T1] Make enemy brain switch exhaustive
- [x] P003.10 [ASTRA] [T1] Make goal update switch exhaustive
- [x] P003.11 [ASTRA] [T1] Make card choice switch exhaustive
- [x] P003.12 [SOL] [T5] Start the type test file
- [x] P003.13 [SOL] [T5] Add event and choice type cases
- [x] P003.14 [ASTRA] [T5] Make weapon definitions readonly
- [x] P003.15 [ASTRA] [T5] Make helper and enemy definitions readonly
- [x] P003.16 [ASTRA] [T5] Make goals and modifiers readonly (repaired)
- [x] P003.17 [ASTRA] [T5] Make wave and placement shapes readonly
- [x] P003.18 [ASTRA] [T5] Make MissionDef deeply readonly
- [x] P003.19 [ASTRA] [T3] Prove readonly changes left the rules unchanged
- [x] P003.20 [ASTRA] [T5] Narrow weapon count and pierce values
- [x] P003.21 [SOL] [T5] Record the plain numbers decision
- [x] P003.22 [SOL] [T1] List and guard the strict compiler flags
- [x] P003.23 [SOL] [T1] Find exports nobody uses
- [x] P003.24 [SOL] [T0] Remove the unused exports
- [x] P003.25 [SOL] [T2] Phase gate: confirm phase 3 is complete

### P003.01  Report exported types without doc comments   [SOL] [T1]
Goal:   A script lists every exported type in the types file that lacks a doc comment.
Read:   src/core/types.ts, docs/COMMANDS.md
Change: tools/doc-check.ts, test/app/doc-check.test.ts
Do:     1. Write the test "doc-check: lists a type without a comment" with two sample types. 2. Export missingDocs(text) returning names whose previous line is not a /** */ comment. 3. Add a main that prints the count and names for src/core/types.ts. 4. Exit 1 while any are missing, else print docs OK.
Check:  npm run test:one -- "doc-check: lists"
Expect: 1 pass, 0 fail
If stuck: A section heading comment with two slashes does not count as a doc comment.

### P003.02  Document the basic id types   [SOL] [T0]
Goal:   Each of these shapes has a one-line doc comment and the checker reports 33 left.
Read:   src/core/types.ts, docs/GLOSSARY.md
Change: src/core/types.ts
Do:     1. Add a /** */ comment directly above each of: Vec, Rect, WeaponId, PassiveId, SaathiKind, EnemyKind, ObstacleKind, PickupKind, Pattern, SpawnSide, BlastTag. 2. Say that screen and world units are pixels, with y growing downward. 3. Say what the shape holds and its unit where it has one, in one line. 4. Change no type, name or order.
Check:  node tools/doc-check.ts
Expect: the script reports 33 undocumented types
If stuck: A comment on the line above a section heading belongs to the wrong type, so place it below the heading.

### P003.03  Document weapon, passive and enemy shapes   [SOL] [T0]
Goal:   Each of these shapes has a one-line doc comment and the checker reports 27 left.
Read:   src/core/types.ts, docs/GLOSSARY.md
Change: src/core/types.ts
Do:     1. Add a /** */ comment directly above each of: WeaponLevel, WeaponDef, PassiveDef, SaathiDef, Attack, EnemyDef. 2. State that cooldown, fuse and aim are seconds. 3. Say what the shape holds and its unit where it has one, in one line. 4. Change no type, name or order.
Check:  node tools/doc-check.ts
Expect: the script reports 27 undocumented types
If stuck: Attack spans several lines, so the comment goes above its first line only.

### P003.04  Document the mission shapes   [SOL] [T0]
Goal:   Each of these shapes has a one-line doc comment and the checker reports 16 left.
Read:   src/core/types.ts, docs/GLOSSARY.md
Change: src/core/types.ts
Do:     1. Add a /** */ comment directly above each of: Objective, Modifiers, Wave, Placed, Obstacle, Box, Drop, Radio, Reward, MissionDef, Loadout. 2. Note that wave and drop times are seconds since mission start. 3. Say what the shape holds and its unit where it has one, in one line. 4. Change no type, name or order.
Check:  node tools/doc-check.ts
Expect: the script reports 16 undocumented types
If stuck: Explain par as the star targets, not as a score.

### P003.05  Document the live entity shapes   [SOL] [T0]
Goal:   Each of these shapes has a one-line doc comment and the checker reports 10 left.
Read:   src/core/types.ts, docs/GLOSSARY.md
Change: src/core/types.ts
Do:     1. Add a /** */ comment directly above each of: Player, Enemy, Shot, Blast, Saathi, Pickup. 2. State which timer fields count down to zero. 3. Say what the shape holds and its unit where it has one, in one line. 4. Change no type, name or order.
Check:  node tools/doc-check.ts
Expect: the script reports 10 undocumented types
If stuck: Read the field names carefully; reveal and tiranga are remaining seconds, not flags.

### P003.06  Document events and world state   [SOL] [T0]
Goal:   Each of these shapes has a one-line doc comment and the checker reports 0 left.
Read:   src/core/types.ts, docs/GLOSSARY.md
Change: src/core/types.ts
Do:     1. Add a /** */ comment directly above each of: Choice, GameEvent, Status, Goal, HurtBy, Stats, Timers, World, Input, RunResult. 2. Say that events are emptied at the start of each tick. 3. Say what the shape holds and its unit where it has one, in one line. 4. Change no type, name or order.
Check:  node tools/doc-check.ts
Expect: docs OK, with no names listed
If stuck: Input.pick is minus one when no card was tapped.

### P003.07  Add the assertNever helper   [ASTRA] [T1]
Goal:   A helper makes the compiler complain when a switch misses a union member.
Read:   src/core/geom.ts, test/core.test.ts
Change: src/core/assert.ts, test/app/assert.test.ts
Do:     1. Write the test "assert: assertNever throws with the value" using a cast bad value. 2. Create src/core/assert.ts exporting assertNever(x: never): never. 3. Make it throw an error that includes the value as JSON. 4. Keep the file free of imports.
Check:  npm run test:one -- "assert: assertNever throws"
Expect: 1 pass, 0 fail
If stuck: The test must pass a wrong value on purpose, so cast through unknown to never.

### P003.08  Make weapon firing switch exhaustive   [ASTRA] [T1]
Goal:   The switch in fire has a default case calling assertNever(def.pattern), so a missed case stops the type check.
Read:   src/core/combat.ts, src/core/assert.ts
Change: src/core/combat.ts, test/app/exhaustive.test.ts
Do:     1. Write the test "exhaustive: fire" reading src/core/combat.ts and requiring the text assertNever(def.pattern). 2. Find the switch on def.pattern inside fire and read only that function. 3. Add a default case that returns or calls assertNever(def.pattern); keep every break and number as it is. 4. Run npm run typecheck as well; it must exit 0.
Check:  npm run test:one -- "exhaustive: fire"
Expect: 1 pass, 0 fail
If stuck: Return the assertNever call, or the function still looks as if it can end without a value.

### P003.09  Make enemy brain switch exhaustive   [ASTRA] [T1]
Goal:   The switch in updateEnemies has a default case calling assertNever(a), so a missed case stops the type check.
Read:   src/core/foes.ts, src/core/assert.ts
Change: src/core/foes.ts, test/app/exhaustive.test.ts
Do:     1. Write the test "exhaustive: updateEnemies" reading src/core/foes.ts and requiring the text assertNever(a). 2. Find the switch on a.kind inside updateEnemies and read only that function. 3. Add a default case that returns or calls assertNever(a); keep every break and number as it is. 4. Run npm run typecheck as well; it must exit 0.
Check:  npm run test:one -- "exhaustive: updateEnemies"
Expect: 1 pass, 0 fail
If stuck: Narrowing works on the whole attack value a, so pass a rather than a.kind.

### P003.10  Make goal update switch exhaustive   [ASTRA] [T1]
Goal:   The switch in updateGoal has a default case calling assertNever(o), so a missed case stops the type check.
Read:   src/core/goals.ts, src/core/assert.ts
Change: src/core/goals.ts, test/app/exhaustive.test.ts
Do:     1. Write the test "exhaustive: updateGoal" reading src/core/goals.ts and requiring the text assertNever(o). 2. Find the switch on o.kind inside updateGoal and read only that function. 3. Add a default case that returns or calls assertNever(o); keep every break and number as it is. 4. Run npm run typecheck as well; it must exit 0.
Check:  npm run test:one -- "exhaustive: updateGoal"
Expect: 1 pass, 0 fail
If stuck: If TypeScript says o is not never, one goal kind is falling through without its own case label.

### P003.11  Make card choice switch exhaustive   [ASTRA] [T1]
Goal:   The switch in applyChoice has a default case calling assertNever(c), so a missed case stops the type check.
Read:   src/core/levelup.ts, src/core/assert.ts
Change: src/core/levelup.ts, test/app/exhaustive.test.ts
Do:     1. Write the test "exhaustive: applyChoice" reading src/core/levelup.ts and requiring the text assertNever(c). 2. Find the switch on c.kind inside applyChoice and read only that function. 3. Add a default case that returns or calls assertNever(c); keep every break and number as it is. 4. Run npm run typecheck as well; it must exit 0.
Check:  npm run test:one -- "exhaustive: applyChoice"
Expect: 1 pass, 0 fail
If stuck: If golden fails, one of the earlier switch edits lost a break, so compare them with git diff.

### P003.12  Start the type test file   [SOL] [T5]
Goal:   Wrong weapon, enemy and goal ids are proven to be compile errors.
Read:   src/core/types.ts
Change: test/types.test-d.ts
Do:     1. Create test/types.test-d.ts using only import type lines from src/core/types.ts. 2. Add a ts-expect-error case for an unknown weapon id and an unknown enemy kind. 3. Add a ts-expect-error case for a survive goal without seconds. 4. Add one valid value of each so the file also proves correct shapes compile.
Check:  LOOK: run npm run typecheck, then open test/types.test-d.ts; expect-error cases for bad weapon id, enemy kind and survive goal are there.
Expect: Exit code 0 and the three cases in the file.
If stuck: An unused ts-expect-error is itself an error, which proves the bad line was really accepted.

### P003.13  Add event and choice type cases   [SOL] [T5]
Goal:   Malformed events, malformed cards, unknown status words and a missed union case are all proven to be compile errors.
Read:   test/types.test-d.ts, src/core/types.ts, src/core/assert.ts
Change: test/types.test-d.ts
Do:     1. Add a ts-expect-error case for a fire event that has no weapon field at all. 2. Add one for a heal card carrying an id, and one for an unknown status. 3. Add a switch over Status that misses one value and expects the assertNever error. 4. Export the sample values so that the unused variable checks of the compiler stay quiet, then run the type check.
Check:  LOOK: run npm run typecheck, then open test/types.test-d.ts; cases for fire without weapon, heal with id, bad status and missed case are there.
Expect: Exit code 0 and the four cases in the file.
If stuck: Put each expect comment on the line directly above the line that errors, or it guards the wrong line and fails.

### P003.14  Make weapon definitions readonly   [ASTRA] [T5]
Goal:   Weapon tables cannot be changed by code after they are built.
Read:   src/core/types.ts, src/core/data/arsenal.ts, test/types.test-d.ts
Change: src/core/types.ts, test/types.test-d.ts
Do:     1. Add a ts-expect-error case that assigns to a weapon range. 2. Mark every field of WeaponDef and WeaponLevel as readonly. 3. Keep the levels list readonly. 4. Fix nothing by casting; report any place that writes to a weapon.
Check:  LOOK: run npm run typecheck, then open src/core/types.ts; every WeaponDef and WeaponLevel field is readonly, and the test file assigns a range.
Expect: Exit code 0, every field readonly, one expect-error case.
If stuck: The builder of levels may assemble a normal array first, which is still allowed.

### P003.15  Make helper and enemy definitions readonly   [ASTRA] [T5]
Goal:   Passive, saathi, enemy and attack tables cannot be changed after they are built.
Read:   src/core/types.ts, test/types.test-d.ts
Change: src/core/types.ts, test/types.test-d.ts
Do:     1. Add ts-expect-error cases assigning to an enemy hp and an attack damage. 2. Mark every field of PassiveDef, SaathiDef and EnemyDef as readonly. 3. Mark every field of each Attack member as readonly. 4. Report any write the compiler finds instead of casting it away.
Check:  LOOK: run npm run typecheck, then open src/core/types.ts; every PassiveDef, SaathiDef, EnemyDef and Attack field is readonly, with two expect-error cases.
Expect: Exit code 0, every field readonly, the cases present.
If stuck: Each member of the union needs its own readonly marks; one mark on the union does nothing.

### P003.16  Make goals and modifiers readonly   [ASTRA] [T5]
Goal:   Mission goals and weather settings cannot be changed during a run.
Read:   src/core/types.ts, test/types.test-d.ts
Change: src/core/types.ts, test/types.test-d.ts, test/app/navigation.test.ts
Do:     1. Add ts-expect-error cases assigning to a hold zone width and a night vision value. 2. Mark every Objective and Modifiers field readonly, including nested objects. 3. Use Readonly<Vec> and Readonly<Rect> here; leave Vec itself writable. 4. Report any write the compiler finds.
Check:  LOOK: run npm run typecheck, then open src/core/types.ts; every Objective and Modifiers field is readonly, with two expect-error cases.
Expect: Exit code 0, every field readonly, the cases present.
If stuck: Live positions use Vec and are written every tick, so Vec itself must stay mutable.

### P003.17  Make wave and placement shapes readonly   [ASTRA] [T5]
Goal:   Waves, placements, obstacles, boxes, drops, radio lines and rewards are read only.
Read:   src/core/types.ts, test/types.test-d.ts
Change: src/core/types.ts, test/types.test-d.ts
Do:     1. Add ts-expect-error cases assigning to a wave batch and an obstacle radius. 2. Mark every field of Wave, Placed, Obstacle, Box, Drop, Radio and Reward readonly. 3. Wrap their positions in Readonly<Vec>. 4. Keep all type names as they are.
Check:  LOOK: run npm run typecheck, then open src/core/types.ts; every field of the seven named types is readonly, with two expect-error cases.
Expect: Exit code 0, every field readonly, the cases present.
If stuck: A readonly position can still be passed to a function that takes Vec, so check that spawn copies it.

### P003.18  Make MissionDef deeply readonly   [ASTRA] [T5]
Goal:   No part of a mission record can be assigned to, at any depth.
Read:   src/core/types.ts, src/core/data/missions.ts, test/types.test-d.ts
Change: src/core/types.ts, test/types.test-d.ts
Do:     1. Add ts-expect-error cases for size.w, par.kills, scale.hp and start.x. 2. Mark each MissionDef field readonly, including the nested size, scale and par objects. 3. Make Loadout fields readonly too. 4. Fix no data values; report any writer the compiler finds.
Check:  LOOK: run npm run typecheck, then open src/core/types.ts; MissionDef, its nested objects and Loadout are readonly, with four expect-error cases.
Expect: Exit code 0 and four cases in test/types.test-d.ts.
If stuck: The mission builder may collect parts in normal arrays and hand them over at the end, which still compiles.

### P003.19  Prove readonly changes left the rules unchanged   [ASTRA] [T3]
Goal:   All twenty missions replay exactly as before the switch and readonly changes.
Read:   src/core/types.ts, src/core/sim.ts
Change: src/core/types.ts
Do:     1. Search src, tools and test for casts that remove readonly and list them. 2. Fix any cast that was added in this phase at its type, not at its use. 3. Run the type check, then the golden replay once. 4. Do not re-record the golden file.
Check:  npm run test:golden
Expect: 1 pass, 0 fail
If stuck: World.m points at the shared mission record, so a test that writes to it now fails to compile.

### P003.20  Narrow weapon count and pierce values   [ASTRA] [T5]
Goal:   A weapon level with an unsupported shot count or pierce value cannot compile.
Read:   src/core/types.ts, src/core/data/arsenal.ts, test/types.test-d.ts
Change: src/core/types.ts, src/core/data/arsenal.ts, test/types.test-d.ts
Do:     1. Add ts-expect-error cases for a count of 15 and a pierce of 4. 2. Define Count as 1 to 14 and Pierce as 0, 1, 2, 3 or 99. 3. In levels, find each rounded number in a constant list and throw with must if absent. 4. Keep damage, cooldown and area as numbers.
Check:  LOOK: run npm run typecheck, then open the two source files; Count and Pierce types are used, levels calls must, and two expect-error cases exist.
Expect: Exit code 0, the narrow types and both cases.
If stuck: Find the value in an as const list, which returns the narrow type without any cast.

### P003.21  Record the plain numbers decision   [SOL] [T5]
Goal:   docs/DECISIONS.md says that seconds and pixels are plain numbers and why.
Read:   src/core/types.ts, docs/ARCHITECTURE.md
Change: docs/DECISIONS.md
Do:     1. Create docs/DECISIONS.md with a dated entry titled Units are plain numbers. 2. State the decision: no branded Seconds or Pixels types. 3. Give two reasons: less code, and field comments already state units. 4. Say what would reopen it: a real bug from mixing units.
Check:  LOOK: open docs/DECISIONS.md; an entry titled Units are plain numbers is visible.
Expect: One entry with a decision, two reasons and a reopening rule.
If stuck: Keep the entry under ten lines.

### P003.22  List and guard the strict compiler flags   [SOL] [T1]
Goal:   The strict flags are written in the docs and a test fails if one is turned off.
Read:   tsconfig.json, docs/DECISIONS.md
Change: docs/DECISIONS.md, test/app/tsconfig.test.ts
Do:     1. Write the test "tsconfig: every documented strict flag is on". 2. Add a Strict flags section listing each strict flag from tsconfig.json in backticks. 3. In the test, read that section and require each listed flag to be true. 4. Require at least seven flags, so an emptied list also fails.
Check:  npm run test:one -- "tsconfig: every documented"
Expect: 1 pass, 0 fail
If stuck: Flags such as noEmit are not strictness flags and should stay off the list.

### P003.23  Find exports nobody uses   [SOL] [T1]
Goal:   A script lists exported names that no other source, test or tool file imports.
Read:   tsconfig.json, docs/COMMANDS.md
Change: tools/unused-exports.ts, test/app/unused-exports.test.ts, docs/COMMANDS.md
Do:     1. Write the test "unused-exports: finds an unused name" with two sample files as text. 2. Export findUnused(files) that compares exported names with imported names. 3. Treat a star import as using every name of that file. 4. Add a main that prints each file and name, plus a docs row.
Check:  npm run test:one -- "unused-exports: finds"
Expect: 1 pass, 0 fail
If stuck: Tools and tests count as users, and script entry files export nothing that needs a user.

### P003.24  Remove the unused exports   [SOL] [T0]
Goal:   The unused export script prints no unused exports.
Read:   tools/unused-exports.ts, src/web/audio.ts, src/render/draw.ts
Change: tools/unused-exports.ts, src/web/audio.ts, src/render/draw.ts
Do:     1. Run the script and compare its list with the names in these two files. 2. In audio and draw, drop only the export word from names used inside their own file. 3. Keep an allow list in the script for names later work imports: lerp, rndInt and core types. 4. Put every other leftover name on that allow list with a reason, then run npm run typecheck.
Check:  node tools/unused-exports.ts
Expect: no unused exports
If stuck: Do not delete a function body; most of these names are still called inside their own file.

### P003.25  Phase gate: confirm phase 3 is complete   [SOL] [T2]
Goal:   Every success line in the phase 3 spec points at code or a test, and tasks.md says Converged.
Read:   specs/P003/spec.md, specs/P003/tasks.md, docs/TESTING.md
Change: specs/P003/tasks.md
Do:     1. Walk the success list in spec.md and point at the code or test that meets each line. 2. Append each piece of missing work as a new line at the end of tasks.md, never editing earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Which may print nothing after commits, so also pass it the files this phase changed, taken from the git log.

## Phase evidence

- `node tools/doc-check.ts` reports docs OK for all exported shapes in `src/core/types.ts`, including Count and Pierce.
- The negative examples in `test/types.test-d.ts` make TypeScript flag a missing constraint. `npm run typecheck` passed with the documented errors and required branches. `test/app/exhaustive.test.ts` covers each named dispatch point.
- Mission definitions, weapon levels, modifiers, nested placement records and loadout arrays are read-only at compile time. Writable state remains on each world. The navigation fixture builds fresh weather records. Its 11 runtime tests passed. The audit found no cast stripping readonly. Existing array assertions in progress and the sprite tool concern fresh lists of keys.
- The P003.19 replay test matched all 20 previous fingerprints for seed 1999 without regenerating the fixture. The phase gate checks again after the range validation in P003.20.
