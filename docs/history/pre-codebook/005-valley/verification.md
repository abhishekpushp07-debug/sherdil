# First 3D field build

Source 29f4955. The offline file was 1,470,181 bytes and SHA-256 94cde6a8d3352c09626687cf1ee89f1c2503e0ea119c3e595e08299a325d2ded. The alternative view uses the original top-down renderer. Game simulation and mission balance were unchanged during this phase.

## What ran

- Strict typecheck, local build, translation parity and both HTML output paths passed. All 150 tests passed including 20 golden replays. Focused contracts exercised projection, rig movement, actor reuse, occlusion and frame purity.
- Headless Chromium with WebGL 2 and software rendering displayed the title in the three launch languages and played the same missions as the tactical path. The opening panorama is an original still for the distant mountains. The closer terrain, trees, people, buildings and shadows are meshes rendered from the perspective camera.
- Captured mission 16 at seed 1999 with a returning test profile, starting after 7.7 seconds. The six-second 540×960 clip comprises 180 frames stepped at simulation time. Movement and autonomous firing raised kills from zero to two. WebGL calls sampled at one-second intervals were 22, 26, 23, 27, 25 and 28. That is a draw count, not a frame rate. Rendering the clip took longer than its playback duration.
- On the 3D mission 1 pilot, the upgrade appeared at the 268th 100 ms interval, with 34 draw calls and zero queued frames. Pressing 1 resumed level 2 with 9 kills. A separate longer scripted sequence timed out taking a screenshot after queuing hundreds of frames, so the short pilot checked draw calls, screen labels and queue state directly.
- In mission 2 the switch to overhead and back, forced WebGL loss, restoration during pause, and startup without WebGL all passed. On a 360 CSS pixel viewport the final 3D backing size was 450×800 with 720×1280 HUD. A paused resize redrew once at 720×1280 and then idled.
- Across three mission entries and exits, tracked browser allocations returned each time to 3 buffers, 5 textures, 3 framebuffers, 0 renderbuffers, 2 vertex arrays and 6 programs. The GPU counts refer to the stage before final camera and cover refinements. A separate disposal test verifies shared materials, texture slots and instance buffers are released once.
- Visual evidence for the field includes the title, mission 1 opening and a step behind the central post. The foreground timber faded while the soldier remained visible. Small-screen keyboard and touch were exercised. No physical handset, sustained hardware frame rate, deployment or 90-point artistic rating is claimed.

## Open work

The current art is a procedural first pass. Faces are covered. Missions share a valley environment, including the bridge encounters, which still need distinct locations. The original illustrated story cards and flat mission menus remain. Continue with the new Code Book and retain the revised naturalistic 3D direction. Quality targets are tracked separately in docs/QUALITY.md.
