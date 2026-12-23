# The Chowki 7 night runner

It plays whole nights with the pilots and prints what the enemies did. It is for measuring only and never goes into a branch.

    git worktree add --detach /tmp/night <commit>
    ./setup.sh /tmp/night        # or: ./setup.sh /tmp/night B
    SPY_RULE=A SPY_LEVELS=JAWAN ./run.sh /tmp/night 101 120 /tmp/A.txt
    python3 scripts/one.py JAWAN /tmp/A.txt

The commit must hold c7ab3580 (decision 58). Seeds 101 to 120 are the 20 varied starts of every table; do not change them.

| Variable | Meaning |
|---|---|
| `SPY_VARY` | set (run.sh does it): pause, place and first silence vary with the seed. `SPY_VARY= ./run.sh` plays M19's pilots as they are |
| `SPY_LEVELS`, `SPY_ONLY` | levels and players, separated by spaces |
| `SPY_RULE` | `A` as it is, `B` with the trial of `patches/heard58.py` |
| `SPY_LOG`, `SPY_TRACE` | every shot, hit and state (L lines); every attacker each half second (T lines) |

- **Players:** `open`, `follows` ("knows the map, slow hands"), `shelf` and `tank` are M19's and play the whole night. `yard`, `staysUp`, `shelfPlayer`, `varies`, `waits`, `bursts`, `moves`, `rises` and `charges` stop when the defence is held.
- **`rises` is the repaired `moves`.** `moves` stays crouched behind the wall after his walk and fires at nobody. Do not quote it.
- **A new pilot** (the two honest beginners) needs three edits in `Spy.kt`: a name and number in `SEE`, his plan beside `newPlayer`, and his number in the `setOf(8, 10, 11, 12)` of players who play to the end.
- **Lines:** first the night, then E end, F lying flat, D devices, V first sight, N flanks, rushes and grenades, H what a shot told, R enemy rounds, M how each attacker died.
- **`runner/ShotTwins.kt`** checks that enemies do not cheat when he shoots. `scripts/honest.sh` ran it.

`patches/heard.py` is for a base without c7ab3580. The `old-base` patch, `muzzle.py` and `place.py` belong to the first tables on 6f708a55. The scripts other than `one.py` hold the paths of my own checkouts and show what I ran.

| Result files | Base |
|---|---|
| col1J to col4J, openfix, openvar, mv3 | 6f708a55 with our patches, four columns and the pilot in the open |
| abA, abB (RJ: Rangroot and Jawan, S: Sherdil), c3A, c3M | 50f46b419. A as it is, B the trial, M decision 58 alone |
| m58 | 50f46b419 with c7ab3580 itself, equal to c3M in all 30 nights |
| sqA | f61b5e348 with c7ab3580, column A |
| twA, twB, twS, twMut | no cheating, on 50f46b419. twMut cheats on purpose |
