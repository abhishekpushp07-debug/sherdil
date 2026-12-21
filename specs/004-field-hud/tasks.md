Converged 2026-12-21

# 004 • Field navigation and HUD

Read spec.md, the active row and relevant functions only. The navigation group owns src/render/navigation.ts, src/render/destination.ts and their tests in test/app/. The status group owns src/render/status.ts and test/app/status.test.ts. Run the focused named tests plus typecheck, using npm run build for visual changes. Visual rows can integrate via src/render/draw.ts, dedicated render modules, localized strings and the mirrored design table. Keep changes isolated in one commit per checked ID.

- [x] P004.01 [ASTRA] Navigation. Project a goal point into the current camera view, distinguish visible from offscreen, and intersect the direction with an inset cue rectangle. Check all edges, corners, zero vector and noncentral origins with npm run test:one -- "navigation: edge".
- [x] P004.02 [SOL] Navigation. Derive the active delivery target from goal.step. Test first, intermediate and finished routes.
- [x] P004.03 [SOL] Navigation. Route to the next rescue pickup or back to base according to the current carry state. Test both casualties, return and completion.
- [x] P004.04 [SOL] Navigation. Identify the nearest safe point inside a hold zone after leaving it. Test every side and already inside.
- [x] P004.05 [SOL] Navigation. Guide a climb toward the summit line without forcing a side route. Check camera scroll, visible finish and completed climb.
- [x] P004.06 [ASTRA] Navigation. Limit target guidance to designated mission objectives where location is already known. Check destroyed, inactive, ordinary and unseen units. Preserve night visibility.
- [x] P004.07 [ASTRA] Navigation. Resolve marker placement against the actual reserved HUD rectangles and narrow-map cameras. Check readability and non-overlap at corners.
- [x] P004.08 [SOL] Draw a compact direction cue and distinguish arrival, rescue and return symbols in render. Inspect cardinal and diagonal cases.
- [x] P004.09 [SOL] Connect the cue to drawWorld with no new frame loop or touch target. Check mission 2 startup and transition to a visible stop.
- [x] P004.10 [SOL] Status. Derive consistent remaining and elapsed clocks including the Endless sentinel and final second. Test exact boundaries and long survival.
- [x] P004.11 [SOL] Status. Show delivery progress with active stop number and remaining hold time. Test partially filled progress after leaving a stop.
- [x] P004.12 [SOL] Status. Distinguish approaching, lifting and returning with a casualty. Test carry changes and two sequential rescues.
- [x] P004.13 [SOL] Status. Show bridge leaks and the remaining grace period while outside. Check the exact failure boundary against goals.ts.
- [x] P004.14 [SOL] Status. Identify remaining fixed targets and boss shield state without exposing other enemies. Check destruction and shield transitions.
- [x] P004.15 [SOL] Status. Derive consistent summit distance for play and pause. Check near-zero and finished distances.
- [x] P004.16 [SOL] Render the objective strip with the checked status values and language-specific labels. Inspect all objective types in three languages.
- [x] P004.17 [SOL] Improve legibility of HP and level progress in the HUD. Check depleted, critical, full and capped bars at phone size.
- [x] P004.18 [SOL] Align timer, kill count and pause control without collisions, including the web button region in src/web/main.ts. Test pointer and keyboard pause.
- [x] P004.19 [SOL] Display remaining timed powers with readable numbers and distinguishable symbols. Inspect simultaneous effects and expiration.
- [x] P004.20 [SOL] Make the equipped weapon strip readable and localized at four slots. Check a full loadout and long localized names.
- [x] P004.21 [SOL] Wrap long radio lines inside the safe area. Inspect representative captions in each language and their expiry.
- [x] P004.22 [SOL] Keep the joystick, active objective and bottom HUD legible together during drags. Check a captured edge drag and release in the browser.
- [x] P004.23 [ASTRA] Reuse status values on pause in src/web/main.ts. Check paused delivery, hold and Endless clocks retain exact progress and no stale controls.
- [x] P004.24 [ASTRA] Verify repeated HUD draws leave world state, RNG and input unchanged with a focused integration test. Check no queued frames while paused or choosing.
- [x] P004.25 [ASTRA] Check the phase acceptance criteria, record receipts, and choose the next unblocked work. No changes to mission tuning or replay fixtures.
- [x] P004.26 [ASTRA] Keep captions clear of the soldier and rescue base when missions start near the bottom. Verify cue and drag clearance with both caption positions and the transition between them.
