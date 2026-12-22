# S058 Gaonwale, bandhak aur saathi: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S058.01 [STD] [T1] Add civilians and their five states
- [ ] S058.02 [STD] [T1] Foe blasts hurt civilians, the soldier never does
- [ ] S058.03 [STD] [T1] Freeing a held person takes 2 seconds
- [ ] S058.04 [MAX] [T1] Hostage deadline and guard behaviour
- [ ] S058.05 [MAX] [T1] Followers keep 3 m and copy crouch
- [ ] S058.06 [MAX] [T1] Ruko makes followers hide
- [ ] S058.07 [MAX] [T1] Escorted people walk their own path
- [ ] S058.08 [MAX] [T1] Civilians panic when a foe sees them
- [ ] S058.09 [MAX] [T1] A freed person's line changes things
- [ ] S058.10 [MAX] [T1] Allies use the same AI on our side
- [ ] S058.11 [MAX] [T1] Allies follow and hold
- [ ] S058.12 [MAX] [T1] Allies go down and can be revived
- [ ] S058.13 [STD] [T1] Tap targets, double tap marks
- [ ] S058.14 [MAX] [T1] Marks: Tashi fires, jawans follow them
- [ ] S058.15 [MAX] [T4] Lane arena proves people and allies
- [ ] S058.16 [MAX] [T5] Draw civilians and their states
- [ ] S058.17 [MAX] [T5] Draw allies, marks and downed
- [ ] S058.18 [MAX] [T5] Watch three people pass a guard
- [ ] S058.19 [MAX] [T5] Voices and cues for people and allies
- [ ] S058.20 [STD] [T1] Ruko, chalo, free and revive buttons
- [ ] S058.21 [MAX] [T1] Freed lines in three languages
- [ ] S058.22 [STD] [T1] Show the hostage timer and danger
- [ ] S058.23 [MAX] [T1] Bot rescues and marks
- [ ] S058.24 [STD] [T1] Measure ally help and safety
- [ ] S058.25 [STD] [T2] Phase gate: Gaonwale, bandhak aur saathi

### S058.01  Add civilians and their five states   [STD] [T1]
Goal:   Scenario civilians become people with id, health and a state of hiding, held, following, waiting or panicking.
Read:   src/core2/scenario.ts, src/core2/world.ts, docs/v2/IZZAT2.md
Change: src/core2/people.ts, src/core2/scenario.ts, src/core2/world.ts, test/core2/people.test.ts
Do:     1. Write the test "people: a scenario places hiding and held civilians" and assert both states survive createWorld2. 2. In src/core2/people.ts add Person with a discriminated state: hiding, held (guard id, deadline or null), following, waiting, panicking. 3. Extend the existing Scenario2 civilians {pos} entries with optional state and hp 100; world.ts builds a Person from each. Adults only in combat scenarios.
Check:  npm run test:one -- "people: a scenario places"
Expect: 1 pass, 0 fail
If stuck: If world.ts copies lists one by one, add the line there and keep the file in your commit.

### S058.02  Foe blasts hurt civilians, the soldier never does   [STD] [T1]
Goal:   A foe grenade lowers civilian health and downs them at zero, while no soldier shot, blade or blast changes it.
Read:   src/core2/damage.ts, src/core2/blast.ts, src/core2/throw.ts, src/core2/people.ts
Change: src/core2/damage.ts, src/core2/people.ts, test/core2/people.test.ts
Do:     1. Write the test "people: foe blast hurts, soldier never does": a foe frag 1 m away lowers health; a second downs them; emit civilianDown {id}. 2. In the same test fire INSAS, frag, C4 and khukri from the soldier at a full-health civilian: health stays 100, no event. 3. Route civilians through damage.ts: foe blasts apply to them; the existing soldier early return from phase 7 stays. 4. Burning ground from the soldier's fire bottle does them no damage.
Check:  npm run test:one -- "people: foe blast hurts"
Expect: 1 pass, 0 fail
If stuck: Show no wounds; a downed civilian is only a state and an event.

### S058.03  Freeing a held person takes 2 seconds   [STD] [T1]
Goal:   A held person is freed by a 2 s action beside them only after the guard is dead or surrendered.
Read:   src/core2/people.ts, src/core2/step.ts, docs/v2/mission-02.md
Change: src/core2/people.ts, src/core2/step.ts, src/core2/types.ts, test/core2/people.test.ts
Do:     1. Write the test "people: freeing needs no guard and 60 ticks": guard alive: nothing; dead or surrendered: from 1.6 m nothing, from 1.4 m 60 ticks frees; letting go resets. 2. Add input freePerson within 1.5 m; progress resets on release or a hit. 3. Freed becomes following; emit personFreed {id}. 4. Export canFree(world), used by the action itself; assert false with a living guard or from 1.6 m.
Check:  npm run test:one -- "people: freeing needs"
Expect: 1 pass, 0 fail
If stuck: The world steps 30 times a second.

### S058.04  Hostage deadline and guard behaviour   [MAX] [T1]
Goal:   A guarded person warns at 10 s and is lost at zero unless the guard is stopped; lost or downed people are counted for the mission fail rule.
Read:   src/core2/people.ts, src/core2/ai/states.ts
Change: src/core2/people.ts, src/core2/ai/states.ts, src/core2/types.ts, test/core2/people.test.ts
Do:     1. Write the test "people: a deadline warns at 10 s and then fails": deadline 30 s: warn at 600 ticks, hostageLost at 900; guard within 2 m; killing him cancels; lostCount 1 after loss, 2 after a civilian is downed. 2. The deadline runs only after the scenario starts it (trigger or alarm). 3. A guard stays within 2 m of his hostage and fights from there; on loss emit hostageLost, show nothing violent. 4. Add each lost or downed person once to world.lostPeople (types register); export lostCount(world, ids) for the fail rule personLost.
Check:  npm run test:one -- "people: a deadline warns"
Expect: 1 pass, 0 fail
If stuck: Do not damage the person's model or draw a gun at a head; it is only an event.

### S058.05  Followers keep 3 m and copy crouch   [MAX] [T1]
Goal:   Following people walk in a file about 3 m apart behind the soldier and crouch within half a second when he crouches.
Read:   src/core2/people.ts, src/core2/ai/nav.ts, src/core2/move.ts
Change: src/core2/people.ts, test/core2/people.test.ts
Do:     1. Write the test "people: three followers keep 3 m and crouch with him": walk 30 m round a wall; gaps 2 to 4.5 m; all crouched after 15 ticks. 2. Each follows the soldier's past path (breadcrumbs), the second behind the first; use nav.ts when a crumb is blocked. 3. Walk 2.2 m/s, run 4.2 to catch up beyond 8 m.
Check:  npm run test:one -- "people: three followers"
Expect: 1 pass, 0 fail
If stuck: Breadcrumbs prevent wall hugging failures; do not steer straight at the soldier.

### S058.06  Ruko makes followers hide   [MAX] [T1]
Goal:   On the ruko signal followers move to the nearest cover or bush within 6 m and wait there until called again.
Read:   src/core2/people.ts, src/core2/cover.ts, src/core2/conceal.ts
Change: src/core2/people.ts, src/core2/types.ts, src/core2/step.ts, test/core2/people.test.ts
Do:     1. Write the test "people: ruko sends them to cover, chalo resumes": after 3 s each, moved 6 m or less, is behind cover or in a bush; chalo resumes following. 2. Add inputs wait and follow affecting all followers within 30 m. 3. With nothing near, they crouch where they are. Waiting people use the concealment rule of src/core2/conceal.ts. 4. Export canSignal(world): a person following or waiting within 30 m; assert false at 31 m.
Check:  npm run test:one -- "people: ruko sends"
Expect: 1 pass, 0 fail
If stuck: Two people must not choose the same spot; keep 1 m apart.

### S058.07  Escorted people walk their own path   [MAX] [T1]
Goal:   An escorted person walks their scenario path, halts while the soldier is over 12 m ahead, resumes when he is nearer, and hides on ruko.
Read:   src/core2/people.ts, src/core2/scenario.ts, src/core2/ai/nav.ts, src/core2/conceal.ts
Change: src/core2/people.ts, src/core2/scenario.ts, test/core2/people.test.ts
Do:     1. Write the test "people: escorted walk their path, wait and hide": soldier 13 m ahead: stops; 11 m: walks; ruko: hides; chalo: finishes the 40 m path. 2. Add optional path (points) and speed (default 2.2 m/s) to a civilian entry; with a path the person follows it, not breadcrumbs. 3. Ahead means the soldier's nearest path point is more than 12 m farther along the path than the person. 4. Ruko uses the hiding of the last pocket within 6 m; chalo returns to the nearest path point.
Check:  npm run test:one -- "people: escorted walk"
Expect: 1 pass, 0 fail
If stuck: Escort steps of the mission read these people; keep one state, do not copy positions.

### S058.08  Civilians panic when a foe sees them   [MAX] [T1]
Goal:   A civilian seen by a foe within 20 m panics for 4 to 6 s, runs away from him, shouts, then waits.
Read:   src/core2/people.ts, src/core2/ai/senses.ts, src/core2/noise.ts
Change: src/core2/people.ts, src/core2/ai/senses.ts, test/core2/people.test.ts
Do:     1. Write the test "people: a seen civilian panics and draws notice": foe 15 m, clear sight: panicking, runs farther from him, 14 m noise, foe alert. 2. Over 10 seeds panic lasts 120 to 180 ticks, then waiting. A foe 22 m away causes no panic. 3. Give foes sight of people within 20 m using the existing cone and concealment tests. 4. Run directly away, avoiding walls, at 4.2 m/s; the shout raises that foe to alert.
Check:  npm run test:one -- "people: a seen civilian"
Expect: 1 pass, 0 fail
If stuck: Hiding people inside a building are unseen until a foe enters or has line of sight.

### S058.09  A freed person's line changes things   [MAX] [T1]
Goal:   A freed person says one line that opens a hidden cache or marks an objective done, as the scenario says.
Read:   src/core2/people.ts, src/core2/containers.ts, src/core2/objectives.ts, src/core2/scenario.ts
Change: src/core2/people.ts, src/core2/containers.ts, src/core2/objectives.ts, test/core2/people.test.ts
Do:     1. Write the test "people: a freed person changes things": one test, two people: the hidden cache opens only after the line; the objective becomes done; one personSaid each. 2. Add gift to a person in people.ts: none, revealCache (container id) or objective (id, done or moved point). 3. Add a hidden flag to containers in containers.ts; a hidden one cannot be opened. 4. Emit personSaid {id, lineId}; register the event in src/core2/types.ts.
Check:  npm run test:one -- "people: a freed person changes"
Expect: 1 pass, 0 fail
If stuck: Scenario gifts are read by people.ts; do not add a second list elsewhere.
Criteria: I4.2

### S058.10  Allies use the same AI on our side   [MAX] [T1]
Goal:   A jawan with side ours sees, takes cover and shoots enemy foes using the same state and combat code, and never shoots people or the soldier.
Read:   src/core2/ai/combat.ts, src/core2/ai/senses.ts, src/core2/ai/states.ts, src/core2/damage.ts
Change: src/core2/allies.ts, src/core2/ai/combat.ts, src/core2/ai/senses.ts, test/core2/allies.test.ts
Do:     1. Write the test "allies: a jawan fights foes and spares civilians": within 60 s foe health falls, the jawan is behind cover when firing, civilian and soldier unhurt. 2. Add side ours or theirs to the actor; combat target lists use the opposite side. 3. Allies hold fire if a civilian is within 1 m of the shot line. Foes treat allies as targets too.
Check:  npm run test:one -- "allies: a jawan fights"
Expect: 1 pass, 0 fail
If stuck: Ally shots are part of the soldier's side for the damage guard.

### S058.11  Allies follow and hold   [MAX] [T1]
Goal:   Jawans keep 3 to 8 m from the soldier out of combat, hold on ruko, and do not fire while he stays unseen.
Read:   src/core2/allies.ts, src/core2/ai/nav.ts
Change: src/core2/allies.ts, src/core2/step.ts, test/core2/allies.test.ts
Do:     1. Write the test "allies: jawans follow quietly and hold on ruko": walk past a routine guard crouched: no ally shot, 3 to 8 m; after ruko, he walks on 15 m and they stay. 2. Out of combat they follow and copy crouch; ruko holds them in cover. 3. They open fire only when a foe is in combat or the soldier fires.
Check:  npm run test:one -- "allies: jawans follow"
Expect: 1 pass, 0 fail
If stuck: Without fire discipline they ruin stealth; test the quiet walk first.

### S058.12  Allies go down and can be revived   [MAX] [T1]
Goal:   An ally at zero health lies downed for 30 s and a medical item held for 4 s brings him back to 30 health.
Read:   src/core2/allies.ts, src/core2/heal.ts, src/core2/downed.ts
Change: src/core2/allies.ts, src/core2/step.ts, src/core2/types.ts, test/core2/allies.test.ts
Do:     1. Write the test "allies: a downed jawan revives with a bandage": 120 ticks holding; one patti spent; 30 health. Untreated after 900 ticks he is out. 2. Add input reviveAlly within 1.5 m; cancelled by a hit or movement; uses the smallest carried bandage, first-aid or medkit. 3. Without any such item nothing happens. Out allies are removed with an event, never shown bleeding. 4. Export canRevive(world), used by the action itself; assert false from 1.6 m or with no medical item.
Check:  npm run test:one -- "allies: a downed jawan"
Expect: 1 pass, 0 fail
If stuck: Foes ignore a downed ally.

### S058.13  Tap targets, double tap marks   [STD] [T1]
Goal:   A single tap sets the soldier's own target and a double tap within 0.3 s marks the foe, keeping at most six marks.
Read:   src/core2/aim.ts, src/app2/controls2.ts, src/core2/step.ts, src/core2/allies.ts
Change: src/core2/allies.ts, src/app2/controls2.ts, src/core2/step.ts, test/app2/allies.test.ts
Do:     1. Write the test "allies: double tap marks, six at most" in test/app2: two taps 9 ticks apart mark; 12 apart only target; a seventh drops the oldest. 2. Add input mark {foe}; keep the existing tap target input. 3. Marks clear when the foe dies or surrenders. Civilians cannot be marked.
Check:  npm run test:one -- "allies: double tap marks"
Expect: 1 pass, 0 fail
If stuck: Send the target input on the first tap at once; do not delay it waiting for a second.
Criteria: E10.2

### S058.14  Marks: Tashi fires, jawans follow them   [MAX] [T1]
Goal:   Tashi fires at a marked foe 2 to 4 s after the mark with line of sight, and a jawan shoots a marked foe before others.
Read:   src/core2/allies.ts, src/core2/los.ts, src/core2/fire.ts
Change: src/core2/allies.ts, src/core2/scenario.ts, src/core2/ai/combat.ts, test/core2/allies.test.ts
Do:     1. Write the test "allies: Tashi fires 2 to 4 s after a mark": 20 seeds, delays 60 to 120 ticks; behind a high wall no shot; no foe ever targets him. 2. Add marksman ally: fixed post, dmr, cannot be seen by foes, range 200 m, fires only at marks, oldest first. 3. Delay from world rng; a shot uses the normal hit rule; 2.0 s before the next mark. 4. In the same test: a jawan seeing two foes, the farther marked, gives him his next three shots.
Check:  npm run test:one -- "allies: Tashi fires"
Expect: 1 pass, 0 fail
If stuck: Without line of sight keep the mark and say so once with event noShot.
Criteria: E10.2

### S058.15  Lane arena proves people and allies   [MAX] [T4]
Goal:   The arena run lane prints follow gap, hide time, panic count and ally shots before contact, all within limits.
Read:   tools/arena.ts, src/core2/people.ts, src/core2/allies.ts
Change: tools/arenas/lane.ts, tools/arena.ts, src/core2/scenarios/lane.ts
Do:     1. Add scenario lane: 100 m, walls, bushes, three held people, one jawan, Tashi's post, one patrolling guard; register lane in src/core2/scenarios/index.ts. 2. Put the script in tools/arenas/lane.ts and register arena lane in tools/arena.ts: free, lead, ruko as the guard passes, chalo, reach the end. 3. Print: max gap under 5 m, hide under 3 s, panics 0, ally shots before contact 0.
Check:  npm run arena -- lane
Expect: four rows OK, exit 0
If stuck: If panics occur, move bushes closer to the lane; do not blind the guard.

### S058.16  Draw civilians and their states   [MAX] [T5]
Goal:   Five villagers, one per state, stand apart from soldiers: no weapon, warm plain clothes, a green marker and their own pose.
Read:   src/render/field2/foes.ts, src/render/field2/soldier.ts, src/render/valley/soldier.ts, src/render/valley/rescue.ts
Change: src/render/field2/foes.ts, src/render/field2/world.ts, src/core2/scenarios/lane.ts
Do:     1. Reuse the body rig; give shawls, wool caps and no armour or gun, in colours unlike foes. 2. Poses: held sits hands in lap, hiding squats, following walks, waiting stands still, panicking runs hunched with hands on head. 3. Register the see-scene lane in src/web/scenes.ts. Soldier faces five villagers in a row, left to right: held, hiding, following, waiting, panicking.
Check:  SEE: npm run see -- lane --size 2400x1080; five villagers in a row, each with a green marker overhead and no weapon; sitting, squatting, walking, standing, hunched poses left to right
Expect: five clear poses
If stuck: No ropes, wounds or children threatened; follow docs/v2/IZZAT2.md.

### S058.17  Draw allies, marks and downed   [MAX] [T5]
Goal:   Allies wear our uniform with a marker, marked foes carry a numbered diamond, and a downed ally shows a revive ring.
Read:   src/render/field2/soldier.ts, src/app2/hud2.ts, src/core2/allies.ts
Change: src/render/field2/foes.ts, src/app2/hud2.ts, src/render/hud2.ts, src/core2/scenarios/lane.ts
Do:     1. Use the soldier model with a shoulder band for allies and a small name above. 2. Numbered diamonds 1 to 6 on marked foes, on screen and on the mini-map. 3. Downed ally lies on his side with a ring and countdown. Register the see-scene lane-allies in src/web/scenes.ts. One jawan standing, one downed, two marked foes.
Check:  SEE: npm run see -- lane-allies --size 2400x1080; standing jawan has shoulder band and name; two foes carry diamonds numbered 1 and 2; downed ally lies under a countdown ring
Expect: ally, marks, ring visible
If stuck: No blood on our soldiers.
Criteria: E10.2

### S058.18  Watch three people pass a guard   [MAX] [T5]
Goal:   In motion, the soldier leads three people along the lane, stops them in cover while a guard passes and moves on unseen.
Read:   src/core2/scenarios/lane.ts, src/core2/people.ts, src/render/field2/foes.ts
Change: src/core2/scenarios/lane.ts, src/render/field2/foes.ts, src/core2/people.ts
Do:     1. Register the watch-scenario lane-lead in src/web/scenes.ts. Free three, walk, ruko before the guard, wait, chalo, reach the end. 2. Smooth turns and stance changes so nobody snaps or slides. 3. Capture 45 s.
Check:  WATCH: npm run watch -- lane-lead 45; three people walk in file behind, all three duck into cover, the guard walks past them, all three rise and reach the end
Expect: all pass unseen
If stuck: Fix movement in rules if they clip walls, not only the drawing.

### S058.19  Voices and cues for people and allies   [MAX] [T5]
Goal:   Freed, alarm cry, far rifle crack, ally down and ally revived exist as five distinct synthesised cues.
Read:   src/web/mixer.ts, src/web/play2.ts, src/audio/sfx.ts, tools/hear.ts
Change: src/audio/people.ts, src/web/play2.ts, src/web/cues.ts
Do:     1. In src/audio/people.ts add cues: freed chime, short alarmed cry, distant rifle crack with echo, ally down low tone, revive rising tone. 2. Play them from personFreed, panic, Tashi shot, downed and revived events. 3. Register the hear-cue people in src/web/cues.ts playing the five in that order, 1 s apart. 4. Export one function from src/audio/people.ts mapping game events to cue names; play2 and the hear-cue people both go through it. 5. The hear-cue people feeds it scripted events in the order heard, never calling a recipe directly.
Check:  HEAR: npm run hear -- people; five distinct sounds; the rifle crack sounds far with an echo; the cry is short, not distressing
Expect: five sounds, far echo
If stuck: No recorded speech or files; words appear as text.

### S058.20  Ruko, chalo, free and revive buttons   [STD] [T1]
Goal:   Context buttons offer Chhudao, Uthao and Ruko or Chalo exactly when each can be used.
Read:   src/app2/controls2.ts, src/app2/hud2.ts, src/core2/people.ts, src/core2/allies.ts
Change: src/app2/controls2.ts, src/app2/hud2.ts, test/app2/people.test.ts
Do:     1. Write the test "people: buttons appear only when usable": guard alive or 1.6 m hides free; no medicine or 1.6 m hides revive; follower at 31 m hides ruko. 2. Show buttons from canFree, canRevive and canSignal; do not repeat their distance or item rules. 3. Ruko toggles to Chalo after use; hold actions show progress. 4. In the same test, pressing each shown button through controls2 puts freePerson, reviveAlly, wait or follow in Input2.
Check:  npm run test:one -- "people: buttons appear"
Expect: 1 pass, 0 fail
If stuck: Place them in the thumb zone without covering the fire control.

### S058.21  Freed lines in three languages   [MAX] [T1]
Goal:   Each freed person's line appears as a subtitle in Hinglish, Hindi or English, and the revealed cache gets a map pin.
Read:   src/app2/hud2.ts, docs/v2/PEOPLE.md, src/core2/scenarios/lane.ts, src/core/data/strings.ts
Change: src/app2/hud2.ts, src/core2/scenarios/lane.ts, test/app2/people.test.ts
Do:     1. Write the test "people: freed line shows text and a cache pin": view holds the line 4 s; pin at the revealed container; three language rows exist. 2. Write three lane lines, plain and warm, one naming hidden ammunition; put them in three languages in src/core/data/strings.ts. 3. Add button words Chhudao, Uthao, Ruko, Chalo.
Check:  npm run test:one -- "people: freed line shows"
Expect: 1 pass, 0 fail
If stuck: No real place, unit or religion in any line.
Criteria: I4.2

### S058.22  Show the hostage timer and danger   [STD] [T1]
Goal:   The HUD view carries the sooner hostage deadline in seconds, a screen direction relative to look and an urgent flag under 10 s.
Read:   src/app2/hud2.ts, src/core2/people.ts, design2/screens.json, src/app2/look.ts
Change: src/app2/hud2.ts, src/render/hud2.ts, test/app2/people.test.ts
Do:     1. Write the test "people: deadline shows seconds and arrow": none: nothing; two deadlines 25 s and 40 s: shows 25; turning look 90 degrees turns the arrow 90; 9 s is urgent. 2. Add the view fields to the pure HUD layout and draw them near the objective. 3. Flag urgency with a pulsing shape as well as red.
Check:  npm run test:one -- "people: deadline shows seconds"
Expect: 1 pass, 0 fail
If stuck: With two deadlines show the sooner one.

### S058.23  Bot rescues and marks   [MAX] [T1]
Goal:   The test player frees three people, takes the revealed cache, marks the last guard for Tashi and reaches the end.
Read:   src/core2/bot2.ts, src/core2/scenarios/lane.ts, src/core2/allies.ts
Change: src/core2/bot2.ts, src/core2/scenarios/lane.ts, test/core2/allies.test.ts
Do:     1. Write the test "allies: the bot rescues, marks and finishes": within 180 s all three alive at the end, cache opened, the marked guard shot by Tashi. 2. Teach bot2: kill or pass guards, hold free, say ruko near guards, open revealed containers. 3. Teach it to double-tap a guard it cannot reach.
Check:  npm run test:one -- "allies: the bot rescues"
Expect: 1 pass, 0 fail
If stuck: If Tashi has no line of sight to the marked guard, move his post in the scenario.
Criteria: E10.2, I4.2

### S058.24  Measure ally help and safety   [STD] [T1]
Goal:   Over 30 seeded lane fights no civilian is harmed by our side, and one jawan raises the bot's survival.
Read:   src/core2/scenarios/lane.ts, src/core2/bot2.ts, src/core2/people.ts
Change: test/core2/allies.test.ts, src/core2/allies.ts
Do:     1. Write the test "allies: 30 fights, civilians safe, ally helps": count our-side damage to people as 0; survivals with jawan at least equal without plus 3. 2. Run both variants with the same seeds. 3. If the jawan does too much or nothing, tune only his skill number.
Check:  npm run test:one -- "allies: 30 fights"
Expect: 1 pass, 0 fail
If stuck: Jawan skill 0.6 is the bandookchi value; start there.

### S058.25  Phase gate: Gaonwale, bandhak aur saathi   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S058/spec.md, specs/S058/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S058/tasks.md, docs/v2/SCORE.md, specs/S058/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
