# S089 Paanch hisson ki filmein aur do ant: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S089.01 [STD] [T1] Set up act and ending film tables
- [ ] S089.02 [MAX] [T5] Film Act 1, shots 1 and 2
- [ ] S089.03 [MAX] [T5] Film Act 1, shots 3 and 4
- [ ] S089.04 [MAX] [T5] Film Act 2, shots 1 and 2
- [ ] S089.05 [MAX] [T5] Film Act 2, shots 3 and 4
- [ ] S089.06 [MAX] [T5] Film Act 3, shots 1 and 2
- [ ] S089.07 [MAX] [T5] Film Act 3, shots 3 and 4
- [ ] S089.08 [MAX] [T5] Film Act 4, shots 1 and 2
- [ ] S089.09 [MAX] [T5] Film Act 4, shots 3 and 4
- [ ] S089.10 [MAX] [T5] Film Act 5, shots 1 and 2
- [ ] S089.11 [MAX] [T5] Film Act 5, shots 3 and 4
- [ ] S089.12 [MAX] [T5] Film ending nyay, first half
- [ ] S089.13 [MAX] [T5] Film ending nyay, second half
- [ ] S089.14 [MAX] [T5] Film ending ant, first half
- [ ] S089.15 [MAX] [T5] Film ending ant, second half
- [ ] S089.16 [STD] [T5] Play each act film before its first mission
- [ ] S089.17 [STD] [T1] Choose the ending and its captions
- [ ] S089.18 [MAX] [T5] Show the last choice when Sargana is beaten
- [ ] S089.19 [STD] [T5] Play the chosen ending after operation 20
- [ ] S089.20 [MAX] [T1] Cap and skip every in-mission scene
- [ ] S089.21 [STD] [T1] List every film for the Filmein page
- [ ] S089.22 [MAX] [T5] Open Filmein from Settings
- [ ] S089.23 [MAX] [T5] Sound ending nyay
- [ ] S089.24 [YOU] [T5] Owner watches both endings
- [ ] S089.25 [STD] [T2] Phase gate: Paanch hisson ki filmein aur do ant

### S089.01  Set up act and ending film tables   [STD] [T1]
Goal:   Acts 1 to 5 and endings nyay and ant exist as film data at the storyboard lengths, are in the film registry, and show locked on a new save.
Read:   docs/v2/FILMS.md, src/film/timeline.ts, src/film/player.ts
Change: src/film/films/acts.ts, src/film/films/endings.ts, src/film/player.ts, test/app2/films.test.ts
Do:     1. Write the test "films: acts last 22 24 24 26 28 s with four shots, endings 45 s with five". Assert also seven registry ids, each locked with an empty seen list. 2. Create acts.ts: act1..act5 with four equal shots (5.5, 6, 6, 6.5, 7 s), one moving placeholder shape layer each, caption keys film.actN.M. 3. Create endings.ts: nyay and ant, five shots of 9 s with placeholder layers, caption keys film.nyay.M and film.ant.M. 4. Register ids act1..act5, nyay, ant in the registry of src/film/player.ts with seen marks story.<id>; add their title and placeholder caption strings.
Check:  npm run test:one -- "films: acts last 22 24 24 26 28 s"
Expect: 1 pass, 0 fail
If stuck: Keep one shot type: the one in src/film/timeline.ts. Do not invent a second film format.

### S089.02  Film Act 1, shots 1 and 2   [MAX] [T5]
Goal:   Shots 1 and 2 of film act1 show their own picture and caption from second 0 to 11, both moving, with Skip on screen.
Read:   docs/v2/FILMS.md, src/film/timeline.ts, src/film/films/acts.ts, src/film/draw.ts
Change: src/film/films/acts.ts, src/film/draw.ts
Do:     1. Shot 1 (0 to 5.5 s): a helicopter shrinks into the sky while snow settles. Caption film.act1.1: Helicopter chala gaya. 2. Shot 2 (5.5 to 11 s): Chowki 7 from above, one lamp lit, snow drifting. Caption film.act1.2: Chowki 7. Ek hi batti. 3. Draw with shapes, particles or 3D layers by code; no new picture files. Give each shot one sound cue and three-language caption strings. 4. Izzat: armed or tied people are dark shapes; no faces of victims, no wounds, no real names. Then run the WATCH.
Check:  WATCH: npm run watch -- film:act1 0 11; Skip top right in every frame; a helicopter shrinks into the sky while snow settles, then Chowki 7 from above; each changes between frames; both captions match
Expect: all named things seen
If stuck: If a caption wraps past two lines, shorten only the Hindi or English.
Criteria: I2.1

### S089.03  Film Act 1, shots 3 and 4   [MAX] [T5]
Goal:   Shots 3 and 4 of film act1 show their own picture and caption from second 11 to 22, both moving, with Skip on screen.
Read:   docs/v2/FILMS.md, src/film/timeline.ts, src/film/films/acts.ts, src/film/draw.ts
Change: src/film/films/acts.ts, src/film/draw.ts
Do:     1. Shot 3 (11 to 16.5 s): a radio set in the lamp light, its needle swinging. Caption film.act1.3: Guru: "Aaj raat chowki tumhari." 2. Shot 4 (16.5 to 22 s): hands tie the red strip on a wrist and lift the rifle. Caption film.act1.4: Laal patti. Rifle taiyaar. 3. Draw with shapes, particles or 3D layers by code; no new picture files. Give each shot one sound cue and three-language caption strings. 4. Izzat: armed or tied people are dark shapes; no faces of victims, no wounds, no real names. Then run the WATCH.
Check:  WATCH: npm run watch -- film:act1 11 22; Skip top right in every frame; a radio set in the lamp light, then hands tie the red strip on a wrist and lift the rifle; each changes between frames; both captions match
Expect: all named things seen
If stuck: If a caption wraps past two lines, shorten only the Hindi or English.
Criteria: I2.1

### S089.04  Film Act 2, shots 1 and 2   [MAX] [T5]
Goal:   Shots 1 and 2 of film act2 show their own picture and caption from second 0 to 12, both moving, with Skip on screen.
Read:   docs/v2/FILMS.md, src/film/timeline.ts, src/film/films/acts.ts, src/film/draw.ts
Change: src/film/films/acts.ts, src/film/draw.ts
Do:     1. Shot 1 (0 to 6 s): a logbook opens and pages of patrol times turn. Caption film.act2.1: Baaz ki kitaab: hamari gasht ka waqt. 2. Shot 2 (6 to 12 s): a gloved hand pins the forest camp on a paper map. Caption film.act2.2: Meera: "Jungle camp yahan hai." 3. Draw with shapes, particles or 3D layers by code; no new picture files. Give each shot one sound cue and three-language caption strings. 4. Izzat: armed or tied people are dark shapes; no faces of victims, no wounds, no real names. Then run the WATCH.
Check:  WATCH: npm run watch -- film:act2 0 12; Skip top right in every frame; a logbook opens and pages of patrol times turn, then a gloved hand pins the forest camp on a paper map; each changes between frames; both captions match
Expect: all named things seen
If stuck: If a caption wraps past two lines, shorten only the Hindi or English.
Criteria: I2.1

### S089.05  Film Act 2, shots 3 and 4   [MAX] [T5]
Goal:   Shots 3 and 4 of film act2 show their own picture and caption from second 12 to 24, both moving, with Skip on screen.
Read:   docs/v2/FILMS.md, src/film/timeline.ts, src/film/films/acts.ts, src/film/draw.ts
Change: src/film/films/acts.ts, src/film/draw.ts
Do:     1. Shot 3 (12 to 18 s): rain starts over three layers of pines. Caption film.act2.3: Devdaron par baarish. 2. Shot 4 (18 to 24 s): a truck with five tied dark shapes rolls past one lamp. Caption film.act2.4: Paanch bandhe hue log. Ek truck. 3. Draw with shapes, particles or 3D layers by code; no new picture files. Give each shot one sound cue and three-language caption strings. 4. Izzat: armed or tied people are dark shapes; no faces of victims, no wounds, no real names. Then run the WATCH.
Check:  WATCH: npm run watch -- film:act2 12 24; Skip top right in every frame; rain starts over three layers of pines, then a truck with five tied dark shapes rolls past one lamp; each changes between frames; both captions match
Expect: all named things seen
If stuck: If a caption wraps past two lines, shorten only the Hindi or English.
Criteria: I2.1

### S089.06  Film Act 3, shots 1 and 2   [MAX] [T5]
Goal:   Shots 1 and 2 of film act3 show their own picture and caption from second 0 to 12, both moving, with Skip on screen.
Read:   docs/v2/FILMS.md, src/film/timeline.ts, src/film/films/acts.ts, src/film/draw.ts
Change: src/film/films/acts.ts, src/film/draw.ts
Do:     1. Shot 1 (0 to 6 s): a pay book page, one scribbled name repeated ten times. Caption film.act3.1: Hisaab ki kitaab: ek naam, das baar. 2. Shot 2 (6 to 12 s): the camera tilts up an ice rock wall past the top of view. Caption film.act3.2: Barf ki deewar. 3. Draw with shapes, particles or 3D layers by code; no new picture files. Give each shot one sound cue and three-language caption strings. 4. Izzat: armed or tied people are dark shapes; no faces of victims, no wounds, no real names. Then run the WATCH.
Check:  WATCH: npm run watch -- film:act3 0 12; Skip top right in every frame; a pay book page, then the camera tilts up an ice rock wall past the top of view; each changes between frames; both captions match
Expect: all named things seen
If stuck: If a caption wraps past two lines, shorten only the Hindi or English.
Criteria: I2.1

### S089.07  Film Act 3, shots 3 and 4   [MAX] [T5]
Goal:   Shots 3 and 4 of film act3 show their own picture and caption from second 12 to 24, both moving, with Skip on screen.
Read:   docs/v2/FILMS.md, src/film/timeline.ts, src/film/films/acts.ts, src/film/draw.ts
Change: src/film/films/acts.ts, src/film/draw.ts
Do:     1. Shot 3 (12 to 18 s): hands pack snack packets and a folded letter into a bag. Caption film.act3.3: Bhola: "Snacks aur chitthi, dono rakh li." 2. Shot 4 (18 to 24 s): two small figures and a rope at the foot of the wall. Caption film.act3.4: Tashi: "Upar dekhna mat. Bas agla haath." 3. Draw with shapes, particles or 3D layers by code; no new picture files. Give each shot one sound cue and three-language caption strings. 4. Izzat: armed or tied people are dark shapes; no faces of victims, no wounds, no real names. Then run the WATCH.
Check:  WATCH: npm run watch -- film:act3 12 24; Skip top right in every frame; hands pack snack packets and a folded letter into a bag, then two small figures and a rope at the foot of the wall; each changes between frames; both captions match
Expect: all named things seen
If stuck: If a caption wraps past two lines, shorten only the Hindi or English.
Criteria: I2.1

### S089.08  Film Act 4, shots 1 and 2   [MAX] [T5]
Goal:   Shots 1 and 2 of film act4 show their own picture and caption from second 0 to 13, both moving, with Skip on screen.
Read:   docs/v2/FILMS.md, src/film/timeline.ts, src/film/films/acts.ts, src/film/draw.ts
Change: src/film/films/acts.ts, src/film/draw.ts
Do:     1. Shot 1 (0 to 6.5 s): a radio lies on snow, its light blinking twice then dark. Caption film.act4.1: Bhola ka radio. Click. Click. 2. Shot 2 (6.5 to 13 s): a recorder reel turns under a lamp. Caption film.act4.2: Recording: "Raasta bik chuka tha." 3. Draw with shapes, particles or 3D layers by code; no new picture files. Give each shot one sound cue and three-language caption strings. 4. Izzat: armed or tied people are dark shapes; no faces of victims, no wounds, no real names. Then run the WATCH.
Check:  WATCH: npm run watch -- film:act4 0 13; Skip top right in every frame; a radio lies on snow, then a recorder reel turns under a lamp; each changes between frames; both captions match
Expect: all named things seen
If stuck: If a caption wraps past two lines, shorten only the Hindi or English.
Criteria: I2.1

### S089.09  Film Act 4, shots 3 and 4   [MAX] [T5]
Goal:   Shots 3 and 4 of film act4 show their own picture and caption from second 13 to 26, both moving, with Skip on screen.
Read:   docs/v2/FILMS.md, src/film/timeline.ts, src/film/films/acts.ts, src/film/draw.ts
Change: src/film/films/acts.ts, src/film/draw.ts
Do:     1. Shot 3 (13 to 19.5 s): a night ridge with small lights appearing on the far side. Caption film.act4.3: Paar ki roshniyan. 2. Shot 4 (19.5 to 26 s): Guru lit by one lamp, the flame moving. Caption film.act4.4: Guru: "Ab hum unke ghar chalte hain." 3. Draw with shapes, particles or 3D layers by code; no new picture files. Give each shot one sound cue and three-language caption strings. 4. Izzat: armed or tied people are dark shapes; no faces of victims, no wounds, no real names. Then run the WATCH.
Check:  WATCH: npm run watch -- film:act4 13 26; Skip top right in every frame; a night ridge with small lights appearing on the far side, then Guru lit by one lamp; each changes between frames; both captions match
Expect: all named things seen
If stuck: If a caption wraps past two lines, shorten only the Hindi or English.
Criteria: I2.1

### S089.10  Film Act 5, shots 1 and 2   [MAX] [T5]
Goal:   Shots 1 and 2 of film act5 show their own picture and caption from second 0 to 14, both moving, with Skip on screen.
Read:   docs/v2/FILMS.md, src/film/timeline.ts, src/film/films/acts.ts, src/film/draw.ts
Change: src/film/films/acts.ts, src/film/draw.ts
Do:     1. Shot 1 (0 to 7 s): a broken gorge bridge behind, pieces falling into mist. Caption film.act5.1: Pul peeche toot gaya. 2. Shot 2 (7 to 14 s): a hand passes a ledger to another hand, peak beyond. Caption film.act5.2: Mukhbir: "Yeh khata rakho." 3. Draw with shapes, particles or 3D layers by code; no new picture files. Give each shot one sound cue and three-language caption strings. 4. Izzat: armed or tied people are dark shapes; no faces of victims, no wounds, no real names. Then run the WATCH.
Check:  WATCH: npm run watch -- film:act5 0 14; Skip top right in every frame; a broken gorge bridge behind, then a hand passes a ledger to another hand; each changes between frames; both captions match
Expect: all named things seen
If stuck: If a caption wraps past two lines, shorten only the Hindi or English.
Criteria: I2.1

### S089.11  Film Act 5, shots 3 and 4   [MAX] [T5]
Goal:   Shots 3 and 4 of film act5 show their own picture and caption from second 14 to 28, both moving, with Skip on screen.
Read:   docs/v2/FILMS.md, src/film/timeline.ts, src/film/films/acts.ts, src/film/draw.ts
Change: src/film/films/acts.ts, src/film/draw.ts
Do:     1. Shot 3 (14 to 21 s): a captured radio dial glows and its needle moves. Caption film.act5.3: Sargana: "Aao. Main yahin hoon." 2. Shot 4 (21 to 28 s): a storm cloud climbs the peak, a small figure climbs faster. Caption film.act5.4: Toofan chadh raha hai. Tum tez. 3. Draw with shapes, particles or 3D layers by code; no new picture files. Give each shot one sound cue and three-language caption strings. 4. Izzat: armed or tied people are dark shapes; no faces of victims, no wounds, no real names. Then run the WATCH.
Check:  WATCH: npm run watch -- film:act5 14 28; Skip top right in every frame; a captured radio dial glows and its needle moves, then a storm cloud climbs the peak; each changes between frames; both captions match
Expect: all named things seen
If stuck: If a caption wraps past two lines, shorten only the Hindi or English.
Criteria: I2.1

### S089.12  Film ending nyay, first half   [MAX] [T5]
Goal:   Shots 1 and 2 of ending nyay show from second 0 to 18: a tied man led past posts, then still figures lining a misty road.
Read:   docs/v2/FILMS.md, docs/v2/IZZAT2.md, src/film/films/endings.ts, src/film/draw.ts
Change: src/film/films/endings.ts, src/film/draw.ts, src/core/data/strings.ts
Do:     1. Shot 1: Sargana walks down tied, seen from behind, posts sliding past in parallax; our soldiers standing. 2. Shot 2: Phoolghati road, people standing still in silence as silhouettes, mist drifting, slow pan. 3. Add strings film.nyay.1 and film.nyay.2 in three languages. 4. Draw by code with shapes and particles, one sound cue a shot, then run the WATCH.
Check:  WATCH: npm run watch -- film:nyay 0 18; Skip top right; seconds 0-9 one tied man from behind and three posts passing; seconds 9-18 at least six still figures, mist moving; two captions
Expect: all counts seen
If stuck: Nobody strikes or jeers at the prisoner; dignity is the point of this ending.
Criteria: I2.2

### S089.13  Film ending nyay, second half   [MAX] [T5]
Goal:   Shots 3 to 5 of ending nyay show from 18 to 45 s: a closing door, a red kite handed over, a kite rising below the top of the Tiranga.
Read:   docs/v2/FILMS.md, docs/v2/IZZAT2.md, src/film/films/endings.ts, src/film/draw.ts
Change: src/film/films/endings.ts, src/film/draw.ts, src/core/data/strings.ts
Do:     1. Shot 3: a courtroom door swings shut, then one low thud. 2. Shot 4: a child's hands give a red kite to the soldier's hands; same kite red as the intro. 3. Shot 5: the kite rises; the Tiranga is whole, clean, highest in frame and never touches ground. 4. Add strings film.nyay.3 to film.nyay.5 in three languages; then run the WATCH.
Check:  WATCH: npm run watch -- film:nyay 18 45; door shut by second 27; two pairs of hands pass a red kite by 36; then kite climbs, whole Tiranga stays above it; three captions
Expect: all three shots match
If stuck: If the kite rises above the flag, lower the kite path, not the flag.
Criteria: I2.2

### S089.14  Film ending ant, first half   [MAX] [T5]
Goal:   Shots 1 and 2 of ending ant show from 0 to 18 s: a mask lifted from a shadowed face, then a radio on snow and the standing soldier.
Read:   docs/v2/FILMS.md, docs/v2/IZZAT2.md, src/film/films/endings.ts, src/film/draw.ts
Change: src/film/films/endings.ts, src/film/draw.ts, src/core/data/strings.ts
Do:     1. Shot 1: a gloved hand lifts the mask; the face is turned into shadow, no wound, no blood. 2. Shot 2: radio on snow, snow blowing, slow tilt to the soldier standing. 3. Add film.ant.1 and film.ant.2; shot 2 reads Guru: "Naam mit gaya. Kaam yaad rahega, tumhara." 4. Draw by code with shapes and particles, one sound cue a shot, then run the WATCH.
Check:  WATCH: npm run watch -- film:ant 0 18; Skip top right; a gloved hand lifts a mask, face dark, no red marks; then radio, falling snow, standing soldier; caption names Guru
Expect: all named things seen
If stuck: Show the mask and hand, not a body.
Criteria: I2.2

### S089.15  Film ending ant, second half   [MAX] [T5]
Goal:   Shots 3 to 5 of ending ant show from 18 to 45 s: the soldier sits, the red strip is tied under the Tiranga, one kite rises.
Read:   docs/v2/FILMS.md, docs/v2/IZZAT2.md, src/film/films/endings.ts, src/film/draw.ts
Change: src/film/films/endings.ts, src/film/draw.ts, src/core/data/strings.ts
Do:     1. Shot 3: the soldier lowers himself to sit; rifle across knees; snow settles. 2. Shot 4: hands tie the red strip low on the pole; the Tiranga whole and above. 3. Shot 5: camera rises from the pole over the valley; one red kite climbs to meet it. 4. Add film.ant.3 to film.ant.5 in three languages; then run the WATCH.
Check:  WATCH: npm run watch -- film:ant 18 45; soldier lowers to sitting by 27; strip tied on pole below a whole Tiranga; one red kite climbs from below; three captions
Expect: all three shots match
If stuck: The strip is tied to the pole below the flag, never onto the flag cloth.
Criteria: I2.2

### S089.16  Play each act film before its first mission   [STD] [T5]
Goal:   Starting operation 1, 5, 9, 13 or 17 while its act film is unseen plays that film first, and finishing or skipping marks it seen.
Read:   src/film/films/acts.ts, src/film/player.ts, src/web/main.ts, test/app2/films.test.ts
Change: src/film/films/acts.ts, src/web/main.ts, src/web/film.ts, test/app2/films.test.ts
Do:     1. Write the test "films: operations 1 5 9 13 17 play their act film once". 2. Add actFilmFor(operation, seen) in acts.ts: act id for those five when story.actN is not in seen, else null. 3. Add afterFilm(id, seen): returns seen with story.<id>, used on finish and on skip. 4. In main.ts play actFilmFor before the mission starts, then run the npm test named in step 1. 5. Register the watch scenario act1-start: new save with intro seen, operation 1 started in src/web/scenes.ts; it starts through play2's own start and end-of-run code, never a fixed record.
Check:  WATCH: npm run watch -- act1-start 30; film act1 plays first with Skip top right; after it the operation 1 HUD appears; seconds 0-22 show no HUD
Expect: all criteria visible
If stuck: On a new save the 90 second opening plays first, then Act 1.
Criteria: I2.1

### S089.17  Choose the ending and its captions   [STD] [T1]
Goal:   The ending is nyay only for capture with izzat 50 or more, capture is closed under 50, and a low-izzat ant swaps captions 2 and 4.
Read:   src/film/films/endings.ts, src/core2/izzat.ts, docs/v2/FILMS.md, test/app2/films.test.ts
Change: src/film/films/endings.ts, test/app2/films.test.ts, src/core/data/strings.ts
Do:     1. Write the test "films: ending follows the last choice, izzat under 50 closes capture" with izzat 0, 49, 50, 100. 2. Add choicesAt(izzat) and endingFor(choice, izzat): capture with 50 or more gives nyay, all else ant. 3. Add endingShots(id, izzat): under 50 ant shots 2 and 4 use keys film.ant.2low and film.ant.4low; assert both ways. 4. film.ant.2low: Guru: "Kuch daag reh gaye, puttar." film.ant.4low: "Patti bandhi. Haath abhi bhaari hain." Add Hindi and English.
Check:  npm run test:one -- "films: ending follows the last choice"
Expect: 1 pass, 0 fail
If stuck: Only the two captions change: same pictures and lengths.
Criteria: I2.2

### S089.18  Show the last choice when Sargana is beaten   [MAX] [T5]
Goal:   A Sargana surrender asks capture or kill, capture greyed under izzat 50; killing him first records kill, and the pick is kept.
Read:   src/core2/boss.ts, src/core2/izzat.ts, src/film/films/endings.ts, src/app2/layout.ts
Change: src/app2/choice.ts, test/app2/films.test.ts, src/web/play2.ts, src/core/data/strings.ts
Do:     1. Write the test "films: the choice screen greys capture under izzat 50". Assert also: captured event asks, kill event records kill unasked, the pick is stored. 2. Create src/app2/choice.ts: pure choiceFor(bossEvent, izzat) and a two-button layout for landscape and square, using choicesAt. 3. In play2, on the bossDown event of sargana with how captured, pause the world, draw it and keep the pick on the run. 4. Add the two button strings and "Izzat kam hai" in three languages. Run the npm test from step 1. 5. Register the watch scenario op20-choice: last fight, izzat 40, Sargana made to surrender in src/web/scenes.ts; it starts through play2's own start and end-of-run code, never a fixed record.
Check:  WATCH: npm run watch -- op20-choice 20; two buttons appear after the surrender, capture greyed with "Izzat kam hai"; no figure moves while they show
Expect: all criteria visible
If stuck: If operation 20 already asks for this choice, restyle that one; never ask twice.
Criteria: I2.2

### S089.19  Play the chosen ending after operation 20   [STD] [T5]
Goal:   Winning operation 20 queues the ending that matches the stored pick and izzat, then the result, and marks that ending seen.
Read:   src/film/films/endings.ts, src/film/player.ts, src/app2/result2.ts, src/web/play2.ts
Change: src/web/play2.ts, test/app2/films.test.ts, src/film/films/endings.ts
Do:     1. Write the test "films: winning operation 20 queues the ending then the result". Assert both endings, the story.<id> mark, and operation 19 queueing none. 2. Add pure afterWin(operation, choice, izzat) in endings.ts returning the film id then result, or result only. 3. In play2 play the queued film, then add story.nyay or story.ant to save.seen on finish or skip. 4. Pass endingShots for current izzat; run the step 1 npm test. 5. Register the watch scenario op20-end: bot kills Sargana to win operation 20 in src/web/scenes.ts; it starts through play2's own start and end-of-run code, never a fixed record.
Check:  WATCH: npm run watch -- op20-end 60; after the last shot the film ant plays with Skip top right; the result screen appears only after the film
Expect: all criteria visible
If stuck: Skip must still mark the ending as seen.
Criteria: I2.2

### S089.20  Cap and skip every in-mission scene   [MAX] [T1]
Goal:   An in-mission scene lasts at most 8 s, can be skipped from its first frame, and only a boss intro stops the world.
Read:   src/film/player.ts, src/film/timeline.ts, src/web/play2.ts, src/render/field2/fx2.ts
Change: src/film/player.ts, src/film/timeline.ts, src/web/play2.ts, test/app2/films.test.ts
Do:     1. Write the test "films: in-mission scenes cap at 8 s and only boss intros pause the world". 2. In the in-mission mode of the player clamp any scene to 8 s; a skip at second 0 ends it within 0.7 s. 3. Give a scene a flag pauses, true only for boss intro shots; play2 keeps stepping and reading the stick otherwise. 4. Point the per-operation moment scenes of phases 65 to 84 through this same entry; fx2.ts shows how they call it.
Check:  npm run test:one -- "films: in-mission scenes cap at 8 s"
Expect: 1 pass, 0 fail
If stuck: Operation scenes already exist; change the shared path, not twenty scenarios.
Criteria: I2.4

### S089.21  List every film for the Filmein page   [STD] [T1]
Goal:   All eight films open by id from the Filmein list in a --dev build; a release build, the default, has no rows; Journal locks stay.
Read:   src/film/player.ts, src/film/films/acts.ts, src/film/films/endings.ts, src/app2/layout.ts
Change: src/app2/filmlist.ts, test/app2/films.test.ts, tools/build.ts
Do:     1. Write the test "films: the film list opens all eight in a dev build and none in release", on a new save; assert the journal Films locks stay. 2. Create filmlist.ts: filmRows(dev) gives intro, act1..act5, nyay, ant from the registry when dev, else none; filmFor(row) returns the id. 3. nyay and ant return confirm first ("Ant dikhega. Dekhen?"), then the id on yes. Add the layout and three-language strings. 4. In tools/build.ts set a constant DEV true only with --dev, so phase 100 release builds without it; reuse an existing dev constant if there is one.
Check:  npm run test:one -- "films: the film list opens all eight"
Expect: 1 pass, 0 fail
If stuck: Playtest builds use npm run build -- --dev. The default must stay release.

### S089.22  Open Filmein from Settings   [MAX] [T5]
Goal:   In a dev build only, Settings has a Filmein row showing the eight films; each plays with Skip from the first frame and returns.
Read:   src/app2/filmlist.ts, src/app/settings.ts, src/web/film.ts, src/web/main.ts
Change: src/app2/filmlist.ts, src/app/settings.ts, design/screens.json, src/web/main.ts
Do:     1. Add the settings action films and its row, shown only when filmRows(DEV) is not empty; keep rows from overlapping. 2. In main.ts draw the list, play the chosen id through src/web/film.ts, and return to the list. Watching here marks nothing seen. 3. Register the see-scene filmein in src/web/scenes.ts, drawn with dev true; check also that one row plays. 4. Run npm run build without --dev and confirm Settings shows no Filmein row.
Check:  SEE: npm run see -- filmein; a titled list with eight named rows, a back button, no row cut off or overlapping
Expect: eight rows and back button
If stuck: Settings rows are data in design/screens.json; follow the skip-hold row.
Criteria: I2.1

### S089.23  Sound ending nyay   [MAX] [T5]
Goal:   Ending nyay is audible in order: wind with steps, one door thud between 18 and 27 s, and the theme from 36 s.
Read:   src/film/films/endings.ts, src/film/player.ts, src/web/mixer.ts, docs/v2/FILMS.md
Change: src/film/films/endings.ts, src/web/mixer.ts
Do:     1. Give each nyay shot one cue: steps and wind, valley wind, door thud, kite cloth, theme rising. 2. Check every act and ant shot also has one effect cue; no spoken voices, captions carry words. 3. Run node tools/film-check.ts and fix any missing string or still shot.
Check:  HEAR: npm run hear -- film:nyay 0 45; steps and wind first, one door thud between 18 and 27, theme starts after 36, no clipping
Expect: all three heard
If stuck: If hear cannot render a film, render its cue list in order as one file.
Criteria: I2.1

### S089.24  Owner watches both endings   [YOU] [T5]
Goal:   The owner has watched all seven new films with sound from Settings and answered what to change.
Read:   docs/v2/FILMS.md, src/film/films/endings.ts
Change: src/film/films/endings.ts, src/film/films/acts.ts, docs/v2/DECISIONS2.md
Do:     1. Run npm run build -- --dev, then say: "out/sherdil-2.html kholo, Settings, Filmein. Act 1 se 5 aur dono ant awaaz ke saath dekho. Skip mat dabana." 2. Ask: "Har film ko 1 se 10 do. Jo shot kamzor ya bura laga, film ka naam aur second likho." 3. Apply small caption or timing fixes he names; write larger wishes in docs/v2/DECISIONS2.md.
Check:  YOU: the owner has pasted seven scores and his change list or "theek"
Expect: seven scores received
If stuck: If he wants the attack shown directly, say it stays as shadows.
Criteria: I2.2

### S089.25  Phase gate: Paanch hisson ki filmein aur do ant   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S089/spec.md, specs/S089/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S089/tasks.md, docs/v2/SCORE.md, specs/S089/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
