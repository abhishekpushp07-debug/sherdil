# The pocket protocol

A pocket is one small job that ends in one check. There are 100 phases of 25 pockets. The whole plan is in `specs/`.

## What a pocket looks like
```
### P014.07  Hit-test buttons from the screen list            [SOL] [T1]
Goal:   A touch on a button's box runs its action; a touch elsewhere does nothing.
Read:   src/app/screens.ts, design/screens.json
Change: src/app/screens.ts, test/app/screens.test.ts
Do:     1. Write the test "screens: a touch inside a button returns its id". 2. Add hitTest(screen, x, y). 3. Buttons only; other kinds return null.
Check:  npm run test:one -- "screens: a touch inside"
Expect: 1 pass, 0 fail
If stuck: the y axis grows downward; boxes are x, y, w, h in 720 x 1280 space.
```

## The loop for one pocket
1. Read `AGENTS.md` if this is a new session (it is short).
2. Open the phase's `tasks.md`. Take the first line without a tick. Read its block and nothing else in that file.
3. Read the files under **Read** (never more than three). If a file is long, read only the function the pocket names.
4. Write down your assumptions in three lines.
5. If the pocket names a test, write the test first and watch it fail.
6. Make the change. Only files under **Change**.
7. Run the **Check**. Compare with **Expect**.
8. Pass: tick the line, commit as `P014.07: <title>`, report. Fail: fix and re-run, three tries at most, then write `BLOCKED.md` and stop.

## The end of a phase (pocket 25 is always the gate)
1. Run `npm run which` and run exactly what it prints.
2. Open the phase's `spec.md`. For each success criterion, point at the code or test that meets it.
3. Anything missing becomes a new line `Pnnn.26`, `Pnnn.27`... at the end of `tasks.md`. Do not edit earlier lines. This is the Spec Kit "converge" step.
4. When nothing is missing, write `Converged` and the date at the top of `tasks.md`.

## Budgets (the vigilance rules)
| Thing | Limit | If you would go over |
|---|---|---|
| Lines read for one pocket | 400 | read the named function, not the file |
| Files read | 3 + AGENTS.md | stop: the pocket is wrong or too big |
| Files changed | those listed | stop and report |
| Tries at the Check | 3 | BLOCKED.md |
| New dependencies | 0 unless the pocket says | stop and report |
| Slow checks (golden, sim) | only when the Check says | never "to be safe" |
| Pockets per session | one phase at most | start a fresh session for the next phase |

## YOU pockets
Some things only the owner can do: open an account, pay a fee, hold a key, play on his phone, ask a lawyer, press publish. For a YOU pocket: stop, and give him the steps in simple Hinglish, numbered, with the exact words he will see on screen. Do not continue past a YOU pocket until he says it is done.
