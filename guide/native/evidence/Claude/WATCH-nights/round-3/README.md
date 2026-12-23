# Round 3 of the Chowki 7 night runner

For measuring only; never part of a branch. Seeds 101 to 140, pause, place and first silence varied by seed.

| Folder in runner/ and patch | Base |
|---|---|
| mark | f88d9fbbb, the marker to the trench |
| next | 4993ec45a, sherdil-next with 59, 68, 69 |
| c68 | 3d32764e9 with 59 |
| a68 | 3d32764e9 with 59, 68 and 69 |

To install one: a detached worktree of the base, delete the tests of n039 except Pilots.kt (in mark also Yard.kt and Walks.kt), apply patches/NAME.patch, then copy the files of runner/NAME to n021 senses, n023 fight, n024 pressure and the tests of n039. The scripts hold the paths of my own checkouts.

- `scripts/quiet.sh TREE FROM TO OUT` plays the nights, with SPY_LEVELS and SPY_ONLY (players). SPY_NODEVICE=1 (mark only) keeps the devices from firing.
- `one.py LEVEL FILE` gives the flank table, `gaps.py LEVEL FILE` overlap and gaps, `cmp.py FILE` wins, `mk.py NAME` the beginners. deaths.py and why.py group by fixed ids and are right on Jawan only.
- Players new here: `ducks` (next, c68, a68), `oneFollows`, `oneStays` and `oneNever` (mark). `marks` is STAYS and `hut` is BELIEVES.
- HELD means that the defence was held; those players do not go on to the radio.
- Results: mk, mkno, one, never on mark; n-* on next; flat and do-* on Jawan with c68 and a68.
