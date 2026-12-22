# S097 Saaf HUD, bhasha aur sahuliyat: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S097.01 [STD] [T1] Store the comfort settings
- [ ] S097.02 [MAX] [T1] Describe menu layouts as data with checks
- [ ] S097.03 [MAX] [T1] Build a walker that can fail
- [ ] S097.04 [STD] [T2] Lay out the first screens
- [ ] S097.05 [STD] [T2] Lay out home, operations and briefing
- [ ] S097.06 [STD] [T2] Lay out pause, death, result and unlock
- [ ] S097.07 [MAX] [T2] Lay out inventory, loot cards and map
- [ ] S097.08 [STD] [T2] Lay out journal, rank, skills and mastery
- [ ] S097.09 [STD] [T2] Lay out shop, medals, tasks and records
- [ ] S097.10 [STD] [T2] Lay out modes, challenges and settings
- [ ] S097.11 [STD] [T5] Add the comfort rows to settings
- [ ] S097.12 [STD] [T5] Show a text label on every icon
- [ ] S097.13 [MAX] [T5] Hide the HUD until combat returns it
- [ ] S097.14 [STD] [T5] Apply text size and button size
- [ ] S097.15 [STD] [T5] Mirror the layout for left-handed play
- [ ] S097.16 [STD] [T5] Make reduce motion and khoon band act everywhere
- [ ] S097.17 [STD] [T1] Let auto reload and sidearm follow settings
- [ ] S097.18 [MAX] [T5] Give colour signals a shape as well
- [ ] S097.19 [STD] [T5] Show the turn-your-phone card in three languages
- [ ] S097.20 [STD] [T1] Translate every new line three ways
- [ ] S097.21 [STD] [T1] Remove English-only words from play
- [ ] S097.22 [MAX] [T1] Fit the HUD in four comfort states
- [ ] S097.23 [MAX] [T5] Walk all screens and see them in landscape
- [ ] S097.24 [MAX] [T5] See every screen on the open Fold
- [ ] S097.25 [STD] [T2] Phase gate: Saaf HUD, bhasha aur sahuliyat

### S097.01  Store the comfort settings   [STD] [T1]
Goal:   src/app2/comfort.ts holds every comfort setting with a default, saved under its own key and safe against bad data.
Read:   src/platform/storage.ts, src/app/save.ts
Change: src/app2/comfort.ts, test/app2/comfort.test.ts
Do:     1. Write the test "comfort: defaults load save and survive bad data": empty, corrupt and partial stored text all give a full object; a change is read back. 2. Fields: labels false, textSize normal or large, hudHide false, leftHanded false, buttonSize 1.0, reduceMotion false. 3. Also autoReload and autoSidearm: level, on or off, default level, which follows the difficulty rule of phase 6. 4. Key sherdil-comfort-v1. Soldier lines and khoon band stay the existing save fields; do not copy them.
Check:  npm run test:one -- "comfort: defaults load save and survive bad data"
Expect: 1 pass, 0 fail
If stuck: Do not add fields to the old v1 save; phase 98 changes the save.

### S097.02  Describe menu layouts as data with checks   [MAX] [T1]
Goal:   src/app2/menus.ts turns any screen id and view size into boxes, holds each screen's draw function, and finds overlaps and crease hits.
Read:   src/app2/layout.ts, design/screens.json, src/app/screens.ts
Change: src/app2/menus.ts, design2/menus.json, test/app2/screens.test.ts
Do:     1. Write the test "screens: boxes resolve and overlaps are found": a two-button fixture overlaps at one size and not at another; a box in the square crease band is reported. 2. design2/menus.json maps screen id to landscape and square box lists using the element contents of design/screens.json; unit is the 720-short-side view. 3. Add the pure functions boxes(id, w, h) and faults(boxes, cls). Crease: nothing within 24 px of the centre line in square. 4. Add register(id, draw) so a screen's real draw function takes these boxes; the walker of the next pocket uses it.
Check:  npm run test:one -- "screens: boxes resolve and overlaps are found"
Expect: 1 pass, 0 fail
If stuck: Screens built in app2 by later phases expose their own boxes; register them here.

### S097.03  Build a walker that can fail   [MAX] [T1]
Goal:   tools/screens-walk.ts exits 1 on an overlap, an overflow, an unknown id or zero boxes, and checks listed screens in three languages at three sizes.
Read:   src/app2/menus.ts, design2/menus.json, tools/text-fit.ts, src/app/fitText.ts
Change: tools/screens-walk.ts, design2/menus.json, test/fixtures/menus-bad.json, test/app2/screens.test.ts
Do:     1. Write the test "screens: walker fails a bad fixture": the fixture with one overlap and one overflow exits 1 printing both; an unknown id exits 1. 2. Same test: title from design2/menus.json prints screens=1, boxes of 2 or more, 0 faults and exits 0. 3. Sizes 640x320, 2400x1080, 2176x1812; check overlaps, out of view, crease band and fitText overflow. Option --file reads another layout file. 4. Option --need-draw: run the screen's draw on a fake context; fail if absent, if text leaves its box, or a box stays empty. 5. Print screens=N boxes=M and fault counts; write out/walk/<id>-<size>.png with @napi-rs/canvas.
Check:  npm run test:one -- "screens: walker fails a bad fixture"
Expect: 1 pass, 0 fail
If stuck: A run that checked no box is a failure, never a pass.

### S097.04  Lay out the first screens   [STD] [T2]
Goal:   Screens tribute, title, consent, credits fit landscape and square layouts with no overlap or text overflow, each drawn by its real draw function from those boxes.
Read:   src/app2/menus.ts, design2/menus.json, design/screens.json, src/web/main.ts
Change: design2/menus.json, src/app2/menus.ts, src/web/main.ts
Do:     1. Add landscape and square boxes for the four screens to design2/menus.json. 2. Move each draw into a function taking menus boxes, register it, and call it from src/web/main.ts. 3. The first screen keeps the line saying the story is fiction. 4. Mark screens of the old survivor game (cards, revive, endless, flag, story) as retired in menus data; phase 98 deletes them.
Check:  node tools/screens-walk.ts tribute,title,consent,credits --need-draw
Expect: screens=4, 0 overlaps, 0 overflows
If stuck: Shrink spacing before text; never go below 18 px text or 9 mm buttons.

### S097.05  Lay out home, operations and briefing   [STD] [T2]
Goal:   Screens home, missions, brief fit landscape and square layouts with no overlap or text overflow, each drawn by its real draw function from those boxes.
Read:   src/app2/menus.ts, src/app2/brief2.ts, src/web/main.ts, design2/menus.json
Change: design2/menus.json, src/app2/menus.ts, src/app2/brief2.ts, src/web/main.ts
Do:     1. Landscape home: soldier left, Kahani, Akela Sher, Morcha, Abhyas large in the right column. 2. Operations: 20 tiles by act, five per row in landscape, four in square; locked tiles show a lock shape. 3. Register each draw function in menus, brief2 included; a box with nothing drawn fails.
Check:  node tools/screens-walk.ts home,missions,brief --need-draw
Expect: screens=3, 0 overlaps, 0 overflows
If stuck: Shrink spacing before text; never go below 18 px text or 9 mm buttons.

### S097.06  Lay out pause, death, result and unlock   [STD] [T2]
Goal:   Screens pause, death, result, unlock fit landscape and square layouts with no overlap or text overflow, each drawn by its real draw function from those boxes.
Read:   src/app2/menus.ts, src/app2/death.ts, src/app2/result2.ts, design2/menus.json
Change: design2/menus.json, src/app2/menus.ts, src/app2/result2.ts, src/app2/death.ts
Do:     1. Pause: resume, restart from step, settings, leave in one column inside one half for square. 2. Death and result: map or numbers left, buttons right; long stat lists scroll inside their panel. 3. Register the four draw functions in menus and draw from their boxes.
Check:  node tools/screens-walk.ts pause,death,result,unlock --need-draw
Expect: screens=4, 0 overlaps, 0 overflows
If stuck: Shrink spacing before text; never go below 18 px text or 9 mm buttons.

### S097.07  Lay out inventory, loot cards and map   [MAX] [T2]
Goal:   Screens inventory, lootcard, bigmap fit landscape and square layouts with no overlap or text overflow, each drawn by its real draw function from those boxes.
Read:   src/app2/menus.ts, src/app2/inventory.ts, src/app2/lootcard.ts, src/app2/bigmap.ts
Change: src/app2/menus.ts, src/app2/inventory.ts, src/app2/lootcard.ts, src/app2/bigmap.ts
Do:     1. Inventory: a side panel that leaves the soldier visible; in square it sits wholly on one half. 2. Loot cards: one row in the lower third, never over the soldier; take-all at the thumb side. 3. Big map: full screen, legend in a side column. Each module returns its boxes and registers its draw in menus.
Check:  node tools/screens-walk.ts inventory,lootcard,bigmap --need-draw
Expect: screens=3, 0 overlaps, 0 overflows
If stuck: Shrink spacing before text; never go below 18 px text or 9 mm buttons.

### S097.08  Lay out journal, rank, skills and mastery   [STD] [T2]
Goal:   Screens journal, rank, skills, mastery fit landscape and square layouts with no overlap or text overflow, each drawn by its real draw function from those boxes.
Read:   src/app2/menus.ts, src/app2/journal2.ts, src/app2/skills.ts, src/app2/rank.ts
Change: src/app2/menus.ts, src/app2/journal2.ts, src/app2/skills.ts, src/app2/rank.ts
Do:     1. Journal: list left, page right; films and collectibles as tabs; locked entries show a lock frame. 2. Skills: tree across the width in landscape, two columns in square. 3. Rank and mastery: progress bars with numbers. Each module returns its boxes and registers its draw in menus.
Check:  node tools/screens-walk.ts journal,rank,skills,mastery --need-draw
Expect: screens=4, 0 overlaps, 0 overflows
If stuck: Shrink spacing before text; never go below 18 px text or 9 mm buttons.

### S097.09  Lay out shop, medals, tasks and records   [STD] [T2]
Goal:   Screens shop, medals, tasks, stats fit landscape and square layouts with no overlap or text overflow, each drawn by its real draw function from those boxes.
Read:   src/app2/menus.ts, src/app2/shop2.ts, src/app2/medals2.ts, src/app2/stats.ts
Change: src/app2/menus.ts, src/app2/shop2.ts, src/app2/medals2.ts, src/app2/stats.ts
Do:     1. Shop: preview of the dressed soldier on one side, items in a grid, price and buy on the thumb side. 2. Medals, daily and weekly tasks, lifetime stats and record board: scrolling grids with fixed headers. 3. Each module returns its boxes and registers its draw in menus; the old records id maps to stats.
Check:  node tools/screens-walk.ts shop,medals,tasks,stats --need-draw
Expect: screens=4, 0 overlaps, 0 overflows
If stuck: Shrink spacing before text; never go below 18 px text or 9 mm buttons.

### S097.10  Lay out modes, challenges and settings   [STD] [T2]
Goal:   Screens modes, challenges, daily, settings fit landscape and square layouts with no overlap or text overflow, each drawn by its real draw function from those boxes.
Read:   src/app2/menus.ts, src/app2/challenges.ts, src/app/settings.ts, src/web/main.ts
Change: design2/menus.json, src/app2/menus.ts, src/web/main.ts, src/app2/challenges.ts
Do:     1. Mode pickers for Morcha, Abhyas and difficulty; challenges as toggles with a two-choice limit shown. 2. Settings: two columns of rows: sound, music, vibrate, khoon band, shake, language, then the comfort rows. 3. Register the four draws in menus; daily shows the seed map card of the day.
Check:  node tools/screens-walk.ts modes,challenges,daily,settings --need-draw
Expect: screens=4, 0 overlaps, 0 overflows
If stuck: Shrink spacing before text; never go below 18 px text or 9 mm buttons.

### S097.11  Add the comfort rows to settings   [STD] [T5]
Goal:   Eight comfort settings get new rows in settings, each changes, saves and reads back; the soldier lines row of phase 90 stays.
Read:   src/app2/comfort.ts, src/app/settings.ts, src/web/main.ts, src/core/data/strings.ts
Change: src/app2/comfort.ts, src/web/main.ts, test/app2/comfort.test.ts
Do:     1. Write the test "comfort: each settings row toggles and labels": eight rows each change exactly their field, survive reload and show the new value. Run that test too. 2. Add a pure toggle and label function in comfort.ts; buttonSize cycles 1.0, 1.2, 1.4; autoReload cycles level, on, off. 3. Add three-language keys for the eight names and their values to the register src/core/data/strings.ts. 4. Register see-scene "comfort-rows" in src/web/scenes.ts: the settings screen scrolled to the comfort rows, one panel in Hindi.
Check:  SEE: npm run see -- comfort-rows --size 2400x1080; eight new rows plus the soldier lines row, each with a name and a value, none cut off
Expect: 9 rows
If stuck: Keep the old rows' behaviour unchanged.

### S097.12  Show a text label on every icon   [STD] [T5]
Goal:   With labels on, every icon on the HUD and buttons has a short word beside it that overlaps nothing.
Read:   src/app2/hud2.ts, src/app2/controls2.ts, src/app2/comfort.ts, src/core/data/strings.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, src/core/data/strings.ts, test/app2/comfort.test.ts
Do:     1. Write the test "comfort: every icon gets a label without overlap": list all icon ids in the HUD layout and control buttons. Run that test too. 2. with labels on each has a label box, no overlaps at 640x320. 3. Assert the list holds at least 8 icon ids, so an empty HUD fails. 4. Labels at least 16 px view units, under or beside the icon, from string keys in three languages. 5. Draw them in src/render/hud2.ts; off removes them entirely. 6. Register see-scene "hud-labels" in src/web/scenes.ts: one live fight, left panel labels off, right panel labels on.
Check:  SEE: npm run see -- hud-labels --size 1280x720; right panel has a word beside every HUD icon and button, left has none, no words overlap
Expect: labels on right only
If stuck: If a label cannot fit, shorten the word in that language.
Criteria: I8.3

### S097.13  Hide the HUD until combat returns it   [MAX] [T5]
Goal:   With HUD hide on, only the sticks and buttons stay, and the full HUD returns within 0.2 s when combat starts.
Read:   src/app2/hud2.ts, src/app2/comfort.ts, src/core2/ai/squad.ts, src/render/hud2.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, test/app2/comfort.test.ts
Do:     1. Write the test "comfort: hidden hud returns in combat": quiet state gives no bars, map or objective; being shot or a combat squad shows all; 5 s calm hides again. 2. Also show for health under 30 and when ammo in the magazine is under 25%. Run the named test too. 3. Fade 0.2 s in, 0.5 s out; with reduce motion switch without fading. 4. Register watch scenario "hud-hide" in src/web/scenes.ts: HUD hide on: calm until 4 s, a foe fires at 4 s and dies at 6 s, calm after.
Check:  WATCH: npm run watch -- hud-hide 14; bars and map absent before second 4, present within half a second, gone again by second 13; buttons stay
Expect: hidden, shown, hidden
If stuck: Buttons stay visible but at 40% alpha.
Criteria: I8.4

### S097.14  Apply text size and button size   [STD] [T5]
Goal:   Large text and bigger buttons show on the HUD and settings without any overlap at 640 x 320.
Read:   src/app2/hud2.ts, src/app2/menus.ts, src/app2/controls2.ts, src/app2/comfort.ts
Change: src/app2/hud2.ts, src/app2/controls2.ts, src/app2/menus.ts, src/render/hud2.ts
Do:     1. With textSize large and buttonSize 1.4, apply x1.25 text with fitText wrapping in src/render/hud2.ts and menus.ts. 2. Scale buttons around their anchor in controls2 and hud2, staying on screen; clamp where two would collide. 3. Register see-scene "large-640" in src/web/scenes.ts: live HUD and settings, normal and large, four panels at 640x320 each. 4. Capture and fix every overlap.
Check:  SEE: npm run see -- large-640 --size 1280x640; large panels show visibly bigger words and buttons than normal ones, no overlap, nothing cut at an edge
Expect: bigger, 0 overlaps
If stuck: Never shrink other text to make room for large text.

### S097.15  Mirror the layout for left-handed play   [STD] [T5]
Goal:   Left-handed mode mirrors the stick and buttons across the screen and touches still hit the right action.
Read:   src/app2/controls2.ts, src/app2/hud2.ts, src/app2/layout.ts, src/app2/comfort.ts
Change: src/app2/controls2.ts, src/app2/hud2.ts, test/app2/comfort.test.ts
Do:     1. Write the test "comfort: left-handed controls mirror and hit": each button centre x becomes width minus x in both layout classes, and hit-test returns the same action there. 2. Mirror control anchors and the look-drag half (to the left half); text, map and bars are not flipped as pictures. Run the named test too. 3. Move the map to the other top corner; assert no control box overlaps it in either class. 4. Register see-scene "left-hand" in src/web/scenes.ts: one live moment, left panel normal, right panel left-handed.
Check:  SEE: npm run see -- left-hand --size 1280x720; right panel has stick on the right and fire-side buttons on the left, mirrored; words read normally
Expect: mirrored controls
If stuck: Keyboard and gamepad mappings do not change.

### S097.16  Make reduce motion and khoon band act everywhere   [STD] [T5]
Goal:   Turning on reduce motion or hiding blood changes camera, edge effects, films and hit puffs at once, mid-mission.
Read:   src/app2/comfort.ts, src/render/field2/anim.ts, src/web/play2.ts, src/film/player.ts
Change: src/web/play2.ts, src/web/main.ts, test/app2/comfort.test.ts
Do:     1. Write the test "comfort: reduce motion and blood reach every consumer": Run that test too. 2. a view object built from settings gives reducedMotion true to camera turn, kick, edge, glance and film, and blood false to fx2. 3. Read settings on resume from pause and rebuild the view object; restart is not needed. 4. Ambient motion from phase 62 also reads the same flag. 5. Register watch scenario "comfort-live" in src/web/scenes.ts: a mortar hit and enemy hits, camera of play; at 6 s turn on reduce motion and hide blood from pause.
Check:  WATCH: npm run watch -- comfort-live 12; before second 6 camera shakes and hits puff dark; after it no shake and hits puff dust only
Expect: shake and blood stop
If stuck: Find consumers with rg for reducedMotion; do not add a second flag.

### S097.17  Let auto reload and sidearm follow settings   [STD] [T1]
Goal:   Auto reload and auto sidearm set to on or off override the difficulty default, at start and mid-mission, and replays stay identical.
Read:   src/core2/reload.ts, src/core2/slots.ts, src/core2/world.ts, src/web/play2.ts
Change: src/web/play2.ts, src/core2/step.ts, test/app2/comfort.test.ts
Do:     1. Write the test "comfort: auto reload and sidearm obey settings": on an empty gun, off does nothing; on reloads or draws; level follows Jawan and Commando. 2. At start pass the choice as the settings override createWorld2 already takes. 3. Mid-mission send it as an optional input field, added in the register src/core2/types.ts and applied in step.ts. 4. Same test: a replay holding a mid-mission change gives the same fingerprint.
Check:  npm run test:one -- "comfort: auto reload and sidearm obey settings"
Expect: 1 pass, 0 fail
If stuck: world.settings from phase 6 already exists; do not add a second place for it.

### S097.18  Give colour signals a shape as well   [MAX] [T5]
Goal:   With colour removed, the four loot tiers, three awareness states and friend or foe are each still told apart on screen.
Read:   src/render/hud2.ts, src/render/field2/foes.ts, src/render/field2/items.ts, design2/items.json
Change: src/render/hud2.ts, src/render/field2/foes.ts, src/render/field2/items.ts
Do:     1. Keep the tier shapes of phase 40: aam round, achha square, durlabh diamond, khaas star; add none. 2. Over each foe draw no mark when unaware, ? when noticing, ! when aware; over an ally draw a square frame. 3. Register see-scene "v2-grey" in src/web/scenes.ts, greyscale filter, play camera: four tier items, three foes in the three states, one ally. 4. Capture and enlarge any mark smaller than 14 px at 720.
Check:  SEE: npm run see -- v2-grey --size 1280x720; circle, square, diamond and star under four items; one foe unmarked, one ?, one !; only the ally framed
Expect: 4 shapes, 3 marks, 1 frame
If stuck: The picture must be grey; colour may not be what tells them apart.

### S097.19  Show the turn-your-phone card in three languages   [STD] [T5]
Goal:   Held upright in play, a card asks to turn the phone in the chosen language and the mission stays paused.
Read:   src/app2/upright.ts, src/app2/layout.ts, src/core/data/strings.ts
Change: src/app2/upright.ts, src/core/data/strings.ts, test/app2/screens.test.ts
Do:     1. Write the test "screens: upright card speaks three languages and pauses": at 1080x2400 the card is shown, the loop is paused, the words fit for all three languages. 2. Text: Phone teda karo, फ़ोन तिरछा करें, Turn your phone sideways, with a turning phone drawing. Run the named test too. 3. Turning back resumes through a 3-2-1 countdown, not instantly. 4. Register see-scene "upright-card" in src/web/scenes.ts: the upright card in Hinglish, Hindi and English, three panels.
Check:  SEE: npm run see -- upright-card --size 1080x2400; each panel shows the turning-phone drawing and its whole sentence in its language over a paused scene
Expect: 3 languages, nothing cut
If stuck: Menus stay usable upright only if their layout already works there.

### S097.20  Translate every new line three ways   [STD] [T1]
Goal:   Every string key used by the new screens, HUD and films has non-empty Hinglish, Hindi and English text.
Read:   src/core/data/strings.ts, src/app2/hud2.ts, src/app2/menus.ts, tools/text-fit.ts
Change: src/core/data/strings.ts, tools/text-fit.ts, test/app2/screens.test.ts
Do:     1. Write the test "screens: every used key has three languages": collect keys used in src/app2 and src/film; each has three texts and Hindi contains Devanagari. 2. Assert at least 100 keys are collected, so a scan that finds nothing fails. 3. The same test runs node tools/text-fit.ts and requires exit 0 with at least one app2 screen measured. 4. Fill the gaps in plain words; extend tools/text-fit.ts to measure app2 screens through menus boxes. 5. Run node tools/text-fit.ts after and fix any overflow it prints.
Check:  npm run test:one -- "screens: every used key has three languages"
Expect: 1 pass, 0 fail
If stuck: Names like INSAS may be the same in all three.

### S097.21  Remove English-only words from play   [STD] [T1]
Goal:   No drawn text in new play code is a hard-coded word; all of it goes through a string key.
Read:   src/app2/hud2.ts, src/render/hud2.ts, src/app2/result2.ts, src/core/data/strings.ts
Change: src/render/hud2.ts, src/app2/result2.ts, src/core/data/strings.ts, test/app2/comfort.test.ts
Do:     1. Write the test "screens: no literal words are drawn": scan src/app2, src/render/hud2.ts, src/render/field2, src/film for text calls with letter literals. 2. Assert at least 15 files are scanned and a fixture line with a literal word is caught. 3. Allow only numbers, units m and s, weapon names from the tables and punctuation. 4. Replace each offender with a key in three languages; editing any file the test names is allowed here.
Check:  npm run test:one -- "screens: no literal words are drawn"
Expect: 1 pass, 0 fail
If stuck: If offenders span many files, fix those listed here first and keep the test strict.

### S097.22  Fit the HUD in four comfort states   [MAX] [T1]
Goal:   HUD and controls, with six edge markers and the Nazar button, overlap nothing by default, labelled, large with size 1.4, and left-handed.
Read:   src/app2/menus.ts, src/app2/hud2.ts, src/app2/controls2.ts, src/app2/comfort.ts
Change: design2/menus.json, src/app2/menus.ts, tools/screens-walk.ts, test/app2/screens.test.ts
Do:     1. Write the test "screens: hud fits in four comfort states": four variants at three sizes, 0 faults, and each variant holds Nazar and 6 marker boxes. 2. Register hud and controls boxes from hud2 and controls2, with six edge markers spread over all four screen edges. 3. Make the walk run the four variants: default, labels on, large with size 1.4, left-handed. 4. Nothing covers the target or soldier, both centred and lower left as when zoomed; fix the faults.
Check:  npm run test:one -- "screens: hud fits in four comfort states"
Expect: 1 pass, 0 fail
If stuck: Shrink spacing before text; never go below 18 px text or 9 mm buttons.

### S097.23  Walk all screens and see them in landscape   [MAX] [T5]
Goal:   The walk of every live screen passes, and each looks composed, not merely non-overlapping, on a phone held sideways.
Read:   tools/screens-walk.ts, design2/menus.json, docs/v2/SCREENS_QUEUE.md, tools/see.ts
Change: design2/menus.json, tools/screens-walk.ts
Do:     1. Run the walk with all --need-draw; every id in SCREENS_QUEUE.md must be counted or named retired; fix every fault. 2. Make the walk also write out/walk/sheet-landscape.png, a contact sheet of real drawn screens at 2400x1080. 3. Record the walk's summary line in evidence.md.
Check:  SEE: node tools/screens-walk.ts all --need-draw; 0 faults; on the sheet every title sits top-left, no Hindi word is cut, main buttons sit in the right or bottom third
Expect: 0 faults, three criteria true
If stuck: Use tools/see.ts scenes if the walk cannot draw a real screen.

### S097.24  See every screen on the open Fold   [MAX] [T5]
Goal:   At 2176 x 1812 every screen is readable and nothing sits on the fold crease.
Read:   tools/screens-walk.ts, src/app2/menus.ts, design2/menus.json, design2/screens.json
Change: design2/menus.json, tools/screens-walk.ts
Do:     1. Add sheet-square.png at 2176x1812 and draw a thin red guide over the 48 px crease band. 2. Register see-scene v2-hudfold in src/web/scenes.ts (live fight, markers, Nazar); run npm run see -- v2-hudfold --size 2176x1812; check the band. 3. Move anything that touches the guide and run the walk again.
Check:  SEE: node tools/screens-walk.ts all --need-draw; on the square sheet no button or word touches the red band and no screen leaves a quarter empty
Expect: 0 faults, crease clear
If stuck: Full-width pictures and maps may cross the crease; controls and words may not.

### S097.25  Phase gate: Saaf HUD, bhasha aur sahuliyat   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S097/spec.md, specs/S097/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S097/tasks.md, docs/v2/SCORE.md, specs/S097/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
