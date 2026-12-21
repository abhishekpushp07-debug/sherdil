Converged 2026-12-21

# 001 • Launch and offline play

Use the phase acceptance criteria in spec.md. Each row names the scope to read/change and the outcome to check. For TypeScript run typecheck. For app unit rows, use node --test test/app/<module>.test.ts with matching module name. Inspect visual rows in the built game. Integrate independent worktrees only after their own checks pass.

- [x] P001.01 Rename the product across package metadata, build, README, strings and design table. Check both HTML filenames, all languages and story names.
- [x] P001.02 Fit the web canvas to the viewport in tools/build.ts. Check phone and desktop aspect ratios and hit bounds.
- [x] P001.03 Define isolated v1 defaults per docs/SAVE_FORMAT.md in src/app/save.ts and its test.
- [x] P001.04 Migrate legacy and v0 profiles in save. Check saved choices and stars.
- [x] P001.05 Validate v1 and classify future saves in save. Check malformed values and round trips.
- [x] P001.06 Load with backup recovery in src/platform/storage.ts and storage tests. Check missing, corrupt and protected data.
- [x] P001.07 Write with backup and stale-write protection in storage. Check failed reads and writes.
- [x] P001.08 Connect the profile to src/web/main.ts and localized warnings. Check reload, future and denied storage.
- [x] P001.09 Draw a code-only mountain cover and tribute in src/render/cover.ts and main. Inspect the opening frame.
- [x] P001.10 Add sound, language and blood controls to the cover and main. Verify mute and preference persistence.
- [x] P001.11 Map the contained view in src/app/controls.ts and its test. Check letterbox and edges.
- [x] P001.12 Own a single joystick pointer in controls. Check radius, second pointer, cancel and reset.
- [x] P001.13 Normalize independent keyboard movement in controls. Check opposing keys, release and touch priority.
- [x] P001.14 Wire capture and input reset into main. Check multi-touch, cancellation and card choice isolation.
- [x] P001.15 Define mission availability and star totals in src/app/progress.ts and tests. Check campaign and Endless separately.
- [x] P001.16 Track best mission and Endless records in progress. Check losses and weaker replays.
- [x] P001.17 Accumulate completed run totals in progress. Check per-kind and cumulative counters.
- [x] P001.18 Connect run settlement and record display to main. Check one write per result and persisted bests.
- [x] P001.19 Add pause, resume and exit in main and strings. Check held inputs and abandoned runs.
- [x] P001.20 Suspend gameplay on visibility loss in main. Check return waits for explicit resume.
- [x] P001.21 Make the story replayable and skippable from main. Check first launch and returning paths.
- [x] P001.22 Improve mission selection in main and render. Inspect names, lock states and navigation at both ends.
- [x] P001.23 Enable keyboard operation of canvas buttons in main. Check focus, activation and repeated keys.
- [x] P001.24 Stop continuous frame work on static screens in main. Check redraw on input and return to play.
- [x] P001.25 Check the integrated phase against spec.md, record evidence and identify the next open phase.

Check paths are relative to the repository root. Interface text belongs in the shared strings table and its design mirror. Keep each code change in its own commit with its pocket ID.
