# Sherdil in 3D

## What is playable

Open the self-contained HTML in a WebGL 2 browser. Move with a drag, WASD or the arrow keys. The soldier aims and fires automatically. Pause with P or Escape to change between the 3D and overhead views. Returning to the title does not require a connection.

The title camera settles after 3.25 seconds. A separate 1.5-second move opens Mission 1 close to the soldier and eases out to the standard view. Reduced-motion users see the resting composition immediately. The first six story frames use original still artwork, including the same red kite above the meadow and later on the grass. The distant mountain skyline in clear weather also uses an original still. Terrain, the near mountain walls, trees, structures, cover and character motion use the live 3D scene.

## Visual checks

These changes are tracked separately from the original Code Book tasks.

| Change | Evidence | Limits |
| --- | --- | --- |
| V001.01 | A skinned uniform with shaped sleeves, straps, a fitted pack and helmet uses 22,736 hero triangles, down from 23,020. The crowd uses the original lighter geometry. | The playable character has a covered face. The close portrait in the story is a still. |
| V001.02 and V001.05 | Both bridge missions have timber decks, weathering, trusses and masonry. In phone-size Chromium, leaving the defended area triggered the grace period, and returning restored the hold objective. | The river is easiest to see near the edges of the bridge. |
| V001.03 | In the steady sideways and reverse cases, the mean drift per planted-foot sample stays below 2.4 cm. The previous lateral case measured 26.9 cm. Reversal and stopping have separate regression cases. | Speed changes and sharp turns can still show sliding. |
| V001.04 and V001.06 | Snow in missions 8 and 18 moves in world space. Browser checks covered daylight, night, pause and resume. A test exercises the warm flare fading back to moonlight. | Weather and light never extend targeting range. No physical handset timing is available. |
| V001.07 | Chromium rendered all six story frames, text bounds, navigation and completion in each of the three language settings. | The later epilogue artwork still uses the earlier drawing system. |
| V001.08 | A grounded boot leaves an oriented mark on snow. Tests cover stopping, surfaces, buffer reuse and disposal. | The trail retains at most 28 impressions. |
| V001.09 | Chromium verified motion, the settled frame with no remaining animation request, reduced motion and immediate story navigation. | This is a short launch movement. Menus stay still when idle. |
| V001.10 | Synthesized shots, impacts and explosions share cached buffers. Offline browser tests measured a peak of 0.644 under stress and zero when muted. | Physical speakers and headphones remain untested. |
| V001.12 and V001.13 | Each mission has a location image. Chromium matched every English briefing with the correct image and sampled four in each other language. The three languages spell out minimum kills and time and damage limits. | The location images are stills. |
| V001.14 | Foam and ripples move at different speeds in both crossings. The water at the edge of mission 16 changed during play and stayed pixel-identical across paused captures. | The current is cosmetic. |
| V001.15 and V001.22 | A resting ally braces against the ground. Entering the lift near the ally transfers weight to the moving carrier. The automated player won missions 4 and 14 with seed 1999. All three pickups reached shoulder height. Results matched the runs without rendering. | The game allows a 4.5 m pickup distance. At the outer edge an ally can slide toward the player. The carrier still holds the rifle. |
| V001.16 | New helmet fabric, seams and pack straps use the existing 512 × 256 atlas and hero triangle budget. The settled title queued no further frames in Chromium. | Small stitches soften at phone size. |
| V001.17 | The 3D missions use one reusable wind loop with stronger gusts in blizzards. Browser checks covered mute, pause, blur, restart, return to menu and overhead play. | The preview video is silent. |
| V001.18 to V001.20 | The first post now has a pitched roof with snow and stone infill. The truck carries supplies and a spare wheel. Both fit their collision circles, each in one draw. Ambient contact shadows use the existing ground vertices. | The truck is stationary. The baked contact shadow is subtle on low-resolution terrain. |
| V001.21 and V001.23 | Wind flexes the tree crowns with the simulation clock. A regression test measures exposed steep cliffs and snow-retaining shelves in the opening valley. | The daylight background beyond the ridges is a static panorama. |
| V001.24 | A short exhale follows the opening head movement. The portrait used one extra draw while the breath was visible and settled with no further animation scheduled. | The effect is limited to the opening camera move. |

## Field and movement checks

| Change | Evidence | Limits |
| --- | --- | --- |
| V002.01 and V002.02 | Delivery stops show supplies descending and settling on skids. In Chromium, footfalls used the 160 ms snow sound in Mission 1 and 150 ms timber sound on the bridge in Mission 16. Idle and pause checks passed. | The sound tests measured the scheduled buffers. |
| V002.03 and V002.05 | Weathered outcrops use 153 triangles per boulder and a shared granite texture. Daylight haze preserves exposed rock on longer routes. | The blizzard sight rules remain in effect. |
| V002.04 and V002.06 | A shouldered idle stance holds both grips while breathing. Full-speed forward ankle reach fell from 63.5 cm to 38.1 cm. The minimum knee bend rose from 7.7° to 18.6°. The back foot now pushes off the toe. | These are measurements from an animated rig. The movement has no motion-capture source. |
| V002.07 | Humanoid foes and allies step along their travel direction while keeping their aim. The strafe and retreat tests measured mean planted slip below 2.4 cm per sample. | The rules supply a shared aim direction for allies. |
| V002.08 | Three distant snow spurs carry the tree line higher with no increase in ridge triangles or draw calls. The effect is clearest in Missions 1 and 3. | Deep haze still softens the most distant terrain. |
| V002.09 | The first mission starts 3.8 m from the soldier and 0.9 m above ground. The player can move through the opening. Tests cover 32 headings and reduced motion. | The field of view covers less ground while close. No enemy appeared in the first 45 sampled ticks. |

## Capture method

The 20-second sample opens with four seconds of the title from `f4475ef` and four seconds of the new Mission 1 deployment from `b8989f9`. The last 12 seconds show missions 16, 8 and 18 from `6a9557c`, before the snow footprints, updated uniforms and session seed handling. The capture used Chromium with software WebGL, scripted input and a returning test profile. The silent file has 600 frames at 30 frames per second, 540 × 960. Playback timing does not establish a device frame rate.

The [quality rubric](QUALITY.md) describes the remaining device, visual and human checks. No review scores have been assigned.
