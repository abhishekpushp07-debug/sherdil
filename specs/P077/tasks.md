Converged 2026-12-22

# P077 Music: tasks

Do the first unticked line. Read only its block below. See docs/POCKET_PROTOCOL.md.

- [x] P077.01 [SOL] [T1] Load the six tracks from the table
- [x] P077.02 [SOL] [T1] Generate the calm chowki loop
- [x] P077.03 [SOL] [T1] Generate the battle drum and bass
- [x] P077.04 [SOL] [T1] Add the changing pluck pattern to battle
- [x] P077.05 [SOL] [T1] Generate the night track
- [x] P077.06 [SOL] [T1] Generate the border track from the battle one
- [x] P077.07 [SOL] [T1] Generate the commander boss track
- [x] P077.08 [SOL] [T1] Generate the victory notes that play once
- [x] P077.09 [SOL] [T1] Give every note a soft start and end
- [x] P077.10 [SOL] [T1] Sound a single note on the context (repaired)
- [x] P077.11 [SOL] [T1] Pick the notes due in a time window
- [x] P077.12 [SOL] [T1] Schedule notes slightly ahead of time
- [x] P077.13 [SOL] [T1] Start and stop the music clock
- [x] P077.14 [ASTRA] [T1] Cross-fade between tracks in 1.5 seconds (repaired)
- [x] P077.15 [SOL] [T1] Lower the music while cards are up
- [x] P077.16 [SOL] [T1] Choose the track for every screen
- [x] P077.17 [SOL] [T1] Choose the track for every mission
- [x] P077.18 [ASTRA] [T1] Switch to the boss track on shield drop
- [x] P077.19 [SOL] [T1] Speed up the pluck when the boss weakens
- [x] P077.20 [ASTRA] [T1] Play the chosen music in the game
- [x] P077.21 [SOL] [T1] Obey the music switch
- [x] P077.22 [SOL] [T0] Measure what the music costs the phone
- [x] P077.23 [SOL] [T1] Guard against imitating a known tune
- [x] P077.24 [SOL] [T5] Hear all six tracks and the fades
- [x] P077.25 [SOL] [T2] Phase gate: prove phase 77 is done

### P077.01  Load the six tracks from the table   [SOL] [T1]
Goal:   The music code knows the six tracks with their speed and notes.
Read:   design/music.json
Change: src/audio/music.ts, test/app/music.test.ts
Do:     1. Write the test "music: six tracks with speed and notes". 2. Define TrackName as a union of the six table names. 3. Define NoteEvent as a union by kind: hold, flute, drum, bass, pluck, tick and high. 4. Import the table as data and export TRACKS keyed by name.
Check:  npm run test:one -- "music: six tracks"
Expect: 1 pass, 0 fail
If stuck: A data file import needs the words: with { type: "json" }.

### P077.02  Generate the calm chowki loop   [SOL] [T1]
Goal:   The same seed always gives the same 16-bar calm loop.
Read:   src/audio/music.ts, src/core/rng.ts, design/music.json
Change: src/audio/music.ts, test/app/music.test.ts
Do:     1. Write the test "music: chowki is the same for the same seed", also asserting 64 beats, one hold and flute gaps. 2. Add makeLoop(name, seed) returning beats 64 and a list of NoteEvent. 3. For chowki add a low held note and a walking flute, one note per beat. 4. Leave long gaps by using the seeded random numbers from the rules folder.
Check:  npm run test:one -- "music: chowki is the same"
Expect: 1 pass, 0 fail
If stuck: A loop is 16 bars of 4 beats, so no note may start at beat 64 or later.

### P077.03  Generate the battle drum and bass   [SOL] [T1]
Goal:   The battle loop has a drum on every beat and bass on beats one and three.
Read:   src/audio/music.ts, design/music.json
Change: src/audio/music.ts, test/app/music.test.ts
Do:     1. Write the test "music: ladai drum and bass positions". 2. In makeLoop add the ladai case with 64 drum events, one per beat. 3. Add bass events on beats 1 and 3 of every bar. 4. Take the bass pitch only from the five ladai notes.
Check:  npm run test:one -- "music: ladai drum and bass"
Expect: 1 pass, 0 fail
If stuck: Count beats from zero, so beats one and three are offsets 0 and 2 inside a bar.

### P077.04  Add the changing pluck pattern to battle   [SOL] [T1]
Goal:   A short pluck pattern repeats and changes every eight bars.
Read:   src/audio/music.ts, design/music.json
Change: src/audio/music.ts, test/app/music.test.ts
Do:     1. Write the test "music: ladai pluck changes at bar 8". 2. Build a one-bar pluck pattern from the seeded random numbers. 3. Use it for bars 1 to 8 and a second pattern for bars 9 to 16. 4. Check that both patterns use only the track notes.
Check:  npm run test:one -- "music: ladai pluck changes"
Expect: 1 pass, 0 fail
If stuck: Two random patterns can come out equal, so draw again until they differ.

### P077.05  Generate the night track   [SOL] [T1]
Goal:   The night loop has no drum, a slow pulse and single high notes far apart.
Read:   src/audio/music.ts, design/music.json
Change: src/audio/music.ts, test/app/music.test.ts
Do:     1. Write the test "music: raat has no drum and spaced notes", also asserting one pulse at every bar start. 2. Add the raat case with one slow pulse at the start of every bar. 3. Add single high notes, an octave above the track notes, at least 6 beats apart. 4. Check the spacing across the loop end as well.
Check:  npm run test:one -- "music: raat has no drum"
Expect: 1 pass, 0 fail
If stuck: The last high note and the first one in the next repeat must also be far apart.

### P077.06  Generate the border track from the battle one   [SOL] [T1]
Goal:   Part 2 plays the battle pattern with a soft fast tick added.
Read:   src/audio/music.ts, design/music.json
Change: src/audio/music.ts, test/app/music.test.ts
Do:     1. Write the test "music: sarhad adds two ticks per beat". 2. Move the shared battle pattern into one function used by ladai and sarhad. 3. Use the sarhad notes and speed for the new case. 4. Add a soft tick on every half beat, 128 in total.
Check:  npm run test:one -- "music: sarhad adds two"
Expect: 1 pass, 0 fail
If stuck: The ladai tests must still pass after moving the shared pattern.

### P077.07  Generate the commander boss track   [SOL] [T1]
Goal:   The boss loop drums on half beats, plays bass every beat and can double the pluck.
Read:   src/audio/music.ts, design/music.json
Change: src/audio/music.ts, test/app/music.test.ts
Do:     1. Write the test "music: commander drum, bass and fast pluck". 2. Add drum events on every beat and half beat. 3. Add a bass note on every beat. 4. Let makeLoop take a fast flag that doubles the number of pluck events.
Check:  npm run test:one -- "music: commander drum"
Expect: 1 pass, 0 fail
If stuck: The fast flag changes only the pluck; drum and bass stay where they are.

### P077.08  Generate the victory notes that play once   [SOL] [T1]
Goal:   Four rising notes are held and layered, and the track does not repeat.
Read:   src/audio/music.ts, design/music.json
Change: src/audio/music.ts, test/app/music.test.ts
Do:     1. Write the test "music: jeet rises once". 2. Add the jeet case with four hold events in rising order. 3. Let each note keep sounding until the end, so the next one joins it. 4. Mark the loop with once true, and every other loop with once false.
Check:  npm run test:one -- "music: jeet rises once"
Expect: 1 pass, 0 fail
If stuck: This loop is short, so its beat count is not 64.

### P077.09  Give every note a soft start and end   [SOL] [T1]
Goal:   Each kind of note has its own volume shape, so nothing clicks.
Read:   src/audio/music.ts
Change: src/audio/music.ts, test/app/music.test.ts
Do:     1. Write the test "music: envelope starts and ends near zero". 2. Add envelope(kind, lengthSeconds) returning attack, peak gain and release. 3. Give hold a slow attack, pluck and drum a very fast one. 4. Keep attack plus release no longer than the note.
Check:  npm run test:one -- "music: envelope starts"
Expect: 1 pass, 0 fail
If stuck: Very short notes need their attack and release scaled down together.

### P077.10  Sound a single note on the context   [SOL] [T1]
Goal:   Any NoteEvent becomes a tone or a short filtered noise hit.
Read:   src/audio/music.ts, src/audio/sfx.ts, test/app/fake-music.ts
Change: src/audio/music.ts, test/app/fake-music.ts, test/app/music.test.ts
Do:     1. Write the test "music: a note creates the right sound source". 2. Add playNote(ctx, output, note, at, secondsPerBeat). 3. Use filtered noise for drum and tick, and an oscillator for the other kinds. 4. Apply the envelope with gain ramps from the given start time.
Check:  npm run test:one -- "music: a note creates"
Expect: 1 pass, 0 fail
If stuck: Use square for bass and sine for flute, as the table describes.

### P077.11  Pick the notes due in a time window   [SOL] [T1]
Goal:   A pure function lists the notes to start next, including across the loop end.
Read:   src/audio/music.ts
Change: src/audio/music.ts, test/app/music.test.ts
Do:     1. Write the test "music: notes due wraps over the loop end". 2. Add notesDue(loop, fromBeat, toBeat) returning notes with their absolute beat. 3. Wrap to the start when the loop repeats. 4. Return nothing after the end when the loop plays once.
Check:  npm run test:one -- "music: notes due wraps"
Expect: 1 pass, 0 fail
If stuck: Include the from beat and exclude the to beat, or a note plays twice.

### P077.12  Schedule notes slightly ahead of time   [SOL] [T1]
Goal:   A player books every note about 0.2 seconds early, so timing stays steady.
Read:   src/audio/music.ts, test/app/fake-music.ts
Change: src/audio/music.ts, test/app/music.test.ts
Do:     1. Write the test "music: tick books each note once". 2. Add musicNew(ctx) with plain state holding the current loop and next beat. 3. Add musicTick(state) that books notes up to 0.2 seconds ahead of the context clock. 4. Turn beats into seconds using the track speed.
Check:  npm run test:one -- "music: tick books each"
Expect: 1 pass, 0 fail
If stuck: Use the audio context clock, not the browser clock, for note start times.

### P077.13  Start and stop the music clock   [SOL] [T1]
Goal:   One timer drives the player, and choosing the same track again changes nothing.
Read:   src/audio/music.ts, test/app/fake-music.ts
Change: src/audio/music.ts, test/app/music.test.ts
Do:     1. Write the test "music: same track does not restart", also driving a fake timer through startMusic and stopMusic. 2. Add setTrack(state, name, seed) that builds the loop only when the name changes. 3. Add startMusic with a timer passed in as a function, ticking every 50 ms. 4. Add stopMusic that cancels the timer.
Check:  npm run test:one -- "music: same track does"
Expect: 1 pass, 0 fail
If stuck: Pass the timer in, so the test can call the tick by hand.

### P077.14  Cross-fade between tracks in 1.5 seconds   [ASTRA] [T1]
Goal:   Changing track fades the old one out while the new one fades in.
Read:   src/audio/music.ts, test/app/fake-music.ts
Change: src/audio/music.ts, test/app/fake-music.ts, test/app/music.test.ts
Do:     1. Write the test "music: cross-fade takes 1.5 seconds". 2. Give each running loop its own gain node. 3. On a track change ramp the old gain down and the new gain up over 1.5 s. 4. Keep booking both until the old one is silent, then disconnect it.
Check:  npm run test:one -- "music: cross-fade takes"
Expect: 1 pass, 0 fail
If stuck: A second change during a fade must fade whatever is playing, not stack three loops.

### P077.15  Lower the music while cards are up   [SOL] [T1]
Goal:   Music drops to 40 percent on the level-up cards and returns after the choice.
Read:   src/audio/music.ts, test/app/fake-music.ts
Change: src/audio/music.ts, test/app/music.test.ts
Do:     1. Write the test "music: duck to 40 percent and back". 2. Add one master gain node that all loop gains feed. 3. Add setDuck(state, on) ramping it to 0.4 or 1 over 0.2 seconds. 4. Keep the cross-fade gains unchanged.
Check:  npm run test:one -- "music: duck to 40"
Expect: 1 pass, 0 fail
If stuck: If pause already lowers music, reuse the same function there instead of a second one.

### P077.16  Choose the track for every screen   [SOL] [T1]
Goal:   Each screen has its track, and the tribute and story rules are written in one table.
Read:   design/music.json, design/screens.json
Change: src/app/music-choice.ts, test/app/music-choice.test.ts
Do:     1. Write the test "choice: screens pick their track". 2. Add trackForScreen(screenId) returning a track name, mission, or silence. 3. Title, home, shop, story and other menus play chowki; win and flag play jeet. 4. Tribute and lose are silent; hud, cards and pause follow the mission.
Check:  npm run test:one -- "choice: screens pick"
Expect: 1 pass, 0 fail
If stuck: Use the screen ids from the design list exactly.

### P077.17  Choose the track for every mission   [SOL] [T1]
Goal:   Night, storm, Part 2 and normal missions each get the right track.
Read:   src/core/data/missions.ts, src/app/music-choice.ts, design/music.json
Change: src/app/music-choice.ts, test/app/music-choice.test.ts
Do:     1. Write the test "choice: mission table of tracks". 2. Add trackForMission(mission). 3. Return raat for night or blizzard, else sarhad for Part 2, else ladai. 4. Check all 20 missions and Endless in the test with an expected list.
Check:  npm run test:one -- "choice: mission table"
Expect: 1 pass, 0 fail
If stuck: Mission 5 is a night mission, so it plays raat even though the table lists missions by number.

### P077.18  Switch to the boss track on shield drop   [ASTRA] [T1]
Goal:   Both boss missions change to the commander track when the shield falls.
Read:   src/app/music-choice.ts, src/core/foes.ts, src/core/types.ts
Change: src/app/music-choice.ts, test/app/music-choice.test.ts
Do:     1. Write the test "choice: shield drop picks commander", covering both boss missions from data. 2. Add trackForWorld(world) that starts from trackForMission. 3. For a boss objective return commander once the boss is no longer shielded. 4. Read the existing shield function; change no rule file.
Check:  npm run test:one -- "choice: shield drop picks"
Expect: 1 pass, 0 fail
If stuck: Before the boss appears there is no shield, so check that a boss enemy exists.

### P077.19  Speed up the pluck when the boss weakens   [SOL] [T1]
Goal:   Under one third boss health the commander pluck plays twice as fast.
Read:   src/app/music-choice.ts, src/audio/music.ts
Change: src/app/music-choice.ts, src/audio/music.ts, test/app/music-choice.test.ts
Do:     1. Write the test "choice: fast below one third", also checking setTrack keeps the beat and doubles the pluck events. 2. Return the track name together with a fast flag. 3. Set fast when the boss health divided by maximum is below one third. 4. Let setTrack rebuild the loop on a flag change while keeping the current beat.
Check:  npm run test:one -- "choice: fast below one"
Expect: 1 pass, 0 fail
If stuck: Keeping the beat avoids a jump back to the start of the loop.

### P077.20  Play the chosen music in the game   [ASTRA] [T1]
Goal:   main.ts starts the shared music, asks for the screen or world track, ducks on cards and pauses it.
Read:   src/web/main.ts, src/app/music-choice.ts, src/audio/music.ts
Change: src/web/main.ts, src/audio/music.ts, test/app/music-choice.test.ts
Do:     1. Write the test "choice: main plays the chosen music", reading main.ts for trackForScreen, trackForWorld, setDuck, startMusic and stopMusic. 2. Start music after the first touch on the audio context the effects engine made. 3. Ask trackForScreen on screen changes, trackForWorld during play, and duck while cards are up. 4. Call stopMusic when hidden and startMusic when visible again.
Check:  npm run test:one -- "choice: main plays the chosen music"
Expect: 1 pass, 0 fail
If stuck: Two audio contexts waste battery; share the one the effects engine made.

### P077.21  Obey the music switch   [SOL] [T1]
Goal:   The new music obeys the saved music switch at start-up and on every change.
Read:   src/audio/music.ts, src/app/save.ts, src/web/main.ts
Change: src/audio/music.ts, src/web/main.ts, test/app/music.test.ts
Do:     1. Write the test "music: switch off books no notes", also reading main.ts for setMusicOn at start-up and on toggle. 2. Add setMusicOn(state, on) that fades out and stops booking. 3. Call it at start-up with the saved music value. 4. Call it again when the switch changes, and resume the current track.
Check:  npm run test:one -- "music: switch off books"
Expect: 1 pass, 0 fail
If stuck: The effects switch and the music switch are separate and must not change each other.

### P077.22  Measure what the music costs the phone   [SOL] [T0]
Goal:   A script prints how long making loops and booking notes takes.
Read:   src/audio/music.ts, test/app/fake-music.ts
Change: tools/music-cost.ts
Do:     1. Write a script that builds all six loops and runs one minute of ticks on the fake context. 2. Print the time for each loop and the mean and worst tick time. 3. Print the highest number of notes booked in one tick. 4. Exit with code 1 if the worst tick takes more than 4 ms.
Check:  node tools/music-cost.ts
Expect: six loop times, mean and worst tick, and exit code 0
If stuck: The first tick compiles code, so run a warm-up round before timing.

### P077.23  Guard against imitating a known tune   [SOL] [T1]
Goal:   A test keeps melodies generated from table notes and seed, with a no-copy comment in the music code.
Read:   src/audio/music.ts, docs/IZZAT.md, .agents/skills/izzat-check/SKILL.md
Change: test/app/music.test.ts, src/audio/music.ts
Do:     1. Write the test "music: melodies come only from table notes and the seed", also requiring the no-copy comment in music.ts. 2. Check that two seeds give different flute and pluck lines. 3. Check that no note list is typed by hand in the music code. 4. Run the izzat check steps and add a comment saying no existing song was copied.
Check:  npm run test:one -- "music: melodies come only"
Expect: 1 pass, 0 fail
If stuck: A fixed hand-written phrase is where a copied tune would slip in.

### P077.24  Hear all six tracks and the fades   [SOL] [T5]
Goal:   The listen page has a button for each of the six tracks, plus duck and fast boss.
Read:   src/audio/music.ts, tools/listen.ts
Change: tools/listen.ts
Do:     1. Add one button per track to the listen page, and show the playing track name. 2. Add a button for duck and one for the fast boss flag. 3. Change track with the same cross-fade the game uses. 4. Note in your report any track that sounds like a known song.
Check:  LOOK: run node tools/listen.ts, open out/listen.html and press the six track buttons; each shows its own track name as playing.
Expect: six track buttons plus duck and fast, each naming its track
If stuck: A click at the loop end usually means a note was cut without its release.

### P077.25  Phase gate: prove phase 77 is done   [SOL] [T2]
Goal:   Every success line of the spec points at code or a test, and the phase is marked Converged.
Read:   specs/P077/spec.md, specs/P077/tasks.md
Change: specs/P077/tasks.md
Do:     1. Walk the success list of the spec and point at the code or test for each line. 2. Append any missing work as new lines at the end of the tasks file. 3. Mark the phase Converged with today's date. 4. Run npm run gate last: it runs the cheapest checks for every file this phase changed and checks that tasks.md is ticked and starts with Converged.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: Do not edit earlier pocket lines; add new ones after the last.

## Verification

- P077.01–.13 and .23 check the six seeded recipes in src/audio/music.ts. P077.24 exposed them to a single Chromium audio context. All six buttons scheduled notes and showed their own track names. Their rhythms, pitches and instruments are distinct. No known song was used. Recognition by a listener remains a human review.
- P077.16–.20 in test/app/music-choice.test.ts and src/web/main.ts cover screen and mission routing, including the last bunker and the fast Commander pulse. The fast quarter beat measured 0.113636 seconds in the listening page.
- P077.14–.15 and .21 cover interrupted crossfades, timing and gain. All five consecutive changes on the listening page ramped for 1.5 seconds. P077.20–.21 keep the saved setting across reload. A cold launch of Mission 1 with music disabled produced six effect starts and zero music starts. Turning off effects independently left the score playing.
- P077.22 ran 1,200 simulated clock ticks over one minute on the build machine. The acceptance run averaged 0.005 ms with a maximum of 1.317 ms and at most six notes booked at once. A separate run under heavy concurrent browser load reached 8.25 ms. This measures scheduling overhead on this host, without a device timing guarantee.
- A real-clock Chromium win report scheduled all four Jeet pitches at 262, 330, 392 and 523 Hz, alongside four independent result voices. The live mission resumed the same audio context on return from the background.
