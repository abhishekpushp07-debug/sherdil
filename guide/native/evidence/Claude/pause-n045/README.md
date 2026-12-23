# Where M20 stopped (N044, N045)

Nothing in this folder is part of the build.

- `drafts.patch`: drafts of tests for N045.14, .15, .16 and .17 to .20. Never compiled or run. The pause at low health exists already (`ease()` in N027), only the proof through `FirstNight` is missing.
- `breaker-tests.patch`: 8 finished tests of the breaker, 5 for N044.16 and .24 and 3 for N045.02 and .03. Green at edf797c53. They only have to be applied and run.

## The breaker's counts at edf797c53

| Pocket | Made | Caught | Survived | Of those, caught by the patch |
|---|---|---|---|---|
| N044.16 | 47 | 38 | 9 | 5 |
| N044.24 | 16 | 14 | 2 | 2 |
| N045.02 | 17 | 15 | 2 | 2 |
| N045.03 | 16 | 15 | 1 | 1 |

Four of .16 are open, and no fault of the game was found: the first retry after starting over leads into the old night (caught at a7693ee19 by `LossDeathBreakerTest`, not run again), events stay after a retry (`LossRetryBreakerTest` has a case, it was not in the run), `resume` without a sitting begins a fresh one, and `records` takes any scenario id.
Not begun: N045.04 to .07, .10, .27 and .28.

## Next steps, in order

1. Apply `breaker-tests.patch`. Then N044.16 and .24, N045.02 and .03 can be proved, once the four open ones of .16 are settled.
2. N045.08: each man accounts for one gun. The failing case comes first, see its row in `N045.md`.
3. Finish the drafts, then .11 and the tools for .22, .24 and .26. For .11 no loot stream was found: all supplies are authored.
4. N044.27: count only the shots after the attack begins.
5. On the night that N039 calls balanced: the one measurement with `:n045:defeats` (causes, whether the advice would have saved him, retries at low health), N044.28, and N045.01, .09, .12, .13, .21, .23, .25, .29 and .30. A new reason for a man who dies beside cover without ducking is shown only if it is always true and its advice clearly helps.
