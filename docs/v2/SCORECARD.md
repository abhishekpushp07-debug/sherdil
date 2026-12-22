# The scorecard: 90 factors, 360 criteria

On 22 Dec 2026 the build met 19 of 360 (inferred from playing it and reading its code). The target of Plan 2 is 288 (80%).
A criterion counts as met only with evidence in `docs/v2/SCORE.md`: a test name, a capture file, or the owner's line.

## A. Loot aur saamaan (Bachna)

**A1 Zameen ka loot**
- `A1.1` Items lie in the world as visible models and are picked up with one tap within 2 m.
- `A1.2` At least 40 distinct item ids exist in the loot table.
- `A1.3` Ammo for a carried weapon is picked up by walking over it; no other item ever is.
- `A1.4` A dropped item stays where it fell and can be picked up again.

**A2 Peti aur almari**
- `A2.1` At least 5 container kinds open with a 0.6 to 1.5 s hold.
- `A2.2` Opening makes a noise that enemies inside the container kind's radius hear.
- `A2.3` A container shows its contents as cards: one tap per item, or take all.
- `A2.4` An opened container looks open and stays empty for the rest of the match.

**A3 Durlabhta**
- `A3.1` Every item has one of 4 tiers (aam, achha, durlabh, khaas) shown by colour and by shape.
- `A3.2` Loot tables by place tier give measurably more rare items in riskier places (10,000-roll test).
- `A3.3` Khaas items come only from airdrops, bosses and secrets.
- `A3.4` A rare pick-up plays its own sound and a 1 s highlight.

**A4 Jhola aur bhaar**
- `A4.1` Every item has a weight; carried weight cannot exceed backpack capacity.
- `A4.2` The inventory opens in under 0.2 s, does not pause Royale, and slows the soldier to a walk.
- `A4.3` Items stack with per-item limits; part of a stack can be dropped.
- `A4.4` Above 80% capacity stamina drains 25% faster and the HUD shows it.

**A5 Backpack ke level**
- `A5.1` Capacity is 75 with no pack and 150, 200, 270 for pack levels 1 to 3.
- `A5.2` Swapping to a smaller pack drops the overflow on the ground, heaviest first.
- `A5.3` The pack level is visible on the soldier model.
- `A5.4` A test proves the capacity sums for all 4 states.

**A6 Attachment ka loot**
- `A6.1` At least 10 attachments can be found.
- `A6.2` Picking one that fits the weapon in hand offers a one-tap attach.
- `A6.3` Attachments stay on a dropped weapon and show on its model.
- `A6.4` An attachment that fits nothing carried is marked so on its pick-up card.

**A7 Hawai rasad**
- `A7.1` A helicopter drops a crate on a smoke marker announced 20 s before.
- `A7.2` The crate holds only durlabh and khaas items from its own table.
- `A7.3` At least one enemy squad moves to contest the crate.
- `A7.4` A flare gun calls one extra drop where it is fired.

**A8 Dushman ka saamaan**
- `A8.1` A dead enemy drops his weapon with the rounds left in it, plus ammo of its calibre.
- `A8.2` Special enemies drop their signature item (radio, scope, shield).
- `A8.3` A body is looted through the same card as a container.
- `A8.4` Bodies stay as loot points for the whole match, up to a cap of 40.

**A9 Har baar alag**
- `A9.1` In Akela Sher, loot places and contents come from the seed: two seeds differ, one seed repeats.
- `A9.2` In Kahani, key items are fixed and side loot is re-rolled per attempt.
- `A9.3` A firearm is always reachable within 60 m of any landing point (500-seed test).
- `A9.4` The end screen lists what was found and never used.

**A10 Loot ki raftaar**
- `A10.1` Walking over ammo to having it takes 0.3 s or less.
- `A10.2` Swapping the weapon in hand for one on the ground is one tap and drops the old one there.
- `A10.3` An arrow marks ground items that are better than what is carried.
- `A10.4` Every loot action is in thumb reach in landscape and on the open Fold.

## B. Jaan aur khatra (Bachna)

**B1 Dawai**
- `B1.1` Bandage, first-aid kit and medkit heal different amounts and take 4, 6 and 8 s.
- `B1.2` Healing is cancelled by sprinting, firing or being hit, and shows a progress ring.
- `B1.3` Bandage and first-aid cannot heal above 75.
- `B1.4` A boost item (chai, painkiller) gives slow regeneration and +6% speed for 60 s.

**B2 Jacket aur helmet**
- `B2.1` Vest levels 1 to 3 absorb 30, 40 and 55% of body damage.
- `B2.2` Helmet levels 1 to 3 reduce head damage and break at 0 durability.
- `B2.3` Durability falls by the damage absorbed and is shown on the HUD.
- `B2.4` A used vest on the ground shows its remaining durability before pick-up.

**B3 Dhaal**
- `B3.1` A ballistic shield can be carried and raised with one button.
- `B3.2` Raised, it blocks bullets in a 120 degree front arc and loses durability.
- `B3.3` Raised, only the pistol or SMG can fire and speed drops 40%.
- `B3.4` Explosions and shots from behind ignore it.

**B4 Toofan ka ghera**
- `B4.1` A storm wall closes in phases; the next safe circle is on the map before the wall moves.
- `B4.2` Storm damage per second rises by phase, from 1 to 10.
- `B4.3` Vision falls inside the storm for the player and for enemies.
- `B4.4` Enemies also walk to the safe circle and take storm damage.

**B5 Gola-baari**
- `B5.1` A shelling area is marked on the map 10 s before the first shell.
- `B5.2` Each shell shows a ground warning 1.5 s before it lands. *(already met)*
- `B5.3` Being indoors or under hard cover protects from all but a direct hit.
- `B5.4` Shelling also kills enemies and breaks soft cover.

**B6 Thakaan**
- `B6.1` Sprinting, rolling and climbing spend stamina; walking and standing refill it.
- `B6.2` At 0 stamina the soldier cannot sprint or roll for 1.5 s.
- `B6.3` Heavy weapons and an overweight pack raise the cost.
- `B6.4` High-altitude and blizzard missions lower the refill rate, as data.

**B7 Mausam aur thand**
- `B7.1` Clear, fog, night and blizzard each set vision range by data. *(already met)*
- `B7.2` In cold missions, standing by a fire or indoors stops cold damage.
- `B7.3` Deep snow slows the soldier and leaves footprints enemies follow for 20 s.
- `B7.4` Weather can change once mid-mission on a schedule.

**B8 Surang aur jaal**
- `B8.1` Mines, tripwires and alarm cans exist.
- `B8.2` A trap is visible within 4 m when crouch-walking and within 1.5 m otherwise.
- `B8.3` A seen mine can be disarmed in 2 s and kept.
- `B8.4` Enemies avoid their own traps but set off the player's.

**B9 Gir kar uthna**
- `B9.1` At 0 health with an adrenaline shot the soldier is downed, not dead, and can crawl.
- `B9.2` Self-revive takes 6 s and is cancelled by a hit.
- `B9.3` Without the shot, death is final for that attempt.
- `B9.4` Only one self-revive is allowed per mission.

**B10 Insaaf wali maut**
- `B10.1` The death screen names the killer, his weapon, the distance and the direction on a small map.
- `B10.2` It states one cause in plain words chosen by rule (open ground, flanked, reloading, storm, grenade).
- `B10.3` Kahani resumes from the last checkpoint with the gear held then.
- `B10.4` No enemy appears inside the player's view or within 25 m of him.

## C. Chhupna (Bachna)

**C1 Dushman ki nazar**
- `C1.1` Each enemy has a vision cone (angle, range) blocked by walls and high cover.
- `C1.2` A per-enemy awareness meter fills with time in view; detection is never instant beyond 6 m.
- `C1.3` The fill rate depends on distance, light, stance and movement, as data.
- `C1.4` A HUD eye shows three states: hidden, being noticed, seen.

**C2 Dushman ke kaan**
- `C2.1` Every action has a noise radius: steps by speed and surface, shots by weapon, blasts.
- `C2.2` Enemies in the radius investigate where the noise was, not where the player now is.
- `C2.3` A suppressor cuts a shot's radius to 25%.
- `C2.4` The HUD shows the player's current noise as a ring.

**C3 Khade, jhuke, lete**
- `C3.1` Stand, crouch and prone differ in speed, noise, visibility and accuracy.
- `C3.2` Prone and still in grass or snow, the soldier is unseen beyond 8 m.
- `C3.3` Stance changes take 0.25 s (crouch) and 0.6 s (prone) and are animated.
- `C3.4` Low cover hides a crouched soldier; high cover hides a standing one.

**C4 Roshni aur andhera**
- `C4.1` Night halves enemy vision range; lamps and fires restore it nearby.
- `C4.2` Lamps can be shot out or switched off.
- `C4.3` Night-vision goggles see in the dark and white out near fires and flares.
- `C4.4` A flare lights 30 m for 20 s for both sides.

**C5 Ghaas, jhaadi, barf**
- `C5.1` Bushes and tall grass hide a crouched or prone soldier from beyond 6 m.
- `C5.2` A snow cloak cuts detection range 40% on snow only.
- `C5.3` Moving inside a bush shakes it, seen and heard.
- `C5.4` Enemies also hide in bushes and ambush.

**C6 Bina awaaz**
- `C6.1` Suppressors fit the pistol, SMG, DMR and sniper rifle.
- `C6.2` Subsonic ammo with a suppressor is unheard beyond 8 m.
- `C6.3` A suppressed kill that nobody sees raises no alarm.
- `C6.4` A suppressor lowers range by 10%.

**C7 Khukri ka vaar**
- `C7.1` An unaware enemy within 1.5 m behind can be killed silently with one button.
- `C7.2` A frontal swing is a normal melee hit that elite enemies can block.
- `C7.3` A takedown takes 1.2 s, has 3 animations, and leaves the soldier exposed.
- `C7.4` Bodies can be dragged and hidden.

**C8 Dhyan bhatkana**
- `C8.1` A thrown stone or firecracker lures enemies in its radius to the spot.
- `C8.2` A lured enemy leaves his post for 8 to 12 s and then returns.
- `C8.3` The same trick on the same enemy within 60 s makes him alert instead.
- `C8.4` Enemy radios and generators can be sabotaged as lures.

**C9 Alarm aur madad**
- `C9.1` An alerted enemy shouts; squadmates within 25 m become alert.
- `C9.2` After 8 s of combat a radio man calls a squad that arrives from off-screen in 40 to 60 s.
- `C9.3` Killing the radio man or using a jammer prevents the call.
- `C9.4` A mission can count alarms for its grade.

**C10 Laash aur khoj**
- `C10.1` Enemies who see a body become alert and search in pairs.
- `C10.2` A search starts at the last-known position and spreads to nearby cover and bushes.
- `C10.3` After 30 to 45 s without contact they return to routine at a higher alert level.
- `C10.4` Searching is visible: torches, calls, pointing.

## D. Bandook (Ladna)

**D1 Hathiyaar ke varg**
- `D1.1` At least 12 weapons in 8 classes are in the game.
- `D1.2` Each class is best at its own range band, proven by a time-to-kill table test.
- `D1.3` Two long weapons, one sidearm and the khukri can be carried.
- `D1.4` Every weapon has a 3D model, an icon, sounds and a reload animation.

**D2 Har bandook alag**
- `D2.1` Each weapon has its own fire sound, kick, tracer and muzzle flash.
- `D2.2` Guns of one class differ by 20% or more in at least two of rate of fire, magazine size, reload time and damage.
- `D2.3` Handling (aim settle time, movement penalty) is data per weapon.
- `D2.4` Astra tells 8 fire sounds apart in a blind audio check.

**D3 Goli ke calibre**
- `D3.1` Seven calibres exist: 9 mm, 5.56, 7.62, 12-bore, .338, 40 mm, 84 mm.
- `D3.2` A weapon accepts only its own calibre.
- `D3.3` Ammo is carried as rounds with weight.
- `D3.4` The HUD shows rounds in the magazine and in reserve for the weapon in hand.

**D4 Khaas goli**
- `D4.1` Armour-piercing, subsonic, tracer, incendiary shell and slug exist.
- `D4.2` Each changes at least two numbers (damage to armour, noise, range, burn).
- `D4.3` The player chooses which type to load, per weapon.
- `D4.4` Enemy armour and shields respond to armour-piercing rounds as the data says (test).

**D5 Reload**
- `D5.1` Reload takes the weapon's time and is cancelled by rolling or swapping.
- `D5.2` Reloading a magazine weapon with a round chambered keeps +1 where the weapon allows.
- `D5.3` The shotgun and bolt rifle load round by round and can fire mid-reload.
- `D5.4` Auto-reload on empty can be turned off; a warning shows at 25% of the magazine.

**D6 Attachment ka asar**
- `D6.1` 2x, 4x and 8x scopes extend effective range and target distance by data.
- `D6.2` Suppressor, compensator, grips and magazines each change named numbers (one test each).
- `D6.3` A slot table says what fits each weapon.
- `D6.4` Attachments change the weapon's picture, and its sound where relevant.

**D7 Nishane ka hisaab**
- `D7.1` Hit chance per shot comes from one documented formula: range, stance, movement, bloom, target state.
- `D7.2` Standing still, crouching and lying each raise it; moving lowers it; sprinting stops fire.
- `D7.3` Sustained fire grows bloom; pausing recovers it.
- `D7.4` The reticle on screen is drawn at the size of the current hit-chance band.

**D8 Doori aur bhedna**
- `D8.1` Damage and accuracy fall with distance, per weapon.
- `D8.2` Wood, tin and thin walls can be shot through at reduced damage, by calibre.
- `D8.3` Stone and sandbags stop every bullet.
- `D8.4` Head hits do more damage; their chance rises when still and scoped.

**D9 Hathiyaar badalna**
- `D9.1` Swapping takes 0.4 to 0.9 s by weapon weight.
- `D9.2` Drawing the sidearm is always faster than reloading a long gun (test).
- `D9.3` Dropping and picking weapons in a fight needs no menu.
- `D9.4` The soldier model shows both slung weapons.

**D10 Goli chalne ka tareeka**
- `D10.1` The soldier fires by himself at a visible enemy in range once ready and the hit chance passes the weapon's threshold.
- `D10.2` A "goli roko" toggle stops all firing for stealth.
- `D10.3` Tapping an enemy makes him the target until he is dead or hidden.
- `D10.4` Single, burst and auto modes exist where the weapon has them and change ammo use and bloom.

## E. Maidan (Ladna)

**E1 Aad**
- `E1.1` Low and high cover objects are data with height and material.
- `E1.2` Against cover, the Aad button ducks the soldier out of the front arc.
- `E1.3` Enemies cannot hit a ducked soldier through hard cover from the front.
- `E1.4` Shots from outside the arc hit normally.

**E2 Jhaank kar vaar**
- `E2.1` Releasing Aad peeks and fires; pressing it ducks again.
- `E2.2` While ducked the soldier can reload, heal and swap.
- `E2.3` Peeking exposes the upper body only: enemy hit chance is halved.
- `E2.4` Blind fire from cover is possible at 30% accuracy.

**E3 Lot lagana**
- `E3.1` A roll moves 3.5 m in 0.5 s in the stick direction.
- `E3.2` During a roll 70% of bullets miss and a sniper's lock breaks.
- `E3.3` It costs 35 stamina and has 0.3 s of recovery.
- `E3.4` Rolling into cover ends ducked.

**E4 Grenade aur dhuaan**
- `E4.1` Frag, smoke, stun and fire bottle exist.
- `E4.2` A throw is aimed by dragging, with an arc preview and a bounce.
- `E4.3` A frag can be cooked up to 3 s; enemies run from grenades they see.
- `E4.4` Smoke blocks vision both ways for 15 s; stun blinds for 4 s.

**E5 Haath ki ladai**
- `E5.1` The khukri does 60 damage at 1.6 m with 0.5 s recovery.
- `E5.2` A rifle-butt shove staggers when the magazine is empty.
- `E5.3` Enemies in melee range use their own melee attack.
- `E5.4` A bayonet raises rifle melee to 75.

**E6 Bhaari cheezein**
- `E6.1` Mounted machine-guns can be used by both sides and overheat.
- `E6.2` C4 can be placed on marked targets and set off from a distance.
- `E6.3` Explosive barrels and fuel cans chain-react.
- `E6.4` A claymore faces one way and is triggered by enemies only.

**E7 Tootne wali cheezein**
- `E7.1` Wooden cover, crates, lamps, windows and doors break with damage.
- `E7.2` Breaking cover exposes whoever hid behind it.
- `E7.3` A door can be opened quietly, kicked loudly or blown.
- `E7.4` Sandbags and stone never break, and look it.

**E8 Jagah ka fayda**
- `E8.1` Height gives +15% accuracy and range against lower targets.
- `E8.2` Shots from behind or beside an enemy in cover do full damage.
- `E8.3` Enemies under fire from two directions lose morale faster.
- `E8.4` The result screen counts flank kills and height kills.

**E9 Dabaav**
- `E9.1` Sustained fire near an enemy raises his suppression: accuracy down, he stays ducked.
- `E9.2` Enemy machine-guns do the same to the player: bloom up, screen-edge effect.
- `E9.3` Suppression decays in 2 s without fire.
- `E9.4` A suppressed enemy turns slower and is easier to flank (test).

**E10 Nishane ki pasand**
- `E10.1` The default target follows a documented threat rule: aiming at you, nearest, exposed.
- `E10.2` Tap sets a target; double-tap marks him for allies.
- `E10.3` An enemy about to do something deadly (grenade arm up, sniper lock) is highlighted.
- `E10.4` The soldier never fires at surrendered enemies or civilians.

## F. Dushman ka dimaag (Ladna)

**F1 Tarah-tarah ke dushman**
- `F1.1` At least 10 archetypes with different weapons, health and behaviour.
- `F1.2` Each is recognisable by silhouette and gear at play distance.
- `F1.3` Each has one clear weakness the player can use.
- `F1.4` After Act 1 every mission mixes 3 or more archetypes.

**F2 Chaal**
- `F2.1` Riflemen move from cover to cover and are never in the open over 2 s in combat.
- `F2.2` Rushers flank by a path outside the player's front arc.
- `F2.3` Wounded enemies fall back to heal or regroup.
- `F2.4` Enemies throw grenades at a player who stays ducked over 6 s.

**F3 Toli ka taalmel**
- `F3.1` Squads have roles and keep 4 to 8 m spacing.
- `F3.2` One group suppresses while another moves.
- `F3.3` A squad shares the player's last-known position only by shout or radio.
- `F3.4` Losing the officer lowers the squad's coordination, as data.

**F4 Insaaf**
- `F4.1` Every lethal attack has a warning of 0.6 s or more: sniper glint, grenade beep, mortar circle. *(already met)*
- `F4.2` An enemy's first shot waits a reaction time set by difficulty.
- `F4.3` Enemy damage and accuracy are data per difficulty.
- `F4.4` No enemy shoots through hard cover or without line of sight.

**F5 Hausla aur haar**
- `F5.1` Squad morale falls with losses, flanks and the officer's death.
- `F5.2` Broken enemies flee, or drop weapons and raise hands.
- `F5.3` A surrendered enemy can be tied for an intel reward and is never auto-targeted.
- `F5.4` Harming a surrendered enemy costs izzat and the grade.

**F6 Sardar**
- `F6.1` Five bosses with unique mechanics exist.
- `F6.2` Each has 2 or more phases with a visible change.
- `F6.3` Each can be beaten by 2 or more different approaches.
- `F6.4` Each has an intro shot and a defeat moment.

**F7 Kathinai**
- `F7.1` Four difficulty levels change enemy reaction, accuracy, damage and numbers by data.
- `F7.2` On the two lower levels the director eases pressure when health stays under 30%.
- `F7.3` The top level has permadeath in Akela Sher.
- `F7.4` Difficulty can be changed between missions and is shown on records.

**F8 Dushman ki zubaan**
- `F8.1` Enemies say short lines at each state change: heard, saw, lost, reloading, grenade, fleeing.
- `F8.2` Lines are text bubbles with a voice tone, in neutral words: no religion, nation or slur.
- `F8.3` Barks reveal information the player can use.
- `F8.4` Idle enemies chat, warm their hands, patrol and sleep.

**F9 Sahi jagah se aana**
- `F9.1` Reinforcements enter from map edges, doors or vehicles, never from thin air in view.
- `F9.2` Placed enemies have routines tied to places.
- `F9.3` A cap keeps active AI inside the time budget; far AI is simulated coarsely.
- `F9.4` Royale squads are placed by seed with none within 60 m of the landing point.

**F10 Dushman ka saamaan**
- `F10.1` Enemies use grenades, smoke and flares from their own counts.
- `F10.2` Drones scout and mark the player and can be shot down.
- `F10.3` Mortar crews fire at last-known positions. *(already met)*
- `F10.4` An alerted enemy near a weapon rack takes a better weapon.

## G. Maqsad (Jeetna)

**G1 Kadam-dar-kadam maqsad**
- `G1.1` Missions are data: a chain of 3 to 6 steps from 12 step kinds.
- `G1.2` The HUD shows the current step and the distance to it.
- `G1.3` A chain can branch on what the player did.
- `G1.4` Fail conditions are explicit and shown before and during play.

**G2 Upri maqsad**
- `G2.1` Every mission has 3 optional goals.
- `G2.2` They are shown before play and tracked during it.
- `G2.3` Each gives its own reward.
- `G2.4` At least one per mission needs a different style of play.

**G3 Yaadgaar pal**
- `G3.1` Every mission has one scripted big moment.
- `G3.2` It is triggered by play, not by a timer alone.
- `G3.3` The camera makes sure the player sees it.
- `G3.4` It changes the play space afterwards.

**G4 Mission alag-alag**
- `G4.1` No two of the 20 missions have the same step kinds in the same order.
- `G4.2` Each mission introduces at least one new thing.
- `G4.3` The test player finishes each in 8 to 15 minutes.
- `G4.4` Day, night and three weather kinds are all used. *(already met)*

**G5 Akela Sher**
- `G5.1` A seeded match on a large map: landing choice, loot, 60 enemies in squads, storm, airdrops.
- `G5.2` "Dushman bache" counts down as they die by any cause.
- `G5.3` The match ends in a final-circle fight.
- `G5.4` A daily seed gives everyone the same match.

**G6 Aakhri ghera**
- `G6.1` The last two circles are too small to hide in forever.
- `G6.2` The last squad is always an elite one.
- `G6.3` Music and storm sound rise by phase.
- `G6.4` Median match length for the test player is 9 to 15 minutes.

**G7 Jeet ka pal**
- `G7.1` A win plays a flag-raising moment against the mission's own backdrop.
- `G7.2` The last kill is replayed in slow motion.
- `G7.3` The result shows a rank out of 61, or a grade from S to D.
- `G7.4` A share picture is made on the device, with no network.

**G8 Hisaab-kitaab**
- `G8.1` The result lists kills by weapon, accuracy, head hits, silent kills, damage taken, distance and time.
- `G8.2` A small map shows the player's path and where each fight happened.
- `G8.3` Personal bests are kept per mission and mode. *(already met)*
- `G8.4` A lifetime statistics screen exists.

**G9 Padaav**
- `G9.1` Kahani saves a checkpoint at each step.
- `G9.2` Leaving and returning resumes at the checkpoint.
- `G9.3` Akela Sher has no checkpoints.
- `G9.4` A mission can be replayed from the start for a better grade. *(already met)*

**G10 Dobara khelne ki wajah**
- `G10.1` Akela Sher differs by seed in landing, loot, squads and circles.
- `G10.2` In Kahani, side loot, patrol timings and optional goals vary per attempt.
- `G10.3` Unlocks open new approaches: rope shortcuts, suppressed routes.
- `G10.4` Challenge modifiers (khukri only, no healing, night) can be applied.

## H. Tarakki (Jeetna)

**H1 Rank**
- `H1.1` Twelve ranks from Sipahi to Subedar Major are earned by XP from every mode.
- `H1.2` XP comes from objectives, stealth, accuracy and survival, not from kills alone.
- `H1.3` Each rank unlocks something stated in advance.
- `H1.4` Rank shows on the soldier's sleeve and on the record board.

**H2 Hunar**
- `H2.1` Twenty-four skills in 3 branches: bachav, vaar, chhaya.
- `H2.2` Each changes a number in the rules by data and has a test.
- `H2.3` One point per rank; skills can be re-chosen free between missions.
- `H2.4` No skill removes a core risk.

**H3 Hathiyaar me maharat**
- `H3.1` Each weapon has 5 mastery levels earned by use.
- `H3.2` Mastery gives handling perks of 10% at most and a mark on the weapon.
- `H3.3` Progress is shown after every match.
- `H3.4` Mastery never changes damage or ammo.

**H4 Medal**
- `H4.1` At least 60 medals across survival, combat, stealth, story and Akela Sher.
- `H4.2` Each has a counter the player can see. *(already met)*
- `H4.3` Earning one shows a toast and is logged with its date. *(already met)*
- `H4.4` Hidden medals exist for secrets.

**H5 Roz aur hafte ke kaam**
- `H5.1` Three daily and three weekly tasks come from a pool of 40 or more.
- `H5.2` They reset at midnight and on Monday, India time.
- `H5.3` They can be done in either main mode.
- `H5.4` Rewards are coins and XP only.

**H6 Record board**
- `H6.1` Local best lists per mission and for Akela Sher. *(already met)*
- `H6.2` The daily seed has its own board.
- `H6.3` Server boards accept only runs whose replay re-simulates to the same result.
- `H6.4` Boards work offline and sync later.

**H7 Sikke ka insaaf**
- `H7.1` Coins come from play only. *(already met)*
- `H7.2` Coins buy looks, Kahani loadout items and attachment unlocks, never an Akela Sher advantage.
- `H7.3` A player can afford one meaningful thing per 3 matches (simulation test).
- `H7.4` There is no real-money purchase in this plan. *(already met)*

**H8 Roop**
- `H8.1` Uniforms, helmet covers, weapon wraps and flags can be changed.
- `H8.2` A look never changes hit boxes or visibility rules.
- `H8.3` The 26 looks of the current build carry over. *(already met)*
- `H8.4` The home screen shows the soldier as dressed. *(already met)*

**H9 Chitthi aur raaz**
- `H9.1` At least 60 letters, tags, maps and tapes are hidden across the missions.
- `H9.2` Each opens a short story page.
- `H9.3` Some reveal caches or shortcuts on the map.
- `H9.4` A journal shows found and missing, by mission.

**H10 Mode**
- `H10.1` Kahani, Akela Sher, Morcha and Abhyas modes exist.
- `H10.2` Each has its own records. *(already met)*
- `H10.3` Abhyas has a firing range with every owned weapon and moving targets.
- `H10.4` Modes unlock in a stated order within the first hour.

## I. Kahani, ehsaas, safai (Jeetna)

**I1 Shuruaati film**
- `I1.1` A 90-second opening film of 16 or more shots, with motion in every shot.
- `I1.2` A Skip button is visible from the first frame and works in under 0.7 s.
- `I1.3` Captions in 3 languages; sound and music are timed to the shots.
- `I1.4` It follows the izzat rules: fictional names, the attack shown by shadow and aftermath only.

**I2 Beech ki filmein aur ant**
- `I2.1` Each of the 5 acts opens with a 20 to 30 s film.
- `I2.2` There are 2 endings, decided by the player's izzat and a last choice.
- `I2.3` Films can be replayed from the journal.
- `I2.4` In-mission scenes of 8 s or less mark the big moments.

**I3 Kirdaar aur radio**
- `I3.1` Five named characters with distinct voices speak on the radio.
- `I3.2` Radio lines react to what the player does: stealth, alarms, low health.
- `I3.3` One character's story pays off in Act 3 and one in Act 5.
- `I3.4` The villain is seen or heard in every act.

**I4 Khel ke andar kahani**
- `I4.1` Places tell what happened through objects: the fair ground, shoes, kites, a school.
- `I4.2` Rescued people give lines that change an objective or reveal a cache.
- `I4.3` Intel found early changes a later mission (data flag).
- `I4.4` The soldier's own short lines mark key moments and can be turned off.

**I5 Awaaz**
- `I5.1` On stereo, the direction and distance of shots and steps can be told.
- `I5.2` Each weapon, surface and enemy state has its own sound.
- `I5.3` Music has calm, tense, combat and victory layers that follow the AI state.
- `I5.4` Sound survives pause, fold and unfold, and app switch. *(already met)*

**I6 Harkat aur asar**
- `I6.1` The soldier has move, crouch, prone, roll, reload, heal, throw, melee and hit animations.
- `I6.2` Enemies react to hits by direction and have 6 or more falls.
- `I6.3` Muzzle flash, tracers, impacts by surface, dust, snow puffs, enemy blood, smoke and fire are present.
- `I6.4` Camera kick, hit markers and a low-health look exist, with a reduce-motion setting.

**I7 Zinda duniya**
- `I7.1` Birds, wind in trees, drifting snow, smoke and flags move in every outdoor scene. *(already met)*
- `I7.2` Unaware enemies follow routines the player can watch and use.
- `I7.3` Far events happen without the player: a helicopter, distant shelling, a convoy.
- `I7.4` The world reacts: birds fly up at shots, lamps swing, doors bang.

**I8 Saaf HUD**
- `I8.1` Health, armour, ammo, stance, noise and visibility are readable on a 640 x 320 px landscape screen.
- `I8.2` Nothing covers the soldier or his target.
- `I8.3` Every icon can show a text label.
- `I8.4` The HUD can be hidden and returns by itself in combat.

**I9 Control aur har screen**
- `I9.1` The game fills the screen in landscape and on the open Fold (aspect 0.75 to 2.4) with a layout for each; held upright it asks for a turn.
- `I9.2` Every action is in thumb reach in each layout; nothing important sits on the fold crease.
- `I9.3` Rotating or unfolding in play keeps the game running and re-lays the HUD in under 0.3 s.
- `I9.4` Keyboard and gamepad work. *(already met)*

**I10 Raftaar aur seekh**
- `I10.1` Thirty frames a second on the reference low phone in the heaviest scene, measured.
- `I10.2` Menu in under 5 s from launch; mission start in under 3 s. *(already met)*
- `I10.3` A boot camp teaches move, loot, cover, stealth and heal in under 4 minutes.
- `I10.4` No crash in a 60-minute automated run.
