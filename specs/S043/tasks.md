# S043 Chhupne ka saamaan: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S043.01 [STD] [T1] Give lamps switches; add conceal zones and bodies
- [ ] S043.02 [MAX] [T1] An off lamp no longer lights the night
- [ ] S043.03 [STD] [T1] Lamps go out by switch
- [ ] S043.04 [MAX] [T1] Lamps break when shot
- [ ] S043.05 [MAX] [T1] Dark limits the soldier; goggles see to 60 m
- [ ] S043.06 [MAX] [T1] Bushes hide crouched soldiers past 6 m
- [ ] S043.07 [STD] [T1] Prone and still is unseen past 8 m
- [ ] S043.08 [STD] [T1] Snow cloak cuts detection range
- [ ] S043.09 [MAX] [T1] Moving in a bush shakes it
- [ ] S043.10 [MAX] [T1] Radios and generators can be switched off
- [ ] S043.11 [MAX] [T1] A dead device lures the nearest foe
- [ ] S043.12 [MAX] [T1] Unseen suppressed kills raise no alarm
- [ ] S043.13 [MAX] [T1] A seen body starts a pair search
- [ ] S043.14 [MAX] [T1] Drag bodies at 0.8 m/s
- [ ] S043.15 [STD] [T1] Hidden bodies are never found
- [ ] S043.16 [MAX] [T4] Night camp arena prints hiding numbers
- [ ] S043.17 [MAX] [T5] Draw lamps, fires and their pools
- [ ] S043.18 [MAX] [T5] Draw bushes, grass, snow and shaking
- [ ] S043.19 [MAX] [T5] Show carried bodies and dead devices
- [ ] S043.20 [MAX] [T5] Sounds for rustle, switch, glass, drag
- [ ] S043.21 [STD] [T1] One context button to switch, drag or drop
- [ ] S043.22 [MAX] [T5] Watch hidden icon, goggle view and white-out
- [ ] S043.23 [MAX] [T1] Bot plays the quiet way
- [ ] S043.24 [STD] [T4] Measure step cost with hiding on
- [ ] S043.25 [STD] [T2] Phase gate: Chhupne ka saamaan

### S043.01  Give lamps switches; add conceal zones and bodies   [STD] [T1]
Goal:   World lights carry an id, on flag and generator link, and World2 gains concealment zones and bodies, all copied from the scenario by createWorld2.
Read:   src/core2/types.ts, src/core2/scenario.ts, src/core2/world.ts, src/core2/placed.ts
Change: src/core2/types.ts, src/core2/scenario.ts, src/core2/world.ts, test/core2/light.test.ts
Do:     1. Write the test "light: world copies switchable lamps, conceal zones and bodies". Scenario with one of each; assert the world holds them. 2. World2 already keeps lights (phase 4; phase 39 adds radius, kind, end). Extend that one list with id, on, generator id or null. Default on true. 3. Add ConcealZone {kind bush, tallgrass, grass, snow; centre; radius} and Body {id, at, kind, seen, carried}; default empty so old scenarios load.
Check:  npm run test:one -- "light: world copies switchable lamps"
Expect: 1 pass, 0 fail
If stuck: Do not add a second light list. A fire is a light with kind fire and cannot be off.

### S043.02  An off lamp no longer lights the night   [MAX] [T1]
Goal:   At night a switched-off lamp no longer restores sight range, while a lit lamp or fire still restores it for a target within 10 m.
Read:   docs/v2/SENSES.md, src/core2/vision.ts, src/core2/ai/senses.ts, src/core2/types.ts
Change: src/core2/light.ts, src/core2/vision.ts, src/core2/ai/senses.ts, test/core2/light.test.ts
Do:     1. Write the test "light: an off lamp no longer restores night sight": foe range 45 m: lamp on gives 45, off gives 22.5, fire 45. 2. In src/core2/light.ts add isLit(world, at): true within 10 m of a light that is on. 3. Make the lamp test in src/core2/vision.ts and src/core2/ai/senses.ts call isLit; delete their own distance loops.
Check:  npm run test:one -- "light: an off lamp"
Expect: 1 pass, 0 fail
If stuck: Phases 4 and 11 already lift dusk and night beside a lamp. Only the on flag is new; keep fog and storm unlifted.
Criteria: C4.1

### S043.03  Lamps go out by switch   [STD] [T1]
Goal:   A soldier within 2 m of a lit lamp can switch it off with an interact input taking 0.5 s, after which the lamp gives no light.
Read:   src/core2/light.ts, src/core2/step.ts, src/core2/types.ts
Change: src/core2/light.ts, src/core2/step.ts, test/core2/light.test.ts
Do:     1. Write the test "light: switch puts a lamp out": 15 interact ticks at 1.5 m switch it off; isLit is false. 2. Add Input2 field use: null or {kind lamp, id}. Hold 15 ticks within 2 m of a lit lamp switches it off. 3. Fires cannot be switched off. Moving, firing or being hit cancels. Emit an event lampOut with no noise.
Check:  npm run test:one -- "light: switch puts a lamp out"
Expect: 1 pass, 0 fail
If stuck: The world steps 30 times a second, so 0.5 s is 15 ticks.
Criteria: C4.2

### S043.04  Lamps break when shot   [MAX] [T1]
Goal:   A tapped lamp inside the gun sight limit is shot by the soldier, goes out on the first hit, and makes 20 m of breaking-glass noise.
Read:   src/core2/fire.ts, src/core2/aim.ts, src/core2/noise.ts
Change: src/core2/light.ts, src/core2/aim.ts, src/core2/fire.ts, test/core2/light.test.ts
Do:     1. Write the test "light: a shot lamp goes dark and rings glass": tap a lamp 15 m away with INSAS, step until out, assert a 20 m noise. 2. Let tap-to-target accept a lamp id; automatic target choice never picks a lamp. 3. Lamp shots use the normal hit chance with target factor 0.5; one hit breaks it and spends a round. Respect sightLimit(gun) from src/core2/aim.ts. 4. Number lamps from the same id counter as foes, so a tap id never means both; assert the lamp id matches no foe id.
Check:  npm run test:one -- "light: a shot lamp goes dark"
Expect: 1 pass, 0 fail
If stuck: Do not let fire-by-itself spend ammunition on lamps without a tap; cover must still block the line to the lamp.
Criteria: C4.2

### S043.05  Dark limits the soldier; goggles see to 60 m   [MAX] [T1]
Goal:   At night the soldier targets an unlit foe only within 30 m, within 60 m with goggles, and goggles white out for 2 s on glare or a near blast.
Read:   docs/v2/GEAR.md, src/core2/aim.ts, src/core2/placed.ts, src/core2/items.ts
Change: src/core2/light.ts, src/core2/aim.ts, src/core2/data/senses.ts, test/core2/light.test.ts
Do:     1. Write the test "light: goggles see 60 m in the dark and white out": unlit foe 45 m: no target; goggles: target; a flare: none for 60 ticks. 2. In pickTarget skip unlit foes beyond 30 m at night, 60 m with nvg carried; lit foes keep normal range. Put 30 and 60 in src/core2/data/senses.ts. 3. White-out: whiteUntil = tick + 60 while hasGlare (src/core2/placed.ts) is true at the soldier, or a blast lands within 15 m. 4. While white, pickTarget returns none for goggle wearers.
Check:  npm run test:one -- "light: goggles see 60 m in the dark"
Expect: 1 pass, 0 fail
If stuck: 30 m without goggles is a card choice. Do not change visionRange or foe sight.
Criteria: C4.3

### S043.06  Bushes hide crouched soldiers past 6 m   [MAX] [T1]
Goal:   A crouched or prone soldier inside a bush or tall grass zone is unseen by any foe more than 6 m away.
Read:   docs/v2/SENSES.md, src/core2/los.ts, src/core2/ai/senses.ts, src/core2/data/senses.ts
Change: src/core2/conceal.ts, src/core2/ai/senses.ts, src/core2/data/senses.ts, test/core2/conceal.test.ts
Do:     1. Write the test "conceal: bush hides a crouched soldier beyond 6 m": crouched at 7 m stays 0; at 5 m rises; standing 7 m rises. 2. In src/core2/conceal.ts add concealedFrom(world, viewer, target): boolean. Put the 6 m bush limit in src/core2/data/senses.ts. 3. Call it from the sight test in src/core2/ai/senses.ts after line of sight. Also test tall grass and a prone soldier.
Check:  npm run test:one -- "conceal: bush hides"
Expect: 1 pass, 0 fail
If stuck: A foe already in combat who saw the soldier enter keeps the last-known spot; he only loses live sight.
Criteria: C5.1

### S043.07  Prone and still is unseen past 8 m   [STD] [T1]
Goal:   A soldier lying still in open grass, or on snow wearing the cloak, gets the concealed flag, so no foe beyond 8 m sees him.
Read:   src/core2/conceal.ts, src/core2/ai/senses.ts, src/core2/step.ts, docs/v2/SENSES.md
Change: src/core2/conceal.ts, src/core2/step.ts, test/core2/conceal.test.ts
Do:     1. Write the test "conceal: prone and still in grass or snow, unseen past 8 m": grass 9 m unseen, 7 m seen; bare snow 9 m seen. 2. Phase 11 already hides a concealed, prone, still soldier beyond 8 m. Each tick in step.ts set soldier.concealed from grass zones, or snow zones with the cloak. 3. Keep bush and tall grass at the stricter 6 m rule from the last pocket; add one assertion that crawling in grass at 9 m is seen.
Check:  npm run test:one -- "conceal: prone and still"
Expect: 1 pass, 0 fail
If stuck: Do not write a second 8 m rule. bush and tallgrass keep their stricter 6 m rule.
Criteria: C3.2

### S043.08  Snow cloak cuts detection range   [STD] [T1]
Goal:   Wearing the snow cloak on a snow zone multiplies every foe's detection range by 0.6, and off snow it changes nothing.
Read:   docs/v2/GEAR.md, src/core2/ai/senses.ts, src/core2/inventory.ts, src/core2/data/senses.ts
Change: src/core2/conceal.ts, src/core2/ai/senses.ts, src/core2/data/senses.ts, test/core2/conceal.test.ts
Do:     1. Write the test "conceal: cloak cuts range to 60 percent on snow only": 45 m range becomes 27 m on snow, 45 m on grass. 2. In sightRange of src/core2/ai/senses.ts multiply by 0.6 when the cloak is carried and the soldier stands in a snow zone; put 0.6 in src/core2/data/senses.ts. 3. Multiply with stance range (crouch 0.75, prone 0.5) and light; assert night plus cloak plus standing gives 13.5 m.
Check:  npm run test:one -- "conceal: cloak cuts range"
Expect: 1 pass, 0 fail
If stuck: A lit target still keeps the cloak factor; light and cloth are separate factors.
Criteria: C5.2

### S043.09  Moving in a bush shakes it   [MAX] [T1]
Goal:   Moving in a bush emits a rustle and a noise, 2 m prone, 4 m crouched, 6 m standing, at most once each 0.5 s, and foes who see it grow suspicious.
Read:   src/core2/noise.ts, src/core2/ai/senses.ts, src/core2/conceal.ts
Change: src/core2/conceal.ts, src/core2/ai/senses.ts, test/core2/conceal.test.ts
Do:     1. Write the test "conceal: crawling in a bush is heard and seen": foe at 1.5 m hears; foe 20 m, clear sight, reaches 35; 3 s gives at most 6 rustles. 2. Emit event rustle {zone, at} while speed is above 0 in bush or tallgrass; noise radius: prone 2 m, crouched 4 m, standing 6 m. 3. A foe whose cone holds the shaking bush within half his vision range is raised to suspicious, never to seen.
Check:  npm run test:one -- "conceal: crawling in a bush"
Expect: 1 pass, 0 fail
If stuck: A shake raises awareness to 35 at most per foe; it gives him the bush centre, not the soldier's position.
Criteria: C5.3

### S043.10  Radios and generators can be switched off   [MAX] [T1]
Goal:   Switching off a radio or generator within 2 m takes 1 s, makes no noise at the spot, and darkens lamps wired to that generator.
Read:   src/core2/light.ts, src/core2/step.ts, src/core2/types.ts, src/core2/fire.ts
Change: src/core2/light.ts, src/core2/step.ts, src/core2/fire.ts, test/core2/light.test.ts
Do:     1. Write the test "light: a generator switched off darkens its lamps": two wired lamps go out, the unwired stays, no noise; a shot radio dies with 12 m noise. 2. Add world objects Device {id, kind radio or generator, at, on, health}. Scenario lists them; lamps carry generator id. 3. Switching takes 30 ticks; emit deviceOff {id}. One bullet also breaks a device with a 12 m noise.
Check:  npm run test:one -- "light: a generator switched off"
Expect: 1 pass, 0 fail
If stuck: Quiet switching emits no noise event at all; breaking it does.
Criteria: C8.4

### S043.11  A dead device lures the nearest foe   [MAX] [T1]
Goal:   When a radio or generator stops, the nearest free foe within 40 m walks to it, looks for 8 to 12 s and goes back.
Read:   src/core2/ai/states.ts, src/core2/ai/routine.ts, src/core2/light.ts
Change: src/core2/ai/states.ts, src/core2/light.ts, test/core2/light.test.ts
Do:     1. Write the test "light: a silenced radio lures the nearest foe": foes at 12 m and 25 m: only the nearer goes and returns; at a generator he relights it. 2. After 1 s of silence send that one foe to suspicious with the device as the look point; reuse the suspicious state. 3. Foes in alert or combat ignore it. If he reaches a generator, he switches it on again after looking; wired lamps relight.
Check:  npm run test:one -- "light: a silenced radio"
Expect: 1 pass, 0 fail
If stuck: Only one foe per device per 60 s. A sleeping foe is not free.
Criteria: C8.4

### S043.12  Unseen suppressed kills raise no alarm   [MAX] [T1]
Goal:   A suppressed pistol kill that no foe sees or hears changes no foe's awareness or state.
Read:   src/core2/attach.ts, src/core2/noise.ts, src/core2/ai/squad.ts, src/core2/step.ts
Change: src/core2/bodies.ts, src/core2/step.ts, src/core2/ai/squad.ts, test/core2/bodies.test.ts
Do:     1. Write the test "bodies: an unseen suppressed kill stays quiet": noise 45 x 0.25 = 11.25 m; partner 20 m behind a wall: routine, awareness 0, one body. 2. In step.ts create a Body (src/core2/bodies.ts) for each kill event; a dead foe emits no shout, no squad share and no radio call. 3. Add the counter-case: the same partner with line of sight to the victim at the kill goes alert.
Check:  npm run test:one -- "bodies: an unseen suppressed kill"
Expect: 1 pass, 0 fail
If stuck: The impact on the body is inside the gun noise radius; do not add a second, larger impact noise at the victim.
Criteria: C6.3

### S043.13  A seen body starts a pair search   [MAX] [T1]
Goal:   A foe who sees a body within his cone and range becomes alert, calls a partner and both search outward from it.
Read:   src/core2/ai/states.ts, src/core2/ai/squad.ts, src/core2/bodies.ts
Change: src/core2/bodies.ts, src/core2/ai/states.ts, src/core2/ai/senses.ts, test/core2/bodies.test.ts
Do:     1. Write the test "bodies: a found body brings two searchers": two living foes; one walks past a body; within 2 s both are alert and moving. 2. A body is seen like a prone man: cone, light and range. Mark it seen once. Hiding places are the pocket after dragging. 3. Alert lasts 30 to 45 s with the body as last-known point; partner is the nearest living foe within 25 m, else he searches alone.
Check:  npm run test:one -- "bodies: a found body"
Expect: 1 pass, 0 fail
If stuck: A body already marked seen must not restart the alert each tick.
Criteria: C10.1

### S043.14  Drag bodies at 0.8 m/s   [MAX] [T1]
Goal:   The soldier can grab a body within 1.5 m, drag it at 0.8 m/s without firing, and drop it.
Read:   src/core2/move.ts, src/core2/bodies.ts, src/core2/step.ts
Change: src/core2/bodies.ts, src/core2/move.ts, src/core2/step.ts, test/core2/bodies.test.ts
Do:     1. Write the test "bodies: dragging moves a body at 0.8 m/s": 5 s gives 4 m, no shots, 2.5 m noise events; drop leaves it there. 2. Add inputs grabBody and dropBody. While carried the body follows 0.8 m behind the soldier and collides with cover. 3. No sprint, roll, prone or reload while dragging; a hit drops it. Dragging noise 2.5 m.
Check:  npm run test:one -- "bodies: dragging moves"
Expect: 1 pass, 0 fail
If stuck: Drag speed overrides stance speed; walk is 2.2 and crouch 1.3 otherwise.
Criteria: C7.4

### S043.15  Hidden bodies are never found   [STD] [T1]
Goal:   A body dropped inside a concealment zone or behind high cover is not noticed by a foe who cannot see it.
Read:   src/core2/bodies.ts, src/core2/conceal.ts, src/core2/ai/senses.ts, src/core2/los.ts
Change: src/core2/bodies.ts, src/core2/conceal.ts, test/core2/bodies.test.ts
Do:     1. Write the test "bodies: a hidden body is not found": bush body at 8 m, walled body; 20 s patrol stays routine. 2. Call concealedFrom for bodies as prone and still: unseen beyond 6 m in bush or tallgrass, beyond 8 m in grass. 3. High cover and walls block through the existing line of sight; add the case of a foe at 3 m finding the bush body.
Check:  npm run test:one -- "bodies: a hidden body"
Expect: 1 pass, 0 fail
If stuck: A carried body is visible whenever the soldier is; do not hide it by the soldier's cloak.
Criteria: C7.4

### S043.16  Night camp arena prints hiding numbers   [MAX] [T4]
Goal:   The arena run night-camp prints detection ranges for night, lamp, bush, cloak and grass that match the senses table.
Read:   tools/arena.ts, docs/v2/SENSES.md, src/core2/conceal.ts, src/core2/scenario.ts
Change: tools/arenas/nightcamp.ts, tools/arena.ts, src/core2/scenarios/nightcamp.ts
Do:     1. Add scenario night-camp: night, two lamps on one generator, one fire, a radio, three bushes, a snow patch, four foes. 2. Add tools/arenas/nightcamp.ts, list it in tools/arena.ts as night-camp; per case find the farthest distance a bandookchi (range 45 m) notices within 20 s. 3. Print expected beside measured: night 22.5, lit 45, bush crouched 6, grass still 8, cloak snow 27. Exit 1 on over 1 m error. 4. Also register night-camp in src/core2/scenarios/index.ts.
Check:  npm run arena -- night-camp
Expect: five rows, all OK, exit 0
If stuck: Measure by stepping the sim, not by calling the range function; step distance 0.5 m.
Criteria: C4.1, C5.1

### S043.17  Draw lamps, fires and their pools   [MAX] [T5]
Goal:   In the night camp a lit lamp and a fire each throw a warm ground disc of 10 m radius, and the switched-off lamp throws none.
Read:   src/render/field2/world.ts, src/render/valley/atmosphere.ts, src/core2/light.ts
Change: src/render/field2/world.ts, src/render/field2/cover.ts, src/core2/scenarios/nightcamp.ts
Do:     1. Draw a lamp post and a fire model; a warm ground decal of 10 m radius per lit source; at most 4 real point lights nearest the soldier. 2. Register the see-scene night-camp in src/web/scenes.ts. One of the two lamps is off; the fire burns; two foes stand in view. 3. Darken sky and fog with the night values already used by src/render/valley/atmosphere.ts.
Check:  SEE: npm run see -- night-camp --size 2400x1080; exactly two warm ground discs about 10 m in radius; one lamp post has no disc; soldier and two foes can each be pointed to
Expect: all four seen in picture
If stuck: Do not add shadows to point lights; phone frame time matters more.
Criteria: C4.1, C4.2

### S043.18  Draw bushes, grass, snow and shaking   [MAX] [T5]
Goal:   Bush and tall grass zones are drawn as clumps the crouched soldier sits inside, and they visibly shake when he moves.
Read:   src/render/field2/world.ts, src/render/valley/breeze.ts, src/render/field2/fx2.ts
Change: src/render/field2/world.ts, src/render/field2/fx2.ts, src/core2/scenarios/nightcamp.ts
Do:     1. Draw bush and tallgrass zones with instanced low-poly clumps sized to the zone radius; snow zones as a pale patch. 2. On the rustle event, sway that zone's instances for 0.4 s. Keep the soldier visible by fading clumps over him to 50%. 3. Register the watch-scenario night-bush in src/web/scenes.ts. Crouch into a bush by second 2, wait to second 6, crawl to second 10, stop.
Check:  WATCH: npm run watch -- night-bush 14; bush clumps are motionless from second 2 to 6, sway during the crawl from 6 to 10, and the soldier is visible throughout
Expect: still, then sway, soldier visible
If stuck: Read zone positions from the world; the renderer holds no game state.
Criteria: C5.1, C5.3

### S043.19  Show carried bodies and dead devices   [MAX] [T5]
Goal:   A dragged body trails the soldier by its shoulders, and a switched-off generator loses its lit dot while its two lamps go dark.
Read:   src/render/field2/foes.ts, src/render/field2/world.ts, src/render/field2/soldier.ts, src/core2/bodies.ts
Change: src/render/field2/soldier.ts, src/render/field2/foes.ts, src/render/field2/world.ts, src/core2/scenarios/nightcamp.ts
Do:     1. Add a drag pose: soldier bent, walking backwards; the dead foe's model lies along the path behind him. 2. Radio and generator get a small lit dot when on, none when off. 3. Register the watch-scenario night-drag in src/web/scenes.ts. Switch the generator off at second 3, then drag one body into a bush.
Check:  WATCH: npm run watch -- night-drag 30; the generator dot vanishes and its two lamps go dark at second 3, the body trails the soldier without a gap into the bush
Expect: dot, lamps, drag seen
If stuck: Reuse the existing death pose from foes.ts; only move and rotate it while carried.
Criteria: C7.4

### S043.20  Sounds for rustle, switch, glass, drag   [MAX] [T5]
Goal:   Rustle, lamp glass, switch click, generator stopping and body drag exist as five distinct synthesised cues.
Read:   src/web/mixer.ts, src/web/play2.ts, tools/hear.ts
Change: src/audio/stealth.ts, src/web/play2.ts
Do:     1. In src/audio/stealth.ts add five synthesised recipes: rustle, glass, switch, generator-stop, drag. No audio files. 2. Play them in src/web/play2.ts from rustle, lampOut, deviceOff events and while dragging. 3. Register the hear-cue stealth in src/web/cues.ts playing all five, 1 s apart.
Check:  HEAR: npm run hear -- stealth; five distinct sounds in order: leaves, breaking glass, click, engine dying down, cloth dragging on ground
Expect: five clear sounds
If stuck: Keep rustle quiet and short; it repeats every 0.5 s.
Criteria: C5.3, C4.2

### S043.21  One context button to switch, drag or drop   [STD] [T1]
Goal:   One context button shows Bujhao near a lamp or device and Ghaseeto near a body, and sends the matching input.
Read:   src/app2/controls2.ts, src/app2/hud2.ts, design2/screens.json
Change: src/app2/controls2.ts, src/app2/hud2.ts, test/app2/stealth.test.ts
Do:     1. Write the test "stealth: the context button offers switch, drag or drop": lamp 1.5 m gives use, body 1 m gives grabBody, carrying gives dropBody. 2. Add a pure function choosing the button: carrying wins, then body 1.5 m, then lamp or device 2 m. 3. Add rows in three languages: Bujhao / बुझाओ / Switch off; Ghaseeto / घसीटो / Drag; Chhodo / रखो / Drop.
Check:  npm run test:one -- "stealth: the context button"
Expect: 1 pass, 0 fail
If stuck: The button must sit in thumb reach using the anchors in design2/screens.json.
Criteria: C4.2, C7.4

### S043.22  Watch hidden icon, goggle view and white-out   [MAX] [T5]
Goal:   With goggles the night view is green with the eye reading hidden in a bush, and walking to the fire turns the screen white under the HUD.
Read:   src/app2/hud2.ts, src/render/hud2.ts, src/core2/conceal.ts, src/core2/light.ts
Change: src/render/hud2.ts, src/app2/hud2.ts, src/core2/scenarios/nightcamp.ts
Do:     1. Set the eye to hidden when concealedFrom is true for every foe in range; keep the noticed fill otherwise. 2. Draw a green tint while goggles work at night and a white overlay under the HUD, fading over the last 0.5 s of white-out. 3. Register the watch-scenario night-nvg in src/web/scenes.ts. Goggle wearer lies in a bush to second 4, then walks to the fire.
Check:  WATCH: npm run watch -- night-nvg 12; green view and hidden eye icon until second 4, screen turns mostly white near the fire, HUD buttons stay readable on top
Expect: green, hidden, white seen
If stuck: Overlay goes under the HUD, never over it.
Criteria: C4.3, C3.2

### S043.23  Bot plays the quiet way   [MAX] [T1]
Goal:   The test player clears the night camp's first sentry with a suppressed pistol and hides the body without raising any alarm.
Read:   src/core2/bot2.ts, src/core2/bodies.ts, src/core2/scenarios/nightcamp.ts
Change: src/core2/bot2.ts, src/core2/scenarios/nightcamp.ts, test/core2/bodies.test.ts
Do:     1. Write the test "bodies: the bot kills quietly and hides the body": run at most 60 s of night-camp; assert zero alert states and body inside a bush. 2. Teach bot2 a quiet goal: crouch to 10 m, fire the suppressed pistol, drag the body to the nearest bush. 3. Give the night-camp start kit a suppressed pistol with 26 rounds.
Check:  npm run test:one -- "bodies: the bot kills quietly"
Expect: 1 pass, 0 fail
If stuck: If the partner always sees it, move the sentry's post in the scenario; do not weaken the sight rule.
Criteria: C6.3, C7.4

### S043.24  Measure step cost with hiding on   [STD] [T4]
Goal:   bench2 prints a hiding case with 60 foes, 40 bodies, 20 zones and 10 lights whose step p99 is under 4 ms.
Read:   tools/bench2.ts, src/core2/conceal.ts, src/core2/bodies.ts, src/core2/los.ts
Change: tools/bench2.ts, src/core2/bodies.ts, src/core2/conceal.ts
Do:     1. Add a bench2 case hiding: 60 foes, 40 bodies, 20 zones, 10 lights. 2. Run it; if slow, test body sight only every 10th tick per foe, staggered by foe id. 3. Keep the earlier phase 2 case unchanged and passing.
Check:  npm run bench2
Expect: line "hiding: foes 60 bodies 40" with p99 under 4 ms
If stuck: Use the grid buckets of src/core2/los.ts for zones and bodies before anything cleverer.

### S043.25  Phase gate: Chhupne ka saamaan   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S043/spec.md, specs/S043/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S043/tasks.md, docs/v2/SCORE.md, specs/S043/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
