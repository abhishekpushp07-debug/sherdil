# Phase 004 • Readable combat status and field navigation

Make the next mission action clear on small screens. Delivery stops, casualties and the climb summit may be thousands of world units away. Players need a cue when the current objective leaves the view and a readable indication of what remains. Preserve the deterministic core and its camera, lighting, target rules and data.

## Acceptance

- Every objective has a correct live status. Use the current delivery stop, next casualty or return base, hold zone, climb summit or a known mission target. No markers for random spawns, pickups, hidden threats or completed tasks.
- Offscreen cues use camera coordinates. They stay outside the player's aim area, HP and josh bars, timers, pause control, radio captions, weapon strip and active power indicators. No directional cue over a visible marker. Avoid flicker at boundaries.
- Support Hinglish, Hindi and English on the 720×1280 logical canvas. Provide clear labels or distinct shapes, preserve the existing text keys and improve legibility at 360×640. No external media or extra dependencies.
- Keep touch and keyboard behavior, autonomous fire and upgrades, idle rendering and all pause transitions intact. Never advance simulation, consume RNG or write a profile in drawing code.
- Verify relevant fast contracts, representative phone-sized renders and a real mission journey. Distinguish generated screen fixtures from browser gameplay. Reuse the previous golden evidence if no rule or dependent code changed and the project checks allow this.

The HUD is shared by the web client and headless drawing tools. Keep its implementation in render, with no app, DOM or network dependencies. The existing drawWorld entry point stays usable from the original callers. Check defs and reusable helpers before adding code.
