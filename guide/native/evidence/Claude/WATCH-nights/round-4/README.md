# Round 4: the cheat check, the split of the flanks, and a player that is not tested

For measuring only; never part of a branch. The scripts hold the paths of my own checkouts.

| Folder in runner/ and patch | Base | State |
|---|---|---|
| cheat2 | 4993ec45a | finished runs |
| m62 | 10f276c14 | NOT COMPILED YET, no result. Beginner with a reaction of 0.35 to 0.7 s, who can answer the heal hint, forgets a device, or lays none; log of the men who break off (lines K0, K, Q) |

To install one: a detached worktree of the base, delete the tests of n039 except Pilots.kt (in m62 also Yard.kt and Walks.kt), apply patches/NAME.patch, then copy the files of runner/NAME: Probe.kt and Cheat.kt to n021 senses, Glimpse.kt to n023 fight, PressProbe.kt and Audit.kt to n024 pressure, the rest to the tests of n039. This was not tried from this folder alone. The patch of cheat2 also replaces HonestTest.kt of n024 by a counting copy.

- `scripts/ch.sh FROM TO OUT` plays nights in cheat2 with the twins and the audit; `TW=` before it plays without them. SPY_LEVELS and SPY_ONLY choose levels and players.
- `CHEAT=NAME` plants a cheat: kept, dash, moveup, shots, blur, flank, look, push, throw, heal, aim. `CHEAT=crowdfix` does not plant one but takes the soldier out of Crowd.kt when he is 3 m away or more. `chall2.sh` ran the eleven.
- `scripts/runs.py FILE` splits the runs round the soldier (G lines).
- `scripts/stock.sh` ran the unchanged tests of the repository in a clean checkout.

Results: ch-NAME are nights with a planted cheat, ho-NAME the tests of n024 and n026 with it, none is without one, runs is the flanks.

Missing: everything on 10f276c14; a check that catches a man who knows that the soldier is healing (the planted cheat heal is not caught); blind fire by the soldier.
