# Sherdil in 3D

## What is playable

Open the self-contained HTML in a WebGL 2 browser. Move with a drag, WASD or the arrow keys. The soldier aims and fires automatically. Press C during play to switch between Wide 3D and Close 3D. On touch screens tap the pause icon and choose Wide 3D, Close 3D or Overhead. P and Escape also open the pause menu. Wide 3D is the default. Your selection lasts until the page reloads. Returning to the title does not require a connection.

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
| V001.17 | The 3D missions use one reusable wind loop with stronger gusts in blizzards. Browser checks covered mute, pause, blur, restart, return to menu and overhead play. | The game uses synthesized wind. See the capture notes for the separate preview mix. |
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
| V002.10 and V002.11 | The mission report uses the campaign image. Chromium checked the 320 px layout, a retry and each locale. | The report header is still art. |
| V002.12 and V002.14 | Ground shading fades independently at each toe and heel. Matched moving frames show the boots with textured uppers, laces and raised tread. The hero has 22,732 triangles. | The shading on snow uses one extra small draw. |
| V002.13 and V002.15 | The left ridge opens onto the distant mountains. The steepest isolated change sampled at 2 m intervals fell from 8.73 m to 4.02 m. The revised cabin has six clear panes and a shaped cap of snow. | The panorama beyond the 3D ridges remains fixed. |
| V002.16 | The field controls now use a translucent gradient. Matched English and Hindi captures at 320 px verified the rescue objective and pause area against bright snow. | The new control colors were evaluated on a monitor. |
| V002.17 | A puff of breath separates from the mask in Mission 1, anchored in world space when the hero turns away. | It is omitted during reduced motion and when the camera is distant. |
| V002.18 | Broader cedar branches carry uneven patches of powder. The forest still takes one draw with 168 triangles per tree. | Instances share the same base mesh. |
| V002.19 | Settings now uses the existing mountain and watch post images, row icons and switch states. Phone-width checks covered all three languages, privacy notice, reset and credits navigation. | The privacy URL is unset. |

## Capture method

The 20-second sample uses the P016 build at `341e926`. The title lasts four seconds, Mission 1 lasts four seconds, and the Mission 16 bridge crossing lasts six seconds. Day and night blizzards in missions 8 and 18 close the sample. The video predates the dedicated settings and tribute screens.

Chromium rendered the 540 × 960 pictures with software WebGL, scripted controls and a returning test profile. The 600 frames play at 30 frames per second. This rate does not measure device performance. The audio uses the game's own footstep and combat buffers timed to a replay of those frames. Wind under the title and at scene cuts was mixed for the preview. The 48 kHz mono AAC track peaks at −2.7 dBFS after decoding.

The [quality rubric](QUALITY.md) describes the remaining device, visual and human checks. No review scores have been assigned.

## Chowki and campaign update

In the P020 build at `766b3e8`, the tribute precedes the title. The title camera and the WebGL layer stop moving after the opening shot. A separate canvas draws falling snow. The story keeps the original six opening stills and adds five later ones with a hand-drawn, animated Tiranga at the summit. The credits offer a replay of scenes that the player has seen.

| Change | Evidence | Remaining limit |
| --- | --- | --- |
| V002.21 | Three small joints let the lower pack and pouches lag the stride. Fourteen matched frames and the rig tests covered normal motion, carrying and the resting pose. | Hand-authored motion still needs human review. |
| V002.22 | Each of 532 campaign boulders stayed inside its collision radius. Each rock uses 149 triangles. Matched missions 3 and 4 kept the same draw counts. | Their collision shapes remain simple. |
| V002.23–25 | The title has a rendered fallback. The eleven story scenes passed the review in IZZAT.md. | The fallback does not render live geometry. |
| V003.01–03 | The chowki soldier turns once in eight seconds. The live view uses three draws including the shadow and background. The hero kept both feet on the ground and both hands on the rifle across 73 sampled poses. | The WebGL view changes with the uniform. The still on devices without WebGL wears olive. |
| V003.04–05 | The four home rooms read local progress. The mission list, settings, new-medal state and Endless lock were exercised in Chromium. | These are summaries. Spending, claiming and server rankings come later. |

The eight-second chowki clip is a silent capture of 192 game frames at 720 × 1280, using a seeded returning profile, a controlled clock and software WebGL. The 24 fps playback is independent of device performance. The sample follows the full turn and uses the P020 game for every frame.

## Field briefing and HUD update

The current eight-second Chowki clip uses the P022 game at `a046afc`. It replaces the P020 capture above. The same recording method and returning profile were used, with the independent head movement visible. All 192 captured frames are distinct and the H.264 stream is silent.

| Change | Evidence | Remaining limit |
| --- | --- | --- |
| V003.06–07 | The sentry scans the path independently over 10.7 seconds. The rig kept the same wrist contacts, grounded soles and static low-motion pose across matched checks. | The full scan takes longer than the recorded turn. |
| V003.08 | A 448-square snow texture replaces a 512-square one and combines wind-shaped ripples with grit. Seven browser frames kept the same geometry and draw counts. | The wind shapes are baked into the terrain material. |
| V003.09 | The daylight sky no longer stretches into streaks above the high ridge. Below logical row 149 the observed change was at most one colour level. | The daylight backdrop uses a temporary canvas of roughly six MiB and falls back to the original sky when a context is unavailable. |
| V003.10 | Chromium produced 192 distinct frames. Decoding the current clip verified 720 by 1280, 24 fps, 8 seconds. | This is a controlled recording of the game. Hardware performance remains unmeasured. |

## First patrol at the post

The patrol movie comes from the P027 build at `07ae8be`, SHA-256 `6cf39ea60853dc9950242f2fe8a02c80ade0dddd77a76075b33372fbeb34bb8d` for the offline HTML. It follows a returning player in Mission 1, from a short pause by the timber post to a run past the truck and into the valley. It shows the entire game viewport with the HUD. The first-use prompts arrived later in P028.

| Change | Evidence | Remaining limit |
| --- | --- | --- |
| V003.11–12 | The post has recessed panes, fir reflections and structural trim. Angled glass and wipers give the truck cab depth. Matched field frames kept the draw counts. | Frost and reflections are painted into materials. |
| V003.13 | During quiet moments the Mission 1 sentry checks both sides, turning up to 18 degrees one way and 12 the other. The stance test verifies the grip and planted feet. Six ticks return the gaze to the sights. | The scan is authored. Reduced motion holds the idle skeleton still. |
| V003.14 | The pack lid and lower pouch taper into the webbing. Stitched straps, loops and slider lips use the existing material. The full hero went from 22,732 to 22,468 triangles, with the same draw counts in five gameplay frames. | The pack follows the skeleton without fabric simulation. |
| V003.15 | The player rig notices shots even when sound and effects have consumed the frame events. Tests with LMG, sniper, grenade, mortar and Bofors distinguish new fire from reload time. | A bayonet timer resets on a miss too. Only an explicit hit event can interrupt the glance for that weapon. |
| V003.16 | Chromium rendered 270 distinct 720 by 1280 game frames. The nine-second H.264 capture uses 30 frames per second, AAC mono at 48 kHz, 31 in-game snow steps and wind. The MP4 decoded and matched SHA-256 `e5e4e25df6a2d21d21c0338a1721f7dec59962f56fb6d37ae0f00fadc4eb3c04`. | Software WebGL used a controlled clock. Audio ran through the game graph offline on that same timeline with gain and fades. This route has no combat. It measures neither frame rate nor latency on a phone. |
| V003.17 | At zero health the soldier braces with both feet down, then rises over 15 protected ticks. A same-tick refresh covers the recovery before time resumes. The rig checks cover both grips, foot contact, carrying and reduced motion. Chromium rendered the offer, the first frame back at 60 health, and six successive 100 ms samples. | Reduced motion switches poses directly. An immediate developer defeat during the close opening camera puts the upper body behind the offer until the panel closes. |
| V003.18 | Four sprays of fir needles and powder share a 256 by 128 texture. More overlap hides the exposed trunk. Mission 1 at ticks 0, 18, 192 and 242 and Mission 6 at opening retained their render counts. The forest stayed at one instanced draw and 168 triangles per tree. | The branches use intersecting planes. The comparison uses the game camera and software WebGL without the HUD. |
| V003.19 | The player rifle carries a short warm flash for one tick of recoil. The flash follows the bone after the game has consumed the fire event. A retry, a different weapon or reduced motion does not light it. | The flash uses 21 triangles. If other tracers are already visible it can cost one draw for that tick. |
| V003.20 | The earliest trail starts at the barrel height, then rejoins its normal path by tick six. In a scripted Mission 1 encounter the opening shot and two later bursts took 27 draws each. The preceding idle frame matched byte for byte. | The first segment in the player's arm is replaced by the flash. Game collisions retain their original positions. Reduced motion keeps the previous tracer. |
| V003.21 | The field study follows the Mission 1 rig through a turn, a run, four shots and a stop. It uses the V003.20 scene, seed 2028 and a start at (984, 404). All 210 decoded frames differed at 720 by 1280. The game audio graph played wind, 13 snow steps, shots on ticks 109, 122, 135 and 148 and two defeat cues. The seven-second H.264/AAC file decoded in full with a −1.6 dB peak and SHA-256 `ad343a540f779ec3fff20f167eadd7dac3245127853fc78ad944666034127e98`. | This uses a staged 45° tracking camera, no HUD, two off-camera opponents added on step 108, software WebGL at a controlled 30 Hz and offline 48 kHz audio with gain and fades. The live camera and phone performance differ. |
| V003.22–23 | An optional camera tracks the soldier from 4.25 m behind and 1.2 m above the ground. The projected standing height is 493 of 1280 px. The frustum test covers boots, head and recoiling barrel through 16 running directions. Changing distance preserves the paused pose and original camera on return. | The field of view is narrower on the ground. Close tracking always faces north. Offscreen warnings and the locator still matter. |
| V003.24–25 | The pause menu offers three views in all three languages. Chromium at 360 by 640 switched from wide to close to overhead and back to close, held the clock at 2:59 through resume, then took two C presses and produced the same close frame byte for byte. A second tap on the same choice triggered zero WebGL draws. A run with WebGL disabled hid the controls. | The close camera is a live gameplay setting with the full HUD. It is distinct from the camera used to record the field study. The three-second resume countdown still applies. |
| V003.26–28 | The first helmet pickup adds a stitched winter cover and tabs. The first jacket fits shoulder guards and side armour. Three close-camera angles retained their draw counts. The hero uses 22,468 triangles in standard kit, 22,568 with the cover, 22,636 with the jacket and 22,736 with both. A test selects each upgrade through the actual choice step at tick zero, verifies the camera, then checks that subsequent levels and medicine keep the same geometry. | The comparison uses staged in-engine views. The first selection changes the visible equipment. Additional levels improve the stats only. The full kit uses the current hero triangle budget. |
| V003.29 | White, yellow, orange and red cloth identifies the rifleman, marksman, gunner and medic. The sleeve and helmet bands kept the original triangle and draw counts in four matched Chromium views. The test verifies the shared band palette and unmarked opponent uniforms. | Each role now has a cached mesh pattern. The four allies retain the lighter rig. |
| V003.30–31 and V003.33 | The mission reads the worn uniform once when it opens. The palette test covers the player and four squad members in all 12 entries, checks bands and unmarked foes, and fits both gear upgrades. Jungle remained byte-identical in a matched comparison. Browser fixtures wearing snow and jungle each used 24 draws in the live close camera. | The snow variants share one extra 512 KiB texture. The shop currently displays a summary. Prepared saves supplied the equipment for these checks. |
| V003.32 and V003.34 | Shaped canvas, a strapped bedroll, buckles and a lower pocket replace the flat pack on each squad member. Removing degenerate end faces brought the total to 3,642 triangles per banded ally from 3,652. Draw counts matched across seven views. Player and opponent buffers were unchanged. | The pack follows the torso. The helmet and upper arm bands retain role colours. Webbing on the pack follows the selected palette. |
| V003.35 | A seven-second 720 × 1280 rear tracking study at bc17876 follows the player and four squad members for 39.25 m. A 27 cm lateral camera adjustment keeps all five silhouettes apart. The 210 source and decoded frames were distinct. All 24 snow contacts match the 48 kHz game audio trace. The AAC mix peaks at −4.5 dB. | Staged mission 1, jungle kit, controlled time, no waves, pickups or HUD. The custom shot uses the game rigs and landscape. Rendering speed on a phone is unmeasured. Sherdil-Squad.mp4 SHA-256 starts 81c499defe53. |

## Field silhouettes

| Work | Evidence | Limits |
| --- | --- | --- |
| V004.01–04 | A compact rifle and dark cap distinguish regular infantry. A green marksman has a longer barrel and scope. Reissuing a pooled actor retains its skeleton and hides its old kit. The wrist and visible-skin checks run in valley-foes and valley-cast. | A rifle carried by a contact unit does not change its combat rules. |
| V004.05–08 | A slim runner holds a forward blade and swings the free hand with the opposite boot. The grip check samples a full stride. The live travel check measures 130 ticks at the published speed. Inactive skins are released along with the view. | The timing changes only the render rig. |
| V004.09–13 and V004.16 | A staged 1600 × 900 WebGL2 snowfield shot shows the four walking roles, left to right. Their visible meshes contain 4,388, 4,300, 4,564 and 4,452 triangles. Projected bounds are separated by at least 57 px. The largest wrist gap is below a micrometre. The image took 16 draw calls. Sherdil-Silhouettes.png SHA-256 starts c2624aefff15. | This is a comparison with a custom camera and lighting. The fixed-speed lead-ins use 13, 17, 10 and 21 ticks, with the HUD and combat omitted. It does not measure frame rate. |
| V004.14–15 | A controlled mission 20 fixture shows partial health bars over a bunker, heavy and gun crew in both Wide and Close 3D. A single instanced batch updates all bars. The boss retains the header health bar. | Depth testing and the sight limit keep bars out of occluded areas. The test used software WebGL. |
| V004.17–18 | The fabric tests enforce 3,440 triangles for regular infantry and 3,672 for heavy armour. The re-render used 3,332, 3,296, 3,402 and 3,380 respectively and kept 54 px of separation in the same 16 draw calls. Updated Sherdil-Silhouettes.png SHA-256 starts d47b8a30f1df. | Smaller accessories have fewer radial segments. The same wrist and texture checks pass. |
| V004.19–22 and V004.31 | A forward barrel clears both bunker sandbag courses. The lock uses 18 separated segments. The shot is continuous. A dark border surrounds the growing charge. A lamp batch is created only when an armed Drone comes into sight. | The contrast check used staged projectiles under bright snow and grayscale night. The last allocation change followed a failed squad pooling check and passed it on rerun. |
| V004.23–25 | The 22-dash shield drops on the tick the last bunker falls. A russet cap and muted shoulder bars use the same pooled skeleton as heavy infantry. Mission 10 used 23 scene draws before and after the clothing change. The Commander uses 3,632 triangles. | The weapon obscures part of a shoulder bar at close range. |
| V004.26–30 | Two crouching figures and a field gun share 3,968 triangles in one mesh. In both cameras the cache blocking the soldier's boots fades and the second cache stays opaque. The active crate test covers returning to opaque at the same transform. | The crew figures hold their poses. Very low pallet slats can still cross part of the boot outline. |

## Night patrol

| Work | Evidence | Limits |
| --- | --- | --- |
| V005.01–03 | The clear moonlit pass samples the existing mountain texture. The night renderer keeps ground fog and lets the treetops emerge above it. WebGL2 Mission 5 on seed 1999 used 22, 26, 37 and 26 scene draws in Close and 22, 27, 39 and 26 in Wide at ticks 45, 915, 972 and 1150. The flare had 5.6 seconds left at 972. Both cameras returned to moonlight by 1150. The opening close capture has SHA-256 prefix 693b954dc091. The wide flare capture starts 35280c486024. | The camera comparison used the game bot, combat decals off and 55 ticks of motion history before each sample. The moon, stars and distant peaks are drawn at infinity. One additional draw applies on clear nights. A night blizzard hides them. The figures are draw counts on software WebGL, not frame rates. |
| V005.04–06 | On a confirmed hostile shell launch the field gun slides about 18 cm inside its sleeve. It returns to the original vertices by tick ten. Tests cover two guns, interrupted drawing, pausing, recycling and reduced motion. | Only the tube and muzzle travel. The two crew members hold their crouch. |
| V005.07–09 | Both crew members now wear goggles, scarves, gloves, knee protection and strapped packs. The mesh checks verify four soles at snow level, face coverage and nonzero triangle areas. The complete gun and crew use 4,140 triangles in a single mesh. | The equipment is fitted to these two poses. It has no separate cloth simulation. |
| V005.13–14 | A 258-tick night trace from tick 900 gives 7 hip turns above 30° per tick, down from 55. Peak hip and chest turns fell from 116.8° and 117.8° to 37.8° and 61.5°. Horizontal bore error stayed below one microradian for 19 shots. The turn tests check wrist contact, dark targets, camera toggling and a sudden flank. | The ready stance anticipates only visible targets. An unexpected reversal at discharge can still require a fast pivot. The night film predates this change. |
| V005.17–19 | A scene pool holds up to eight spent cases. Motion inherits the runner's velocity at launch, then follows gravity independently of the rifle. On a close side camera tracking the player in Mission 5, tick 999 showed one case, 1000 showed a flash and a new case within .001 px of the port, then 1001 showed the separated case without flash. These frames cost 44, 45 and 44 scene draws. The tick 1000 capture has SHA-256 prefix 074b7aeb8a2d. | One case per rendered INSAS burst, with no collision or persistence on the ground. Reduced motion omits the pool. The diagnostic camera follows the rifle and omits the HUD and health bars. |
| V005.15–16 | Holding a planted ankle reduced mean horizontal contact travel from 35 to 3 mm on a curved run. On Missions 1, 5, 7 and 10 the means fell from 36, 231, 23 and 53 mm to 10, 94, 11 and 16 mm respectively. Stops, jumps, seeks, reduced motion and pooled reuse have regression cases. | The most abrupt release in Mission 1 added 29 mm and in Mission 7 added 7 mm to peak contact travel. No increase in peak travel across all steps. Some sliding remains during abrupt reversals. |
| V005.20–22 | Rounded handguard flutes fund a continuous sight shell and recessed lenses. The same close camera at Mission 5 ticks 999–1003 used 56 fewer submitted triangles on every frame. Calls stayed at 44, 45, 44, 43 and 44. Flash state, port projection and every projected case position matched across the five frames. The updated shot has SHA-256 prefix c5b952dfd9d6. | The shot uses the inspection camera described above. The glass is tinted geometry with no extra reflection pass. |

[Moonlit Pass capture, sound and verification](captures/moonlit-pass.md) documents V005.10–12.

## Formation movement

The rifle ally in the Mission 5 patrol provides the reference path for V006.01–04. Both runs use 258 changes of pose after a warm-up at tick 899.

| Measure | Before | After |
| --- | ---: | ---: |
| Peak hip turn per tick | 118.0° | 17.2° |
| Mean flat-sole travel during contact | 24.3 cm | 7.5 cm |
| Mean toe travel during contact | 21.5 cm | 8.6 cm |
| Footfalls | 42 | 42 |
| Longest flight with both boots raised | 2 ticks | 2 ticks |

The ally plants the sole, rolls over the toes and turns the shoulders before the hips. At catch-up speed, the curved run improved from 6.6 to 0.6 cm of mean sole movement. During extreme repeated reversals peak toe movement increased from 15.8 to 20.0 cm, while peak overall step travel decreased from 79.8 to 67.9 cm. The measures use a level ground plane. Uneven snow and abrupt direction changes can still produce slip.

## Summit ceremony

After Mission 10, the soldier climbs to the other three members of the patrol. The mast rises from 3 to 4.5 seconds. The flag opens over the next two seconds. Snow clears, and the final card is readable from 8 seconds until dismissed. The sequence can also be reached through Credits after a win.

| Change | Evidence | Limits |
| --- | --- | --- |
| V006.08 | The squad climbs an original 3D snow ridge. The clear sunrise behind it is an original generated landscape in `art/valley/summit.webp`. | Distant mountains are a single fixed plate. |
| V006.09 | Four low-ready rifle poses and a separate glove reach use the two-link elbow solver in `summit-arms.ts`. | Only the lead soldier operates the mast. |
| V006.10 | The flying edge folds in depth with perspective compensation. The mast remains upright. The wheel has 24 spokes. | This is a constrained fabric animation. |
| V006.11 | `test/app/summit-contact.test.ts` verifies wrist connection and mast contact during the grip at 60 Hz. | Contact uses points on the glove. |
| V006.12 | Reprojecting the foot markers onto the triangulated ridge reduced maximum sole penetration from 144.6 to 10.7 mm. The final step plants without dragging the lead toe. | Snow grain and the slope model differ by up to about 8 mm. |
| V006.13 | The existing WebGL canvas renders the ceremony and releases the prior mission. The game showed the climb, grip and unfolding flag during a browser win check. | These are desktop checks. |
| V006.14 | A fallback uses 56 rendered poses at 10 fps with one ridge image. The pose sequence and background occupy roughly 221 KiB together. | Only the lead soldier moves in this version. The supporting soldiers use the default uniform. |

### Summit polish

- V006.15 ends the flat boot track behind the lead soldier, where a strip previously projected out over the ridge. The new terrain test samples the compacted trail and verifies a drop of at least 80 cm at the back edge. The fallback ridge uses a fresh render from the same camera.
- V006.16 varies the depth, speed, drift and start point of each flake using a repeatable hash. Snow fades away from the hoist before it rises. The live render was reviewed at 0, 3.7 and 7.1 seconds with a 960 × 1140 crop of the in-game panel.

### Motion in the live field

- V006.17 keeps the 16 Josh flecks in the existing 3D impact batch. The arc rises behind the soldier, and small gold centers fall off across the view ray. The camera test covers ten clock samples in three views. A Mission 1 WebGL check showed a clear ring before the cards, including when the camera was close to the arriving soldier.
- V006.18 synchronizes light and fog with the flare. Mission 5 WebGL samples of the same region measured brightness 60.02 at night, 89.2 during ignition, 118.03 at full illumination and 92.26 as the light faded. The simulation's sight change remains immediate.

## V007 · Worn equipment

| Pockets | How to inspect | Checks |
| --- | --- | --- |
| V007.01–07 | Turn the Chowki sentry from brow to nape. The standard shell has stitched seams. Net cords follow the dome. The snow cover has a gathered hem. Stowed glacier goggles, ochre binding and weathered brass change the silhouette or surface. | The helmet suite checks the cache, triangle limits, non-degenerate surfaces, sleeve and headband colours. All share the existing cloth atlas. |
| V007.08 | Look along the optic and handguard in Close 3D. | All eight finishes have different vertex colours. Gloves, sights, joint weights, normals and the barrel profile stay in place. |
| V007.09 and .12 | View the left sleeve from the side with the rifle raised and lowered. | The first design sat inside the pouch. Three inward rays now reach each exposed stripe before the pouch. The cloth panel exchanges two radial sections for the embroidery. |
| V007.10–11 | Change the outfit and return to Chowki. Reopen the game. | Both animated portraits share the mission skin. The opening camera still comes to rest and the Chowki gaze remains independent of the hands. Static fallback images and campaign story art retain their original costume. |
| V007.13–14 | Turn on dashed warnings. Watch a hostile blast, a friendly grenade and the last second of a sniper lock. | Twelve gaps distinguish a hostile radius. The friendly ring stays solid. The sight line thickens on the simulation clock. |
| V007.15–19 | Inspect each shop category. | Each camera follows the selected part during the timed turn. The live view shares the field canvas. The offline sheet is decoded on demand. |

## V008–V013 · Watch on the ridge

| Pockets | What changed | Evidence |
| --- | --- | --- |
| V008.01–05 | A continuous visor meets the helmet clips. A stitched winter gaiter follows the covered nose, chin, jaw and strap buckles. | The soldier face tests check coverage and geometry. The player is an original clothed, masked adult rig. |
| V009.01–05 | Three layers of windblown mist sit in the distant saddles. | The Mission 1 and 3 WebGL comparisons added one draw and 36 triangles. At tick 45 the pixels below row 248 were identical at 360 × 640. Night and blizzard scenes omit the effect. Reduced motion holds it still. |
| V010.01–05 | A running foot throws loose grains behind the planted sole. | The track and powder tests cover snow, deck, ice, slow steps, redraws, skipped frames and reduced motion. One captured contact added 20 triangles in one draw. Both 3D cameras showed the effect. The overhead image was unchanged. |
| V011.01–04 | Shoulder sliders, loaded pouches, a release buckle and stitched panels follow the vest. | Geometry checks across 576 looks and four armour fits measured 22,316–22,718 triangles against a 22,736 limit. |
| V012.01–04 | The wraparound lens reflects an alpine skyline as the soldier turns. Its warm highlight fades in low light. | The visor uses a procedural reflection within the existing uniform material. The glass tests cover UV isolation, continuous normals, lighting and shader changes. It does not mirror nearby actors. |
| V012.05 | Refreshed the 26 offline shop thumbnails with the new kit. | The kit sheet comes from the real rigs via tools/kit-sheet.ts. |
| V013.01–03 | The soldier raises his right glove to the ear cup, listens and returns to the grip. Chowki and the opening shot share the reach. | The radio tests sample both wrists against the rig at 60 Hz. The shop disables the gesture. Jumping to the title’s final frame restores the grip. |
| V013.04 | Updated the two stills on devices without WebGL. | tools/sentry-plates.ts captures the default outfit using the actual camera, lighting and poses. |
| V013.05–06 | Turn the head toward the lifted hand and lower the muzzle as the support arm takes the weight. | A camera inspection exposed an elevated elbow despite connected wrists. Tests now require the elbow to stay at least 55 mm below the shoulder during contact and the muzzle to drop more than 18 cm in the opening. |

The GPU comparisons above were made with desktop Chromium and SwiftShader. Draw and triangle counts describe these shots. Phone frame times, battery use and human realism scores remain unmeasured.

## V014–V016 · The opening view

- V014.01–06 refine the timber post. The grain follows the boards, masonry is staggered, and the roof has a continuous ridge. A shallow snowbank hides the contact line. The glazed window and latch remain in the same draw. A matched Mission 1 WebGL check held at 26 calls. The near side of the bank is still pale against the stone in shadow.
- V015.01–03 use the existing normals of the scattered stones and a mineral tint which fades at distance. Matched title, Mission 1 and Mission 3 renders retained the same draw counts, triangle counts and textures.
- V016.01 turns the opening sentry toward the viewer and eases the camera out. The 196-frame check projects the glove and helmet against the safe area and checks the facing direction of the visor. Both boots stay planted.
- V016.02 refreshes the default offline portrait with the updated camera and foreground. The Chowki still is unchanged.

## V017 · Inspect a soldier at Chowki

Tap the live portrait or press I to move closer. Drag left or right to turn. The arrows and the A and D keys step 15 degrees. Tap again or press Escape to return. The next Back action opens the regular exit confirmation. The portrait is still on devices without WebGL and has no inspection prompt there.

- V017.01–02 hold the current bearing and release cancelled gestures. Reduced motion changes camera distance immediately.
- V017.03–04 check helmet clearance through 72 turns at each of five camera distances. Re-entering the menu starts at full length.
- V017.05–06 connect the controls to the game. In a 360 × 640 reduced-motion Chromium run, one arrow tap followed by the opposite key restored the exact original close-up. Escape restored the original full figure. Drag and the moving camera both worked before opening the mission list.
- V017.07 blends the lower edge into the menu. The last pixel of the portrait darkens while the first row of the mission button remains untouched.

## V018–V019 · Cedar skyline and equipment

- V018.01–04 layer rounded snow over the high branches, taper the bark and root each bough in the trunk. Colour extends beyond the needle mask so the outermost tips survive mip filtering. Each tree stays at 168 triangles and 324 vertices with a 256 × 128 texture. Sprays can still look thin when viewed edge-on.
- V019.01–04 give the sight a recessed lens with a shifting sky reflection, catch glancing light along the worn metal and recess the centre of the muzzle. These share the existing geometry pass.
- V019.05 rebuilds the title, Chowki still and equipment sheet with the same geometry and materials. The sheet covers uniform changes, weapons and headgear. The stills retain the default kit.

## V020–V022 · Rescue, transport and storms

- V020.01–03 give a resting ally a responsive gaze. The carrier settles into a braced pose for lift and return. A low field litter sits beside the base. In matched controlled Mission 4 states with waves off, the approach, carry and successful return preserved timing and positions. The visible litter and shadow add two draws and 664 triangles at arrival.
- V021.01–07 put tread and load on the tyres, seat the cab over closed wheel arches, add frosted finish, steel rims and a painted ridge reflection in the glass, and secure the cargo behind the timber gate. Fixed reflections share a 128 × 128 atlas. The vehicle uses 2,194 triangles in one draw. The matched Mission 1 field view stayed at 22 draws.
- V022.01–03 cool the storm light and fade the distant treeline without bleaching the nearby actors or cutting bright holes through the canopy. Matched Mission 8 and 18 views kept the same HUD pixels. Reduced motion holds 768 grains in world space. Normal motion moves 2,304.

## V023 · Arriving at each mission

Tap the briefing scene or press M for the map. Tap again or press M to return. Play starts the mission at any point. Hazards and I open the detailed briefing. A device without WebGL goes straight to the plan. A motion-reduced device goes straight to the final pose.

- V023.01–06 build the 4.2-second arc at the mission’s actual departure point. The camera test samples 85 positions on each of the 20 maps. The equipped soldier checks the high pass, exhales in the cold and looks down the trail. The animation uses its own clock and creates no live world, spawns or rewards.
- V023.07–11 place the scene in a 640 × 560 logical opening on the shared graphics surface. The map is created on demand and the 3D return button stays outside its markers. The render stops when the camera settles. A 360 × 640 touch run returned to an identical resting frame after a map visit. With reduced motion, the M and Shift-M round trip restored the identical image without another 3D draw. I still led to mission details.
- V023.12–15 pan the distant panorama with the view. The nearest terrain, cabin, cedars, rivers and soldiers have depth. Contact shadows follow the slope sampled under the stationary boots. The moon respects the frame’s aspect ratio. Blizzard briefings use the same snow field as their missions.
- V023.16–18 add a repeatable camera review tool, keep bright sample holes out of the distant cedars and show the hands and equipment in profile. The stance test projects the head and the end of the prop at 127 points along the sweep. The tool can capture a chosen frame without advancing gameplay.

To sample a frame, bundle the browser helper from the project root.

```sh
node_modules/.bin/esbuild tools/brief-frames.ts --bundle --global-name=BriefFrames --loader:.webp=dataurl --outfile=out/brief-frames.js
```

In a local page with that script loaded, call the following in the console.

```js
const shots = await BriefFrames.studio()
const { image, calls, triangles } = shots.sample(6, 2.1)
shots.dispose()
```

The image is a PNG data URL. The last argument of `sample(8, 0, true)` selects reduced motion. This helper stays outside the offline file.

## V024 · Saathi movement and equipment

V024.01–05 distinguish a search retry from a real volley, use the companion pace for walking, lower the weapon at ease and fit compact packs for different roles. A firing companion turns toward nearby visible activity. Its visual bearing may differ from the simulation’s target priority.

Matched Mission 17 idle, rear, moving and volley captures kept the serialized game state and draw counts identical. The three lighter packs saved a total of 2,700 submitted triangles including the shadow pass. These are geometry counts from a controlled scene. Phone frame timing remains unmeasured.

## V025 · A high glide

V025.01–05 bring a bearded vulture across clear daylight briefings. Its 2.82 m span, separated flight feathers, banking path and tail trim use one draw and 80 triangles. The 127-point check projects the silhouette through the camera move. Night and blizzard views omit the bird. Reduced motion holds the final pose.

## V026 · Impressions in the snow

V026.01–04 fit contact across the width of each boot. A granular six-chevron tread follows the outsole. Snow slowly softens the older tracks, faster during a blizzard. Each stays where it landed. Timber and ice retain their surface rules. The comparison held six footfall cues and the draw count constant. Each print uses two triangles, saving 576 triangles over six prints. The close inspection used reduced motion to isolate contact and tread from the powder spray.

## V027–V029 · Field kit, watch and pass

The [2,414-pocket review](review/2414/README.md) records the field cases, rest and rescue poses, close-view breath, daylight cedars and the moving skyline. It includes the graphics recovery receipt and a repeatable Mission 3 camera run. The distant summit is still painted. The valley walls, tree line, soldier and field gear are rendered in 3D.
