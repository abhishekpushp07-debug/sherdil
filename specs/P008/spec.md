# P008 Crowd speed

## Why
A crowd of enemies and shots must not make a cheap phone stutter. This phase speeds up only what the numbers ask for, and proves the game plays exactly as before.

## Stories
1. As a player on a slow phone, I want big fights to stay smooth so that I can dodge in time.
2. As the owner, I want every speed change proved to leave the game unchanged so that I do not retest missions.
3. As the owner, I want useless changes removed so that the code stays small.

## Success
- The stress case with 220 enemies and 300 shots is under the 4 ms limit, or the shortfall is written down.
- Every mission plays exactly as recorded before this phase.
- Each speed change has before and after numbers.
- Every change kept gains at least 10 percent.

## Not in this phase
- Do not change any rule, number or random draw.
- Do not re-record the golden file.
- Do not speed up drawing or sound.
