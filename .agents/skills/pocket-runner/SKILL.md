---
name: pocket-runner
description: Use at the start of every session in this repository: finds the next pocket of Plan 2 and runs the pocket loop.
---

# pocket-runner

Plan 1 (`specs/P...`) is closed. Work only in `specs/S001` to `specs/S100`.

1. Read `AGENTS.md`.
2. Find the lowest-numbered folder `specs/S...` whose `tasks.md` does not start with `Converged`. From phase S001 pocket 1 onward, `node tools/next-pocket.ts` names the pocket.
3. In it, take the first line beginning `- [ ]`. Read that pocket's block only.
4. Do it by the twelve rules of `AGENTS.md`: say your assumptions, write the named test first, change only the listed files (the five registers may always be added to), run only its Check.
5. Mode `MAX`: use the highest reasoning effort. Mode `STD`: normal effort. Mode `YOU`: stop and give the owner numbered steps in simple Hinglish; never do his part for him.
6. Pass: tick the line, commit as `S014.07: <title>`, report. Fail three times: write `specs/<phase>/BLOCKED.md` and stop.

## If the card is wrong
A weak check, a missing file or a wrong fact: repair the card by `docs/POCKET_PROTOCOL.md` (section "When the pocket itself is wrong"; it applies to S ids, with four files instead of three), log one line in `docs/REPAIRS.md`, then run the pocket. Never weaken a check. Never change a number in `design2/` to fit a card.
