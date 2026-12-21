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

## When the code is ahead of the plan
The Kit keeps moving. If a pocket asks for something that already exists, do not rebuild it: write the pocket's test, see it pass, tick the pocket and say "already present" in the report.

## When the pocket itself is wrong
The plan was written before the code, by people who make mistakes. An independent review found pockets whose check proved less than the goal, pockets that left a needed file out, and pockets that named something that does not exist. When you meet one, do not guess and do not skip it. Repair the card first, in the open:

1. Say which of the three it is: **weak check**, **missing file**, or **wrong fact**.
2. Repair within these limits. Weak check: replace it with a stronger one of the same price or cheaper (a named test, or a LOOK that reads the thing the goal names). Missing file: add at most two files to Read or Change. Wrong fact: correct the fact from the code, which is the truth; if the mission, weapon or enemy record disagrees with the card, the record wins.
3. Never make a check weaker, never widen the goal, never change a number in `src/core/data/` to make a card true.
4. Write one line in `docs/REPAIRS.md`: `P014.07 | weak check | was: ... | now: ...`. Edit the pocket's line in `tasks.md` to match and add `(repaired)` at the end.
5. Then run the pocket as repaired. A repair does not count as one of the three tries.

If the repair would need more than this (a third file, a new dependency, a design decision, anything only the owner can settle), write `BLOCKED.md` and stop. More than three repairs in one phase is a sign the phase is wrong: finish the phase, then say so in the phase report.

## The end of a phase (pocket 25 is always the gate)
1. Do steps 2 to 4 first, then run `npm run gate`. It runs the cheapest checks for every file the phase changed (the list `npm run which` prints), stops at the first failure, and then checks that `tasks.md` has nothing unticked but the gate and starts with `Converged`.
2. Open the phase's `spec.md`. For each success criterion, point at the code or test that meets it.
3. Anything missing becomes a new line `Pnnn.26`, `Pnnn.27`... at the end of `tasks.md`. Do not edit earlier lines. This is the Spec Kit "converge" step.
4. When nothing is missing, write `Converged` and the date at the top of `tasks.md`.

## Budgets (the vigilance rules)
| Thing | Limit | If you would go over |
|---|---|---|
| Lines read for one pocket | 400 | read the named function, not the file |
| `design/data.json` | never opened | it is one very long line: read it from code with `JSON.parse`, or read `docs/bible/` |
| Files read | 3 + AGENTS.md | repair the card (see above) or stop |
| Files changed | those listed | repair the card (see above) or stop |
| Tries at the Check | 3 | BLOCKED.md |
| New dependencies | 0 unless the pocket says | stop and report |
| Slow checks (golden, sim) | only when the Check says | never "to be safe" |
| Pockets per session | one phase at most | start a fresh session for the next phase |

## YOU pockets
Some things only the owner can do: open an account, pay a fee, hold a key, play on his phone, ask a lawyer, press publish. For a YOU pocket: stop, and give him the steps in simple Hinglish, numbered, with the exact words he will see on screen. Do not continue past a YOU pocket until he says it is done.
