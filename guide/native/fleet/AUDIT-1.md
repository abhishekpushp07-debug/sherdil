# First audit: the five phases that said 30 of 30

23 December 2026, on `14719f25`. Five auditors who had not written the code read all 150 pockets of N007, N009, N010, N011 and N012, compared each criterion with its proof and put 171 faults into `native/rules`, one at a time. A fault counts as survived only if the whole module stayed green.

| Phase | Faults | Caught | Wrong in play | Not or thinly proved |
|---|---|---|---|---|
| N007 | 49 | 46 | 0 | 3 thin tests |
| N009 | 31 | 23 | 1 | 3 |
| N010 | 30 | 22 | 2 | 5 |
| N011 | 22 | 15 | 0 | 4 |
| N012 | 39 | 33 | 0 | 3, and one departure from the card that is decision 70 now |

Wrong in play, each with its owner:

1. **N009.17** He draws the pistol only in the tick of his own last shot; later he stands with an empty rifle and a full pistol and does nothing. Decision 71, M04.
2. **N010.11** A round that goes wide reports its impact on a crate and never wears it, so his guns cannot shoot cover away. Decision 72, M04 with M03.
3. **N010.25** A foe who patches himself up beats a lethal hit of exactly his health in the same tick. M14.

These pockets count as built, not proved, until their owners send the repair. The thin tests are with M02, M04, M06 and M07. About a third of the survivors change nothing in play.
