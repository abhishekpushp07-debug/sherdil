# Second audit: movement, senses, director, saving

23 December 2026, on `aa5f536e`. Four auditors who had not written the code read the pockets of N006, N021, N027 and N034, compared each criterion with its proof and put 138 faults into the code, one at a time. A second agent tried to refute what each of them found, with a test of its own. Of 16 findings one fell (N034.14: a real bandage was already saved and tested at every tick by then) and one lost a detail (N006.07: the crouch after a roll from prone is on its card).

| Phase | Faults | Caught | Wrong in play | Not or thinly proved |
|---|---|---|---|---|
| N006 | 38 | 32 | 1 | 1, and two rows that waited for nobody |
| N021 | 22 | 14 | 3 | 4 |
| N027 | 39 | 34 | 0 | 4, and one row that waited for nobody |
| N034 | 40 | 30 | 0 | 7 |

Wrong in play, each with its owner:

1. **N006.07** Prone beside low cover, one tap of Aad has him standing after 7 ticks instead of 18, and shooting after 17 instead of 28. Decision 85, M07.
2. **N021.06** A man who climbs over low cover is noticed as slowly as a crouched man at rest. M11.
3. **N021.16** A round from a suppressed gun makes a foe forget the exact place he heard, for an invented one up to 22 m off. M11.
4. **N021.17** A suppressed shot 6 m away makes a man only suspicious. Decision 84, M11.

These pockets count as built, not proved, until their owners send the repair.

What held best: the real first night was closed and opened again 86 times and came back the same each time.

For N034 the missing checks are small: the locks on `resume` and `chooseLevel`, the message when a newer game's save blocks saving, armour on a raised floor in an older save, and a touch that holds fire on going on. M18 has them. M01 (N006.17) and M17 (N027) have sent their missing tests already.
