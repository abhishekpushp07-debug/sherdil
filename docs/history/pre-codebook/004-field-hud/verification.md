# Phase 004 verification

Integrated source 5256aa6. The revised 3D brief arrived after .21. The remaining field controls and pause state were checked against the tactical renderer before connecting the new view. Phase 005 tracks the perspective view separately.

- The five focused test files for destination, navigation, status, field-stick and HUD passed 28/28. Coverage includes the exact bridge failure boundary, both casualty returns, scrolling cameras, night sight, the 1,536 cue placements and unchanged next-step simulation after repeated real draws.
- The isolated .26 merge base passed 121/121 including all 20 golden replays. On the integrated branch, typecheck, build, offline file parity, design string mirror and diff checks passed. No mission tuning changes.
- Headless Chromium at 360×640 verified the supply cue disappeared when the first ring entered the view. Pointer pause, P and Escape worked. Paused delivery, bridge grace and Endless displayed the same values as active play, with no queued frames during pause or card selection. Choosing a card resumed Level 2.
- Captured drag on a letterboxed viewport remained clamped to 60 logical units through the edge. Release stopped movement. The raised caption cleared the soldier and rescue base at y=1130. It lowers again at y<980 and can overlap the old base after departure. The control and objective cue stayed in the reserved area.
- A scripted browser run using the real game loop at seed 1999 finished mission 1 with 3 stars, 392 kills, one settlement write and the LMG unlock. Records returned to that result without paying twice. Next opened mission 2's briefing.
- Render fixtures checked 48 bearings and icons, zero/critical/full/capped bars, all eight objective modes, timed powers, four weapon slots and wrapped radio messages in three languages. These are synthetic states. No physical handset or server claim.
