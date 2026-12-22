# S017 Nirdeshak aur kathinai: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S017.01 [STD] [T1] Apply difficulty in one place
- [ ] S017.02 [STD] [T1] Scale the number of enemies
- [ ] S017.03 [STD] [T1] Define where an enemy may enter
- [ ] S017.04 [STD] [T1] One gate for every appearance
- [ ] S017.05 [STD] [T4] Five hundred seeds, nobody pops in
- [ ] S017.06 [STD] [T1] Measure how hot the fight is
- [ ] S017.07 [STD] [T1] Let the heat drain into relief
- [ ] S017.08 [STD] [T1] Hold help back while hot
- [ ] S017.09 [STD] [T1] Ease off only on low levels
- [ ] S017.10 [STD] [T1] Run the director every tick
- [ ] S017.11 [STD] [T1] Sort foes into near and far
- [ ] S017.12 [STD] [T1] At most twenty four think fully
- [ ] S017.13 [STD] [T1] A far target wakes into full life
- [ ] S017.14 [STD] [T1] Far men live coarsely
- [ ] S017.15 [STD] [T1] A far man wakes at once
- [ ] S017.16 [MAX] [T4] Sixty foes inside the budget
- [ ] S017.17 [STD] [T1] Keep a run's intensity rows
- [ ] S017.18 [MAX] [T4] Prove a mission breathes
- [ ] S017.19 [STD] [T4] One arena for four levels
- [ ] S017.20 [STD] [T4] Harder levels beat the bot more
- [ ] S017.21 [STD] [T1] Remember the chosen level
- [ ] S017.22 [STD] [T1] Choose level between missions
- [ ] S017.23 [STD] [T1] Show the level on records
- [ ] S017.24 [STD] [T1] Put level and director into replays
- [ ] S017.25 [STD] [T2] Phase gate: Nirdeshak aur kathinai

### S017.01  Apply difficulty in one place   [STD] [T1]
Goal:   The world carries a difficulty and one function supplies reaction, skill and damage from it.
Read:   src/core2/data/difficulty.ts, src/core2/ai/combat.ts, src/core2/damage.ts
Change: src/core2/data/difficulty.ts, src/core2/ai/combat.ts, src/core2/damage.ts, test/core2/director.test.ts
Do:     1. Write the test "director: one function scales reaction skill and damage" with these cases. 2. Cases: same bandookchi on four levels gives react 1.26 0.9 0.72 0.585 and damage per AK hit 11.9 17 23.8 30.6. 3. Add tuned(foeKind, level) returning react, skill, damage factor. 4. Replace direct DIFFICULTY reads in combat.ts and damage.ts with it.
Check:  npm run test:one -- "director: one function scales reaction skill and damage"
Expect: 1 pass, 0 fail
If stuck: rg DIFFICULTY in src/core2 should show only the data file and counts.
Criteria: F7.1

### S017.02  Scale the number of enemies   [STD] [T1]
Goal:   Scenario enemy counts are multiplied by the level's numbers value without losing any named man.
Read:   src/core2/world.ts, src/core2/scenario.ts, src/core2/data/difficulty.ts
Change: src/core2/world.ts, src/core2/scenario.ts, test/core2/director.test.ts
Do:     1. Write the test "director: enemy numbers scale by level": 20 extras become 16, 20, 23, 25; named foes (intel, sardar, radiowala) always present; same seed same men. 2. createWorld2 takes a level, default jawan. 3. Drop or copy only unnamed foes, chosen by seed; a copy stands 2 m away with the same routine and squad.
Check:  npm run test:one -- "director: enemy numbers scale by level"
Expect: 1 pass, 0 fail
If stuck: Round the total to nearest; never place a copy inside cover.
Criteria: F7.1

### S017.03  Define where an enemy may enter   [STD] [T1]
Goal:   A pure rule allows a point only if it is 25 metres or more away and unseen within 150 metres, whatever anyone faces.
Read:   docs/v2/VIEW.md, design2/view.json, src/core2/los.ts
Change: src/core2/ai/spawn.ts, src/core2/data/index.ts, test/core2/director.test.ts
Do:     1. Write the test "director: entry needs distance and no sight": open ground 24 m refused, 60 and 149 m refused, 151 m allowed. 2. Cases: behind a high wall 26 m and 60 m allowed, 24 m refused; soldier facing north, east, south or crouched gives the same answers. 3. Type ENTRY {min_m 25, sight_m 150} in data/index.ts; the test compares it with design2/view.json. 4. Add fairPoint(world, point) in spawn.ts using the line function of los.ts, eye and target height 1.6.
Check:  npm run test:one -- "director: entry needs distance and no sight"
Expect: 1 pass, 0 fail
If stuck: Facing, stance, camera and weather never enter this rule.
Criteria: B10.4

### S017.04  One gate for every appearance   [STD] [T1]
Goal:   One function picks every arrival: the fair entry nearest the caller, or none.
Read:   src/core2/ai/spawn.ts, src/core2/ai/squad.ts
Change: src/core2/ai/spawn.ts, src/core2/ai/squad.ts, test/core2/director.test.ts
Do:     1. Write the test "director: spawns use fair entry points": nearest entry 60 m in plain sight, next 70 m behind a wall: the wall one. 2. Cases: only unfair entries: null; 160 m in plain sight allowed; through step2 a due squad appears at the wall entry. 3. Add fairEntry(world, callerPos): entries passing fairPoint, nearest to callerPos. 4. Make squad arrival use it and delete chooseEntry of phase 15.
Check:  npm run test:one -- "director: spawns use fair entry points"
Expect: 1 pass, 0 fail
If stuck: Every later system that adds foes must call fairEntry.
Criteria: B10.4

### S017.05  Five hundred seeds, nobody pops in   [STD] [T4]
Goal:   Over 500 seeds no enemy appears within 25 metres or in a clear line within 150.
Read:   src/core2/ai/spawn.ts, tools/arenas/entry.ts, tools/arena.ts, src/core2/los.ts
Change: tools/arenas/entry.ts, tools/arena.ts, src/core2/ai/spawn.ts
Do:     1. Change arena "entry": 500 seeds, 160 x 220 m, eight entries, soldier moving and turning. 2. Add a bait entry about 60 m from him in plain sight, nearest the caller; count refusals and uses. 3. Check each new foe on his first tick; fail on any under 25 m or clear within 150 m. 4. Print seeds=500 and bait used=0; then "arena entry: OK checked N", N arrivals; FAIL if arrivals or bait refusals under 300.
Check:  npm run arena -- entry
Expect: seeds=500, bait used=0, arena entry: OK checked 300+
If stuck: Keep the bait in clear sight: fence the soldier's walk to an open lane facing it.
Criteria: B10.4

### S017.06  Measure how hot the fight is   [STD] [T1]
Goal:   The director keeps an intensity from 0 to 100 that rises with damage and fighting foes.
Read:   src/core2/types.ts, src/core2/ai/director.ts
Change: src/core2/types.ts, src/core2/ai/director.ts, test/core2/director.test.ts, src/core2/data/index.ts
Do:     1. Write the test "director: intensity rises with damage and fighters": three foes fighting raise it to at least 36; 20 damage adds 20; capped at 100. 2. World gets director {intensity, sinceFight, holdUntil}. 3. directorStep: add damage taken; raise toward 12 x fighting foes at 20 per second. 4. Keep these numbers in DIRECTOR in data/index.ts.
Check:  npm run test:one -- "director: intensity rises with damage and fighters"
Expect: 1 pass, 0 fail
If stuck: These numbers are our choices.

### S017.07  Let the heat drain into relief   [STD] [T1]
Goal:   Five quiet seconds after a fight intensity starts to fall and reaches calm within 20 seconds.
Read:   src/core2/ai/director.ts
Change: src/core2/ai/director.ts, test/core2/director.test.ts
Do:     1. Write the test "director: intensity drains after quiet" with these cases. 2. Cases: from 100 with no foe fighting: still 100 at 4.9 s, 25 or less by 21 s; a new fight stops the drain. 3. Count sinceFight; after 5 s subtract 5 per second. 4. Add mood(intensity): calm up to 25, tense under 60, hot above.
Check:  npm run test:one -- "director: intensity drains after quiet"
Expect: 1 pass, 0 fail
If stuck: mood is derived, never stored.

### S017.08  Hold help back while hot   [STD] [T1]
Goal:   While the fight is hot, optional reinforcements wait until intensity drops.
Read:   src/core2/ai/director.ts, src/core2/ai/squad.ts, src/core2/scenario.ts
Change: src/core2/ai/director.ts, src/core2/ai/squad.ts, src/core2/scenario.ts, test/core2/director.test.ts
Do:     1. Write the test "director: optional help waits out the peak" with these cases. 2. Cases: due squad with intensity 70 does not arrive; arrives within 1 s of falling below 60; required squad arrives anyway; wait capped 30 s. 3. Scenario reinforcements get optional true by default. 4. Arrival asks mayArrive(world, squad).
Check:  npm run test:one -- "director: optional help waits out the peak"
Expect: 1 pass, 0 fail
If stuck: Story waves set optional false.

### S017.09  Ease off only on low levels   [STD] [T1]
Goal:   On Rangroot and Jawan health under 30 holds new pushes for 10 seconds; harder levels never ease.
Read:   src/core2/ai/director.ts, src/core2/ai/flank.ts, src/core2/data/difficulty.ts
Change: src/core2/ai/director.ts, src/core2/ai/flank.ts, test/core2/director.test.ts
Do:     1. Write the test "director: low health buys ten seconds": health 29 on jawan: for 10 s no flank, push or grenade starts; no new ease for 30 s. 2. Cases: health 10 on commando and sherdil: flank and grenade still start. 3. Set holdUntil when health falls under 30 and DIFFICULTY ease is true. 4. flank.ts asks mayPress(world) before starting a flank, push or wind-up.
Check:  npm run test:one -- "director: low health buys ten seconds"
Expect: 1 pass, 0 fail
If stuck: Running actions finish; only new ones wait.
Criteria: F7.2

### S017.10  Run the director every tick   [STD] [T1]
Goal:   Stepping the world updates the director after damage.
Read:   src/core2/step.ts, src/core2/ai/director.ts, docs/v2/ORDER.md
Change: src/core2/step.ts, docs/v2/ORDER.md, test/core2/director.test.ts
Do:     1. Write the test "director: the step feeds the director": a scripted fight through step2: intensity above 36 during it, under 25 thirty seconds after. 2. Add a system named director after damage in SYSTEMS and the same line in docs/v2/ORDER.md. 3. The phase 2 order test compares the two; run npm run golden2 to see it stays green.
Check:  npm run test:one -- "director: the step feeds the director"
Expect: 1 pass, 0 fail
If stuck: It reads this tick's events, so it goes after damage.

### S017.11  Sort foes into near and far   [STD] [T1]
Goal:   A calm foe beyond 80 metres whom the soldier cannot see within his gun's limit is marked far.
Read:   src/core2/ai/lod.ts, src/core2/los.ts, src/core2/aim.ts, src/core2/types.ts
Change: src/core2/ai/lod.ts, src/core2/types.ts, test/core2/director.test.ts, src/core2/data/index.ts
Do:     1. Write the test "director: far unseen foes are marked far": calm at 90 m behind a wall: far; in combat: full; at 70 m: full. 2. Cases: 150 m in clear line: full with a 220 m sight, far with iron (80); behind a wall with 220: far; facing changes nothing. 3. lodStep sets foe.lod to full or far, with a band: far above 80, full again below 75. 4. Never mark far a foe with a clear line inside sightLimit(gun) of aim.ts. 5. Put far 80, back 75 and cap 24 in LOD in data/index.ts.
Check:  npm run test:one -- "director: far unseen foes are marked far"
Expect: 1 pass, 0 fail
If stuck: Far never applies while aware is 35 or more.
Criteria: F9.3

### S017.12  At most twenty four think fully   [STD] [T1]
Goal:   No more than 24 foes run full AI in a tick, chosen by threat then distance.
Read:   src/core2/ai/lod.ts
Change: src/core2/ai/lod.ts, test/core2/director.test.ts
Do:     1. Write the test "director: full minds are capped at twenty four": 60 near foes: exactly 24 full; all fighting ones first; choice is stable when nothing moves. 2. Rank: in combat, then alert, then suspicious, then distance, then id. 3. The rest are far.
Check:  npm run test:one -- "director: full minds are capped at twenty four"
Expect: 1 pass, 0 fail
If stuck: Keep current full foes unless a rival ranks 5 m better.
Criteria: F9.3

### S017.13  A far target wakes into full life   [STD] [T1]
Goal:   A far foe the soldier taps or targets runs full AI on that tick.
Read:   src/core2/ai/lod.ts, src/core2/aim.ts
Change: src/core2/ai/lod.ts, test/core2/director.test.ts
Do:     1. Write the test "director: a targeted far man is full": far foe behind a wall at 150 m, tapped: full the same tick. 2. Cases: after the tap drops he is far again. 3. In lodStep treat soldier.tapped and the current aim target as full, ranked first inside the cap of 24.
Check:  npm run test:one -- "director: a targeted far man is full"
Expect: 1 pass, 0 fail
If stuck: An edge marker tap can target a man the soldier cannot see.

### S017.14  Far men live coarsely   [STD] [T1]
Goal:   A far foe updates five times a second, walking straight along his routine without sight tests.
Read:   src/core2/ai/lod.ts, src/core2/ai/routine.ts, src/core2/step.ts
Change: src/core2/ai/lod.ts, src/core2/step.ts, test/core2/director.test.ts
Do:     1. Write the test "director: far foes step at five hertz" with these cases. 2. Cases: far patroller after 30 s is within 2 m of where a full one would be and his aware stays 0 with the soldier in his cone. 3. Run far foes every sixth tick, staggered by id, with dt 0.2 s. 4. Skip senses, combat and path search.
Check:  npm run test:one -- "director: far foes step at five hertz"
Expect: 1 pass, 0 fail
If stuck: A far foe must never be one the player can be shown.
Criteria: F9.3

### S017.15  A far man wakes at once   [STD] [T1]
Goal:   Noise, damage or a shout turns a far foe full on the same tick.
Read:   src/core2/ai/lod.ts, src/core2/noise.ts
Change: src/core2/ai/lod.ts, src/core2/step.ts, test/core2/director.test.ts
Do:     1. Write the test "director: noise wakes a far foe": far foe inside a rifle noise becomes full that tick and stores heard; a shot far foe too. 2. Run hearing and damage for every living foe whatever the lod. 3. Promote any touched foe before states run; demote the lowest ranked if over 24.
Check:  npm run test:one -- "director: noise wakes a far foe"
Expect: 1 pass, 0 fail
If stuck: A 220 m sniper is full whenever he sees the soldier.
Criteria: F9.3

### S017.16  Sixty foes inside the budget   [MAX] [T4]
Goal:   A world with 60 foes, some fighting, steps under 4 milliseconds at p99.
Read:   tools/bench2.ts, tools/arena.ts, src/core2/ai/lod.ts
Change: tools/arenas/sixty.ts, tools/arena.ts, src/core2/ai/lod.ts
Do:     1. Arena "sixty": 160 x 220 m, 150 cover, 60 foes, bot2 soldier, 3600 steps. 2. Print mean, p99 and most full foes. 3. Fail if p99 exceeds 4 ms, full exceeds 24, or fewer than 12 foes ever fought. 4. If slow, profile and fix the largest cost. 5. End with "arena sixty: OK checked N", N counting steps; print FAIL if N is under 3600.
Check:  npm run arena -- sixty
Expect: arena sixty: OK checked 3600 or more
If stuck: Path search budget and sight checks are the usual costs.
Criteria: F9.3

### S017.17  Keep a run's intensity rows   [STD] [T1]
Goal:   Intensity samples become CSV rows of second, intensity, fighting foes and health.
Read:   tools/play2.ts, src/core2/ai/director.ts
Change: tools/play2.ts, test/core2/director.test.ts
Do:     1. Write the test "director: intensity rows are written as csv": three samples give a header "second,intensity,fighting,health" and three lines with those values. 2. Export intensityCsv(samples) from tools/play2.ts. 3. Sample once a second in every run and write out/intensity.csv, creating out/ if missing.
Check:  npm run test:one -- "director: intensity rows are written as csv"
Expect: 1 pass, 0 fail
If stuck: Keep main guarded so the test can import the file.

### S017.18  Prove a mission breathes   [MAX] [T4]
Goal:   A three minute fight with waves rises above 60 intensity and later falls under 25.
Read:   tools/play2.ts, src/core2/ai/director.ts, tools/arena.ts
Change: tools/arenas/pace.ts, tools/arena.ts
Do:     1. Arena "pace": camp scenario with two waves, 180 s; write its rows with intensityCsv to out/intensity.csv. 2. Fail unless intensity passes 60 and later drops under 25. 3. End with "arena pace: OK checked N", N counting samples; print FAIL if N is under 180.
Check:  npm run arena -- pace
Expect: arena pace: OK checked 180 or more
If stuck: If it never passes 60, the waves are too small.

### S017.19  One arena for four levels   [STD] [T4]
Goal:   One arena shows numbers, reaction, accuracy and damage all move with the level.
Read:   tools/arenas/levels.ts, src/core2/data/difficulty.ts, tools/arena.ts
Change: tools/arenas/levels.ts, tools/arena.ts
Do:     1. Extend arena "levels" with a ten-man scenario per level. 2. Print foes, first-shot delay, hit rate, damage per minute. 3. Fail unless foes are 8, 10, 12, 13, delay falls, and hit rate and damage rise. 4. End with "arena levels: OK checked N", N counting level measures (four levels, four numbers); print FAIL if N is under 16.
Check:  npm run arena -- levels
Expect: arena levels: OK checked 16 or more
If stuck: 11.5 rounds to 12 and 12.5 to 13.
Criteria: F7.1

### S017.20  Harder levels beat the bot more   [STD] [T4]
Goal:   Over 40 seeds the test player wins the same fight less often and loses more health as the level rises.
Read:   src/core2/bot2.ts, tools/arena.ts, src/core2/data/difficulty.ts
Change: tools/arenas/ladder.ts, tools/arena.ts
Do:     1. Arena "ladder": camp scenario with six armed foes, bot2, 40 seeds per level. 2. Print wins and mean health lost. 3. Fail unless rangroot wins at least 70 percent and each harder level wins no more than the one below. 4. End with "arena ladder: OK checked N", N counting fights; print FAIL if N is under 160.
Check:  npm run arena -- ladder
Expect: arena ladder: OK checked 160 or more
If stuck: Tune nothing here except bot mistakes; report numbers that miss instead of bending the design table.
Criteria: F7.1

### S017.21  Remember the chosen level   [STD] [T1]
Goal:   The save keeps the chosen level and the level of each best result; old saves read as Jawan.
Read:   src/app/save.ts, src/core2/data/difficulty.ts
Change: src/app/save.ts, test/app2/director.test.ts
Do:     1. Write the test "director: the save remembers the level": new and old saves give jawan; choosing commando persists; a best on rangroot records rangroot. 2. Add level and bestLevel (by scenario id) to Save, newSave, migrate, validate. 3. Add setLevel and recordLevel functions.
Check:  npm run test:one -- "director: the save remembers the level"
Expect: 1 pass, 0 fail
If stuck: Do not change the old missions' records.
Criteria: F7.4

### S017.22  Choose level between missions   [STD] [T1]
Goal:   A pure chooser offers four levels before a mission and refuses a change during one.
Read:   src/app/save.ts, src/app2/layout.ts, src/core/data/strings.ts
Change: src/app2/difficulty.ts, src/core/data/strings.ts, test/app2/director.test.ts
Do:     1. Write the test "director: the level changes only between missions" with these cases. 2. Cases: between missions a tap sets the level; in a running mission it is refused; four boxes do not overlap at 844x390 and 884x1104. 3. levelBoxes(view) and chooseLevel(save, level, inMission) in src/app2/difficulty.ts. 4. Add names and notes as strings in Hinglish, Hindi and English.
Check:  npm run test:one -- "director: the level changes only between missions"
Expect: 1 pass, 0 fail
If stuck: Phase 19 draws the boxes.
Criteria: F7.4

### S017.23  Show the level on records   [STD] [T1]
Goal:   Each record row for a new-game mission carries the level name in the player's language.
Read:   src/app/save.ts, src/core/data/strings.ts
Change: src/app2/difficulty.ts, test/app2/director.test.ts
Do:     1. Write the test "director: records show the level": row for chowki7 best on commando reads Commando in all three languages; no best gives no name. 2. recordRow(save, scenarioId, lang) returns time, kills and level name. 3. Take the four level names from the strings added by the chooser pocket.
Check:  npm run test:one -- "director: records show the level"
Expect: 1 pass, 0 fail
If stuck: The result and records screens of later phases call this.
Criteria: F7.4

### S017.24  Put level and director into replays   [STD] [T1]
Goal:   Changing level, director values or lod changes the world fingerprint, so replays notice it.
Read:   src/core2/fingerprint.ts, test/core2/fingerprint.test.ts
Change: src/core2/fingerprint.ts, src/core2/replay.ts, test/core2/fingerprint.test.ts, test/golden2.json
Do:     1. Write the test "fingerprint: level director and lod count": two equal worlds differ only in level, director values or lod, one field at a time; each gives another fingerprint. 2. Add those fields to src/core2/fingerprint.ts, iterating in id order, numbers rounded to 0.01. 3. Run npm run golden2, note which runs moved and why, then rewrite test/golden2.json with UPDATE_GOLDEN=1. 4. Run npm run golden2 twice without the variable. The replay header stores the level.
Check:  npm run test:one -- "fingerprint: level director and lod count"
Expect: 1 pass, 0 fail
If stuck: Two runs of one seed that differ mean state outside the world. Fix that before recording.

### S017.25  Phase gate: Nirdeshak aur kathinai   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S017/spec.md, specs/S017/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S017/tasks.md, docs/v2/SCORE.md, specs/S017/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
