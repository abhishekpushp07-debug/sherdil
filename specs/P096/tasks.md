# P096 People play: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [ ] P096.01 [SOL] [T5] Lay out the twenty answer forms
- [ ] P096.02 [SOL] [T5] Write the play-session steps in Hinglish
- [ ] P096.03 [YOU] [T5] Play missions 1 to 4 and answer
- [ ] P096.04 [YOU] [T5] Play missions 5 to 8 and answer
- [ ] P096.05 [YOU] [T5] Play missions 9 to 12 and answer
- [ ] P096.06 [YOU] [T5] Play missions 13 to 16 and answer
- [ ] P096.07 [YOU] [T5] Play missions 17 to 20 and answer
- [ ] P096.08 [SOL] [T5] Check all twenty forms are complete
- [ ] P096.09 [SOL] [T5] Make the watcher note sheet
- [ ] P096.10 [YOU] [T5] Watch Player A on missions 1 to 5
- [ ] P096.11 [YOU] [T5] Watch Player B on missions 1 to 5
- [ ] P096.12 [YOU] [T5] Watch Player C on missions 1 to 5
- [ ] P096.13 [YOU] [T5] Watch Player D on missions 1 to 5
- [ ] P096.14 [SOL] [T5] Turn forms 1 to 5 into findings
- [ ] P096.15 [SOL] [T5] Turn forms 6 to 10 into findings
- [ ] P096.16 [SOL] [T5] Turn forms 11 to 15 into findings
- [ ] P096.17 [SOL] [T5] Turn forms 16 to 20 into findings
- [ ] P096.18 [SOL] [T5] Add the four watched players to findings
- [ ] P096.19 [SOL] [T5] Merge findings that say the same thing
- [ ] P096.20 [SOL] [T5] Propose knobs for missions 1 to 10
- [ ] P096.21 [SOL] [T5] Propose knobs for missions 11 to 20
- [ ] P096.22 [SOL] [T5] Rank findings by how many people
- [ ] P096.23 [SOL] [T5] Fix only the typos people reported
- [ ] P096.24 [YOU] [T5] Decide the top fifteen changes together
- [ ] P096.25 [SOL] [T2] Phase gate: converge phase 96

### P096.01  Lay out the twenty answer forms   [SOL] [T5]
Goal:   One file holds twenty empty forms, one per mission, with the same six questions as the Game Bible.
Read:   src/core/data/missions.ts
Change: specs/P096/forms.md
Do:     1. Create one heading per mission, 1 to 20, using each mission's name from the mission list. 2. Under each put: tries to first win, what killed most, best moment, what was unclear. 3. Add two more lines to each: too easy, fine or too hard; stars earned. 4. Leave every answer blank and add no other questions.
Check:  LOOK: open specs/P096/forms.md and count twenty mission headings, each with six blank answer lines.
Expect: twenty headings, six blank lines under each
If stuck: Do not open the PDFs; the six questions are all listed in this pocket.

### P096.02  Write the play-session steps in Hinglish   [SOL] [T5]
Goal:   A one-page Hinglish sheet tells the owner how to play, restart fresh and report answers.
Read:   docs/SAVE_FORMAT.md
Change: specs/P096/play_steps.md
Do:     1. Write numbered Hinglish steps: open the game on the phone, play one mission three times, answer six questions. 2. Say he should answer right after playing, in his own words, short lines are fine. 3. Say locked missions need the earlier mission won, and to write down where he got stuck. 4. Say a mission he cannot win still gets a filled form, with that fact written.
Check:  LOOK: open specs/P096/play_steps.md and see numbered Hinglish steps that fit on one screen or two.
Expect: a short numbered list in Hinglish
If stuck: A long guide will not be read; keep it under twelve steps.

### P096.03  Play missions 1 to 4 and answer   [YOU] [T5]
Goal:   The owner has played missions 1 to 4 on the phone and their four forms are filled in.
Read:   specs/P096/play_steps.md
Change: specs/P096/forms.md
Do:     1. Run node tools/apk.ts and adb install -r first, so he plays the newest build. 2. Kaho: "Phone par game kholo, 'Missions' dabao, mission 1 se 4 tak har ek teen baar khelo." 3. Kaho: "Har mission ke baad chhe jawab bhejo: kitni baar me 'Jeet', kisne maara, mazedaar pal, kya samajh nahi aaya, aasaan ya mushkil, kitne taare." 4. Copy his answers word for word into the four matching forms.
Check:  YOU: he sends the six answers in chat for each of missions 1, 2, 3 and 4.
Expect: four forms filled with his words, matching the chat message
If stuck: Do not tidy or guess his answers; a blank stays blank and you ask once.

### P096.04  Play missions 5 to 8 and answer   [YOU] [T5]
Goal:   The owner has played missions 5 to 8 on the phone and their four forms are filled in.
Read:   specs/P096/play_steps.md
Change: specs/P096/forms.md
Do:     1. Kaho: "Phone par game kholo, 'Missions' dabao, mission 5 se 8 tak har ek teen baar khelo." 2. Kaho: "Har mission ke baad chhe sawaal ka jawab likh kar bhejo: kitni baar me 'Jeet', kis se mare, mazedaar pal." 3. Kaho: "Ye bhi likho: kya samajh nahi aaya, aasaan ya mushkil, kitne taare mile. Lock dikhe to batao." 4. Copy his answers word for word into the four matching forms.
Check:  YOU: he sends the six answers in chat for each of missions 5, 6, 7 and 8.
Expect: four forms filled with his words, matching the chat message
If stuck: Do not tidy or guess his answers; a blank stays blank and you ask once.

### P096.05  Play missions 9 to 12 and answer   [YOU] [T5]
Goal:   The owner has played missions 9 to 12 on the phone and their four forms are filled in.
Read:   specs/P096/play_steps.md
Change: specs/P096/forms.md
Do:     1. Kaho: "Phone par game kholo, 'Missions' dabao, mission 9 se 12 tak har ek teen baar khelo." 2. Kaho: "Har mission ke baad chhe sawaal ka jawab likh kar bhejo: kitni baar me 'Jeet', kis se mare, mazedaar pal." 3. Kaho: "Ye bhi likho: kya samajh nahi aaya, aasaan ya mushkil, kitne taare mile. Lock dikhe to batao." 4. Copy his answers word for word into the four matching forms.
Check:  YOU: he sends the six answers in chat for each of missions 9, 10, 11 and 12.
Expect: four forms filled with his words, matching the chat message
If stuck: Do not tidy or guess his answers; a blank stays blank and you ask once.

### P096.06  Play missions 13 to 16 and answer   [YOU] [T5]
Goal:   The owner has played missions 13 to 16 on the phone and their four forms are filled in.
Read:   specs/P096/play_steps.md
Change: specs/P096/forms.md
Do:     1. Kaho: "Phone par game kholo, 'Missions' dabao, mission 13 se 16 tak har ek teen baar khelo." 2. Kaho: "Har mission ke baad chhe sawaal ka jawab likh kar bhejo: kitni baar me 'Jeet', kis se mare, mazedaar pal." 3. Kaho: "Ye bhi likho: kya samajh nahi aaya, aasaan ya mushkil, kitne taare mile. Lock dikhe to batao." 4. Copy his answers word for word into the four matching forms.
Check:  YOU: he sends the six answers in chat for each of missions 13, 14, 15 and 16.
Expect: four forms filled with his words, matching the chat message
If stuck: Do not tidy or guess his answers; a blank stays blank and you ask once.

### P096.07  Play missions 17 to 20 and answer   [YOU] [T5]
Goal:   The owner has played missions 17 to 20 on the phone and their four forms are filled in.
Read:   specs/P096/play_steps.md
Change: specs/P096/forms.md
Do:     1. Kaho: "Phone par game kholo, 'Missions' dabao, mission 17 se 20 tak har ek teen baar khelo." 2. Kaho: "Har mission ke baad chhe sawaal ka jawab likh kar bhejo: kitni baar me 'Jeet', kis se mare, mazedaar pal." 3. Kaho: "Ye bhi likho: kya samajh nahi aaya, aasaan ya mushkil, kitne taare mile. Lock dikhe to batao." 4. Copy his answers word for word into the four matching forms.
Check:  YOU: he sends the six answers in chat for each of missions 17, 18, 19 and 20.
Expect: four forms filled with his words, matching the chat message
If stuck: Do not tidy or guess his answers; a blank stays blank and you ask once.

### P096.08  Check all twenty forms are complete   [SOL] [T5]
Goal:   Every one of the 120 answer lines is filled or marked as not answered.
Read:   specs/P096/forms.md
Change: specs/P096/forms.md
Do:     1. Count the blank answer lines in each of the twenty forms. 2. List the blank ones to the owner in one short Hinglish message and ask once. 3. Write his reply into the forms, and write "not answered" where he has none. 4. Add a top line saying how many missions he could not win.
Check:  LOOK: open specs/P096/forms.md and see no empty answer line and one summary line at the top.
Expect: no blank lines and a count of unwon missions
If stuck: Never fill a gap from the bot's numbers; this file is only what a person said.

### P096.09  Make the watcher note sheet   [SOL] [T5]
Goal:   A sheet for four players and missions 1 to 5 is ready, with a silent-watching rule on top.
Read:   -
Change: specs/P096/watch.md
Do:     1. Make four sections named Player A, B, C and D; never record a real name, age or phone. 2. Give each section missions 1 to 5 with: won or not, tries, where stuck, what they said. 3. Write the rule on top in Hinglish: phone do, chup raho, madad mat karo. 4. Add one line for each player: plays phone games often, sometimes or never.
Check:  LOOK: open specs/P096/watch.md and see the rule on top and four sections of five missions.
Expect: four player sections with five mission rows each
If stuck: Extra fields make the owner skip the sheet; keep only the ones listed.

### P096.10  Watch Player A on missions 1 to 5   [YOU] [T5]
Goal:   Player A has played missions 1 to 5 without help and the notes are in the sheet.
Read:   specs/P096/watch.md
Change: specs/P096/watch.md
Do:     1. Kaho: "Ek naye insaan ko phone do, unse kahiye 'Shuru karo', phir bilkul chup raho. Madad mat karo." 2. Kaho: "Mission 1 se 5 tak dekho: kahan atke, kitni baar 'Haar' aaya, kya bola, kab band karna chaha." 3. Kaho: "Naam mat likhna. Agar beech me chhod de, wahi likh do ki kis mission par chhoda." 4. Copy the owner's notes into the Player A section without rewording them.
Check:  YOU: the owner sends notes for Player A on missions 1 to 5, or the mission where they stopped.
Expect: the Player A section is filled
If stuck: A helped run is not evidence; if the owner explained something, write that next to the note.

### P096.11  Watch Player B on missions 1 to 5   [YOU] [T5]
Goal:   Player B has played missions 1 to 5 without help and the notes are in the sheet.
Read:   specs/P096/watch.md
Change: specs/P096/watch.md
Do:     1. Kaho: "Ek naye insaan ko phone do, unse kahiye 'Shuru karo', phir bilkul chup raho. Madad mat karo." 2. Kaho: "Mission 1 se 5 tak dekho: kahan atke, kitni baar 'Haar' aaya, kya bola, kab band karna chaha." 3. Kaho: "Naam mat likhna. Agar beech me chhod de, wahi likh do ki kis mission par chhoda." 4. Copy the owner's notes into the Player B section without rewording them.
Check:  YOU: the owner sends notes for Player B on missions 1 to 5, or the mission where they stopped.
Expect: the Player B section is filled
If stuck: A helped run is not evidence; if the owner explained something, write that next to the note.

### P096.12  Watch Player C on missions 1 to 5   [YOU] [T5]
Goal:   Player C has played missions 1 to 5 without help and the notes are in the sheet.
Read:   specs/P096/watch.md
Change: specs/P096/watch.md
Do:     1. Kaho: "Ek naye insaan ko phone do, unse kahiye 'Shuru karo', phir bilkul chup raho. Madad mat karo." 2. Kaho: "Mission 1 se 5 tak dekho: kahan atke, kitni baar 'Haar' aaya, kya bola, kab band karna chaha." 3. Kaho: "Naam mat likhna. Agar beech me chhod de, wahi likh do ki kis mission par chhoda." 4. Copy the owner's notes into the Player C section without rewording them.
Check:  YOU: the owner sends notes for Player C on missions 1 to 5, or the mission where they stopped.
Expect: the Player C section is filled
If stuck: A helped run is not evidence; if the owner explained something, write that next to the note.

### P096.13  Watch Player D on missions 1 to 5   [YOU] [T5]
Goal:   Player D has played missions 1 to 5 without help and the notes are in the sheet.
Read:   specs/P096/watch.md
Change: specs/P096/watch.md
Do:     1. Kaho: "Ek naye insaan ko phone do, unse kahiye 'Shuru karo', phir bilkul chup raho. Madad mat karo." 2. Kaho: "Mission 1 se 5 tak dekho: kahan atke, kitni baar 'Haar' aaya, kya bola, kab band karna chaha." 3. Kaho: "Naam mat likhna. Agar beech me chhod de, wahi likh do ki kis mission par chhoda." 4. Copy the owner's notes into the Player D section without rewording them.
Check:  YOU: the owner sends notes for Player D on missions 1 to 5, or the mission where they stopped.
Expect: the Player D section is filled
If stuck: A helped run is not evidence; if the owner explained something, write that next to the note.

### P096.14  Turn forms 1 to 5 into findings   [SOL] [T5]
Goal:   Every problem or delight in the forms for missions 1 to 5 is one row in the findings table.
Read:   specs/P096/forms.md
Change: specs/P096/findings.md
Do:     1. Create specs/P096/findings.md with columns: mission, what happened, how many people, proposed knob. 2. Add one row per separate problem or delight in missions 1 to 5. 3. Write what happened in one plain line close to the owner's own words. 4. Put 1 under how many people and leave the proposed knob column empty.
Check:  LOOK: read forms 1 to 5 beside the table; every written problem or praise has its own row.
Expect: no answer from missions 1 to 5 is missing, and no row is invented
If stuck: Two problems in one answer are two rows; praise gets a row too, so tuning keeps it.

### P096.15  Turn forms 6 to 10 into findings   [SOL] [T5]
Goal:   Every problem or delight in the forms for missions 6 to 10 is one row in the findings table.
Read:   specs/P096/forms.md
Change: specs/P096/findings.md
Do:     1. Read forms for missions 6 to 10 and leave earlier rows untouched. 2. Add one row per separate problem or delight in missions 6 to 10. 3. Write what happened in one plain line close to the owner's own words. 4. Put 1 under how many people and leave the proposed knob column empty.
Check:  LOOK: read forms 6 to 10 beside the table; every written problem or praise has its own row.
Expect: no answer from missions 6 to 10 is missing, and no row is invented
If stuck: Two problems in one answer are two rows; praise gets a row too, so tuning keeps it.

### P096.16  Turn forms 11 to 15 into findings   [SOL] [T5]
Goal:   Every problem or delight in the forms for missions 11 to 15 is one row in the findings table.
Read:   specs/P096/forms.md
Change: specs/P096/findings.md
Do:     1. Read forms for missions 11 to 15 and leave earlier rows untouched. 2. Add one row per separate problem or delight in missions 11 to 15. 3. Write what happened in one plain line close to the owner's own words. 4. Put 1 under how many people and leave the proposed knob column empty.
Check:  LOOK: read forms 11 to 15 beside the table; every written problem or praise has its own row.
Expect: no answer from missions 11 to 15 is missing, and no row is invented
If stuck: Two problems in one answer are two rows; praise gets a row too, so tuning keeps it.

### P096.17  Turn forms 16 to 20 into findings   [SOL] [T5]
Goal:   Every problem or delight in the forms for missions 16 to 20 is one row in the findings table.
Read:   specs/P096/forms.md
Change: specs/P096/findings.md
Do:     1. Read forms for missions 16 to 20 and leave earlier rows untouched. 2. Add one row per separate problem or delight in missions 16 to 20. 3. Write what happened in one plain line close to the owner's own words. 4. Put 1 under how many people and leave the proposed knob column empty.
Check:  LOOK: read forms 16 to 20 beside the table; every written problem or praise has its own row.
Expect: no answer from missions 16 to 20 is missing, and no row is invented
If stuck: Two problems in one answer are two rows; praise gets a row too, so tuning keeps it.

### P096.18  Add the four watched players to findings   [SOL] [T5]
Goal:   Every stuck point and quit from the watcher notes is in the findings table.
Read:   specs/P096/watch.md, specs/P096/findings.md
Change: specs/P096/findings.md
Do:     1. Read each player section and add a row for each place they stuck, lost or quit. 2. If the same problem already has a row for that mission, add to its how-many count instead. 3. Count each person once per row, however many times they hit it. 4. Mark rows seen by new players with a W so they can be told apart.
Check:  LOOK: open specs/P096/findings.md and see W marks and no people count above five.
Expect: watched problems are rows or raised counts
If stuck: Five people exist in total: the owner and Players A to D.

### P096.19  Merge findings that say the same thing   [SOL] [T5]
Goal:   No two rows for one mission describe the same problem.
Read:   specs/P096/findings.md
Change: specs/P096/findings.md
Do:     1. Sort rows by mission number. 2. Join rows that describe one problem and add the distinct people, not the rows. 3. Keep the clearest wording and drop the others. 4. Where one problem shows in three or more missions, add one row with mission "all".
Check:  LOOK: open specs/P096/findings.md and read it mission by mission; no problem appears twice.
Expect: a shorter table sorted by mission
If stuck: Feeling lost and dying early can have different causes; merge only when the cause matches.

### P096.20  Propose knobs for missions 1 to 10   [SOL] [T5]
Goal:   Each problem row for missions 1 to 10 names one mission number to change and its new value, or says not a knob.
Read:   specs/P096/findings.md, src/core/data/missions.ts
Change: specs/P096/findings.md
Do:     1. For each problem row in missions 1 to 10, name one mission number: growth, max alive, goal length or star target. 2. Write its value today and the new value you suggest. 3. Stay inside the safe range: growth within 30 percent, crowd and goal numbers within 20 percent. 4. Write "not a knob" for text, controls, bugs, weapons or enemies, with a short reason.
Check:  LOOK: open specs/P096/findings.md and see no empty knob cell for missions 1 to 10.
Expect: every problem row has a knob or "not a knob"
If stuck: Change one knob per finding; two at once hides which one worked.

### P096.21  Propose knobs for missions 11 to 20   [SOL] [T5]
Goal:   Each problem row for missions 11 to 20 and the "all" rows names one mission number to change, or says not a knob.
Read:   specs/P096/findings.md, src/core/data/missions.ts
Change: specs/P096/findings.md
Do:     1. For each problem row in missions 11 to 20 and the "all" rows, name one mission number to change. 2. Write its value today and the new value you suggest. 3. Stay inside the safe range: growth within 30 percent, crowd and goal numbers within 20 percent. 4. Write "not a knob" for text, controls, bugs, weapons or enemies, with a short reason.
Check:  LOOK: open specs/P096/findings.md and see no empty knob cell for missions 11 to 20 and the "all" rows.
Expect: every problem row has a knob or "not a knob"
If stuck: Change one knob per finding; two at once hides which one worked.

### P096.22  Rank findings by how many people   [SOL] [T5]
Goal:   The findings table is ordered so the most widely felt problem is first.
Read:   specs/P096/findings.md
Change: specs/P096/findings.md
Do:     1. Sort problem rows by the people count, highest first. 2. Break ties by the earlier mission, because more players reach it. 3. Move praise rows to a separate "keep as it is" list below. 4. Number the ranked rows from 1.
Check:  LOOK: open specs/P096/findings.md and see counts never rise as you read down the ranked list.
Expect: a numbered list, highest count first
If stuck: Rank by people hit, not by how strongly one person complained.

### P096.23  Fix only the typos people reported   [SOL] [T5]
Goal:   Spelling mistakes named in the findings are corrected and nothing else in the code differs.
Read:   specs/P096/findings.md, src/core/data/strings.ts
Change: src/core/data/strings.ts
Do:     1. List the findings that are plain spelling or grammar mistakes in game text. 2. Correct only those words, in the language where they were seen, then run npm run typecheck. 3. Do not rewrite sentences, add keys or touch any number. 4. If nobody reported a typo, change nothing and say so plainly in your report.
Check:  LOOK: open specs/P096/findings.md beside src/core/data/strings.ts and check each typo row.
Expect: each reported word is corrected, or the findings hold no typo
If stuck: A confusing sentence is a finding for tuning, not a typo.

### P096.24  Decide the top fifteen changes together   [YOU] [T5]
Goal:   The owner has agreed fifteen mission-number changes, written in order with old and new values.
Read:   specs/P096/findings.md
Change: specs/P096/changes.md
Do:     1. Draft the top fifteen knob rows from the ranked list: mission, knob, old value and new value. 2. Kaho: "Ye 15 badlav hain. Har ek par 'haan', 'nahi' ya apna number likho." 3. Kaho: "Koi 'nahi' ho to agla finding upar aayega. Jab pure 15 theek hon to 'final' likho." 4. Write the agreed fifteen as numbered rows in specs/P096/changes.md.
Check:  YOU: he writes "final" after you paste all fifteen rows to him in chat.
Expect: fifteen numbered rows marked agreed
If stuck: Silence is not agreement, and fewer than fifteen knob rows must be said plainly, not padded.

### P096.25  Phase gate: converge phase 96   [SOL] [T2]
Goal:   Every success line in the spec points at a real file or test, and missing work is written down as new pockets.
Read:   specs/P096/spec.md, docs/POCKET_PROTOCOL.md, AGENTS.md
Change: specs/P096/tasks.md
Do:     1. Walk each success line in specs/P096/spec.md and name the test, file or owner answer behind it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no test, file or owner answer behind it is missing work, not a pass.
