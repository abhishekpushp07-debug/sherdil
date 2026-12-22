# S096 Harkat, asar aur jeet ka pal: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S096.01 [MAX] [T1] Choose the soldier's clip from his state
- [ ] S096.02 [MAX] [T5] Animate walking in three stances
- [ ] S096.03 [MAX] [T5] Animate roll, duck and peek
- [ ] S096.04 [MAX] [T5] Animate reloads for five weapon families
- [ ] S096.05 [MAX] [T5] Animate healing and throwing
- [ ] S096.06 [MAX] [T5] Animate takedown, swing, hit and downed crawl
- [ ] S096.07 [MAX] [T5] React to hits from four directions
- [ ] S096.08 [MAX] [T5] Give enemies six different falls
- [ ] S096.09 [MAX] [T5] Show fleeing, surrender and the grenade dive
- [ ] S096.10 [MAX] [T5] Make each enemy's tell visible
- [ ] S096.11 [MAX] [T5] Flash and trace every weapon differently
- [ ] S096.12 [MAX] [T5] Throw impacts, dust and snow by material
- [ ] S096.13 [STD] [T5] Show enemy blood only, with khoon band
- [ ] S096.14 [MAX] [T5] Burn fire, roll smoke and warn of shells
- [ ] S096.15 [MAX] [T5] Watch the turn and zoom in live play
- [ ] S096.16 [MAX] [T5] Mark hits and confirm kills
- [ ] S096.17 [MAX] [T5] Show low health and suppression at the edges
- [ ] S096.18 [MAX] [T5] Make every set-piece glance safe
- [ ] S096.19 [STD] [T1] Count one grade from points, harm and alarms
- [ ] S096.20 [MAX] [T5] Replay the last kill in slow motion
- [ ] S096.21 [MAX] [T5] Raise the flag against the mission's backdrop
- [ ] S096.22 [STD] [T5] Make a share picture on the device
- [ ] S096.23 [MAX] [T5] Join replay, flag and result into one win
- [ ] S096.24 [MAX] [T1] Keep effects inside a fixed budget
- [ ] S096.25 [STD] [T2] Phase gate: Harkat, asar aur jeet ka pal

### S096.01  Choose the soldier's clip from his state   [MAX] [T1]
Goal:   A pure function in src/render/field2/anim.ts names one animation clip and its progress for every soldier state.
Read:   src/core2/types.ts, src/render/field2/soldier.ts, src/render/valley/soldier-motion.ts
Change: src/render/field2/anim.ts, test/app2/anim.test.ts
Do:     1. Write the test "anim: every soldier state maps to one clip": build states for stand, crouch, prone moves, roll, duck, peek, five reloads, heal, throw, takedown, swing, hit, downed. 2. Each returns a different clip id and progress 0 to 1 from the simulation tick only. 3. Assert all 18 states are present in the test table, so an empty list fails. 4. Priority when two apply: downed, hit, roll, takedown, swing, throw, heal, reload, peek, duck, move.
Check:  npm run test:one -- "anim: every soldier state maps to one clip"
Expect: 1 pass, 0 fail
If stuck: Never use frame time; a paused frame must draw the same pose.

### S096.02  Animate walking in three stances   [MAX] [T5]
Goal:   The soldier walks standing, crouched and prone with feet and elbows matching ground speed.
Read:   src/render/field2/anim.ts, src/render/field2/soldier.ts, src/render/valley/soldier-motion.ts
Change: src/render/field2/anim.ts, src/render/field2/soldier.ts, src/core2/scenarios/motion.ts
Do:     1. Reuse the stride code of soldier-motion for standing; add crouch and prone crawl poses in anim.ts, driven by distance travelled. 2. Speeds: run 4.2, walk 2.2, crouch 1.3, prone 0.6 m/s; blend stance changes over 0.25 s (crouch) and 0.6 s (prone). 3. Register watch scenario "anim-move" in src/web/scenes.ts, its world in src/core2/scenarios/motion.ts: walk, crouch-walk, crawl, each 4 s, camera side-on.
Check:  WATCH: npm run watch -- anim-move 12; three different gaits, a planted boot moves less than a boot length, rifles stay on the back, no limb under ground
Expect: 3 gaits, no sliding
If stuck: Slaving stride phase to distance, not time, fixes sliding.
Criteria: I6.1

### S096.03  Animate roll, duck and peek   [MAX] [T5]
Goal:   Roll, duck behind cover and peek out each read clearly and end exactly in the pose the rules say.
Read:   src/render/field2/anim.ts, src/render/field2/soldier.ts, src/core2/roll.ts, src/core2/takecover.ts
Change: src/render/field2/anim.ts, src/render/field2/soldier.ts, src/core2/scenarios/motion.ts
Do:     1. Roll: full tumble over 0.5 s covering 3.5 m, then 0.2 s rise, matching design2 player roll numbers. 2. Duck: drop behind low cover in 0.2 s, head below 1.0 m; peek: lean or rise with rifle first. 3. Register watch scenario "anim-cover" in src/web/scenes.ts, its world in src/core2/scenarios/motion.ts: run to a low wall, duck, peek twice, roll to a second wall.
Check:  WATCH: npm run watch -- anim-cover 8; the roll turns over once toward its direction, the helmet is hidden while ducked, the peek shows rifle and head only
Expect: roll, duck, peek
If stuck: If the model clips the wall, move the pose, not the rule position.
Criteria: I6.1

### S096.04  Animate reloads for five weapon families   [MAX] [T5]
Goal:   Pistol, box magazine, shell-by-shell, bolt and belt reloads each look different and last as long as the rule reload.
Read:   src/render/field2/anim.ts, src/render/field2/soldier.ts, src/core2/reload.ts, src/render/field2/weapons.ts
Change: src/render/field2/anim.ts, src/render/field2/soldier.ts, src/core2/scenarios/motion.ts
Do:     1. Drive hands from reload progress: pistol grip swap, magazine out and in, one shell push, bolt pull, cover lift and belt lay. 2. Cancelled reload returns to aim in 0.1 s; shell-by-shell can stop after any shell. 3. Register watch scenario "anim-reload" in src/web/scenes.ts, its world in src/core2/scenarios/motion.ts: pistol, insas, shotgun three shells, sniper, lmg, each once.
Check:  WATCH: npm run watch -- anim-reload 20; five different hand motions, each ends as the ammo number changes, the lmg takes 5.5 to 6.5 seconds
Expect: 5 reload kinds
If stuck: If hands miss the gun, attach them to weapon anchor points.
Criteria: I6.1

### S096.05  Animate healing and throwing   [MAX] [T5]
Goal:   Bandaging and throwing are readable from the follow camera, and the grenade leaves the hand when the rule releases it.
Read:   src/render/field2/anim.ts, src/render/field2/soldier.ts, src/core2/heal.ts, src/core2/throw.ts
Change: src/render/field2/anim.ts, src/render/field2/soldier.ts, src/core2/scenarios/motion.ts
Do:     1. Heal: kneel, rifle slung, hands wrap the forearm, loop for the item's use time, abort cleanly on damage or movement. 2. Throw: 0.3 s draw, hold while aiming with the arm back, 0.25 s swing; spawn point is the right hand. 3. Register watch scenario "anim-heal-throw" in src/web/scenes.ts, its world in src/core2/scenarios/motion.ts: bandage, then aim and throw a grenade, then smoke.
Check:  WATCH: npm run watch -- anim-heal-throw 12; one knee on ground while bandaging, throwing arm stays back while aiming, grenade leaves from the right hand
Expect: heal and throw
If stuck: No blood on the soldier; the bandage is clean cloth.
Criteria: I6.1

### S096.06  Animate takedown, swing, hit and downed crawl   [MAX] [T5]
Goal:   Khukri takedown, khukri swing, flinch when hit and the downed crawl complete the soldier's animation set.
Read:   src/render/field2/anim.ts, src/render/field2/soldier.ts, src/core2/melee.ts, src/core2/downed.ts
Change: src/render/field2/anim.ts, src/render/field2/soldier.ts, src/core2/scenarios/motion.ts
Do:     1. Takedown: grab from behind and lower, target hidden behind our body; no blade wound is shown. 2. Swing 0.35 s arc; hit: 0.15 s flinch away from the source; downed: slow crawl on elbows, face down. 3. Register watch scenario "anim-melee" in src/web/scenes.ts, its world in src/core2/scenarios/motion.ts: takedown, two swings, take a hit, go down, crawl.
Check:  WATCH: npm run watch -- anim-melee 14; takedown, swing, flinch and crawl all read at normal zoom, and our soldier shows no blood or wound at any moment
Expect: 4 actions, no blood
If stuck: Izzat rule 5: we fall and crawl, never bleed.
Criteria: I6.1

### S096.07  React to hits from four directions   [MAX] [T5]
Goal:   An enemy hit from front, back, left or right flinches away from that side before carrying on.
Read:   src/render/field2/anim.ts, src/render/field2/foes.ts, src/core2/types.ts, src/core2/damage.ts
Change: src/render/field2/anim.ts, src/render/field2/foes.ts, src/core2/damage.ts, test/app2/anim.test.ts
Do:     1. Write the test "anim: hit reaction follows the shot's side": shots from four bearings relative to the foe's facing give four reaction ids and push directions. Run that test too. 2. Sector width 90 degrees; flinch 0.2 s with torso twist away; a head hit snaps the head, a heavy hit (60+ damage) staggers one step. 3. If the hit event has no source point, add optional from in the register src/core2/types.ts and set it in src/core2/damage.ts. Timing stays unchanged. 4. Register watch scenario "hit-sides" in src/web/scenes.ts: camera fixed behind one foe at quarter speed; shots from front, back, left, right, 2 s apart.
Check:  WATCH: npm run watch -- hit-sides 8; at seconds 0, 2, 4, 6 the torso twists away: backward, forward, rightward, leftward in that order
Expect: 4 directions
If stuck: Use the hit event's source position; do not guess from the foe's target.
Criteria: I6.2

### S096.08  Give enemies six different falls   [MAX] [T5]
Goal:   A killed enemy falls in one of six ways chosen by hit side, speed and weapon, and never the same twice running.
Read:   src/render/field2/anim.ts, src/render/field2/foes.ts, src/render/anim.ts
Change: src/render/field2/anim.ts, src/render/field2/foes.ts, src/core2/scenarios/motion.ts
Do:     1. Six falls: backward, forward, spin left, spin right, knees-then-face, blast throw. Pick from hit side; moving foes fall forward. 2. Each 0.7 s, ends flat on the ground and stays; blast throw moves the body 1.5 m visually. 3. Register watch scenario "anim-falls" in src/web/scenes.ts, its world in src/core2/scenarios/motion.ts: six enemies shot from chosen sides, 2 s apart.
Check:  WATCH: npm run watch -- anim-falls 14; six clearly different falls, each away from the force, no body floats or sinks, no dismemberment or exposed wound
Expect: 6 distinct falls
If stuck: Seed the choice from foe id so replays match.
Criteria: I6.2

### S096.09  Show fleeing, surrender and the grenade dive   [MAX] [T5]
Goal:   Fleeing, surrendering and diving from a grenade look unmistakably different from fighting.
Read:   src/render/field2/anim.ts, src/render/field2/foes.ts, src/core2/ai/morale.ts, src/core2/throw.ts
Change: src/render/field2/anim.ts, src/render/field2/foes.ts, src/core2/scenarios/motion.ts
Do:     1. Flee: head low, weapon trailing, arms pumping. Surrender: weapon on the ground, knees, both hands on head. 2. Dive: away from a grenade within 6 m, 0.4 s leap to prone, 0.8 s to rise. 3. Register watch scenario "anim-morale" in src/web/scenes.ts, its world in src/core2/scenarios/motion.ts: a broken squad with one of each.
Check:  WATCH: npm run watch -- anim-morale 10; one man runs, one kneels with hands on head and empty hands, one dives away from the grenade before it bursts
Expect: flee, surrender, dive
If stuck: A surrendered man must stay still so nobody mistakes him for a threat.
Criteria: I6.2

### S096.10  Make each enemy's tell visible   [MAX] [T5]
Goal:   Each of the 12 archetypes shows its tell before its main attack, so a watcher can name the kind.
Read:   src/render/field2/foes.ts, src/render/field2/anim.ts, design2/enemies.json, docs/v2/ENEMIES.md
Change: src/render/field2/anim.ts, src/render/field2/foes.ts, src/core2/scenarios/motion.ts
Do:     1. Read the "tell" of each row in design2/enemies.json and animate or light it for 0.5 s or more before the attack. 2. Skip any tell already drawn by the earlier enemy phases; strengthen it if unreadable at landscape zoom. 3. Register watch scenario "anim-tells" in src/web/scenes.ts, its world in src/core2/scenarios/motion.ts: the 12 kinds one after another, 3 s each, in table order.
Check:  WATCH: npm run watch -- anim-tells 36; all twelve kinds show a different sign at least 0.5 s before their first shot or strike
Expect: 12 of 12 tells
If stuck: Silhouette and light carry further than small hand motions.
Criteria: I6.2

### S096.11  Flash and trace every weapon differently   [MAX] [T5]
Goal:   Each of the 9 guns has its own flash size and tracer length in one table, and a suppressed gun has a fifth of the flash and no tracer.
Read:   src/render/field2/fx2.ts, design2/weapons.json, src/render/valley/effect-combat.ts
Change: src/render/field2/fx2.ts, test/app2/anim.test.ts, src/core2/scenarios/motion.ts
Do:     1. Write the test "anim: nine guns have distinct flash and tracer": every pair differs by 0.05 m flash or 0.5 m tracer; suppressed flash x0.2, no tracer. 2. Move the per-gun flash numbers from the gun phases into one table in fx2.ts: flash 0.2 to 0.9 m, life 40 to 70 ms, tracer 1 to 6 m. 3. Keep instances pooled; lmg every third round bright; no light source per shot. Run the named test too. 4. Register watch scenario "fx-guns" in src/web/scenes.ts, world in motion.ts; watch it once and check flashes start at the muzzle.
Check:  WATCH: npm run watch -- fx-guns 20; with gun name on screen at quarter speed, nine flashes differ in size or tracer length; suppressed shows no tracer
Expect: 9 looks, suppressed bare
If stuck: One instanced pool for flashes; no light source per shot.
Criteria: I6.3

### S096.12  Throw impacts, dust and snow by material   [MAX] [T5]
Goal:   Bullets and footfalls raise the right debris for wood, tin, sandbag, stone, ice, earth and snow.
Read:   src/render/field2/fx2.ts, design2/cover.json, src/render/valley/spindrift.ts, src/render/valley/tracks.ts
Change: src/render/field2/fx2.ts, src/core2/scenarios/motion.ts
Do:     1. Impact table: wood splinters, tin sparks, sandbag sand puff, stone chips and grey dust, ice white shards, earth brown clod. 2. Running and rolling on snow raise puffs; going prone raises one larger puff. Pool 256 particles, oldest reused. 3. Register watch scenario "fx-impacts" in src/web/scenes.ts, its world in src/core2/scenarios/motion.ts: shoot seven surfaces left to right, then run and roll through snow.
Check:  WATCH: npm run watch -- fx-impacts 14; seven impacts differ in colour or shape from their neighbours, each starts where its bullet lands, puffs at the feet
Expect: 7 materials
If stuck: Keep particle life under 0.8 s so cover stays readable.
Criteria: I6.3

### S096.13  Show enemy blood only, with khoon band   [STD] [T5]
Goal:   An enemy hit makes a small blood puff only when the khoon setting is on, and our side never does.
Read:   src/render/field2/fx2.ts, src/web/play2.ts, src/render/fx.ts, src/core2/types.ts
Change: src/render/field2/fx2.ts, src/web/play2.ts, test/app2/anim.test.ts
Do:     1. Write the test "anim: khoon band hides enemy blood and ours never bleed": Run that test too. 2. enemy hit with blood on gives one puff, off gives a dust puff, soldier or ally hit gives none either way. 3. fx2 takes blood: boolean; the puff is small, under 0.4 m, gone in 0.5 s, no pools on snow. 4. Pass the saved blood setting from src/web/play2.ts to fx2. 5. Register see-scene "blood-band" in src/web/scenes.ts: three still panels at the puff tick: foe hit blood on, blood off, soldier hit; camera side-on 6 m.
Check:  SEE: npm run see -- blood-band --size 1280x720; left panel shows a small dark puff on the foe; middle a dust puff; right no dark puff on our soldier
Expect: 1 of 3 has blood
If stuck: Surrendered and dead bodies never spawn new blood.
Criteria: I6.3

### S096.14  Burn fire, roll smoke and warn of shells   [MAX] [T5]
Goal:   Fires, smoke clouds, shell warning circles and the storm wall are drawn and match their rule areas.
Read:   src/render/field2/fx2.ts, src/core2/placed.ts, src/core2/royale/storm.ts, src/render/valley/effect-combat.ts
Change: src/render/field2/fx2.ts, src/render/field2/world.ts, src/core2/scenarios/motion.ts
Do:     1. Smoke and fire radius come from the rule objects; smoke is opaque at the centre, fire flickers and lights the snow. 2. Warning circle fills over the 1.5 s shell warning; storm wall is a tall white band at the circle radius. 3. Register watch scenario "fx-field" in src/web/scenes.ts, its world in src/core2/scenarios/motion.ts: smoke, a fire, three shells, then the wall sweeping past.
Check:  WATCH: npm run watch -- fx-field 16; man inside smoke is invisible, fire changes shape between frames, three circles fill before blasts, wall spans the frame height
Expect: 4 effects match
If stuck: If overdraw drops frames, use fewer larger smoke puffs.
Criteria: I6.3

### S096.15  Watch the turn and zoom in live play   [MAX] [T5]
Goal:   In live play an automatic turn never passes its target, the held stick keeps its direction, zoom eases in, and reduce motion slows the turn.
Read:   design2/view.json, src/app2/look.ts, src/web/play2.ts
Change: src/app2/look.ts, src/web/play2.ts, src/core2/scenarios/motion.ts
Do:     1. Turn speed, latch and zoom were built in phases 18 and 20; add no new rule, ramp or number, and do not touch kick. 2. Under a watch query flag only, print heading, target bearing, zoom, stick world direction and time on screen. 3. Register watch scenario "feel-turn" in src/web/scenes.ts: stick held up, sniper, a foe 200 m at bearing 150, tap its marker at 2 s. 4. The same scenario repeats at 8 s with reduce motion. Add that foe in motion.ts. 5. Watch it and fix any jump in look.ts or play2.ts.
Check:  WATCH: npm run watch -- feel-turn 14; heading rises to 150, never above, in about 1.3 s; stick direction unchanged while turning; zoom climbs gradually; second turn about 2.5 s
Expect: no overshoot, latched, calm slower
If stuck: The turn and zoom tests of phases 18 and 20 must stay green.
Criteria: I6.4

### S096.16  Mark hits and confirm kills   [MAX] [T5]
Goal:   A hit shows a short marker on the target, a head hit a different one, and a kill a confirmation.
Read:   src/render/field2/anim.ts, src/render/hud2.ts, src/app2/hud2.ts, src/core2/types.ts
Change: src/render/hud2.ts, src/render/field2/anim.ts, test/app2/anim.test.ts
Do:     1. Write the test "anim: hit head and kill markers differ and expire": hit, head hit, armour hit and kill give four marker shapes; each gone by 0.6 s. 2. Shapes: four short ticks, ticks plus dot, small shield, cross with ring; colour is never the only difference. Run the named test too. 3. Marker size is in screen pixels, so assert it is the same at zoom 1 and at zoom 12. 4. Draw at the target's screen point; a soft tap sound already comes from the sound cues. 5. Register see-scene "hit-marks" in src/web/scenes.ts: four still panels at zoom 1: hit, head hit, armour hit, kill, each marker held.
Check:  SEE: npm run see -- hit-marks --size 1280x720; four panels show four different shapes: ticks, ticks with dot, small shield, cross with ring; target uncovered
Expect: 4 shapes
If stuck: Do not cover the target: keep markers as a ring of small strokes.
Criteria: I6.4

### S096.17  Show low health and suppression at the edges   [MAX] [T5]
Goal:   Below 30 health the screen edge warns, under suppression it darkens, and reduce motion stops the pulsing.
Read:   src/render/field2/anim.ts, src/render/hud2.ts, src/core2/suppress.ts, src/core2/types.ts
Change: src/render/hud2.ts, src/render/field2/anim.ts, test/app2/anim.test.ts
Do:     1. Write the test "anim: edge look for low health and suppression": health 80 none, 29 red-brown edge, suppressed dark edge; reduced motion gives constant alpha, no pulse or shake. 2. Low health pulse 1.2 Hz, alpha 0.15 to 0.35. Suppression alpha up to 0.3 by its level. Run the named test too. 3. Never draw inside the middle 60% of the screen. 4. Register see-scene "edge-look" in src/web/scenes.ts: three panels: health 80, health 29, suppressed, same camera.
Check:  SEE: npm run see -- edge-look --size 1280x720; first panel has clean edges; second a red-brown edge; third a dark edge; centres of all three unchanged
Expect: none, red, dark
If stuck: This is an edge tint, not blood on our soldier.
Criteria: I6.4

### S096.18  Make every set-piece glance safe   [MAX] [T5]
Goal:   All 20 operations' set-piece scenes glance at their event and hand control back, end at once if the soldier is hit, and cut with reduce motion.
Read:   src/film/films/scenes.ts, src/film/player.ts, src/web/play2.ts, src/core2/objectives.ts
Change: src/render/field2/anim.ts, src/web/play2.ts, src/film/films/scenes.ts, test/app2/anim.test.ts
Do:     1. Write the test "anim: all twenty set pieces glance and give control back": count 20 scenes; each targets its event and ends within 4 s. Run that test too. 2. Same test: a hit ends the glance that tick; reduce motion cuts; input is never blocked; look returns to its earlier direction. 3. Reuse the scenes of phase 89; add pure glance(from, to, t) in anim.ts turning look at most 120 degrees a second each way. 4. Drive their camera through glance from src/web/play2.ts; do not add new events or scenes. 5. Register watch scenario "glance-check" in src/web/scenes.ts: op01 set piece with a heading readout; then again with a hit at its second second; camera of play.
Check:  WATCH: npm run watch -- glance-check 10; heading turns to the event and returns to its first value; in the second run it returns at the hit
Expect: glance, return, hit ends it
If stuck: If a scene pauses the game, keep the pause but still end it on Skip and cut with reduce motion.
Criteria: G3.3

### S096.19  Count one grade from points, harm and alarms   [STD] [T1]
Goal:   src/app2/win.ts gives a mission a grade S to D from points, then applies the harm drop of phase 16 and the alarm cap of phase 93; royale shows rank, no letter.
Read:   src/core2/izzat.ts, src/app2/stats.ts, src/app2/result2.ts, design2/missions.json
Change: src/app2/win.ts, src/app2/result2.ts, test/app2/win.test.ts
Do:     1. Write the test "win: grade composes points harm and alarm cap": five runs give S, A, B, C, D; an S run with harm gives A. 2. Same test: an S run with two alarms on a counting mission gives B; a royale result has rank and no grade. 3. Points: optional goals 10 each (3), no alarm 15, health at end 60 or more 15, accuracy 35% or more 15, within mission minutes 25. 4. S 85+, A 70+, B 50+, C 30+, else D. Then runGrade from izzat.ts, then gradeCap from stats.ts. 5. Show the one letter on result2.ts; keep the royale rank view of phase 88.
Check:  npm run test:one -- "win: grade composes points harm and alarm cap"
Expect: 1 pass, 0 fail
If stuck: Grade never changes rewards already paid by earlier phases.
Criteria: G7.3

### S096.20  Replay the last kill in slow motion   [MAX] [T5]
Goal:   On a win the replay log is re-simulated and the last kill plays at quarter speed, with a working Skip.
Read:   src/core2/replay.ts, src/core2/fingerprint.ts, src/app2/win.ts, src/web/play2.ts
Change: src/app2/win.ts, src/web/play2.ts, src/core2/replay.ts, test/app2/win.test.ts
Do:     1. Write the test "win: last kill window replays at quarter speed": Run that test too. 2. from a bot win log, the window starts 45 ticks before the last kill, ends 15 after, speed 0.25, same fingerprint. 3. Extend playLog2 in src/core2/replay.ts with an optional stop tick and per-tick callback; look from behind the shooter toward the target. 4. Assert a log with no kill returns no window. 5. Skip is visible at once and jumps to the flag; if the win had no kill, skip the replay. 6. Register watch scenario "last-kill" in src/web/scenes.ts: bot win of chowki7 from the last 2 s, the replay with its Skip, camera of play.
Check:  WATCH: npm run watch -- last-kill 12; Skip visible from the first replay frame; the fall takes about four times as long as live; then the flag
Expect: slow kill, then flag
If stuck: If re-simulation is slow, keep a world snapshot every 10 s while playing.
Criteria: G7.2

### S096.21  Raise the flag against the mission's backdrop   [MAX] [T5]
Goal:   A win raises the whole clean flag at the place the mission ended, above everything in frame and never touching ground.
Read:   src/app2/win.ts, src/render/field2/world.ts, src/render/valley/summit-mast.ts
Change: src/app2/win.ts, src/web/play2.ts, src/render/field2/world.ts
Do:     1. Stage it in the mission's own loaded scene at the last objective, keeping its light and weather; reuse the mast and flag drawing. 2. 8 s: flag starts folded on the halyard above ground, rises, opens fully at the top; soldier stands and salutes; no HUD over it. 3. Register watch scenario "win-flag" in src/web/scenes.ts for chowki7 at night.
Check:  WATCH: npm run watch -- win-flag 10; post scenery behind, flag starts above ground, reaches the mast top highest in frame, no HUD or body in any frame
Expect: flag whole, above everything
If stuck: Show no bodies in the flag shot; set look away from them.
Criteria: G7.1

### S096.22  Make a share picture on the device   [STD] [T5]
Goal:   The win screen can make a share picture with mission, grade or rank, time and kills, using no network.
Read:   src/app2/win.ts, src/app2/result2.ts, src/core/data/strings.ts
Change: src/app2/win.ts, src/web/play2.ts, test/app2/win.test.ts
Do:     1. Write the test "win: share picture lines and no network": the layout is 1200 x 630 with title, grade or rank, time, kills in the chosen language; no URL fetch. 2. Draw on an offscreen canvas; offer navigator.share with the file when present, else a save link. Run the named test too. 3. Include no name, id or location of the player. Add three-language keys for its labels and button. 4. Add the label keys to the register src/core/data/strings.ts. 5. Register see-scene "share-card" in src/web/scenes.ts: the share picture of a fixed chowki7 win, grade A, 9:30, 14 kills.
Check:  SEE: npm run see -- share-card --size 1200x630; picture reads Chowki 7, grade A, 9:30 and 14 kills, no player name, nothing cut off
Expect: 4 facts, no name
If stuck: Draw only shapes and text so the canvas stays exportable.
Criteria: G7.4

### S096.23  Join replay, flag and result into one win   [MAX] [T5]
Goal:   Winning a mission plays last kill, flag and result in order, under 20 s, each part skippable.
Read:   src/app2/win.ts, src/web/play2.ts, src/app2/result2.ts
Change: src/app2/win.ts, src/web/play2.ts, src/app2/result2.ts, test/app2/win.test.ts
Do:     1. Write the test "win: replay flag result in order and skippable": order holds, total under 20 s, skipping each part reaches the next, the win is saved. 2. In win.ts add that pure sequence; drive it from play2.ts on the won event; music turns to victory at the flag. Run the named test too. 3. Register watch scenario "win-full" in src/web/scenes.ts: bot wins chowki7, no skips.
Check:  WATCH: npm run watch -- win-full 22; slow-motion kill, then the flag, then the result with grade, in that order, no black or frozen second
Expect: replay, flag, result
If stuck: Leaving mid-sequence must still save the win.
Criteria: G7.1, G7.2

### S096.24  Keep effects inside a fixed budget   [MAX] [T1]
Goal:   In the busiest effect scene every effect comes from fixed pools and nothing grows over a minute of fighting.
Read:   src/render/field2/fx2.ts, src/render/valley/effect-pool.ts
Change: src/render/field2/fx2.ts, test/app2/anim.test.ts
Do:     1. Write the test "anim: effect pools stay fixed under stress": push 5000 mixed effect events through fx2; live counts never exceed the caps and arrays do not grow. 2. Caps: particles 256, tracers 192, flashes 32, markers 16, smoke puffs 64, fires 12. 3. Assert also that changing the world calls dispose on every pool material once. 4. Reuse the oldest entry when full; dispose materials when the world changes.
Check:  npm run test:one -- "anim: effect pools stay fixed under stress"
Expect: 1 pass, 0 fail
If stuck: Frame rate itself is measured in phase 98; here only bound the counts.
Criteria: I6.3

### S096.25  Phase gate: Harkat, asar aur jeet ka pal   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S096/spec.md, specs/S096/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S096/tasks.md, docs/v2/SCORE.md, specs/S096/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
