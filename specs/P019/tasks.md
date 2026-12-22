Converged 2026-12-22

# P019 Story cards: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P019.01 [SOL] [T1] List the four story card sets
- [x] P019.02 [SOL] [T1] Show the intro before first play
- [x] P019.03 [SOL] [T1] Show part two before mission 11
- [x] P019.04 [SOL] [T1] Show one ending after missions 10 and 20
- [x] P019.05 [SOL] [T1] Remember each set as seen
- [x] P019.06 [SOL] [T1] Step through cards on tap
- [x] P019.07 [SOL] [T1] Skip the set with a one second hold
- [x] P019.08 [SOL] [T1] Keep a hold from also counting as tap
- [x] P019.09 [SOL] [T1] Send finger events to the story
- [x] P019.10 [SOL] [T5] Draw the still picture in its panel (repaired)
- [x] P019.11 [SOL] [T5] Show the line and card counter
- [x] P019.12 [SOL] [T5] Add next button and skip hint
- [x] P019.13 [SOL] [T1] Work out the cross fade amount
- [x] P019.14 [SOL] [T5] Cross fade between cards (repaired)
- [x] P019.15 [SOL] [T5] Play the intro before the first mission
- [x] P019.16 [SOL] [T5] Play part two before mission 11
- [x] P019.17 [SOL] [T1] Play an ending after missions 10 and 20 (repaired)
- [x] P019.18 [SOL] [T5] Add the replay button to credits
- [x] P019.26 [SOL] [T1] Bind the live credits save and mirror the new story controls
- [x] P019.19 [SOL] [T1] Replay the whole story from credits
- [x] P019.20 [SOL] [T1] Ask for the chowki music track
- [x] P019.21 [SOL] [T0] Fit all eleven lines in three languages
- [x] P019.22 [SOL] [T1] Test the story words against the rules
- [x] P019.23 [SOL] [T5] Look through all eleven pictures
- [x] P019.24 [SOL] [T1] Prove when each set is shown
- [x] P019.27 [SOL] [T1] Check for story cards before consuming a mission attempt
- [ ] P019.25 [SOL] [T2] Phase gate: story cards

### P019.01  List the four story card sets   [SOL] [T1]
Goal:   The eleven card keys are grouped into intro, part two, first ending and last ending.
Read:   src/render/stills.ts, docs/IZZAT.md
Change: src/app/story.ts, test/app/story.test.ts
Do:     1. Write the test "story sets: sizes" expecting 6, 3, 1 and 1 cards covering every still key once. 2. Add the StorySet union: intro, part2, end10, end20. 3. Add STORY_SETS mapping each set to its still keys in order. 4. Keep the lists read only, so no caller can reorder them.
Check:  npm run test:one -- "story sets: sizes"
Expect: 1 pass, 0 fail
If stuck: The still keys double as string keys, so keep their spelling exactly.

### P019.02  Show the intro before first play   [SOL] [T1]
Goal:   Starting any mission for the first time asks for the intro set.
Read:   src/app/story.ts, src/app/save.ts
Change: src/app/story.ts, test/app/story.test.ts
Do:     1. Write the test "story when: first play" with an empty save and mission 1. 2. Add setFor(event, save) with event kinds play and won, each carrying a mission id. 3. Return intro for a play event while seen lacks story.intro. 4. Keep the function free of side effects; marking is a separate step.
Check:  npm run test:one -- "story when: first play"
Expect: 1 pass, 0 fail
If stuck: A player with old progress but no seen mark should also see it once.

### P019.03  Show part two before mission 11   [SOL] [T1]
Goal:   Starting mission 11 for the first time asks for the three part two cards.
Read:   src/app/story.ts
Change: src/app/story.ts, test/app/story.test.ts
Do:     1. Write the test "story when: mission 11" with the intro already seen. 2. Return part2 for play of mission 11 while seen lacks story.part2. 3. Return nothing for play of missions 12 to 21. 4. Check that with story.part2 already in seen the same event returns nothing.
Check:  npm run test:one -- "story when: mission 11"
Expect: 1 pass, 0 fail
If stuck: If the intro is somehow unseen it takes priority, then part two follows.

### P019.04  Show one ending after missions 10 and 20   [SOL] [T1]
Goal:   Winning mission 10 or 20 asks for its ending card once, and other wins ask for nothing.
Read:   src/app/story.ts
Change: src/app/story.ts, test/app/story.test.ts
Do:     1. Write the test "story when: wins": missions 10, 20 and 9, then 10 again with story.end10 seen. 2. Return end10 for a won event on mission 10 and end20 for mission 20, when unseen. 3. Only send won events for real wins, and say so in the event type comment.
Check:  npm run test:one -- "story when: wins"
Expect: 1 pass, 0 fail
If stuck: The unseen check applies to endings too, so replaying mission 10 shows nothing.

### P019.05  Remember each set as seen   [SOL] [T1]
Goal:   Finishing or skipping a set marks it in the save so it does not return.
Read:   src/app/story.ts, src/app/save.ts
Change: src/app/story.ts, test/app/story.test.ts
Do:     1. Write the test "story seen: once" marking intro twice. 2. Add markStory(save, set) adding story.intro, story.part2, story.end10 or story.end20 to seen without repeats. 3. Show that setFor then returns nothing for the same event. 4. Keep other seen entries, such as tutorial lines, exactly as they were.
Check:  npm run test:one -- "story seen: once"
Expect: 1 pass, 0 fail
If stuck: Mark when the set ends, not when it starts, so a closed app shows it again.

### P019.06  Step through cards on tap   [SOL] [T1]
Goal:   Each tap moves one card forward, and the tap on the last card ends the set.
Read:   src/app/story.ts
Change: src/app/story.ts, test/app/story.test.ts
Do:     1. Write the test "story cards: next" walking the intro to its end. 2. Add state with set and index, and next(state) returning a card or done. 3. Keep the state a plain value returned anew each time. 4. Expose the current card key so drawing code needs no index maths.
Check:  npm run test:one -- "story cards: next"
Expect: 1 pass, 0 fail
If stuck: Six taps end a six card set; check the index does not pass five.

### P019.07  Skip the set with a one second hold   [SOL] [T1]
Goal:   Holding anywhere for one second ends the whole set.
Read:   src/app/story.ts
Change: src/app/story.ts, test/app/story.test.ts
Do:     1. Write the test "story hold: skip all": release at 999 ms, hold to 1000 ms, tick again, then start a new set. 2. Add press(time), tick(time) and release(time) as pure functions on the story state. 3. Return done from tick once the hold reaches 1000 ms, and only once. 4. Reset the hold whenever a new set begins, so old presses cannot count.
Check:  npm run test:one -- "story hold: skip all"
Expect: 1 pass, 0 fail
If stuck: The finger may never lift, so the skip must fire from tick rather than release.

### P019.08  Keep a hold from also counting as tap   [SOL] [T1]
Goal:   A short press advances one card, and a skip never also advances or presses what is underneath.
Read:   src/app/story.ts
Change: src/app/story.ts, test/app/story.test.ts
Do:     1. Write the test "story hold: tap or skip" for presses of 100, 600 and 1200 ms. 2. Make release under 1000 ms call next. 3. Make release after a skip do nothing. 4. Test that two quick taps advance two cards and never skip the set.
Check:  npm run test:one -- "story hold: tap or skip"
Expect: 1 pass, 0 fail
If stuck: Cancel the press on pointercancel, or a phone call leaves a phantom hold running.

### P019.09  Send finger events to the story   [SOL] [T1]
Goal:   The story controller turns down, up, cancel and tick calls into the hold and tap rules.
Read:   src/app/story.ts, src/app/router.ts
Change: src/app/story.ts, test/app/story.test.ts
Do:     1. Write the test "story input: events": feed down, up, cancel and tick to the controller and check the card. 2. Add the story controller with down, up, cancel and tick functions that take the time. 3. Do not touch main.ts here; the next pocket sends the real events.
Check:  npm run test:one -- "story input: events"
Expect: 1 pass, 0 fail
If stuck: The router only passes button taps, so these are extra functions on the story controller.

### P019.10  Draw the still picture in its panel   [SOL] [T5]
Goal:   The intro preview shows each picture in its panel, and tapping or holding works there.
Read:   src/app/story.ts, src/render/stills.ts, src/app/screens.ts
Change: src/app/story.ts, src/web/main.ts, src/render/storyPicture.ts
Do:     1. Give the story controller a draw function that moves to x 40, y 160 and calls drawStill. 2. Register it in main.ts, and make ?dev=1&screen=story open the intro. 3. Forward pointer down, up, cancel and frame time to it; space or Enter counts as a short tap.
Check:  LOOK: ?dev=1&screen=story after npm run build: card one fills the panel, a tap shows card two, a one second hold leaves.
Expect: picture in the panel, tap advances, hold skips
If stuck: drawStill clips to its own size, so translate before calling and do not scale.

### P019.11  Show the line and card counter   [SOL] [T5]
Goal:   Under the picture are the story line and the card number out of the set size.
Read:   src/app/story.ts, design/screens.json, src/app/i18n.ts
Change: src/app/story.ts, test/app/story.test.ts
Do:     1. Write and run the test "story counter: text": the second part two card gives its line and 2 / 3. 2. Add cardText(state, t) returning the line and the counter. 3. Draw them in the story.N and N / 6 elements of the design.
Check:  LOOK: run the test "story counter: text" (1 pass), build, open ?dev=1&screen=story; the story line and 1 / 6 show under the picture.
Expect: line and counter under the picture
If stuck: The design shows six as an example; use the real size of the current set.

### P019.12  Add next button and skip hint   [SOL] [T5]
Goal:   A button moves on and a short line tells the player that holding skips.
Read:   design/screens.json, src/core/data/strings.ts, src/app/story.ts
Change: design/screens.json, src/core/data/strings.ts, src/app/story.ts
Do:     1. Add strings story.next and story.skip in Hinglish, Hindi and English. 2. Use story.next on the button and add a small story.skip text at x 160, y 1180, w 400, h 40. 3. Let a tap anywhere else also advance. 4. Show the skip hint on every card, including the last one of a set.
Check:  LOOK: ?dev=1&screen=story after npm run build: the button reads story.next, the skip hint shows, one button tap moves one card only.
Expect: next button and skip hint visible, one card per tap
If stuck: A tap on the button must advance once, not once for the button and once for the screen.

### P019.13  Work out the cross fade amount   [SOL] [T1]
Goal:   A pure function gives the opacity of the incoming card over 300 ms.
Read:   src/app/story.ts
Change: src/app/story.ts, test/app/story.test.ts
Do:     1. Write the test "story fade: 300 ms" at minus 5, 0, 150, 300 and 900 ms. 2. Add fadeAlpha(elapsed) rising smoothly from 0 to 1 and clamped at both ends. 3. Export STORY_FADE_MS as 300. 4. Call the function with negative elapsed time and expect zero back.
Check:  npm run test:one -- "story fade: 300 ms"
Expect: 1 pass, 0 fail
If stuck: A simple smooth step curve is gentle enough; no easing library.

### P019.14  Cross fade between cards   [SOL] [T5]
Goal:   The new card fades in over the old one without a black flash.
Read:   src/app/story.ts, src/app/screens.ts
Change: src/app/story.ts, src/web/main.ts
Do:     1. Keep the previous card key and the change time in the story state. 2. Draw the old picture and line fully, then the new ones with fadeAlpha as global alpha. 3. Set global alpha back to 1 afterwards. 4. Allow a tap during the fade to advance at once.
Check:  LOOK: after npm run build open ?dev=1&screen=story and tap; the next picture blends in with no black frame.
Expect: a soft blend between two cards
If stuck: Leaving global alpha low fades every later screen.

### P019.15  Play the intro before the first mission   [SOL] [T5]
Goal:   On a new save, pressing play shows the six cards and then carries on.
Read:   src/web/main.ts, src/app/story.ts, src/app/title.ts
Change: src/web/main.ts, src/app/story.ts, test/app/story.test.ts
Do:     1. Write and run the test "story flow: after intro": the kept destination is returned when the set ends. 2. Let the story state carry where to go when done. 3. On play, ask setFor first; when done, mark, save and go there. 4. Remove the prototype story screen.
Check:  LOOK: run "story flow: after intro" (1 pass), build, import a save with empty seen, tap Play: six cards, then missions; Play again skips them.
Expect: cards once, then the mission list
If stuck: Replace the story screen when done, so back never returns into it.

### P019.16  Play part two before mission 11   [SOL] [T5]
Goal:   Choosing mission 11 first shows three cards and then starts that mission.
Read:   src/web/main.ts, src/app/story.ts
Change: src/web/main.ts, test/app/story.test.ts
Do:     1. Write and run the test "story flow: mission 11": the part two cards end by returning the chosen mission. 2. Call setFor with a play event inside the function that starts a mission. 3. After the last card or a hold skip, start the chosen mission.
Check:  LOOK: ?dev=1: import stars on missions 1 to 10 with story.intro seen, tap mission 11; three cards show, then mission 11 starts.
Expect: three cards, then the mission
If stuck: Starting again after the story must not ask for the same set and loop.

### P019.17  Play an ending after missions 10 and 20   [SOL] [T1]
Goal:   A rule sends the first win of mission 10 or 20 through its ending card, and main.ts uses it.
Read:   src/web/main.ts, src/app/story.ts
Change: src/web/main.ts, test/app/story.test.ts, src/app/story.ts
Do:     1. Write the test "story flow: endings": win 10 twice; also read main.ts and expect the text "afterResult(". 2. Add afterResult(result, save, destination) to story.ts, returning the ending set or the destination. 3. Call it in main.ts when the player leaves the result screen. 4. Show the card, mark it, then go to the destination.
Check:  npm run test:one -- "story flow: endings"
Expect: 1 pass, 0 fail
If stuck: Do not cover the result screen the moment the world ends; wait for the player to tap.

### P019.18  Add the replay button to credits   [SOL] [T5]
Goal:   Credits shows a replay button only after the intro has been seen.
Read:   design/screens.json, src/app/credits.ts, src/core/data/strings.ts
Change: design/screens.json, src/core/data/strings.ts, src/app/credits.ts
Do:     1. Add the string story.replay in three languages. 2. Add a button at x 110, y 1040, w 500, h 90 with that key. 3. Return a navigation result that opens the story in replay mode. 4. Keep the button hidden until at least the intro set has been seen.
Check:  LOOK: ?dev=1&screen=credits after npm run build: no replay button with empty seen; after importing story.intro in seen, the button shows.
Expect: button hidden, then shown
If stuck: Keep the button clear of the credits text above and the back button below.

### P019.19  Replay the whole story from credits   [SOL] [T1]
Goal:   In replay the story controller shows every seen set in story order, returns to credits and leaves the save unchanged.
Read:   src/app/story.ts, src/app/credits.ts, src/web/main.ts
Change: src/app/story.ts, test/app/story.test.ts, src/web/main.ts
Do:     1. Write the test "story replay: unlocked only": seen has story.end10 then story.intro; keys are six intro cards then story.end1. 2. In that test walk to the end, then replay and hold to skip; both return to credits, save unchanged. 3. Add replayKeys(save) in STORY_SETS order and run those keys through the controller without marking. 4. Make the credits replay button in main.ts open the controller in replay mode.
Check:  npm run test:one -- "story replay: unlocked only"
Expect: 1 pass, 0 fail
If stuck: The story state holds one set, so let it take a plain key list for replay.

### P019.20  Ask for the chowki music track   [SOL] [T1]
Goal:   The story screen names chowki as its music so the music player can start it later.
Read:   design/music.json, src/app/story.ts
Change: src/app/story.ts, test/app/story.test.ts
Do:     1. Write the test "story music: chowki": the controller track is chowki and that name is in design/music.json. 2. Expose musicTrack as chowki on the story controller. 3. Do not create a music player here.
Check:  npm run test:one -- "story music: chowki"
Expect: 1 pass, 0 fail
If stuck: The music phase reads this field, so keep the name exactly as in the design.

### P019.21  Fit all eleven lines in three languages   [SOL] [T0]
Goal:   The text fit tool checks all eleven story lines and reports no story overflow.
Read:   tools/text-fit.ts, design/screens.json, src/app/story.ts
Change: tools/text-fit.ts, design/screens.json
Do:     1. Make the tool measure the story.N element with each of the eleven STILL_KEYS. 2. Print "11 story keys checked", so a silent skip shows up. 3. If a line overflows, make the text box taller and move the counter and buttons down.
Check:  node tools/text-fit.ts
Expect: "11 story keys checked" and no story overflow lines
If stuck: The placeholder story.N is not a real key, so the tool may be skipping it silently.

### P019.22  Test the story words against the rules   [SOL] [T1]
Goal:   A test fails if any story line in any language holds a banned word.
Read:   docs/DENY_WORDS.txt, src/core/data/strings.ts, docs/IZZAT.md
Change: test/app/story-izzat.test.ts
Do:     1. Write the test "story izzat: no banned words" over all eleven keys in three languages. 2. Read the deny list file and match whole words without case. 3. Print the key and word on failure. 4. Run it once with a made-up banned word to see it fail, then remove that.
Check:  npm run test:one -- "story izzat: no banned words"
Expect: 1 pass, 0 fail
If stuck: Word boundaries in patterns do not work on Hindi letters, so split Hindi lines on spaces.

### P019.23  Look through all eleven pictures   [SOL] [T5]
Goal:   docs/IZZAT.md records a pass or fail for each of the eleven pictures against the ten rules.
Read:   src/render/stills.ts, docs/IZZAT.md
Change: docs/IZZAT.md
Do:     1. With all sets seen, replay from credits and judge each picture against the ten rules in docs/IZZAT.md. 2. Check the Tiranga is upright, saffron on top, and never touching the ground. 3. Add a Story review heading with one dated pass or fail line per card. 4. Report any failure instead of redrawing here.
Check:  LOOK: open docs/IZZAT.md; under Story review there are eleven dated lines, one per card, each pass or fail.
Expect: eleven judged cards
If stuck: Replay unlocks from seen: with ?dev=1 import a save whose seen holds story.intro, story.part2, story.end10 and story.end20.

### P019.24  Prove when each set is shown   [SOL] [T1]
Goal:   A walk through the campaign shows each set exactly once at the right place.
Read:   src/app/story.ts
Change: test/app/story.test.ts
Do:     1. Write the test "story campaign: order" sending play and won events for missions 1 to 20. 2. Collect every set returned and mark it seen. 3. Expect intro, end10, part2, end20 in that order, and nothing on a second walk. 4. Also prove that a play event for mission 10 returns no ending set.
Check:  npm run test:one -- "story campaign: order"
Expect: 1 pass, 0 fail
If stuck: Send the won event after each play event, as the game does.

### P019.25  Phase gate: story cards   [SOL] [T2]
Goal:   Every success line of this phase points at real code or a real test, and the phase is marked Converged.
Read:   specs/P019/spec.md, specs/P019/tasks.md
Change: specs/P019/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new numbered lines at the end of the phase tasks file. 3. Write Converged and today's date at the top of that tasks file. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier pocket lines; new work goes only at the end of the list.

### P019.26  Bind the live credits save and mirror the new story controls   [SOL] [T1]
Goal:   The live credits button and exported story controls use current game data.
Read:   src/app/credits.ts, src/core/data/strings.ts, src/web/main.ts
Change: src/web/main.ts, design/data.json
Do:     Supply a live save getter to the credits controller and keep both labels in the design data export.
Check:  node --input-type=module -e "import {STRINGS} from './src/core/data/strings.ts';import assert from 'node:assert/strict';import data from './design/data.json' with {type:'json'};assert.deepEqual(STRINGS,data.strings);"
Expect: zero exit and no differences
If stuck: Keep the existing story.next key.

## Phase evidence

- `story sets: sizes` maps six opening pictures, three before Mission 11 and one after each chapter. `story campaign: order` walked 20 play and win events twice. `story flow: endings` checks losses and repeat wins. Chromium reached Mission 11 by reading and by skipping.
- A fresh profile acquired the intro mark only at the sixth tap. Reload preserved the shortcut. The controller ignored late releases, advanced on a tap and returned only once on a one-second hold.
- The replay check followed the credits button through eleven pictures in each language, then held to skip. Both exits returned to credits and left local storage byte-identical. The caption bounds were checked in Chromium. The fit tool checked 375 strings, including all eleven story keys, with zero overflow.
- The dated picture review in `docs/IZZAT.md` and the Unicode word test cover the ten rules. The story requests the chowki track. Music playback remains a later phase.
- Three card repairs account for the atlas selection, scheduling of transitions and the missing result helper file. P019.26 synchronized the new strings and attached the save getter to credits.

### P019.27  Check for story cards before consuming a mission attempt   [SOL] [T1]
Goal:   Attempt numbering remains inside start and runs only after any required scenes.
Read:   src/web/main.ts, test/app/seed.test.ts
Change: src/web/main.ts
Do:     Share the pre-play query between title and mission entry. Retain the single startSeed call inside start and preserve the existing seed contract.
Check:  npm run test:one -- "seed: the app starts with a new seed"
Expect: 1 pass, 0 fail
If stuck: Keep scene selection separate from session seed generation.
