# Sherdil — "Sher Choti: Akela Fauji"

Ek akela fauji, barf ka pahad, chaaro taraf se dushman. 20 mission + Endless Mode. Kahani kaalpanik hai (Operation Tilak).

A 2D survivor-arena game for phones. No engine, no image files, no sound files: TypeScript and the HTML5 canvas only.

## What is here
| Path | What |
|---|---|
| `books/` | Book 1 (Game Bible, 1,200 pages), Book 2 (Code Book, 1,200 pages) and the one-file playable prototype |
| `src/core/` | the rules of the game: pure, seeded, tested |
| `src/render/`, `src/web/` | drawing and the prototype shell |
| `server/` | the database schema and its tests |
| `specs/` | the build plan: 100 phases of 25 pockets (2,500 pockets) |
| `docs/`, `AGENTS.md`, `.agents/skills/` | how the coding agent must work |
| `docs/bible/` | the Game Bible's facts in small files the agent can read: one per weapon, enemy and mission |
| `docs/review/` | three independent reviews of sampled pockets, as written by the reviewer |
| `design/` | every table of the design as JSON |

## Try it
```
npm install
npm run build        # writes out/sher-choti.html : open it in any browser
npm test             # 24 fast tests, about 4 s
npm run test:golden  # replays all 20 missions against their recorded fingerprints
npm run sim -- all 5 # the test player plays every mission
```

## For the coding agent
Read `AGENTS.md`. Then do the first unticked pocket in the lowest-numbered folder of `specs/`. Stop after its check.

Pockets by who does them: 2,139 for the cheaper model, 294 for GPT-6.3 Astra, 67 for the owner.
Checks by price: 23 x T0, 1,735 x T1, 146 x T2, 9 x T3, 17 x T4, 570 x T5.

## How far to trust the plan (22 Dec 2026)
- **Measured:** type-check clean; 24 + 1 + 5 tests pass; the test player wins 178 of 200 runs across the 20 missions (mission 20: 3 of 10); `specs/` holds 2,500 pockets, each with a check line.
- **Measured:** three independent reviews of 72 sampled pockets each (none repeated). Pass / minor / fail: 26 / 17 / 29, then 34 / 27 / 11, then 32 / 29 / 11. The flaws found each time were repaired across the plan; the repairs after the third review were not reviewed again.
- **Inferred:** about one pocket in seven still has a real flaw. `docs/POCKET_PROTOCOL.md` ("When the pocket itself is wrong") tells the agent how to repair a card and log it in `docs/REPAIRS.md`.
- **Not proven:** no pocket has been executed; no person has played the game; it has not run on a phone.
