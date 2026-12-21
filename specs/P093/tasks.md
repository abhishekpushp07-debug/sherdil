# P093 Privacy and age: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P093.01 [SOL] [T1] List the birth years to choose from
- [ ] P093.02 [SOL] [T1] Draw the birth year picker
- [ ] P093.03 [SOL] [T1] Add the ads choice, off by default
- [ ] P093.04 [SOL] [T1] Say what is stored in three lines
- [ ] P093.05 [SOL] [T1] Link the consent screen to the policy
- [ ] P093.06 [SOL] [T1] Save the answer when the player agrees
- [ ] P093.07 [SOL] [T1] Show consent once, before any network call
- [ ] P093.08 [SOL] [T1] Lock the ads choice under 18
- [ ] P093.09 [ASTRA] [T1] Drop optional events under 18
- [ ] P093.10 [SOL] [T1] Test the whole under-18 path
- [ ] P093.11 [SOL] [T1] Let Settings reopen the privacy choices
- [ ] P093.12 [SOL] [T5] Write the English privacy and terms text
- [ ] P093.13 [SOL] [T5] Add the Hinglish and Hindi legal text
- [ ] P093.14 [SOL] [T1] Build static pages from the legal text
- [ ] P093.15 [SOL] [T5] Fail when a language misses a section
- [ ] P093.16 [SOL] [T5] Write how the pages get hosted
- [ ] P093.17 [SOL] [T1] Draft the collected data answers
- [ ] P093.18 [SOL] [T5] Draft the sharing and deletion answers
- [ ] P093.19 [ASTRA] [T1] Wipe all local data on request
- [ ] P093.20 [ASTRA] [T1] Delete on the server, then on the phone
- [ ] P093.21 [SOL] [T5] Ask twice and report the result
- [ ] P093.22 [SOL] [T1] Test the manifest permissions by parsing it
- [ ] P093.23 [ASTRA] [T5] Check the merged manifest of the build
- [ ] P093.24 [SOL] [T5] Block release until a lawyer has reviewed
- [ ] P093.25 [SOL] [T2] Phase gate: converge and tick the success list

### P093.01  List the birth years to choose from   [SOL] [T1]
Goal:   A pure function gives the years the picker offers, newest first, with none chosen at the start.
Read:   src/app/age.ts, docs/SAVE_FORMAT.md
Change: src/app/consent.ts, test/app/privacy.test.ts
Do:     1. Write the test "consent years: newest first from this year back 90 years". 2. Add yearChoices(currentYear) returning that list. 3. Define ConsentDraft with birthYear or null and adsPersonal false. 4. Pass the current year in from the platform clock.
Check:  npm run test:one -- "consent years"
Expect: 1 pass, 0 fail
If stuck: Pre-selecting an adult year nudges children past the check, so start with none.

### P093.02  Draw the birth year picker   [SOL] [T1]
Goal:   The year stepper moves through the list, picks one year, and shows a dash before any choice.
Read:   design/screens.json, src/app/screens.ts, src/app/consent.ts
Change: src/app/consent.ts, design/screens.json, test/app/privacy.test.ts
Do:     1. Write the test "consent pick: tapping a year sets it in the draft". 2. Add pickYear(draft, year), stepYear over the year list and yearLabel giving a dash when none. 3. Draw the stepper in consent.ts for the picker element of the consent screen. 4. Test stepping past both ends and the dash.
Check:  npm run test:one -- "consent pick"
Expect: 1 pass, 0 fail
If stuck: Ninety rows will not fit, so show a few and step through them.

### P093.03  Add the ads choice, off by default   [SOL] [T1]
Goal:   The ads choice starts on not personalised, can be toggled, and both labels exist in three languages.
Read:   src/app/consent.ts, src/core/data/strings.ts
Change: src/app/consent.ts, src/core/data/strings.ts, test/app/privacy.test.ts
Do:     1. Write the test "consent ads: the choice starts off and toggles". 2. Add setAds(draft, personal). 3. Draw two equal-sized options in consent.ts, with the chosen one marked. 4. Add both labels as string keys in three languages and assert them in the test.
Check:  npm run test:one -- "consent ads"
Expect: 1 pass, 0 fail
If stuck: A larger or brighter yes button pushes the player towards one answer, so keep the two options alike.

### P093.04  Say what is stored in three lines   [SOL] [T1]
Goal:   The consent screen says in plain words what stays on the phone and what may leave it.
Read:   docs/SAVE_FORMAT.md, src/core/data/strings.ts
Change: src/core/data/strings.ts, design/screens.json, test/app/privacy.test.ts
Do:     1. Write the test "consent text: three lines in three languages" and watch it fail. 2. Add three keys: progress stays on the phone, records and cloud save, ads partner. 3. Write each in Hinglish, Hindi and English, saying nothing the code does not do. 4. Point the consent text element at the three keys and assert that in the test.
Check:  npm run test:one -- "consent text: three lines in three languages"
Expect: 1 pass, 0 fail
If stuck: Promising that nothing leaves the phone is false once ads and cloud save exist.

### P093.05  Link the consent screen to the policy   [SOL] [T1]
Goal:   The policy address follows the chosen language, and read the policy opens it with the existing openLink.
Read:   src/platform/link.ts, design/links.json, src/app/consent.ts
Change: src/app/consent.ts, test/app/privacy.test.ts
Do:     1. Write the test "consent link: the url matches the chosen language". 2. Add policyUrl(base, lang): base/privacy-en.html, privacy-hinglish.html or privacy-hi.html; empty base gives empty. 3. Take base from privacy in design/links.json and open it with openLink from link.ts. 4. When openLink returns false, show settings.privacy.soon, and test the empty base.
Check:  npm run test:one -- "consent link"
Expect: 1 pass, 0 fail
If stuck: openLink exists since phase 17, so do not add another in shell.ts.

### P093.06  Save the answer when the player agrees   [SOL] [T1]
Goal:   agree stores year and ads choice only when a year is chosen, and main.ts shows the consent screen and saves it.
Read:   src/app/consent.ts, src/app/save.ts
Change: src/app/consent.ts, src/web/main.ts, test/app/privacy.test.ts
Do:     1. Write the test "consent agree: no year means no save change". 2. Add needsConsent(save) and agree(save, draft) returning a new save or null. 3. Test that a chosen year sets birthYear and adsPersonal and leaves the old object untouched. 4. Register the consent screen in main.ts, write the save on agree, and grey the button while null.
Check:  npm run test:one -- "consent agree"
Expect: 1 pass, 0 fail
If stuck: The save function must return a new object and leave the old one untouched.

### P093.07  Show consent once, before any network call   [SOL] [T1]
Goal:   With no birth year, no call on net, sign-in or ads reaches the real client.
Read:   src/platform/index.ts, src/web/main.ts, src/app/consent.ts
Change: src/platform/index.ts, src/web/main.ts, test/app/privacy.test.ts
Do:     1. Write the test "consent first: nothing goes online before a birth year" with counting net, auth and ads fakes. 2. Add gateOnline(parts, open) in index.ts: while closed, every call answers offline, unavailable or fail. 3. In main.ts gate the platform on not needsConsent, route tribute to consent, and call startAds again after agree. 4. Call every method of all three fakes closed, expect zero; open, expect one each. 5. In the same test assert main.ts text calls gateOnline and needsConsent.
Check:  npm run test:one -- "consent first: nothing goes online"
Expect: 1 pass, 0 fail
If stuck: Read the current save inside open(), or agreeing never opens the gate.

### P093.08  Lock the ads choice under 18   [SOL] [T1]
Goal:   Under 18, the personalised option cannot be chosen and is saved as off.
Read:   src/app/age.ts, src/app/consent.ts
Change: src/app/consent.ts, src/core/data/strings.ts, test/app/privacy.test.ts
Do:     1. Write the test "consent child: a young year forces adsPersonal false". 2. Use isAdult in setAds and in agree. 3. Hide the personalised option and show one plain line in its place. 4. Add that line as a string key in all three languages.
Check:  npm run test:one -- "consent child"
Expect: 1 pass, 0 fail
If stuck: Choosing yes first and then lowering the year must still end as no.

### P093.09  Drop optional events under 18   [ASTRA] [T1]
Goal:   With an under 19 birth year, tracking all fifteen events queues only error.
Read:   src/app/events.ts, design/events.json, src/app/age.ts
Change: test/app/privacy.test.ts, src/app/events.ts
Do:     1. Write the test "events child: only error is allowed under 18". 2. Call track with a child save once for every name in events.json, with valid properties. 3. Assert the queue holds only error, and repeat with no birth year. 4. Fix track in events.ts only if the test fails.
Check:  npm run test:one -- "events child"
Expect: 1 pass, 0 fail
If stuck: Filtering at send time would still store a child's activity in the queue.

### P093.10  Test the whole under-18 path   [SOL] [T1]
Goal:   One test takes a young player from consent to an ad request and an event.
Read:   src/app/consent.ts, src/app/events.ts, src/platform/ads-android.ts
Change: test/app/privacy.test.ts
Do:     1. Write the test "under18 path: non-personalised ads and no optional events". 2. Run agree with a birth year ten years ago and a fake ads plugin. 3. Run startAds with requestPersonal of that save and assert every load asked for non-personalised. 4. Assert that a mission_start event was not queued.
Check:  npm run test:one -- "under18 path"
Expect: 1 pass, 0 fail
If stuck: Passing the flag to the first load only misses later reloads.

### P093.11  Let Settings reopen the privacy choices   [SOL] [T1]
Goal:   The Settings privacy button opens consent in edit mode, where only the ads choice changes.
Read:   src/app/consent.ts, src/app/settings.ts, design/screens.json
Change: src/app/consent.ts, src/app/settings.ts, test/app/privacy.test.ts
Do:     1. Write the test "privacy settings: changing the ads choice keeps the birth year". 2. Make the privacy action return a push to consent, replacing the direct link there. 3. Add edit mode: saved year read only, back button, new ads choice saved at once. 4. Assert the push and that a child still cannot choose personalised.
Check:  npm run test:one -- "privacy settings"
Expect: 1 pass, 0 fail
If stuck: An editable year lets anyone turn a child profile into an adult one.

### P093.12  Write the English privacy and terms text   [SOL] [T5]
Goal:   design/legal.json holds a plain English privacy policy and terms of use that match the code.
Read:   docs/SAVE_FORMAT.md, docs/DATABASE.md, design/events.json
Change: design/legal.json
Do:     1. Create sections privacy and terms, each a list of headed paragraphs under the language en. 2. Name what is stored: sign-in id, player name, birth year, language, save, record scores, daily claims, events, ad data. 3. Cover why, the ad partner, children, keeping, deletion and contact. 4. Put CONTACT_EMAIL and OWNER_NAME as placeholders and lawyerReviewed as false.
Check:  LOOK: open design/legal.json and read the English privacy section.
Expect: it names all nine stored things, seven headed topics and two placeholders
If stuck: Write only what the code does; check the event list and save fields first.

### P093.13  Add the Hinglish and Hindi legal text   [SOL] [T5]
Goal:   Privacy and terms exist in all three languages with the same headings.
Read:   design/legal.json
Change: design/legal.json
Do:     1. Add hinglish and hi versions of both pages, section for section. 2. Keep the two placeholders, the section order and every fact the same as in the English text. 3. Use short everyday words. 4. Do not add any promise that the English text does not already make.
Check:  LOOK: open design/legal.json and compare the headings of the three languages.
Expect: Each page has the same number of headed topics in all three.
If stuck: A free translation can quietly change a legal fact, so translate one line at a time and compare each.

### P093.14  Build static pages from the legal text   [SOL] [T1]
Goal:   One script writes a plain web page for each language and document.
Read:   design/legal.json, tools/build.ts
Change: tools/legal.ts
Do:     1. Read design/legal.json and write out/legal/privacy-en.html, privacy-hinglish.html, privacy-hi.html and three terms files. 2. Use plain HTML with UTF-8, a phone viewport and no scripts or outside files. 3. Escape any angle brackets and ampersands in the text. 4. Print the six file names.
Check:  node tools/legal.ts
Expect: It prints six file names and exits with code 0.
If stuck: Without the UTF-8 tag the Hindi page shows broken letters in many phone browsers.

### P093.15  Fail when a language misses a section   [SOL] [T5]
Goal:   The pages script refuses to build if any language lacks a heading that English has.
Read:   tools/legal.ts, design/legal.json
Change: tools/legal.ts, design/legal.json
Do:     1. Compare the section ids of each language with English. 2. Exit 1 and name the page, language and missing id, and also fail on an empty paragraph. 3. Give every section an id in design/legal.json if it has none. 4. Remove one Hindi section for a trial run, see the failure, then restore it.
Check:  LOOK: remove one Hindi section, run node tools/legal.ts, see it name that section, then restore and run again.
Expect: first run names the missing id, second prints six files
If stuck: Comparing headings by text fails across languages, so compare ids.

### P093.16  Write how the pages get hosted   [SOL] [T5]
Goal:   docs/STORE_PAGES.md says which six pages go with the store listing and where their address is set.
Read:   tools/legal.ts, docs/RELEASE.md, design/links.json
Change: docs/STORE_PAGES.md
Do:     1. List the six built files and the address each needs. 2. Name privacy in design/links.json as the one value to change once the owner has an address. 3. State that publishing needs the owner's approval at the store listing phase. 4. Do not upload anything.
Check:  LOOK: open docs/STORE_PAGES.md.
Expect: it lists six pages, one value to change and the approval step
If stuck: A policy link that returns not found gets the store listing rejected.

### P093.17  Draft the collected data answers   [SOL] [T1]
Goal:   docs/DATA_SAFETY.md has a full row for every stored server table, the player name, birth year and advertising id.
Read:   server/schema.sql, docs/SAVE_FORMAT.md, docs/ADS.md
Change: docs/DATA_SAFETY.md, test/app/privacy.test.ts
Do:     1. Write the test "data safety: every stored kind has a full row" reading both files. 2. Require rows for players, saves, scores, daily_claims, events, player name, birth year, language, sign-in id, advertising id. 3. Make the table: data kind, collected by, purpose, optional or required, leaves phone. 4. Take ad plugin facts from its published disclosure, record the link, and write UNSURE where unsure.
Check:  npm run test:one -- "data safety: every stored kind has a full row"
Expect: 1 pass, 0 fail
If stuck: The ads plugin collects device data even though game code never touches it.

### P093.18  Draft the sharing and deletion answers   [SOL] [T5]
Goal:   The draft answers the store's questions on sharing, encryption and deletion.
Read:   docs/DATA_SAFETY.md, docs/DATABASE.md
Change: docs/DATA_SAFETY.md
Do:     1. Answer: what is shared and with whom, is it encrypted in transit, can the user delete it. 2. Point each answer to the file or setting that makes it true. 3. Mark the whole document DRAFT, for the owner to file.
Check:  LOOK: open docs/DATA_SAFETY.md and read the last section.
Expect: Three answers each have a pointer, and the top says DRAFT.
If stuck: Answering that nothing is shared is wrong when an ad network receives identifiers.

### P093.19  Wipe all local data on request   [ASTRA] [T1]
Goal:   One function removes every app storage key from both the new and the old store.
Read:   src/app/save.ts, src/platform/storage.ts, src/platform/migrate-storage.ts
Change: src/app/delete.ts, test/app/privacy.test.ts
Do:     1. Write the test "delete local: every known key is gone afterwards". 2. List the keys sher-choti-save-v1, sher-choti-save-v1-bak, sher-choti-boards-v1, sher-choti-auth and sher-choti-config-v1. 3. Add deleteLocal(stores) removing each from every store given. 4. Return a fresh newSave and assert all five are gone from both.
Check:  npm run test:one -- "delete local"
Expect: 1 pass, 0 fail
If stuck: An old localStorage copy left behind gets migrated back on the next launch.

### P093.20  Delete on the server, then on the phone   [ASTRA] [T1]
Goal:   A signed-in player's server rows are removed first, and local data goes only after that succeeds.
Read:   src/app/delete.ts, src/app/signin.ts
Change: src/app/delete.ts, test/app/privacy.test.ts
Do:     1. Write the test "delete flow: a server failure keeps local data". 2. Add deleteAll that calls the existing deleteMyData from signin.ts when playerId is set. 3. On failure return kind retry and leave both stores unchanged. 4. Then call deleteLocal; skip the server for a player who never signed in.
Check:  npm run test:one -- "delete flow"
Expect: 1 pass, 0 fail
If stuck: Wiping the phone first loses the id needed to delete the server rows.

### P093.21  Ask twice and report the result   [SOL] [T5]
Goal:   Two taps on delete wipe the data, and the page restarts at the tribute and then consent.
Read:   src/app/delete.ts, src/app/settings.ts, src/web/main.ts
Change: src/app/settings.ts, src/web/main.ts
Do:     1. Keep the phase 85 delete button and its two-tap confirm. 2. Make it call deleteAll instead of deleteMyData. 3. On done reload the page so nothing in memory is saved again. 4. On retry show the existing needs internet line.
Check:  LOOK: run npm run build, open out/sher-choti.html, tap delete twice in Settings.
Expect: the game returns to the tribute and then asks for the birth year
If stuck: A later autosave can rewrite the old save unless memory is reset too.

### P093.22  Test the manifest permissions by parsing it   [SOL] [T1]
Goal:   A test reads the Android manifest and fails on contact, location, camera or microphone permissions.
Read:   android/app/src/main/AndroidManifest.xml
Change: test/app/manifest.test.ts
Do:     1. Write the test "manifest: no contact, location, camera or microphone permission". 2. Read the file and collect every uses-permission name. 3. Fail on names containing CONTACTS, LOCATION, CAMERA, RECORD_AUDIO or GET_ACCOUNTS. 4. Also assert the parser finds the internet permission, so it is not blind.
Check:  npm run test:one -- "manifest: no contact"
Expect: 1 pass, 0 fail
If stuck: A commented-out permission line must not count, so strip XML comments first.

### P093.23  Check the merged manifest of the build   [ASTRA] [T5]
Goal:   The permissions in the built APK, including those added by plugins, contain none of the banned ones.
Read:   test/app/manifest.test.ts, docs/DATA_SAFETY.md
Change: android/app/src/main/AndroidManifest.xml, docs/DATA_SAFETY.md
Do:     1. Build the debug APK and open the merged manifest under android/app/build. 2. List every permission in docs/DATA_SAFETY.md with the reason for each. 3. Remove any banned one with a tools:node remove line. 4. Stop and report if a plugin needs a banned permission.
Check:  LOOK: open the merged manifest and the permissions section of docs/DATA_SAFETY.md side by side.
Expect: every uses-permission in the manifest has a reason listed and none is banned
If stuck: The source manifest looks clean while a plugin quietly adds permissions at build time.

### P093.24  Block release until a lawyer has reviewed   [SOL] [T5]
Goal:   A release pages build fails while the lawyer review flag is false or a placeholder remains.
Read:   tools/legal.ts, design/legal.json
Change: tools/legal.ts, docs/STORE_PAGES.md
Do:     1. Add a --release option to tools/legal.ts. 2. Exit 1 if lawyerReviewed is false or CONTACT_EMAIL or OWNER_NAME remains. 3. Note in docs/STORE_PAGES.md that only the owner sets the flag, after a real review. 4. Leave the flag false.
Check:  LOOK: run node tools/legal.ts --release; it fails and names the review flag and both placeholders.
Expect: a non-zero exit naming lawyerReviewed, CONTACT_EMAIL and OWNER_NAME
If stuck: The builder must never set the flag to true to make a check pass.

### P093.25  Phase gate: converge and tick the success list   [SOL] [T2]
Goal:   Every success line of phase 93 points at code or a test, and the phase is marked Converged.
Read:   specs/P093/spec.md, docs/POCKET_PROTOCOL.md, AGENTS.md
Change: specs/P093/tasks.md
Do:     1. Walk each success line in specs/P093/spec.md and name the test, file or owner answer behind it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test, file or owner answer behind it is missing work, not a pass.
