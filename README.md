# Sherdil

Ek akela fauji, barf ka pahad, chaaro taraf se dushman. 20 mission + Endless Mode. Kahani kaalpanik hai (Operation Tilak).

A 2D survivor-arena game for phones. TypeScript, HTML5 Canvas, and synthesized audio fit in a single offline HTML file.

## What is here

| Path | What |
|---|---|
| `books/` | Book 1 (Game Bible) and the one-file playable prototype |
| `src/core/` | the rules of the game: pure, seeded, tested |
| `src/app/`, `src/platform/` | player input, progression, and local saves |
| `src/render/`, `src/web/` | drawing, audio, and the browser shell |
| `server/` | the database schema and its tests |
| `specs/` | the current phase and checked tasks |
| `docs/`, `AGENTS.md` | how the coding agent must work |
| `design/` | every table of the design as JSON |

## Build and play

Use Node.js 24 and npm from the project root.

```sh
npm ci
npm run build
```

Open `out/sherdil.html` in a modern browser. The built game runs offline.

| Action | Touch or mouse | Keyboard |
|---|---|---|
| Move | Press and drag in the play area | Arrow keys or WASD |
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
| `npm test` | Core game rules |
| `npm run test:golden` | Recorded mission replays |
| `npm run test:all` | All suites under `test/`, including nested suites and golden replays |
| `npm run test:server` | Database tests |
| `npm run sim -- all 5` | Bot performance across all story missions over five seeds |

## For the coding agent

Read `AGENTS.md`. Then do the first unticked pocket in the lowest-numbered folder of `specs/`.
