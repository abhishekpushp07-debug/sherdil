# Sher Choti: Akela Fauji — rules for the coding agent

You are finishing a 2D phone game. The rules of the game already work and are tested. Your job is the rest, one pocket at a time.

## The ten rules
1. **One pocket per turn.** Open `specs/<phase>/tasks.md`, find the first unticked pocket, do only that.
2. **Read little.** Read this file, the pocket's own block, and at most the 3 files it lists under Read. Never open the PDFs. Never read a whole folder.
3. **Change little.** Touch only the files listed under Change. If you need another file, stop and say so.
4. **Say your assumptions** in three lines or fewer before you edit. If the pocket disagrees with the code you see, stop and report; do not improvise.
5. **Run only the pocket's Check.** One command. `npm run which` tells you the cheapest checks for the files you changed; never run more than that.
6. **Three tries.** If the Check fails three times, stop and write `specs/<phase>/BLOCKED.md` with what you saw. If the pocket card itself is wrong (weak check, missing file, wrong fact), repair the card first by the rule in `docs/POCKET_PROTOCOL.md` and log it in `docs/REPAIRS.md`.
7. **Simplicity first.** Minimum code. Strict TypeScript, discriminated unions, no classes, no `any`, no new dependency without a pocket that says so.
8. **The core is pure.** Nothing under `src/core` may import from outside it, or use `Math.random`, `Date`, the DOM or the network.
9. **Izzat.** Never add a real name, a civilian target, a religious or national marker on an enemy, or blood on our own soldiers. See `docs/IZZAT.md`.
10. **Report.** End with: files changed, the Check and its real output, and anything you noticed but did not touch.

Use a label followed by a number for every count, as in `Kills: 5`.

## Commands
| Command | Cost | When |
|---|---|---|
| `npm run typecheck` | 2 s | every pocket that changes a `.ts` file |
| `npm run test:one -- "<name>"` | 1 s | the one test a pocket names |
| `npm test` | 3 s | end of a phase, or when a file under `src/core` changed |
| `npm run test:golden` | 10 s | only when a file under `src/core` changed |
| `npm run sim -- <id|all> 10` | 5-90 s | only when mission numbers changed |
| `npm run sweep` | varies | balance phase gates and release only |
| `npm run test:server` | 3 s | only when a file under `server/` changed |
| `npm run build` | 1 s | when `src/render`, `src/app` or `src/web` changed |
| `npm run which` | 0 s | any time: prints the list above for your changed files |
| `npm run gate` | as printed | pocket 25 of every phase: runs that list, then checks `tasks.md` is ticked and Converged |

## Who does a pocket
`SOL` = the cheaper model. `ASTRA` = GPT-6.3 Astra. `YOU` = the owner: stop, and tell him in Hinglish exactly what to do.
