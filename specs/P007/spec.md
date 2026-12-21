# P007 Performance baseline

## Why
Before anyone tries to make the game faster, we need to know how fast it is now. This phase gives numbers and a clear limit, so no money is spent speeding up what is already quick enough.

## Stories
1. As the owner, I want one command that shows rule speed so that slowdowns are seen early.
2. As the owner, I want a written yes or no on speed work so that I pay for it only when needed.
3. As a builder, I want to measure weapon strength so that balance talk rests on numbers.

## Success
- The time per tick is recorded for missions 1, 8, 18, 20 and ten minutes of Endless.
- Every recorded case is marked inside or outside the 4 ms limit.
- Damage per second is recorded for every weapon.
- The five slowest parts are written down.
- A clear decision about the next phase is written with its numbers.

## Not in this phase
- Do not speed up any code in this phase.
- Do not change any weapon or mission number.
