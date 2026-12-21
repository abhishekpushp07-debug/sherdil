Converged 2026-12-21

# 003 • Personal records and unlocks

Read spec.md and the matching row. The first row in each group specifies the module and tests for that group. Typecheck TypeScript changes. Run the named suite for changed logic, or build and inspect the affected screen for visual work. UI integration may touch src/web/main.ts and localized rows in src/core/data/strings.ts and design/data.json. Work in independent commits, preserving the saved profile and simulation.

- [x] P003.01 [SOL] Derive campaign progress for the record book in src/app/records.ts from src/app/progress.ts and src/app/save.ts. Add test/app/records.test.ts. Check empty, legacy, full and out-of-range star keys with npm run test:one -- "records: campaign".
- [x] P003.02 [SOL] Derive lifetime counts and an honest win percentage in records. Test no attempts, mixed runs and rounding.
- [x] P003.03 [SOL] Format lifetime play duration in records. Test below a minute, hour boundaries and multi-day counters.
- [x] P003.04 [SOL] Derive the per-kind breakdown in stable game order in records. Test ties, zeros and all tracked kinds.
- [x] P003.05 [SOL] Separate Endless records and locked state in records. Check previous progress, no attempt and time over one hour.
- [x] P003.06 [SOL] Add local record-book entry and back navigation to main and src/render/records.ts. Check keyboard and touch.
- [x] P003.07 [SOL] Draw the lifetime and campaign overview in the records screen. Inspect an empty profile and a veteran.
- [x] P003.08 [SOL] Add the breakdown screen with localized enemy names in the records screen. Check all kinds and large counts.
- [x] P003.09 [SOL] Show chapter progression and Endless personal times separately in the records screen. Inspect all three languages.
- [x] P003.10 [SOL] Add mission record inspection in the records screen. Preserve the caller when leaving and prevent a locked start.
- [x] P003.11 [ASTRA] Derive available equipment via loadoutFor in src/app/unlocks.ts and test/app/unlocks.test.ts. Verify starting and advanced profiles match the core exactly.
- [x] P003.12 [SOL] Identify the next star milestone and remaining stars in unlocks. Check all exact boundaries and max state.
- [x] P003.13 [ASTRA] Compare before and after loadouts in unlocks. Exclude repeats and show simultaneous first-clear and star unlocks.
- [x] P003.14 [SOL] Detect the first Endless unlock independently from equipment in unlocks. Test mission 10 win, replay and loss.
- [x] P003.15 [SOL] Show earned weapon cards in src/render/collection.ts from existing localized rows. Verify all owned entries.
- [x] P003.16 [SOL] Show earned passives and companions in collection. Verify long text and empty sections.
- [x] P003.17 [SOL] Display how far the next star reward is in collection. Check zero, near and complete states.
- [x] P003.18 [ASTRA] Capture a single result snapshot in main and src/app/summary.ts before recording progress. Test repeated reads and no second settlement in test/app/summary.test.ts.
- [x] P003.19 [ASTRA] Resolve bonus conditions in summary from the existing briefing criteria. Check equality, fractional values and a defeat against the core.
- [x] P003.20 [SOL] Present individual star results in src/render/summary.ts. Check success, loss and Endless.
- [x] P003.21 [SOL] Show newly unlocked items in summary, preserving retry and next actions. Inspect simultaneous rewards.
- [x] P003.22 [SOL] Distinguish a first record from an improved result in summary. Check ties and unplayed missions.
- [x] P003.23 [SOL] Show the difference between the current and best Endless run in summary. Check positive and negative deltas.
- [x] P003.24 [SOL] Add a direct path from results to the record book and back. Verify state survives the round trip without extra writes.
- [x] P003.25 [ASTRA] Verify the integrated phase against spec.md. Record changed-file checks, browser evidence and any remaining gaps.
- [x] P003.26 [ASTRA] Close the time display gap in app/summary, web/report and render/summary. Show sub-second results and actual damage against the goals. Preserve existing whole-second save values. Check par and one tick late in the summary test and rendered result.
