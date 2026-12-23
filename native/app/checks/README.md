# Chowki 7 checks

Work from `native/`. The survey is an exploratory camera. The mission clock and the player rig are independent of the survey. A pass here gives no credit for physical phone play.

## Build a local preview

Use JDK 17, SDK 35 and the versions in the Gradle catalog. Leave the default debug variant unchanged for ordinary development. The optional trimmed debug variant removes unused Kotlin and Filament code to reduce installation work on software emulators. It uses the local Android debug key.

```sh
./gradlew --offline -Psherdil.trimPreview=true :app:packageDebug --rerun :app:auditDebugOfflineApk
apk=app/build/outputs/apk/debug/app-debug.apk
python3 -B app/checks/chowki_assets.py "$apk"
```

The APK check examines actual asset entries, the sampler names, the two shadow planes, and every vertex and index against its batch bounds. A regenerated material needs Filament 1.70.2 matc version 70 and `MATC=/path/to/matc sh app/materials/build.sh`. Review [texture provenance](../materials/SOURCES.md) when changing assets.

## Test only the affected geometry

```sh
./gradlew --offline :terrain:test --tests 'app.sherdil.game.ridges.*' --tests 'app.sherdil.game.bake.*'
./gradlew --offline :app:testDebugUnitTest --tests 'app.sherdil.game.expedition.*'
```

For an optional host check use Linux with EGL, ModernGL, NumPy and Pillow. Use the same source revision as the APK. This reads the APK mesh and maps, and adapts the fragment source in `valley.mat` to desktop GLSL. It compares culled and uncropped geometry at eight compass headings and checks that the full turn returns to the starting frame. The adaptation cannot validate Filament JNI, mobile shader precision, driver support, or the Android overlay.

```sh
python3 -B app/checks/chowki_orbit.py "$apk" /tmp/chowki-wide --size 960x540
python3 -B app/checks/chowki_orbit.py "$apk" /tmp/chowki-square --size 720x720
```

## Test the actual material in Android

Use a disposable landscape AVD with OpenGL ES 3.0 or above. Install the APK and start a fresh activity at the title. Substitute that emulator's serial below. The smoke check verifies the focused package, taps the title, looks for three submitted frames in the same process and writes a PNG. Inspect it for the path and mountains. Drag on the right to turn and hold the left stick forward to walk. Confirm that the ground texture stays anchored and that the compass follows the turn.

```sh
adb -s emulator-5554 install -r "$apk"
adb -s emulator-5554 shell am start -n app.sherdil.game/.MainActivity
python3 -B app/checks/chowki_emulator.py emulator-5554 /tmp/chowki-android.png
```

A visible title alone misses graphics initialization failures. The texture upload path must request `Texture.Usage.GEN_MIPMAPPABLE` on every texture for which it calls `generateMipmaps`. Filament 1.70.2 aborts the process when the flag is missing.

## Upper trail measurements at da7e7c0f5

The `submissions.csv` from each orbit records draws and triangles submitted by the host check. The fixed camera starts at east 79.1 m and south 53 m, 1.72 m above the sampled ground with 7° of upward tilt. The scene has 30 batches and 230,096 triangles before culling. The 181° view is the busiest of the sampled bearings in both layouts.

| Compass bearing | 640 × 360 draws | Triangles | 440 × 440 draws | Triangles |
|---:|---:|---:|---:|---:|
| 316° | 12 | 120,512 | 12 | 120,512 |
| 1° | 16 | 150,320 | 12 | 120,512 |
| 46° | 13 | 129,584 | 12 | 120,512 |
| 91° | 17 | 153,680 | 15 | 138,776 |
| 136° | 15 | 138,776 | 15 | 138,776 |
| 181° | 18 | 157,040 | 18 | 157,040 |
| 226° | 15 | 138,776 | 15 | 138,776 |
| 271° | 16 | 147,848 | 15 | 138,776 |

For this table use the orbit commands above with `--size 640x360` and `--size 440x440`. Every culled frame matched the corresponding full draw at both resolutions. The 11 texture payloads require 11,883,847 bytes across the mip levels at all bearings, using R8 for masks and RGBA8 for colour. This is a calculation from the actual texture dimensions, excluding alignment, driver allocations, frame buffers and decoded staging memory. Android GPU counters and an integrated play session are still required to assess runtime cost.

## Android rendering check

The trimmed debug build from `da7e7c0f5` installed on an API 26 x86_64 emulator and entered the terrain at 960 × 540 with SwiftShader OpenGL ES 3.0. The running app logged three submitted frames and two screen captures were byte-identical. The actual frame includes the mountain ridge, path, meadow and navigation overlay. An earlier build with the same camera controls also responded to a right-side turn and a forward drag.

A fixed gravel crop at x 460–574 and y 386–460 had a mean absolute luminance step of 2.71 before near-field sharpening and 5.64 afterwards. For each crop, average the absolute differences between adjacent 8-bit luma values in each direction, then take the mean of the two directions. The skyline control at x 651–893 and y 95–179 stayed at 5.02. This comparison measures local contrast at the same initial camera. It does not score realism or stability during motion.

Software emulation skipped frames during graphics startup. Keep launch latency, sustained frame rate, input delay and thermal behaviour open for the physical device pass.

## Pehli Raat integration

Select **Pehli Raat** at the title for the native mission. **Explore Chowki 7** preserves the original walk. The app loads only the selected scene. The first-night path goes through the gap between the three sandbag sections. Approach the armoury door from the north.

In the mission the left thumb moves and the right turns the camera. Tap a marked threat to face it. Tap the ammunition panel to hold or resume automatic fire. Near a barrier, hold **Cover** to duck and release to peek. A second weapon enables **Switch**. The context action handles equipment and held tasks. Back returns to the title. A lost attempt can retry. The mission does not yet resume after process death.

The gameplay modules here are the unchanged rules, actors, AI and firstnight sources from Claude's native revision `3c04efb4e`. Integration uses the n041 armoury door. The sampled mission grid retains the authored height steps. The visible snow passes through their midpoints, so the difference is at most 25 cm over the playable approach. Sight and impacts still use the mission rules. Neither the separate mountain survey nor the host replay is a completed mission review.

Run the following from `native/` with the toolchain above. The unit test writes a seven-second camera and skeleton trace to the app build folder. Rerun that test when producing a new trace. Rebuild materials with the pinned compiler after a shader change.

```sh
./gradlew --offline :terrain:test --tests '*Night*Test' --tests '*PackPatrolTest' --tests '*PackWeaponsTest'
./gradlew --offline :app:testDebugUnitTest --tests 'app.sherdil.game.night.*'
./gradlew --offline -Psherdil.trimPreview=true :app:packageDebug --rerun :app:auditDebugOfflineApk
apk=app/build/outputs/apk/debug/app-debug.apk
python3 -B app/checks/night_assets.py "$apk"
python3 -B app/checks/chowki_orbit.py "$apk" /tmp/pehli-orbit --mission --size 960x540
python3 -B app/checks/night_replay.py "$apk" app/build/reports/approach.bin /tmp/pehli-approach.mp4
```

The replay uses the Kotlin pose trace, the packaged geometry, local photos and the same shader expressions adapted to desktop GLSL. It draws the first approach only, with the initial equipment, before anything is collected or destroyed. It requires FFmpeg plus the host dependencies above. It excludes the HUD, phone timing and touch latency. For a device-rendered image use the emulator launch instructions above and add `--mission` to `chowki_emulator.py`. Inspect the PNG for both the playable soldier and the objective. Check the same process after the opening frames. A frame count alone cannot detect a missing character.

The stock skinning shader failed to link on an ES 3.0 software driver limited to 256 vertex uniform vectors. The patrol now reads a four-texel-wide floating-point texture with one column-major matrix per joint. The final joint carries the selected firearm. Upload buffers return to the pool only when Filament releases them. The first render is prepared before the opening frame. At a higher display frequency an unchanged world and stationary camera reuse the prior frame.

### Snow, depth and foot placement

The standing soldier used to lose part of both shins at the exact terrace edge at spawn. The rules put one sample on a half-metre step. The visible incline crosses that step halfway between the two centres. Feeding the stepped grid to the gait solver produced a left heel clearance of −0.503 m at spawn. Moving the root afterwards could not fix the knee and ankle pose. At revision `27fe466e4` the animation samples the visible incline for both heels and toes before solving the hips. The observed world and combat recorder keep their original terrain.

`BootGroundTest` checks the actual skin palette for the soldier and a sentry, including the spawn and three headings at and on both sides of all eight edges. All 146 standing poses keep every heel and toe within 35 mm of the visible surface. The moving check requires a stride higher than 5 cm and rejects penetration over 35 mm. `TrailTravelTest` checks an exposed piece of the baked verge against an actual boulder, then removes the blocker to test stale collision data.

From the `native/` directory use a matching APK and the host environment above.

```sh
./gradlew --offline :terrain:test --tests '*TrailTravelTest' --tests '*TrailFragmentsTest'
./gradlew --offline :app:testDebugUnitTest --tests '*BootGroundTest' --tests '*PatrolPoseTest'
python3 -B app/checks/night_parallax.py "$apk" /tmp/pehli-side
```

At 640 × 360 the five-metre host sidestep of build `dce50973e` moved the foreground boulder 180.75 pixels and the mountain silhouette 6 pixels. Average absolute sky change stayed below 0.001 of one 8-bit channel value. The probe reads the sky, the ridge silhouette and the first approach rock from successive stages of the same depth buffer at one-metre intervals. A missing landmark, empty sky, clipped rock or stationary ridge fails the check. This measures depth in a controlled scene. It leaves regional character and realism for independent assessment.

At the same camera on build `dce50973e`, the host orbit produced identical full and culled images at eight 45-degree intervals at 960 × 540. Submission counts ranged from 18 to 60 batches and from 126,336 to 172,264 triangles before characters. Landscape texture storage including mip levels came to 13,281,947 bytes, excluding driver padding, vertex buffers and character palettes. These counts describe the host visibility probe. They cannot establish the cost of actual Android draw calls.

### Subsequent changes

At `3985af125` one static batch adds nine shallow, broken snow deposits, with the same grain and lighting as the rest of the bank. A comparison against the preceding mesh using the same host trace found 4,529 pixels with an absolute luma difference above 8 at frame 1 and 2,402 at frame 90. The upper 220 rows stayed unchanged. Frames 150 and 210 beyond the lip showed no changes above that threshold. Run `CrustTest` for the edge anchoring and tread clearance checks. The geometry is cosmetic.

At `46bd226ab` the asset worker prepares the first patrol and solves its joint palette before the UI receives it. `PatrolStartTest` compares the handoff with an independent cold pose and checks a new run after loss. Filament startup and GPU uploads remain on the engine's owning thread. Recheck startup skips on Android and repeat timing on hardware before drawing a performance conclusion.

### Summit and trail separation

From `native/` use `NightVistaTest` to put the first live patrol behind the actual mission camera. The host stills retain the original pose, terrain and camera but exclude Android controls and text. The 864 × 720 frame has the same aspect ratio as 2176 × 1812 to within 0.1 percent.

```sh
./gradlew --offline :app:testDebugUnitTest --tests '*NightVistaTest'
for width in 1280 864; do
  python3 -B app/checks/night_replay.py "$apk" "app/build/reports/vista-$width.bin" /tmp/pehli-views --vista "$width"
done
```

At `2d4ecf873` the 328° opening view keeps a shadowed rock band between the white summit and the darker trees. The two tread marks remain distinct on the climb. The wide frame leaves very little sky above the rightmost high peak. The 307° view includes the western sun and the turn around the boulder. Use the same camera and inspect both aspect ratios whenever the field of view changes.

For each opening frame the table gives mean 8-bit luma in a 16 × 16 window. The coordinates are the centre, from the top left. Include offsets −8 through +7 in both axes. The weighting is 0.2126 R + 0.7152 G + 0.0722 B on the captured display values.

| Sample | 1280 × 720 | 864 × 720 |
|---|---|---|
| Sky just above ridge | (982, 57) 93.2 | (715, 111) 95.5 |
| Lit snow | (1010, 118) 177.1 | (740, 163) 169.4 |
| Shaded face | (1030, 158) 71.6 | (758, 185) 73.7 |
| Wheel track | (778, 611) 129.5 | (513, 623) 117.3 |
| Snow beside the path | (880, 634) 155.6 | (626, 631) 164.1 |

These are static host samples. They do not measure handset contrast, actual Fold UI clearance, temporal stability or the viewer's judgement.

The later `2d4ecf873` trimmed debug APK passed the offline package audit and signature check. The terrain asset audit found 102 batches and 275,772 triangles in the full first-night scene, plus 13 separate body and equipment meshes. The first emulator launch timed out before the process attached while Android System UI was unresponsive. A retry on API 26 x86_64 reached the title and entered Pehli Raat at 960 × 540. The same process submitted three frames. The frame shows the patrol's boots above the trail, broken snow deposits at the verge and readable calibre text. Startup still dropped frames on the software renderer. This is launch and appearance evidence only.
