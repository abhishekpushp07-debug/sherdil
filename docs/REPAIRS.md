# Repairs to pocket cards

One line per repaired pocket: `Pnnn.nn | weak check / missing file / wrong fact | was: ... | now: ...`

P001.03 | missing file | was: tools/one.ts and its test only | now: include package.json to point the installed script at the checked CLI after merging the 3D branch.

P002.08 | missing file | was: selector and one app suite | now: include test/tools/which-tests.test.ts to keep existing CLI expectations aligned with the combined source check.

P003.16 | missing file | was: types and type cases only | now: include test/app/navigation.test.ts to construct new mission fixtures instead of assigning to the fixed blizzard modifier.

P006.24 | missing file | was: selector and validation test only | now: include test/tools/which-tests.test.ts because its full list for a staged mission file must include validation.

P010.23 | missing file | was: the checker only | now: include src/web/valley.ts and src/platform/valleySurface.ts to move the 3D canvas, resize and accessibility APIs behind the platform boundary.

P012.12 | missing file | was: src/web/main.ts | now: include src/web/valley.ts to align the live WebGL canvas with the fitted HUD, including off-centre insets.

P012.17 | missing file | was: src/core/data/strings.ts, test/app/strings.test.ts | now: include design/data.json to keep the exported translation table in sync with the new key.

P012.20 | missing file | was: src/web/main.ts, src/render/draw.ts | now: include src/render/primitives.ts to round text at the shared implementation that draw.ts re-exports.

P012.21 | wrong fact | was: cancel the 2D contextlost event to request restoration | now: test that the event is uncanceled. Canceling a Canvas 2D loss opts out of automatic restoration. See [the HTML Canvas specification](https://html.spec.whatwg.org/multipage/canvas.html#context-lost). The WebGL layer still cancels webglcontextlost.

P015.07 | missing file | was: src/web/main.ts | now: src/web/report.ts contains drawReport and the displayed result values.

P015.15 | missing file | was: test/app/i18n.test.ts, src/core/data/strings.ts, design/screens.json | now: read design/screens.json without editing and include design/data.json so every added screen key is also available in the exported design table.

P015.17 | missing file | was: src/web/main.ts and src/render/draw.ts | now: use the re-exported text implementation in src/render/primitives.ts and match the font stack in src/app/drawScreen.ts.

P016.13 | wrong fact | was: no earlier versions need migration | now: the unversioned prototype and version 0 already have a strict converter. Run it for those profiles and preserve every field of complete version 1 profiles, including those missing just their version marker.

P016.22 | missing file | was: src/core/data/strings.ts, test/app/save.test.ts | now: include design/data.json to keep the exported save.update notice in sync.

P016.23 | missing file | was: persistence is local to src/web/main.ts | now: integrate the shared loader and writer in src/platform/storage.ts and check them in test/app/storage.test.ts. Preserve the live stale-tab checks.

P017.01 | missing file | was: src/core/data/strings.ts, test/app/settings.test.ts | now: include design/data.json so the new settings labels appear in the exported design.

P018.06 | missing file | was: src/app/credits.ts | now: src/app/credits.ts, src/web/main.ts. Refresh the lamp after the screen stops fading.

P018.12 | missing file | was: src/app/title.ts, src/web/main.ts | now: src/app/title.ts, src/web/main.ts, src/web/valley.ts, src/render/valley/masthead.ts. Keep the 3D pass beneath snow without drawing a settled 3D frame repeatedly. Use the HUD-free map when WebGL is unavailable.

P018.16 | missing file | was: src/app/title.ts, test/app/title.test.ts | now: src/app/title.ts, test/app/title.test.ts, src/web/main.ts. Bind the title action to the live stack.

P018.20 | missing file | was: src/platform/ads.ts, src/platform/index.ts, test/app/ads.test.ts | now: src/platform/ads.ts, test/app/ads.test.ts, test/app/platform.test.ts. The guard lives in fakeAds. The platform integration test must now name the win screen.

P018.12 | missing file | was: four files including the masthead placement in 8d2ee23 | now: list only title, main and valley for scene integration. Track the ornament and script-specific masthead check separately in P018.26 to respect the three-file card limit.

P019.10 | missing file | was: src/app/story.ts, src/web/main.ts | now: src/app/story.ts, src/web/main.ts, src/render/storyPicture.ts. Select a cinematic atlas panel for each key. Keep drawStill as a decoding fallback.

P019.14 | missing file | was: src/app/story.ts | now: src/app/story.ts, src/web/main.ts. Schedule only active transitions and honor the page motion setting.

P019.17 | missing file | was: src/web/main.ts, test/app/story.test.ts | now: src/web/main.ts, test/app/story.test.ts, src/app/story.ts. The step defining afterResult needs the module named in the instructions.

P020.13 | missing file | was: src/app/home.ts | now: src/app/home.ts, src/web/main.ts, src/web/valley.ts. Render the live scene using the shared WebGL surface. Retain the design-sized tactical figure as fallback.

P021.10 | missing file | was: src/web/main.ts | now: src/web/main.ts, src/render/missions.ts. Remove the obsolete hard-coded tile rectangles while keeping the briefing art and atlas helpers.

P022.05 | missing file | was: src/app/brief.ts, test/app/brief.test.ts | now: src/app/brief.ts, test/app/brief.test.ts, src/app/briefing.ts. Share the existing briefing criteria so there is only one source of star goals.

P023.02 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/field-header.ts, src/render/hud.ts, test/app/hud.test.ts. Use the existing field header for Clamp health and warn below thirty percent and expose its helper to both cameras.

P023.03 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/field-header.ts, src/render/hud.ts, test/app/hud.test.ts. Use the existing field header for Pulse the critical health outline on the simulation clock and expose its helper to both cameras.

P023.04 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/field-header.ts, src/render/hud.ts, test/app/hud.test.ts. Use the existing field header for Bound the josh bar on both sides during a level change and expose its helper to both cameras.

P023.05 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/field-header.ts, src/render/hud.ts, test/app/hud.test.ts, src/render/status.ts. Use the existing field header for Share one rounding rule across elapsed and remaining time and expose its helper to both cameras.

P023.06 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/field-header.ts, src/render/hud.ts, test/app/hud.test.ts. Use the existing field header for Keep the localised kill count inside its header column and expose its helper to both cameras.

P023.07 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/field-goals.ts, test/app/hud-goals.test.ts, src/render/hud.ts. Follow the live split HUD and keep focused checks with their renderer.

P023.08 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/field-goals.ts, test/app/hud-goals.test.ts. Follow the live split HUD and keep focused checks with their renderer.

P023.09 | missing file | was: src/render/hud.ts, src/core/data/strings.ts, test/app/hud.test.ts | now: src/core/data/strings.ts, src/render/field-goals.ts, test/app/hud-goals.test.ts. Follow the live split HUD and keep focused checks with their renderer.
P023.05 | missing file | was: the status helper and the HUD had a combined four-file change list | now: P023.26 owns status.ts and the matching test. The shared rounding function was first extracted in 1ddacfc.

P023.10 | missing file | was: src/render/hud.ts | now: src/render/field-objective.ts, src/render/field-goals.ts. The HUD draws through the existing objective strip. Preserve the pause details and the danger highlight.

P023.11 | missing file | was: test/app/hud.test.ts | now: test/app/hud-goals.test.ts. Follow the live split HUD and keep focused checks with their renderer.

P023.12 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/field-panels.ts, test/app/hud-panels.test.ts, src/render/hud.ts. Follow the live split HUD and keep focused checks with their renderer.

P023.13 | missing file | was: src/render/hud.ts, src/render/draw.ts, test/app/hud.test.ts | now: src/render/draw.ts, src/render/field-panels.ts, test/app/hud-panels.test.ts. Follow the live split HUD and keep focused checks with their renderer.

P023.14 | missing file | was: src/render/hud.ts, src/core/data/strings.ts, test/app/hud.test.ts | now: src/core/data/strings.ts, src/render/field-panels.ts, test/app/hud-panels.test.ts. Follow the live split HUD and keep focused checks with their renderer.

P023.15 | missing file | was: src/render/hud.ts | now: src/render/hud.ts, design/screens.json. Preserve the larger live pause button and match the design coordinates to the playable header.

P023.17 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/hud-edge.ts, test/app/hud-edge.test.ts, src/render/hud.ts. Follow the live split HUD and keep focused checks with their renderer.

P023.18 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/hud-edge.ts, src/render/navigation.ts, test/app/hud-edge.test.ts. Follow the live split HUD and keep focused checks with their renderer.

P023.19 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/hud-edge.ts, src/render/navigation.ts, test/app/hud-edge.test.ts. Split the pure cue calculation and two renderer consumers so both cameras can use the same field bounds.

P023.20 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/hud.ts, test/app/hud.test.ts, src/render/navigation.ts. Leave clearance for direction markers under the Commander meter.

P023.21 | missing file | was: src/web/audio.ts, src/web/main.ts, test/app/hud.test.ts | now: src/web/audio.ts, src/web/main.ts, test/app/hud-heart.test.ts. Follow the live split HUD and keep focused checks with their renderer.

P024.04 | missing file | was: src/app/cards.ts, test/app/cards.test.ts | now: src/app/cards.ts, test/app/card-values.test.ts. Keep card values and touch selection independently testable.

P024.05 | missing file | was: src/app/cards.ts, test/app/cards.test.ts | now: src/app/cards.ts, test/app/card-values.test.ts. Keep card values and touch selection independently testable.

P024.06 | missing file | was: src/app/cards.ts, test/app/cards.test.ts | now: src/app/cards.ts, test/app/card-values.test.ts. Keep card values and touch selection independently testable.

P024.07 | missing file | was: src/app/cards.ts, test/app/cards.test.ts | now: src/app/cards.ts, test/app/card-values.test.ts. Keep card values and touch selection independently testable.

P024.08 | missing file | was: src/app/cards.ts, test/app/cards.test.ts | now: src/app/cards.ts, test/app/card-values.test.ts. Keep card values and touch selection independently testable.

P024.09 | missing file | was: src/app/cards.ts, test/app/cards.test.ts | now: src/app/cards.ts, test/app/card-values.test.ts. Keep card values and touch selection independently testable.

P024.12 | missing file | was: src/app/cards.ts, test/app/cards.test.ts | now: src/app/card-selection.ts, test/app/card-selection.test.ts. Keep card values and touch selection independently testable.

P024.13 | missing file | was: src/app/cards.ts, test/app/cards.test.ts | now: src/app/card-face.ts, test/app/cards.test.ts. Keep drawing independent from the level data and the touchscreen state.

P024.15 | missing file | was: src/app/cards.ts, test/app/cards.test.ts | now: src/app/card-selection.ts, test/app/card-selection.test.ts. Keep card values and touch selection independently testable.

P024.16 | missing file | was: src/app/cards.ts, test/app/cards.test.ts | now: src/app/card-selection.ts, test/app/card-selection.test.ts. Keep card values and touch selection independently testable.

P024.17 | missing file | was: src/web/main.ts, src/app/cards.ts | now: src/web/main.ts, src/app/card-face.ts. Transform the individual card at its drawing boundary. Keep simulation input separate.

P024.21 | missing file | was: test/app/cards.test.ts | now: test/app/card-values.test.ts. Keep card values and touch selection independently testable.

P024.23 | missing file | was: src/app/cards.ts, test/app/cards.test.ts | now: src/app/card-selection.ts, src/web/main.ts, test/app/cards.test.ts. Guard the shared input path before accepting a pick so keyboard, touch and pointer agree.

P025.04 | missing file | was: src/app/pause.ts, test/app/pause.test.ts | now: src/app/pause-time.ts, test/app/pause-time.test.ts. Keep countdown timing and the translated pause controls separate from the pure state machine.

P025.05 | missing file | was: src/core/data/strings.ts, test/app/pause.test.ts | now: src/core/data/strings.ts, test/app/pause-view.test.ts. Keep countdown timing and the translated pause controls separate from the pure state machine.

P025.06 | missing file | was: design/screens.json, test/app/pause.test.ts | now: test/app/pause-view.test.ts. Keep countdown timing and the translated pause controls separate from the pure state machine.

P025.07 | missing file | was: src/app/pause.ts, test/app/pause.test.ts | now: src/app/pause-view.ts, test/app/pause-view.test.ts. Keep countdown timing and the translated pause controls separate from the pure state machine.

P025.08 | missing file | was: src/app/pause.ts, test/app/pause.test.ts | now: src/app/pause-view.ts, test/app/pause-view.test.ts. Keep countdown timing and the translated pause controls separate from the pure state machine.

P025.09 | missing file | was: src/app/pause.ts, test/app/pause.test.ts | now: src/app/pause-view.ts, test/app/pause-view.test.ts. Keep countdown timing and the translated pause controls separate from the pure state machine.

P025.15 | missing file | was: src/app/pause.ts, test/app/pause.test.ts | now: src/app/pause-view.ts, test/app/pause-view.test.ts. Keep countdown timing and the translated pause controls separate from the pure state machine.

P025.20 | missing file | was: src/app/pause.ts | now: src/app/pause-view.ts. The pause view owns its translated labels and inset toggle boxes.

P025.21 | missing file | was: src/app/pause.ts, test/app/pause.test.ts | now: src/app/pause-time.ts, test/app/pause-time.test.ts. Keep countdown timing and the translated pause controls separate from the pure state machine.

P026.04 | missing file | was: src/render/result.ts, test/app/results.test.ts | now: src/render/result.ts, test/app/result-paint.test.ts. Keep result actions, statistics, drawing and loss analysis independently testable.

P026.06 | missing file | was: src/core/data/strings.ts, test/app/results.test.ts | now: src/core/data/strings.ts, test/app/result-loss.test.ts. Keep result actions, statistics, drawing and loss analysis independently testable.

P026.08 | missing file | was: src/render/result.ts, test/app/results.test.ts | now: src/render/result.ts, test/app/result-paint.test.ts. Keep result actions, statistics, drawing and loss analysis independently testable.

P026.10 | missing file | was: src/app/results.ts, test/app/results.test.ts | now: src/app/result-buttons.ts, test/app/result-buttons.test.ts. Keep result actions, statistics, drawing and loss analysis independently testable.

P026.11 | missing file | was: design/screens.json, src/app/results.ts, test/app/results.test.ts | now: src/app/result-buttons.ts, test/app/result-buttons.test.ts. Keep result actions, statistics, drawing and loss analysis independently testable.

P026.12 | missing file | was: src/app/results.ts, test/app/results.test.ts | now: src/app/result-buttons.ts, test/app/result-buttons.test.ts. Keep result actions, statistics, drawing and loss analysis independently testable.

P026.13 | missing file | was: src/app/results.ts, test/app/results.test.ts, src/core/data/strings.ts | now: src/app/result-buttons.ts, test/app/result-buttons.test.ts. Keep result actions, statistics, drawing and loss analysis independently testable.

P026.14 | missing file | was: src/web/main.ts | now: src/web/main.ts, src/web/outcome.ts. Keep the campaign report and its timer apart from the game loop. Retain the dedicated Endless comparison.

P026.15 | wrong fact | Mission 14 requires two rescues, Mission 17 uses artillery and a boss outlives its shields. Count objective legs and targets, preserving incomplete runs below 100 percent.

P026.15 | missing file | was: src/app/results.ts, test/app/results.test.ts | now: src/app/result-loss.ts, test/app/result-loss.test.ts. Keep result actions, statistics, drawing and loss analysis independently testable.

P026.16 | missing file | was: src/app/results.ts, test/app/results.test.ts | now: src/app/result-loss.ts, test/app/result-loss.test.ts. Keep result actions, statistics, drawing and loss analysis independently testable.

P026.17 | missing file | was: src/core/data/strings.ts, test/app/results.test.ts | now: src/core/data/strings.ts, test/app/result-loss.test.ts. Keep result actions, statistics, drawing and loss analysis independently testable.

P026.18 | missing file | was: src/app/results.ts, design/screens.json, test/app/results.test.ts | now: src/app/result-buttons.ts, test/app/result-buttons.test.ts. Keep result actions, statistics, drawing and loss analysis independently testable.

P026.19 | missing file | was: src/render/result.ts, test/app/results.test.ts | now: src/render/result.ts, test/app/result-paint.test.ts. Keep result actions, statistics, drawing and loss analysis independently testable.

P026.20 | missing file | was: src/web/main.ts, src/core/data/strings.ts | now: src/web/main.ts, src/web/outcome.ts, src/core/data/strings.ts. Use the shared report for campaign losses and keep the existing Endless record comparison.

P026.22 | missing file | was: src/render/result.ts, src/web/main.ts, src/core/data/strings.ts | now: src/render/result.ts, src/web/outcome.ts. Compute the record from the pre-save summary in the report. The existing result.improved translation distinguishes new records from stored bests.

P026.24 | missing file | was: src/render/result.ts, src/web/main.ts, src/core/data/strings.ts | now: src/web/outcome.ts, src/core/data/strings.ts. Store the difference in the immutable run snapshot before settlement. Keep coin payment separate in P030.

P027.09 | missing file | was: src/web/main.ts, test/app/progress.test.ts | now: src/web/main.ts, test/app/progress.test.ts, src/app/unlocks.ts. Reuse the loadout rule in the journal and records too. Both the recorder and combat receive the same loadout.

P027.13 | missing file | was: src/app/progress.ts, test/app/progress.test.ts | now: src/app/progress.ts, src/app/missions.ts, test/app/progress.test.ts. Move the existing Part 2 tile check to the shared gate, keeping progress independent of menu drawing and avoiding circular imports.

P027.20 | wrong fact | Use ?dev=1&result=won&unlock=1 so sample rewards are only accessible in the existing developer mode. The shipping entry still opens the tribute.

P027.21 | missing file | was: test/app/progress.test.ts | now: test/app/progress-sweep.test.ts. Keep complete campaign sweeps separate from the single-mission progression fixtures.

P027.22 | missing file | was: test/app/progress.test.ts | now: test/app/progress-sweep.test.ts. Keep complete campaign sweeps separate from the single-mission progression fixtures.

P027.23 | missing file | was: test/app/progress.test.ts | now: test/app/progress-sweep.test.ts. Keep complete campaign sweeps separate from the single-mission progression fixtures.

P027.24 | missing file | was: test/app/progress.test.ts | now: test/app/progress-sweep.test.ts. Keep complete campaign sweeps separate from the single-mission progression fixtures.

P028.11 | missing file | was: src/core/data/strings.ts, test/app/tutorial.test.ts | now: src/core/data/strings.ts, test/app/tutorial-words.test.ts. Keep translation coverage independent of prompt timing.

P028.12 | missing file | was: src/core/data/strings.ts, test/app/tutorial.test.ts | now: src/core/data/strings.ts, test/app/tutorial-words.test.ts. Keep translation coverage independent of prompt timing.

P028.18 | missing file | was: src/web/main.ts | now: src/web/main.ts, test/app/tutorial.test.ts. The first hand can contain just one real upgrade. Point at that row if the centre row is empty. Check that reading time freezes during choice while the independent card arrow may change.

P028.22 | missing file | was: test/app/tutorial.test.ts | now: test/app/tutorial-words.test.ts. Test all first-use captions together in the independent language checks.

P028.24 | wrong fact | Developer previews are gated by dev=1. Use ?dev=1&fresh=1 with a tab-local memory profile so testing never touches real progress.

P029.21 | missing file | was: src/web/main.ts | now: src/web/main.ts, src/web/second-chance.ts. Keep the view and translated offline states outside game simulation. The production button explains the second chance directly because no ad network is installed.

P030.10 | missing file | was: src/core/types.ts, src/core/sim.ts, test/core.test.ts | now: src/core/sim.ts, src/core/types.ts, test/app/weapon-damage.test.ts. Keep weapon damage checks next to the other run-stat tests and use the actual contributing sources.

P030.11 | missing file | was: src/core/combat.ts, src/core/types.ts, test/core.test.ts | now: src/core/combat.ts, src/core/types.ts, test/app/weapon-damage.test.ts. Keep weapon damage checks next to the other run-stat tests and use the actual contributing sources.

P030.12 | missing file | was: src/core/combat.ts, test/core.test.ts | now: src/core/combat.ts, test/app/weapon-damage.test.ts. Keep weapon damage checks next to the other run-stat tests and use the actual contributing sources.

P030.13 | missing file | was: test/core.test.ts | now: test/app/weapon-damage.test.ts. Keep weapon damage checks next to the other run-stat tests and use the actual contributing sources.

P030.14 | missing file | was: src/core/types.ts, src/core/combat.ts | now: src/core/types.ts. The damage sources were updated in the preceding cards. Document the display-only counters alongside the type.

P030.16 | missing file | was: src/app/results.ts, src/render/result.ts, src/web/main.ts | now: src/web/outcome.ts, src/render/result.ts, src/web/main.ts. The result presenter owns the per-run screen data and the shared stats renderer owns the two columns.

P030.20 | missing file | was: src/web/main.ts, test/app/economy.test.ts | now: src/web/main.ts, src/web/outcome.ts, test/app/economy.test.ts. The presentation of the paid amount lives in the outcome presenter, including defeat.

P030.22 | missing file | was: src/web/main.ts | now: src/web/main.ts, src/web/outcome.ts. The outcome presenter filters optional buttons and labels. Keep the reward and save guard in the shell.

P030.24 | missing file | was: src/web/main.ts, src/render/result.ts | now: src/web/main.ts, src/render/result.ts, src/web/outcome.ts. The outcome presenter owns bonus amounts. The home bar has its own format check in P030.27.

P031.18 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: src/core/data/strings.ts, design/data.json, test/rules/design.test.ts. Keep the new three-language hint in the design snapshot as well as the runtime.

P032.05 | wrong fact | was: a dummy just past 300 px cannot be hurt | now: the LMG weapon record sets the radial burst trigger at 1.2 times the smaller of range and visibility. Its rounds can touch a dummy whose centre lies beyond their nominal travel. Test both cutoffs, the lifetime and an actual edge hit.

P032.08 | wrong fact | was: the stationary target should always take the single-ray table damage | now: report fixed and rotating targets separately at both levels. The LMG record explicitly allows gaps. The table divides damage by cooldown, assuming a hit every burst. The original level-one stationary result misses the 15 percent window and is retained.

P032.18 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: src/core/data/strings.ts, design/data.json, test/rules/design.test.ts. Keep the three-language hint in the design snapshot as well as the runtime.

P033.18 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: src/core/data/strings.ts, design/data.json, test/rules/design.test.ts. Keep the translated text and the checked design snapshot together.

P034.08 | wrong fact | was: the whole grenade sequence against one dummy always equals damage divided by cooldown | now: the weapon record permits overlapping hits. Compare the first impact against that single-hit reference and retain the full single-target measurement and any original deviation for balance review.

P034.18 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: src/core/data/strings.ts, design/data.json, test/rules/design.test.ts. Mirror the three translations in the design snapshot.

P035.08 | wrong fact | was: the whole mortar sequence against one dummy always equals damage divided by cooldown | now: the weapon record permits overlapping hits. Compare the first impact against that single-hit reference and retain the full single-target measurement and any original deviation for balance review.

P035.18 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: src/core/data/strings.ts, design/data.json, test/rules/design.test.ts. Keep translated text in the checked design snapshot.

P036.08 | wrong fact | was: the whole bofors sequence against one dummy always equals damage divided by cooldown | now: the weapon record permits overlapping hits. Compare the first impact against that single-hit reference and retain the full single-target measurement and any original deviation for balance review.

P036.18 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: src/core/data/strings.ts, design/data.json, test/rules/design.test.ts. Keep translated text in the checked design snapshot.

P037.02 | wrong fact | was: count two projectile objects | now: Probe the two blade positions at 58 px on the first contact. Check the gaps and count no projectile objects.

P037.03 | wrong fact | was: count six projectile objects | now: Probe the six blade positions at 88 px on the first contact. Check the gaps and count no projectile objects.

P037.05 | wrong fact | was: assume the 88 px orbit is the damage boundary and contact requires vision | now: Check 89 and 117 px inside contact and 119 px outside it with an 18 px blade radius and 12 px target radius. Include mission 5 at 300 px and test blind contact.

P037.07 | wrong fact | was: expect continuous rate ratios to within one contact | now: Check all four trigger counts over ten seconds against cooldowns rounded up to whole 30 Hz ticks. Also check doubled damage and report the actual counts.

P037.08 | wrong fact | was: assume a stationary target is always touching a moving blade | now: Run node tools/range.ts bayonet 1 and node tools/range.ts bayonet 8. Record fixed-target damage and the continuous-contact measurement against 24 and 100 separately. Report the original fixed-target discrepancy for P097 without retuning.

P037.18 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: src/core/data/strings.ts, design/data.json, test/rules/design.test.ts. Keep translated text in the checked design snapshot.

P038.01 | missing file | was: test/core.test.ts | now: test/rules/passives.test.ts. Keep the new checks in a focused suite beside the other rule tests.

P038.02 | missing file | was: test/core.test.ts | now: test/rules/passives.test.ts. Keep the new checks in a focused suite beside the other rule tests.

P038.03 | missing file | was: test/core.test.ts | now: test/rules/passives.test.ts. Keep the new checks in a focused suite beside the other rule tests.

P038.04 | missing file | was: test/core.test.ts | now: test/rules/passives.test.ts. Keep the new checks in a focused suite beside the other rule tests.

P038.10 | missing file | was: src/app/cards.ts | now: test/app/cards.test.ts. Card rendering already places all icons clear of text in card-face.ts. Protect the actual positions with a pixel and text test.

P038.11 | missing file | was: test/core.test.ts | now: test/rules/passives.test.ts. Isolate the new passive check from the existing large core suite.

P038.12 | missing file | was: test/core.test.ts | now: test/rules/passives.test.ts. Isolate the new passive check from the existing large core suite.

P038.13 | missing file | was: test/core.test.ts | now: test/rules/passives.test.ts. Isolate the new passive check from the existing large core suite.

P038.14 | missing file | was: test/core.test.ts | now: test/rules/passives.test.ts. Isolate the new passive check from the existing large core suite.

P038.15 | missing file | was: test/core.test.ts | now: test/rules/passives.test.ts. Isolate the new passive check from the existing large core suite.

P038.16 | missing file | was: test/core.test.ts | now: test/rules/passives.test.ts. Isolate the new passive check from the existing large core suite.

P038.17 | missing file | was: test/core.test.ts | now: test/rules/passives.test.ts. Isolate the new passive check from the existing large core suite.

P038.18 | missing file | was: test/core.test.ts | now: test/rules/passives.test.ts. Isolate the new passive check from the existing large core suite.

P038.19 | missing file | was: test/core.test.ts | now: test/rules/passives.test.ts. Isolate the new passive check from the existing large core suite.

P038.23 | missing file | was: src/core/data/strings.ts, test/app/cards.test.ts | now: src/core/data/strings.ts, test/app/cards.test.ts, design/data.json. Retain the same labels in the checked translation snapshot.

P039.01 | missing file | was: test/core.test.ts | now: test/rules/squad.test.ts. Keep formation and combat rules in a focused squad suite.

P039.02 | missing file | was: test/core.test.ts | now: test/rules/squad.test.ts. Keep formation and combat rules in a focused squad suite.

P039.03 | missing file | was: test/core.test.ts | now: test/rules/squad.test.ts. Keep formation and combat rules in a focused squad suite.

P039.04 | missing file | was: test/core.test.ts | now: test/rules/squad.test.ts. Keep formation and combat rules in a focused squad suite.

P039.05 | missing file | was: src/core/data/arsenal.ts, src/core/combat.ts, test/core.test.ts | now: src/core/data/arsenal.ts, src/core/combat.ts, test/rules/squad-speed.test.ts. Check the named speed independently of the rest of the squad.

P039.06 | missing file | was: test/core.test.ts | now: test/rules/squad.test.ts. Keep formation and combat rules in a focused squad suite.

P039.07 | missing file | was: test/core.test.ts | now: test/rules/squad.test.ts. Keep formation and combat rules in a focused squad suite.

P039.08 | missing file | was: test/core.test.ts | now: test/rules/squad.test.ts. Keep formation and combat rules in a focused squad suite.

P039.09 | missing file | was: test/core.test.ts | now: test/rules/squad.test.ts. Keep formation and combat rules in a focused squad suite.

P039.10 | missing file | was: test/core.test.ts | now: test/rules/squad.test.ts. Keep formation and combat rules in a focused squad suite.

P039.20 | missing file | was: test/core.test.ts | now: test/rules/squad.test.ts. Keep the unlock chain with squad card tests.

P040.01 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Keep the role checks together and independent of the full core suite.

P040.02 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Keep the role checks together and independent of the full core suite.

P040.03 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Keep the role checks together and independent of the full core suite.

P040.04 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Keep the role checks together and independent of the full core suite.

P040.05 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Keep the role checks together and independent of the full core suite.

P040.06 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Keep the role checks together and independent of the full core suite.

P040.07 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Keep the role checks together and independent of the full core suite.

P040.08 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Keep the role checks together and independent of the full core suite.

P040.09 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Keep the role checks together and independent of the full core suite.

P040.10 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Keep the role checks together and independent of the full core suite.

P040.11 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Keep the role checks together and independent of the full core suite.

P040.12 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Keep the role checks together and independent of the full core suite.

P040.13 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Verify the original ten-second rate target and exact volley intervals in the squad suite.

P040.14 | missing file | was: test/core.test.ts | now: test/rules/saathi.test.ts. Keep night targeting in the same squad role checks.

P040.20 | missing file | was: src/core/types.ts, src/core/combat.ts, test/core.test.ts | now: src/core/types.ts, src/core/combat.ts, test/app/saathi-event.test.ts. Keep the volley event contract in one independent test file.

P041.01 | missing file | was: test/core.test.ts | now: test/rules/supplies.test.ts. Keep power and crate tests independent of the general core suite.

P041.02 | missing file | was: test/core.test.ts | now: test/rules/supplies.test.ts. Keep power and crate tests independent of the general core suite.

P041.03 | missing file | was: test/core.test.ts | now: test/rules/supplies.test.ts. Keep power and crate tests independent of the general core suite.

P041.04 | missing file | was: test/core.test.ts | now: test/rules/supplies.test.ts. Keep power and crate tests independent of the general core suite.

P041.05 | missing file | was: test/core.test.ts | now: test/rules/supplies.test.ts. Keep power and crate tests independent of the general core suite.

P041.06 | missing file | was: test/core.test.ts | now: test/rules/supplies.test.ts. Keep power and crate tests independent of the general core suite.

P041.07 | missing file | was: test/core.test.ts | now: src/core/sim.ts, test/rules/supplies.test.ts. The old subtraction left a positive remainder after 180, 300 and 360 ticks. Spend whole ticks after combat and before a replacement pickup to enforce the precise deadline.

P041.08 | missing file | was: test/core.test.ts | now: test/rules/supplies.test.ts. Keep drop placement with the supply suite.

P041.09 | missing file | was: src/core/goals.ts, test/core.test.ts, test/golden.json | now: src/core/goals.ts, test/rules/crate-cover.test.ts, test/golden.json. Use the focused placement fixture for solid cover and all four corners. Refresh the paired design runs in a separate pocket after the intentional timing and placement changes.

P041.10 | missing file | was: test/core.test.ts | now: test/rules/supplies.test.ts. Test the collection radius beside the other supplies.

P041.11 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/field-panels.ts, test/app/hud.test.ts. The shared HUD reexports its power list from field-panels.ts.

P041.12 | missing file | was: src/render/hud.ts, tools/peek.ts | now: src/render/field-panels.ts, tools/peek.ts. The shared HUD already owns its power slots in field-panels.ts.

P041.13 | missing file | was: src/render/draw.ts, tools/peek.ts | now: src/render/draw.ts, src/web/main.ts, tools/peek.ts. The pickup event needs the current position from the web shell to place the effect in world space.

P041.14 | missing file | was: src/render/draw.ts, tools/peek.ts | now: src/render/draw.ts, src/render/valley/overlay.ts. The pickup name must also be visible in the default 3D projection.

P041.18 | missing file | was: src/render/draw.ts, tools/peek.ts | now: src/render/valley/effect-combat.ts, tools/peek.ts. The shared geometry and overhead pass landed separately in P041.27. Render the same path in the default 3D view.

P041.18 | missing file | was: src/render/valley/effect-combat.ts, tools/peek.ts | now: src/render/draw.ts, src/render/valley/effect-combat.ts, tools/peek.ts. The shared flight needs the POWERS import after integration with the newer squad gear renderer.

P041.22 | missing file | was: src/render/hud.ts, test/app/hud.test.ts | now: src/render/hud-edge.ts, src/render/hud.ts, test/app/hud.test.ts. Both 3D and overhead fields already request indicators from hud-edge before the final HUD pass.

P041.23 | missing file | was: src/render/hud.ts, tools/peek.ts | now: src/render/field-cue.ts, src/render/hud-edge.ts, tools/peek.ts. Shared markers are drawn by field-cue after the weather layer in both camera views.

P042.13 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: test/rules/design.test.ts. The shipped first-sight key is foe.sipahi. It already has all three translations. Check the actual key and omit an unreachable duplicate.

P043.09 | missing file | was: src/render/draw.ts | now: src/render/draw.ts, src/render/primitives.ts. Give the runner’s steel edge a named neutral palette entry that can be checked by the respect test.

P043.13 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: test/rules/design.test.ts. The first encounter displays the existing localized foe.tez entry. Verify it without creating a dormant duplicate.

P044.13 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: test/rules/design.test.ts. The actual first encounter uses foe.bhaari. Validate all three shipped strings without duplicating the key.

P044.14 | wrong fact | The tip selector is in result-loss.ts and retains the same public role.

P044.16 | wrong fact | The design contains bhaari_100 for 100 heavies and 200 coins. Verify the published row without changing rewards.

P045.09 | missing file | was: src/render/draw.ts | now: src/render/draw.ts, tools/shots.ts. At twice scale the clearer barrel is cut by the 200 px sprite boundary. Keep the full facing cue and give it room inside the preview.

P045.13 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: test/rules/design.test.ts. The actual first encounter uses foe.bunker. Validate all three shipped strings without duplicating the key.

P045.14 | wrong fact | The tip selector is in result-loss.ts and retains the same public role.

P045.19 | wrong fact | The card title said 200. The goal, command and expected result all specify 12 bunkers.

P045.21 | wrong fact | There are no arrival rows for bunker. Placed health uses the published mission scale.

P046.09 | missing file | was: src/render/draw.ts | now: src/render/draw.ts, src/render/primitives.ts. The cap needs a named dark green palette entry for the unmarked-gear colour check.
P046.09 | wrong fact | Frame 14 has no active lock in this replay. Frame 27 has the daylight lock.

P046.13 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: test/rules/design.test.ts. The actual first encounter uses foe.sniper. Validate all three shipped strings without duplicating the key.

P046.14 | wrong fact | The tip selector is in result-loss.ts and retains the same public role.

P047.13 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: test/rules/design.test.ts. The actual first encounter uses foe.top. Validate all three shipped strings without duplicating the key.

P047.14 | wrong fact | The tip selector is in result-loss.ts and retains the same public role.

P047.16 | wrong fact | The design contains top_30 for 30 gun crews and 200 coins. Verify the published row without changing rewards.

P048.09 | missing file | was: src/render/draw.ts | now: src/render/draw.ts, src/render/primitives.ts. The rotor and illuminated centre use named palette entries for the unmarked-gear check.
P048.09 | wrong fact | The old replay frame has no Drone. Twelve frames, frame 5, shows the armed lamp at tick 2703.

P048.13 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: test/rules/design.test.ts. The actual first encounter uses foe.drone. Validate all three shipped strings without duplicating the key.

P048.14 | wrong fact | The tip selector is in result-loss.ts and retains the same public role.

P049.07 | wrong fact | An unshielded boss walks by design. Check both states.
P049.08 | wrong fact | Check anchored separation while a bunker stands. Test both a single foot soldier and a crowd.

P049.09 | missing file | was: src/render/draw.ts | now: src/render/draw.ts, src/render/primitives.ts. Use named cloth and cap colours for the unmarked Commander palette and a visible shield edge on snow.
P049.09 | wrong fact | Frame 6 now points offscreen. Frame 12 shows the shield and frame 16 retains it with one bunker remaining.

P049.13 | missing file | was: src/core/data/strings.ts, test/rules/design.test.ts | now: test/rules/design.test.ts. The actual first encounter uses foe.boss. Validate all three shipped strings without duplicating the key.

P049.14 | wrong fact | The tip selector is in result-loss.ts and retains the same public role.

P049.21 | wrong fact | There are no arrival rows for boss. Placed health uses the published mission scale.

P050.15 | missing file | was: test/core.test.ts, src/core/sim.ts | now: test/rules/tunneling.test.ts. Keep the contact fixtures together. Any rule correction has its own named check and commit.

P050.16 | missing file | was: src/core/sim.ts, test/core.test.ts | now: test/rules/tunneling.test.ts. Keep the contact fixtures together. Any rule correction has its own named check and commit.

P050.17 | missing file | was: test/core.test.ts, src/core/foes.ts | now: test/rules/tunneling.test.ts. Keep the contact fixtures together. Any rule correction has its own named check and commit.

P051.01 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P051.02 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P051.03 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/app/weather.test.ts.

P051.04 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P051.05 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P051.06 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P051.07 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P051.08 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P051.09 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P051.10 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P051.11 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P051.12 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P051.13 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P051.14 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P051.15 | missing file | Keep the weather fixtures in test/rules/weather.test.ts instead of test/core.test.ts.

P052.01 | missing file | was test/rules/mission-01.test.ts. Now test/rules/mission-01.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P052.02 | missing file | was test/rules/mission-01.test.ts. Now test/rules/mission-01.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P052.03 | missing file | was test/rules/mission-01.test.ts. Now test/rules/mission-01.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P052.04 | missing file | was test/rules/mission-01.test.ts. Now test/rules/mission-01.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P052.05 | missing file | was test/rules/mission-01.test.ts. Now test/rules/mission-01.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P052.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P052.07 | missing file | was test/rules/mission-01.test.ts. Now test/rules/mission-01.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P052.09 | missing file | was test/rules/mission-01.test.ts. Now test/rules/mission-01-results.test.ts, test/rules/mission-results.ts. Reuse mission fixtures and keep each named check independent.

P052.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-01-results.test.ts, test/rules/mission-results.ts. Reuse mission fixtures and keep each named check independent.

P052.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-01-results.test.ts, test/rules/mission-results.ts. Reuse mission fixtures and keep each named check independent.

P052.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-01-results.test.ts, test/rules/mission-results.ts. Reuse mission fixtures and keep each named check independent.

P052.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P052.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-01-results.test.ts, test/rules/mission-results.ts. Reuse mission fixtures and keep each named check independent.

P052.16 | missing file | was test/rules/mission-01.test.ts. Now test/rules/mission-01-results.test.ts, test/rules/mission-results.ts. Reuse mission fixtures and keep each named check independent.

P052.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P052.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P052.21 | missing file | Record the explicit no-data outcome in specs/P052/playtest.md. Revisit after three phone results.

P052.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-01-results.test.ts, test/rules/mission-results.ts. Reuse mission fixtures and keep each named check independent.

P053.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P053.06 | missing file | was test/rules/mission-02.test.ts. Now test/rules/mission-01.test.ts, test/rules/mission-02.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P053.09 | missing file | was test/rules/mission-02.test.ts. Now test/rules/mission-02-results.test.ts. Reuse mission fixtures and keep each named check independent.

P053.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-02-results.test.ts. Reuse mission fixtures and keep each named check independent.

P053.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-02-results.test.ts. Reuse mission fixtures and keep each named check independent.

P053.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P053.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-02-results.test.ts. Reuse mission fixtures and keep each named check independent.

P053.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P053.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-02-results.test.ts. Reuse mission fixtures and keep each named check independent.

P053.16 | missing file | was test/rules/mission-02.test.ts. Now test/rules/mission-02-results.test.ts. Reuse mission fixtures and keep each named check independent.

P053.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P053.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P053.21 | missing file | Record the explicit no-data outcome in specs/P053/playtest.md. Revisit after three phone results.

P053.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-02-results.test.ts. Reuse mission fixtures and keep each named check independent.

P054.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P054.09 | missing file | was test/rules/mission-03.test.ts. Now test/rules/mission-03-results.test.ts. Reuse mission fixtures and keep each named check independent.

P054.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-03-results.test.ts. Reuse mission fixtures and keep each named check independent.

P054.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-03-results.test.ts. Reuse mission fixtures and keep each named check independent.

P054.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P054.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-03-results.test.ts. Reuse mission fixtures and keep each named check independent.

P054.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P054.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-03-results.test.ts. Reuse mission fixtures and keep each named check independent.

P054.16 | missing file | was test/rules/mission-03.test.ts. Now test/rules/mission-03-results.test.ts. Reuse mission fixtures and keep each named check independent.

P054.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P054.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P054.21 | missing file | Record the explicit no-data outcome in specs/P054/playtest.md. Revisit after three phone results.

P054.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-03-results.test.ts. Reuse mission fixtures and keep each named check independent.

P055.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P055.09 | missing file | was test/rules/mission-04.test.ts. Now test/rules/mission-04-results.test.ts. Reuse mission fixtures and keep each named check independent.

P055.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-04-results.test.ts. Reuse mission fixtures and keep each named check independent.

P055.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-04-results.test.ts. Reuse mission fixtures and keep each named check independent.

P055.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P055.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-04-results.test.ts. Reuse mission fixtures and keep each named check independent.

P055.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P055.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-04-results.test.ts. Reuse mission fixtures and keep each named check independent.

P055.16 | missing file | was test/rules/mission-04.test.ts. Now test/rules/mission-04-results.test.ts. Reuse mission fixtures and keep each named check independent.

P055.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P055.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P055.21 | missing file | Record the explicit no-data outcome in specs/P055/playtest.md. Revisit after three phone results.

P055.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-04-results.test.ts. Reuse mission fixtures and keep each named check independent.

P056.03 | missing file | was test/rules/mission-05.test.ts. Now test/rules/mission-01.test.ts, test/rules/mission-05.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P056.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P056.09 | missing file | was test/rules/mission-05.test.ts. Now test/rules/mission-05-results.test.ts. Reuse mission fixtures and keep each named check independent.

P056.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-05-results.test.ts. Reuse mission fixtures and keep each named check independent.

P056.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-05-results.test.ts. Reuse mission fixtures and keep each named check independent.

P056.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P056.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-05-results.test.ts. Reuse mission fixtures and keep each named check independent.

P056.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P056.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-05-results.test.ts. Reuse mission fixtures and keep each named check independent.

P056.16 | missing file | was test/rules/mission-05.test.ts. Now test/rules/mission-05-results.test.ts. Reuse mission fixtures and keep each named check independent.

P056.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P056.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P056.21 | missing file | Record the explicit no-data outcome in specs/P056/playtest.md. Revisit after three phone results.

P056.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-05-results.test.ts. Reuse mission fixtures and keep each named check independent.

P057.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P057.09 | missing file | was test/rules/mission-06.test.ts. Now test/rules/mission-06-results.test.ts. Reuse mission fixtures and keep each named check independent.

P057.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-06-results.test.ts. Reuse mission fixtures and keep each named check independent.

P057.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-06-results.test.ts. Reuse mission fixtures and keep each named check independent.

P057.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P057.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-06-results.test.ts. Reuse mission fixtures and keep each named check independent.

P057.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P057.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-06-results.test.ts. Reuse mission fixtures and keep each named check independent.

P057.16 | missing file | was test/rules/mission-06.test.ts. Now test/rules/mission-06-results.test.ts. Reuse mission fixtures and keep each named check independent.

P057.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P057.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P057.21 | missing file | Record the explicit no-data outcome in specs/P057/playtest.md. Revisit after three phone results.

P057.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-06-results.test.ts. Reuse mission fixtures and keep each named check independent.

P058.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P058.09 | missing file | was test/rules/mission-07.test.ts. Now test/rules/mission-07-results.test.ts. Reuse mission fixtures and keep each named check independent.

P058.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-07-results.test.ts. Reuse mission fixtures and keep each named check independent.

P058.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-07-results.test.ts. Reuse mission fixtures and keep each named check independent.

P058.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P058.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-07-results.test.ts. Reuse mission fixtures and keep each named check independent.

P058.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P058.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-07-results.test.ts. Reuse mission fixtures and keep each named check independent.

P058.16 | missing file | was test/rules/mission-07.test.ts. Now test/rules/mission-07-results.test.ts. Reuse mission fixtures and keep each named check independent.

P058.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P058.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P058.21 | missing file | Record the explicit no-data outcome in specs/P058/playtest.md. Revisit after three phone results.

P058.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-07-results.test.ts. Reuse mission fixtures and keep each named check independent.

P059.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P059.09 | missing file | was test/rules/mission-08.test.ts. Now test/rules/mission-08-results.test.ts. Reuse mission fixtures and keep each named check independent.

P059.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-08-results.test.ts. Reuse mission fixtures and keep each named check independent.

P059.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-08-results.test.ts. Reuse mission fixtures and keep each named check independent.

P059.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P059.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-08-results.test.ts. Reuse mission fixtures and keep each named check independent.

P059.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P059.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-08-results.test.ts. Reuse mission fixtures and keep each named check independent.

P059.16 | missing file | was test/rules/mission-08.test.ts. Now test/rules/mission-08-results.test.ts. Reuse mission fixtures and keep each named check independent.

P059.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P059.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P059.21 | missing file | Record the explicit no-data outcome in specs/P059/playtest.md. Revisit after three phone results.

P059.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-08-results.test.ts. Reuse mission fixtures and keep each named check independent.

P060.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P060.09 | missing file | was test/rules/mission-09.test.ts. Now test/rules/mission-09-results.test.ts. Reuse mission fixtures and keep each named check independent.

P060.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-09-results.test.ts. Reuse mission fixtures and keep each named check independent.

P060.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-09-results.test.ts. Reuse mission fixtures and keep each named check independent.

P060.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P060.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-09-results.test.ts. Reuse mission fixtures and keep each named check independent.

P060.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P060.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-09-results.test.ts. Reuse mission fixtures and keep each named check independent.

P060.16 | missing file | was test/rules/mission-09.test.ts. Now test/rules/mission-09-results.test.ts. Reuse mission fixtures and keep each named check independent.

P060.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P060.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P060.21 | missing file | Record the explicit no-data outcome in specs/P060/playtest.md. Revisit after three phone results.

P060.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-09-results.test.ts. Reuse mission fixtures and keep each named check independent.

P061.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P061.09 | missing file | was test/rules/mission-10.test.ts. Now test/rules/mission-10-results.test.ts. Reuse mission fixtures and keep each named check independent.

P061.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-10-results.test.ts. Reuse mission fixtures and keep each named check independent.

P061.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-10-results.test.ts. Reuse mission fixtures and keep each named check independent.

P061.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P061.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-10-results.test.ts. Reuse mission fixtures and keep each named check independent.

P061.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P061.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-10-results.test.ts. Reuse mission fixtures and keep each named check independent.

P061.16 | missing file | was test/rules/mission-10.test.ts. Now test/rules/mission-10-results.test.ts. Reuse mission fixtures and keep each named check independent.

P061.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P061.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P061.21 | missing file | Record the explicit no-data outcome in specs/P061/playtest.md. Revisit after three phone results.

P061.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-10-results.test.ts. Reuse mission fixtures and keep each named check independent.

P062.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P062.09 | missing file | was test/rules/mission-11.test.ts. Now test/rules/mission-11-results.test.ts. Reuse mission fixtures and keep each named check independent.

P062.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-11-results.test.ts, test/rules/mission-results.ts. Reuse mission fixtures and keep each named check independent.

P062.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-11-results.test.ts. Reuse mission fixtures and keep each named check independent.

P062.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P062.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-11-results.test.ts. Reuse mission fixtures and keep each named check independent.

P062.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P062.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-11-results.test.ts. Reuse mission fixtures and keep each named check independent.

P062.16 | missing file | was test/rules/mission-11.test.ts. Now test/rules/mission-11-results.test.ts. Reuse mission fixtures and keep each named check independent.

P062.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P062.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P062.21 | missing file | Record the explicit no-data outcome in specs/P062/playtest.md. Revisit after three phone results.

P062.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-11-results.test.ts. Reuse mission fixtures and keep each named check independent.

P063.03 | missing file | was test/rules/mission-12.test.ts. Now test/rules/mission-02.test.ts, test/rules/mission-12.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P063.04 | missing file | was test/rules/mission-12.test.ts. Now test/rules/mission-05.test.ts, test/rules/mission-12.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P063.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P063.09 | missing file | was test/rules/mission-12.test.ts. Now test/rules/mission-12-results.test.ts. Reuse mission fixtures and keep each named check independent.

P063.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-12-results.test.ts. Reuse mission fixtures and keep each named check independent.

P063.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-12-results.test.ts. Reuse mission fixtures and keep each named check independent.

P063.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P063.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-12-results.test.ts. Reuse mission fixtures and keep each named check independent.

P063.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P063.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-12-results.test.ts. Reuse mission fixtures and keep each named check independent.

P063.16 | missing file | was test/rules/mission-12.test.ts. Now test/rules/mission-12-results.test.ts. Reuse mission fixtures and keep each named check independent.

P063.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P063.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P063.21 | missing file | Record the explicit no-data outcome in specs/P063/playtest.md. Revisit after three phone results.

P063.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-12-results.test.ts. Reuse mission fixtures and keep each named check independent.

P064.03 | missing file | was test/rules/mission-13.test.ts. Now test/rules/mission-03.test.ts, test/rules/mission-13.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P064.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P064.09 | missing file | was test/rules/mission-13.test.ts. Now test/rules/mission-13-results.test.ts. Reuse mission fixtures and keep each named check independent.

P064.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-13-results.test.ts. Reuse mission fixtures and keep each named check independent.

P064.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-13-results.test.ts. Reuse mission fixtures and keep each named check independent.

P064.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P064.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-13-results.test.ts. Reuse mission fixtures and keep each named check independent.

P064.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P064.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-13-results.test.ts. Reuse mission fixtures and keep each named check independent.

P064.16 | missing file | was test/rules/mission-13.test.ts. Now test/rules/mission-13-results.test.ts. Reuse mission fixtures and keep each named check independent.

P064.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P064.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P064.21 | missing file | Record the explicit no-data outcome in specs/P064/playtest.md. Revisit after three phone results.

P064.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-13-results.test.ts. Reuse mission fixtures and keep each named check independent.

P065.03 | missing file | was test/rules/mission-14.test.ts. Now test/rules/mission-04.test.ts, test/rules/mission-14.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P065.04 | missing file | was test/rules/mission-14.test.ts. Now test/rules/mission-08.test.ts, test/rules/mission-14.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P065.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P065.09 | missing file | was test/rules/mission-14.test.ts. Now test/rules/mission-14-results.test.ts. Reuse mission fixtures and keep each named check independent.

P065.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-14-results.test.ts. Reuse mission fixtures and keep each named check independent.

P065.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-14-results.test.ts. Reuse mission fixtures and keep each named check independent.

P065.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P065.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-14-results.test.ts. Reuse mission fixtures and keep each named check independent.

P065.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P065.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-14-results.test.ts. Reuse mission fixtures and keep each named check independent.

P065.16 | missing file | was test/rules/mission-14.test.ts. Now test/rules/mission-14-results.test.ts. Reuse mission fixtures and keep each named check independent.

P065.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P065.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P065.21 | missing file | Record the explicit no-data outcome in specs/P065/playtest.md. Revisit after three phone results.

P065.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-14-results.test.ts. Reuse mission fixtures and keep each named check independent.

P066.04 | missing file | was test/rules/mission-15.test.ts. Now test/rules/mission-07.test.ts, test/rules/mission-15.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P066.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P066.09 | missing file | was test/rules/mission-15.test.ts. Now test/rules/mission-15-results.test.ts. Reuse mission fixtures and keep each named check independent.

P066.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-15-results.test.ts. Reuse mission fixtures and keep each named check independent.

P066.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-15-results.test.ts. Reuse mission fixtures and keep each named check independent.

P066.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P066.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-15-results.test.ts. Reuse mission fixtures and keep each named check independent.

P066.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P066.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-15-results.test.ts. Reuse mission fixtures and keep each named check independent.

P066.16 | missing file | was test/rules/mission-15.test.ts. Now test/rules/mission-15-results.test.ts. Reuse mission fixtures and keep each named check independent.

P066.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P066.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P066.21 | missing file | Record the explicit no-data outcome in specs/P066/playtest.md. Revisit after three phone results.

P066.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-15-results.test.ts. Reuse mission fixtures and keep each named check independent.

P067.03 | missing file | was test/rules/mission-16.test.ts. Now test/rules/mission-06.test.ts, test/rules/mission-16.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P067.04 | missing file | was test/rules/mission-16.test.ts. Now test/rules/mission-06.test.ts, test/rules/mission-16.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P067.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P067.09 | missing file | was test/rules/mission-16.test.ts. Now test/rules/mission-16-results.test.ts. Reuse mission fixtures and keep each named check independent.

P067.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-16-results.test.ts. Reuse mission fixtures and keep each named check independent.

P067.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-16-results.test.ts. Reuse mission fixtures and keep each named check independent.

P067.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P067.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-16-results.test.ts. Reuse mission fixtures and keep each named check independent.

P067.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P067.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-16-results.test.ts. Reuse mission fixtures and keep each named check independent.

P067.16 | missing file | was test/rules/mission-16.test.ts. Now test/rules/mission-16-results.test.ts. Reuse mission fixtures and keep each named check independent.

P067.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P067.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P067.21 | missing file | Record the explicit no-data outcome in specs/P067/playtest.md. Revisit after three phone results.

P067.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-16-results.test.ts. Reuse mission fixtures and keep each named check independent.

P068.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P068.09 | missing file | was test/rules/mission-17.test.ts. Now test/rules/mission-17-results.test.ts. Reuse mission fixtures and keep each named check independent.

P068.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-17-results.test.ts. Reuse mission fixtures and keep each named check independent.

P068.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-17-results.test.ts. Reuse mission fixtures and keep each named check independent.

P068.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P068.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-17-results.test.ts. Reuse mission fixtures and keep each named check independent.

P068.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P068.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-17-results.test.ts. Reuse mission fixtures and keep each named check independent.

P068.16 | missing file | was test/rules/mission-17.test.ts. Now test/rules/mission-17-results.test.ts. Reuse mission fixtures and keep each named check independent.

P068.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P068.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P068.21 | missing file | Record the explicit no-data outcome in specs/P068/playtest.md. Revisit after three phone results.

P068.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-17-results.test.ts. Reuse mission fixtures and keep each named check independent.

P069.02 | missing file | was test/rules/mission-18.test.ts. Now test/rules/mission-18.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P069.02 | wrong fact | The one authored ice patch at (80,217) has radius 84. Pin the exact 4 px lip and non-solid status. Keep the original bounds on everything else.

P069.04 | wrong fact | The blizzard still caps sight during a flare. Require the real combined value and the isolated night value.

P069.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P069.09 | missing file | was test/rules/mission-18.test.ts. Now test/rules/mission-18-results.test.ts. Reuse mission fixtures and keep each named check independent.

P069.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-18-results.test.ts. Reuse mission fixtures and keep each named check independent.

P069.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-18-results.test.ts. Reuse mission fixtures and keep each named check independent.

P069.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P069.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-18-results.test.ts. Reuse mission fixtures and keep each named check independent.

P069.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P069.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-18-results.test.ts. Reuse mission fixtures and keep each named check independent.

P069.16 | missing file | was test/rules/mission-18.test.ts. Now test/rules/mission-18-results.test.ts. Reuse mission fixtures and keep each named check independent.

P069.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P069.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P069.21 | missing file | Record the explicit no-data outcome in specs/P069/playtest.md. Revisit after three phone results.

P069.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-18-results.test.ts. Reuse mission fixtures and keep each named check independent.

P070.03 | missing file | was test/rules/mission-19.test.ts. Now test/rules/mission-09.test.ts, test/rules/mission-19.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P070.04 | missing file | was test/rules/mission-19.test.ts. Now test/rules/mission-09.test.ts, test/rules/mission-19.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P070.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P070.09 | missing file | was test/rules/mission-19.test.ts. Now test/rules/mission-19-results.test.ts. Reuse mission fixtures and keep each named check independent.

P070.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-19-results.test.ts. Reuse mission fixtures and keep each named check independent.

P070.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-19-results.test.ts. Reuse mission fixtures and keep each named check independent.

P070.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P070.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-19-results.test.ts. Reuse mission fixtures and keep each named check independent.

P070.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P070.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-19-results.test.ts. Reuse mission fixtures and keep each named check independent.

P070.16 | missing file | was test/rules/mission-19.test.ts. Now test/rules/mission-19-results.test.ts. Reuse mission fixtures and keep each named check independent.

P070.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P070.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P070.21 | missing file | Record the explicit no-data outcome in specs/P070/playtest.md. Revisit after three phone results.

P070.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-19-results.test.ts. Reuse mission fixtures and keep each named check independent.

P071.03 | missing file | was test/rules/mission-20.test.ts. Now test/rules/mission-10.test.ts, test/rules/mission-20.test.ts, test/rules/mission-world.ts. Reuse mission fixtures and keep each named check independent.

P071.05 | wrong fact | The first export bucket covers [0, 10) seconds, as specified by the 300-step check.

P071.09 | missing file | was test/rules/mission-20.test.ts. Now test/rules/mission-20-results.test.ts. Reuse mission fixtures and keep each named check independent.

P071.10 | missing file | was test/app/progress.test.ts. Now test/rules/mission-20-results.test.ts. Reuse mission fixtures and keep each named check independent.

P071.11 | missing file | was test/app/economy.test.ts. Now test/rules/mission-20-results.test.ts. Reuse mission fixtures and keep each named check independent.

P071.12 | missing file | was src/app/boards.ts, test/app/boards.test.ts. Now test/app/boards.test.ts. Reuse mission fixtures and keep each named check independent.

P071.14 | missing file | was test/app/results.test.ts. Now test/rules/mission-20-results.test.ts. Reuse mission fixtures and keep each named check independent.

P071.14 | wrong fact | Verify the current reference outcome via the live tip selector after the cover correction.

P071.15 | missing file | was test/app/tutorial.test.ts. Now test/rules/mission-20-results.test.ts. Reuse mission fixtures and keep each named check independent.

P071.16 | missing file | was test/rules/mission-20.test.ts. Now test/rules/mission-20-results.test.ts. Reuse mission fixtures and keep each named check independent.

P071.16 | wrong fact | Keep the full export comparison after intentional contact and weapon corrections.

P071.17 | wrong fact | 1,200 seconds spans restarts. Retain the prescribed three samples and record all three p99 values.

P071.21 | missing file | Record the explicit no-data outcome in specs/P071/playtest.md. Revisit after three phone results.

P071.23 | missing file | was test/rules/design.test.ts. Now test/rules/mission-20-results.test.ts. Reuse mission fixtures and keep each named check independent.

P072.02 | missing file | The five screen boxes already fit. Mirror the three localized lobby labels in the existing design data export.

P072.08 | missing file | Use the shared score for the saved run summary as well as the Endless controller.

P072.10 | missing file | The report renderer owns the recap buttons and the final layout, reusing the existing Endless view.

P072.14 | missing file | Send the settled seconds through the existing one-time call in the Web shell.

P072.16 | missing file | Group pure Endless wave checks in test/rules/endless-wave.test.ts to isolate them from full core tests.

P072.17 | missing file | Group pure Endless wave checks in test/rules/endless-wave.test.ts to isolate them from full core tests.

P072.19 | missing file | Group pure Endless wave checks in test/rules/endless-wave.test.ts to isolate them from full core tests.

P072.20 | missing file | Group pure Endless wave checks in test/rules/endless-wave.test.ts to isolate them from full core tests.

P073.11 | missing file | Main supplies the existing localizer to the flag controller. The caption fits without changing the box.

P073.19 | missing file | The localized labels are in the design mirror already. Test both button gates.

P073.21 | missing file | Keep the original exact ad list test in sync with the credits guard.

P073.23 | missing file | Test timed card presses in the dedicated story suite.

P074.09 | missing file | Pause needs the switch and a frozen WebGL frame must refresh as soon as blood is cleared.

P074.13 | missing file | Guard the actual drawing transform. The localized labels are already in both data tables.

P074.15 | missing file | The fifth row also needs the settings renderer. Web input is covered in P074.27.

P075.10 | missing file | Use the shared warnFill fraction in the tactical view and the 3D blast pool.

P075.11 | missing file | Both views now use RAIL_SECONDS. Check the live 3D rail pool too.

P075.11 | wrong fact | Mission 4 has no sniper wave. Mission 5 does.

P075.14 | missing file | The report renderer in outcome.ts owns the animation clock.

P075.16 | missing file | The pose test and helper are in place. The cards are painted by card-face.ts and timed from main.ts.

P075.17 | missing file | The tested coin counter is ready. Forward skip state from the live report through outcome.ts.

P075.18 | missing file | Verify the first frame and boundary tick in the existing effects test.

P075.19 | missing file | Verify the first frame and boundary tick in the existing effects test.

P075.20 | missing file | Verify the first frame and boundary tick in the existing effects test.

P075.21 | missing file | The 3D frame cache needs to update as the ring expands during a frozen tick.

P075.22 | missing file | The named grey comes from the shared palette.

P076.04 | missing file | Keep the fake WebAudio fixture aligned with the focused engine test.

P076.18 | missing file | The shared mixer is in place. Test keyboard and touch unlock with the live game loop.

P076.19 | missing file | The UI helper is ready. The outcome renderer owns the on-screen star and coin values.

P076.21 | missing file | Both weather paths now share the same blizzard cadence.

P077.10 | missing file | The effects fixture already has this name. Keep music scheduling and gain assertions in fake-music.ts.

P077.14 | missing file | The fake gain node needs to handle cancellation at the crossfade boundary.

P078.14 | missing file | Mission creation and both drawing paths live in src/web/main.ts. Update the previous integration assertion to check the complete look.

P079.02 | missing file | Keep the read-only storage fixture ahead of the new version in both slots.

P079.07 | missing file | The browser owns mission rendering in src/web/main.ts, not app/loop.ts.

P079.08 | missing file | Text rendering is split across field modules. The WebGL overlay needs the same preference.

P079.09 | missing file | The header and lower panels own the HUD layout.

P079.11 | missing file | Mirror projected warnings as well as the tactical HUD and live touch target.

P079.14 | missing file | The scrim is owned by the field header.

P079.16 | missing file | Separate preference checks into comfort-options.test.ts. Old same-tick resets in two tests contradicted the flash limit. Preserve the original lifetime and check the new repeat guard.

P079.17 | missing file | Keep skip, radio, vibration and persistence cases together in comfort-options.test.ts.

P079.18 | missing file | The browser starts the story controller. Use its existing clock and pass the saved choice from the browser.

P079.19 | missing file | The web haptics adapter is also used by the browser, guard both paths.

P079.20 | missing file | Keep the checks in the owning rendering module and the preferences fixture.

P079.21 | missing file | Header, objectives, boss bar, power timers, radio and rifle cards are drawn by separate render modules.

P079.22 | missing file | Mirror the new strings without touching recorded mission runs.

P079.23 | missing file | Update ordered route and screen fixtures for the new settings page.

P079.24 | missing file | Bind the existing save callback in the browser controller and exercise disk reload in comfort-options.test.ts.

P079.02, .08, .11, .16, .21 and .23 | missing file | Split the integrated renderer and compatibility checks into P079.26–.29 to keep each verification local to at most three files. The early implementation commits span the affected modules. The 3D locator needed an additional fix when timers moved.

P080.03 | missing file | Refresh design/data.json and isolate the three-language checks from catalogue lookup.

P080.10 | missing file | The controller keeps one pending item in a separate transaction module.

P080.11 | missing file | The shop flow handles the transaction independently of the renderer.

P080.13 | missing file | The shop flow handles the transaction independently of the renderer.

P080.19 | missing file | The shop flow handles the transaction independently of the renderer.

P080.20 | missing file | The shop flow handles the transaction independently of the renderer.

P081.03 | missing file | Bonus goals already persist in save.marks, so derive the two mission lists in medals.ts to keep one source and preserve legacy saves.

P081.23 | missing file | The controller lives in main.ts and a screen test checks scroll and clipping. Existing screens.ts supplies all bounds.

P081.24 | missing file | Place the seven drawn shapes in medal-icon.ts and verify each family without changing the combat renderer.

P082.12 | missing file | Keep the existing design boxes and cover the view in the native canvas test.

P082.13 | missing file | Animate from the main scene clock and test the ready pulse in isolation.

P082.15 | missing file | Use the verified storage adapter through the main controller, with its own repeat-tap test.

P082.17 | missing file | Update the existing claim fixture to the typed daily reply.

P083.09 | missing file | Check localization in records-screen.test.ts.

P083.13 | missing file | Use the dedicated controller or screen test to verify the board independently.

P083.15 | missing file | Use the dedicated controller or screen test to verify the board independently.

P083.16 | missing file | Use the dedicated controller or screen test to verify the board independently.

P083.17 | missing file | Cache reading and display formatting have separate controller and rendering tests.

P083.19 | missing file | Use the dedicated controller or screen test to verify the board independently.

P083.20 | missing file | Connect the board in main.ts through its own controller and exercise both route transitions.

P083.23 | missing file | Use the dedicated controller or screen test to verify the board independently.

P083.24 | missing file | Persist through the board logic, leaving drawing free of side effects.

P094.13 | missing file | Use the live rendering and input modules. Exercise the affected path separately from physical phone measurements.

P094.14 | missing file | Use the live rendering and input modules. Exercise the affected path separately from physical phone measurements.

P094.22 | missing file | Use the live rendering and input modules. Exercise the affected path separately from physical phone measurements.

P094.08 | missing file | Use the live rendering and input modules. Exercise the affected path separately from physical phone measurements.

P094.11 | missing file | Use the live rendering and input modules. Exercise the affected path separately from physical phone measurements.

S001.18 | missing file | was: tools/chrome.ts was read-only and a 30 s screenshot timeout interrupted the 120-frame WATCH | now: allow tools/chrome.ts to give rendering and screenshots up to 180 s per call, preserving every tick and the original check.

S002.10 | missing file | was: src/core2/data/index.ts was read-only despite the card's radius export | now: allow src/core2/data/index.ts to hold the specified 0.35 m radius under rule 10, preserving the original check.

S002.11 | missing file | was: the typed World2 fixture in test/core2/types.test.ts could not initialize the new required nextId | now: allow that fixture to initialize nextId above its highest entity ID, preserving the original check.

S003.02 | missing file | was: src/core2/data/index.ts was read-only despite the new stick thresholds | now: allow the data table to hold the specified 0.15 and 0.65 thresholds under rule 10 and add optional Soldier.gait through the types register, preserving the original check.

S003.05 | missing file | was: the stick data table was omitted from Change | now: allow src/core2/data/index.ts to hold the specified 0.95 full push and nine-tick release window under rule 10, preserving the original check.

S003.06 | missing file | was: the stance timing data file was omitted from Change | now: allow src/core2/data/index.ts to hold the 0.25-second crouch timing and add optional Soldier.change through the types register, preserving the original check.

S003.07 | missing file | was: the stance timing data file was omitted from Change | now: allow src/core2/data/index.ts to hold the specified 0.6-second prone timing under rule 10, preserving the original check.

S003.09 | missing file | was: the world initializer was omitted from Change | now: allow src/core2/world.ts to initialize stamina and lockTicks at creation and add the two optional Soldier fields through the types register, preserving the original check.

S003.10 | missing file | was: the climbing stamina data file was omitted from Change | now: allow src/core2/data/index.ts to hold the specified 6 stamina per second and add optional Soldier.action through the types register, preserving the original check.

S003.11 | missing file | was: the exhaustion timing data file was omitted from Change | now: allow src/core2/data/index.ts to hold the specified 1.5-second lock under rule 10, preserving the original check.

S003.12 | missing file | was: the load and multiplier data file was omitted from Change | now: allow src/core2/data/index.ts to hold the specified 0.8 boundary and 1.25 multiplier, with optional Soldier.load and Soldier.heavy fields added through the types register.

S003.15 | missing file | was: the collision substep data file was omitted from Change | now: allow src/core2/data/index.ts to hold the specified 0.1 m limit under rule 10, preserving the original check.

S003.16 | missing file | was: the movement threshold data file was omitted from Change | now: allow src/core2/data/index.ts to hold the specified 1 mm still threshold under rule 10, preserving the original check.

S003.17 | missing file | was: stride data and the shared shape containment helper were omitted from Change | now: allow src/core2/data/index.ts to hold stride lengths, export containment from src/core2/scenario.ts for zone checks, and add the optional stride field and step event through the types register.

S004.08 | missing file | was: the data table was read-only despite the new 1.5 m threshold | now: allow src/core2/data/index.ts to hold the specified target-side cover distance under rule 10, preserving the original check.

S004.09 | missing file | was: the 3 m ground difference threshold had no data file in Change | now: allow src/core2/data/index.ts to hold that limit under rule 10, preserving the original check.

S004.12 | missing file | was: the data file for the per-cover damage multiplier was omitted from Change | now: allow src/core2/data/index.ts to hold the specified 0.5 multiplier, preserving the original check.

S004.13 | missing file | was: no shared data file was listed for the 10 m grid | now: allow src/core2/data/index.ts to hold the specified cell size under rule 10, preserving the original check.

S004.18 | missing file | was: the lamp sight radius data file was omitted from Change | now: allow src/core2/data/index.ts to hold the specified 10 m radius under rule 10, preserving the original check.

S005.02 | wrong fact | was: the card treated its playable rhythm list as the authored modes list | now: keep the authored modes and their parity test intact; multi-round cadence adds burst to the playable modes of the SMG, AK, and LMG.

S005.03 | missing file | was: no data file was listed for the range tail and cutoff | now: allow src/core2/data/index.ts to hold the documented 0.35 factor and 15% extension under rule 10.

S005.04 | missing file | was: no data file was listed for the running accuracy multiplier | now: allow src/core2/data/index.ts to hold the documented 0.5 multiplier under rule 10.

S005.05 | missing file | was: no data file was listed for the target factors and angle and speed thresholds | now: allow src/core2/data/index.ts to hold the specified factors and thresholds under rule 10, and add optional actor velocity through the types register.

S005.06 | missing file | was: the shared aim table was omitted from Change | now: allow src/core2/data/index.ts to hold the documented 0.02 and 0.95 hit-chance limits under rule 10, preserving the original check.

S005.08 | missing file | was: the shared data table was omitted from Change | now: allow src/core2/data/index.ts to hold the specified 0.6 bloom cap and 1.5 interval delay under rule 10 and add an optional idle tick counter through the types register, preserving the original check.

S005.13 | missing file | was: no data file was listed for the target occlusion timeout | now: allow src/core2/data/index.ts to hold the specified 2 s timeout under rule 10, with the optional soldier tap state added through the types register.

S005.16 | missing file | was: the shared data table was omitted from Change | now: allow src/core2/data/index.ts to hold the specified 0.5–2 m miss radius under rule 10 and add hit, miss and kill through the event register, preserving the original check.

S006.05 | missing file | was: no shared data file was listed for the 34 weight threshold | now: allow src/core2/data/index.ts to hold the threshold under rule 10; S006.28 already completed the world and type initialization.

S006.11 | missing file | was: the swap caller lacked access to the event queue for reload cancellation | now: allow src/core2/step.ts to pass the world into startSwap and add reload_cancel through the event register.

S006.15 | missing file | was: the live fire-stage integration was omitted from Change | now: allow src/core2/step.ts to start automatic reload; S006.36 already completed world creation and settings types.

S006.16 | missing file | was: no shared data file was listed for the quarter-magazine threshold | now: allow src/core2/data/index.ts to hold the specified fraction under rule 10.

S006.18 | missing file | was: addItem and scenario item copying could not retain attached gun state | now: allow src/core2/world.ts to copy payloads and coordinate drop ownership; optional drop state and item payload use the types register.

S006.19 | missing file | was: the scoped files could not atomically replace a picked up item with the former gun | now: allow src/core2/world.ts to own the item transfer and use the types register for the optional held take input state.

S006.20 | missing file | was: the world defaults were inaccessible to the replay recorder | now: allow src/core2/world.ts to share the effective configuration defaults, keeping default version-one logs sparse.
