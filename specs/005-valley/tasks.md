Converged 2026-12-21

# 005 • First playable valley

Use strict TypeScript, no core changes. Check each changed module with the relevant focused test or render and typecheck. Run the offline build for integrated visuals. Add code in src/render/valley and test/app, with src/web and tools/build.ts for integration. Do not check off work from separate branches until integrated and verified.

- [x] P005.01 [ASTRA] Pin a local Three.js renderer, declarations and redistribution notice. Check offline bundle feasibility and WebGL2 support.
- [x] P005.02 [ASTRA] Build a proportioned human field rig with articulated limbs, head, joints and grounded feet. Test dimensions and mirrored limbs.
- [x] P005.03 [ASTRA] Equip the soldier with layered fabric, field gear, fitted helmet, boots and gloves. Inspect front and back.
- [x] P005.04 [ASTRA] Fit the carried rifle to the shoulders and hands. Verify the weapon and grip during poses.
- [x] P005.05 [ASTRA] Animate breathing, stepping and run cycles with individual joint pose and foot lift. Check repeatability at equal times.
- [x] P005.06 [ASTRA] Provide visually distinct neutral opponents and allies with shared reusable rig resources. Verify separation and reuse.
- [x] P005.07 [ASTRA] Create layered 3D ridges, rock strata and snow caps with differentiated light and shadow. Check geometry and silhouette.
- [x] P005.08 [ASTRA] Add detailed playable terrain with snow, earth and stony variation aligned to simulation coordinates. Check anchoring during movement.
- [x] P005.09 [ASTRA] Add three-dimensional evergreen forest clusters, distant depth and open playable lanes. Check tree placement and draw budget.
- [x] P005.10 [SOL] Model rock and sandbag cover at simulation radii with shaded faces. Check obstacle alignment.
- [x] P005.11 [SOL] Model the timber post and disabled truck. Check silhouettes and placement.
- [x] P005.12 [SOL] Model ice and barbed wire with separate surface treatments. Verify close and distant views.
- [x] P005.13 [SOL] Provide distinct bunker, artillery and drone models with pivoting direction. Check kind coverage.
- [x] P005.14 [ASTRA] Project mission coordinates to a perspective view with an inverse bearing for offscreen objectives. Verify axes, near plane and off-centre goals.
- [x] P005.15 [ASTRA] Integrate an original Kashmir mountain sky plate and atmospheric light in an offline 3D scene. Verify embedded output.
- [x] P005.16 [ASTRA] Render a close establishing view of the soldier facing the valley behind the launch tribute. Inspect all languages and title legibility.
- [x] P005.17 [ASTRA] Drive player motion and facing from live simulation, including idle, travel and stopping. Verify camera tracking.
- [x] P005.18 [ASTRA] Synchronize visible enemy and companion actors with world identities, positions and night sight. Check spawning and removal.
- [x] P005.19 [SOL] Render pickups and active mission zones in world space. Check progress, rescue and summit.
- [x] P005.20 [SOL] Draw live shots, blast hazards, aim lines and effects in the scene. Check expiration.
- [x] P005.21 [ASTRA] Composite gameplay with existing localized HUD and perspective navigation. Verify pause, resumed play and choices.
- [x] P005.22 [ASTRA] Keep a tactical alternative and recover from context or initialization failure. Verify forced WebGL loss and unsupported devices.
- [x] P005.23 [ASTRA] Check clean transitions, stable resource counts and no simulation mutation while rendering.
- [x] P005.24 [ASTRA] Verify integrated gameplay in the built file. Record image evidence, profiling limits and remaining gaps.
- [x] P005.25 [ASTRA] Improve framing after the first field review. Keep the entire moving figure visible, show more of the treeline and check forward and rear cues at the new pitch.
- [x] P005.26 [ASTRA] Reduce fragment work on small screens without compromising HUD sharpness. Measure the actual backing surfaces and deduplicate repeated same-tick draws.
- [x] P005.27 [ASTRA] Keep the centred character visible behind tall cover and distinguish the edge of the traversable map. Check near, far and facing-away transitions.
