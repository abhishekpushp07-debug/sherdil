Converged 2026-12-22

# P015 Strings and language: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P015.01 [SOL] [T1] Translate in the current language
- [x] P015.02 [SOL] [T1] Fall back to English then the key
- [x] P015.03 [SOL] [T1] Log a missing key once
- [x] P015.04 [SOL] [T1] Require all three languages
- [x] P015.05 [SOL] [T1] Format seconds as minutes and seconds
- [x] P015.06 [SOL] [T1] Format large numbers
- [x] P015.07 [SOL] [T5] Use the formatters in the result screen (repaired)
- [x] P015.08 [SOL] [T1] Tell screens when language changes
- [x] P015.09 [SOL] [T1] Keep the chosen language
- [x] P015.10 [SOL] [T5] Switch the prototype to i18n
- [x] P015.11 [SOL] [T1] Label screen elements from keys
- [x] P015.12 [SOL] [T1] Move menu screen words into keys
- [x] P015.13 [SOL] [T1] Move battle screen words into keys
- [x] P015.14 [SOL] [T1] Move remaining screen words into keys
- [x] P015.15 [SOL] [T1] Check every screen key exists (repaired)
- [x] P015.16 [SOL] [T1] Forbid plural tricks in strings
- [x] P015.17 [SOL] [T5] Show a Devanagari font sample (repaired)
- [x] P015.18 [SOL] [T1] Decide whether a string overflows
- [x] P015.19 [SOL] [T1] Measure every screen in three languages
- [x] P015.20 [SOL] [T1] Fix every reported overflow
- [x] P015.21 [ASTRA] [T1] Flag words written in app code
- [x] P015.22 [SOL] [T1] Allow technical names
- [x] P015.23 [SOL] [T0] Clear the violations in app code
- [x] P015.24 [SOL] [T5] See all three languages on screen
- [x] P015.26 [SOL] [T5] Use minute clocks for long records
- [x] P015.25 [SOL] [T2] Phase gate: check the success list

### P015.01  Translate in the current language   [SOL] [T1]
Goal:   One object answers every word request in the chosen language.
Read:   src/core/data/strings.ts
Change: src/app/i18n.ts, test/app/i18n.test.ts
Do:     1. Write the test "i18n: t uses the current language": lang 0, 1 and 2 return the three texts of menu.play. 2. Add createI18n(table, lang, log) returning t, lang and setLang. 3. Use Lang from strings.ts. 4. Do not read the save inside this file.
Check:  npm run test:one -- "i18n: t uses the current language"
Expect: 1 pass, 0 fail
If stuck: Keep the table passed in, so tests can use a tiny one.

### P015.02  Fall back to English then the key   [SOL] [T1]
Goal:   A missing translation shows English instead of a blank space.
Read:   src/app/i18n.ts, test/app/i18n.test.ts
Change: src/app/i18n.ts, test/app/i18n.test.ts
Do:     1. Write the test "i18n: falls back to English": empty Hindi returns English, and empty English too returns the key. 2. Return column 2 when the chosen text is empty. 3. Return the key when English is empty too.
Check:  npm run test:one -- "i18n: falls back to English"
Expect: 1 pass, 0 fail
If stuck: An empty string is missing, so do not use the ?? operator alone.

### P015.03  Log a missing key once   [SOL] [T1]
Goal:   A forgotten key is visible on screen and noted once, not every frame.
Read:   src/app/i18n.ts, test/app/i18n.test.ts
Change: src/app/i18n.ts, test/app/i18n.test.ts
Do:     1. Write the test "i18n: missing key returns key and logs once": two requests for "no.such" return it and log one time. 2. Keep a set of keys already reported inside the i18n object. 3. Call log only for a new one.
Check:  npm run test:one -- "i18n: missing key returns key and logs once"
Expect: 1 pass, 0 fail
If stuck: Screens redraw many times a second, so repeated logs would flood.

### P015.04  Require all three languages   [SOL] [T1]
Goal:   The shipped table has no gaps in any language.
Read:   src/core/data/strings.ts, test/app/i18n.test.ts
Change: test/app/i18n.test.ts, src/core/data/strings.ts
Do:     1. Write the test "i18n: every string has three texts": every row of STRINGS has three non-empty entries. 2. Loop over STRINGS and collect the keys with a blank entry. 3. Assert the list is empty and fill any blank found. 4. Change no existing wording that is already filled.
Check:  npm run test:one -- "i18n: every string has three texts"
Expect: 1 pass, 0 fail
If stuck: Report all blank keys together, not only the first.

### P015.05  Format seconds as minutes and seconds   [SOL] [T1]
Goal:   clockText turns any number of seconds into m:ss.
Read:   src/web/main.ts
Change: src/app/format.ts, test/app/format.test.ts
Do:     1. Write the test "format: time is m:ss": -3 and 0 give 0:00, 65.9 gives 1:05 and 600 gives 10:00. 2. Add clockText(seconds). 3. Round down and treat negative values as zero. 4. Do not use Date for this. 5. Do not add hours, even for very long Endless runs.
Check:  npm run test:one -- "format: time is m:ss"
Expect: 1 pass, 0 fail
If stuck: Round before splitting, or 59.9 can show as 0:60.

### P015.06  Format large numbers   [SOL] [T1]
Goal:   numberText groups a number in the Indian way with Western digits.
Read:   src/app/format.ts, test/app/format.test.ts
Change: src/app/format.ts, test/app/format.test.ts
Do:     1. Write the test "format: numbers group with commas": 999 stays, 1500 gives 1,500, 123456 gives 1,23,456, -1500 gives -1,500. 2. Add numberText(n) using Indian grouping and Western digits. 3. Write the grouping by hand so every device gives the same result. 4. Negative numbers keep a leading minus sign.
Check:  npm run test:one -- "format: numbers group with commas"
Expect: 1 pass, 0 fail
If stuck: Web views differ in locale support, so avoid relying on it.

### P015.07  Use the formatters in the result screen   [SOL] [T5]
Goal:   The prototype result screen formats its time and kills with the shared functions.
Read:   src/web/report.ts, src/app/format.ts
Change: src/web/report.ts
Do:     1. Use clockText for the endless result time. 2. Use numberText for kills. 3. Change nothing else on the screen.
Check:  LOOK: open src/web/report.ts: the result block calls clockText and numberText; after npm run build, a lost mission 1 shows Kills.
Expect: both calls are in the code and the result still shows kills
If stuck: The draw layer has its own clock; leave it, since render cannot import app.

### P015.08  Tell screens when language changes   [SOL] [T1]
Goal:   A language switch is announced immediately so screens can redraw.
Read:   src/app/i18n.ts, test/app/i18n.test.ts
Change: src/app/i18n.ts, test/app/i18n.test.ts
Do:     1. Write the test "i18n: setLang notifies at once": one call on change sees the new language; none for the same value or after unsubscribe. 2. Add onChange(listener) returning an unsubscribe function. 3. Notify after the new language is in place. 4. Unsubscribed listeners must never be called again.
Check:  npm run test:one -- "i18n: setLang notifies at once"
Expect: 1 pass, 0 fail
If stuck: Notifying before the value changes redraws the old language.

### P015.09  Keep the chosen language   [SOL] [T1]
Goal:   A saved language is read safely and restored.
Read:   src/app/i18n.ts, test/app/i18n.test.ts, src/web/main.ts
Change: src/app/i18n.ts, test/app/i18n.test.ts
Do:     1. Write the test "i18n: chosen language survives a restart": a saved value starts a second object in that language; junk gives 0. 2. Add readLang(value: unknown) returning 0, 1 or 2, default 0. 3. In the test, save from a listener and create a second object from it.
Check:  npm run test:one -- "i18n: chosen language survives a restart"
Expect: 1 pass, 0 fail
If stuck: A corrupted value must become Hinglish, not crash.

### P015.10  Switch the prototype to i18n   [SOL] [T5]
Goal:   The prototype changes all words at once and remembers the choice after reload.
Read:   src/web/main.ts, src/app/i18n.ts
Change: src/web/main.ts
Do:     1. Create one i18n object from save.lang through readLang. 2. Replace L and the direct STRINGS lookup with t. 3. Make the language button call setLang and persist through an onChange listener.
Check:  LOOK: after npm run build open out/sher-choti.html, press the language button, reload and see the same language.
Expect: all title words change on one press and stay after reload
If stuck: Keep the existing save key and field, since the save system comes next.

### P015.11  Label screen elements from keys   [SOL] [T1]
Goal:   Screen words come from the string table in the current language.
Read:   src/app/drawScreen.ts, src/app/i18n.ts, test/app/drawScreen.test.ts
Change: src/app/drawScreen.ts, test/app/drawScreen.test.ts
Do:     1. Write the test "drawScreen: labels follow the language": a text element shows Hindi after setLang(1) and value:clock uses the supplied value. 2. Add labelFor(content, t, values). 3. Return the supplied value for "value:" names and t(content) otherwise.
Check:  npm run test:one -- "drawScreen: labels follow the language"
Expect: 1 pass, 0 fail
If stuck: Call t while drawing, not once at load, or switches will not show.

### P015.12  Move menu screen words into keys   [SOL] [T1]
Goal:   Every text and button on the title, story, home, missions and brief screens holds a string key or a value name.
Read:   design/screens.json, src/core/data/strings.ts
Change: design/screens.json, src/core/data/strings.ts, test/app/i18n.test.ts
Do:     1. Write the test "i18n: menu screens use keys": on those screens each text and button content is a key, "value:", story.N, mN.* or "N / 6". 2. The screens are title, story, home, missions and brief; add a three-language key for each fixed word. 3. Use these names: title.op, story.next. 4. Name changing values like value:clock; leave panel, icon and list descriptions unchanged.
Check:  npm run test:one -- "i18n: menu screens use keys"
Expect: 1 pass, 0 fail
If stuck: Panel, icon and list descriptions are never shown as words, and later pockets find them by their present text.

### P015.13  Move battle screen words into keys   [SOL] [T1]
Goal:   Every text and button on the hud, cards, pause, revive, win, lose and unlock screens holds a string key or a value name.
Read:   design/screens.json, src/core/data/strings.ts
Change: design/screens.json, src/core/data/strings.ts, test/app/i18n.test.ts
Do:     1. Write the test "i18n: battle screens use keys": on those screens each text and button content is a key, "value:", story.N, mN.* or "N / 6". 2. The screens are hud, cards, pause, revive, win, lose and unlock; add a three-language key for each fixed word. 3. Use these names: pause.title, pause.resume, pause.restart, pause.leave, result.double. 4. Name changing values like value:clock; leave panel, icon and list descriptions unchanged.
Check:  npm run test:one -- "i18n: battle screens use keys"
Expect: 1 pass, 0 fail
If stuck: Panel, icon and list descriptions are never shown as words, and later pockets find them by their present text.

### P015.14  Move remaining screen words into keys   [SOL] [T1]
Goal:   Every text and button on the shop, medals, records, daily, settings, consent, endless, flag, credits and tribute screens holds a string key or a value name.
Read:   design/screens.json, src/core/data/strings.ts
Change: design/screens.json, src/core/data/strings.ts, test/app/i18n.test.ts
Do:     1. Write the test "i18n: other screens use keys": on those screens each text and button content is a key, "value:", story.N, mN.* or "N / 6". 2. The screens are shop, medals, records, daily, settings, consent, endless, flag, credits and tribute; add a three-language key for each fixed word. 3. Use these names: settings.credits, credits.respect (Made with respect), value:info for the version line. 4. Name changing values like value:clock; leave panel, icon and list descriptions unchanged.
Check:  npm run test:one -- "i18n: other screens use keys"
Expect: 1 pass, 0 fail
If stuck: Panel, icon and list descriptions are never shown as words, and later pockets find them by their present text.

### P015.15  Check every screen key exists   [SOL] [T1]
Goal:   Every text, button and settings row key on the screens exists in the string table.
Read:   design/screens.json, src/core/data/strings.ts, test/app/i18n.test.ts
Change: test/app/i18n.test.ts, src/core/data/strings.ts, design/data.json
Do:     1. Write the test "i18n: every screen key is in the table": text, button and dotted list contents are found in STRINGS. 2. Expand story.N and mN.* to their numbered keys; skip "value:", "N / 6" and descriptions. 3. Add the missing keys with all three languages.
Check:  npm run test:one -- "i18n: every screen key is in the table"
Expect: 1 pass, 0 fail
If stuck: The keys story.N and mN.name stand for numbered rows, so expand them first.

### P015.16  Forbid plural tricks in strings   [SOL] [T1]
Goal:   No English string uses "(s)" or starts with "1 ", and AGENTS.md states how to write counts.
Read:   src/core/data/strings.ts, test/app/i18n.test.ts
Change: test/app/i18n.test.ts, src/core/data/strings.ts, AGENTS.md
Do:     1. Write the test "i18n: phrasing has no plural forms": no English text has "(s)" or starts "1 ", and AGENTS.md contains "Kills: 5". 2. Add one AGENTS.md line: write counts as "Kills: 5", never as a counted noun. 3. Fix any string the test finds.
Check:  npm run test:one -- "i18n: phrasing has no plural forms"
Expect: 1 pass, 0 fail
If stuck: Phrases with a fixed number such as "3 minute" are allowed.

### P015.17  Show a Devanagari font sample   [SOL] [T5]
Goal:   Hindi shapes can be checked by eye in any browser or web view.
Read:   src/web/main.ts, src/render/draw.ts
Change: src/web/main.ts, src/render/primitives.ts, src/app/drawScreen.ts
Do:     1. Add "Noto Sans Devanagari" to the font list in text(). 2. With ?dev=1&font=1, draw five Hindi strings with joined letters, matras and nukta at three sizes. 3. Do not add font files.
Check:  LOOK: after npm run build open out/sher-choti.html?dev=1&font=1 and see Hindi with no empty boxes at all three sizes.
Expect: joined letters and matras look whole
If stuck: The Android shell does not exist yet, so note the phone check for later.

### P015.18  Decide whether a string overflows   [SOL] [T1]
Goal:   One function says whether a string fits its box after shrinking and wrapping.
Read:   src/app/fitText.ts
Change: tools/text-fit.ts, test/app/textFit.test.ts
Do:     1. Write the test "textFit: reports overflow": a box too small for the text is reported and a large one is not. 2. Add overflows(measure, text, box, size) in text-fit.ts using fitText. 3. Report when the wrapped lines are taller than the box or wider than it. 4. Run the script part only when the file is executed directly.
Check:  npm run test:one -- "textFit: reports overflow"
Expect: 1 pass, 0 fail
If stuck: Importing the tool in a test must not run the whole scan.

### P015.19  Measure every screen in three languages   [SOL] [T1]
Goal:   One command measures the keyed screen strings in three languages and lists those that do not fit.
Read:   tools/text-fit.ts, design/screens.json, src/app/drawScreen.ts
Change: tools/text-fit.ts
Do:     1. Measure with the existing @napi-rs/canvas package, at the font size drawScreen gives each element (its fitted size, never a size of your own). 2. Check each screen element with a string key in all three languages, plus the story lines and mN.brief. 3. Print screen, element number, language, key and font size for each overflow; exit 1 if any. 4. Print "checked N strings", and fail with a clear message if no Devanagari font is found.
Check:  node tools/text-fit.ts
Expect: "checked N strings" with N above 200, then overflow lines or "0 overflows"; either result passes this pocket
If stuck: If no Devanagari font is found, stop and report it; never measure with a fallback font.

### P015.20  Fix every reported overflow   [SOL] [T1]
Goal:   Every string the text fit tool checks fits its box in all three languages.
Read:   tools/text-fit.ts, design/screens.json, src/core/data/strings.ts
Change: design/screens.json, src/core/data/strings.ts
Do:     1. Run the tool and take one overflow at a time. 2. Prefer shorter wording that keeps the meaning; enlarge a box only when wording cannot shrink. 3. Never let an edited box overlap another button. 4. Run the tool again after each edit until it prints 0 overflows.
Check:  node tools/text-fit.ts
Expect: 0 overflows
If stuck: Keep the story meaning, add no real name, and if the tool itself measures wrongly, stop and report.

### P015.21  Flag words written in app code   [ASTRA] [T1]
Goal:   Words written straight into a draw call in app code are caught by a script.
Read:   tools/constitution-check.ts
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: flags words in app code": text(c, "Dukaan") is flagged; "fps" and kind: "locked" are not. 2. Add a rule for src/app: a quoted word over 3 letters given to text or fillText, or any Devanagari string. 3. Ignore import paths and comments, and print file and line.
Check:  npm run test:one -- "constitution: flags words in app code"
Expect: 1 pass, 0 fail
If stuck: Template strings count too, so scan backticks; never flag every quoted string, as ids and kinds are not words.

### P015.22  Allow technical names   [SOL] [T1]
Goal:   Dotted string keys and value names pass the rule inside draw calls, while real words still fail.
Read:   tools/constitution-check.ts, test/app/constitution.test.ts
Change: tools/constitution-check.ts, test/app/constitution.test.ts
Do:     1. Write the test "constitution: allow-list permits technical words": text calls with "menu.play" and "value:clock" pass, "Khelo" fails. 2. Add a short exact allow-list of technical names in the script. 3. Also allow dotted string keys and "value:" names.
Check:  npm run test:one -- "constitution: allow-list permits technical words"
Expect: 1 pass, 0 fail
If stuck: A broad pattern such as any lowercase word would let real text through.

### P015.23  Clear the violations in app code   [SOL] [T0]
Goal:   npm run check passes with the new rule about words in app code.
Read:   tools/constitution-check.ts, src/app/drawScreen.ts
Change: tools/constitution-check.ts, src/app/drawScreen.ts, src/app/devOverlay.ts
Do:     1. Run npm run check and list the flagged src/app lines. 2. Add technical names and developer-only overlay words to one easy-to-read allow-list. 3. Replace any player-facing word in the two listed app files with a string key. 4. If a player-facing word sits in any other file, stop and report it.
Check:  npm run check
Expect: exit code 0
If stuck: A broad allow-list pattern would hide real words, so list exact names only.

### P015.24  See all three languages on screen   [SOL] [T5]
Goal:   The title, settings and pause previews redraw in each language with words inside their boxes.
Read:   src/web/main.ts, src/app/drawScreen.ts
Change: src/web/main.ts
Do:     1. Add the key l in the dev screen preview to cycle the language through setLang. 2. Draw preview labels with labelFor. 3. Look at title, settings and pause in all three.
Check:  LOOK: after npm run build open out/sher-choti.html?dev=1&screen=title, then screen=settings and screen=pause; press l three times on each; words change and fit.
Expect: all three previews change language and fit
If stuck: If nothing changes, the labels were cached at load.

### P015.25  Phase gate: check the success list   [SOL] [T2]
Goal:   Every success line of phase 15 is met by named code or a named test, and the phase is marked Converged.
Read:   specs/P015/spec.md, specs/P015/tasks.md
Change: specs/P015/tasks.md
Do:     1. Walk the spec's success list and point at the code or test for each line. 2. Append any missing work as new lines at the end of the phase's tasks.md. 3. When nothing is missing, mark the phase Converged with the date. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: If a success line has no code or test behind it, add a new line instead of ticking it.

### P015.26  Use minute clocks for long records   [SOL] [T5]
Goal:   Menu times stay in minutes and seconds past an hour, with missing records left blank.
Read:   src/web/journal.ts, src/web/report.ts, src/app/format.ts
Change: src/web/journal.ts, src/web/report.ts
Do:     Use clockText for all displayed menu record times. Keep centiseconds in the detailed run result.
Check:  LOOK: after npm run build, open Records with 3605 seconds of play, plus 3661 seconds as a best in Endless.
Expect: Lifetime shows 60:05 and chapter records show 61:01.
If stuck: The existing formatPlayTime utility still supports hour-based exports. Preserve it for that use.

## Phase evidence
- createI18n announces changes synchronously. Chromium at 360 × 640 showed all three title languages after taps and after reload. Developer cycling also translated title, settings and pause without altering the saved choice.
- The complete screen-key tests and node tools/text-fit.ts covered 366 labels, including the story and mission variants. Widening the HUD pause area cleared the two initial overflows without intersecting any element. Five Hindi samples at 24, 34 and 48 units showed joined letters and marks in Chromium with system Noto. Handset confirmation remains open.
- The i18n tests cover fallback from the selected language to English, then to the key with one log per missing key.
- clockText and P015.26 cover long menu times. Chromium showed 60:05 for 3605 seconds of lifetime play and 61:01 for a 3661-second Endless record. Detailed mission results preserve hundredths.
- npm run check found no hardcoded player labels in src/app. The new checks cover literal draw arguments and Devanagari strings. This is a static check of direct calls.
