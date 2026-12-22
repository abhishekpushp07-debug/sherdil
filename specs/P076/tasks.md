Converged 2026-12-22

# P076 Sound effects: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P076.01 [SOL] [T1] Load the forty sound recipes
- [x] P076.02 [SOL] [T1] Play one tone recipe on a fake context
- [x] P076.03 [SOL] [T1] Play noise recipes through a low-pass filter
- [x] P076.04 [SOL] [T1] Create the engine that ignores bad input (repaired)
- [x] P076.05 [SOL] [T1] Write the per-second limit as a pure function
- [x] P076.06 [SOL] [T1] Make play obey the limit
- [x] P076.07 [SOL] [T1] Make far sounds quieter beyond 500 px
- [x] P076.08 [SOL] [T1] Give play a place and a listener
- [x] P076.09 [SOL] [T1] Add master and sound effect volume
- [x] P076.10 [SOL] [T1] Connect the sound switch to the volume
- [x] P076.11 [SOL] [T1] Unlock audio on the first touch
- [x] P076.12 [SOL] [T1] Stop sound when the app goes away
- [x] P076.13 [SOL] [T1] Map plain game events to sound names
- [x] P076.14 [SOL] [T1] Pick sounds for weapons, blasts and deaths
- [x] P076.15 [SOL] [T1] Watch the world for incoming danger
- [x] P076.16 [ASTRA] [T1] Watch for gunfire, boulders, leaks and shields
- [x] P076.17 [SOL] [T1] Watch powers, josh, cards and footsteps
- [x] P076.18 [ASTRA] [T1] Feed every tick into the new engine (repaired)
- [x] P076.19 [SOL] [T1] Sound the buttons, stars and coins (repaired)
- [x] P076.20 [SOL] [T1] Loop the drone hum when it is close
- [x] P076.21 [SOL] [T1] Loop the wind during blizzard missions (repaired)
- [x] P076.22 [SOL] [T1] Beat the low-health warning once a second
- [x] P076.23 [SOL] [T1] Prove every sound has a way to play
- [x] P076.24 [SOL] [T5] Make a listen page for forty sounds
- [x] P076.25 [SOL] [T2] Phase gate: prove phase 076 is done

### P076.01  Load the forty sound recipes   [SOL] [T1]
Goal:   The audio code knows all forty sound names and their numbers from one table.
Read:   design/sfx.json, src/web/audio.ts
Change: src/audio/sfx.ts, test/app/sfx.test.ts
Do:     1. Write the test "sfx: table has forty recipes": RECIPES holds forty unique names matching the design table. 2. In the new audio file, define the Recipe type with wave, pitches, seconds, gain and per-second limit. 3. Import the design table as data, write the SfxName union by hand and export RECIPES keyed by it. 4. Export the list of names in table order.
Check:  npm run test:one -- "sfx: table has forty recipes"
Expect: 1 pass, 0 fail
If stuck: A data file import in this project needs the words: with { type: "json" }.

### P076.02  Play one tone recipe on a fake context   [SOL] [T1]
Goal:   A tone recipe creates one oscillator with the table pitches, and a test can see it.
Read:   src/audio/sfx.ts, src/web/audio.ts
Change: test/app/fake-audio.ts, src/audio/sfx.ts, test/app/sfx.test.ts
Do:     1. Write the test "sfx: a tone uses the table pitches" with a fake context that records calls. 2. Build the fake with only createGain, createOscillator, destination and currentTime. 3. Move the tone part of the old prototype into playRecipe(ctx, recipe, volume). 4. Set start pitch, end pitch, gain fade and stop time from the recipe.
Check:  npm run test:one -- "sfx: a tone uses the table pitches"
Expect: 1 pass, 0 fail
If stuck: An exponential ramp cannot reach zero, so fade to 0.0001 instead.

### P076.03  Play noise recipes through a low-pass filter   [SOL] [T1]
Goal:   Blast and wind recipes play filtered noise with the table pitches as filter cut-offs.
Read:   src/audio/sfx.ts, src/web/audio.ts, test/app/fake-audio.ts
Change: src/audio/sfx.ts, test/app/fake-audio.ts, test/app/sfx.test.ts
Do:     1. Write the test "sfx: noise goes through a lowpass filter", checking the fake records a lowpass with the table cut-offs. 2. Add createBuffer, createBufferSource and createBiquadFilter to the fake context. 3. Add the noise branch to playRecipe, following the old prototype. 4. Keep one noise buffer per duration, so it is made only once.
Check:  npm run test:one -- "sfx: noise goes through"
Expect: 1 pass, 0 fail
If stuck: Math.random is allowed here because this file is outside src/core.

### P076.04  Create the engine that ignores bad input   [SOL] [T1]
Goal:   A sound handle plays by name and stays silent when the device has no audio.
Read:   src/audio/sfx.ts, test/app/fake-audio.ts
Change: src/audio/sfx.ts, test/app/fake-audio.ts, test/app/sfx.test.ts
Do:     1. Write the test "sfx: no context and unknown name stay silent". 2. Add sfxNew(makeContext) returning a plain state type that holds the context or null. 3. Add play(state, name) that looks up the recipe and calls playRecipe. 4. Catch a failing context so the game continues without sound.
Check:  npm run test:one -- "sfx: no context and unknown"
Expect: 1 pass, 0 fail
If stuck: Do not use a class; keep a plain type and functions that take it.

### P076.05  Write the per-second limit as a pure function   [SOL] [T1]
Goal:   A sound asked for too often is refused according to its own table limit.
Read:   src/audio/sfx.ts
Change: src/audio/sfx.ts, test/app/sfx.test.ts
Do:     1. Write the test "sfx: throttle stops a sound over its limit". 2. Add allow(times, name, nowMs) returning a yes or no and the new list of play times. 3. Keep only times from the last 1000 milliseconds for that name. 4. Test that the same sound is allowed again one second later.
Check:  npm run test:one -- "sfx: throttle stops a sound"
Expect: 1 pass, 0 fail
If stuck: Limits are per name, so one busy sound must not block another.

### P076.06  Make play obey the limit   [SOL] [T1]
Goal:   Holding the trigger never plays more gunshots per second than the table allows.
Read:   src/audio/sfx.ts, test/app/sfx.test.ts
Change: src/audio/sfx.ts, test/app/sfx.test.ts
Do:     1. Write the test "sfx: play drops the fifteenth shot in one second" counting oscillators on the fake. 2. Store the play times in the engine state. 3. Pass the current time into play and call allow before playRecipe. 4. Return without creating any audio node when refused.
Check:  npm run test:one -- "sfx: play drops the fifteenth"
Expect: 1 pass, 0 fail
If stuck: Take the time as an argument so the test needs no real clock.

### P076.07  Make far sounds quieter beyond 500 px   [SOL] [T1]
Goal:   A sound within 500 px is full volume and fades steadily farther away.
Read:   src/audio/sfx.ts
Change: src/audio/sfx.ts, test/app/sfx.test.ts
Do:     1. Write the test "sfx: loudness falls after 500 px". 2. Add loudness(distance) returning 1 up to 500 px. 3. Fall in a straight line to 0.25 at 1200 px and stay there. 4. Check the values at 0, 500, 850 and 2000 px in the test.
Check:  npm run test:one -- "sfx: loudness falls after"
Expect: 1 pass, 0 fail
If stuck: At 850 px the expected value is 0.625, halfway between the two ends.

### P076.08  Give play a place and a listener   [SOL] [T1]
Goal:   A blast far from the soldier is quieter than the same blast beside him.
Read:   src/audio/sfx.ts, src/core/types.ts
Change: src/audio/sfx.ts, test/app/sfx.test.ts
Do:     1. Write the test "sfx: a far blast has lower gain". 2. Let play take an optional sound position and listener position. 3. Multiply the recipe gain by loudness of the distance between them. 4. Sounds without a position keep full gain.
Check:  npm run test:one -- "sfx: a far blast"
Expect: 1 pass, 0 fail
If stuck: Screen button sounds have no position and must never be faded.

### P076.09  Add master and sound effect volume   [SOL] [T1]
Goal:   Two volume numbers scale every sound, and zero means no audio nodes at all.
Read:   src/audio/sfx.ts
Change: src/audio/sfx.ts, test/app/sfx.test.ts
Do:     1. Write the test "sfx: zero volume makes no nodes". 2. Add master and sfx numbers from 0 to 1 to the engine state. 3. Add setVolume(state, which, value) that clamps the value. 4. Multiply both into the final gain and skip playing when the result is zero.
Check:  npm run test:one -- "sfx: zero volume"
Expect: 1 pass, 0 fail
If stuck: Clamp values above 1, or a wrong caller could play painfully loud sound.

### P076.10  Connect the sound switch to the volume   [SOL] [T1]
Goal:   The new engine has a sound switch that silences every effect and brings them back.
Read:   src/audio/sfx.ts, test/app/sfx.test.ts, test/app/fake-audio.ts
Change: src/audio/sfx.ts, test/app/sfx.test.ts
Do:     1. Write the test "sfx: the sound switch mutes and unmutes", counting nodes on the fake context. 2. Add setSoundOn(state, on) that sets effect volume to 1 or 0. 3. Make play create no nodes while the switch is off. 4. Leave main.ts alone; pocket 18 connects the saved setting.
Check:  npm run test:one -- "sfx: the sound switch"
Expect: 1 pass, 0 fail
If stuck: The game still plays the old file until pocket 18, so nothing changes on screen yet.

### P076.11  Unlock audio on the first touch   [SOL] [T1]
Goal:   unlock(state) creates the sound context if needed and resumes a sleeping one.
Read:   src/audio/sfx.ts, test/app/fake-audio.ts
Change: src/audio/sfx.ts, test/app/fake-audio.ts, test/app/sfx.test.ts
Do:     1. Write the test "sfx: unlock resumes a sleeping context once". 2. Add unlock(state) that creates the context if needed and resumes it when suspended. 3. Calling unlock again on a running context must do nothing. 4. Leave main.ts alone; pocket 18 calls unlock from the first press.
Check:  npm run test:one -- "sfx: unlock resumes"
Expect: 1 pass, 0 fail
If stuck: The fake context needs a state field and a resume that records calls.

### P076.12  Stop sound when the app goes away   [SOL] [T1]
Goal:   setHidden suspends the sound context when hidden and resumes it when visible again.
Read:   src/audio/sfx.ts, test/app/fake-audio.ts
Change: src/audio/sfx.ts, test/app/fake-audio.ts, test/app/sfx.test.ts
Do:     1. Write the test "sfx: hidden suspends and visible resumes". 2. Add setHidden(state, hidden) that suspends or resumes the context. 3. Do not resume a context that was never unlocked. 4. Leave main.ts alone; pocket 18 calls setHidden from the pause hook.
Check:  npm run test:one -- "sfx: hidden suspends"
Expect: 1 pass, 0 fail
If stuck: Suspend on a missing context must do nothing.

### P076.13  Map plain game events to sound names   [SOL] [T1]
Goal:   Each rule event has one sound name and a position, in one table.
Read:   src/core/types.ts, design/sfx.json
Change: src/app/sound-events.ts, test/app/sound-events.test.ts
Do:     1. Write the test "events: hurt, levelup, flare, radio, goal and end map". 2. Add soundFor(event) returning a name and optional position, or null. 3. Use a switch on the event type with no default, so a new event fails typecheck. 4. End maps to win or lose by its won field.
Check:  npm run test:one -- "events: hurt, levelup, flare"
Expect: 1 pass, 0 fail
If stuck: The result must use SfxName, so a wrong name cannot compile.

### P076.14  Pick sounds for weapons, blasts and deaths   [SOL] [T1]
Goal:   Each gun, blast and fallen enemy sounds as the recipe table describes.
Read:   src/app/sound-events.ts, src/core/types.ts, design/sfx.json
Change: src/app/sound-events.ts, test/app/sound-events.test.ts
Do:     1. Write the test "events: weapon and blast variants". 2. Map insas to fire, lmg to fire_lmg, grenade and mortar to lob, bayonet to blade. 3. Map bofors and hawai blasts to boom_big, other blasts to boom; rail to rail. 4. Map heavy, bunker and gun crew deaths to kill_big, other deaths to kill.
Check:  npm run test:one -- "events: weapon and blast"
Expect: 1 pass, 0 fail
If stuck: Sniper and bofors may need no fire sound, because rail or whistle already covers them.

### P076.15  Watch the world for incoming danger   [SOL] [T1]
Goal:   Red circles, shells in the air and sniper locks each make their own warning sound.
Read:   src/core/types.ts, src/app/sound-events.ts
Change: src/app/sound-events.ts, test/app/sound-events.test.ts
Do:     1. Write the test "watch: a new enemy blast warns once", also asserting whistle for a new shell and aim for a new aim point. 2. Add watch(memory, world) that returns sound names and keeps what it has already seen. 3. Return warn for a new enemy blast and whistle for a new shell or mortar blast. 4. Return aim when an enemy gains an aim point.
Check:  npm run test:one -- "watch: a new enemy blast"
Expect: 1 pass, 0 fail
If stuck: Remember objects in a WeakSet; the rules must stay unchanged, so read the world only.

### P076.16  Watch for gunfire, boulders, leaks and shields   [ASTRA] [T1]
Goal:   Bunker bursts, rolling rocks, broken rocks, bridge leaks and a falling shield are audible.
Read:   src/app/sound-events.ts, src/core/types.ts, src/core/foes.ts
Change: src/app/sound-events.ts, test/app/sound-events.test.ts
Do:     1. Write the test "watch: leak and shield sound once", also asserting mg, boulder and crack once each. 2. Return mg for new enemy bullets and boulder for a new rock shot. 3. Return crack when a remembered rock is gone while it still had life left. 4. Return leak when the leak count rises and shield when the boss stops being shielded.
Check:  npm run test:one -- "watch: leak and shield"
Expect: 1 pass, 0 fail
If stuck: Start the memory from the first world, or a mission start fires false sounds.

### P076.17  Watch powers, josh, cards and footsteps   [SOL] [T1]
Goal:   Powers, josh, chosen cards and walking in snow are heard at the right moment.
Read:   src/app/sound-events.ts, src/core/types.ts
Change: src/app/sound-events.ts, test/app/sound-events.test.ts
Do:     1. Write the test "watch: gussa, josh and a chosen card", also asserting tiranga, plane, pickup and step_snow. 2. Return gussa or tiranga when that timer rises from zero, and josh when collected josh rises. 3. Return plane for an air strike pick-up, pickup for other boxes, card when choices close. 4. Return step_snow every 0.35 seconds while the soldier moves.
Check:  npm run test:one -- "watch: gussa, josh"
Expect: 1 pass, 0 fail
If stuck: Count footstep time in ticks from the world, never from the real clock.

### P076.18  Feed every tick into the new engine   [ASTRA] [T1]
Goal:   main.ts feeds every tick to the new engine and no longer imports the old sound file.
Read:   src/web/main.ts, src/app/sound-events.ts, src/audio/sfx.ts
Change: src/web/main.ts, test/app/audio-unlock.test.ts, test/app/sound-events.test.ts
Do:     1. Write the test "events: main uses the new engine", reading main.ts: no ./audio.ts import; calls soundFor, watch, setSoundOn, unlock, setHidden. 2. After each step play soundFor of every event and every watch name, with the soldier as listener. 3. Replace old setSound and play calls; pass the saved sound switch to setSoundOn. 4. Call unlock on first press and key, setHidden from the pause hook, and reset watch memory per mission.
Check:  npm run test:one -- "events: main uses the new engine"
Expect: 1 pass, 0 fail
If stuck: Events are cleared after each step, so read them before the next step runs.

### P076.19  Sound the buttons, stars and coins   [SOL] [T1]
Goal:   uiSound plays the six screen sounds, and main.ts calls it for tap, locked, star and coin.
Read:   src/audio/sfx.ts, src/app/screens.ts, src/web/main.ts
Change: src/web/main.ts, src/web/outcome.ts, test/app/sfx.test.ts
Do:     1. Write the test "sfx: ui sounds use known names", also reading main.ts for uiSound calls with tap, locked, star and coin. 2. Add uiSound(state, kind) with a union of tap, locked, star, coin, buy and medal. 3. Play tap on every button press and locked on a locked tile. 4. Play star and coin from the result screen as each one appears.
Check:  npm run test:one -- "sfx: ui sounds"
Expect: 1 pass, 0 fail
If stuck: The radio sound already comes from the radio event, so do not play it twice.

### P076.20  Loop the drone hum when it is close   [SOL] [T1]
Goal:   A drone within 300 px hums until it leaves or dies.
Read:   src/app/sound-events.ts, design/sfx.json
Change: src/app/sound-events.ts, test/app/sound-events.test.ts
Do:     1. Write the test "watch: drone hums only within 300 px". 2. In watch, return drone while any drone enemy is within 300 px of the soldier. 3. Let the table limit of five per second turn repeats into a loop. 4. Return nothing once the drone dies or moves away.
Check:  npm run test:one -- "watch: drone hums"
Expect: 1 pass, 0 fail
If stuck: Return drone once per tick even with several drones near.

### P076.21  Loop the wind during blizzard missions   [SOL] [T1]
Goal:   Blizzard missions have a soft wind that stops when the mission ends or pauses.
Read:   src/app/sound-events.ts, design/sfx.json
Change: src/app/sound-events.ts, src/audio/weather-cues.ts, test/app/sound-events.test.ts
Do:     1. Write the test "watch: wind repeats every two seconds in blizzard", also asserting silence in other and finished missions. 2. Return wind on the first tick of a blizzard mission. 3. Return it again every 2 seconds of world time. 4. Return nothing in other missions or after the mission is over.
Check:  npm run test:one -- "watch: wind repeats"
Expect: 1 pass, 0 fail
If stuck: A paused world does not tick, so the loop stops by itself; add no timer.

### P076.22  Beat the low-health warning once a second   [SOL] [T1]
Goal:   Below 30 percent health the player hears a slow beat.
Read:   src/app/sound-events.ts, src/core/types.ts
Change: src/app/sound-events.ts, test/app/sound-events.test.ts
Do:     1. Write the test "watch: low beat under thirty percent". 2. Return low once per second of world time while health is under 30 percent. 3. Stop at zero health and in a finished mission. 4. Test that health at exactly 30 percent stays quiet.
Check:  npm run test:one -- "watch: low beat"
Expect: 1 pass, 0 fail
If stuck: Use health divided by maximum health, because upgrades change the maximum.

### P076.23  Prove every sound has a way to play   [SOL] [T1]
Goal:   A test fails if any of the forty recipes is never used by the game.
Read:   src/app/sound-events.ts, src/audio/sfx.ts, src/web/main.ts
Change: src/app/sound-events.ts, test/app/sound-events.test.ts
Do:     1. Write the test "events: all forty names are reachable". 2. Export the lists of names that events, the watcher and screen actions can produce. 3. Compare their union with the names in the recipe table. 4. Fix any unused or misspelled name in the mapping.
Check:  npm run test:one -- "events: all forty names"
Expect: 1 pass, 0 fail
If stuck: Do not hide a gap by listing a name that no code path returns.

### P076.24  Make a listen page for forty sounds   [SOL] [T5]
Goal:   out/listen.html shows forty sound buttons and a counter that reaches 40 of 40.
Read:   src/audio/sfx.ts, tools/build.ts
Change: tools/listen.ts
Do:     1. Write a small build script that bundles the sound engine into out/listen.html. 2. Show one button per recipe with its name and the table note of when it plays. 3. Show a counter of how many different sounds were played. 4. Unlock audio on the first button press.
Check:  LOOK: run node tools/listen.ts, open out/listen.html and press all forty buttons; the counter reads 40 of 40.
Expect: forty buttons and the counter at 40 of 40
If stuck: Very quiet sounds such as step_snow need the device volume turned up.

### P076.25  Phase gate: prove phase 076 is done   [SOL] [T2]
Goal:   Every success line of the spec points at code or a test, and the phase is marked Converged.
Read:   specs/P076/spec.md, specs/P076/tasks.md
Change: specs/P076/tasks.md
Do:     1. Walk the success list of the spec and point at the code or test for each line. 2. Append any missing work as new lines at the end of the tasks file. 3. Mark the phase Converged with today's date. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier pocket lines; add new ones after the last.

## Verification

- P076.01–.04 load the forty authored sound recipes. P076.23 exercises every event, watcher and UI mapping. The shop purchase cue is exercised through uiSound in advance of the shop. P076.24 uses the same table in out/listen.html. A Chromium review visited 40 of 40 buttons with one context, 40 destination connections and nonzero PCM for every cue.
- P076.05–.06 test the sliding one-second limits. The live mixer receives the accepted cue and its attenuated volume only after that check. The 3D view uses boot contact instead of the periodic overhead step.
- P076.09–.12 cover muting, gesture unlock and visibility. P076.18 connects them to the saved setting and the page lifecycle. In Mission 1 Chromium opened a single audio context, played a single 500 to 700 Hz button tone, started no voices while muted, resumed fire on unmute and suspended and resumed the same context across page events.
- P076.07–.08 check loudness beside the player and at 1,200 px. P076.13–.22 carry positioned cues through the common engine. The 3D mixer retains its compressor, wind and terrain-specific steps.
