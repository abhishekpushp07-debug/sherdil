# S024 Pehli film: 90 second: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S024.01 [MAX] [T1] Lay out eighteen shots and their captions
- [ ] S024.02 [STD] [T1] Set up the twenty picture files
- [ ] S024.03 [STD] [T1] Draw one red kite for every shot
- [ ] S024.04 [MAX] [T5] Play the flute tune, stop it, hum it
- [ ] S024.05 [MAX] [T5] Sound the drum and the full theme
- [ ] S024.06 [MAX] [T5] Add the sounds of the scenes
- [ ] S024.07 [MAX] [T5] Shot 1: dawn over the green valley
- [ ] S024.08 [MAX] [T5] Shot 2: the meadow fair
- [ ] S024.09 [MAX] [T5] Shot 3: Kishan waves and becomes a photo
- [ ] S024.10 [MAX] [T5] Shot 4: the lake and the reflection
- [ ] S024.11 [MAX] [T5] Shots 5 and 6: tree line and boots
- [ ] S024.12 [MAX] [T5] Shot 7: shadows on the tent wall
- [ ] S024.13 [MAX] [T5] Shot 8: the red kite and the red lake
- [ ] S024.14 [MAX] [T5] Shot 9: shoes and diyas
- [ ] S024.15 [MAX] [T5] Shots 10 and 11: the climb and scope
- [ ] S024.16 [MAX] [T5] Shots 12 and 13: order and photograph
- [ ] S024.17 [MAX] [T5] Shot 14: the kite strip on his wrist
- [ ] S024.18 [MAX] [T5] Shots 15 and 16: helicopter to the peak
- [ ] S024.19 [MAX] [T5] Shots 17 and 18: landing and title
- [ ] S024.20 [STD] [T2] Keep the film within size and length
- [ ] S024.21 [STD] [T1] Guard the izzat rules by test
- [ ] S024.22 [MAX] [T5] Play it before the first mission only
- [ ] S024.23 [MAX] [T5] Watch all ninety seconds against the storyboard
- [ ] S024.24 [YOU] [T5] Owner watches the opening film
- [ ] S024.25 [STD] [T2] Phase gate: Pehli film: 90 second

### S024.01  Lay out eighteen shots and their captions   [MAX] [T1]
Goal:   The intro film is registered with 18 moving shots, 90 seconds in all, ten of them captioned in three languages.
Read:   docs/v2/FILM_INTRO.md, src/film/timeline.ts, src/film/player.ts
Change: src/film/films/intro.ts, src/film/player.ts, test/app2/intro.test.ts, src/film/timeline.ts
Do:     1. Write the test "intro: 18 shots at storyboard times, 90 seconds, none still, ten captions in three languages". 2. Times: 5 s each up to shot 16 ending at 80, then 80 to 86 and 86 to 90; placeholder layers are shapes or particles. 3. Register id intro in the film registry of src/film/player.ts with seen mark story.intro. 4. Add keys film.intro.N in src/core/data/strings.ts for shots 1,3,8,9,10,11,12,14,16,18, Hinglish word for word; the lake is Aaina Jheel. 5. Give shots an optional caption2 {key, at} in timeline.ts: shot 14 shows 14a (Meera), then 14b (Arjun) from its second 2.5; shot 18 reads "SHERDIL: AKELA SHER".
Check:  npm run test:one -- "intro: 18 shots at storyboard times"
Expect: 1 pass, 0 fail
If stuck: Shapes and particles are enough; pictures come next pocket.
Criteria: I1.1, I1.3

### S024.02  Set up the twenty picture files   [STD] [T1]
Goal:   Twenty named placeholder pictures for the intro exist under art/film/intro.
Read:   src/film/draw.ts, src/film/films/intro.ts, src/web/film.ts
Change: src/web/film-art.ts, src/web/film.ts, art/film/intro/, test/app2/intro.test.ts
Do:     1. Write the test "intro: twenty picture names have files": each name has a webp, film-art.ts names all twenty, film.ts imports film-art. 2. Write small placeholders: s01a s01b s01c s02 s03a s03b s04 s05 s06 s07 s08 s09 s10 s11 s12 s13 s14 s15 s16 s17. 3. Create src/web/film-art.ts importing all twenty under those names. 4. src/web/film.ts passes them to the film drawing assets; later shots only replace files.
Check:  npm run test:one -- "intro: twenty picture names have files"
Expect: 1 pass, 0 fail
If stuck: Write placeholders with a short @napi-rs/canvas script, then delete the script.

### S024.03  Draw one red kite for every shot   [STD] [T1]
Goal:   One kite drawer with one colour constant is used by shots 2, 4, 6, 8, 9 and 14.
Read:   src/film/draw.ts, src/film/films/intro.ts, src/render/stills.ts
Change: src/film/draw.ts, src/film/films/intro.ts, test/app2/intro.test.ts
Do:     1. Write the test "intro: the red kite is in shots 2 4 6 8 9 14 with one colour": also drawFrame mid-shot on the fake canvas fills with that red. 2. Add shapes id kite with tail, taking size, angle, wet and torn variants. 3. Use one exported red constant for kite, reflection and wrist strip. 4. Place a kite layer in those six shots.
Check:  npm run test:one -- "intro: the red kite is in shots"
Expect: 1 pass, 0 fail
If stuck: Wet and torn variants change shape, never the red.

### S024.04  Play the flute tune, stop it, hum it   [MAX] [T5]
Goal:   A flute tune plays from second 0, fuller from 5, cuts off at second 22, and returns hummed at 40 and 60.
Read:   docs/v2/FILM_INTRO.md, src/audio/music.ts, src/web/mixer.ts, src/film/films/intro.ts
Change: src/film/films/intro.ts, src/web/mixer.ts, src/film/timeline.ts
Do:     1. Compose one eight-bar tune of your own as note data. 2. Add cues tune, tuneStop and hum; hum is a soft low wave with vibrato, quieter at 60. 3. Place cues at 0, 5, 22, 40 and 60 seconds. 4. Register hear-cue film:intro:tune in src/web/cues.ts rendering seconds 0 to 65.
Check:  HEAR: npm run hear -- film:intro:tune; single flute notes from 0, more notes from 5, hard stop near 22, silence, humming near 40, quieter near 60
Expect: five moments heard
If stuck: Stop means a hard cut with 30 ms release, not a fade.
Criteria: I1.3

### S024.05  Sound the drum and the full theme   [MAX] [T5]
Goal:   One low drum lands at second 36, and after another at second 80 the full theme plays and cuts on the beat at 90.
Read:   docs/v2/FILM_INTRO.md, src/web/mixer.ts, src/film/films/intro.ts, src/audio/music.ts
Change: src/film/films/intro.ts, src/web/mixer.ts, src/film/timeline.ts
Do:     1. Add cues drum and theme; theme is the same tune with drum, bass and two voices. 2. Drum at 36 and 81; theme from 82; first full bar of the title lands at 86. 3. End the last note at 90; register hear-cue film:intro:theme in src/web/cues.ts rendering seconds 33 to 90.
Check:  HEAR: npm run hear -- film:intro:theme; a low drum 3 s into the file, another 48 s in, drum and two voices after it, silence at 57 s
Expect: drum, theme, clean end
If stuck: Choose tempo so bars land on 82, 86 and 90.
Criteria: I1.3

### S024.06  Add the sounds of the scenes   [MAX] [T5]
Goal:   Each shot plays the storyboard sound: fair, camera click, lake, wings, boots, far shots, slap, bolt, cloth, rotors and wind.
Read:   docs/v2/FILM_INTRO.md, src/web/mixer.ts, src/film/films/intro.ts
Change: src/film/films/intro.ts, src/web/mixer.ts, src/film/timeline.ts
Do:     1. Add synthesised cues: laughter, bell, click, oars, wings, boots, farShot, cry, slap, hiss, bolt, cloth, buckle, rotor. 2. Place them at their shot seconds; shots at 30 to 35 are flat and muffled by a low-pass. 3. Register hear-cue film:intro:fx in src/web/cues.ts rendering the effects alone, seconds 0 to 80.
Check:  HEAR: npm run hear -- film:intro:fx; bell near 6, click near 12, wings near 21, muffled shots 30 to 35, slap near 57, cloth tear near 66, rotors 70 to 80
Expect: seven sounds at seconds
If stuck: Under music, effects stay audible but never harsh.
Criteria: I1.3

### S024.07  Shot 1: dawn over the green valley   [MAX] [T5]
Goal:   Seconds 0 to 5 glide over a misty dawn valley with three layers at different speeds and birds crossing.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: src/film/films/intro.ts, src/film/draw.ts, design2/film_prompts.json, art/film/intro/
Do:     1. Generate three webp layers under 100 kB each: snow peaks, pine slopes, near pines with mist. Files: s01a s01b s01c. 2. Glide forward and down with depths 0.1, 0.5 and 1.0; add a bird particle layer. 3. Store the prompts; no text, flag or real landmark in pictures.
Check:  WATCH: npm run watch -- film:intro 0 5 --size 1280x720; peaks, pine slope and near pines move at three speeds, at least three birds cross, caption "Phoolghati. Mele ka din." from 0 to 5, Skip top-right in every frame
Expect: all seen
If stuck: Raise depth difference if parallax is not visible.

### S024.08  Shot 2: the meadow fair   [MAX] [T5]
Goal:   Seconds 5 to 10 pan right along stalls and ponies with flapping bunting while a boy runs through with the red kite.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: src/film/films/intro.ts, src/film/draw.ts, design2/film_prompts.json, art/film/intro/
Do:     1. Generate one wide meadow picture with stalls and ponies, under 140 kB, no lettering. Files: s02. 2. Add code silhouettes: bunting wave, three running children, one boy holding the kite string. 3. Pan right over five seconds with the boy crossing from left to right.
Check:  WATCH: npm run watch -- film:intro 5 10 --size 1280x720; view pans right past stalls, bunting waves, three children move, one red kite crosses left to right, no weapon, no caption, Skip top-right in every frame
Expect: all seen
If stuck: Children are only playing, never near any weapon.

### S024.09  Shot 3: Kishan waves and becomes a photo   [MAX] [T5]
Goal:   Seconds 10 to 15 push in on a waving pony-man, flash white, and turn into a creased photograph with a soldier beside him.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: src/film/films/intro.ts, src/film/draw.ts, design2/film_prompts.json, art/film/intro/
Do:     1. Generate the waving pony-man in a wool cap and the same scene with a soldier beside him, each under 100 kB. Files: s03a s03b. 2. Push in 1.0 to 1.15, flash at mark 'flash' 12.5, then draw a paper border, creases and slight tilt. 3. Keep a small wave motion before the flash and slow drift after.
Check:  WATCH: npm run watch -- film:intro 10 15 --size 1280x720; man in wool cap moves one raised arm, push in, white flash near 12.5, then paper border with two people, caption "Kishan. Mera bhai.", Skip top-right in every frame
Expect: all seen
If stuck: Keep faces painterly and identical between the two pictures.

### S024.10  Shot 4: the lake and the reflection   [MAX] [T5]
Goal:   Seconds 15 to 20 tilt from sky to lake water with boats, reeds, moving ripples and the kite reflection drifting across.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: src/film/films/intro.ts, src/film/draw.ts, design2/film_prompts.json, art/film/intro/
Do:     1. Generate lake with boats and reeds under 140 kB. Files: s04. 2. Tilt down; add ripple particles on the water half only. 3. Draw the kite reflection mirrored, broken into moving strips, drifting left to right.
Check:  WATCH: npm run watch -- film:intro 15 20 --size 1280x720; view moves from sky down to water, boats and reeds shown, ripple rings, red diamond reflection moves left to right, no caption, Skip top-right in every frame
Expect: all seen
If stuck: Offset strips by a sine of time for the wobble.

### S024.11  Shots 5 and 6: tree line and boots   [MAX] [T5]
Goal:   Seconds 20 to 30 show birds bursting and faceless armed shapes stepping from trees, then boots in grass, a slack string and a swinging bell.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: src/film/films/intro.ts, src/film/draw.ts, design2/film_prompts.json, art/film/intro/
Do:     1. Generate a dark tree line and a low grass close-up, each under 100 kB. Files: s05 s06. 2. Shot 5: slow push, birds scatter upward, five plain silhouettes with rifles step out one by one; no faces or markings. 3. Shot 6: ankle-height move backward, boots walk, grass bends, kite string goes slack with the fallen kite, bell swings.
Check:  WATCH: npm run watch -- film:intro 20 30 --size 1280x720; by 25 birds rise and five figures with rifles step out, faceless; after 25 boots walk, string drops slack, bell swings, no caption, Skip top-right in every frame
Expect: all seen
If stuck: No person is near the shapes or under the boots.
Criteria: I1.4

### S024.12  Shot 7: shadows on the tent wall   [MAX] [T5]
Goal:   Seconds 30 to 35 show only shadows on a white tent wall, running with raised arms, frozen by flashes, with no body, wound or face.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: src/film/films/intro.ts, src/film/draw.ts, design2/film_prompts.json, art/film/intro/
Do:     1. Generate an empty white tent wall from inside, under 80 kB. Files: s07. 2. Code adult shadow figures running across with arms raised; they leave the frame still standing. 3. Three soft flashes behind the cloth at marks flash 31.0, 32.5, 34.0, each freezing the shadows 0.15 s; camera locked. 4. Draw no weapon pointing at a person, no child shadow, no falling figure.
Check:  WATCH: npm run watch -- film:intro 30 35 --size 1280x720; only dark adult shapes on white cloth, arms raised, move across; three flash mark frames are brighter; nobody falls; no face, weapon, red or child, Skip top-right in every frame
Expect: shadows and flashes only
If stuck: Flashes stay soft; reduced motion shows no flash.
Criteria: I1.4

### S024.13  Shot 8: the red kite and the red lake   [MAX] [T5]
Goal:   Seconds 35 to 40 follow the red kite falling into a sunset lake, red from shore to shore, spreading one ring.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: src/film/films/intro.ts, src/film/draw.ts, design2/film_prompts.json, art/film/intro/
Do:     1. Generate a sunset lake with deep red light on water and sky, under 120 kB. Files: s08. 2. Kite falls with a slow swing; camera follows it down; it touches at mark 'touch' 38. 3. Draw one widening ring from the touch point; caption stays for the whole shot. 4. This is Aaina Jheel; use that name in the prompt row if named.
Check:  WATCH: npm run watch -- film:intro 35 40 --size 1280x720; red kite falls top to water, touches near 38, one ring widens, sun and sky are red above, caption "Us shaam Aaina Jheel laal thi.", Skip top-right in every frame
Expect: all seen
If stuck: Keep sky in frame so red never reads as blood.
Criteria: I1.4

### S024.14  Shot 9: shoes and diyas   [MAX] [T5]
Goal:   Seconds 40 to 45 track along rows of shoes and a fallen bell while hands light diyas left to right and lay the wet kite.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: src/film/films/intro.ts, src/film/draw.ts, design2/film_prompts.json, art/film/intro/
Do:     1. Generate dusk grass with rows of shoes and a bell on its side, under 140 kB, no people lying. Files: s09. 2. Code diyas that light one after another with flickering flames and a warm glow. 3. A hand silhouette lights them and another lays the wet kite beside the last diya at mark 'kite' 44.
Check:  WATCH: npm run watch -- film:intro 40 45 --size 1280x720; view slides along rows of shoes, at least five flames appear left to right, a hand places the kite, no person lying, caption "Jo mele...", Skip top-right in every frame
Expect: all seen
If stuck: src/render/diya.ts already draws a diya.
Criteria: I1.4

### S024.15  Shots 10 and 11: the climb and scope   [MAX] [T5]
Goal:   Seconds 45 to 55 tilt up footprints to climbing shapes under the moon, then the post lamp dies and a scope finds our truck.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: src/film/films/intro.ts, src/film/draw.ts, design2/film_prompts.json, art/film/intro/
Do:     1. Generate a moonlit snow ridge and the dark post above a valley road, each under 90 kB. Files: s10 s11. 2. Shot 10: tilt up, blowing snow, small shapes climbing in steps. 3. Shot 11: lamp goes out at second 51, hard cut to a round scope mask, crosshair settles on truck headlights.
Check:  WATCH: npm run watch -- film:intro 45 55 --size 1280x720; view tilts up, at least three small figures climb, snow moves; lamp dark near 51; round scope with crosshair on two headlights; captions of shots 10, 11, Skip top-right in every frame
Expect: all seen
If stuck: The scope mask is code, not a picture.

### S024.16  Shots 12 and 13: order and photograph   [MAX] [T5]
Goal:   Seconds 55 to 65 show a hand slapping an invented map under a swinging lantern, then Arjun taking out the photo while the wave returns.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: src/film/films/intro.ts, src/film/draw.ts, design2/film_prompts.json, art/film/intro/
Do:     1. Generate a map table with invented contour lines and red arrows, and a soldier on a cot, each under 90 kB. Files: s12 s13. 2. Shot 12: push in, lantern light swings, a weathered hand comes down on the peak at mark 'hand' 57.5. 3. Shot 13: close on his eyes and the photo; the waving man glows bright for one second from mark 'glow' 62.5.
Check:  WATCH: npm run watch -- film:intro 55 65 --size 1280x720; lantern swings, hand lands on the peak near 57.5, caption Guru line; after 60 man holds photo, bright waving figure appears once, Skip top-right in every frame
Expect: all seen
If stuck: No country outline or real place name on the map.

### S024.17  Shot 14: the kite strip on his wrist   [MAX] [T5]
Goal:   Seconds 65 to 70 show hands tearing a red strip from the kite, knotting it on the wrist, and the rifle rising through frame.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: src/film/films/intro.ts, src/film/draw.ts, design2/film_prompts.json, art/film/intro/
Do:     1. Generate close-up hands and sleeve background under 90 kB. Files: s14. 2. Animate tear, wrap and knot pull in the kite red, knot closing at mark 'knot' 67. 3. A rifle silhouette rises from below in the last second; captions switch from Meera to Arjun.
Check:  WATCH: npm run watch -- film:intro 65 70 --size 1280x720; red strip separates from kite, knot closes on a wrist, rifle moves up, Meera caption first, Arjun caption from about 67.5, Skip top-right in every frame
Expect: all seen
If stuck: Large simple shapes read better than detailed fingers.

### S024.18  Shots 15 and 16: helicopter to the peak   [MAX] [T5]
Goal:   Seconds 70 to 80 lift off in blowing snow above diya lights, then fly to the storm-wrapped peak as clouds part and a rope drops.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: src/film/films/intro.ts, src/film/draw.ts, design2/film_prompts.json, art/film/intro/
Do:     1. Generate the valley from above with tiny lights and the storm peak, each under 100 kB. Files: s15 s16. 2. Shot 15: helicopter silhouette with blurred rotor, he climbs in, snow streams past, lights fall away. 3. Shot 16: fly toward peak, two cloud layers part, rope drops from the door frame.
Check:  WATCH: npm run watch -- film:intro 70 80 --size 1280x720; rotor turns, a figure boards, lights move downward; after 75 peak grows, clouds part sideways, rope drops, caption "Sher Choti. 5,300 metre.", Skip top-right in every frame
Expect: all seen
If stuck: Draw clouds as soft code puffs if pictures seam.

### S024.19  Shots 17 and 18: landing and title   [MAX] [T5]
Goal:   Seconds 80 to 90 rise from the red wrist strip to Arjun and the mountain, then snow-like letters settle into the title.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: src/film/films/intro.ts, src/film/draw.ts, design2/film_prompts.json, art/film/intro/
Do:     1. Generate Arjun kneeling in snow under the peak, under 120 kB; reuse the peak for the title. Files: s17. 2. Rise from wrist to face to summit, strip snapping in wind, snow particles. 3. Letters of SHERDIL: AKELA SHER fall and settle by mark 'title' 88, then hold with snow still drifting.
Check:  WATCH: npm run watch -- film:intro 80 90 --size 1280x720; view rises from red wrist strip to face to summit, strip moves, letters "SHERDIL: AKELA SHER" settle by 88 and stay, Skip top-right in every frame
Expect: all seen
If stuck: Title must fit square view without breaking words badly.

### S024.20  Keep the film within size and length   [STD] [T2]
Goal:   Film-check passes for intro: 90.0 s within 0.5, 18 moving shots, pictures under 2.2 MB, p95 draw time under 33 ms.
Read:   tools/film-check.ts, src/film/films/intro.ts, design2/film_prompts.json, src/film/draw.ts
Change: design2/film_prompts.json, art/film/intro/, src/film/films/intro.ts, tools/film-check.ts
Do:     1. Add to film-check: draw every film frame at 1280x720 on @napi-rs/canvas, print p95 ms (3D layers excluded), fail at 33. 2. Run film-check on intro. 3. Re-encode any picture over 180 kB; past 2.2 MB, lower the largest. 4. Fill any missing prompt row and fix slow frames by caching gradients.
Check:  node tools/film-check.ts intro
Expect: 18 shots, 90 s, p95<33, OK
If stuck: Scale large layers to 1280 wide before lowering quality.
Criteria: I1.1

### S024.21  Guard the izzat rules by test   [STD] [T1]
Goal:   A test fails if any intro caption or prompt names a real place or group, or shot 7 gains any layer besides wall, shadows and flashes.
Read:   docs/v2/IZZAT2.md, src/film/films/intro.ts, design2/film_prompts.json, docs/DENY_WORDS.txt
Change: test/app2/intro.test.ts, src/film/films/intro.ts, design2/film_prompts.json
Do:     1. Write the test "intro: izzat holds for words, prompts and shot seven". 2. Check captions and prompts against the deny list file. 3. Shot 7 may hold only the tent picture, adult shadows and flashes. 4. Every prompt for people says: no faces of victims, no wounds, no religious or national marks.
Check:  npm run test:one -- "intro: izzat holds"
Expect: 1 pass, 0 fail
If stuck: A needed negative phrase must not contain a denied name.
Criteria: I1.4

### S024.22  Play it before the first mission only   [MAX] [T5]
Goal:   Tapping Mission on a new save opens the intro film; with story.intro already seen it opens the mission directly.
Read:   src/app/story.ts, src/web/main.ts, src/web/film.ts, tools/see.ts
Change: src/web/main.ts, src/web/film.ts, tools/see.ts
Do:     1. Where main.ts would open the intro story cards, and before Chowki 7 starts from Mission, play film intro instead. 2. Mark story.intro on finish and on skip, then start the mission; leave story.ts and later card sets unchanged. 3. Add see-scene v2-first-mission: tap Mission on a new save, capture; preset story.intro, tap again, capture; join side by side. 4. Run npm run build before the capture.
Check:  SEE: npm run see -- v2-first-mission --size 1280x720; left half shows a film frame with Skip top-right, right half shows the mission field with HUD and no Skip
Expect: both halves correct
If stuck: The film clock must start on the tap, not on page load.

### S024.23  Watch all ninety seconds against the storyboard   [MAX] [T5]
Goal:   Each of the 18 shots matches its storyboard row with motion, and the attack shot shows only shadows.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts, src/film/draw.ts, docs/v2/IZZAT2.md
Change: src/film/films/intro.ts, src/film/draw.ts, art/film/intro/
Do:     1. Add marks named look to every shot, 1 s and 3 s after its start, so the sheet shows each shot twice. 2. Watch the whole film and write one verdict line per shot: matches or what differs. 3. Fix every differing shot, record again, and run film-check to keep the draw time.
Check:  WATCH: npm run watch -- film:intro 0 90 --size 1280x720; in the look frames eighteen shots run in order, each pair differs, ten captions show, Skip in every frame, shot 7 shadows only
Expect: 36 look frames, 18 verdicts
If stuck: If the contact sheet misses shots, capture in three 30 s parts.
Criteria: I1.1, I1.4

### S024.24  Owner watches the opening film   [YOU] [T5]
Goal:   The owner has watched the film with sound and given one line for each shot he would change, and those lines are applied.
Read:   docs/v2/FILM_INTRO.md, src/film/films/intro.ts
Change: src/film/films/intro.ts, src/film/draw.ts
Do:     1. Run npm run build, then say: "out/sherdil-2.html nayi save se kholo, Mission dabao, film poori awaaz ke saath dekho. Skip mat dabana." 2. Say: "Jis shot ko badalna chahte ho, uska number aur ek line likho. Jaise: 7, bahut tez. Sab theek ho to likho: theek." 3. Say: "Ek line me batao, film dekh kar kya mehsoos hua?" 4. Apply his lines that keep the izzat rules; refuse others in one plain Hinglish sentence.
Check:  YOU: the owner has pasted his shot lines or "theek" and the feeling line
Expect: his lines received
If stuck: If he wants the attack shown directly, say it stays as shadows.

### S024.25  Phase gate: Pehli film: 90 second   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S024/spec.md, specs/S024/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S024/tasks.md, docs/v2/SCORE.md, specs/S024/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
