Converged 2026-12-21

# 002 • Mission briefings and field guide

Use the acceptance criteria in spec.md. The path in each row defines scope. Typecheck changed TypeScript. Check app modules with their named node --test test/app/<module>.test.ts suite. For UI use npm run build and inspect the affected path in the browser. UI rows may add localized keys in src/core/data/strings.ts and mirror them in design/data.json. Never modify simulation data. Isolate parallel work in separate worktrees.

- [x] P002.01 Fix package.json test:one. Select one app and one core test by name.
- [x] P002.02 Include nested suites in package.json and expose test:app. Verify app discovery.
- [x] P002.03 Teach tools/which-tests.ts to include untracked sources and affected app checks. Test routing without weakening any existing gate.
- [x] P002.04 Document real game controls, build and available test commands in README.md. Verify references.
- [x] P002.05 Derive a safe selected mission in src/app/briefing.ts and tests. Include past records, exclude locked and invalid missions.
- [x] P002.06 Match star goals to the actual scoring rules in briefing. Test speed versus kills and Endless.
- [x] P002.07 Expose objective details and hazard identifiers in briefing. Check all mission types.
- [x] P002.08 Route mission selection through a briefing in src/web/main.ts. Check start, back, next and retry semantics.
- [x] P002.09 Display localized star conditions in src/render/briefing.ts and main. Check a clock, a kill target and Endless.
- [x] P002.10 Show relevant hazards and objective details in the briefing. Check long labels across languages.
- [x] P002.11 Show earned stars, personal records and Endless best in the briefing. Inspect new and returning profiles.
- [x] P002.12 Draw the movement and auto-fire diagram in src/render/training.ts. Inspect the canvas.
- [x] P002.13 Show josh and the level bar in training. Inspect the changed illustration.
- [x] P002.14 Illustrate cover against enemy fire in training. Inspect the sight lines.
- [x] P002.15 Draw a red warning and escape direction in training. Inspect the route.
- [x] P002.16 Add a localized, navigable field guide to main and render. Check all four pages and return to the briefing.
- [x] P002.17 Mark a completed guide once and show an invitation on first use in main. Check cancellation and reload.
- [x] P002.18 Show keyboard equivalents in the guide in main and render. Check switching between touch and keyboard.
- [x] P002.19 Make the guide reachable from pause in main. Check returning keeps the run paused.
- [x] P002.20 Fit real mission coordinates to the briefing panel in src/app/map.ts and tests. Check all aspect ratios.
- [x] P002.21 Draw terrain from mission geometry in src/render/map.ts and integrate into the briefing. Inspect wide and tall terrain.
- [x] P002.22 Plot the start and objective markers in map and tests. Check the supported objective variants.
- [x] P002.23 Add a localized map legend and distinct marker shapes in render. Inspect legibility in three languages.
- [x] P002.24 Explain the active mission goal during pause in main and render. Check campaign, Endless and resume.
- [x] P002.25 Verify the integrated phase, record evidence for each acceptance criterion and identify the next open work.
- [x] P002.26 Correct the Endless HUD in src/render/draw.ts. Check elapsed time against a fixed-duration mission without touching simulation time limits.
