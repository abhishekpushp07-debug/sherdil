# Sherdil — "Sher Choti: Akela Fauji"

Ek akela fauji, barf ka pahad, chaaro taraf se dushman. 20 mission + Endless Mode. Kahani kaalpanik hai (Operation Tilak).

A 2D survivor-arena game for phones. No engine, no image files, no sound files: TypeScript and the HTML5 canvas only.

## What is here
| Path | What |
|---|---|
| `books/` | Book 1 (Game Bible), Book 2 (Code Book) and the one-file playable prototype |
| `src/core/` | the rules of the game: pure, seeded, tested |
| `src/render/`, `src/web/` | drawing and the prototype shell |
| `server/` | the database schema and its tests |
| `specs/` | the build plan: 100 phases of 25 pockets |
| `docs/`, `AGENTS.md` | how the coding agent must work |
| `design/` | every table of the design as JSON |

## Try it
```
npm install
npm run build        # writes out/sher-choti.html : open it in any browser
npm test             # 20 rule tests, 3 s
npm run sim -- all 5 # the bot plays every mission
```

## For the coding agent
Read `AGENTS.md`. Then do the first unticked pocket in the lowest-numbered folder of `specs/`.
