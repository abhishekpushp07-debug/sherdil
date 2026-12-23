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

### Dusk light, outpost and approach at 6c9dd632d

The trimmed debug APK was 20,156,372 bytes and its SHA-256 was
`285cfa00b55722c3a4893fffb0537f8a2d1205f3e73251c3fefcd346ab0f175e`.
Signature, offline package and packed asset checks passed. The mission held 102 landscape
batches with 274,238 triangles before culling, plus 13 patrol meshes. The static posts
accounted for 28,106 triangles against the local 30,000 limit. The survey scene binary
retained its previous SHA-256 beginning with `0018f53948b36c96`.

Run from `native/` with the host setup described above. Generate fresh traces when
switching from older builds. Each frame now includes a 128 × 112 single-channel
silhouette before the joint records. The mask follows the pose and the rifle. The
terrain samples the same light plane at each snow elevation. Raised positions disable
this ground projection. It covers the player only.

```sh
./gradlew --offline :app:testDebugUnitTest --tests '*NightVistaTest' --tests '*NightApproachTest' --tests '*PatrolShadowTest' --tests '*SurfaceTextureTest' --tests '*ChaseCameraTest' --tests '*BootGroundTest'
./gradlew --offline :terrain:test --tests '*RidgeSectorsTest' --tests '*KashmirRidgesTest' --tests '*NightLandscapeTest' --tests '*NightGrassTest' --tests '*NightPostsTest' --tests '*NightRoofTest' --tests '*NightFacadeTest' --tests '*NightContactsTest'
for width in 1280 864; do
  python3 -B app/checks/night_replay.py "$apk" "app/build/reports/vista-$width.bin" /tmp/dusk-views --vista "$width"
done
python3 -B app/checks/night_contrast.py /tmp/dusk-views
python3 -B app/checks/night_lanterns.py "$apk" /tmp/dusk-lights
python3 -B app/checks/night_post.py "$apk" /tmp/dusk-post
python3 -B app/checks/chowki_orbit.py "$apk" /tmp/dusk-orbit --mission --size 640x360
```

The landscape opening now faces 335°. At 1280 × 720 the summit projects 87.5 pixels
below the top, left of the health display. Narrower screens retain 328°. The extra
vertical clearance eases out before the first cover. In the following host crops, the
sky, lit crest, shaded slope and track all retained separate values. Each mean covers
16 × 16 pixels at the coordinates in `night_contrast.py`. Luma weights are 0.2126,
0.7152 and 0.0722 on 8-bit colour channels.

| View | Sky | Sunlit snow | Shaded rock | Wheel mark | Snow beside track |
|---|---:|---:|---:|---:|---:|
| 1280 × 720 | 89.1 | 191.1 | 76.2 | 110.8 | 154.9 |
| 864 × 720 | 89.4 | 195.6 | 78.1 | 112.1 | 158.9 |

The west-facing ridges now use the same dusk direction as the tree and building
shadows. A local height term softens the far valley floor. Sunlit rock shelves keep
an amber edge above the cool face. There is still a single light time and a static
sky. Moonlight, changing exposure and a representative device check remain open.

The post views measure the pixels that change when the specified structure is drawn
into the same depth buffer. The luma range is the 10th to 90th percentile of those
pixels alone. These host frames have no HUD, actors or simulated interaction.

| Camera | Visible pixels | Smallest margin in px | Luma range |
|---|---:|---:|---:|
| Signal hut above approach, foreground wall | 47,655 | 90 | 37.8–137.6 |
| Close trench wall | 129,269 | 97 | 34.9–115.4 |
| Signal hut | 108,791 | 71 | 60.0–131.9 |
| Armoury | 233,607 | 81 | 51.0–150.0 |

The armoury has a steep corrugated roof with four patches of wind-packed snow.
The signal hut retains its walkable deck, mast and stair landing. Ground-level views
show diagonal timber braces over pale infill on the armoury and stained horizontal
timbers above the signal hut plinth. Snow rests on the last sandbag course and post
ends. The entrances remain clear with the armoury door removed.

In the lantern probe the armoury and signal window panes had median red values of
255 and 255. The corresponding sash values were 28 and 25. Both shutter gaps stayed
dark at 22 and 26. The light pool ahead of each sill gained 105.8 and 106.4 red levels
relative to the unlit flank after subtracting ambient colour. Direct views of the
glass still saturate the red channel. Further work includes indirect window light,
less uniform soil beyond the post and readable detail during motion.

The survey and mission orbit checks each matched the full draw at eight headings
and closed at 360°. The mission uses 12 samplers. The foliage masks share RGB, grain
and relief share RG, and the shadow has a single level. The estimated texture payload
is 16,179,864 bytes before driver alignment, character palettes or render targets.
The following are submissions from the host replay of the mission geometry.

| Bearing | Draws | Triangles |
|---|---:|---:|
| 335° | 58 | 157,076 |
| 20° | 42 | 155,794 |
| 65° | 28 | 138,272 |
| 110° | 24 | 137,658 |
| 155° | 23 | 136,820 |
| 200° | 24 | 137,436 |
| 245° | 21 | 135,722 |
| 290° | 38 | 147,378 |

The measurements above are software checks. Physical frame pacing, temperature,
input, owner judgement and quality ratings remain pending.

To replay the architecture checks in motion, use separate output names for the
gameplay trace and the three exterior camera moves. Both use the same APK.

```sh
python3 -B app/checks/night_replay.py "$apk" app/build/reports/approach.bin /tmp/chowki-patrol.mp4
python3 -B app/checks/night_tour.py "$apk" /tmp/chowki-post.mp4
```

The first clip draws 210 frames from the tested Kotlin walk to cover. The second
draws 81 frames per shot around the sandbags, radio mast and armoury, using the same
3D positions and lens as the static probes. This inspection camera omits soldiers.
The encoded frame rate is set by the exporter. It gives no information about runtime
speed. On the earlier package the additional asset check rejected wall 230 because
it lacked the new finishes. The current package has the expected finishes on every
required piece with a single material code per triangle.

The same debug build passed the mission entry smoke check with an Android 8 x86_64
emulator using software OpenGL. The first title check lost focus to an Android
System UI timeout. After the system dialog cleared, the title and the three-frame
mission capture shared one process. The 960 × 540 image retained a system bar.
The main peak cleared the health display and the 49 m objective cleared the
soldier. The moving silhouette reached the right bank. Android logged skipped
frames in this software environment. This is a launch and rendering result only.

The joined 960 × 540 host export decoded through all 453 frames. The armoury shot
starts at 12.4 seconds, after 7 seconds of the approach, 2.7 seconds of the
sandbag wall and 2.7 seconds of the signal hut. Android controls and live
performance are outside the scope of this export.

## Signal room 07 and the two approaches

Runtime revision `57b492924` keeps the existing signal room and its gameplay walls.
The low slab, steel shutters, cast piers and battered stone skirt distinguish it
from the gabled armoury. Forty slate flags share the floor draw. They sit less
than 30 mm above grade. The path, threshold and boards share the soldier's
moving shadow. The camera eases from the open yard to a 4.25 m radius and
keeps the slab when looking under the entrance light. A 27 cm camera clearance
keeps the door jamb clear of the shoulder. It does not change hit detection.

The trimmed debug APK was 20,175,040 bytes with SHA-256
`9fe44bebec96764a2fc22fbaffc376009016027290a124abd9769baba40093e2`.
The offline and signature checks passed. The scene contains 275,460 triangles
in 102 landscape batches before culling. The post uses 29,452 triangles
including 4,710 wall triangles and 2,626 in the two roofs. The separate survey
asset retained its previous SHA-256. The tests below use the additional
camera traces from `970fd34f7` with the same runtime.

```sh
./gradlew --offline :terrain:test --tests '*NightPostsTest' --tests '*NightContactsTest' --tests '*NightRoofTest' --tests '*NightGrassTest' --tests '*NightFacadeTest'
./gradlew --offline :app:testDebugUnitTest --tests '*BunkerCameraTest' --tests '*BunkerEntryTest' --tests '*ChaseCameraTest' --tests '*NightApproachTest' --tests '*NightVistaTest'
out=$(mktemp -d)
for side in 200 202
do
  for width in 1280 864
  do
    id=trench-$side-$width
    python3 -B app/checks/night_replay.py "$apk" "app/build/reports/$id.bin" "$out/$id.png" --trench "$width"
  done
done
python3 -B app/checks/night_replay.py "$apk" app/build/reports/bunker.bin "$out/bunker.mp4" --bunker
```

The west and east tests follow the same patrol from spawn, duck behind the
respective sandbag wall, then leave cover and enter the north door. At the
west trench the first 344° trial clipped the signal edge at 1280 and both
buildings at 864. The new stills use deliberate turns without altering the
gameplay lens. The narrower west view requires a pan. The table counts visible
pixels after depth testing against terrain, cover and characters. A dash marks
the partly cropped building on the other end of the pan.

| Trench | View | Bearing | Armoury pixels | Signal pixels |
| --- | --- | --- | ---: | ---: |
| West | 1280 × 720 | 348° | 49,400 | 28,855 |
| West | 864 × 720 | 337° | 28,072 | — |
| West | 864 × 720 | 359° | — | 16,367 |
| East | 1280 × 720 | 312° | 16,092 | 20,270 |
| East | 864 × 720 | 312° | 11,151 | 14,032 |

The continuous centre route uses 420 consecutive ticks of Kotlin movement,
visible patrols, joint palettes, animated shadows, cutaways and remaining pickups.
It starts at cover 201. The host draws those samples with the APK assets and
material source, without Android controls. A tape rate of 30 Hz does not measure
device frame rate. No camera look or pixel count grants a recognition or play score.

| Frame starting at 1 | Time in clip | Event |
| ---: | ---: | --- |
| 274 | 9.10 s | Cross the north threshold into the room |
| 307 | 10.20 s | First-aid kit leaves the visible item list |
| 345 | 11.47 s | Grenade leaves the visible item list |
| 382 | 12.70 s | Return outside through the same opening |

The route continues beyond the recorded clip. Only the east stair changes the
floor to the roof at tick 682, with a 3.0 m elevation. Repeating the test after
adding the flank checks produced a byte-identical centre tape. The largest
recorded lens translation was 0.395 m or less per tick, with a maximum yaw
change below 2.68°. All 108 indoor samples retained the overhead slab.

The first pass reproduced the distant indoor lens and a west jamb that obscured
the shoulder. After the camera changes, 14 distinct camera, motion and framing
tests and 20 terrain tests passed. The host replay decoded all 420 frames. Its
largest change in sampled mean luma was 21.47 levels out of 255 at frame 371
(12.33 s). The replay passed the broad flash check. Comparing frames 370 and
371 still shows a visible jump as the north wall returns in one step behind the
soldier. The geometry is present and the player stays visible. Smoothing this
transition remains open.

The API 26 x86_64 SwiftShader emulator installed the trimmed debug package,
reached Pehli Raat from the title and submitted three frames in the same
process. The 960 × 540 capture shows the approach and the objective marker.
Android logged skipped frames during startup. The close views of the two
buildings and the moving route are host evidence only. The physical handset
trial and player review remain pending.

### Sight line through the signal room and up the east stair

The following results supersede the wall change at frame 371 and the single
step to the roof at tick 682 above. Runtime `33df041a1` and checks at
`a3dd86c20` use the same two route recordings. Run these from `native/` with
a matching debug package, the host tools above and a new output directory.

```sh
./gradlew --offline :terrain:test --tests '*NightLandscapeTest' --tests '*NightRoofTest' --tests '*NightPostsTest'
./gradlew --offline :app:testDebugUnitTest --tests '*BunkerEntryTest' --tests '*BunkerCameraTest' --tests '*Signal*Test' --tests '*PatrolShadowTest' --tests '*ArmouryPassageTest'
reports=app/build/reports
python3 -B app/checks/night_replay.py "$apk" "$reports/bunker.bin" "$out/bunker.mp4" --bunker
python3 -B app/checks/night_cutaway.py "$out/bunker.mp4"
python3 -B app/checks/night_clearance.py "$apk" "$reports/bunker.bin"
python3 -B app/checks/night_replay.py "$apk" "$reports/ascent.bin" "$out/ascent.mp4" --ascent
python3 -B app/checks/night_deck.py "$apk" "$reports/ascent.bin"
python3 -B app/checks/night_replay.py "$apk" "$reports/armoury.bin" "$out/armoury.mp4" --armoury
```

The four signal walls keep their depth writes outside a narrow opening between
the camera and the soldier. The first version left the lamp across his face,
hiding 53.93% of the posed body at frame 355. Including the lamp fittings in
the opening reduced the worst occlusion to 0.98% at frame 282. The 384 × 216
depth probe covers frames 244–411, excludes the rifle and compares the posed
body with the walls, fittings, stair and slab. At least 16,594 wall pixels
remained in the wall-only pass.

The 960 × 540 host replay used the APK assets and matching material source.
All 419 decoded frame pairs were checked against the previous centre take.
To repeat the comparison supply the previous movie with `--baseline` to
`night_cutaway.py`. The connected area counts adjacent 12 × 12 blocks whose
mean luma changes by at least 32 levels in the same direction.

| Change | Earlier cutaway | Local opening |
| --- | ---: | ---: |
| Peak frame mean luma change out of 255 | 21.57 | 3.91 |
| Peak connected area | 26.81% | 3.31% |
| Frame 370 to 371 mean change | 21.57 | 1.35 |
| Frame 370 to 371 connected area | 26.81% | 1.11% |

The courtyard take continues the same session after the supply run. It opens
at the stair foot approach. It contains 60 intermediate heights before the
landing at frame 75 (2.47 s, world tick 763). The final 61 frames keep the
cold basket visible. At 480 × 270 the clearest exposed board ends measured
319–393 pixels per approaching tread. The basket occupied at least 779 pixels,
ending at 1,812. Removing just the animated mask changed 893, 1,385, 778 and
763 deck pixels at frames 90, 105, 120 and 135. Replaying the earlier climb
without a rooftop silhouette failed this check with zeroes on all four frames.
No animated shadow is projected onto the steps between the two flat surfaces.
Rail shadow stability and live play remain open.

The pass continues into the clearing through 796 ground colour changes.
The 8,991 survey heights and all ground positions remain unchanged.
The open iron basket adds two triangles. The scene still uses 102 static
batches with 275,462 triangles in total before culling.

### Armoury travel from the west trench gap

Both routes start at (80, 138), use the same stick magnitude and cross the
same north door to (54.3, 93.1) within 8 cm. The longer route crouches beside
the bank. Both use normal automatic fire. The exposure counter checks the
living hostile sentries at the senses stage before their movement. Each tick
counts at most once. This measures opportunities for the sentries to see the
soldier. It does not measure detection, accuracy or a chance of survival.

| Departure delay in seconds | 0 | 4 | 8 | 12 | 16 | 20 | 24 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Yard exposure in ticks | 140 | 17 | 202 | 171 | 250 | 242 | 137 |
| Bank exposure in ticks | 12 | 0 | 21 | 46 | 89 | 71 | 12 |

The yard covered 63.98 m in 457 ticks. The bank covered 79.58 m in 925.
Using the yard for both branches failed the distance check. The sheltered
recording starts at tick 716 and enters via the door at frame 199 (6.60 s).
In this build the door disappears when the interaction resolves and the
gable cuts away at entry. The latch and a moving door still need work.

### Armoury entry below the lintel

In `c4a07894d` the camera eases in along the entrance aisle while retaining a
wide view at the snowbank. At the normal pitch the camera now passes under
the lintel. Looking steeply downward still cuts away an intervening roof.
The low approach failed at 91.56 m before the change. The 864 × 720 and
1280 × 720 camera checks and the recorded entry now pass.

```sh
./gradlew --offline :app:testDebugUnitTest --tests '*ChaseCameraTest' --tests '*ArmouryPassageTest'
python3 -B app/checks/night_clearance.py "$apk" app/build/reports/armoury.bin --armoury
```

In the eight-second host take the door clears at frame 199. The roof formerly
vanished at 203. The new recording retains it throughout. At 384 × 216 the
worst foreground obstruction across 240 body poses measured 0.21% at 231.
The 960 × 540 replay decoded in full. The largest sampled frame mean change
was 4.08 luma levels out of 255 at 225. A door swing is still missing.

The preceding lighting build opened Pehli Raat in an API 26 x86_64 software
emulator in the same process and submitted three frames at 960 × 540. Its
startup skipped frames. The subsequent entry build passed the signature,
offline, mesh and camera checks on the host. Both APKs contain the same 30
assets. Repeating the bunker and climb runs after this camera change produced
byte-identical recordings. These checks leave phone speed and play quality open.

### Hinged entrance and interior supply check

The immediate disappearance described in the preceding takes was replaced
in `c1d4bff6d`. The mission still owns collision, noise, destruction and
checkpoint state. The visible leaf uses one transform at the pintle. A kick
takes 12 simulation ticks and a quiet push takes 23. The clearance guard
can advance a quiet swing for an approaching body. The full angle is 180°.

Run from `native/` with the matching trimmed debug package as `$apk`.
Use the host dependencies listed above.

```sh
./gradlew --offline :terrain:test --tests '*NightPostsTest' --tests '*NightLootTest' --tests '*NightRoofTest'
./gradlew --offline :app:testDebugUnitTest --tests '*ArmouryHingeTest' --tests '*ArmouryPassageTest' --tests '*SurfaceTextureTest'
reports=app/build/reports
python3 -B app/checks/night_clearance.py "$apk" "$reports/armoury.bin" --armoury
python3 -B app/checks/night_replay.py "$apk" "$reports/armoury.bin" "$reports/entry.mp4" --armoury
python3 -B app/checks/night_supplies.py "$apk" "$reports/supplies.bin" "$reports/stores"
```

The trimmed debug build at `32c81314f` produced a 20,226,620-byte debug APK with SHA-256
`7fbe2fe4f42297853c4827052f785d8fac58bda4465761b48c3c9ad7eec87c88`.
Signature and offline checks passed. The only changed mission meshes since
`e68c1c4a2` were the door and pickup batches. The 102 mission batches contain 277,258
triangles, including 500 on the door and 2,924 across loot. The survey,
mission height samples and two terrain light fields matched the old package.
The new 256 × 256 byte mask shares the existing foliage texture's alpha channel.

In `3152c462b`, the eight-second recording was extended to twelve seconds,
retaining the first 240 poses exactly. The panel starts moving at frame
199 (6.60 s) and lies against the jamb at 210 (6.97 s). Frame 198 had the
smallest sampled clearance of 0.315 m beyond the body cylinder. This checks
the recorded positions, not every limb or an arbitrary continuous path.
At 384 × 216 the largest foreground overlap across 360 poses was 0.38%
at 314. All five wall sections and the gable are retained during the final
turn. The replay uses host GL and recorded poses. It does not time Android.

The vest, helmet, matching ammunition and two mission cases are separate
and reachable on foot. Reserve increased by 24 and the mission count by two.
At the 960 × 540 doorway bearings of 225° and 231° each object changed
at least 432 visible pixels above 2 cm of relief, excluding the ground
contacts. The previous box models had no amber panel pixels. The new
cases each showed at least 68 across these two views. The camera can
hide the near jamb from this position. At 232° farther inside, with
the walls present, the dimmer west pane's floor reflection measured 149
red versus 86 under the mullion and 68 on the shaded boards. The previous
unlit deck measured 77, 71 and 74. No recognition or phone score is implied.

The first 240 frames also decoded at 960 × 540 with a peak mean luma
change of 4.04 levels out of 255 at frame 225. A separate 864 × 720
projection of the same doorway bearings put the second case outside
the picture at 225° and 231°. The square view needs its own turn check.
The hinged-door build reached the Android mission on the software
emulator before the lighting, contact and runner changes. That launch
does not verify the updated package or performance on a physical phone.

### Both display shapes and physical cover

Use `625fdf818` or later for the expanded 18-bearing supply probe. The
two lenses share a verified eye position and pitch in this room. Their
vertical fields of view are 46° and 54°. Regenerate the recordings.

```sh
./gradlew --offline :app:testDebugUnitTest --tests '*ArmouryPassageTest' --tests '*ArmourySurveyTest'
python3 -B app/checks/night_supplies.py "$apk" "$reports/supplies.bin" "$reports/wide"
python3 -B app/checks/night_supplies.py "$apk" "$reports/supplies.bin" "$reports/fold" --fold
```

The 864 × 720 projection showed the five items together at 221° and
222°. The smallest visible area was 308 samples on the ammunition.
The outer case still touches the left edge. Farther in, 229°, 230°
and 233° retained all five on this projection, with the camera behind
the soldier and inside the walls. The wider view retained its original
doorway bearings. The near jamb can still disappear on the threshold turn.

`ArmourySurveyTest` approached each of the 30 authored shapes plus the
extra door with a 28 cm motion starting 16 cm short of contact. All 31
blocked at 16 cm. Removing the corresponding piece from a copy restored
28 cm of free travel each time. Moving trench 200 by a metre without
changing its ID cleared the original site and blocked the new one. The
seven matched departures still reached the same indoor point by both routes.

### Sheltered crossing and full mission replay

Run from `native/` at `3fc342152` or a compatible revision.

```sh
./gradlew --offline :app:testDebugUnitTest --tests '*ChowkiPilotTest' --tests '*SignalAscentTest' --tests '*ArmouryPassageTest' --tests '*BunkerEntryTest'
python3 -B app/checks/night_replay.py "$apk" "$reports/bank.bin" "$reports/bank.mp4" --bank
```

**Bank.** A crouching player can look out over low cover. To check the reverse
direction, compare each guard's sight to that same tick without piece 203.
Seven start times gave between 661 and 917 guard observations per crossing
where the bank sheltered the player. The comparison is made at the perception
stage before AI movement. Only the undelayed 506-tick crossing is rendered.

At 640 × 360 the full-scene depth was compared to the player, bank and
sentries drawn separately. The first take lost 10.10% of the soldier at
frame 309. Isolating the pistol ammunition tin reproduced the entire
overlap there. A small 20-round packet now sits flat. The new eroded drift
and packet together reduced the worst overlap to 2.15% at 459. Guards were
partly or fully behind snow in 404 frames. None of those covered samples
showed through. At least one guard was visible in 459 frames. These counts
overlap when only part of a guard is visible. The largest mean luma step
was 0.73 levels out of 255. The movie decoded for all 506 frames.

**Signal stair.** The test shares the N039 pilot and the N041 clock through
unit-test sources only. The earlier shelf route with a kick won on seed 1
at tick 8894. Its controls are pinned by length and SHA-256 in
`ChowkiPilotTest`. The first different ground contact in the physical stair
version was tick 8762 after four objectives. At the south handrail the
original diagonal movement from (87.7964, 98.8717) towards (87.8581, 98.7461)
was entirely cancelled. The integrated pilot stayed on objective five at
the 27,000-tick limit. A two-sided test reproduced this at the other rail.

The rail now stops only the inward motion, with collision checks along the
rail. The first differing position is (87.8581, 98.8717). The pilot reacts
to that change. Its newly recorded controls won all five objectives on
the roof at tick 8952 (298.4 simulation seconds) without a retry. Both
winning runs independently replayed to their matching final fingerprints.
The simulation test uses the same rules as NightSession. It does not
exercise touch input or render all 8952 ticks.

**Package.** The trimmed debug APK is 20,230,464 bytes, SHA-256
`f84ac94bbf80bcdb1373526ccaac2308c857b06ca5b8c1b0c7a87078ddc720cf`.
Signature, offline and packed-geometry checks passed. The bank and packet
changed two mission meshes. The final package keeps 102 landscape batches
and 277,453 triangles, including 447 for the drift and 2,934 across loot.
After the rail change all 31 assets matched, and the five recordings for
the bank, entry, supplies, bunker and roof remained byte-identical.
The 360-frame entry replay decoded in full. Its largest mean luma change
was 4.04 levels out of 255 at frame 225.

**Android launch and final footage.** The APK at `3fc342152` installed
on the API 26 x86_64 software emulator. The same application process
opened Pehli Raat and submitted three frames at 960 × 540. The captured
Android view showed the objective, character, controls, path and ridge.
The virtual device had an active network. This was a launch check only.
Neither an airplane-mode phone test nor a frame-rate result was recorded.

The latest host retreat decoded all 420 frames and the stair take all
135. The largest frame mean changes were 3.45 levels at retreat frame
326 and 1.14 at stair frame 80. Across the 168 retreat depth samples,
peak body obstruction was 0.98% at 282. All 12 treads passed the
approach probe. The ascent reached the landing on frame 75 after 60
intermediate poses, with the signal basket visible in all 61 roof views.

The 38.9-second silent review cuts between these recordings. It uses
bank frames 221–472 at 640 × 360 scaled to 960 × 540, followed by the
native-size entry, retreat and ascent takes. Bank frame 473 has the
same foot position as entry frame 1. The camera angle changes at the cut.
The film has 1167 frames at 30 frames per second. Encoding cadence
does not measure game performance. There are no touch overlays in the
host render. The only HUD capture is the separate emulator screenshot.

## Ridge shadows and the post at dusk

The native code and assets at `e86187c34` produced a 20,208,992 byte
trimmed debug APK with SHA-256
`3ff419b58dcca453c08e91dc53017a13e01e49e46e91dcdffb492c22e42ba006`.
The signature and offline audit passed. The APK has one DEX file, 102
mission landscape batches and 278,051 triangles. The additional 598
triangles are low sedge and shale. Ridge shadows, grass contact, the
tread finish and both roof treatments use the existing draws and maps.

Run from `native/` with the same debug build, host EGL setup and
Python packages as the earlier clips. The new tests through `43ee2837e`
include the extra field views and route checks.

```sh
./gradlew :terrain:test --tests '*RidgeShadowTest' --tests '*RidgeSectorsTest' \
  --tests '*NightGrassTest' --tests '*TrailFragmentsTest' --tests '*NightContactsTest' \
  --tests '*NightLandscapeTest' --tests '*NightPostsTest'
./gradlew :app:testDebugUnitTest --tests '*RailTurnTest' --tests '*BunkerEntryTest' \
  --tests '*ArmouryPassageTest' --tests '*NightVistaTest' --tests '*ApproachGapsTest'
tapes=app/build/reports
out=$(mktemp -d)
python3 -B app/checks/night_deck.py "$apk" "$tapes/rail.bin" --turn
python3 -B app/checks/night_deck.py "$apk" "$tapes/ascent.bin"
python3 -B app/checks/night_flue.py "$apk" "$tapes/armoury.bin"
for mode in rail bunker ascent armoury; do
  python3 -B app/checks/night_replay.py "$apk" "$tapes/$mode.bin" "$out/$mode.mp4" "--$mode"
done
python3 -B app/checks/night_moraine.py "$out/bunker-90.png" "$tapes/bunker.bin"
python3 -B app/checks/night_replay.py "$apk" "$tapes/sights.bin" "$out/looks" --sights
for w in 1280 864; do
  python3 -B app/checks/night_replay.py "$apk" "$tapes/vista-$w.bin" "$out/views" --vista "$w"
done
python3 -B app/checks/night_contrast.py "$out/views"
```

**Ridges and trail.** An independent ray test checked 192 vertices
across three ranges, plus a 50 cm bias fixture. The wide and square
opening views gave lit and shaded luma of 190.3/76.2 and 193.4/78.1.
Wheel and bank values were 107.2/154.5 and 109.6/165.1. At bunker frame
90 the median western terrain contrast across 17 sections rose from
6.39 to 52.07 on a 255-point scale. The two snow bars cleared their wet
centre by at least 35 levels on three distinct rows. The old view
failed on all three. This is a narrow area of the visible terrace.

**Armoury and signal roof.** At entry frames 30, 45, 60 and 75 the
flue shadow darkened metal by 26.9 to 29.1 levels. Before the projection
the largest difference was 2.0. The 360 entry and 420 retreat frames
had peak mean changes of 4.05 and 3.44. Maximum body obstruction over
the 360 entry and 168 retreat depth checks was 0.38% and 0.98%.
On the ascent the player reached the roof at frame 75 after 60
intermediate poses. All twelve approaching treads and all 61 roof
views of the basket passed. At frames 90, 105, 120 and 135 the west
eave frost scored 178.6–180.5 at the 75th percentile while the clear
standing area retained a median of 89.5–91.9.

**N017.24.** RailTurnTest starts at the foot before tick zero. It climbs
to step six, halts, freezes the session, samples yaw 253° through 292°
at −25° pitch and continues to the roof. Frames 1, 20 and 40 of the
inspection clip are at 0, 0.63 and 1.30 seconds of playback. No simulation
time passes during the turn. The original plain treads had no consistent
dark band. The new overhead rail projection stayed within 3 mm of its
predicted centre on boards 5–9 in all 40 views with a minimum 23.3-level
drop relative to both flanks. This is a host depth and colour check.
Review on an actual handset remains open.

**N040.15.** ApproachGapsTest at `4cfb53f93` uses the mission orders,
the integrated collision world and the N039 shelter convention of
3 m from a cover surface. A segment counts as open unless its entire
length of at most 5 cm is within reach. All thirteen starting positions
have walkable routes. The longest open spans rounded to centimetres
were 14.62 m south, 12.93 m southeast and 9.23 m west. The western
path requires the fence to come down. Removing rock 211 exposed over
30 m. Two rejected shortcuts still hit the cache area or west boulder.
These are feasible paths. Enemy AI may choose different paths.

**N040.16 and N040.19.** Three isolated looks on one walk gave 8,201
visible pixels for the southern trench centre, 4,897 for the tank from
the east trench and 2,351 for it from the roof. The tank is backed by
land and trees. The clear sky request remains open. Recognition with
controls and the full physical run are still pending.

The 36.5-second silent host reel uses approach frames 1–180, then the
complete armoury, bunker and ascent recordings. Cuts are at 6, 18 and
32 seconds. All 1,095 frames at 960 × 540 decoded successfully. The
separate rail inspection has 40 views. The 30 Hz encoding measures
playback cadence only. NightApproachTest reproduced the approach tape
byte for byte and matched world fingerprints at the two simulated refresh
rates. The held-fire run in the exposed yard reached zero health at tick 785.

**Android ridge run.** The debug APK at runtime revision `e86187c34`
had SHA-256 `3ff419b58dcca453c08e91dc53017a13e01e49e46e91dcdffb492c22e42ba006`.
On the API 26 software emulator a System UI timeout took focus away
from the game. After choosing Wait and repeating the mission-entry
check in the same process, Pehli Raat reported ready and submitted
three frames. The 960 × 540 screenshot includes system UI and the
game HUD. Its SHA-256 was
`7bd702e5ffa01e8fd52b16366a899fb7dbe428060230f19b421b5ac6ae18db9e`.
The emulator skipped frames. This run establishes a recovered launch
only. Airplane mode, frame pacing and thermal endurance on a physical
phone remain unverified.

## Loaded return and field controls

The trimmed APK with the changes through `3dfbf91e7` has SHA-256
`fc824b21963ec952487d1bb961138064cc4d9df086128cf1f2d076067a5a9940`.
The package audit found one DEX, no Internet permission or WebView
references, 102 landscape batches, 278,077 triangles and 13 patrol meshes.
Relative to the previous cache prop only the tank batch changed. It
went from 704 to 473 vertices and from 470 to 496 triangles. The
post uses 29,997 triangles. The body of the tank is visible from
the eastern trench and signal roof but remains below the tree line.

This APK installed and launched on the API 26 x86_64 emulator. Process
4766 reached Pehli Raat at 960 × 540 and submitted three frames. The
captured opening with the HUD has SHA-256
`b947fb75189bf83e902a25b933598f41faeedf5b4f601b6e52f6c6ea6ff1f1cb`.
The software emulator logged skipped frames. This launch predates the
later guard pose, text and stair changes.

Run these from `native/` with the matching APK and the Mesa dependencies
used above. Generate the stair tape from BunkerEntryTest first. For
the return tape the movement test collects actual items from spawn.

```sh
./gradlew :app:testDebugUnitTest --tests '*TankReturnTest' --tests '*TankGapTest'
python3 -B app/checks/night_cache.py "$APK" "$OUT/cache.png"
python3 -B app/checks/night_uniform.py "$APK" app/build/reports/ascent.bin
```

The loose board exposed 9,111 pixels, including 8,784 beyond the crate
face. The new patrol material kept the woodland print attached to the
rig over 7,396 adjacent visible samples from frames 60–90. The largest
median change between frames was 2.9 levels out of 255. The printed
and control silhouettes at 27–28 px differed by at most one level.
This checks the host approximation of the material.

**Inputs.** The previous marker lane crossed Reload between logical
rows 427 and 485. EdgeWarningsTest checks the six nearest of eight
sources, both orders of equal ranges, and six on either side at four
widths. WarningTouchTest covers a second press during an active drag.
ThreatMarkTest drops the ring at 14 logical pixels. WarningFireTest
uses the live mission rules after the opening warning. The clear 60 m
case fired. A newly placed wall and an unobstructed 100 m case both
left the INSAS magazine untouched during the following 36 ticks.
FieldTargetTest also rejected a stale visible target after a wall
appeared between sensing and a direct tap.

**Guard poses.** At `232ba4ecf` GuardReadyTest distinguishes a resting,
searching and aiming guard with either weapon. A surrendered guard
loses the weapon. Before the fix both holds had identical rest and
search elevations. Death and the full pose comparison remain open.

**Field captions.** FieldLabelTest at `f6021b37e` uses colours sampled
behind the original MOVE and distance text and checks both extremes
of the background. The composited model gives at least 7.44 to 1.
At 864 × 720 the opening distance label ended at 404.12, below the
helmet top at 388.13. The new bottom edge is 328.12. This is a
calculation for two captions. Check rendered glyphs on the phone and
measure the other HUD labels separately.

### The return beside the southern rail

The trimmed debug APK at `34981f229` has SHA-256
`575ce2ef12a667dd6c47f58f230f76158c09b5db1fadb6f6b74bf6f6d6a4231b`.
All 22 cases in the seven affected suites passed. The package passed
the signing, index, asset and offline checks. The emulator result above
belongs to the earlier build.

```sh
./gradlew :app:testDebugUnitTest --tests '*TankReturnTest' --tests '*StairCarryTest' --tests '*SignalClimbPoseTest'
TAPE=app/build/reports/tank-return.bin
python3 -B app/checks/night_rail_contact.py "$APK" "$TAPE"
python3 -B app/checks/night_replay.py "$APK" "$TAPE" "$OUT/return.mp4" --tank-return
```

The recording starts at mission tick 529 after picking up 30.5 units
of supplies and finding the hidden suppressor. The soldier's body
clears the tank by 34.16 cm at frame 25 (0.80 s) and the rail by
15.04 cm at frame 255 (8.47 s). The roof is reached at frame 315
(10.47 s) after 60 intermediate heights. These seconds refer to the
30 Hz host replay. The rig has no separate equipped pack mesh.

The first version cleared the collision radius but the INSAS crossed
the southern rail at frame 251 (8.33 s). The older tape recorded at
`b9bbc2fb3` has SHA-256
`e7759c7cb86d985ef7dc4058d13e9e61bccdf148a103c3755d43f1ca7482b87d`.
Use `--reference` with a copy of that trace to compare the positions
and the rifle matrix at the shot on frame 255. The earlier pose
produced 16 intersecting triangle pairs at frame 251 and touched
the rail at ten of 90 additional samples between frames 245 and 255.
The new pose clears both rails at all 345 recorded positions and
all 90 linearly interpolated samples. All positions and the gun
transform for the live shot matched the older recording exactly.
This check covers a single route. Wider holds that reach far across
the other rail and the speed of the lean need further review.

The final trace SHA-256 is
`d97fb7457b4043d4471d1cf43009143a06742c0d95c1da46d55119338930820c`.
On the earlier tape 6.24 percent of the soldier was obscured by
scenery on the first step. A focused replay after planting the boot
earlier gave 1.12 percent on that frame. On the complete final take
the maximum over all 345 frames was 3.42 percent at frame 324.
Peak mean brightness change was 0.58 out of 255. The entire silent
960 × 540 recording decoded successfully. Its 11.5 seconds of playback
do not measure handset rendering speed.

### Equipment on the return and the western saddle

The debug APK at `0384cfe40` had SHA-256
`fe17f005a4e58121e464dc9cf83eb466b785a2de77acd4ff3c79a48c637d2b95`.
Use the matching material sources. Run TankReturnTest and WesternSaddleTest,
then from native with the same host dependencies as night_replay.py

```sh
python3 -B app/checks/night_pack.py "$APK" app/build/reports/tank-return.bin loadout.png
python3 -B app/checks/night_pack_fit.py "$APK" app/build/reports/tank-return.bin
python3 -B app/checks/night_rail_contact.py "$APK" app/build/reports/tank-return.bin
python3 -B app/checks/night_replay.py "$APK" app/build/reports/tank-return.bin return.mp4 --tank-return
python3 -B app/checks/night_saddle.py "$APK" app/build/reports/saddle.bin saddle
```

The return tape at this revision has SHA-256
`a378203ae8388ce8479be3ced27560786350a8056bc0d8e7f0f76f7db04a76dc`.
The first level is an actual pickup. The two higher levels are fitted to the
same poses for comparison. The earlier side pouch and lower roll struck a
sleeve and a leg in frames 2 and 3. Moving their inner faces cleared the
limbs through all 345 poses. Three seating probes found 7.60–14.40 mm of
overlap with the back. The pack exceeded 100 visible pixels in all 345
host views. Peak body occlusion was 3.41 percent at frame 324. The rifle
turn before the shot fell from 20.29 to 11.51 degrees per tick. The test
ends its angular measurement on frame 255 at 8.50 s. It excludes recovery.

The western saddle is shown before the attack at ticks 242 and 407.
The barrier spanned 25 and 20 pixels at 960 × 540. The flare centre was
visible from both locations. These checks establish lines of sight only.
The courtyard comparison uses night_courtyard.py against the earlier
material from `e3a16e19b`. All five depth maps stayed identical.

### Post-shot recovery, gear and lighting

The 36 APK (`2aba4cc99`) has SHA-256
`f09d88deeed9c078c5d9a788cb897437184025d263941edf77506d97da96ec88`.
With the preceding return as the optional reference, night_aftershot.py
preserved shot 255 and recovery 264. Movement at 256 dropped from
522 mm to 92 mm. Maximum angular change over recovery was 10.121°
per tick. The entire route decoded at 345 frames. Compare the new
loadout sheet with `night_pack.py --against` using the earlier image.
The bare uniform stayed pixel-identical under the new canvas shader.

The 37 APK (`bacd84f85`) has SHA-256
`c6b56b298b5313354e04fae2635c769214f2c2c96ed76eb28078357cc78c701b`.
It produced the same return trace as 36
(`90becc3da327e644bdc0d6182ef2c1d0bd113509341ed9672b43e0e9461010cd`).
For the paired lighting samples run the following against this revision

```sh
./gradlew :app:testDebugUnitTest --tests '*FlarePoolTest' --tests '*TankReturnTest' --tests '*ArmouryPassageTest.roundTheSnowbankToTheOpenArmoury'
python3 -B app/checks/night_flare.py "$APK" light
python3 -B app/checks/night_marker.py light
python3 -B app/checks/night_flare_patrol.py "$APK" app/build/reports/tank-return.bin gear.png
```

The first light sample arrived at tick 1801. The scout list, player vision
range and material agreed through the next 600 active samples including
expiry. The two sheltered room views and 5111 signal-room samples stayed
unchanged. The static doorway pair held the Reach marker fixed to assess
contrast separately from target selection. It checks the actual frame
191 projection and modelled colours. Android glyphs still need inspection.
The patrol pair repositions one pose on purpose to compare illumination.

### Stair weight transfer, the gate and audible radius

The 39 APK at `0911353d6` has SHA-256
`c6676b7998aac97171f86470a07a40d10c8090b159af70ee33f933dd65476476`.
After regenerating the landscape and APK, keep the sound sidecar beside
the original return trace. Use a separate folder for the earlier
ascent and tank-return tapes from `0da56da4d` (38) and the loaded
pre-recovery tape from `0384cfe40` (35).

```sh
./gradlew :app:testDebugUnitTest --tests '*WesternFenceTest' --tests '*TankReturnTest' --tests '*BunkerEntryTest.retreatThroughTheDoorTakeBothSuppliesThenReachTheRoofOnlyFromOutdoors'
R=app/build/reports
python3 -B app/checks/night_stair_feet.py "$APK" "$R/ascent.bin" "$R/tank-return.bin" --reference "$OLD38/ascent.bin" "$OLD38/tank-return.bin"
python3 -B app/checks/night_aftershot.py "$APK" "$R/tank-return.bin" --reference "$OLD35/tank-return.bin" --stair-legs
python3 -B app/checks/night_noise.py "$APK" noise
python3 -B app/checks/night_fence.py "$APK" "$R/fence.bin" fence --render fence.mp4
python3 -B app/checks/night_replay.py "$APK" "$R/tank-return.bin" return.mp4 --tank-return
```

The stair exception is restricted to the leg matrices during the handover.
The independent boot test checks that nothing else moved and sweeps
the transition against real board triangles. Neither approach struck
a tread in these samples. The largest grounded slide measured 25.5 mm
on the regular ascent and 5.0 mm on the loaded return. The landing
gap was 0.2 mm in both. Frames 255 and 256 matched the live muzzle in
TankReturnTest. The tracer kept the original shot position.

The host outputs decoded over 345 and 360 frames. The return draws
the sound cue from the simulation sidecar. The longer gate pass checks
the visibility of the posts, crossbars and gaps using the scene depth.
The host does not draw Android Canvas effects or certify phone speed.

### Western wall, return and HUD

For the perimeter pass, run WesternFenceTest before night_fence.py.
The 40 debug package and its 360-frame recording yielded a maximum local
decoded error of 7.64 on a 0–255 scale. Using the prior movie against
these references failed at 22.64. The 13 matched rendered views changed
only within the four wall projections. The stair check in night_descent.py
uses signal-descent.bin from SignalDescentPoseTest and the pre-change trace
as --reference. It covers the last step and the landing. All four runs
cleared the tread there, with 133.5 mm maximum landing displacement.
This check says nothing about the upper flight.

ObjectiveTrackTest follows a live route from Reach to the signal. It
checks step keys, distances and redirected targets before retiring the
marker. LowCountTest covers a persistent exclamation mark, both lighting
phases, a dry single-shot launcher and the unmarked blade.

PatrolShadowTest compares successively larger loads in eight directions.
On the 41 return trace, shadow coverage increased on 285 of 345 frames
and never decreased. Every byte outside those shadow masks matches 40.
The fence, ascent and sound recordings and all 34 packaged assets match
40 exactly. The 18 focused app cases passed. The physical trial stays open.
Debug SHA-256 for 41 is
`c0837214ac8c9e5a84a40fa119ea1c0abfd526a87a703c46db20b8316186796a`.

### Landing and action checks

The 41 Android launch script timed out. An independent check of that
same process showed the PehliRaat Ready line at 960×540 and a live
frame with the armoury objective 49 m away. The software emulator
reported skipped frames. No launch-time or frame-rate pass is claimed.

On the 42 geometry, run SignalDescentPoseTest and then
`python3 -B app/checks/night_flight.py "$apk" app/build/reports/signal-flight.bin --reference "$before"`.
Use the pre-correction full flight captured with the same test fixture.
The old trace starting with SHA-256 94a5e167 had 117 board contacts
at ticks and 324 between ticks. The corrected trace starting with
d9def37b cleared the step, boot and rail probes over four descents.
The worst support depth was 7.2 mm. The turn still needs a separate
slip check. The two uphill fixtures and the final landing did not change.

The 43 debug APK has SHA-256
`d523f53614f1e845bf46ac0616214938cec20cb92b3a027486048f08c7bbf59a`.
Its 34 assets match 42. The ascent, loaded return, sound sidecar and
hut retreat are byte-identical. All 50 selected app tests passed with
no skips, including CrowdedBearingTest, BrokenCoverTest, LowCountTest,
HealthBarTest and FieldControlsTest. The debug signature, offline DEX
audit and both geometry audits passed. Android capture is still due for 43.

### Stair pivot

For 44 run SignalDescentPoseTest, night_flight.py as above and
`python3 -B app/checks/night_pivot.py "$apk" app/build/reports/signal-flight.bin`.
The latter tracks the same tread-contacting vertices across ticks. A turn
on the centre line went from 93.1 to 37.7 mm peak travel. The four extra
side runs used offsets of ±18 and ±19.9 cm. The northern case went from
137.9 to 35.4 mm. All eight runs passed the board, boot and rail probes.
The turning swing increased from 261.7 to 297.6 mm in one tick.
Visual review is still needed.

All 17 affected tests passed. All 34 assets match 43. Ascent, exit,
loaded return, noise and hut recordings still match the previous build.
The signed debug APK passed the offline and geometry checks. Its SHA-256 is
`fa9954386f18c9a4b27fe2357fd277bec80bc7a81973d1eb6151f510828f487f`.

### First uphill crawl and opposing lenses

Run from `native/`. The low trail starts at the actual spawn. Press the
stance button while moving, hold for at least 350 ms, crawl, tap to
crouch and tap again to stand. In this take the player reaches the
sandbags, ducks and releases cover before firing.

```sh
./gradlew --offline :app:testDebugUnitTest --tests '*LowSilhouetteTest' --tests '*LowTransitionTest' --tests '*LowSlopeTest' --tests '*LowCrawlTest' --tests '*LowCameraTest' --tests '*LowTrailTest'
python3 -B app/checks/night_low.py "$apk" app/build/reports/prone-slope.bin
python3 -B app/checks/night_replay.py "$apk" app/build/reports/low-trail.bin /tmp/low-trail.mp4 --low-trail
python3 -B app/checks/night_flare.py "$apk" /tmp/night-light
```

Build 45 at `2d76f135c` passed 91 selected JVM tests. On the silent host
replay the 70 crawling frames retained at least 11,214 visible body pixels
each at 960 × 540. Peak scenery overlap across the 330 frames was 1.37%
at frame 302. The 11 s H.264 stream decoded fully. It uses the camera,
poses and cutaways of the recorded session with the APK assets. It
omits the Android HUD, sound and device timing. The tank still has a
mountain backdrop. The band across its zinc shell is a visual landmark.
The debug APK SHA-256 was
`6d416ecd89cf9a002383cb796e34a1ca92bf6cd6905007594c635870679cb78d`.

Build 46 at `79dc4e19e` passed 114 selected JVM tests with no skips, plus
NightPostsTest, the signature, offline and geometry checks. It removes
the walker's step anticipation from the crawl, separates the stance icon
from the next tap and darkens the door behind the brass lever. At dusk
and during the flare, the grip above the boards now measures 68.4 and
80.2 luminance levels above its background, up from 30.0 and 34.4.
Of 34 assets only the landscape changed. The loaded return and sound
tapes match 45 exactly. In 624 static poses the lowest skin and rifle
clearances were 0.02 and 73.58 mm, with boot support 0.02 to 6.11 mm.
Oblique sleeve contact and the moving transitions still need review.
The signed debug APK SHA-256 is
`44b3b96ea2da1601eb9911ee4e06f9cd514ce2cc8b2c422b758a654a301a3f12`.

The focused LowTrailTest rerun at `b0e858482` recorded the same forward
tape as 46. Two independent sessions used identical world-space inputs,
with look angles 180° apart. Cover cutaways differed on 186 ticks. All
330 positions, round counts, last shots and world fingerprints matched,
ending on `b7cda05767e1e1d8` after five shots with 15 rounds left.
Physical phone performance and human review remain open.

### Selection, grip and first-fight visibility

Build 47 at `4db4eeb30` passed 92 targeted app tests and three
PackPatrolTest cases with no skips. The offline audit found a single DEX,
no WebView references and no Internet permission. The signature and both
geometry audits passed. SHA-256 is
`f9a33e020809912635f5e2280f5d76a3200f096c12f84d2cbccbc7f61b794a4d`.

* FieldTargetTest starts the turn on the first tick after a tap outside
  the central third. A central tap used to move the camera 1.322°.
  AssistedYawTest checks the short arc through north, 90° in 23 or 45
  ticks, repeated draws and cancellation. It also calibrates the standing
  outdoor yard camera at six headings. A tap on an edge warning retains
  its own behaviour.
* ReloadPauseTest preserves ammo and distinguishes a pending press from
  a running action. FreshStanceTest covers the first new tap before the
  resumed clock baseline. The separate host focus checks use Android
  doubles. Real focus changes and rotation still need a device.
* In BracedTurnTest the support hand previously missed the rifle by
  16.04 mm on the reverse turn. The 12 m test now requires both hands
  within 1 mm, no angular step above 24° and the actual shot along the
  sight line. Steep close shots and the pistol require separate checks.
* The loaded return and the low trail match the 46 recordings byte for
  byte. Of 34 assets only the sentry mesh changed, restricted to RGB on
  2,973 clothing vertices. The projected torso at frame 240 differed
  from the yard by 18.6 levels before and 42.9 after. The early views
  retain covered legs, then both guards appear. These are host visibility
  checks. Actual incoming fire and the player's response need their own
  evidence.

```sh
./gradlew --offline :app:testDebugUnitTest --tests '*FieldTargetTest' --tests '*AssistedYawTest' --tests '*ReloadPauseTest' --tests '*FreshStanceTest' --tests '*BracedTurnTest' --tests '*LowTrailTest'
python3 -B app/checks/night_yard.py "$apk" app/build/reports/low-trail.bin
```

### Steering and the middle sandbags

Build 48 at `ef237f336` passed all 80 targeted cases, both geometry
checks, the offline audit and the debug signature check. Its 34 assets and
the 330-frame low-trail tape are byte-identical to build 47. The 47 replay
therefore still shows this route. The debug APK SHA-256 is
`23680489ccee62fd28087761dbcdf3ad5aeeb8ec1a780e0594c0eb3f20aff3e1`.

* SteeringTest checks the stick through an assist, including a pause at
  the centre, a thumb lift, a posture change and interruption. The stick
  adopts the new heading on arrival. The old heading previously survived
  a completed turn, while crossing the centre prematurely changed it.
* CloseHoldTest exercises oblique turns at 3 m. In the largest prior
  miss the support palm was 103.39 mm off the grip line. It can now slide
  24 mm along the straight handguard. All three cases check for less than
  1 mm of error against this bounded segment and the fixed trigger grip.
  This is a joint measurement. Pistol turns remain a separate case.
* YardShelterTest runs the same climb with and without a final peek.
  At tick 300 it tests a direct shot from each of the two guard positions
  on separate copies. Both strike the sandbags with zero damage when low.
  Standing or removing the wall costs 9.24 and 10.17 health respectively.
  The guards did not fire naturally in that interval.

```sh
./gradlew --offline :app:testDebugUnitTest --tests '*SteeringTest' --tests '*CloseHoldTest' --tests '*YardShelterTest' --tests '*LowTrailTest'
```

### Close patrol at the middle sandbags

Build 49 at `038ae5c4a` passed 89 cases in 22 suites, the two geometry
audits, offline audit and debug signature check. Its 34 assets and the
330-frame approach match build 48. The APK SHA-256 is
`c32043ab496463ede45ca8d614f28fc056d3763df3f69dec3a2eb048d625a4f5`.

* YardExposureTest follows one shot at tick 310 in two 1,800-tick runs.
  The exposed player took the first hit at 1,200. The ducked player drew
  five blind shots and lost no health. The first guard comes within a
  metre and walks on. His reaction to a close flank still needs review.
* The skinned body check finds zero contact ticks across 178 player and
  guard samples and 89 guard pairs. Before the changes, the same route
  produced ten player contacts and sixteen guard contacts. PlayerContactTest
  checks that pushing forward stops at a live guard and sliding away works.
* YardPassTest records ticks 758 through 1117 with a continuous drag.
  The guards pass at 5.73 s and the closest approach to the player is
  at 8.03 s. The player and approaching guard have at least 972 and 484
  visible body pixels respectively, excluding weapons. The maximum frame
  mean brightness step was 0.57 of 255. This silent desktop replay uses
  APK assets and Kotlin poses. It omits the Android HUD and shot effects.
* PistolTurnTest checks both hands on three close prone turns, including
  the previous 205 mm miss. PickupReachTest covers the exact 2 m limit.
  FieldPulseTest covers injury, last round and kill feedback requests.
  Physical feedback, animation feel and frame rate remain device checks.

```sh
./gradlew --offline :app:testDebugUnitTest --tests '*YardPassTest' --tests '*YardExposureTest' --tests '*SentryPassTest' --tests '*PlayerContactTest' --tests '*PistolTurnTest' --tests '*PickupReachTest' --tests '*FieldPulseTest'
python3 -B app/checks/night_exposure.py "$apk" app/build/reports/yard-exposure.bin
python3 -B app/checks/night_replay.py "$apk" app/build/reports/yard-pass.bin yard.mp4 --yard-pass
```

### Sights and two-way fire

Build 50 at `d1232eed4` passed 101 tests in 25 suites, both asset
audits, the offline check and debug signature verification. The APK
SHA-256 is `e238343848175dd352547d10808c6542754e49233d89cb31bef8ea23c82107ba`.
The two route traces from 49 are unchanged. Only the two surface materials
and the new shot material changed in the APK assets. EngagementTest was
then added and passed alongside its 11 mesh and event checks.

* DistantLookTest places one guard 120 m behind, requests the turn and
  holds fire. The new vertical field of view precedes each normal record.
  The first 65 ticks keep the wide lens. The transition finishes at tick
  74. In the final 32 frames the exposed guard measures 27 px at 720p.
  Median brightness difference from the underlying wall is 42.5 to 43.2
  on a 255 scale. Three matched poses using the earlier haze measured
  20.5 to 20.6. FieldOpticTest separately measures the 200 m reference.
* EngagementTest uses actual world ticks 1331 through 1540. The soldier
  holds fire, then returns it. Each route record ends with the quad count
  and the little-endian shot vertices submitted by the native mesh writer.
  Four shots arrive and fourteen leave. The player loses 10.21 health.
  At 4.03 to 4.17 s both sides fire. Of 65 frames with geometry, 51 have
  at least four pixels changing by 12 or more in one channel. Peak change
  covers 802 pixels at frame 124. A separate occluding surface reduced
  a tracer from 594 pixels to zero inside its bounds.
* The host plays the material fragment formulas and geometry with depth
  testing. It cannot establish Android blending, GPU upload timing,
  phone frame rate or perceived responsiveness. These replays omit HUD
  and sound. The shot layer has one draw and three bounded upload slots.

```sh
./gradlew --offline :app:testDebugUnitTest --tests '*DistantLookTest' --tests '*FieldOpticTest' --tests '*EngagementTest' --tests '*NightBurstsTest' --tests '*ShotMeshTest'
python3 -B app/checks/night_replay.py "$apk" app/build/reports/distant-look.bin scope.mp4 --distant
python3 -B app/checks/night_replay.py "$apk" app/build/reports/engagement.bin fight.mp4 --engagement
# With the yard and trail replays above, keep their neighbouring PNGs.
python3 -B app/checks/night_lip.py "$apk" app/build/reports/yard-pass.bin yard.mp4
```

### Running roll and forest edge

Build 51 at `4c6aeacab` passed 75 app cases in the package check and
19 terrain cases. Six further exterior and indoor route cases passed.
Both geometry audits, the offline audit and debug signature check passed.
The APK SHA-256 is
`531174a0819bed2795ebdb0a05f0113d03e6df81c4efcd66f0232953c11aefb8`.

* RollApproachTest starts in Pehli Raat, crosses the slope and presses
  Roll at frame 46. The shoulder passes under the body and the soldier
  enters recovery at frame 60. The head joint moves from 1.470 m to
  0.174 m above the snow and back to 1.459 m by frame 75. Peak terrain
  overlap in the moving body mask was 0.10%. The five-second route
  includes a running entry. Prone and sidearm transitions need separate
  visual review. The live roll follows the stick or the facing direction.
* The southern forest uses existing vertices. The peak of the inner ridge
  strip moved from 5.15 m above the floor to 8 m below it. The woodland
  has 0 of 1,015 exposed ridge points there, previously 567. The packed
  landscape remains at 102 batches and 278,077 triangles.
* The two nearest visible ground guards share an extra 56 rows of the
  128-wide shadow texture. DistantLookTest and EngagementTest each emit
  a route and a matching optional `-guards.bin` companion. Keep them
  together. The host rejects mismatched routes. An older capture without
  the companion draws the player shadow only. The camera, pose and event
  traces for both routes remain byte-identical to build 50. Mobile GPU
  time and motion in hand remain open checks.

```sh
./gradlew --offline :app:testDebugUnitTest --tests '*RollApproachTest' --tests '*RollTouchTest' --tests '*ShoulderRollTest' --tests '*GuardShadowTest' --tests '*DistantLookTest' --tests '*EngagementTest' --tests '*TankReturnTest'
python3 -B app/checks/night_replay.py "$apk" app/build/reports/roll-approach.bin roll.mp4 --roll-approach
python3 -B app/checks/night_replay.py "$apk" app/build/reports/distant-look.bin scope.mp4 --distant
python3 -B app/checks/night_grove.py "$apk" scope.mp4
python3 -B app/checks/night_replay.py "$apk" app/build/reports/engagement.bin fight.mp4 --engagement
python3 -B app/checks/night_tour.py "$apk" tour.mp4
python3 -B app/checks/night_replay.py "$apk" app/build/reports/tank-return.bin tank.mp4 --tank-return
```

### Sandbag exchange and western light

Run the focused app tests after rebuilding the terrain and the two mobile
materials when their sources change. Keep the guard files beside the
corresponding traces. The stone check reads the uncompressed frame 90
written by the distant replay above.

```sh
./gradlew --offline :app:testDebugUnitTest --tests '*CoverFramingTest' \
    --tests '*DuckPeekTest' --tests '*RollFollowTest' --tests '*EngagementTest' \
    --tests '*FlareFlightTest' --tests '*FlareLookTest' --tests '*DistantLookTest'
python3 -B app/checks/night_stone.py "$apk" scope.mp4
python3 -B app/checks/night_replay.py "$apk" app/build/reports/flare.bin flight.mp4 --flare
```

The flare clip starts one second before ignition. The westward walk uses
the actual mission clock with tactics isolated. The camera input in this
clip is a manual pan. FlareLookTest checks the separate automatic look,
including the Fold and skipped impact frames. The render compares three
blocked and two exposed sightlines at the armoury. A visible source must
change the exposed shots while the roof and walls hide it in the others.
The host decoder checks geometry and projected pixels. It cannot measure
handset frame time, device input latency or a player's reaction.

### Western patrol under active pressure

FlareFlightTest also walks from the armoury to the trench with Pehli Raat
tactics, spacing and the defences enabled. The camera takes no manual input
during this reveal. Render the second recording beside its guard trace.

```sh
python3 -B app/checks/night_replay.py "$apk" app/build/reports/western-line.bin west.mp4 --western-line
```

The opening second is unlit. Frame 121 is three seconds into the flare.
The check replays the measured focal length, tests the peak area of each
western soldier against the background and requires three distinct
silhouettes over consecutive frames. The Kotlin test also follows the
automatic return and the remaining duration of the light. The armoury
start is a fixture. It skips the initial mission approach.

### A visible hit and landing

Use the APK above and record the mission with the same checkout. Keep
`landing.bin`, `landing-guards.bin` and `landing-marks.bin` together.

```sh
./gradlew --offline :app:testDebugUnitTest --tests '*GuardLandingTest' --tests '*GuardFallTest' --tests '*GuardContactTest' --tests '*GuardFallFootprintTest' --tests '*OpaqueWallKillTest' --tests '*FallenGuardPoseTest' --tests '*GuardZoneRecoilTest'
python3 -B app/checks/night_replay.py "$apk" app/build/reports/landing.bin yard.mp4 --engagement
python3 -B app/checks/night_replay.py "$apk" app/build/reports/landing.bin fall.mp4 --engagement --inspect-landing
```

Check frame 124 (4.10 s) for the hit on guard 102. Follow the weapon and
shoulder through frame 156. The ordinary chase camera loses much of the
landing behind a snowbank. The inspection render changes only the view
on frames 119–173. Both are silent desktop renders of the Kotlin trace.

The simulation supplies the hit bearing and head/body result. The renderer
estimates the limb contact on the current pose. Nearby brick and sandbag
walls constrain the head, chest and pelvis. Hands and boots can still
intersect cover. On the title screen, switching off **Enemy blood** should
remove both the impact puff and the landing mark while retaining the fall.
The preference is on by default and survives a restart.

### N146.04 and N146.27 · Reload motion

Run the following from `native/` with the matching debug APK and the usual
Mesa replay environment.

```sh
python3 -B app/checks/night_reload.py "$APK"
```

The probe draws the receiver, moving magazine, loose ammunition and
bolt or cover separately. It checks the projected movement of an 80 mm
test shift and verifies that the next idle draw resets each group.
The Kotlin `ReloadPosePauseTest` exercises the actual hand and hinge paths,
checks interruption and ammunition accounting, and compares a recorded
weapon stream with the pose on every tick of a belt reload.

For a capture during a reload, supply a second `DataOutputStream` when
constructing `NightRouteRecorder`. Pass its file to `night_replay.py` using
`--weapon-uniforms PATH`. Each frame adds 20 big-endian floats in this
separate file, the column-major magazine delta followed by the four
mechanism values. Older route files still play with seated weapons.
These desktop checks leave Android frame time and visual review open.
