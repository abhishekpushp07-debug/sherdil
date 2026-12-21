# Phase 001 verification

Base `b51565b`, integrated source `b476f3f`. No rules, mission data, original references or golden fixtures changed.

| Acceptance | Evidence |
|---|---|
| Identity, languages, fit | P001.01–02 and P001.09–10. Inspected the built canvas in Chromium. The portrait view fit 360×800, 390×844, 720×1280 and 1280×720. All three languages retained the tribute and mission 10 kept its name. Muting survived reload and suppressed menu audio. |
| Profile and recovery | P001.03–08. Eight save tests and eleven storage tests. Browser checks covered legacy migration, backup restoration, denied storage, and preserving a version 99 record. |
| Movement, clocks and input | P001.11–14 and P001.19–20. Seven controls tests. Chromium touch events verified clamp, second-finger isolation and cancellation. Pause froze the clock. Simulated visibility loss and blur required resume. Leaving recorded no run. |
| Navigation and records | P001.15–18 and P001.21–23. Six progress tests. A seeded first-mission defeat saved exactly once after 78 game seconds with 60 kills and no stars. Played all six story panels, skipped and replayed, confirmed a lock, and entered mission 20 and Endless with a progressed fixture. Keyboard and touch journeys passed. |
| Idle cost | P001.24. Observed zero new animation callbacks during 300 ms samples on title, focus, story, missions and pause. A seeded first mission reached card choice, stopped requesting frames and resumed at level 2 on key 1. |
| Integration | P001.25. TypeScript passed. 20 core tests and 32 app tests passed. All 20 mission fingerprints matched seed 1999. Offline HTML builds matched each other and the exported translation table matched the source. |

## Reproduce

Use Node 24 and `npm ci`. Run `npm run typecheck`, `npm test`, `node --test "test/app/*.test.ts"`, `npm run test:golden` and `npm run build` at this revision. For menu checks, open the generated game, switch languages, then use Tab and Enter or tap. Start mission 1, pause with Escape or the pause icon, resume, and leave from pause. Inspect the saved run total before and after leaving.

Browser checks used a local response with the built HTML in headless Chromium. Touch, visibility and accelerated clocks were simulated. Physical devices and cross-tab atomicity are outside this evidence.
