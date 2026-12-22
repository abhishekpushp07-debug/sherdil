# S001 evidence

- S001.15 SEE `npm run see -- card` → `out/see/card.png` (1280 × 720). The text “seed 1999 tick 90” sits above three solid squares, red, green and blue from left to right.
- S001.16 SEE `npm run see -- mission1 --size 720x1280 --tick 150` → `Page.captureScreenshot: timeout` during the parallel build checks. No `out/see/mission1.png` was written.
- S001.16 SEE `npm run see -- mission1 --size 720x1280 --tick 150` → `out/see/mission1.png` (720 × 1280). An angled view across the snowy 3D field shows one soldier in front of a hut, more than three pines and several boulders. The top health bar reads 100 / 100 and the clock reads 2:55.
- S001.18 WATCH `npm run watch -- mission1 4` → `Page.captureScreenshot: timeout` after 3m55s. The incomplete encode was discarded and no `out/watch/mission1.mp4` was published.
- S001.18 WATCH `npm run watch -- mission1 4` → `out/watch/mission1.mp4`. ffprobe decoded 120 frames at 30 fps, 4.000 s, 720 × 1280, H.264 yuv420p. The contact sheet shows a pine at the right edge behind the hut at 0 s. As the soldier runs, a boulder enters on the right at 2.5 s. At 3.967 s (the last frame before 4 s), rows of pines and rocks fill the area left of the hut. ffmpeg checked all 120 frames and found 0 all-black frames.
