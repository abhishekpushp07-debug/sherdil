# Phase 003 verification

Base `c239233`, integrated game source `fa394b0`. The changes read the existing v1 profile and use the existing campaign loadout and scoring rules. No changes to mission balance, save schema, golden fixtures or server.

| Acceptance | Evidence |
|---|---|
| Campaign and lifetime | P003.01–05. Eleven records tests cover campaign range, missing legacy history, rounding, extended play time, stable breakdown order and Endless availability. A browser profile with one win in 1,000 attempts showed <1%. |
| Journal and navigation | P003.06–10. Headless Chromium opened records via touch and keyboard. Inspected empty, legacy and large example histories. A locked mission stayed closed. Mission 20 returned to its originating chapter by touch. Escape returned from a briefing to the correct list. |
| Equipment and unlocks | P003.11–17. Eight unlock tests cover the core loadout, threshold crossings, duplicates and simultaneous unlocks. Verified the starter rifle, all seven weapons, three passives, four companions, one star short of a reward, and the completed collection. |
| Result accuracy | P003.18–23 and P003.26. Nine summary tests cover snapshots, raw scoring and records. At a 300-second deadline the on-time run earned the time star. A synthetic result one tick late displayed 5:00.03 and missed it, with unchanged whole-second persistence. Canvas fixtures distinguished first, improved, tied and weaker records and separate Endless comparisons. |
| Return and retry | P003.24. A browser loss recorded 60 kills and one run in 78 simulated seconds. Visiting records and retrying produced no extra write. A keyboard pilot won mission 1 on seed 1999 with three stars and 392 kills. Records showed a 100% win rate, gear showed the new LMG, and returning preserved the result. Next opened mission 2 without starting it. |
| Integration | P003.25. Type checking and build passed. All 94 tests under test/ passed, including the 20-mission replay. Journal and gear navigation passed 27 localized view checks for bounds and missing labels. Browsing preserved the save and left no pending animation frame. |

## Reproduction

Use Node 24 with `npm ci`. Run `npm run typecheck`, `npm run test:all` and `npm run build`. Open the generated HTML and follow Records → Chapters → Mission records → a playable mission. Return with Back or Escape, and inspect Gear → Milestones. Completing or failing a run should write once, before browsing results.

The 150,223-byte single-file build was exercised in headless Chromium with simulated input. Standalone fixtures covered states outside the browser run. No physical handset or server verification is claimed.
