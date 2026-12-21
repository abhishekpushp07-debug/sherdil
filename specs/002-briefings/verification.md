# Phase 002 verification

Integrated source `ef7e1ee`, base `80ead90`. The original rules, mission definitions, saves, reference files and replay fingerprints remain unchanged.

| Acceptance | Evidence |
|---|---|
| Test discovery | P002.01–04. Named app and core patterns each selected one test. Missing and unmatched names failed. Two routing tests covered explicit paths and local Git state. |
| Briefing data and flow | P002.05–11. Five briefing tests. In Chromium, backing out preserved the profile. Checked time and kill conditions, bridge limits, hazard labels, earned stars and separate Endless records. |
| Guide | P002.12–19. Inspected four code-drawn diagrams. Touch and keyboard navigated the guide. Early cancellation retained the invitation. Replaying made no new write. From pause, finishing kept the clock frozen and deferred the write until exit. |
| Terrain and readability | P002.20–23. Six map tests covered fit, invalid dimensions and objective markers. Inspected delivery numbering and overlapping markers. Browser text bounds checked across 21 selections and four lessons in all three languages. |
| Live objective and timer | P002.24 and P002.26. Pause reflected supplies, bridge slips and survival time. The Endless HUD showed elapsed time instead of 5999:59. A fixed bridge clock still counted down. |
| Integration | P002.25. Typecheck and build passed. All 66 tests under test/ passed, including the 20-mission replay and nested suites. No server files changed. The built HTML was 132,906 bytes. |

## Browser journey

With an empty campaign, seed 1999, and a simulated clock, a keyboard pilot completed mission 1 in the built game. The record had three stars and 392 kills with one save write. Next Mission opened the delivery briefing without advancing its clock. Verification used headless Chromium with local HTML, simulated input and no physical phone.

To check this revision, run `npm ci`, `npm run typecheck`, `npm run test:all` and `npm run build`. Open the built game, skip or play the introduction, select a mission, view the guide and start play. Pause, revisit the guide and return. Play must remain paused until resumed.
