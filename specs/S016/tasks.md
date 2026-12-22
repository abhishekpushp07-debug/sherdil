# S016 Hausla, haar aur izzat: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S016.01 [STD] [T1] Give each squad morale
- [ ] S016.02 [STD] [T1] Losses hurt by share
- [ ] S016.03 [STD] [T1] Fire from two sides breaks them faster
- [ ] S016.04 [STD] [T1] The Sardar holds them together
- [ ] S016.05 [STD] [T1] Grenades shake, help steadies
- [ ] S016.06 [STD] [T1] Announce when nerve breaks
- [ ] S016.07 [STD] [T1] The weakest run for an exit
- [ ] S016.08 [STD] [T1] A man who gets away is gone
- [ ] S016.09 [STD] [T1] Cornered men raise their hands
- [ ] S016.10 [STD] [T1] Surrendered men stop fighting
- [ ] S016.11 [STD] [T1] Tie a surrendered man
- [ ] S016.12 [STD] [T1] Test player ties prisoners
- [ ] S016.13 [STD] [T1] A prisoner gives information
- [ ] S016.14 [STD] [T1] Unwatched prisoners take up arms
- [ ] S016.15 [STD] [T1] Izzat as one honest number
- [ ] S016.16 [STD] [T1] Harm is noticed and graded
- [ ] S016.17 [STD] [T1] Izzat lasts in the save
- [ ] S016.18 [STD] [T4] Prove gunfire never hurts a prisoner
- [ ] S016.19 [STD] [T1] Words and prompt for tying
- [ ] S016.20 [STD] [T4] Arena for every morale input
- [ ] S016.21 [STD] [T4] Arena for surrender and re-arm
- [ ] S016.22 [STD] [T1] Write the new states down
- [ ] S016.23 [MAX] [T5] Watch a squad break
- [ ] S016.24 [STD] [T1] Put morale into replays
- [ ] S016.25 [STD] [T2] Phase gate: Hausla, haar aur izzat

### S016.01  Give each squad morale   [STD] [T1]
Goal:   Every squad starts at morale 100, remembers its size, and all morale amounts sit in one data table.
Read:   src/core2/ai/squad.ts, src/core2/data/index.ts
Change: src/core2/ai/squad.ts, src/core2/ai/morale.ts, src/core2/data/index.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: a squad starts at a hundred": squads of 3 and 6 have morale 100, size 3 and 6; MORALE equals the numbers in the next step. 2. Add MORALE to data/index.ts: death 80, crossfire 10, sardar 40, sardarFloor 31, grenade 10, help 25, recover 1, shaken 30, broken 15. 3. Add optional morale and size0 to Squad in types.ts; set them in squad.ts. 4. Create src/core2/ai/morale.ts reading MORALE; type no amount there.
Check:  npm run test:one -- "morale: a squad starts at a hundred"
Expect: 1 pass, 0 fail
If stuck: Amounts other than the Sardar's 40 and the 30 and 15 break points are our choices.
Criteria: F5.1

### S016.02  Losses hurt by share   [STD] [T1]
Goal:   Each death lowers squad morale by 80 divided by the squad's starting size.
Read:   src/core2/ai/morale.ts, src/core2/damage.ts
Change: src/core2/ai/morale.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: a death costs its share": squad of 4: one death gives 80, two give 60; squad of 8: one death gives 90; never below 0. 2. moraleStep reads this tick's kill events and lowers the victim's squad. 3. Lower by MORALE.death / size0 and clamp at 0.
Check:  npm run test:one -- "morale: a death costs its share"
Expect: 1 pass, 0 fail
If stuck: A surrender or flight also counts as half a death.
Criteria: F5.1

### S016.03  Fire from two sides breaks them faster   [STD] [T1]
Goal:   Hits from two directions 60 degrees or more apart within 3 seconds cost extra morale.
Read:   src/core2/ai/morale.ts, src/core2/damage.ts
Change: src/core2/ai/morale.ts, src/core2/types.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: crossfire costs ten": hits from bearings 0 and 90 two seconds apart: minus 10 once; 0 and 30: none; 4 s apart: none. 2. Keep the last hit bearing and time per squad. 3. On a qualifying pair subtract MORALE.crossfire, at most once in 3 s.
Check:  npm run test:one -- "morale: crossfire costs ten"
Expect: 1 pass, 0 fail
If stuck: Claymore or grenade hits count as directions too.
Criteria: E8.3

### S016.04  The Sardar holds them together   [STD] [T1]
Goal:   While the Sardar lives nobody breaks, and his death costs 40 morale at once.
Read:   src/core2/ai/morale.ts, docs/v2/ENEMIES.md
Change: src/core2/ai/morale.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: the sardar holds and his fall shakes": heavy losses with Sardar alive stop at 31; his death takes 40; a squad without one is unaffected. 2. Floor morale at MORALE.sardarFloor while a living sardar is in the squad. 3. On his kill or surrender remove the floor and subtract MORALE.sardar.
Check:  npm run test:one -- "morale: the sardar holds and his fall shakes"
Expect: 1 pass, 0 fail
If stuck: The stored value may go lower once he is gone.
Criteria: F5.1

### S016.05  Grenades shake, help steadies   [STD] [T1]
Goal:   A soldier's blast on the squad costs 10 morale and arriving reinforcements restore 25.
Read:   src/core2/ai/morale.ts, src/core2/ai/squad.ts, src/core2/ai/flank.ts
Change: src/core2/ai/morale.ts, src/core2/ai/squad.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: blasts lower and arrivals raise": boom event by the soldier among them: minus 10 once; arrive event: plus 25 to squads within 40 m, max 100. 2. Read boom events whose thrower is the soldier, and arrive events. 3. Calm squads recover MORALE.recover per second; amounts come from MORALE.
Check:  npm run test:one -- "morale: blasts lower and arrivals raise"
Expect: 1 pass, 0 fail
If stuck: Player grenades arrive in phase 38; the test adds the boom event itself.
Criteria: F5.1

### S016.06  Announce when nerve breaks   [STD] [T1]
Goal:   Morale falling to 30 or 15 emits one event and runs every tick in the game.
Read:   src/core2/ai/morale.ts, src/core2/step.ts, src/core2/types.ts
Change: src/core2/types.ts, src/core2/ai/morale.ts, src/core2/step.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: each break point speaks once": world stepping: falling past 30 emits shaken once, past 15 broken once; recovering and falling again may repeat. 2. Add event nerve {squad, level shaken or broken} at MORALE.shaken and MORALE.broken. 3. Call moraleStep inside the existing damage system of step2.
Check:  npm run test:one -- "morale: each break point speaks once"
Expect: 1 pass, 0 fail
If stuck: Nothing is added to or reordered in SYSTEMS.
Criteria: F5.1

### S016.07  The weakest run for an exit   [STD] [T1]
Goal:   At 30 morale the weakest half of a squad flees to the nearest entry point away from the soldier.
Read:   src/core2/ai/morale.ts, src/core2/ai/states.ts, src/core2/ai/nav.ts
Change: src/core2/ai/states.ts, src/core2/types.ts, src/core2/ai/morale.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: shaken weak men flee": at 30: the lower-health half get state flee and move away at run speed; the others fight on. 2. Add state flee {exit} to the state union. 3. Path to the entry farthest in angle from the soldier. 4. He does not shoot while fleeing. 5. A scenario with no entry points: flee to the nearest map edge.
Check:  npm run test:one -- "morale: shaken weak men flee"
Expect: 1 pass, 0 fail
If stuck: The AI.md table is updated in a later pocket.
Criteria: F5.2

### S016.08  A man who gets away is gone   [STD] [T1]
Goal:   A fleeing foe reaching his exit leaves the world, with an escape event and no kill.
Read:   src/core2/ai/morale.ts, src/core2/ai/states.ts, src/core2/ai/squad.ts
Change: src/core2/ai/morale.ts, src/core2/ai/states.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: an escaped man leaves the world": on reaching the exit he is in neither world.foes nor his squad; escaped event, no kill, no shot at him. 2. Remove him from world.foes and squad members; add event escaped {id}. 3. thinkStep must tolerate a foe removed during the loop.
Check:  npm run test:one -- "morale: an escaped man leaves the world"
Expect: 1 pass, 0 fail
If stuck: Removal means no other system needs a new skip.
Criteria: F5.2

### S016.09  Cornered men raise their hands   [STD] [T1]
Goal:   At 15 morale a near, uncovered foe drops his weapon, raises hands and is never auto-targeted.
Read:   src/core2/ai/morale.ts, src/core2/takecover.ts, src/core2/items.ts, src/core2/world.ts
Change: src/core2/ai/states.ts, src/core2/types.ts, src/core2/ai/morale.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: cornered men surrender": at 15: man at 10 m in the open surrenders; behind cover or at 30 m he flees. 2. Cases: the surrendered man nearest and tapped draws no shot in 300 ticks; a standing man behind him does. 3. Set state surrendered and the existing Foe.surrendered true (phase 7 aim and damage already honour it); pose hands. 4. Drop his weapon with its rounds using addItem; emit surrender {id}.
Check:  npm run test:one -- "morale: cornered men surrender"
Expect: 1 pass, 0 fail
If stuck: Bhaari never surrenders. Do not add a second protection rule.
Criteria: F5.2, F5.3

### S016.10  Surrendered men stop fighting   [STD] [T1]
Goal:   A surrendered foe does not see, call, shout, throw or shoot.
Read:   src/core2/ai/states.ts, src/core2/ai/squad.ts, src/core2/step.ts
Change: src/core2/ai/states.ts, src/core2/ai/squad.ts, src/core2/step.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: hands up means no hostile act": after surrender, 60 s of steps with the soldier in view: no shot, shout, call or grenade from him. 2. Skip surrendered and tied in thinkStep, squad jobs, grenade choice and the senseStep call. 3. His squad counts him as half a loss.
Check:  npm run test:one -- "morale: hands up means no hostile act"
Expect: 1 pass, 0 fail
If stuck: Use one isHostile function in states.ts.
Criteria: F5.2

### S016.11  Tie a surrendered man   [STD] [T1]
Goal:   Holding the tie input for 2 seconds within 1.5 metres ties him and removes him from play.
Read:   src/core2/ai/states.ts, src/core2/types.ts, src/core2/step.ts
Change: src/core2/types.ts, src/core2/ai/morale.ts, src/core2/step.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: two seconds of tying removes him": at 1.4 m: tied after 2.0 s; let go at 1.5 s resets; at 1.7 m nothing happens. 2. Add Input2 flag tie, event tied {id}, state tied. 3. Progress resets on release, moving away or a hit on the soldier.
Check:  npm run test:one -- "morale: two seconds of tying removes him"
Expect: 1 pass, 0 fail
If stuck: No firing while tying.
Criteria: F5.3

### S016.12  Test player ties prisoners   [STD] [T1]
Goal:   The test player walks to a surrendered man and ties him when no hostile is in sight.
Read:   src/core2/bot2.ts, src/core2/ai/morale.ts
Change: src/core2/bot2.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: the bot ties a prisoner": one surrendered man, no hostiles: bot2 reaches him and a tied event follows within 10 s. 2. With no visible hostile and a surrendered man within 20 m, walk to him and hold tie. 3. Release tie at once if a hostile appears.
Check:  npm run test:one -- "morale: the bot ties a prisoner"
Expect: 1 pass, 0 fail
If stuck: A visible hostile cancels the errand.
Criteria: F5.3

### S016.13  A prisoner gives information   [STD] [T1]
Goal:   Tying a man yields one intel event from scenario data, once.
Read:   src/core2/ai/morale.ts, src/core2/scenario.ts
Change: src/core2/scenario.ts, src/core2/ai/morale.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: tying yields intel once": foe with intel gives an intel event with its id on tie; without one a squad fact: how many men remain. 2. Scenario foes may carry intel {id, textKey}. 3. Emit intel {id} on tied; default id remaining with the live count.
Check:  npm run test:one -- "morale: tying yields intel once"
Expect: 1 pass, 0 fail
If stuck: Intel text comes with missions; only ids here.
Criteria: F5.3

### S016.14  Unwatched prisoners take up arms   [STD] [T1]
Goal:   A surrendered man left 40 seconds unwatched picks up a weapon and returns to the fight.
Read:   src/core2/ai/morale.ts, src/core2/ai/states.ts
Change: src/core2/ai/morale.ts, src/core2/ai/states.ts, test/core2/morale.test.ts
Do:     1. Write the test "morale: forty seconds unwatched re-arms him": soldier out of sight 40 s and weapon within 3 m: alert again; glimpsed at 39 s resets; weapon taken: stays. 2. Watched means soldier within 15 m with line of sight. 3. On expiry walk to his dropped weapon, take it, state alert.
Check:  npm run test:one -- "morale: forty seconds unwatched re-arms him"
Expect: 1 pass, 0 fail
If stuck: Picking up his weapon is the player's way to prevent it.
Criteria: F5.3

### S016.15  Izzat as one honest number   [STD] [T1]
Goal:   Izzat starts at 100, loses 25 for harming a surrendered man, gains 2 for tying, within 0 to 100.
Read:   docs/v2/IZZAT2.md
Change: src/core2/izzat.ts, src/core2/data/index.ts, test/core2/izzat.test.ts
Do:     1. Write the test "izzat: harm costs and tying repays": 100 harm gives 75; 75 tie gives 77; 100 tie stays 100; 10 harm gives 0. 2. Create src/core2/izzat.ts: applyIzzat(value, deed), deed union harm or tie, reading IZZAT {start 100, harm 25, tie 2} from data/index.ts. 3. Add dropGrade(grade): S to A to B to C to D, D stays.
Check:  npm run test:one -- "izzat: harm costs and tying repays"
Expect: 1 pass, 0 fail
If stuck: No other deed changes izzat here.
Criteria: F5.4

### S016.16  Harm is noticed and graded   [STD] [T1]
Goal:   Hurting a surrendered or tied man records the harm once per man and lowers the mission grade one letter.
Read:   src/core2/izzat.ts, src/core2/ai/flank.ts, src/core2/damage.ts
Change: src/core2/damage.ts, src/core2/types.ts, src/core2/izzat.ts, test/core2/izzat.test.ts
Do:     1. Write the test "izzat: a blast on a prisoner is recorded" with these cases. 2. Cases: blast on two surrendered men: two harm deeds; second blast on the same man adds none; run grade A becomes B. 3. On soldier damage to surrendered or tied, emit harmed {id} and mark him. 4. World keeps deeds; add runGrade(grade, deeds) in izzat.ts: one dropGrade when any harm happened.
Check:  npm run test:one -- "izzat: a blast on a prisoner is recorded"
Expect: 1 pass, 0 fail
If stuck: Enemy grenades hurting prisoners never count against the player.
Criteria: F5.4

### S016.17  Izzat lasts in the save   [STD] [T1]
Goal:   The save keeps izzat across missions and old saves load with 100.
Read:   src/app/save.ts, src/core2/izzat.ts
Change: src/app/save.ts, src/core2/izzat.ts, test/app2/izzat.test.ts
Do:     1. Write the test "izzat: the save keeps the number" with these cases. 2. Cases: new save has 100; an old save without it migrates to 100; applying a run with one harm and one tie gives 77. 3. Add izzat to Save, newSave, migrate and validate. 4. Add applyDeeds(save, deeds) in order. 5. No mission end exists yet: phase 21 pocket 20 must call applyDeeds(save, world.deeds) once when the mission ends and store the save.
Check:  npm run test:one -- "izzat: the save keeps the number"
Expect: 1 pass, 0 fail
If stuck: Keep the save version 1; the field is optional on disk.
Criteria: F5.4

### S016.18  Prove gunfire never hurts a prisoner   [STD] [T4]
Goal:   Over 30 seeds the soldier's guns never hurt a surrendered man, and one blast on him costs 25 izzat.
Read:   tools/arena.ts, src/core2/izzat.ts, src/core2/damage.ts, src/core2/aim.ts
Change: tools/arenas/izzat.ts, tools/arena.ts
Do:     1. Arena "izzat": soldier fires freely at a mixed group, tapping and blind firing too; then one blast on a prisoner. 2. Print gun damage to prisoners and izzat; fail if gun damage is above 0 or izzat is not 75. 3. End with "arena izzat: OK checked N", N counting seeds with shots fired; print FAIL if N is under 30.
Check:  npm run arena -- izzat
Expect: arena izzat: OK checked 30 or more
If stuck: Count only seeds where at least one shot was fired at the standing men.
Criteria: F5.3, F5.4

### S016.19  Words and prompt for tying   [STD] [T1]
Goal:   A tie prompt and izzat messages exist in Hinglish, Hindi and English and appear only when due.
Read:   src/core2/ai/morale.ts, src/app2/layout.ts, src/core/data/strings.ts
Change: src/app2/tie.ts, test/app2/izzat.test.ts
Do:     1. Write the test "izzat: the tie prompt shows in reach" with these cases. 2. Cases: prompt model returns tie.prompt within 1.5 m of hands up, null at 1.7 m or tied; all keys have three strings. 3. Keys tie.prompt (Haath baandho), izzat.lost (Izzat ghati), izzat.gain (Izzat badhi) with Hindi and English. 4. Add tiePrompt(world) in src/app2/tie.ts with progress 0 to 1. 5. Add the three keys through the strings register src/core/data/strings.ts.
Check:  npm run test:one -- "izzat: the tie prompt shows in reach"
Expect: 1 pass, 0 fail
If stuck: Drawing the button is phase 19 and 20.
Criteria: F5.3, F5.4

### S016.20  Arena for every morale input   [STD] [T4]
Goal:   One arena prints morale after each kind of blow and checks the amounts.
Read:   tools/arena.ts, src/core2/ai/morale.ts
Change: tools/arenas/morale.ts, tools/arena.ts
Do:     1. Arena "morale": squad of 8 with and without Sardar; script in turn a death, crossfire, blast, arrival, Sardar death. 2. Kill through damage, not by setting fields. 3. Expect 90, 80, 70, 95; Sardar floor 31, then minus 40. 4. End with "arena morale: OK checked N", N counting blows; print FAIL if N is under 6.
Check:  npm run arena -- morale
Expect: arena morale: OK checked 6 or more
If stuck: Calm recovery must not run while the squad is engaged.
Criteria: F5.1, E8.3

### S016.21  Arena for surrender and re-arm   [STD] [T4]
Goal:   Over 50 seeds broken squads flee or surrender by the rules and unwatched prisoners re-arm.
Read:   tools/arena.ts, src/core2/ai/morale.ts, src/core2/ai/states.ts
Change: tools/arenas/surrender.ts, tools/arena.ts
Do:     1. Arena "surrender": six men, soldier close; drop morale by kills. 2. Print fled, surrendered, re-armed per seed. 3. Fail if anyone surrenders beyond 20 m or in cover, shoots after, or re-arms while watched or before 40 s. 4. End with "arena surrender: OK checked N", N counting seeds; print FAIL if N is under 50.
Check:  npm run arena -- surrender
Expect: arena surrender: OK checked 50 or more
If stuck: Fail also if no seed produced a surrender and a re-arm.
Criteria: F5.2, F5.3

### S016.22  Write the new states down   [STD] [T1]
Goal:   docs/v2/AI.md lists the flee, surrendered, tied, gone and re-arm transitions and they match the code.
Read:   docs/v2/AI.md, src/core2/ai/states.ts, src/core2/ai/morale.ts
Change: docs/v2/AI.md, src/core2/ai/states.ts, test/core2/states.test.ts
Do:     1. Write the test "states: the doc table lists morale moves" with these cases. 2. Cases: extend the exported list with morale-30, morale-15, reach-exit, tie and rearm rows; the doc table has the same rows in order. 3. Add the five rows to TRANSITIONS and to the table. 4. Add one player-facing line per new state.
Check:  npm run test:one -- "states: the doc table lists morale moves"
Expect: 1 pass, 0 fail
If stuck: Keep the phase 12 table test green; it lives in the same file.
Criteria: F5.2

### S016.23  Watch a squad break   [MAX] [T5]
Goal:   A frame sheet shows a squad losing men, some running off and one raising his hands.
Read:   tools/arena-draw.ts, tools/arena.ts, tools/arenas/surrender.ts
Change: tools/arena-draw.ts, tools/arenas/break.ts, tools/arena.ts
Do:     1. Arena "break": five men, kills at 3, 6 and 9 s, 20 s total. 2. Draw morale as a number, flee paths as dashed lines, hands-up as a white mark. 3. With --sheet write out/arena/break.png.
Check:  WATCH: node tools/arena.ts break --sheet; morale falls after each death, at least one dot runs to an exit, at least one shows the white mark and stays.
Expect: falling number, flight, surrender
If stuck: Choose a seed that shows both and name it in the arena.
Criteria: F5.2

### S016.24  Put morale into replays   [STD] [T1]
Goal:   Changing squad morale, surrender state, tie progress or deeds changes the world fingerprint, so replays notice it.
Read:   src/core2/fingerprint.ts, test/core2/fingerprint.test.ts
Change: src/core2/fingerprint.ts, test/core2/fingerprint.test.ts, test/golden2.json
Do:     1. Write the test "fingerprint: morale surrender and izzat deeds count": two equal worlds differ only in squad morale, surrender state, tie progress or deeds, one field at a time; each gives another fingerprint. 2. Add those fields to src/core2/fingerprint.ts, iterating in id order, numbers rounded to 0.01. 3. Run npm run golden2, note which runs moved and why, then rewrite test/golden2.json with UPDATE_GOLDEN=1. 4. Run npm run golden2 twice without the variable.
Check:  npm run test:one -- "fingerprint: morale surrender and izzat deeds count"
Expect: 1 pass, 0 fail
If stuck: Two runs of one seed that differ mean state outside the world. Fix that before recording.

### S016.25  Phase gate: Hausla, haar aur izzat   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S016/spec.md, specs/S016/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S016/tasks.md, docs/v2/SCORE.md, specs/S016/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
