Converged 2026-12-22

# P072 Endless Mode: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P072.01 [SOL] [T1] Build the lobby view from the save
- [x] P072.02 [SOL] [T1] Check the lobby screen list and strings (repaired)
- [x] P072.03 [SOL] [T5] Draw the lobby screen
- [x] P072.04 [SOL] [T1] List what the cards can offer
- [x] P072.05 [SOL] [T1] Gate Endless Mode on mission 10
- [x] P072.06 [SOL] [T5] Lock the home button until mission 10
- [x] P072.07 [SOL] [T1] Start a run with the mission 21 record
- [x] P072.08 [SOL] [T1] Score a run in whole seconds (repaired)
- [x] P072.09 [SOL] [T1] Build the endless result view
- [x] P072.10 [SOL] [T5] Show the endless result screen (repaired)
- [x] P072.11 [SOL] [T5] Wire the endless result buttons
- [x] P072.12 [SOL] [T1] Keep the best endless time
- [x] P072.13 [SOL] [T1] Save the run once at its end
- [x] P072.14 [SOL] [T1] Pay one coin per two seconds (repaired)
- [x] P072.15 [SOL] [T1] Send scores to both endless boards
- [x] P072.16 [SOL] [T1] Survive offline board calls and show rank (repaired)
- [x] P072.17 [SOL] [T1] Test the commander arrives every five minutes (repaired)
- [x] P072.18 [ASTRA] [T1] Let the commander arrive on a full field
- [x] P072.19 [SOL] [T1] Test the wave interval tier table (repaired)
- [x] P072.20 [SOL] [T1] Test that power crates cycle (repaired)
- [x] P072.21 [SOL] [T1] Write the endless baseline tool
- [x] P072.22 [SOL] [T5] Record the bot baseline in the docs
- [x] P072.23 [SOL] [T1] Choose the music track by run time
- [x] P072.24 [SOL] [T1] Hand the chosen track to the player
- [x] P072.25 [SOL] [T2] Phase gate: Endless Mode

### P072.01  Build the lobby view from the save   [SOL] [T1]
Goal:   One function returns the lobby's best time as m:ss and its weekly rank.
Read:   src/app/save.ts, src/app/i18n.ts
Change: src/app/endless.ts, test/app/endless.test.ts
Do:     1. Write the test "endless: lobby shows best time and empty rank" in test/app/endless.test.ts. 2. Add lobbyView(save, rank) returning best time text and rank text. 3. Show a dash when rank is null or the best time is zero.
Check:  npm run test:one -- "endless: lobby shows best time and empty rank"
Expect: 1 pass, 0 fail
If stuck: Use the app's existing m:ss formatter; do not write a second one.

### P072.02  Check the lobby screen list and strings   [SOL] [T1]
Goal:   The endless screen has five boxes on screen, and best, rank and offer strings exist in three languages.
Read:   design/screens.json, src/core/data/strings.ts
Change: design/data.json, src/core/data/strings.ts, test/app/endless.test.ts
Do:     1. Write the test "endless: lobby screen keys exist" in test/app/endless.test.ts. 2. Assert endless.best, endless.rank and endless.offer each have three languages. 3. Assert the endless entry in screens.json has five elements, all inside 720 by 1280. 4. Add the missing strings, and move only a box that leaves the screen.
Check:  npm run test:one -- "endless: lobby screen keys"
Expect: 1 pass, 0 fail.
If stuck: Each string needs exactly three entries: Hinglish, Hindi, English.

### P072.03  Draw the lobby screen   [SOL] [T5]
Goal:   Opening the endless screen shows the title, best time, weekly rank, play and back.
Read:   src/web/main.ts, src/app/endless.ts, design/screens.json
Change: src/app/endless.ts, src/web/main.ts
Do:     1. Add the lobby controller with draw and action, following another controller registered in main.ts. 2. Fill the panel from lobbyView, show menu.play, and wire back to pop the screen. 3. Register it in main.ts under id endless. 4. Delete the direct mission 21 start in main.ts, so the home button pushes this screen.
Check:  LOOK: npm run build, open ?dev=1&screen=endless: title, best time panel, Play and Back show.
Expect: the lobby with a title, a best time panel and two buttons
If stuck: Text comes from string keys only, never typed in code.

### P072.04  List what the cards can offer   [SOL] [T1]
Goal:   The lobby draws the names of the weapons, passives and saathi in the player's loadout.
Read:   src/app/endless.ts, src/app/progress.ts, test/app/endless.test.ts
Change: src/app/endless.ts, test/app/endless.test.ts
Do:     1. Write the test "endless: lobby lists the unlocked loadout" in test/app/endless.test.ts. 2. Add offerList(save) returning card.name keys for everything in loadoutForSave(save). 3. Make the lobby controller's draw write those names in the list box. 4. Assert with a fake context: a new save writes the insas name and no saathi name.
Check:  npm run test:one -- "endless: lobby lists the unlocked loadout"
Expect: 1 pass, 0 fail
If stuck: Show only unlocked items, so a new player sees a shorter list.

### P072.05  Gate Endless Mode on mission 10   [SOL] [T1]
Goal:   A test proves endlessOpen is true only when mission 10 has been won.
Read:   src/app/progress.ts, test/app/endless.test.ts
Change: test/app/endless.test.ts
Do:     1. Write the test "endless: opens only after mission 10" in test/app/endless.test.ts. 2. Import endlessOpen from progress.ts; add no second copy of the rule. 3. Assert false for a new save and for nine missions won. 4. Assert true once save.stars has 1 for mission 10.
Check:  npm run test:one -- "endless: opens only after mission 10"
Expect: 1 pass, 0 fail
If stuck: endlessOpen is already in progress.ts; change nothing there.

### P072.06  Lock the home button until mission 10   [SOL] [T5]
Goal:   The home screen's Endless button is locked before mission 10 and opens the lobby after.
Read:   src/app/home.ts, src/web/main.ts
Change: src/app/home.ts
Do:     1. Run npm run build and open out/sher-choti.html in a private window. 2. On home, check the Endless button is grey and tapping it shows the locked line. 3. If both are true, change nothing and report that. 4. If not, fix only the lock drawing or homePress in src/app/home.ts.
Check:  LOOK: private window on out/sher-choti.html: Endless is grey; tapping it shows the locked line and stays home.
Expect: a grey button, a locked line and the home screen still showing
If stuck: The lock came with the home screen phase; this pocket mostly confirms it.

### P072.07  Start a run with the mission 21 record   [SOL] [T1]
Goal:   startEndless builds a mission 21 world with the unlocked loadout, and main.ts calls it.
Read:   src/app/endless.ts, src/web/main.ts, src/app/progress.ts
Change: src/app/endless.ts, test/app/endless.test.ts, src/web/main.ts
Do:     1. Write the test "endless: a run uses mission 21"; also assert main.ts contains startEndless(. 2. Add startEndless(save, seed): createWorld with missionById(21) and loadoutForSave(save). 3. In main.ts make the lobby Play button start the loop with that world. 4. Take the seed the same way main.ts already does for missions.
Check:  npm run test:one -- "endless: a run uses mission 21"
Expect: 1 pass, 0 fail
If stuck: Take the seed from the app's one entropy source, never from Date in core.

### P072.08  Score a run in whole seconds   [SOL] [T1]
Goal:   The score of a finished endless run is the whole seconds the soldier lasted.
Read:   src/app/endless.ts, src/core/sim.ts
Change: src/app/endless.ts, src/app/summary.ts, test/app/endless.test.ts
Do:     1. Write the test "endless: score is whole seconds survived" in test/app/endless.test.ts. 2. Add endlessScore(world) returning Math.floor of seconds(world). 3. Assert a world at 2,999 ticks scores 99. 4. Use this same number for the lobby, the result, the coins and the boards.
Check:  npm run test:one -- "endless: score is whole seconds survived"
Expect: 1 pass, 0 fail
If stuck: Rules run at 30 ticks a second, and card pauses add no ticks.

### P072.09  Build the endless result view   [SOL] [T1]
Goal:   One function returns time, best time, new-best flag and time coins for a finished run.
Read:   src/app/endless.ts, src/app/economy.ts, test/app/endless.test.ts
Change: src/app/endless.ts, test/app/endless.test.ts, src/app/economy.ts
Do:     1. Write the test "endless: result view marks a new best" in test/app/endless.test.ts. 2. Add endlessTimeCoins(seconds) in economy.ts returning Math.floor of seconds divided by 2. 3. Add endlessResult(oldSave, seconds) returning those four fields, using endlessTimeCoins. 4. Mark new best only when seconds beat oldSave.endlessBest.
Check:  npm run test:one -- "endless: result view marks a new best"
Expect: 1 pass, 0 fail
If stuck: endlessCoins pays by kills; this mode's spec pays by time, so do not use it here.

### P072.10  Show the endless result screen   [SOL] [T5]
Goal:   Dying in Endless shows time survived, best time and coins instead of the mission result.
Read:   src/web/main.ts, src/app/endless.ts, src/render/result.ts
Change: src/render/result.ts, src/web/main.ts, src/web/report.ts
Do:     1. In the lost branch of main.ts, pick the endless variant when mission id is 21. 2. Draw time, best and coins from endlessResult, using the save from before this run. 3. Show the new-best line only when the flag is true, and no mission tip.
Check:  LOOK: npm run build, ?dev=1&screen=endless, Play, press k, let the revive ring end: time, best and coins show.
Expect: time, best and coins, with no mission tip about stars
If stuck: Endless never ends in a win, so only the lost branch is needed.

### P072.11  Wire the endless result buttons   [SOL] [T5]
Goal:   From the endless result, Ek Baar Aur starts a new run and Home returns to the chowki.
Read:   src/web/main.ts, src/app/endless.ts
Change: src/web/main.ts, src/app/endless.ts
Do:     1. Hide the next-mission and double-coin buttons on the endless result. 2. Make result.again call startEndless with a fresh seed. 3. Make result.home return to the home screen. 4. Clear old effects and the old world before the new run starts.
Check:  LOOK: npm run build, die in Endless via ?dev=1 and k, tap Ek Baar Aur: a new run starts at zero.
Expect: a fresh run after the tap
If stuck: Refuse the revive offer first, or the result screen does not appear.

### P072.12  Keep the best endless time   [SOL] [T1]
Goal:   After an Endless run, endMission raises the best time only when longer and gives no stars.
Read:   src/app/progress.ts, test/app/endless.test.ts, src/app/save.ts
Change: test/app/endless.test.ts, src/app/progress.ts
Do:     1. Write the test "endless: best time never goes down" in test/app/endless.test.ts. 2. Call endMission with a 200 second mission 21 loss, then with a 100 second one. 3. Assert endlessBest stays 200, totals count two runs and stars has no key 21. 4. The progress code should already pass; change it only if the test fails.
Check:  npm run test:one -- "endless: best time never goes down"
Expect: 1 pass, 0 fail
If stuck: Do not write a second apply function for Endless.

### P072.13  Save the run once at its end   [SOL] [T1]
Goal:   An Endless loss passes the same once-only guard as a mission loss.
Read:   src/web/main.ts, src/app/revive.ts, test/app/endless.test.ts
Change: test/app/endless.test.ts, src/web/main.ts
Do:     1. Write the test "endless: a finished run is saved once" in test/app/endless.test.ts. 2. With a lost mission 21 world, assert recordNow(world, "lose", false) is true and with true is false. 3. Assert main.ts text has exactly one endMission( call. 4. If main.ts has a separate endless save call, route it through that one.
Check:  npm run test:one -- "endless: a finished run is saved once"
Expect: 1 pass, 0 fail
If stuck: The loop keeps drawing after death, so any second path saves every frame.

### P072.14  Pay one coin per two seconds   [SOL] [T1]
Goal:   A mission 21 run pays one coin for every two whole seconds, and nothing for kills.
Read:   src/app/economy.ts, test/app/economy.test.ts
Change: src/app/economy.ts, src/web/main.ts, test/app/economy.test.ts
Do:     1. Write the test "endless: coins are one per two seconds" in test/app/economy.test.ts. 2. Give coinsForRun a last argument seconds, default 0; settle passes result.seconds. 3. For ENDLESS return endlessTimeCoins(seconds); assert 0, 1, 2, 601 pay 0, 0, 1, 300 through settle. 4. Delete only the coinsForRun-for-Endless assertion from the older kills test.
Check:  npm run test:one -- "endless: coins are one per two seconds"
Expect: 1 pass, 0 fail
If stuck: main.ts already calls settle once, so it needs no change.

### P072.15  Send scores to both endless boards   [SOL] [T1]
Goal:   submitEndless sends the seconds to the all-time and weekly boards, and main.ts calls it.
Read:   src/platform/net.ts, src/app/endless.ts, src/web/main.ts
Change: src/app/endless.ts, test/app/endless.test.ts, src/web/main.ts
Do:     1. Write the test "endless: run submits all-time and weekly" with scriptedNet; also assert main.ts contains submitEndless(. 2. Add submitEndless(net, seconds) calling net.submitScore for endless and endless_week, mission 21. 3. In main.ts call it inside the once-only guard, without waiting for the answer.
Check:  npm run test:one -- "endless: run submits all-time and weekly"
Expect: 1 pass, 0 fail
If stuck: The server rejects values above 7200 seconds, so send the real number anyway.

### P072.16  Survive offline board calls and show rank   [SOL] [T1]
Goal:   The lobby asks for the weekly board and shows a dash when offline or refused.
Read:   src/app/endless.ts, src/platform/net.ts, test/app/endless.test.ts
Change: src/app/endless.ts, src/web/main.ts, test/app/endless.test.ts
Do:     1. Write the test "endless: offline boards show a dash" using offlineNet, a refusal and a throw. 2. Add weeklyRank(net): call topScores for endless_week and return null for every failure. 3. On lobby enter pass its answer to lobbyView and redraw. 4. Return null on ok too, since the player's own row is found in phase 83.
Check:  npm run test:one -- "endless: offline boards show a dash"
Expect: 1 pass, 0 fail
If stuck: The server computes the Monday reset; the app never works out weeks itself.

### P072.17  Test the commander arrives every five minutes   [SOL] [T1]
Goal:   A test proves a commander arrives near 5 minutes and every 300 seconds after.
Read:   src/core/foes.ts, src/core/data/missions.ts
Change: test/rules/endless-wave.test.ts
Do:     1. Write the test "endless: commander arrives every five minutes" in test/core.test.ts. 2. Step mission 21 for 930 seconds, refilling health and picking card zero. 3. Record each new boss's time, then empty the enemy list every tick. 4. Assert three arrivals, the first from 300 to 320 seconds, then 300 apart.
Check:  npm run test:one -- "endless: commander arrives every five minutes"
Expect: 1 pass, 0 fail
If stuck: Warm-up delays the first arrival to about 312 seconds; that is expected.

### P072.18  Let the commander arrive on a full field   [ASTRA] [T1]
Goal:   A test proves a commander still arrives when the field is already full.
Read:   src/core/foes.ts, src/core/data/missions.ts, test/core.test.ts
Change: test/core.test.ts
Do:     1. Write the test "endless: commander arrives on a full field" in test/core.test.ts. 2. Fill the field to maxAlive with non-boss enemies and keep the soldier alive. 3. Step past 320 seconds, picking card 0 when asked, and assert a boss exists. 4. spawnWaves already exempts the boss; if the test fails, report it and change no rule.
Check:  npm run test:one -- "endless: commander arrives on a full field"
Expect: 1 pass, 0 fail
If stuck: Top up the enemy list and health every tick so the field stays full.

### P072.19  Test the wave interval tier table   [SOL] [T1]
Goal:   A test proves each 30-second tier spawns faster and other kinds start on time.
Read:   src/core/data/missions.ts
Change: test/rules/endless-wave.test.ts
Do:     1. Write the test "endless: wave intervals follow the tiers" in test/core.test.ts. 2. Assert tiers 0, 10, 20 and 40 use intervals 1, 0.7, 0.4 and 0.25. 3. Assert batch is 2 below tier 12 and 3 from tier 12. 4. Assert tez, bhaari, sniper, top and drone start at 60, 120, 180, 240 and 300.
Check:  npm run test:one -- "endless: wave intervals follow the tiers"
Expect: 1 pass, 0 fail
If stuck: Intervals are rounded to two decimals and never go below 0.25.

### P072.20  Test that power crates cycle   [SOL] [T1]
Goal:   A test proves one crate drops each minute in a fixed four-step order.
Read:   src/core/data/missions.ts, src/core/goals.ts
Change: test/rules/endless-wave.test.ts
Do:     1. Write the test "endless: crates cycle every minute" in test/core.test.ts. 2. Assert drop i has t equal to 60 times (i plus 1), for all 60 drops. 3. Assert kinds repeat gussa, hawai, tiranga, roshni. 4. Call updateScript at 60 seconds and assert one gussa pick-up appears.
Check:  npm run test:one -- "endless: crates cycle every minute"
Expect: 1 pass, 0 fail
If stuck: The list holds 60 drops, so crates stop after one hour.

### P072.21  Write the endless baseline tool   [SOL] [T1]
Goal:   One command prints bot survival times for ten fixed seeds and their middle value.
Read:   tools/sim.ts, src/core/run.ts
Change: tools/endless-baseline.ts
Do:     1. Call runMission(21, seed) for seeds 1999 to 2008. 2. Print one line per seed with seconds, kills and level. 3. Print the median seconds on the last line. 4. Use no random seed and no clock, so two runs print the same lines.
Check:  node tools/endless-baseline.ts
Expect: ten seed lines and one median line
If stuck: Check MAX_SECONDS in run.ts first; a run cut there is not a death.

### P072.22  Record the bot baseline in the docs   [SOL] [T5]
Goal:   docs/BASELINE.md holds the ten endless bot results and their median.
Read:   docs/BASELINE.md, tools/endless-baseline.ts
Change: docs/BASELINE.md
Do:     1. Run node tools/endless-baseline.ts once. 2. Add a section Endless bot baseline with the date, seeds, times and median. 3. Note any run that reached the time cap. 4. State in one sentence that this is a bot, not a player, result.
Check:  LOOK: open docs/BASELINE.md: the Endless section lists ten seeds and a median.
Expect: a table of ten rows and a median line
If stuck: Do not tune the mode if the times look short; only record them.

### P072.23  Choose the music track by run time   [SOL] [T1]
Goal:   One function names the music track for any moment of an endless run.
Read:   src/app/endless.ts, design/music.json
Change: src/app/endless.ts, test/app/endless.test.ts
Do:     1. Write the test "endless: music changes with time" in test/app/endless.test.ts. 2. Add endlessTrack(seconds, bossAlive): ladai before 180 seconds, sarhad after. 3. Return commander whenever a boss is alive. 4. Assert 0 and 179 give ladai, 180 gives sarhad, and any boss gives commander.
Check:  npm run test:one -- "endless: music changes with time"
Expect: 1 pass, 0 fail
If stuck: Use only track names that already exist in design/music.json.

### P072.24  Hand the chosen track to the player   [SOL] [T1]
Goal:   trackChange names a track only when it differs from the last one, and main.ts calls it.
Read:   src/app/endless.ts, src/web/main.ts, test/app/endless.test.ts
Change: src/app/endless.ts, test/app/endless.test.ts, src/web/main.ts
Do:     1. Write the test "endless: track changes are reported once" with steady, new and boss cases. 2. Also assert main.ts contains trackChange( or trackForWorld(. 3. Add trackChange(last, seconds, bossAlive) returning the new endlessTrack name or null. 4. In main.ts keep the last name during Endless; playing music comes in phase 77.
Check:  npm run test:one -- "endless: track changes"
Expect: 1 pass, 0 fail.
If stuck: There is no music player yet, so only remember the name.

### P072.25  Phase gate: Endless Mode   [SOL] [T2]
Goal:   Every success line of this phase points at code or a test, and the phase is marked Converged.
Read:   specs/P072/spec.md, specs/P072/tasks.md
Change: specs/P072/tasks.md
Do:     1. Walk each success line in spec.md and point at the code or test that meets it. 2. Append any missing work as new lines at the end of tasks.md; never edit earlier lines. 3. When nothing is missing, write Converged and today's date at the top of tasks.md. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A success line without a pointer is missing work, so add a new pocket line for it.

## Verification

- The Home and lobby entry points rely on `endlessOpen`. A fresh browser stayed on Home and showed the Mission 10 lock message. All three languages fit 14 unlocked names.
- `endlessScore` and `endlessResult` share whole seconds with the summary. The one-time guard and settlement pay one coin per two seconds. A two-second browser run saved one coin with no stars, retried at zero, and returned Home.
- `test/rules/endless-wave.test.ts` checks arrivals at 312, 612 and 912 seconds. The full-field case in `test/core.test.ts` keeps 220 regular enemies in play throughout the check.
- `test/app/endless.test.ts` exercises both score submissions, refusal and offline behavior. The game uses the offline adapter. A new lobby visit clears the weekly rank, and stale responses are discarded. Live player ranks await the server phase.
- The ten-seed run and cap accounting are in `docs/BASELINE.md`. A music selection hook tracks changes for P077.
