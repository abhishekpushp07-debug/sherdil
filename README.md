# Sherdil

Ek akela fauji, barf ka pahad, chaaro taraf se dushman. 20 mission + Endless Mode. Kahani kaalpanik hai (Operation Tilak).

A 2D survivor-arena game for phones. No engine, no image files, no sound files: TypeScript and the HTML5 canvas only.

## What is here
| Path | What |
|---|---|
| `books/` | Book 1 (Game Bible) and the one-file playable prototype |
| `src/core/` | the rules of the game: pure, seeded, tested |
| `src/render/`, `src/web/` | drawing and the prototype shell |
| `server/` | the database schema and its tests |
| `specs/` | the current phase and checked tasks |
| `docs/`, `AGENTS.md` | how the coding agent must work |
| `design/` | every table of the design as JSON |

## Try it
```
npm ci
npm run build        # writes out/sherdil.html : open it in any browser
npm test             # 20 rule tests, 3 s
npm run sim -- all 5 # the bot plays every mission
```

## For the coding agent
Read `AGENTS.md`. Then do the first unticked pocket in the lowest-numbered folder of `specs/`.
