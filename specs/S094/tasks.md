# S094 Mode: Morcha, Abhyas, kathinai, chunauti: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S094.01 [STD] [T1] Unlock four modes in order
- [ ] S094.02 [MAX] [T1] Show the four modes at home
- [ ] S094.03 [STD] [T1] Keep records per mode
- [ ] S094.04 [MAX] [T1] Run boot camp lessons as data
- [ ] S094.05 [STD] [T1] Teach move, loot and cover
- [ ] S094.06 [STD] [T1] Teach firing, reload and healing
- [ ] S094.07 [STD] [T1] Teach the khukri and grenade
- [ ] S094.08 [MAX] [T1] Finish boot camp in four minutes
- [ ] S094.09 [MAX] [T5] Show boot camp hints in play
- [ ] S094.10 [STD] [T1] Open the range with every owned weapon
- [ ] S094.11 [STD] [T1] Add moving targets to the range
- [ ] S094.12 [MAX] [T5] Show time to kill on the range
- [ ] S094.13 [MAX] [T1] Build the Morcha position
- [ ] S094.14 [MAX] [T1] Give 90 seconds to prepare
- [ ] S094.15 [MAX] [T1] Send waves from three sides
- [ ] S094.16 [STD] [T5] Settle a Morcha run and replace Endless
- [ ] S094.17 [MAX] [T5] Sound Morcha countdown and waves
- [ ] S094.18 [MAX] [T5] Watch Morcha play
- [ ] S094.19 [STD] [T1] Add khukri-only and no-healing challenges
- [ ] S094.20 [STD] [T1] Add night, one-magazine and no-map challenges
- [ ] S094.21 [STD] [T1] Draw the optional goals by seed
- [ ] S094.22 [MAX] [T5] Pick up to two challenges
- [ ] S094.23 [MAX] [T1] Vary side loot and patrol timing
- [ ] S094.24 [STD] [T1] Prove Akela Sher has no checkpoints
- [ ] S094.25 [STD] [T2] Phase gate: Mode: Morcha, Abhyas, kathinai, chunauti

### S094.01  Unlock four modes in order   [STD] [T1]
Goal:   Boot camp is open first, then Operations 1 and 2, then Akela Sher, then Morcha, and Abhyas stays open after boot camp.
Read:   docs/v2/PROGRESS.md, src/app/save.ts, src/app/progress.ts
Change: src/app2/modes.ts, test/app2/modes.test.ts, src/app/save.ts
Do:     1. Write the test "modes: unlock order is boot camp, ops 1 and 2, Akela Sher, Morcha". 2. modes.ts: union kahani|akela|morcha|abhyas and modesFor(save) returning open or a locked reason. 3. Akela opens after ops 1 and 2 are won; Morcha after one finished Akela match. 4. Add save field bootDone boolean, default false; old saves with any win count as true.
Check:  npm run test:one -- "modes: unlock order"
Expect: 1 pass, 0 fail
If stuck: A boot camp skip button also sets bootDone.
Criteria: H10.4

### S094.02  Show the four modes at home   [MAX] [T1]
Goal:   Home offers Kahani, Akela Sher, Morcha and Abhyas cards in place of Endless; an open card starts its mode, a locked one shows why.
Read:   src/app2/modes.ts, src/app/home.ts, test/app/home.test.ts, src/web/play2.ts
Change: src/app/home.ts, src/web/play2.ts, test/app/home.test.ts, test/app2/modes.test.ts
Do:     1. Write the test "modes: home cards open their mode and Endless is gone"; update the menu.endless tests in test/app/home.test.ts. 2. Four home actions: each open mode's action starts it, a locked one returns its reason. Remove Endless; keep endlessBest in the save. 3. Draw four cards, a row in landscape, two by two in square; locked ones show a lock shape and reason. Three-language strings. 4. Register see-scene modes in src/web/scenes.ts (after boot camp). Run npm run see -- modes: four cards, locks on Akela Sher and Morcha.
Check:  npm run test:one -- "modes: home cards open their mode"
Expect: 1 pass, 0 fail
If stuck: Old menu rows move under these cards, not beside them.
Criteria: H10.1

### S094.03  Keep records per mode   [STD] [T1]
Goal:   Each mode has its own record keys and one mode never overwrites another's best.
Read:   src/app2/stats.ts, src/app2/modes.ts, src/app/save.ts, src/app2/result2.ts
Change: src/app2/stats.ts, src/app2/modes.ts, test/app2/modes.test.ts, src/app2/result2.ts
Do:     1. Write the test "modes: each mode keeps its own best". 2. recordKey(mode, data, challenges): op:N, akela, morcha, boot, range:weapon, plus sorted challenge ids when any. 3. Morcha ranks by waves then seconds; boot and range rank lower time first. 4. Add these to the local boards from phase 93. 5. finishRun takes its board key from recordKey; test two finishRun calls of different modes and challenge sets keep separate bests.
Check:  npm run test:one -- "modes: each mode keeps its own best"
Expect: 1 pass, 0 fail
If stuck: Akela daily keeps its day key.
Criteria: H10.2

### S094.04  Run boot camp lessons as data   [MAX] [T1]
Goal:   A boot camp runner holds eight lessons in order, each with one goal, one hint and a done rule, and moves on when done.
Read:   src/core2/objectives.ts, src/core2/scenario.ts, src/core2/types.ts, docs/v2/PROGRESS.md
Change: src/core2/scenarios/bootcamp.ts, test/core2/bootcamp.test.ts
Do:     1. Write the test "bootcamp: eight lessons run in order". 2. bootcamp.ts: small 60 x 40 m yard; lessons move, loot, cover, fire, reload, heal, stealth, grenade. 3. Each lesson: hintKey, done rule on world events, props it enables; use the objective step kinds. 4. The soldier cannot die here. 5. Register the scenario name bootcamp in src/core2/scenarios/index.ts.
Check:  npm run test:one -- "bootcamp: eight lessons run in order"
Expect: 1 pass, 0 fail
If stuck: Keep lessons as a union list; no new mission engine.
Criteria: I10.3

### S094.05  Teach move, loot and cover   [STD] [T1]
Goal:   Lessons one to three complete by walking to a flag, picking up a pistol and staying behind a wall while fired at.
Read:   src/core2/scenarios/bootcamp.ts, src/core2/items.ts, src/core2/takecover.ts
Change: src/core2/scenarios/bootcamp.ts, test/core2/bootcamp.test.ts, src/core/data/strings.ts
Do:     1. Write the test "bootcamp: move, loot and cover complete". 2. Move: reach a flag 12 m away. Loot: pick up pistol and ammo. Cover: 3 s behind a low wall. 3. The cover lesson has one dummy firing blanks at 0 damage. 4. One short hint each in three languages.
Check:  npm run test:one -- "bootcamp: move, loot and cover"
Expect: 1 pass, 0 fail
If stuck: Each lesson should take under 30 seconds.
Criteria: I10.3

### S094.06  Teach firing, reload and healing   [STD] [T1]
Goal:   Lessons four to six complete by dropping three targets with goli roko off, reloading and using a patti.
Read:   src/core2/scenarios/bootcamp.ts, src/core2/fire.ts, src/core2/reload.ts, src/core2/heal.ts
Change: src/core2/scenarios/bootcamp.ts, test/core2/bootcamp.test.ts, src/core/data/strings.ts
Do:     1. Write the test "bootcamp: fire, reload and heal complete". 2. Fire: show goli roko on then off, drop 3 targets at 30 m. 3. Reload: empty magazine of 8 and reload. Heal: health set to 50, use one patti. 4. Hints in three languages.
Check:  npm run test:one -- "bootcamp: fire, reload and heal"
Expect: 1 pass, 0 fail
If stuck: Explain that the soldier fires by himself when the chance is good.
Criteria: I10.3

### S094.07  Teach the khukri and grenade   [STD] [T1]
Goal:   Lessons seven and eight complete by one silent takedown from behind and one grenade into a marked pit.
Read:   src/core2/scenarios/bootcamp.ts, src/core2/melee.ts, src/core2/throw.ts, src/core2/ai/senses.ts
Change: src/core2/scenarios/bootcamp.ts, test/core2/bootcamp.test.ts, src/core/data/strings.ts
Do:     1. Write the test "bootcamp: takedown and grenade complete". 2. A dummy sentry faces away; crouch approach; takedown within 1.5 m. If noticed, he turns back after 3 s. 3. Grenade: a ring at 15 m; refill grenades until one lands inside. 4. Hints in three languages.
Check:  npm run test:one -- "bootcamp: takedown and grenade"
Expect: 1 pass, 0 fail
If stuck: A dummy is a straw figure, not a person.
Criteria: I10.3

### S094.08  Finish boot camp in four minutes   [MAX] [T1]
Goal:   The test player completes all eight lessons in under 240 seconds of game time on 10 seeds.
Read:   src/core2/scenarios/bootcamp.ts, src/core2/bot2.ts, tools/play2.ts
Change: src/core2/scenarios/bootcamp.ts, src/core2/bot2.ts, test/core2/bootcamp.test.ts
Do:     1. Write the test "bootcamp: the test player finishes under 240 s on 10 seeds". 2. Teach bot2 each lesson action from the lesson done rule. 3. Trim distances and counts until the slowest seed is under 240 s. 4. Run npm run play2 -- bootcamp 1-10 and note the time in the test comment.
Check:  npm run test:one -- "bootcamp: the test player finishes"
Expect: 1 pass, 0 fail
If stuck: A human is slower: aim the bot at about 150 s.
Criteria: I10.3

### S094.09  Show boot camp hints in play   [MAX] [T5]
Goal:   Each boot camp lesson shows its number and hint, rings the needed button, ticks when done and offers skip.
Read:   src/core2/scenarios/bootcamp.ts, src/app2/hud2.ts, src/web/play2.ts, src/web/main.ts
Change: src/web/play2.ts, src/app2/hud2.ts, src/web/main.ts
Do:     1. Hint panel at top with lesson number 1/8; a pulsing ring on the needed button. 2. On done: tick mark and chime, next hint; a skip button leaves and sets bootDone. 3. In main.ts start boot camp on a new save after the opening film. 4. Register the watch-scenario bootcamp in src/web/scenes.ts, driven by bot2.
Check:  WATCH: npm run watch -- bootcamp 200; the panel counts 1/8 to 8/8, a ring surrounds a button in lessons needing one, 8 ticks, skip always on screen
Expect: 8 lessons and 8 ticks
If stuck: Never block the game with a modal box.
Criteria: I10.3

### S094.10  Open the range with every owned weapon   [STD] [T1]
Goal:   The Abhyas range offers a rack holding every weapon the player has ever held, with unlimited ammunition.
Read:   src/core2/scenarios/range.ts, src/core2/reload.ts, src/app/save.ts, src/core2/items.ts
Change: src/core2/scenarios/range.ts, src/core2/reload.ts, test/core2/abhyas.test.ts, src/web/play2.ts
Do:     1. Write the test "abhyas: the rack holds every weapon ever held". 2. On pick-up in any run store "gun:<id>" in save.seen; khukri, pistol and INSAS always count. 3. Range takes that list, puts each on a rack, and sets an optional infinite-reserve flag that reload.ts honours; assert reserve unchanged after reloading. 4. No XP, coins or mastery here.
Check:  npm run test:one -- "abhyas: the rack holds every weapon"
Expect: 1 pass, 0 fail
If stuck: Launchers need the same unlimited rule.
Criteria: H10.3

### S094.11  Add moving targets to the range   [STD] [T1]
Goal:   A still and a moving target stand at 20, 50 and 100 m; moving ones cross at 2.2 m/s, and fallen ones rise after 3 s.
Read:   src/core2/scenarios/range.ts, src/core2/step.ts, src/core2/damage.ts, src/core2/aim.ts
Change: src/core2/scenarios/range.ts, src/core2/step.ts, test/core2/abhyas.test.ts
Do:     1. Write the test "abhyas: targets cross, fall and rise". 2. Three lanes each with one still and one moving target, 100 health, no gear; step.ts moves them and revives them after 3 s. 3. Assert a moving target hit chance uses the 0.80 moving-across factor. 4. They never shoot.
Check:  npm run test:one -- "abhyas: targets cross, fall and rise"
Expect: 1 pass, 0 fail
If stuck: Keep the older range scenario tests passing.
Criteria: H10.3

### S094.12  Show time to kill on the range   [MAX] [T5]
Goal:   After a target falls the range shows seconds from first shot to fall, shots used and distance.
Read:   src/core2/scenarios/range.ts, src/app2/hud2.ts, src/web/play2.ts
Change: src/app2/hud2.ts, src/web/play2.ts
Do:     1. Readout card with seconds to two decimals, shots, hits, metres and best for the weapon. 2. Save best as range:weapon record. 3. Register the see-scene range-ttk in src/web/scenes.ts, just after a 50 m target falls.
Check:  SEE: npm run see -- range-ttk --size 2400x1080; one card with seconds to two decimals, shots, 50 m and best; at least two targets standing in lanes
Expect: all criteria visible
If stuck: Time starts at the first shot at that target.
Criteria: H10.3

### S094.13  Build the Morcha position   [MAX] [T1]
Goal:   Morcha has a post reachable from three sides, and its prices and ten waves are typed once and match design2/morcha.json.
Read:   src/core2/build.ts, src/core2/prefabs.ts, src/core2/scenario.ts, docs/v2/PROGRESS.md
Change: design2/morcha.json, src/core2/data/morcha.ts, src/core2/scenarios/morcha.ts, test/core2/morcha.test.ts
Do:     1. Write the test "morcha: the post is reachable from three sides", also comparing data/morcha.ts with design2/morcha.json: 6 prices, 10 waves. 2. morcha.json: prep 90 s, 100 points, +30 points and 30 s a wave; claymore 20, C4 25, barricade 10, gun 40, ammo 10, flare 5; cap 16; pay per cleared wave 10 coins and 50 XP. 3. Waves as bandookchi/dhaava/golabaaz/dhaalwala/bhaari/sardar: 6/0/0/0/0/0, 8/0/0/0/0/0, 7/3, 8/4, 8/4/2, 9/4/3, 9/4/3/2, 10/4/4/2, 10/4/4/2/2, 11/4/4/2/2/1. 4. morcha.ts: 120 x 120 m, central post, 20 cover pieces, supply hut, entry zones north, east, west at least 50 m out. 5. Start: INSAS 120 rounds, khukri, 2 patti. 6. Register the scenario name morcha in src/core2/scenarios/index.ts.
Check:  npm run test:one -- "morcha: the post is reachable"
Expect: 1 pass, 0 fail
If stuck: Missing places in a wave row mean zero. Run node tools/map-check.ts for blocked paths.
Criteria: H10.1

### S094.14  Give 90 seconds to prepare   [MAX] [T1]
Goal:   Preparation ends at 90 s or on "taiyaar", spends at most 100 points, and each cleared wave adds 30 points and 30 s.
Read:   src/core2/scenarios/morcha.ts, src/core2/data/morcha.ts, src/core2/placed.ts, src/core2/step.ts
Change: src/core2/scenarios/morcha.ts, src/core2/step.ts, test/core2/morcha.test.ts
Do:     1. Write the test "morcha: preparation spends 100 points within 90 s": buy to zero, refuse the next, end at 90 s and early, refill after a wave. 2. Buy and place with the existing placing rules, prices from data/morcha.ts. 3. Only one mounted gun. 4. Run the preparation timer inside step.ts for this scenario.
Check:  npm run test:one -- "morcha: preparation spends"
Expect: 1 pass, 0 fail
If stuck: Barricades use the build rule from phase 39 or 59; do not write a new one.

### S094.15  Send waves from three sides   [MAX] [T1]
Goal:   Stepping Morcha spawns each wave's listed counts from the listed sides, never over 16 alive, and wave ten cleared is a win.
Read:   src/core2/scenarios/morcha.ts, src/core2/data/morcha.ts, src/core2/ai/spawn.ts, src/core2/step.ts
Change: src/core2/scenarios/morcha.ts, src/core2/step.ts, test/core2/morcha.test.ts
Do:     1. Write the test "morcha: waves grow, use all sides, cap at 16" driving step2, killing foes by test: count kinds spawned in each of ten waves. 2. Expected counts are the rows in data/morcha.ts; a wave above 16 queues the rest until room. 3. Waves 1-2 one side, from 3 at least two sides, from 5 all three. 4. Clearing wave 10 sets won; "aur lado" repeats wave 10.
Check:  npm run test:one -- "morcha: waves grow"
Expect: 1 pass, 0 fail
If stuck: Spawn only out of sight, by the existing spawn rule.

### S094.16  Settle a Morcha run and replace Endless   [STD] [T5]
Goal:   A won or lost Morcha run shows a result, pays 10 coins and 50 XP per cleared wave, and keeps its own record.
Read:   src/core2/data/morcha.ts, src/app2/result2.ts, src/app2/modes.ts, src/web/play2.ts
Change: src/app2/result2.ts, src/web/play2.ts, test/app2/modes.test.ts
Do:     1. Write the test "modes: Morcha records waves": finishRun on finished worlds with 3 and 10 waves pays 30/150 and 100/500 and records under morcha. 2. Add settleMorcha(save, world) in result2.ts, called by finishRun for Morcha: waves, kills, seconds, coins, XP. 3. play2 ends Morcha on death or wave ten and shows finishRun's lines; run the step 1 npm test. 4. Register the watch scenario morcha-end: nine waves cleared, bot clears the tenth in src/web/scenes.ts; it starts through play2's own start and end-of-run code, never a fixed record.
Check:  WATCH: npm run watch -- morcha-end 40; a result screen appears reading waves 10, time, +100 coins and +500 XP
Expect: all criteria visible
If stuck: Old endless stays reachable in purana khel until phase 98.
Criteria: H10.2, H10.1

### S094.17  Sound Morcha countdown and waves   [MAX] [T5]
Goal:   Morcha has a countdown tick in the last 5 seconds, a horn when a wave starts and a low chime when it is cleared.
Read:   src/core2/scenarios/morcha.ts, src/audio/sfx.ts, src/web/play2.ts
Change: src/audio/sfx.ts, src/web/play2.ts
Do:     1. Add three synth cues: tick, wave horn 1.2 s, clear chime. 2. Play them from Morcha state changes; respect the sound setting. 3. Register the hear-cue morcha in src/web/cues.ts: five ticks 1 s apart, horn, chime.
Check:  HEAR: npm run hear -- morcha; five even ticks, one deep horn, then a soft chime, none clipping
Expect: all three cues heard
If stuck: The horn should carry under gunfire: keep it low-pitched.

### S094.18  Watch Morcha play   [MAX] [T5]
Goal:   A recorded Morcha shows preparation with its timer and points, then waves arriving from more than one side.
Read:   src/core2/scenarios/morcha.ts, src/core2/bot2.ts, src/app2/hud2.ts, src/web/play2.ts
Change: src/web/play2.ts, src/app2/hud2.ts, src/core2/bot2.ts
Do:     1. HUD: timer and points in preparation; wave number, foes left and side arrows in combat. 2. bot2 places two claymores and the gun, then fights. 3. Register the watch-scenario morcha in src/web/scenes.ts.
Check:  WATCH: npm run watch -- morcha 180; countdown and points shown, 2 claymores appear, foes enter from 2 or more sides, wave number goes past 1
Expect: all four events seen
If stuck: If nothing arrives in 180 s, the preparation is not ending.

### S094.19  Add khukri-only and no-healing challenges   [STD] [T1]
Goal:   Khukri-only removes guns and refuses picking them up, and no-healing refuses every heal action.
Read:   src/core2/scenario.ts, src/core2/heal.ts, src/core2/inventory.ts
Change: src/app2/challenges.ts, test/app2/challenges.test.ts, src/core2/heal.ts, src/core2/inventory.ts
Do:     1. Write the test "challenges: khukri only and no healing hold". 2. challenges.ts: union khukri|noheal|night|onemag|nomap with pure apply(scenario) returning a changed scenario with optional flags. 3. khukri: start kit keeps khukri and required C4 only; inventory.ts refuses guns. 4. noheal: heal.ts refuses with a reason.
Check:  npm run test:one -- "challenges: khukri only and no healing"
Expect: 1 pass, 0 fail
If stuck: A mission step needing a gun keeps it locked out; boss missions may be hard.
Criteria: G10.4

### S094.20  Add night, one-magazine and no-map challenges   [STD] [T1]
Goal:   Night sets the night light, one magazine leaves no reserve and refuses ammunition, and no map removes the mini-map from the HUD view.
Read:   src/app2/challenges.ts, src/core2/light.ts, src/core2/items.ts, src/app2/hud2.ts
Change: src/app2/challenges.ts, test/app2/challenges.test.ts, src/app2/hud2.ts, src/core2/items.ts
Do:     1. Write the test "challenges: night, one magazine and no map hold". 2. night: scenario light set to night, enemy range x0.5 as the light rule says. 3. onemag: each gun one full magazine, reserves 0; items.ts refuses ammunition pick-up. 4. nomap: the HUD view omits the mini-map.
Check:  npm run test:one -- "challenges: night, one magazine"
Expect: 1 pass, 0 fail
If stuck: On a mission already at night, night changes nothing; grey it out.
Criteria: G10.4

### S094.21  Draw the optional goals by seed   [STD] [T1]
Goal:   drawGoals gives the mission's first optional goal plus two of another kind by seed, never one an active challenge makes impossible.
Read:   src/core2/objectives.ts, src/core2/data/goals.ts, design2/goals.json, src/app2/challenges.ts
Change: design2/goals.json, src/core2/data/goals.ts, src/core2/objectives.ts, test/app2/challenges.test.ts
Do:     1. Write the test "challenges: optional goals keep the first and vary two": 50 seeds give two or more sets; khukri-only never draws a gun goal. 2. Add table extra to goals.json and goals.ts: time limit 600 s, khukri kills 3, no alarm, no heal, using the matching kinds already in goals.ts. 3. drawGoals(op, seed, challenges): pool is the mission's other two plus extra, kinds all different. 4. In goals.ts list the kinds that need a gun; khukri-only bans them. Other challenges ban none. challenges passes as ids.
Check:  npm run test:one -- "challenges: optional goals keep the first"
Expect: 1 pass, 0 fail
If stuck: Do not draw two goals of the same kind.
Criteria: G10.2

### S094.22  Pick up to two challenges   [MAX] [T5]
Goal:   A won mission offers five challenge chips, at most two at once; the brief lists the drawn goals and the run has both.
Read:   src/app2/challenges.ts, src/app2/brief2.ts, src/app2/skills.ts, src/web/play2.ts
Change: src/app2/challenges.ts, src/app2/brief2.ts, test/app2/challenges.test.ts, src/web/play2.ts
Do:     1. Write the test "challenges: at most two and separate bests": toggle refuses a third; recordKey differs by set. 2. Add the five chips to a won mission's brief with that set's best; names in three languages. 3. play2 applies the tapped picks at scenario creation and records them on the run; run the step 1 npm test. 4. Register the watch scenario chips-run: won operation 1, tap khukri only and night, tap a third, start in src/web/scenes.ts; it starts through play2's own start and end-of-run code, never a fixed record. 5. The brief lists drawGoals(op, seed, picks) and the run uses the same list and seed, taken with startSeed from src/app/seed.ts.
Check:  WATCH: npm run watch -- chips-run 20; two of five chips stay lit after the third tap; the mission starts in night light with no gun in the HUD
Expect: all criteria visible
If stuck: Stars and story progress come only from normal runs.
Criteria: G10.4

### S094.23  Vary side loot and patrol timing   [MAX] [T1]
Goal:   Two attempt seeds differ in side loot and patrol waits, the same seed repeats, and a replay records seed and challenges.
Read:   src/core2/scenario.ts, src/core2/loot.ts, src/core2/ai/routine.ts, src/core2/checkpoint.ts
Change: src/core2/scenario.ts, src/core2/replay.ts, src/web/play2.ts, test/app2/challenges.test.ts
Do:     1. Write the test "challenges: a new attempt seed changes side loot and patrol waits only", including a replay with two challenges repeating its fingerprint2. 2. Re-roll loot not marked required from its tier table by attempt seed. 3. Scale each patrol wait by 0.7 to 1.3 and offset route start; retries keep the seed. 4. play2 draws a new seed for a fresh attempt; record it and the challenge list as optional replay log fields. 5. Assert required items, enemy count and objective places are unchanged.
Check:  npm run test:one -- "challenges: a new attempt seed"
Expect: 1 pass, 0 fail
If stuck: A new attempt means starting over, not retrying a checkpoint.
Criteria: G10.2

### S094.24  Prove Akela Sher has no checkpoints   [STD] [T1]
Goal:   A Kahani run stores a checkpoint and an Akela Sher run never does, and royale death offers only a new match.
Read:   src/core2/checkpoint.ts, src/core2/royale/landing.ts, src/web/play2.ts
Change: test/app2/modes.test.ts, src/web/play2.ts
Do:     1. Write the test "modes: Akela Sher has no checkpoint or resume". 2. Assert a chowki7 step stores a checkpoint under the same harness, then a royale match past 5 minutes stores none. 3. Fix play2 if resume or retry is offered for royale.
Check:  npm run test:one -- "modes: Akela Sher has no checkpoint"
Expect: 1 pass, 0 fail
If stuck: Adrenaline revive is not a checkpoint.
Criteria: G9.3

### S094.25  Phase gate: Mode: Morcha, Abhyas, kathinai, chunauti   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S094/spec.md, specs/S094/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S094/tasks.md, docs/v2/SCORE.md, specs/S094/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
