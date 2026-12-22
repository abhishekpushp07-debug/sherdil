# S015 Toli, shor aur radio: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S015.01 [STD] [T1] Group foes into squads
- [ ] S015.02 [STD] [T1] Declare entry points
- [ ] S015.03 [STD] [T1] A man who knows, shouts
- [ ] S015.04 [STD] [T1] A squad knows its own mood
- [ ] S015.05 [STD] [T1] Squadmates within earshot wake
- [ ] S015.06 [STD] [T1] Knowledge travels only by voice
- [ ] S015.07 [STD] [T1] Radio carries news between squads
- [ ] S015.08 [STD] [T1] Give each member a job
- [ ] S015.09 [STD] [T1] Keep four to eight metres apart
- [ ] S015.10 [STD] [T1] Split the line into halves
- [ ] S015.11 [STD] [T1] Bound forward by turns
- [ ] S015.12 [STD] [T1] Cover the flanker with fire
- [ ] S015.13 [STD] [T1] The caller stays at the back
- [ ] S015.14 [STD] [T1] Call for help after eight seconds
- [ ] S015.15 [STD] [T1] Help takes forty to sixty seconds
- [ ] S015.16 [STD] [T1] Enter only from a fair place
- [ ] S015.17 [STD] [T1] The new squad walks in briefed
- [ ] S015.18 [STD] [T1] A Sardar takes over the radio
- [ ] S015.19 [STD] [T1] The test player hunts the radio
- [ ] S015.20 [STD] [T4] Arena for who learns what
- [ ] S015.21 [STD] [T1] Show the player the call
- [ ] S015.22 [STD] [T4] Two hundred arrivals, none unfair
- [ ] S015.23 [MAX] [T5] Watch a squad work together
- [ ] S015.24 [STD] [T1] Put squads into replays
- [ ] S015.25 [STD] [T2] Phase gate: Toli, shor aur radio

### S015.01  Group foes into squads   [STD] [T1]
Goal:   Each scenario foe belongs to a squad with members, shared last-known position and a state.
Read:   src/core2/scenario.ts, src/core2/types.ts
Change: src/core2/types.ts, src/core2/scenario.ts, src/core2/ai/squad.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: members are grouped on load": two squads of 3 and 4 load with their ids; a foe in no squad forms his own; state calm. 2. Squad {id, members, lastKnown, state calm, engaged or searching, combatSeconds}. 3. Build squads in createWorld2 from a squad id on scenario foes.
Check:  npm run test:one -- "squad: members are grouped on load"
Expect: 1 pass, 0 fail
If stuck: Squad is plain data on the world, updated by functions.
Criteria: F3.1

### S015.02  Declare entry points   [STD] [T1]
Goal:   A scenario lists entry points of three kinds, and bad ones are reported.
Read:   src/core2/scenario.ts
Change: src/core2/scenario.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: entry points are checked on load": an edge point inside the map middle or a point inside cover yields a problem with its id; three good ones none. 2. entries: {id, x, y, kind edge, door or vehicle}. 3. Edge entries lie within 2 m of the border. 4. checkScenario returns these problems; it does not throw.
Check:  npm run test:one -- "squad: entry points are checked on load"
Expect: 1 pass, 0 fail
If stuck: Scenarios without entries get none, and then no reinforcements.
Criteria: F9.1

### S015.03  A man who knows, shouts   [STD] [T1]
Goal:   A foe turning alert or combat shouts once and the shout makes noise.
Read:   src/core2/ai/states.ts, src/core2/noise.ts, docs/v2/SENSES.md
Change: src/core2/ai/squad.ts, src/core2/noise.ts, test/core2/squad.test.ts, src/core2/data/index.ts
Do:     1. Write the test "squad: an alerted man shouts once": turning alert gives one shout event and one noise of radius 25 marked by him; staying alert gives none. 2. Add event shout {id, point} and Sound kind shout radius 25. 3. Emit on entering alert or combat from a calmer state. 4. Put shout 25 m, radio 2 s, call at 8 s, kneel 3 s, arrival 40 to 60 s in SQUAD in data/index.ts.
Check:  npm run test:one -- "squad: an alerted man shouts once"
Expect: 1 pass, 0 fail
If stuck: A foe killed the same tick does not shout.
Criteria: C9.1

### S015.04  A squad knows its own mood   [STD] [T1]
Goal:   A squad is calm, engaged or searching according to its living members.
Read:   src/core2/ai/squad.ts, src/core2/ai/states.ts, src/core2/types.ts
Change: src/core2/ai/squad.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: mood follows the members": any member fighting: engaged; none fighting but one alert: searching; all routine: calm, lastKnown cleared, combatSeconds 0. 2. Add squadStep(world, dt) setting the state from member states each tick. 3. Dead members are ignored; an empty squad is calm.
Check:  npm run test:one -- "squad: mood follows the members"
Expect: 1 pass, 0 fail
If stuck: lost counts as fighting.
Criteria: F3.1

### S015.05  Squadmates within earshot wake   [STD] [T1]
Goal:   A shout puts squadmates within 25 metres on alert with the shouter's last-known point.
Read:   src/core2/ai/squad.ts, src/core2/ai/states.ts, docs/v2/SENSES.md
Change: src/core2/ai/squad.ts, src/core2/step.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: a shout alerts mates within twenty five metres": mate at 24 m becomes alert with the same lastKnown; mate at 26 m stays routine. 2. shoutStep: living squadmates within 25 m get lastKnown, aware at least 70, state alert. 3. Call squadStep, then shoutStep, inside the ai system of step2 after thinkStep.
Check:  npm run test:one -- "squad: a shout alerts mates within twenty five metres"
Expect: 1 pass, 0 fail
If stuck: They do not shout again in a chain unless they themselves reach combat by sight.
Criteria: C9.1

### S015.06  Knowledge travels only by voice   [STD] [T1]
Goal:   A squad's shared position comes only from a shout or a radio, never from the living soldier.
Read:   src/core2/ai/squad.ts, src/core2/ai/senses.ts, src/core2/ai/states.ts
Change: src/core2/ai/squad.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: nothing is shared without shout or radio": one man sees; a mate 40 m off and another squad keep lastKnown null for 30 s. 2. Cases: squad.lastKnown equals the shout point; the shouter later sees the soldier move without a new shout and it stays. 3. Write squad.lastKnown only from shout and radio.
Check:  npm run test:one -- "squad: nothing is shared without shout or radio"
Expect: 1 pass, 0 fail
If stuck: combat.ts and flank.ts already aim at the foe's own lastKnown; do not edit them here.
Criteria: F3.3

### S015.07  Radio carries news between squads   [STD] [T1]
Goal:   A living radio man or Sardar passes the squad's knowledge to other squads after two seconds.
Read:   src/core2/ai/squad.ts, docs/v2/ENEMIES.md
Change: src/core2/ai/squad.ts, src/core2/types.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: radio news needs a living radio man": with radio man: other squad alert with lastKnown 2 s later; with him dead: nothing; a hit on him at 1 s delays it to 3 s. 2. Archetypes radiowala and sardar can transmit, after SQUAD radio seconds. 3. Add event radio {from, state start or done}; the receiving squad's members turn alert.
Check:  npm run test:one -- "squad: radio news needs a living radio man"
Expect: 1 pass, 0 fail
If stuck: Two seconds is our choice; a hit on the sender restarts it.
Criteria: F3.3

### S015.08  Give each member a job   [STD] [T1]
Goal:   A squad assigns line, flank, support, command and overwatch jobs from its members' archetypes.
Read:   src/core2/ai/squad.ts, docs/v2/ENEMIES.md, src/core2/data/index.ts
Change: src/core2/ai/squad.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: jobs follow the archetypes": bandookchi line, dhaava flank, golabaaz and machinegun support, radiowala command, nishanchi overwatch; a squad of dhaavas keeps one line. 2. Start from the FOES2 squad field; assign on engage and reassign on a death. 3. If no line remains, the healthiest flanker takes line.
Check:  npm run test:one -- "squad: jobs follow the archetypes"
Expect: 1 pass, 0 fail
If stuck: Sentry and crew keep their field; only line and flank move.
Criteria: F3.1

### S015.09  Keep four to eight metres apart   [STD] [T1]
Goal:   Squad members choose cover and walk so that they stay 4 to 8 metres from their nearest mate.
Read:   src/core2/ai/combat.ts, src/core2/ai/squad.ts
Change: src/core2/ai/combat.ts, src/core2/ai/squad.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: spacing stays between four and eight" with these cases. 2. Cases: six men, 20 s of fight over 20 seeds: 500 or more samples; nearest mate 4 to 8 m in 90 percent, never under 2 m. 3. Add a spacing term to cover scoring: penalty under 4 m or over 8 m from the nearest mate. 4. Walking mates within 3 m wait 0.5 s for the one ahead.
Check:  npm run test:one -- "squad: spacing stays between four and eight"
Expect: 1 pass, 0 fail
If stuck: Flankers are excluded from the upper bound.
Criteria: F3.1

### S015.10  Split the line into halves   [STD] [T1]
Goal:   An engaged squad splits its line men into two halves, one firing and one moving.
Read:   src/core2/ai/squad.ts
Change: src/core2/ai/squad.ts, src/core2/types.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: the line splits into fire and move" with these cases. 2. Cases: four line men give halves of two; one half is flagged move, the other fire; three men give two and one. 3. Add half a or b and order fire or move to each line member. 4. Split by position left and right of the line to lastKnown.
Check:  npm run test:one -- "squad: the line splits into fire and move"
Expect: 1 pass, 0 fail
If stuck: One man alone is always fire.
Criteria: F3.2

### S015.11  Bound forward by turns   [STD] [T1]
Goal:   Halves swap every 3 to 5 seconds, and while one moves the other fires from cover.
Read:   src/core2/ai/squad.ts, src/core2/ai/combat.ts
Change: src/core2/ai/squad.ts, src/core2/ai/combat.ts, src/core2/types.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: halves swap and never both move" with these cases. 2. Cases: over 60 s: swaps every 3 to 5 s; 50 or more move samples, 95 percent with the other half up or firing; the squad's mean distance falls 8 m. 3. Seeded swap timer. 4. move half: take the next cover 4 to 8 m nearer, stopping 12 m short of lastKnown. 5. fire half: shorter down time, 0.8 s, and no relocation.
Check:  npm run test:one -- "squad: halves swap and never both move"
Expect: 1 pass, 0 fail
If stuck: Protection rules from phase 13 still apply to movers.
Criteria: F3.2

### S015.12  Cover the flanker with fire   [STD] [T1]
Goal:   While a flanker moves, support and line men keep shooting at the last-known place.
Read:   src/core2/ai/squad.ts, src/core2/ai/combat.ts, src/core2/ai/flank.ts
Change: src/core2/ai/squad.ts, src/core2/ai/combat.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: fire goes on while the flanker runs": in a flank run of 3 s or more, 5 or more shots at lastKnown from others, gaps under 2 s. 2. When a flanker starts, set order fire on the rest until he arrives. 3. Allow the blind fire of combat.ts when they lack sight, at the last-known point only.
Check:  npm run test:one -- "squad: fire goes on while the flanker runs"
Expect: 1 pass, 0 fail
If stuck: Blind fire stays at 15 percent accuracy.
Criteria: F3.2

### S015.13  The caller stays at the back   [STD] [T1]
Goal:   A command member picks cover farther from the soldier than the squad's line.
Read:   src/core2/ai/combat.ts, src/core2/ai/squad.ts
Change: src/core2/ai/combat.ts, src/core2/ai/squad.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: the commander hangs back": after 5 s of fight the radio man is at least 5 m farther from lastKnown than the line average. 2. Cover scoring for command prefers distance from lastKnown, within 20 m of the squad. 3. Reuse the score function of combat.ts with a command weight.
Check:  npm run test:one -- "squad: the commander hangs back"
Expect: 1 pass, 0 fail
If stuck: He still fights if the soldier comes within 15 m.
Criteria: F3.1

### S015.14  Call for help after eight seconds   [STD] [T1]
Goal:   After 8 seconds of combat a living radio man kneels and calls once.
Read:   src/core2/ai/squad.ts, src/core2/ai/states.ts, docs/v2/ENEMIES.md
Change: src/core2/ai/squad.ts, src/core2/types.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: the call starts at eight seconds" with these cases. 2. Cases: call starts at 8 s of squad combat, tell act "call" 3 s before it is sent; killed during it, no reinforcement; squad without radio never calls. 3. Read SQUAD times; count combatSeconds while any member is in combat or lost. 4. Use startTell(world, foe, "call", 3); add event call {squad, stage start, sent or cut} and pose kneel.
Check:  npm run test:one -- "squad: the call starts at eight seconds"
Expect: 1 pass, 0 fail
If stuck: 3 s of kneeling is our choice; it is the chance to stop him.
Criteria: C9.2

### S015.15  Help takes forty to sixty seconds   [STD] [T1]
Goal:   A sent call brings one squad after a seeded 40 to 60 seconds, within the mission's cap.
Read:   src/core2/ai/squad.ts, src/core2/scenario.ts
Change: src/core2/ai/squad.ts, src/core2/scenario.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: help arrives between forty and sixty seconds": arrival 40 to 60 s after sent; cap 1 gives one squad however many callers; same seed same time. 2. Scenario has reinforcements: {cap, squads of archetype lists}. 3. Seed the delay from SQUAD arrival; queue {due} on the world; drop further calls over cap.
Check:  npm run test:one -- "squad: help arrives between forty and sixty seconds"
Expect: 1 pass, 0 fail
If stuck: Default cap 1.
Criteria: C9.2

### S015.16  Enter only from a fair place   [STD] [T1]
Goal:   Reinforcements choose an entry point at least 25 metres from the soldier and out of his sight.
Read:   src/core2/ai/squad.ts, src/core2/los.ts
Change: src/core2/ai/squad.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: the entry is far and unseen": near or visible entries are skipped; with none fair the squad waits and tries each second. 2. chooseEntry(world, seed rng): filter distance 25 m or more and no line of sight from the soldier. 3. Pick the one nearest the calling squad.
Check:  npm run test:one -- "squad: the entry is far and unseen"
Expect: 1 pass, 0 fail
If stuck: Phase 17 moves this rule to spawn.ts and limits the sight test to 150 m.
Criteria: F9.1

### S015.17  The new squad walks in briefed   [STD] [T1]
Goal:   Arriving men appear at one entry point, know the radioed position and move there on alert.
Read:   src/core2/ai/squad.ts, src/core2/world.ts
Change: src/core2/ai/squad.ts, src/core2/step.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: newcomers arrive alert and briefed": due squad exists at the entry, state alert, lastKnown equals the radioed point, not the soldier's position now. 2. Create foes with the same constructor createWorld2 uses, 1 m apart. 3. Emit event arrive {squad, entry}.
Check:  npm run test:one -- "squad: newcomers arrive alert and briefed"
Expect: 1 pass, 0 fail
If stuck: A doorway fits one at a time; delay each by 0.5 s.
Criteria: F9.1, C9.2

### S015.18  A Sardar takes over the radio   [STD] [T1]
Goal:   When the radio man is dead a living Sardar can still make the call.
Read:   src/core2/ai/squad.ts, docs/v2/ENEMIES.md
Change: src/core2/ai/squad.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: the sardar can call too": no radio man, living Sardar: call at 8 s; both alive: only one call. 2. Choose caller: radiowala first, else sardar. 3. A call already sent is never repeated by the other.
Check:  npm run test:one -- "squad: the sardar can call too"
Expect: 1 pass, 0 fail
If stuck: If cap remains, a new call needs 30 more combat seconds.
Criteria: C9.2

### S015.19  The test player hunts the radio   [STD] [T1]
Goal:   The test player taps a visible radio man first and so often stops the call.
Read:   src/core2/bot2.ts, src/core2/aim.ts, src/core2/ai/squad.ts
Change: src/core2/bot2.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: the bot picks the radio man": radio man visible behind a nearer rifleman: bot2 sends the tap target for the radio man. 2. bot2 sets the tap-to-target input of phase 5 on any visible radiowala. 3. Otherwise leave target choice to the rules.
Check:  npm run test:one -- "squad: the bot picks the radio man"
Expect: 1 pass, 0 fail
If stuck: Use only visible foes.
Criteria: C9.2

### S015.20  Arena for who learns what   [STD] [T4]
Goal:   An arena shows the shout radius and that distant squads learn only by radio.
Read:   tools/arena.ts, src/core2/ai/squad.ts
Change: tools/arenas/share.ts, tools/arena.ts
Do:     1. Arena "share": mates at 10, 24, 26, 60 m, second squad at 80 m; 20 seeds, radio alive and dead. 2. Print who is alert at 5 s. 3. Fail unless 10 and 24 are, 26 and 60 are not, and squad two only with radio. 4. End with "arena share: OK checked N", N counting seed cases; print FAIL if N is under 40.
Check:  npm run arena -- share
Expect: arena share: OK checked 40 or more
If stuck: Keep the far men out of sight of the soldier or they learn by seeing.
Criteria: C9.1, F3.3

### S015.21  Show the player the call   [STD] [T1]
Goal:   Each call stage and arrival is an event the screen can show with its place.
Read:   src/core2/ai/squad.ts, src/core2/types.ts, docs/v2/enemy-radiowala.md
Change: src/core2/types.ts, src/core2/ai/squad.ts, test/core2/squad.test.ts
Do:     1. Write the test "squad: call events carry place and time": start, sent or cut, and arrive each carry squad id and point; sent carries seconds until arrival. 2. Add x, y to call events and eta to sent. 3. Phase 18 and 19 read these; add no drawing here.
Check:  npm run test:one -- "squad: call events carry place and time"
Expect: 1 pass, 0 fail
If stuck: eta is whole seconds.
Criteria: C9.2

### S015.22  Two hundred arrivals, none unfair   [STD] [T4]
Goal:   Over 200 seeds every reinforcement is far, unseen, on an entry point and on time.
Read:   tools/arena.ts, src/core2/ai/squad.ts
Change: tools/arenas/entry.ts, tools/arena.ts
Do:     1. Arena "entry": 80 x 80 m, six entry points, soldier wandering by seed, radio man immortal. 2. Per arrival print distance, sight, delay. 3. Fail on any under 25 m, visible, off an entry, or outside 40 to 60 s after sent. 4. End with "arena entry: OK checked N", N counting arrivals; print FAIL if N is under 200.
Check:  npm run arena -- entry
Expect: arena entry: OK checked 200 or more
If stuck: A waiting squad may exceed 60 s only when no fair entry existed; print those.
Criteria: F9.1, C9.2

### S015.23  Watch a squad work together   [MAX] [T5]
Goal:   A frame sheet shows a squad bounding forward, spaced, one half firing while the other moves.
Read:   tools/arena-draw.ts, tools/arena.ts, src/core2/ai/squad.ts
Change: tools/arenas/bound.ts, tools/arena.ts, tools/arena-draw.ts
Do:     1. Arena "bound": four bandookchi, one dhaava, soldier behind a wall 35 m off, 20 s. 2. Draw each half in its own colour, shots as lines. 3. Print mean spacing and the share of frames with both halves moving; fail outside 4 to 8 m or above 5 percent.
Check:  WATCH: node tools/arena.ts bound --sheet; the two colours move in turns, the still colour shows shot lines, men stay apart, one swings to the side.
Expect: alternating movement with fire
If stuck: If both halves move in one frame, the swap guard is wrong.
Criteria: F3.1, F3.2

### S015.24  Put squads into replays   [STD] [T1]
Goal:   Changing squad state, lastKnown, orders or pending call changes the world fingerprint, so replays notice it.
Read:   src/core2/fingerprint.ts, test/core2/fingerprint.test.ts
Change: src/core2/fingerprint.ts, test/core2/fingerprint.test.ts, test/golden2.json
Do:     1. Write the test "fingerprint: squad knowledge and calls count": two equal worlds differ only in squad state, lastKnown, orders or pending call, one field at a time; each gives another fingerprint. 2. Add those fields to src/core2/fingerprint.ts, iterating in id order, numbers rounded to 0.01. 3. Run npm run golden2, note which runs moved and why, then rewrite test/golden2.json with UPDATE_GOLDEN=1. 4. Run npm run golden2 twice without the variable.
Check:  npm run test:one -- "fingerprint: squad knowledge and calls count"
Expect: 1 pass, 0 fail
If stuck: Two runs of one seed that differ mean state outside the world. Fix that before recording.

### S015.25  Phase gate: Toli, shor aur radio   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S015/spec.md, specs/S015/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S015/tasks.md, docs/v2/SCORE.md, specs/S015/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
