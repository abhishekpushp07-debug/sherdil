Converged 2026-12-22

# P029 Revive: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P029.01 [ASTRA] [T1] Add the revived flag to the world
- [x] P029.02 [ASTRA] [T1] Restore health on revive
- [x] P029.03 [ASTRA] [T1] Allow only one revive
- [x] P029.04 [ASTRA] [T1] Revive only after health loss
- [x] P029.05 [ASTRA] [T1] Push nearby walkers away
- [x] P029.06 [ASTRA] [T1] Leave fixed and far enemies alone
- [x] P029.07 [ASTRA] [T1] Block damage during safe time
- [x] P029.08 [ASTRA] [T1] End the safe time after three seconds
- [x] P029.09 [ASTRA] [T3] Prove the golden file is unchanged
- [x] P029.10 [SOL] [T1] Prove the bot never revives
- [x] P029.11 [SOL] [T1] Decide when to offer a revive
- [x] P029.12 [SOL] [T1] Count down five seconds
- [x] P029.13 [SOL] [T1] Draw the offer panel and ring
- [x] P029.14 [SOL] [T1] Add the offer button words
- [x] P029.15 [SOL] [T1] Turn taps into accept or refuse
- [x] P029.16 [SOL] [T1] Revive after a watched ad
- [x] P029.17 [SOL] [T1] Treat a failed ad as refusal
- [x] P029.18 [SOL] [T1] Stop the ring while the ad plays
- [x] P029.19 [SOL] [T1] Send no thanks to the lose path
- [x] P029.20 [SOL] [T1] Ignore a second tap on accept
- [x] P029.26 [SOL] [T1] Label the offline second chance truthfully
- [x] P029.21 [SOL] [T5] Open the offer on first death (repaired)
- [x] P029.22 [SOL] [T5] Return to play after accepting
- [x] P029.23 [SOL] [T1] Finish the mission after refusing
- [x] P029.24 [SOL] [T1] Offer nothing on the second death
- [x] P029.27 [SOL] [T1] Keep simultaneous bridge and health losses final
- [x] P029.28 [SOL] [T1] Replay a health revival at its exact tick
- [x] P029.29 [SOL] [T1] Record accepted revivals from live play
- [x] P029.30 [SOL] [T1] Keep the soldier visible beneath the decision
- [x] P029.31 [SOL] [T1] Refresh the 3D field on same-tick recovery
- [x] P029.25 [SOL] [T2] Phase gate: converge phase 29

### P029.01  Add the revived flag to the world   [ASTRA] [T1]
Goal:   Every world starts with revived false and no safe time.
Read:   src/core/types.ts, src/core/sim.ts
Change: src/core/types.ts, src/core/sim.ts, test/core.test.ts
Do:     1. Write the test "revive: a new world is not revived and has no safe time". 2. Add revived as boolean and safe as seconds to the World type. 3. Set false and 0 in createWorld. 4. Add nothing to fingerprint in run.ts.
Check:  npm run test:one -- "revive: a new world"
Expect: 1 pass, 0 fail.
If stuck: The compiler lists other places that build a World by hand; fix only createWorld unless one fails.

### P029.02  Restore health on revive   [ASTRA] [T1]
Goal:   revive(world) brings a fallen soldier back at 60 percent health.
Read:   src/core/types.ts, src/core/sim.ts
Change: src/core/sim.ts, test/core.test.ts
Do:     1. Write the test "revive: health returns at sixty percent". 2. Add revive(w) returning true or false. 3. Set hp to 60 percent of maxHp, status to playing and revived to true. 4. In the test set hp to 0 and status to lost first.
Check:  npm run test:one -- "revive: health returns"
Expect: 1 pass, 0 fail.
If stuck: Use maxHp and not PLAYER.hp, because a helmet raises the maximum.

### P029.03  Allow only one revive   [ASTRA] [T1]
Goal:   A second call to revive changes nothing.
Read:   src/core/sim.ts
Change: src/core/sim.ts, test/core.test.ts
Do:     1. Write the test "revive: a second revive is refused". 2. Return false at once when revived is already true. 3. Assert hp stays 0 and status stays lost after the refused call. 4. Change nothing else in the world on refusal. 5. Assert that enemy positions are also the same before and after the refused call.
Check:  npm run test:one -- "revive: a second revive"
Expect: 1 pass, 0 fail.
If stuck: Check the flag before any change is made to health or enemies.

### P029.04  Revive only after health loss   [ASTRA] [T1]
Goal:   revive is refused while alive, after a win, or after a leak loss.
Read:   src/core/sim.ts, src/core/goals.ts
Change: src/core/sim.ts, test/core.test.ts
Do:     1. Write the test "revive: refused unless health reached zero". 2. Require status lost and hp at or below 0. 3. Test a hold mission lost by leaks with health left. 4. Assert revived stays false in every refused case.
Check:  npm run test:one -- "revive: refused unless"
Expect: 1 pass, 0 fail.
If stuck: A hold mission can be lost with full health, and reviving it would not fix the leaks.

### P029.05  Push nearby walkers away   [ASTRA] [T1]
Goal:   Walking enemies within 200 px are moved 150 px further out.
Read:   src/core/sim.ts, src/core/data/enemies.ts
Change: src/core/sim.ts, test/core.test.ts
Do:     1. Write the test "revive: near walkers are pushed away". 2. For each enemy with speed above 0 within 200 px, move it 150 px straight away from the soldier. 3. For an enemy on the exact same point push it north. 4. Clear any aim line it was holding.
Check:  npm run test:one -- "revive: near walkers"
Expect: 1 pass, 0 fail.
If stuck: Dividing by a zero distance gives not-a-number positions that break the whole world.

### P029.06  Leave fixed and far enemies alone   [ASTRA] [T1]
Goal:   Bunkers and far enemies stay put, and pushed ones stay on the map.
Read:   src/core/sim.ts
Change: src/core/sim.ts, test/core.test.ts
Do:     1. Write the test "revive: bunkers and far enemies do not move". 2. Assert a bunker at 100 px and a sipahi at 250 px keep their positions. 3. Clamp every pushed position inside the map size. 4. Assert an enemy near a corner stays inside.
Check:  npm run test:one -- "revive: bunkers and far"
Expect: 1 pass, 0 fail.
If stuck: Bunkers have speed 0 and are targets, so moving one would change the mission.

### P029.07  Block damage during safe time   [ASTRA] [T1]
Goal:   While safe time is above zero the soldier takes no damage.
Read:   src/core/combat.ts, src/core/sim.ts
Change: src/core/combat.ts, src/core/sim.ts, test/core.test.ts
Do:     1. Write the test "revive: no damage for three seconds". 2. Set safe to 3 in revive. 3. Return from hurtPlayer before any change when safe is above 0. 4. Assert no hurt event and no change to stats. 5. Cover both a bullet and a shell, since both go through hurtPlayer.
Check:  npm run test:one -- "revive: no damage"
Expect: 1 pass, 0 fail.
If stuck: Return before the hurt event, or the screen still flashes red.

### P029.08  End the safe time after three seconds   [ASTRA] [T1]
Goal:   Damage works again once three seconds of play have passed.
Read:   src/core/sim.ts
Change: src/core/sim.ts, test/core.test.ts
Do:     1. Write the test "revive: damage returns after three seconds". 2. Lower safe by DT in step, never below 0. 3. Step 91 ticks in the test, then call hurtPlayer. 4. Keep safe unchanged while the world is choosing cards.
Check:  npm run test:one -- "revive: damage returns"
Expect: 1 pass, 0 fail.
If stuck: Thirty additions of one thirtieth are not exactly 1, so test at 91 ticks rather than 90.

### P029.09  Prove the golden file is unchanged   [ASTRA] [T3]
Goal:   All 20 missions still match their fingerprints when revive is never used.
Read:   src/core/sim.ts, src/core/run.ts
Change: src/core/sim.ts
Do:     1. Add a doc comment on revive saying it is never called by step or the bot. 2. Run the golden test without writing a new golden file. 3. If any mission differs, find the changed line and fix it. 4. Do not run the export tool.
Check:  npm run test:golden
Expect: 1 pass, 0 fail.
If stuck: A difference means safe or revive affects normal play, which is a bug and not a reason to re-record.

### P029.10  Prove the bot never revives   [SOL] [T1]
Goal:   Automated runs end a lost mission as lost and never revive.
Read:   src/core/run.ts, src/core/bot.ts
Change: test/core.test.ts
Do:     1. Write the test "revive: the bot run never revives". 2. Run mission 7 with several seeds using runMission. 3. Assert revived is false on every final world. 4. Assert neither run.ts nor bot.ts calls revive by reading their source text.
Check:  npm run test:one -- "revive: the bot run"
Expect: 1 pass, 0 fail.
If stuck: Do not add any revive option to the bot or the sim tool.

### P029.11  Decide when to offer a revive   [SOL] [T1]
Goal:   A pure function says whether the offer screen should open.
Read:   src/core/types.ts
Change: src/app/revive.ts, test/app/revive.test.ts
Do:     1. Write the test "revive offer: only on first death with an ad ready". 2. Add shouldOffer(world, adReady). 3. Require status lost, hp at or below 0, revived false and adReady true. 4. Test each of the four conditions failing alone.
Check:  npm run test:one -- "revive offer: only on"
Expect: 1 pass, 0 fail.
If stuck: If zero tests run, the test:one script does not include test/app; stop and report it.

### P029.12  Count down five seconds   [SOL] [T1]
Goal:   A pure offer state times out after five seconds.
Read:   src/app/revive.ts
Change: src/app/revive.ts, test/app/revive.test.ts
Do:     1. Write the test "revive offer: times out after five seconds". 2. Add Offer as a union of waiting with left seconds, playing ad, accepted and refused. 3. Add offerTick(offer, dt) that turns waiting into refused at 0. 4. Add offerStart() with 5 seconds. 5. Assert that ticking an accepted or refused offer changes nothing.
Check:  npm run test:one -- "revive offer: times out"
Expect: 1 pass, 0 fail.
If stuck: Use frame time passed in, never a timer or the clock.

### P029.13  Draw the offer panel and ring   [SOL] [T1]
Goal:   drawRevive writes the seconds and both button texts, with a ring that shrinks.
Read:   design/screens.json, src/render/draw.ts
Change: src/render/revive.ts, test/app/reviveDraw.test.ts
Do:     1. Write the test "revive draw: ring shrinks" with a fake context, a Proxy recording arc and fillText. 2. Assert both button texts and the seconds are written, and fraction 0.5 gives a shorter arc than 1. 3. Add drawRevive(ctx, boxes, fraction, seconds, texts) using the revive screen boxes. 4. Start the arc at the top and make the accept button larger than refuse.
Check:  npm run test:one -- "revive draw: ring"
Expect: 1 pass, 0 fail.
If stuck: Canvas angles start at the right, so begin the arc at minus a quarter turn.

### P029.14  Add the offer button words   [SOL] [T1]
Goal:   Both offer buttons have text in three languages.
Read:   src/core/data/strings.ts, design/screens.json
Change: src/core/data/strings.ts, design/screens.json, test/app/revive.test.ts
Do:     1. Write the test "revive offer: every button has three languages". 2. Add revive.accept as Ad dekho, 60% health, ऐड देखो, 60% हेल्थ, Watch ad, 60% health. 3. Add revive.no as Nahi, नहीं, No thanks. 4. Put these keys as contents of the two revive buttons.
Check:  npm run test:one -- "revive offer: every button"
Expect: 1 pass, 0 fail.
If stuck: The title result.revive already exists, so do not add it again.

### P029.15  Turn taps into accept or refuse   [SOL] [T1]
Goal:   A tap on a button changes the offer; a tap elsewhere does nothing.
Read:   src/app/screens.ts, src/app/revive.ts
Change: src/app/revive.ts, test/app/revive.test.ts
Do:     1. Write the test "revive offer: a tap returns accept or refuse". 2. Add offerTap(offer, point) using the screen hit test. 3. Accept moves waiting to playing ad, and no thanks moves it to refused. 4. Ignore taps in any other state.
Check:  npm run test:one -- "revive offer: a tap"
Expect: 1 pass, 0 fail.
If stuck: A thumb still on the screen at death must not count, so act on a new touch only.

### P029.16  Revive after a watched ad   [SOL] [T1]
Goal:   An ad that answers earned revives the soldier and returns accepted.
Read:   src/platform/ads.ts, src/app/revive.ts, src/core/sim.ts
Change: src/app/revive.ts, test/app/revive.test.ts
Do:     1. Write the test "revive offer: a watched ad revives the soldier" with a fake ads object inside it. 2. Add async runRevive(ads, world) calling showRewarded from the ads interface. 3. When the result kind is earned, call revive(world) and return accepted. 4. Assert the fake ad was asked for exactly one time.
Check:  npm run test:one -- "revive offer: a watched"
Expect: 1 pass, 0 fail.
If stuck: showRewarded resolves later to a union with a kind, so never test it as true or false.

### P029.17  Treat a failed ad as refusal   [SOL] [T1]
Goal:   An ad that is closed, unavailable or throws returns refused with no revive.
Read:   src/platform/ads.ts, src/app/revive.ts
Change: src/app/revive.ts, test/app/revive.test.ts
Do:     1. Write the test "revive offer: a failed ad goes to lose" with three fake ads objects. 2. Return refused when the result kind is closed or unavailable. 3. Also return refused when showRewarded throws. 4. Assert world.revived stays false in all three cases.
Check:  npm run test:one -- "revive offer: a failed"
Expect: 1 pass, 0 fail.
If stuck: A rejected promise left unhandled freezes the player on the offer screen.

### P029.18  Stop the ring while the ad plays   [SOL] [T1]
Goal:   The countdown does not move or refuse while an ad is showing.
Read:   src/app/revive.ts
Change: src/app/revive.ts, test/app/revive.test.ts
Do:     1. Write the test "revive offer: the ring stops while the ad plays". 2. Make offerTick return the offer unchanged in the playing ad state. 3. Tick 10 seconds in the test. 4. Assert the state is still playing ad.
Check:  npm run test:one -- "revive offer: the ring"
Expect: 1 pass, 0 fail.
If stuck: Without this a long ad times out and the player loses after watching it.

### P029.19  Send no thanks to the lose path   [SOL] [T1]
Goal:   Refusing or timing out produces the same lose result.
Read:   src/app/revive.ts
Change: src/app/revive.ts, test/app/revive.test.ts
Do:     1. Write the test "revive offer: no thanks goes to lose". 2. Add offerOutcome(offer) returning wait, resume or lose. 3. Return lose for refused, resume for accepted, wait otherwise. 4. Assert both refusal routes give lose. 5. Assert that timing out from a fresh offer gives lose without any tap.
Check:  npm run test:one -- "revive offer: no thanks"
Expect: 1 pass, 0 fail.
If stuck: Keep one outcome function so both routes cannot drift apart.

### P029.20  Ignore a second tap on accept   [SOL] [T1]
Goal:   A second tap on accept leaves the offer unchanged in the playing ad state.
Read:   src/app/revive.ts
Change: src/app/revive.ts, test/app/revive.test.ts
Do:     1. Write the test "revive offer: a second tap is ignored". 2. Tap accept twice on the same offer. 3. Assert the state is playing ad after both. 4. Assert a later tap on no thanks changes nothing. 5. Also check that the second tap returns the same offer object as before.
Check:  npm run test:one -- "revive offer: a second tap"
Expect: 1 pass, 0 fail.
If stuck: The second tap must not restart the ad or refuse the offer.

### P029.21  Open the offer on first death   [SOL] [T5]
Goal:   A death opens the offer panel instead of the lose screen.
Read:   src/web/main.ts, src/app/revive.ts, src/render/revive.ts
Change: src/web/main.ts, src/web/second-chance.ts
Do:     1. In dev only, using isDev, make key k set the soldier's hp to 0. 2. When the world is lost, ask shouldOffer with ads.isReady and open the revive screen if true. 3. Draw ring and buttons each frame and route taps to offerTap. 4. Hold endMission and the lose screen until the outcome is lose.
Check:  LOOK: npm run build, open out/sher-choti.html?dev=1, start mission 1, press k; a panel with a shrinking ring appears.
Expect: The offer with a five second ring shows instead of the lose screen.
If stuck: If the run is saved before the offer, a revived run is counted twice.

### P029.22  Return to play after accepting   [SOL] [T5]
Goal:   Accepting resumes the same mission with the soldier standing and safe.
Read:   src/web/main.ts, src/app/revive.ts, src/app/loop.ts
Change: src/web/main.ts
Do:     1. On resume close the offer and show the hud again. 2. Empty the loop time bank and release the touch stick first. 3. Keep the same world, so clock, kills and cards stay as before.
Check:  LOOK: npm run build, open ?dev=1, start mission 1, press k and accept; after the one second ad the same mission continues at 60 percent health.
Expect: Health shows just over half and the clock continues from where it stopped.
If stuck: A full time bank makes the game jump ahead, using up the safe seconds at once.

### P029.23  Finish the mission after refusing   [SOL] [T1]
Goal:   main.ts records a lost run only after the offer is refused, and only once.
Read:   src/web/main.ts, src/app/revive.ts
Change: src/app/revive.ts, test/app/revive.test.ts, src/web/main.ts
Do:     1. Write the test "revive offer: the run is recorded once" for waiting, refused and already recorded. 2. Add recordNow(world, outcome, done), true only when lost, not waiting or resuming, and not done. 3. In the same test assert the text of src/web/main.ts contains recordNow(. 4. In main.ts gate endMission and the lose screen on recordNow with one flag, never calling ads.
Check:  npm run test:one -- "revive offer: the run is"
Expect: 1 pass, 0 fail.
If stuck: The frame loop sees a lost world every frame, and a second death after revive must also record.

### P029.24  Offer nothing on the second death   [SOL] [T1]
Goal:   After one revive, the next death goes straight to the lose screen.
Read:   src/app/revive.ts, src/core/sim.ts
Change: test/app/revive.test.ts
Do:     1. Write the test "revive offer: the second death offers nothing". 2. Revive a lost world, then set hp 0 and status lost again. 3. Assert shouldOffer returns false with an ad ready. 4. Assert a new world for the same mission offers again.
Check:  npm run test:one -- "revive offer: the second"
Expect: 1 pass, 0 fail.
If stuck: Once per mission means once per world, so nothing about revive belongs in the save.

### P029.25  Phase gate: converge phase 29   [SOL] [T2]
Goal:   Every success line of phase 29 points at code or a test, and the phase is marked Converged.
Read:   specs/P029/spec.md, specs/P029/tasks.md
Change: specs/P029/tasks.md
Do:     1. Walk the spec success list and point at the code or test for each line. 2. Append any missing work as new numbered lines at the end of tasks.md. 3. When nothing is missing, write Converged and the date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line with no code or test behind it is missing work, so add a line instead of arguing it passes.

### P029.26  Label the offline second chance truthfully   [SOL] [T1]
Goal:   Keep the offline build clear about the offer and the one-second wait.
Read:   src/core/data/strings.ts, design/data.json
Change: src/core/data/strings.ts, design/data.json
Do:     Add concise titles, action and pending labels. Preserve ad test strings for the developer sample.
Check:  npm run validate
Expect: All labels have three languages and agree with the design data.
If stuck: Keep the same indicators in both game views.

### P029.27  Keep simultaneous bridge and health losses final   [SOL] [T1]
Goal:   Avoid restoring a soldier to an already failed objective.
Read:   src/core/sim.ts, src/app/revive.ts, test/app/revive.test.ts
Change: src/core/sim.ts, src/app/revive.ts, test/app/revive.test.ts
Do:     Share one eligibility rule for the offer, replay and actual recovery.
Check:  npm run test:one -- "revive offer: simultaneous"
Expect: One pass for both reasons the bridge can fall.
If stuck: Keep the same indicators in both game views.

### P029.28  Replay a health revival at its exact tick   [SOL] [T1]
Goal:   Retain a valid one-time recovery without changing old replay bytes.
Read:   src/core/replay.ts, test/app/replay.test.ts
Change: src/core/replay.ts, test/app/replay.test.ts
Do:     Only accept a valid recorded health defeat at that tick.
Check:  npm run test:one -- "replay: one health revival"
Expect: One pass and existing replay data unchanged.
If stuck: Keep the same indicators in both game views.

### P029.29  Record accepted revivals from live play   [SOL] [T1]
Goal:   Preserve the actual tick of a successful recovery.
Read:   src/web/main.ts
Change: src/web/main.ts
Do:     Mark the live log once and keep synthetic defeats unrecorded.
Check:  LOOK: npm run build, accept a genuine defeat and finish the mission.
Expect: One run is saved with the original time, experience and kills retained on recovery.
If stuck: Keep the same indicators in both game views.

### P029.30  Keep the soldier visible beneath the decision   [SOL] [T1]
Goal:   Show the resting stance while the player considers the offer.
Read:   design/screens.json, test/app/revive.test.ts
Change: design/screens.json, test/app/revive.test.ts
Do:     Raise the panel above the helmet, use the same hit boxes for taps and shortcuts.
Check:  npm run test:one -- "revive offer: a tap returns"
Expect: Both buttons respond in their new positions and the title stays inert.
If stuck: Keep the same indicators in both game views.

### P029.31  Refresh the 3D field on same-tick recovery   [SOL] [T1]
Goal:   Reflect the changed stance and enemy positions even before the next simulation step.
Read:   src/web/valley.ts
Change: src/web/valley.ts
Do:     Refresh the renderer once when health crosses the defeat boundary without changing simulation time.
Check:  LOOK: npm run build, force defeat and recover at the same clock time in the developer sample.
Expect: The health and field refresh without adding a tick.
If stuck: Keep the same indicators in both game views.

## Phase evidence

- The revival checks in the core and app cover a 60% recovery, exactly 90 protected ticks, one recovery per world, nearby mobile enemies and stationary defences.
- The offer and playback share the eligibility rule in sim.ts. A bridge failure stays final even if health also runs out on the same tick. The replay suite checks a genuine loss, recovery, movement and another loss, including older replay data.
- In Chromium, Mission 1 reached 60 kills with 1:41 remaining, recovered to 60 health with the same time and experience, then saved one run with 64 kills at 83 seconds. Timeout, refusal, repeated taps and keyboard acceptance also ran. The 3D view showed the soldier beneath the menu.
- Offline play grants a free recovery. The developer sample uses the simulated rewarded-ad wording. Neither mode contacts an ad network.
- The golden check compares the existing campaign results without a revive. The bot never calls revive.
