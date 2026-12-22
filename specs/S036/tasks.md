# S036 Attachment: tasks

Do the first unticked line. Read only its block below. See AGENTS.md and docs/v2/CHECKS.md.

- [ ] S036.01 [STD] [T1] List thirteen attachments and the slot table
- [ ] S036.02 [MAX] [T1] Derive a weapon record from its attachments
- [ ] S036.03 [STD] [T1] Red dot cuts settle time
- [ ] S036.04 [STD] [T1] 2x scope stretches both ranges
- [ ] S036.05 [STD] [T1] 4x scope: range, settle and head chance
- [ ] S036.06 [MAX] [T1] 8x scope: long reach and a glint
- [ ] S036.07 [MAX] [T1] Scopes raise the soldier's target distance
- [ ] S036.08 [STD] [T1] Suppressor: quiet, no flash, shorter reach
- [ ] S036.09 [STD] [T1] Compensator lowers bloom per shot
- [ ] S036.10 [STD] [T1] Choke lengthens shotgun reach
- [ ] S036.11 [STD] [T1] Extended magazine holds half as much again
- [ ] S036.12 [STD] [T1] Quick magazine shortens reload
- [ ] S036.13 [STD] [T1] Foregrip recovers bloom faster
- [ ] S036.14 [STD] [T1] Bipod steadies prone fire
- [ ] S036.15 [STD] [T1] Bayonet makes rifle melee do 75
- [ ] S036.16 [MAX] [T1] Fit the under-barrel launcher like any part
- [ ] S036.17 [MAX] [T1] Fit, remove, drop and keep attachments
- [ ] S036.18 [STD] [T1] Put all thirteen into the loot scenario
- [ ] S036.19 [MAX] [T1] Pick-up card offers lagao or says unfit
- [ ] S036.20 [MAX] [T1] Inventory weapon panel with draggable slots
- [ ] S036.21 [MAX] [T5] Show attachments on the weapon model
- [ ] S036.22 [MAX] [T1] Play the quiet shot when suppressed
- [ ] S036.23 [MAX] [T5] Draw the weapon slot panel
- [ ] S036.24 [STD] [T1] Test player fits what helps
- [ ] S036.25 [STD] [T2] Phase gate: Attachment

### S036.01  List thirteen attachments and the slot table   [STD] [T1]
Goal:   The code holds thirteen attachments with slot and fits list, and each weapon's slots, matching the design tables.
Read:   docs/v2/GEAR.md, design2/attachments.json, src/core2/data/weapons.ts
Change: src/core2/data/attachments.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: slot table says what fits each weapon": 13 ids; pistol muzzle,mag; smg muzzle,sight,mag; shotgun muzzle,mag; insas muzzle,sight,mag,grip,under; ak muzzle,sight,mag,under; carbine muzzle,sight,mag,grip. 2. In the same test assert lmg sight,bipod; dmr muzzle,sight,mag; sniper muzzle,sight,bipod; every fits weapon owns that slot. 3. Add src/core2/data/attachments.ts: id union, slot, fits, effects as a discriminated union of number changes.
Check:  npm run test:one -- "attach: slot table says what fits each weapon"
Expect: 1 pass, 0 fail
If stuck: src/core2 may not import JSON; transcribe the table. Launchers and khukri have no slots.
Criteria: D6.3

### S036.02  Derive a weapon record from its attachments   [MAX] [T1]
Goal:   Applying fitted attachments returns a derived weapon record, refuses a wrong slot or weapon, and never mutates the weapon table.
Read:   src/core2/data/attachments.ts, src/core2/data/weapons.ts, src/core2/types.ts
Change: src/core2/attach.ts, src/core2/types.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: applying returns a new record and table stays": insas plus extmag gives mag 30, table stays 20; choke refused. 2. Add src/core2/attach.ts with derive(weapon, fitted) returning a fresh record, one switch over effect kinds with assertNever. 3. Add canFit(weapon, attachment): ok, no such slot (suppressor on lmg), or not in fits list (choke on insas). Assert both refusals.
Check:  npm run test:one -- "attach: applying returns a new record and table stays"
Expect: 1 pass, 0 fail
If stuck: One attachment per slot; a second in the same slot replaces the first.
Criteria: D6.3

### S036.03  Red dot cuts settle time   [STD] [T1]
Goal:   A red dot cuts settle time by 25%, and the soldier's own fire and aim use the fitted weapon's numbers.
Read:   docs/v2/GEAR.md, src/core2/attach.ts, src/core2/fire.ts, src/core2/aim.ts
Change: src/core2/attach.ts, src/core2/fire.ts, src/core2/aim.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: red dot settle -25%": insas 0.35 to 0.2625 s, ak 0.38 to 0.285 s; fitted insas fires first at tick 8, bare at 11. 2. Handle the settle change in derive. 3. Add heldWeapon(world) to src/core2/attach.ts: the derived record of the gun in hand. 4. Use heldWeapon in src/core2/fire.ts and src/core2/aim.ts wherever the held gun's table row is read.
Check:  npm run test:one -- "attach: red dot settle -25%"
Expect: 1 pass, 0 fail
If stuck: Percent changes multiply the base value. All later attachment effects reach play through heldWeapon.
Criteria: D6.2

### S036.04  2x scope stretches both ranges   [STD] [T1]
Goal:   A 2x scope raises r_opt by 25% and r_max by 15%.
Read:   docs/v2/GEAR.md, src/core2/data/attachments.ts, src/core2/attach.ts
Change: src/core2/attach.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: 2x scope r_opt +25% r_max +15%": insas 45/110 becomes 56.25/126.5; dmr 90/200 becomes 112.5/230. 2. Handle the range changes in derive. 3. Assert the range factor of the derived insas is 1.00 at 56 m and of the bare one below 1.00.
Check:  npm run test:one -- "attach: 2x scope r_opt +25% r_max +15%"
Expect: 1 pass, 0 fail
If stuck: Percent changes multiply the table value.
Criteria: D6.1

### S036.05  4x scope: range, settle and head chance   [STD] [T1]
Goal:   A 4x scope gives r_opt +50%, r_max +30%, settle +10% and head chance x1.5 only while still.
Read:   docs/v2/GEAR.md, src/core2/attach.ts, src/core2/fire.ts
Change: src/core2/attach.ts, test/core2/attach.test.ts, src/core2/fire.ts
Do:     1. Write the test "attach: 4x scope numbers": insas r_opt 67.5, r_max 143, settle 0.385 s, head chance 0.15 still, 0.10 moving. 2. Handle settle, range and a stillHeadFactor in derive. 3. Export headChance(world) from src/core2/fire.ts and roll with it. 4. Still factor: the larger of the class doubling (dmr, sniper) and the sight's factor, never both multiplied.
Check:  npm run test:one -- "attach: 4x scope numbers"
Expect: 1 pass, 0 fail
If stuck: The phase 7 DMR test must stay green: 0.2 moving, 0.4 still.
Criteria: D6.1

### S036.06  8x scope: long reach and a glint   [MAX] [T1]
Goal:   An 8x scope gives r_opt +80%, r_max +40%, settle +20%, head chance x2 when still, and a glint enemies can see.
Read:   docs/v2/GEAR.md, src/core2/attach.ts, src/core2/ai/senses.ts, src/core2/fire.ts
Change: src/core2/attach.ts, src/core2/fire.ts, src/core2/ai/senses.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: 8x scope numbers and glint": dmr 162/280 m, settle 0.90 s, head 0.40 still; glint seen by a facing foe. 2. Handle the changes in derive. 3. Emit a glint event from src/core2/fire.ts while the soldier settles with scope8. 4. In src/core2/ai/senses.ts a facing foe with line of sight gets phase 11's heard spot at the glint. 5. Assert no memory at night, facing away, or behind a wall.
Check:  npm run test:one -- "attach: 8x scope numbers and glint"
Expect: 1 pass, 0 fail
If stuck: Reuse the heard memory; no new one. Glint never gives full detection.
Criteria: D6.1

### S036.07  Scopes raise the soldier's target distance   [MAX] [T1]
Goal:   The distance at which the soldier picks a target follows the derived r_max of the weapon in hand and the sight limit of the sight fitted to it.
Read:   src/core2/aim.ts, src/core2/attach.ts, docs/v2/ACCURACY.md, design2/view.json
Change: src/core2/aim.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: scope lets him pick a farther target": foe at 130 m: bare insas none, scope4 picks him. 2. Make target choice in src/core2/aim.ts use the derived record of the held weapon. 3. Assert that after swapping to the pistol the same foe is not picked. 4. sightLimit(gun) takes the larger of built-in and fitted sight (red dot 80, 2x 140, 4x 220, 8x 320 m). 2x insas picks 100 m; bare does not. 5. Assert a sniper with scope8 picks a foe at 300 m and never one at 325 m.
Check:  npm run test:one -- "attach: scope lets him pick a farther target"
Expect: 1 pass, 0 fail
If stuck: Limit is the smaller of 1.15 x r_max and sightLimit; vision still needs line of sight.
Criteria: D6.1

### S036.08  Suppressor: quiet, no flash, shorter reach   [STD] [T1]
Goal:   A suppressor cuts each of its four guns' shot noise to 25%, removes flash and lowers both ranges 10%.
Read:   docs/v2/GEAR.md, src/core2/attach.ts, src/core2/fire.ts, src/core2/noise.ts
Change: src/core2/attach.ts, src/core2/fire.ts, src/core2/noise.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: suppressor noise x0.25 no flash range -10%": heard/unheard: pistol 11/12 m, smg 13/14.5, dmr 22/23, sniper 27/28. 2. Handle noise, range and flash in derive. 3. Shot events carry the derived noise radius, flash false and suppressed true; src/core2/noise.ts uses that radius. 4. Assert radii 11.25, 13.75, 22.5, 27.5, pistol ranges 10.8/27, and refusal on shotgun, insas, ak, carbine, lmg.
Check:  npm run test:one -- "attach: suppressor noise x0.25 no flash range -10%"
Expect: 1 pass, 0 fail
If stuck: Put each listening foe alone, with no other noise in the world.
Criteria: D6.2, C6.1, C6.4, C2.3

### S036.09  Compensator lowers bloom per shot   [STD] [T1]
Goal:   A compensator lowers bloom per shot by 25%.
Read:   docs/v2/GEAR.md, src/core2/data/attachments.ts, src/core2/attach.ts
Change: src/core2/attach.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: compensator bloom per shot -25%": ak bloom 0.045 to 0.03375; smg 0.035 to 0.02625. 2. Handle the bloom change in derive. 3. Assert after three ak shots without recovery the bloom is 0.10125, not 0.135.
Check:  npm run test:one -- "attach: compensator bloom per shot -25%"
Expect: 1 pass, 0 fail
If stuck: Recovery between shots must be switched off in the assertion.
Criteria: D6.2

### S036.10  Choke lengthens shotgun reach   [STD] [T1]
Goal:   A choke adds 3 m to shotgun r_opt and 4 m to r_max.
Read:   docs/v2/GEAR.md, src/core2/data/attachments.ts, src/core2/attach.ts
Change: src/core2/attach.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: choke r_opt +3 m r_max +4 m": shotgun 6/16 becomes 9/20; refused on smg. 2. Handle the flat range additions in derive. 3. Assert range factor at 9 m is 1.00 with the choke and below 1.00 without.
Check:  npm run test:one -- "attach: choke r_opt +3 m r_max +4 m"
Expect: 1 pass, 0 fail
If stuck: These are metres added, not percentages.
Criteria: D6.2

### S036.11  Extended magazine holds half as much again   [STD] [T1]
Goal:   An extended magazine raises capacity by 50% rounded up and adds 2 to carried weight.
Read:   docs/v2/GEAR.md, src/core2/attach.ts, src/core2/reload.ts, src/core2/inventory.ts
Change: src/core2/attach.ts, test/core2/attach.test.ts, src/core2/reload.ts, src/core2/inventory.ts
Do:     1. Write the test "attach: extmag capacity +50% rounded up, weight +2": pistol 20, smg 51, insas 30, ak 45, carbine 45, dmr 15, shotgun 8. 2. Handle capacity and weight in derive. 3. Make phase 8's carried-weight sum count fitted weight, so stamina rules see it; assert +2. 4. Make src/core2/reload.ts fill to the derived capacity through heldWeapon. 5. Assert an insas reload from 0 ends at 30, from 1 at 31, reserve falling by the same.
Check:  npm run test:one -- "attach: extmag capacity +50% rounded up, weight +2"
Expect: 1 pass, 0 fail
If stuck: Chambered guns get capacity + 1 only when the magazine was not empty.
Criteria: D6.2

### S036.12  Quick magazine shortens reload   [STD] [T1]
Goal:   A quick magazine lowers reload time by 30%.
Read:   docs/v2/GEAR.md, src/core2/data/attachments.ts, src/core2/reload.ts, src/core2/attach.ts
Change: src/core2/attach.ts, test/core2/attach.test.ts, src/core2/reload.ts
Do:     1. Write the test "attach: quickmag reload -30%": pistol 1.6 to 1.12 s, insas 2.4 to 1.68 s, ak 2.6 to 1.82 s. 2. Handle reload time in derive; src/core2/reload.ts takes it from heldWeapon. 3. Assert in ticks that an insas reload with quickmag ends at 1.68 s.
Check:  npm run test:one -- "attach: quickmag reload -30%"
Expect: 1 pass, 0 fail
If stuck: Fits no shotgun, lmg or sniper.
Criteria: D6.2

### S036.13  Foregrip recovers bloom faster   [STD] [T1]
Goal:   A foregrip raises bloom recovery by 30% on INSAS and carbine.
Read:   docs/v2/GEAR.md, src/core2/data/attachments.ts, src/core2/attach.ts
Change: src/core2/attach.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: foregrip bloom recover +30%": insas 1.1 to 1.43 a second, carbine 1.3 to 1.69; refused on ak. 2. Handle recover in derive. 3. Assert bloom 0.3 reaches zero sooner with the grip than without.
Check:  npm run test:one -- "attach: foregrip bloom recover +30%"
Expect: 1 pass, 0 fail
If stuck: Recovery is per second, not per tick.
Criteria: D6.2

### S036.14  Bipod steadies prone fire   [STD] [T1]
Goal:   A bipod on a prone LMG or sniper gives stance factor 1.5 instead of 1.3 and 40% less bloom.
Read:   docs/v2/GEAR.md, src/core2/attach.ts, src/core2/aim.ts, src/core2/fire.ts
Change: src/core2/attach.ts, src/core2/aim.ts, src/core2/fire.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: bipod prone stance 1.5 and bloom -40%": prone lmg: stance 1.5, bloom 0.012; crouched 1.15 and 0.02; prone sniper 1.5. 2. Add proneStance and proneBloomFactor to the derived record. 3. Use the stance in src/core2/aim.ts and the bloom factor in src/core2/fire.ts, only while prone. 4. Assert standing stays 1.00.
Check:  npm run test:one -- "attach: bipod prone stance 1.5 and bloom -40%"
Expect: 1 pass, 0 fail
If stuck: Nothing changes unless the soldier is prone.
Criteria: D6.2

### S036.15  Bayonet makes rifle melee do 75   [STD] [T1]
Goal:   With a bayonet rifle in hand, the melee press does 75 damage.
Read:   src/core2/melee.ts, src/core2/data/attachments.ts, src/core2/attach.ts
Change: src/core2/melee.ts, src/core2/attach.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: bayonet rifle melee 75": insas, ak with bayonet: 75 at 1.6 m; empty bare rifle shoves for 15. 2. In derive set meleeDamage 75 for bayonet. 3. In src/core2/melee.ts a held bayonet rifle swings for 75, loaded or empty, instead of shove or khukri swing.
Check:  npm run test:one -- "attach: bayonet rifle melee 75"
Expect: 1 pass, 0 fail
If stuck: The silent takedown stays the khukri's.
Criteria: E5.4

### S036.16  Fit the under-barrel launcher like any part   [MAX] [T1]
Goal:   Fitting att_ubgl to INSAS or AK enables phase 35's launch trigger, and removing it disables it.
Read:   src/core2/launcher.ts, src/core2/attach.ts, src/core2/types.ts
Change: src/core2/attach.ts, src/core2/launcher.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: ubgl gives insas and ak a hand-fired launcher": fit: launch fires one 40mm; detach by data: launch refused; auto-fire never. 2. Make fitting ubgl set the gun's `under` field that phase 35 reads; one field, no second trigger code. 3. Assert carbine is refused and fitting a bayonet replaces the launcher.
Check:  npm run test:one -- "attach: ubgl gives insas and ak a hand-fired launcher"
Expect: 1 pass, 0 fail
If stuck: The launcher itself exists since phase 35; do not rewrite it.
Criteria: D6.3

### S036.17  Fit, remove, drop and keep attachments   [MAX] [T1]
Goal:   Attach and detach inputs move parts between pack and gun without losing rounds, and a dropped gun keeps its parts.
Read:   src/core2/inventory.ts, src/core2/items.ts, src/core2/attach.ts, src/core2/types.ts
Change: src/core2/inventory.ts, src/core2/types.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: fitted parts stay on a dropped weapon": insas with scope4, extmag: drop, pick up, parts and rounds unchanged. 2. Add attach and detach to Input2 and handle them in src/core2/inventory.ts using canFit. 3. Detach extmag with 30 loaded: 20 stay, 10 join reserve; assert the total is unchanged. 4. Detaching into a full pack drops the part at the feet; assert it.
Check:  npm run test:one -- "attach: fitted parts stay on a dropped weapon"
Expect: 1 pass, 0 fail
If stuck: A replaced part returns to the pack, never vanishes.
Criteria: A6.3

### S036.18  Put all thirteen into the loot scenario   [STD] [T1]
Goal:   The loot scenario holds all thirteen attachments and each can be picked up.
Read:   design2/items.json, src/core2/scenarios/loot.ts, src/core2/items.ts, src/core2/data/items.ts
Change: src/core2/scenarios/loot.ts, test/core2/attach.test.ts
Do:     1. Write the test "attach: all thirteen can be found on the ground": each att_ id lies in the loot scenario; a take input collects it. 2. Place one of each in src/core2/scenarios/loot.ts. 3. Keep the scenario's earlier loot tests green.
Check:  npm run test:one -- "attach: all thirteen can be found on the ground"
Expect: 1 pass, 0 fail
If stuck: Pick-up reach is 2 m; move the soldier beside each item.
Criteria: A6.1

### S036.19  Pick-up card offers lagao or says unfit   [MAX] [T1]
Goal:   The pick-up card offers a one-tap attach or says it fits nothing, with every attachment named in three languages.
Read:   src/app2/hud2.ts, src/core2/attach.ts, src/core2/inventory.ts, src/core/data/strings.ts
Change: src/app2/pickcard.ts, src/app2/hud2.ts, src/render/hud2.ts, test/app2/pickcard.test.ts
Do:     1. Write the test "pickcard: attachment says lagao, or kisi par fit nahi": reddot with insas: lagao; choke without shotgun: kisi par fit nahi. 2. Add src/app2/pickcard.ts: pure function from item and carried weapons to card rows and one action. 3. Assert tapping lagao gives a take input, then attach. 4. Add name and effect for all 13 ids in three languages to src/core/data/strings.ts; assert none is empty. 5. Show the card in src/app2/hud2.ts beside Uthao. 6. Draw the card and its action in src/render/hud2.ts.
Check:  npm run test:one -- "pickcard: attachment says lagao, or kisi par fit nahi"
Expect: 1 pass, 0 fail
If stuck: Show the card only within 2 m; never cover the soldier.
Criteria: A6.2, A6.4

### S036.20  Inventory weapon panel with draggable slots   [MAX] [T1]
Goal:   The inventory layout gives each carried weapon its slots and turns drag or tap into attach inputs, in both layouts.
Read:   src/app2/inventory.ts, src/app2/layout.ts, src/core2/data/attachments.ts, docs/v2/SCREENS.md
Change: src/app2/inventory.ts, test/app2/inventory-slots.test.ts
Do:     1. Write the test "inventory: weapon panel slots move parts in both layouts": 1600x720 and 1000x900: drag attaches, tap detaches, no overlap. 2. Lay out one panel per carried weapon with only its own slots. 3. Return attach or detach inputs from drag end and tap; refused drops snap back.
Check:  npm run test:one -- "inventory: weapon panel slots move parts in both layouts"
Expect: 1 pass, 0 fail
If stuck: Square layout keeps 24 px clear of the centre line.
Criteria: A6.2

### S036.21  Show attachments on the weapon model   [MAX] [T5]
Goal:   Scope, suppressor, magazine and bipod are visible on the held and dropped weapon models.
Read:   src/render/field2/weapons.ts, src/render/field2/items.ts, src/core2/data/attachments.ts
Change: src/render/field2/weapons.ts, src/render/field2/items.ts
Do:     1. Build meshes for sights, suppressor, extended magazine and bipod on each weapon's mount points. 2. Use the same builder for held and ground weapons. 3. Register see-scene "attach-models" in src/web/scenes.ts: bare INSAS, fitted INSAS in hand, suppressed pistol, dropped LMG with bipod.
Check:  SEE: npm run see -- attach-models; fitted rifle has a tube on top and longer magazine than bare; pistol muzzle longer; dropped LMG shows two legs
Expect: Every criterion true in the picture.
If stuck: Silhouette must differ at game camera height; exaggerate part size slightly.
Criteria: A6.3, D6.4

### S036.22  Play the quiet shot when suppressed   [MAX] [T1]
Goal:   A suppressed shot event picks that gun's quiet cue, and the game plays it.
Read:   src/audio/guns.ts, src/core2/attach.ts, src/web/play2.ts
Change: src/audio/guns.ts, src/web/play2.ts, test/app2/gunsound.test.ts
Do:     1. Write the test "sound: a suppressed shot picks the quiet cue": pistol, smg, dmr, sniper give gun:<id>:quiet; unsuppressed give gun:<id>. 2. Add a pure cueFor(event) to src/audio/guns.ts returning a cue name or null. 3. Play shot sounds in src/web/play2.ts through cueFor. 4. The quiet sounds were made in the gun phases; make no new recipe.
Check:  npm run test:one -- "sound: a suppressed shot picks the quiet cue"
Expect: 1 pass, 0 fail
If stuck: If play2 maps events elsewhere already, move that mapping into cueFor.
Criteria: D6.4

### S036.23  Draw the weapon slot panel   [MAX] [T5]
Goal:   The inventory screen draws each weapon with its empty and filled slots.
Read:   src/app2/inventory.ts, src/render/hud2.ts, docs/v2/SCREENS.md
Change: src/render/hud2.ts, src/app2/inventory.ts
Do:     1. Draw one panel per weapon: name, a box per slot, the fitted part's icon or an empty outline. 2. Register see-scene "attach-panel" in src/web/scenes.ts: INSAS with two parts and a pistol with none. 3. Open the picture and count the boxes.
Check:  SEE: npm run see -- attach-panel --size 1600x720; INSAS shows five slot boxes, two filled; pistol two empty; no box overlaps another
Expect: 7 boxes, 2 filled.
If stuck: Boxes at least 9 mm on a 6.1 inch phone.

### S036.24  Test player fits what helps   [STD] [T1]
Goal:   The test player picks up and fits attachments that suit a carried weapon and ignores the rest.
Read:   src/core2/bot2.ts, src/core2/attach.ts, src/core2/scenarios/loot.ts
Change: src/core2/bot2.ts, test/core2/attach.test.ts
Do:     1. Write the test "bot2: fits a sight it walks over": bot2 with insas in the loot scenario picks scope4 and fits it; with only a pistol it leaves scope4. 2. In src/core2/bot2.ts use canFit to decide pick-up. 3. Fit into empty slots only.
Check:  npm run test:one -- "bot2: fits a sight it walks over"
Expect: 1 pass, 0 fail
If stuck: Keep the bot's rule under twenty lines.
Criteria: A6.2

### S036.25  Phase gate: Attachment   [STD] [T2]
Goal:   Every check the changed files call for passes, each success line of the spec is met by something that can be pointed at, the scorecard evidence is written, and the phase is marked Converged.
Read:   specs/S036/spec.md, specs/S036/tasks.md, docs/v2/SCORE.md, docs/v2/SCORECARD.md
Change: specs/S036/tasks.md, docs/v2/SCORE.md, specs/S036/evidence.md
Do:     1. For each success line in spec.md, name the test, capture or file that meets it; add any missing work as new lines at the end of tasks.md and do it. 2. For each scorecard criterion this phase's pockets carry, add or update its line in docs/v2/SCORE.md with its evidence; mark it partial when only part of its sentence is true. 3. Run npm run score and write the new total in this phase's evidence.md. 4. Write Converged and the date on the first line of tasks.md. 5. Run npm run gate last.
Check:  npm run gate
Expect: The last line reads GATE PASSED.
If stuck: A criterion is met only when every part of its sentence is true. When in doubt, mark it partial and say what is missing.
