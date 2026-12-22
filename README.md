# Sherdil

## Native Android edition

Start with the [native Kotlin and Filament guide](guide/native/README.md) or the [illustrated field guide](guide/native/Sherdil-Native.pdf). The first playable goal is **Pehli Raat at Chowki 7**, a single-player expedition through a fictional Kashmir-inspired valley on a ₹15,000 Android phone. Hardware and playtest results must come from the game.

| Work | Assignment |
|---|---|
| [Planning](guide/native/planning.csv) | 500 decisions, separate from implementation |
| [Codex](guide/native/CODEX.md) | 75 phases, 2,250 pockets, starting at N001.01 |
| [Claude](guide/native/CLAUDE.md) | 75 phases, 2,250 pockets, starting at N002.01 · [Claude handoff](guide/native/CLAUDE_HANDOFF.md) |

Run `python3 -B guide/native/queue.py --all` to see eligible work. Follow the [evidence rules](guide/native/QUEUE.md).

## Archived browser prototype

The rest of this page describes the earlier game. Its commands and completion records apply only to that version.

Ek akela fauji, barf ka pahad, chaaro taraf se dushman. 20 mission + Endless Mode. Kahani kaalpanik hai (Operation Tilak).

Sherdil is a survival game for phones. A perspective 3D camera follows an animated soldier through a fictional, Kashmir-inspired valley. The WebGL 2 view and the overhead alternative use the same missions, controls and local saves. The game and synthesized audio run from one offline HTML file.

The [3D build notes](docs/VALLEY.md) describe the opening camera move, the six cinematic story stills, character movement, snow and bridge missions. The [quality criteria](docs/QUALITY.md) track the evidence still needed for release.

See the [2,400-pocket build record](docs/BUILD-2400.md) for the exact revision, counts and verification limits.

## What is here

| Path | What |
|---|---|
| `books/` | Book 1 (Game Bible), Book 2 (Code Book) and the original one-file prototype |
| `src/core/` | the rules of the game: pure, seeded, tested |
| `src/app/`, `src/platform/` | player input, progression, and local saves |
| `src/render/`, `src/web/` | drawing, audio, and the browser shell |
| `server/` | the database schema and its tests |
| `specs/P001` through `specs/P100` | The Code Book's 2,500 original tasks |
| `docs/history/pre-codebook/` | Earlier work and evidence under a separate numbering system |
| `docs/bible/` and `docs/review/` | Short game references and sampled plan reviews |
| `art/valley/` | Original mountain panorama, six story stills and 20 location images embedded at build time |
| `docs/`, `AGENTS.md` | how the coding agent must work |
| `design/` | every table of the design as JSON |

## Quickstart

Use Node.js 24 and npm from the project root.
Verified on a clean clone with Node.js v24.22.3.

```sh
npm install
npm run typecheck
npm test
npm run build
```

Open `out/sherdil.html` in a modern browser. The built game runs offline. The build also writes the legacy path `out/sher-choti.html`. To switch views, pause the mission and choose **Switch to overhead view** or **Switch to 3D view**. The overhead view opens automatically if WebGL 2 is unavailable.

| Action | Touch or mouse | Keyboard |
|---|---|---|
| Inspect the sentry at Chowki | Tap the soldier, drag to turn, tap again to leave | I to inspect, A and D to turn, Escape to leave |
| Switch between the mission scene and its map | Tap the scene or the map | M |
| Check the hazards before starting | Tap Hazards | I |
| Move | Press and drag in the play area | Arrow keys or WASD |
| Change the field camera | Pause and choose among the three views | C switches between wide and close during play |
| Use menus | Tap or click a button | Tab or arrow keys to move focus, Enter or Space to activate |
| Pick an upgrade | Tap or click a card | 1, 2, or 3 |
| Pause or resume | Use the pause or resume button | Esc or P |

## Check changes

Run `npm run which` to see the recommended checks for local changes. To select files explicitly, use `npm run which -- src/app/save.ts`.

| Command | What it checks |
|---|---|
| `npm run typecheck` | TypeScript |
| `npm run test:one -- "keyboard directions"` | Named core or app tests matching a pattern |
| `npm run test:app` | Controls, progression, profiles, and local storage |
| `npm test` | Core rules, design tables and app tests |
| `npm run test:golden` | Recorded mission replays |
| `npm run test:all` | All suites under `test/`, including nested suites and golden replays |
| `npm run test:server` | Database tests |
| `npm run sim -- all 5` | Bot performance across all story missions over five seeds |

The commands `npm run which` and `npm run gate` select and run the relevant phase checks. See [testing](docs/TESTING.md) for their scope.

## For the coding agent

Read [AGENTS.md](AGENTS.md). Then do the first unticked pocket in the lowest-numbered unfinished `specs/Pnnn` folder. See [the pocket protocol](docs/POCKET_PROTOCOL.md) for verification and repairs.

## Code Book review history

The supplied plan originally assigned 2,139 tasks to Sol, 294 to Astra and 67 to the owner. Its three reviews sampled 72 different tasks each, with pass, minor and fail totals of 26/17/29, 34/27/11 and 32/29/11. The final repairs have not had another independent review. The original estimate of one remaining defect in seven tasks is an inference. Verify each card against current code.

At the upstream baseline the bot won 178 of 200 runs, including three of ten in mission 20. These figures describe the supplied baseline. Browser checks and automated pilots cannot establish physical phone performance or human enjoyment.

Licence — [All rights reserved](LICENSE).
