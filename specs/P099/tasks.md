# P099 Store listing, rating and the lawyer: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P099.01 [SOL] [T5] Write the note for the lawyer
- [ ] P099.02 [YOU] [T5] Get the lawyer's three answers
- [ ] P099.03 [SOL] [T5] Apply what the lawyer said
- [ ] P099.04 [SOL] [T1] Build the listing length and name check
- [ ] P099.05 [SOL] [T5] Write the English store listing
- [ ] P099.06 [SOL] [T5] Write the Hinglish store listing
- [ ] P099.07 [SOL] [T5] Write the Hindi store listing
- [ ] P099.08 [SOL] [T5] Choose the eight screenshots
- [ ] P099.09 [SOL] [T2] Make the store screenshot mode
- [ ] P099.10 [SOL] [T5] Look at all eight screenshots
- [ ] P099.11 [SOL] [T2] Draw the feature graphic
- [ ] P099.12 [SOL] [T5] Look at the feature graphic
- [ ] P099.13 [SOL] [T5] Draft the age-rating answers
- [ ] P099.14 [SOL] [T5] Draft the data safety form
- [ ] P099.15 [SOL] [T5] Draft the content declarations
- [ ] P099.16 [SOL] [T5] Draft the ads declaration
- [ ] P099.17 [SOL] [T5] Set the target audience
- [ ] P099.18 [YOU] [T5] Record the contact email
- [ ] P099.19 [YOU] [T5] Check the privacy policy address
- [ ] P099.20 [YOU] [T5] Fix the app id for good
- [ ] P099.21 [SOL] [T5] Review listing against sensitive events policy
- [ ] P099.22 [SOL] [T5] Review listing against violence policy
- [ ] P099.23 [SOL] [T5] Check all three listings tell the same facts
- [ ] P099.24 [YOU] [T5] Get the owner's approval of the listing
- [ ] P099.25 [SOL] [T2] Phase gate: converge phase 99

### P099.01  Write the note for the lawyer   [SOL] [T5]
Goal:   A two-page note gives the lawyer the three questions and what they need to answer them.
Read:   docs/IZZAT.md, src/core/data/strings.ts
Change: docs/store/lawyer.md
Do:     1. Describe the game in ten lines: invented setting, armed targets only, blood switch, ads. 2. Ask one: is our Tiranga use in game and store pictures allowed under the flag code and law? 3. Ask two: do we need clearance or a disclaimer for soldiers, the word Fauji and uniforms without insignia? 4. Ask three: is a story readers may link to recent events safe with ads, and what disclaimer?
Check:  LOOK: open docs/store/lawyer.md and see the description and exactly three numbered questions.
Expect: a short note with three questions
If stuck: Do not answer the questions yourself; this is not legal advice.

### P099.02  Get the lawyer's three answers   [YOU] [T5]
Goal:   The lawyer's written answers to all three questions are saved in the project.
Read:   docs/store/lawyer.md, design/legal.json
Change: docs/store/lawyer.md
Do:     1. Kaho: "Ye note, khel ke chaar-paanch screenshot, aur privacy aur terms wale pages vakeel ko bhejo." 2. Kaho: "Teeno sawaal ka likhit jawab maango, disclaimer chahiye to exact shabd, aur kya hatana zaroori hai." 3. Kaho: "Jawab yahan paste karo. Privacy aur terms theek bole to likho 'legal pages approve'." 4. Copy the answers and that line under each question without summarising them.
Check:  YOU: he pastes the lawyer's three written answers, and writes whether "legal pages approve".
Expect: three pasted answers under three questions, and the legal pages line
If stuck: A friend's opinion or a chatbot's answer does not count as the lawyer's.

### P099.03  Apply what the lawyer said   [SOL] [T5]
Goal:   Each lawyer answer is marked done or has a task line, and asked wording is in three languages.
Read:   docs/store/lawyer.md, src/core/data/strings.ts
Change: src/core/data/strings.ts, docs/store/lawyer.md, specs/P099/tasks.md
Do:     1. Turn each answer into actions: none, text change, picture change or code change. 2. Add asked disclaimer wording as a string in three languages, then run npm run typecheck. 3. Mark each action done, or add a task line for picture and code changes. 4. Stop and tell the owner if an answer says not to publish something.
Check:  LOOK: open docs/store/lawyer.md beside specs/P099/tasks.md.
Expect: every answer has actions marked done, none, or pointing to a task line
If stuck: Use the lawyer's disclaimer words exactly; translations need the owner's approval.

### P099.04  Build the listing length and name check   [SOL] [T1]
Goal:   A tool fails any listing that is too long or uses a denied word.
Read:   tools/content-scan.ts, docs/DENY_WORDS.txt
Change: tools/store-check.ts, test/app/store.test.ts
Do:     1. Write the test "store: a title over 30 characters fails", with more "store:" tests for short, full and a denied word. 2. Read files with three headings: title, short, full. 3. Limits: title 30, short description 80, full description 4000 characters. 4. With no file argument, check all three languages exist and match the deny list.
Check:  npm run test:one -- "store:"
Expect: all store tests pass, 0 fail
If stuck: Count characters as the reader sees them, not bytes; Hindi differs.

### P099.05  Write the English store listing   [SOL] [T5]
Goal:   The English title, short and full description are written and pass the length and name checks.
Read:   docs/IZZAT.md, tools/store-check.ts
Change: docs/store/listing_en.md
Do:     1. Write title, short and full description under the three headings the tool reads. 2. List only real features: 20 missions, endless mode, saathi, works offline. 3. Name no real event, place, person, unit or organisation, and promise nothing the game lacks. 4. Say plainly that it has ads and shows enemy blood, with a switch to turn it off.
Check:  node tools/store-check.ts docs/store/listing_en.md
Expect: English listing passes length and name checks
If stuck: No words like number one, best or free offer in the title.

### P099.06  Write the Hinglish store listing   [SOL] [T5]
Goal:   The Hinglish title, short and full description are written and pass the length and name checks.
Read:   docs/store/listing_en.md, tools/store-check.ts
Change: docs/store/listing_hinglish.md
Do:     1. Write title, short and full description under the three headings the tool reads. 2. Write natural Hinglish in Roman letters; it will sit in the English (India) listing slot. 3. Name no real event, place, person, unit or organisation, and promise nothing the game lacks. 4. Say plainly that it has ads and shows enemy blood, with a switch to turn it off.
Check:  node tools/store-check.ts docs/store/listing_hinglish.md
Expect: Hinglish listing passes length and name checks
If stuck: The store has no Hinglish language, so it goes under English (India).

### P099.07  Write the Hindi store listing   [SOL] [T5]
Goal:   The Hindi title, short and full description are written and pass the length and name checks.
Read:   docs/store/listing_en.md, tools/store-check.ts
Change: docs/store/listing_hi.md
Do:     1. Write title, short and full description under the three headings the tool reads. 2. Write simple spoken Hindi in Devanagari, saying the same things as the English one. 3. Name no real event, place, person, unit or organisation, and promise nothing the game lacks. 4. Say plainly that it has ads and shows enemy blood, with a switch to turn it off.
Check:  node tools/store-check.ts docs/store/listing_hi.md
Expect: Hindi listing passes length and name checks
If stuck: Do not translate word for word; keep sentences short.

### P099.08  Choose the eight screenshots   [SOL] [T5]
Goal:   Eight moments are chosen, each showing something the game really does.
Read:   tools/shots.ts, design/screens.json
Change: docs/store/shots.md
Do:     1. List eight: fight, level-up cards, boss, night, saathi, climb, mission list, shop. 2. For each note mission, moment in the run and one caption in three languages. 3. Avoid heavy blood in all eight. 4. Leave out the tribute screen and the opening story. 5. Note which rows need a menu screen instead of a moment from a fight.
Check:  LOOK: open docs/store/shots.md and see eight rows, each with mission, moment and three captions.
Expect: eight rows
If stuck: Store pictures are seen by everyone, so keep them gentler than the game.

### P099.09  Make the store screenshot mode   [SOL] [T2]
Goal:   One command writes eight upright 1080 by 1920 pictures from the game's own drawing code.
Read:   docs/store/shots.md, tools/shots.ts, src/app/drawScreen.ts
Change: tools/shots.ts
Do:     1. Add a store mode that follows the eight rows and writes to out/store. 2. Draw at 720 by 1280, scale up by one and a half, and print each file's size. 3. Draw menu rows from the screen lists and add each English caption in a top band. 4. Turn blood off, and keep the existing shots modes working.
Check:  node tools/shots.ts store
Expect: eight files in out/store, each printed as 1080 by 1920
If stuck: Captions must not cover the soldier or the health bar.

### P099.10  Look at all eight screenshots   [SOL] [T5]
Goal:   Eight pictures are readable, truthful and free of anything on the izzat list.
Read:   docs/IZZAT.md
Change: tools/shots.ts, docs/store/shots.md
Do:     1. Open every file in out/store. 2. Check captions fit, nothing is cut and each shows what its row says. 3. Check the flag, enemies and our soldiers against the ten rules. 4. Move the moment in the tool for any dull or crowded picture.
Check:  LOOK: open out/store and see eight clear pictures with readable captions and no blood.
Expect: eight pictures pass
If stuck: Judge them at thumbnail size on a small screen, which is how most people see them first.

### P099.11  Draw the feature graphic   [SOL] [T2]
Goal:   A 1024 by 500 banner is drawn by code with the game's name and soldier.
Read:   tools/shots.ts, src/render/draw.ts
Change: tools/shots.ts
Do:     1. Add a feature mode that writes out/store/feature.png at exactly 1024 by 500. 2. Show the title, the soldier, a snow ridge and a few enemies. 3. Keep words and faces away from the edges. 4. Use no flag on the banner unless the lawyer's written answer clearly allows it in store pictures. 5. Keep the older picture modes unchanged.
Check:  node tools/shots.ts feature
Expect: out/store/feature.png written
If stuck: The store may lay a play button over the centre.

### P099.12  Look at the feature graphic   [SOL] [T5]
Goal:   The banner reads well small and breaks no rule.
Read:   docs/store/lawyer.md, docs/IZZAT.md
Change: tools/shots.ts
Do:     1. Open out/store/feature.png at full size and at a quarter size. 2. Check the name is readable at quarter size and spelled as in the listing. 3. Check it against the lawyer's answers and the ten rules. 4. Fix spacing or contrast in the tool and redraw if needed.
Check:  LOOK: open out/store/feature.png at quarter size and read the game's name without effort.
Expect: the name is readable and nothing is cut
If stuck: Thin outlines and small words vanish when the banner is shrunk on a phone screen.

### P099.13  Draft the age-rating answers   [SOL] [T5]
Goal:   Every age-rating question has a truthful drafted answer.
Read:   docs/IZZAT.md
Change: docs/store/forms.md
Do:     1. Add a heading "Age rating" to docs/store/forms.md. 2. Answer violence yes, blood yes, military setting yes, realistic gore no. 3. Answer ads yes, and gambling, chat, user content, sex, drugs and bad language no. 4. Note that the blood switch does not change the answer. 5. Ask nothing of the owner here; approval comes at the end of the phase.
Check:  LOOK: open docs/store/forms.md and see under "Age rating" a yes or no beside each topic.
Expect: answers ready to copy, blood yes
If stuck: Answer for the game with blood on, its strongest state.

### P099.14  Draft the data safety form   [SOL] [T5]
Goal:   The data safety answers list every row of docs/DATA_SAFETY.md, with purpose and deletion.
Read:   docs/DATA_SAFETY.md, design/events.json
Change: docs/store/forms.md
Do:     1. Add a heading "Data safety" to docs/store/forms.md. 2. Copy every data kind from docs/DATA_SAFETY.md, including player name, record scores and daily claims. 3. Recheck the ad tool rows against the maker's current disclosure page. 4. Mark for each: why, optional or not, encrypted in transit, and how deletion is asked.
Check:  LOOK: open the "Data safety" heading beside docs/DATA_SAFETY.md.
Expect: every data kind in one appears in the other, with purpose and deletion
If stuck: No email is collected by us, but the ad tool still collects device data.

### P099.15  Draft the content declarations   [SOL] [T5]
Goal:   Each declaration on the app content page has a drafted answer.
Read:   docs/RELEASE.md
Change: docs/store/forms.md
Do:     1. Add a heading "Declarations" to docs/store/forms.md. 2. List government, financial, health and news app questions, each answered no. 3. State that no sign-in is needed to review the whole game. 4. State the game is not made by or for any government or armed force. 5. Mark any line you are unsure of with "owner to confirm".
Check:  LOOK: open docs/store/forms.md and see under "Declarations" an answer for every declaration.
Expect: every line answered
If stuck: The store console may show new declarations; add whatever it shows.

### P099.16  Draft the ads declaration   [SOL] [T5]
Goal:   The ads answer matches how ads really behave.
Read:   docs/IZZAT.md, design/shop.json
Change: docs/store/forms.md
Do:     1. Add a heading "Ads" to docs/store/forms.md. 2. Answer that the app contains ads. 3. Describe full-screen ads between missions and optional rewarded ads for revive and double coins. 4. State no ad appears during a fight or over the tribute, and no ad makes the soldier stronger beyond revive. 5. Check the code's ad rules function agrees with what you wrote, and report any difference.
Check:  LOOK: open docs/store/forms.md and see under "Ads" ads yes and both ad kinds described.
Expect: a short accurate statement
If stuck: A revive is a second chance, so describe it honestly.

### P099.17  Set the target audience   [SOL] [T5]
Goal:   The audience answer excludes children and matches the game's age screen.
Read:   docs/store/lawyer.md
Change: docs/store/forms.md
Do:     1. Add a heading "Target audience" to docs/store/forms.md. 2. Tick 13 to 15, 16 to 17 and 18 and over; tick no group under 13. 3. Answer that the listing is not designed to appeal to children. 4. Check players under 18 get non-personalised ads and no optional events, as built earlier. 5. Write one line on why blood and ads make this unsuitable for young children.
Check:  LOOK: open docs/store/forms.md and see under "Target audience" no age group under 13 ticked.
Expect: audience 13 and over
If stuck: Indian law treats under 18 as a child; raise it if the lawyer did.

### P099.18  Record the contact email   [YOU] [T5]
Goal:   The owner's public support email and name are in the store answers and the legal text.
Read:   design/legal.json, docs/store/forms.md
Change: docs/store/forms.md, design/legal.json
Do:     1. Kaho: "Store par sabko dikhne wala email kaunsa ho? Behtar hai game ke liye naya email." 2. Kaho: "Privacy page par owner ya company ka kaunsa naam likhna hai?" 3. Write only what he gives under "Contact" in forms.md. 4. Replace CONTACT_EMAIL and OWNER_NAME in every language of design/legal.json.
Check:  YOU: he sends the public email and the name to show.
Expect: both appear in forms.md and legal.json, with no placeholder left
If stuck: Never pick up an email from git settings or other files.

### P099.19  Check the privacy policy address   [YOU] [T5]
Goal:   The privacy and terms pages are live at a public address that the game and forms use.
Read:   docs/store/forms.md, design/links.json, docs/store/lawyer.md
Change: docs/store/forms.md, design/links.json, design/legal.json
Do:     1. Only if he wrote "legal pages approve", set lawyerReviewed true; then run node tools/legal.ts --release. 2. Kaho: "out/legal ki chhe files apni website par daalo, aur unka folder address yahan paste karo." 3. Open each page without sign-in, compare data types with the data safety table, and note mismatches. 4. Put the folder address in links.json privacy and under "Privacy URL" in forms.md.
Check:  YOU: he pastes the public folder address where the six pages open.
Expect: the pages open without sign-in and forms.md says they match
If stuck: With no lawyer approval, stop here; never set the flag to pass a check.

### P099.20  Fix the app id for good   [YOU] [T5]
Goal:   The config and Android build file hold the app id the owner has confirmed for good.
Read:   capacitor.config.ts, docs/store/forms.md
Change: capacitor.config.ts, android/app/build.gradle, docs/store/forms.md
Do:     1. Kaho: "App ID publish ke baad kabhi nahi badlega. Jo maine dikhaya wahi ID dobara likh kar bhejo." 2. Set exactly that id in the Capacitor config and the Android build file. 3. Run npx cap sync android, then node tools/android-check.ts. 4. Record the final id under "App id" in forms.md.
Check:  YOU: he types the final app id back to you exactly.
Expect: his id matches both files and android-check passes
If stuck: Without his confirmation, leave the files unchanged.

### P099.21  Review listing against sensitive events policy   [SOL] [T5]
Goal:   A written review says whether anything exploits a recent tragedy or conflict.
Read:   docs/store/listing_en.md, docs/IZZAT.md, src/core/data/strings.ts
Change: docs/store/policy_review.md
Do:     1. Read the store's current sensitive events policy page and write its date. 2. Read the listing text and every story.* and mN.brief string in src/core/data/strings.ts, and list them by key in the review. 3. Write each risk with its key or file and a proposed change; write "none found" only after the list. 4. If the policy page cannot be opened, ask the owner to paste it.
Check:  LOOK: open docs/store/policy_review.md; it lists every story and brief key that was read, has a sensitive events section, a verdict and a date.
Expect: A dated verdict, with the list of keys read and any risks.
If stuck: A story that hints at a real attack is the biggest risk; say so plainly.

### P099.22  Review listing against violence policy   [SOL] [T5]
Goal:   policy_review.md has a violence verdict and the exact listing lines to change, per language.
Read:   docs/store/listing_en.md, docs/store/listing_hinglish.md, docs/store/listing_hi.md
Change: docs/store/policy_review.md
Do:     1. Read the current violence policy page and write its date. 2. Check all three listings and pictures for gore, violence against civilians, or praise of harming any group. 3. Write a verdict and each line that glorifies killing, with its replacement. 4. Edit no listing here; the next pocket applies them.
Check:  LOOK: open docs/store/policy_review.md and find the violence section.
Expect: a verdict, a date and a replacement for every risky line
If stuck: Kill counts as a selling line read worse than defending a post.

### P099.23  Check all three listings tell the same facts   [SOL] [T5]
Goal:   The three listings make the same claims, carry the policy fixes and pass the checks.
Read:   docs/store/policy_review.md, docs/store/listing_hinglish.md, docs/store/listing_hi.md
Change: docs/store/listing_en.md, docs/store/listing_hinglish.md, docs/store/listing_hi.md
Do:     1. Apply every listing fix named in policy_review.md to all three files. 2. Compare them claim by claim: missions, offline play, blood, ads and languages. 3. Remove unsupported claims and add any missing blood or ads sentence. 4. Run node tools/store-check.ts and node tools/content-scan.ts.
Check:  LOOK: run node tools/store-check.ts, then read the three listings side by side.
Expect: checks pass, claims match, and every policy fix is applied
If stuck: A translated claim can drift, such as ad-free or online play.

### P099.24  Get the owner's approval of the listing   [YOU] [T5]
Goal:   The owner has read all text and pictures and said yes.
Read:   docs/store/policy_review.md, docs/store/listing_hinglish.md
Change: docs/store/approval.md
Do:     1. Kaho: "Teeno bhasha ka title aur vivran padho, out/store ki 8 photo aur banner dekho." 2. Kaho: "docs/store/forms.md ke jawab aur policy_review.md ke risk bhi padh lo." 3. Kaho: "Sab theek ho to likho 'haan, approve'. Kuch badalna ho to line me batao." 4. Record the answer and date in approval.md.
Check:  YOU: the owner writes "haan, approve" for the text, pictures and form answers.
Expect: approval recorded with date
If stuck: A change after approval needs a fresh yes.

### P099.25  Phase gate: converge phase 99   [SOL] [T2]
Goal:   Every success line in the spec points at a real file or test, and missing work is written down as new pockets.
Read:   specs/P099/spec.md, docs/POCKET_PROTOCOL.md, AGENTS.md
Change: specs/P099/tasks.md
Do:     1. Walk each success line in specs/P099/spec.md and name the test, file or owner answer behind it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test, file or owner answer behind it is missing work, not a pass.
