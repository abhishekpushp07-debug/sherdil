# Sherdil in 3D

## What is playable

Open the self-contained HTML in a WebGL 2 browser. Move with a drag, WASD or the arrow keys. The soldier aims and fires automatically. Pause with P or Escape to change between the 3D and overhead views. Returning to the title does not require a connection.

The camera moves once at launch and stops after 3.25 seconds. Reduced-motion users see the resting composition immediately. The first six story frames use original still artwork, including the same red kite above the meadow and later on the grass. The distant mountain skyline in clear weather also uses an original still. Terrain, the near mountain walls, trees, structures, cover and character motion use the live 3D scene.

## Visual checks

These changes are tracked separately from the original Code Book tasks.

| Change | Evidence | Limits |
| --- | --- | --- |
| V001.01 | A skinned uniform with shaped sleeves, straps, a fitted pack and helmet uses 22,736 hero triangles, down from 23,020. The crowd uses the original lighter geometry. | The playable character has a covered face. The close portrait in the story is a still. |
| V001.02 and V001.05 | Both bridge missions have timber decks, weathering, trusses and masonry. In phone-size Chromium, leaving the defended area triggered the grace period, and returning restored the hold objective. | The river surface beneath the bridge is static. |
| V001.03 | In the steady sideways and reverse cases, the mean drift per planted-foot sample stays below 2.4 cm. The previous lateral case measured 26.9 cm. Reversal and stopping have separate regression cases. | Speed changes and sharp turns can still show sliding. |
| V001.04 and V001.06 | Snow in missions 8 and 18 moves in world space. Browser checks covered daylight, night, pause and resume. A test exercises the warm flare fading back to moonlight. | Weather and light never extend targeting range. No physical handset timing is available. |
| V001.07 | Chromium rendered all six story frames, text bounds, navigation and completion in each of the three language settings. | The later epilogue artwork still uses the earlier drawing system. |
| V001.08 | A grounded boot leaves an oriented mark on snow. Tests cover stopping, surfaces, buffer reuse and disposal. | The trail retains at most 28 impressions. |
| V001.09 | Chromium verified motion, the settled frame with no remaining animation request, reduced motion and immediate story navigation. | This is a short launch movement. Menus stay still when idle. |

## Capture method

The 12-second gameplay sample was recorded from commit `6a9557c` in Chromium with software WebGL, scripted input and a returning test profile. It shows mission 16, mission 8 and mission 18 in that order. Each image is a rendered gameplay frame. The 360 frames are encoded at 30 frames per second at 540 × 960 without audio. The capture predates the new snow footprints and session seed handling. Playback timing does not establish a device frame rate.

The [quality rubric](QUALITY.md) describes the remaining device, visual and human checks. No review scores have been assigned.
