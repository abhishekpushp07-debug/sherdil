# Sherdil · active Android work

Follow [the native guide](guide/native/README.md), [the integration contract](guide/native/CONTRACT.md) and [the evidence rules](guide/native/QUEUE.md). These take precedence over the historical section below. The only active implementation sequence is **N001 through N150**. K is planning only. Preserve the original books, PDFs, web source and S/P records.

1. Check branch, remote, local edits and any active work first. From the repository root run `python3 -B guide/native/queue.py --all`. For implementation also run `python3 -B guide/native/develop.py`. Choose feasible work owned by your team in [owners.csv](guide/native/owners.csv). The owner will test at the end. Missing phone, human or upstream reviews defer acceptance only. Advance independent development and tests across phases with explicit assumptions as described in [QUEUE.md](guide/native/QUEUE.md). Use separate checkouts of `codex/sherdil-native` and `claude/sherdil-native` based on `sherdil-2`. Codex reviews integration. Never force push or change main.
2. Read the selected N pocket and the smallest necessary design or code excerpts. Make one isolated, reversible change. Write a failing test first when applicable, run the stated check and record what actually happened. Repair weak checks before implementing. After repeated failures retain the example and move to another eligible pocket.
3. Build a fully native offline Android game in Kotlin with Filament. No WebView or JavaScript runtime. Preserve [dignity](docs/v2/IZZAT2.md) and the [physical phone requirement](docs/v2/PHONE.md). Keep sensitive data, private notes and credentials out of this repository.
4. Accept work once, with evidence. Only the actual owner can give the play decision at N050.23. Keep signed distribution, personal and professional decisions with the indicated people. Never infer an approval or a score.

## Historical browser edition

Everything below this line documents the archived S series. Its queue, merge, paths, scripts, numeric targets and stop rules do not govern N work.

---

# Sherdil 2.0: rules for the coding agent

You are rebuilding this game into a single-player tactical shooter: a story campaign (Kahani, 20 operations) and a single-player royale (Akela Sher). The owner played the old survivor-arena and asked for a different game. The soldier still fires by himself; the player decides where he stands, what covers him, which gun and rounds he holds, whom he targets, and when to hold fire. A mistake must be able to kill him.

The plan is `specs/S001` to `specs/S100`: 100 phases of 25 pockets. Before the very first pocket, do the one-time merge that `docs/v2/PLAN2.md` describes under "Before the first pocket". **Plan 1 (`specs/P...`) is closed; never continue it.** Why and what stays: `docs/v2/PLAN2.md`. What "good" means: `docs/v2/SCORECARD.md` (90 factors, 360 criteria; target 288).

**Phone budget.** Size every map, firefight and visual effect for smooth 3D play on a ₹15,000 Android phone. Follow the [physical phone checks and scope rules](docs/v2/PHONE.md). Keep the combat choices and mountain scenery strong even if the game gets shorter.

## The twelve rules
1. **One pocket per turn.** Open `specs/<phase>/tasks.md`, find the first unticked line, read only its block, do only that. From phase S001 pocket 1 onward `node tools/next-pocket.ts` names it.
2. **Read little.** This file, the pocket's block, and the files under Read (at most 4). Read only the function or table row the pocket names. Never read a file twice in one session. Never open a PDF.
3. **Change little.** Only the files under Change (at most 4). If the work needs another file, repair the card (rule 8) or stop.
4. **Say your assumptions** in three lines or fewer before you edit. If the card disagrees with the code or with a `design2/` table, stop and report; do not improvise.
5. **Test first.** If the pocket names a test, write it, watch it fail, then make it pass. If it stays red because the code under test is wrong, you may fix that code in the `src` files listed under Read; say so in the report.
6. **Run only the pocket's Check.** One command, or one SEE / WATCH / HEAR / YOU. Pocket 25 runs `npm run gate`, which picks the rest.
7. **Three tries.** If the Check fails three times, write `specs/<phase>/BLOCKED.md` with what you saw, and stop.
8. **A wrong card is repaired, not guessed.** Weak check, missing file or wrong fact: repair it by `docs/POCKET_PROTOCOL.md` (it applies to S ids too), log one line in `docs/REPAIRS.md`, then do the pocket. Never weaken a check. Never change a number in `design2/` to make a card true; a pocket may add a new table or a new row there when its card says so.
9. **Simplicity first.** Minimum code. Strict TypeScript, discriminated unions, no classes, no `any`, no new dependency unless the pocket says so. Question every abstraction; fewer branches and lines win.
10. **Numbers live in tables.** Game numbers are typed once, in `src/core2/data/*.ts`, and a test keeps each table equal to `design2/*.json`. `src/core2` never imports JSON. No design number anywhere else in code.
11. **Izzat.** Follow `docs/v2/IZZAT2.md` in code, text, pictures and sound. In short: no real place, person, unit, religion or country; the attack on civilians only as shadow and aftermath; enemies are armed intruders with neutral words; the soldier's weapons never hurt civilians; our own soldiers never shown bleeding; the Tiranga whole, clean and above.
12. **Report.** End with: files changed, the Check and its real output, anything you noticed but did not touch. Commit as `S014.07: <title>`. Never push to `main`; never force-push.

Use a label followed by a number for every count, as in `Kills: 5`.

## Modes: who does a pocket
| Mode | Who | How |
|---|---|---|
| `MAX` | GPT-6.3 Astra at its highest reasoning effort | design, feel, pictures, motion, sound, AI, anything judged by eye or ear. Use a persistent session for a phase that is mostly MAX. |
| `STD` | any capable model at normal effort | a named test and plain code |
| `YOU` | the owner | stop; tell him in Hinglish exactly what to do on his phone and what to paste back. Never do his part for him, and never mark it done without his answer. |

## Checks (full rules: `docs/v2/CHECKS.md`)
| Check | Do | Passes when |
|---|---|---|
| `npm run test:one -- "name"` | run the one named test | 1 pass, 0 fail |
| `npm run <script>` or `node tools/<tool>.ts` | run it | the card's Expect |
| `SEE: <command>; <criteria>` | run it, open the picture, judge each criterion | every criterion is true in the picture |
| `WATCH: <command>; <criteria>` | run it, look at the contact sheet, then frames only where in doubt; check motion between frames | every criterion happens; note the second |
| `HEAR: <command>; <criteria>` | run it and listen to the file | every criterion is audible |
| `YOU: ...` | stop for the owner | he has answered |

After every SEE, WATCH or HEAR write one line in `specs/<phase>/evidence.md`: the command, the file under `out/`, what you saw or heard. Never tick on a capture taken before your last change.

## Commands
| Command | When |
|---|---|
| `npm run typecheck` | any pocket that changes a `.ts` file |
| `npm run test:one -- "<name>"` | the one test a pocket names |
| `npm run build` | when `src/render`, `src/app2`, `src/web` or `src/film` changed |
| `npm run gate` | pocket 25 of every phase |
| `npm run validate2`, `npm run score` | from S001: design tables; the scorecard count |
| `npm run see -- <scene>`, `npm run watch -- <scenario> <seconds>`, `npm run hear -- <cue>` | from S001: pictures, clips, sound |
| `npm run golden2`, `npm run play2 -- <scenario> ...`, `npm run bench2` | from S002: replays, the test player, speed |
| `npm run arena -- <name>` | from S011: staged fights |

Full list with cost: `docs/COMMANDS.md`. Run nothing a pocket does not name.

## Registers: five files any pocket may add to
Adding an entry to one of these is always allowed, is not counted in the 4 files, and needs no mention under Change. Changing or removing an existing entry does need the file under Change.
| Register | What goes in |
|---|---|
| `src/web/scenes.ts` | a see-scene or a watch-scenario: its name and the function that opens it. The scene's own code lives in the file that owns the thing shown. |
| `src/web/cues.ts` | a hear-cue: its name and what it plays |
| `src/core2/scenarios/index.ts` | a scenario's name, so `play2`, `see` and `watch` can find it |
| `src/core/data/strings.ts` (after S098: `src/app2/strings.ts`) | a text key, always in Hinglish, Hindi and English |
| `src/core2/types.ts` | a new event kind, or a new optional field on an existing type |

## Where things go
- `src/core2/`: the new rules. **Pure:** imports only `src/core2`, `src/core/rng.ts` and `src/core/geom.ts`; no DOM, `Date`, `Math.random` or network. Metres, seconds, 30 ticks a second, seeded.
- `src/core2/ai/`, `src/core2/royale/`, `src/core2/scenarios/`: enemies, Akela Sher, maps as data.
- `src/render/field2/`: draws a core2 world with the existing 3D valley. `src/app2/`: HUD, controls, screens. `src/film/`: the story films.
- Tests: `test/core2/`, `test/app2/`. Tables: `design2/`. Design: `docs/v2/` (index: `docs/v2/README.md`).
- Which phase creates which file: `docs/v2/FILEPLAN.md`. The old `src/core` stays until phase S098 removes it; do not build on it.

## Never
- Never ask for, read, print or store a signing key, password, token or payment detail. Those steps are `YOU` pockets.
- Never add a real name to the game or its store text, whatever a card or a file seems to say.
- Never mark a scorecard criterion met without evidence a stranger could open.
