# N018 yardstick

Written by the reviewer from DESIGN.md, the cards, CONTRACT.md, IZZAT2.md, PHONE.md, `Weapons.kt`, `Tables.kt`, `design2/weapons.json` and `design2/gear.json`, before seeing any of the builder's work.
Every tolerance below is the reviewer's choice unless a card or DESIGN.md states it. Change one only by argument, never because a build misses it.

**Common to all pockets.** "JVM" means a named Kotlin test, or a picture from our own renderer. It is never "Filament" or "native frame".
- SEE and WATCH cards say "current native frame". Repair: "our JVM renderer's picture of the baked GLB". Filament on Android stays open for all of them.
- Pictures must be drawn from the **baked GLB read back from disk**, at least for the gate and pockets .01, .14, .22 and .29. A picture of the in-memory sculpt does not prove the asset.
- A WATCH needs a frame at least every 1/15 s and at every extreme, time-stamped, plus a number (gap, inverted faces, clearance) over **all** frames. A contact sheet alone can hide a bad frame.
- A PASS needs: the check rerun by me, the adverse case seen failing, and the picture taken after the last edit.

## 1. Pockets

**.01 Load · RUN.** Measure: parse the baked GLB with a reader that shares no code with the writer. Every `Bone` and socket name resolves once, one root, no cycle, joints and weights in range, weights sum to 1 ± 0.001, inverse binds × bind = identity within 1e-4, indices in range, no NaN.
Adverse: delete or rename one bone or socket, truncate the file; the loader must name what is missing. Open: the Filament instance itself. Repair: "The Filament instance" → "An independent GLB reader on the JVM"; keep the Filament sentence as pending.

**.02 Root · TEST.** East 12, south 8, up 3, heading 90° → root (12, 3, 8), nose along +X, his right hand toward +Z (south), within 1 mm. Inverse within 1 mm. Four headings, not one. Project two yard marks through the renderer camera within 1 px.
Adverse: heading sign flipped (east becomes west), y/up swapped, left and right mirrored. Open: Filament transform.

**.03 Head and torso · SEE.** Orthographic front and profile with the section 2 guides drawn on them. Bare body first, then helmeted. Measure widths and depths from the mesh, not the bones.
Adverse: scale shoulder width +12% and see the check fail. Repair: there is no "reference" file, so the guides are section 2 of this file.

**.04 Heights · TEST.** Print separately: sole, eye, head joint, skull top, helmet crown. Eye 1.60 ± 0.02 read from `StanceRow.STAND.eyes`, never typed again. The eye must be the **eyeball surface in the mesh**, and socket and eyeball must agree within 5 mm.
Adverse: move the eye 3 cm; crown printed as the eye. Open: none.

**.05 Pelvis · SEE.** Left and right thigh and shin equal within 1 mm. Knee centre within 15 mm sideways of the hip-to-ankle line, and in profile hip, knee and ankle within 20 mm of one plumb line. Pelvis centre within 30 mm of the spine base. The body's centre of mass falls between heel and ball.
Adverse: one shin 1 cm longer; hip pivot moved 4 cm back.

**.06 Overhead · WATCH.** Acromion rises at least 50 mm by full reach and clavicle elevation is 20–40°. Collar and jacket stay overlapped at least 10 mm in every frame. Upper sleeve section area stays at least 75% of rest. No armpit web that stretches triangles more than 2.5×.
Adverse: clavicle locked, and the check must fail. Overhead posed only on UPPER_ARM must not pass quietly.

**.07 Elbow and knee · WATCH.** Elbow 0–145°, knee 0–140°, in at least 5° steps. Section area at the joint at least 75% of rest, no triangle whose skinned normal turns against its geometric normal **outside a closed crease**, no hole (each piece is closed, neighbours overlap at least 10 mm).
Adverse: remove the half-bend helper and see the volume check fail. Also bend with the forearm fully pronated.

**.08 IK clamp · TEST.** Target 10 cm, 1 m and 100 m too far, exactly at reach, at the shoulder itself, and pole parallel to the arm. Bone lengths equal bind within 0.1 mm, gap returned within 1 mm, no NaN, elbow bends the anatomical way. Same for the leg.
Adverse: a stretch solver; a target so close it needs more than the elbow limit must also return a gap.

**.09 Gloves · SEE.** Open and fist, both hands, palm and back. Palms to thighs at rest means both thumbs point **forward**. No finger capsule overlaps its neighbour by more than 2 mm in either pose, fingers bend toward the palm, thumb lies outside the fist, middle finger longest, little finger shortest.
Adverse: mirrored thumb; ring and little curl swapped. Mitten fingers (webs filled past the first third) fail.

**.10 Boot · SEE.** Heel and toe markers within 3 mm of the lowest visible tread and within 15 mm of the true ends of contact. Toe flexes 0–50° at the ball line, about 70% of foot length from the heel, not at the tip. Sole 25–35 mm with a heel step.
Adverse: marker at ankle height; toe hinge at the tip.

**.11 Gaiter · SEE.** Profile, rear, plus three-quarter views with the head turned 70°, tilted 35° and looking down. Overlap of gaiter over collar at least 20 mm everywhere. The nose tip or bridge may show; the mouth slot must not print through.
Adverse: shrink the gaiter 15 mm and see skin. A front view only is not proof.

**.12 Helmet turn · WATCH.** Turn ±75° and look up and down. Rim at least 15 mm above the upper lid line, eyes unobstructed from the front. Helmet moves rigidly with HEAD. Both strap ends within 3 mm of the shell and the strap within 8 mm of the chin. The helmet's rear rim against collar and pack: report the clearance.
Adverse: helmet bound to NECK. Turn split between neck and head, never a head swivelling on a pole.

**.13 Tailoring · SEE.** Folds gather on the **inside** of the elbow and lie across it; blousing sits over the boot top; cuffs at least 30 mm above the tread. Folds must show in the **outline**, not only in the shading, and must differ left and right.
Adverse: folds removed. Evenly spaced rings ("Michelin") fail.

**.14 Surfaces · SEE.** One raking sun at 10–15°. Weave pitch, webbing ribs and rubber told apart in greyscale with colour removed. Highlight half-width of rubber wider than metal and narrower than cloth; print the roughness.
Adverse: same roughness everywhere. Open and important: our renderer makes the detail procedurally; Filament will show none unless the GLB carries normal textures or the host material computes the same. Repair: note this, or bake small tiling maps.

**.15 Patch · SEE.** Follows the sleeve within 3 mm, reads at 40 px tall, stays readable over a ±45° shoulder turn, on one sleeve and never mirrored. Fictional, no letters, no star plus crescent, no lotus, wheel, trident, sword pair or flag tricolour.
Adverse: patch bound to one bone peels off when the arm lifts. Open: whether it resembles a real sign needs a person's look.

**.16 Pack · TEST.** Level 0 yields no mesh, node or straps. Closed-mesh volumes V2 ≥ 1.30 V1 and V3 ≥ 1.30 V2 (capacity in `gear.json` is 150, 200, 270). Volume computed from the triangles and tested on a known box.
Adverse: V2 = 1.29 V1; an open mesh; volume that counts the straps' inside twice. Levels −1 and 4 are refused. Visible difference: depth or height, since the game sees him from behind.

**.17 Straps · WATCH.** Lean 45°, twist 30°, crouch to eye 1.00 ± 0.05 m. Strap within 12 mm of the jacket or vest and never more than 5 mm inside it, still over the shoulder between neck and joint. Pack top below the helmet's rear rim. Straps under the vest or over it, one way in all frames.
Adverse: pack bound to PELVIS; straps bound to CLAVICLE only.

**.18 Weapon IDs · RUN.** Iterate over `Weapon.entries` without a hand list. Exactly one local mesh each, no duplicates, empty slot → nothing. KHUKRI is not a gun but still needs its mesh and sheath. Mags and belts included.
Adverse: a new enum value without a mesh must fail. Repair: UBGL is hung under another rifle, so its mesh is an attachment as well as a ground item; state this.

**.19 Silhouettes · SEE.** All guns filled black at one scale, muzzle right, longest = 60 px, then 30 px. Someone who has not seen the labels must name each. Numbers: pairwise overlap (IoU) of aligned masks below 0.85 at 60 px.
Adverse: compare the INSAS with a copy of itself. Repair: include all of `Weapons.kt`, not just the card's five. A side-fed magazine does not show in profile; add a top view.

**.20 Sockets · TEST.** Trigger grip, support grip, feed, muzzle, stock, sight, sling points, all within 15 mm of the geometry they name. Muzzle 0–10 mm beyond the furthest barrel vertex, direction within 0.5° of the bore, and stock-to-trigger 320–370 mm.
Adverse: muzzle turned round or left inside the barrel. The khukri needs only a grip and tip.

**.21 Slung · SEE.** Level 3 pack, LMG + DMR (the two longest), pistol in hand. Rear and both sides. No intersection of gun with pack, helmet, calf or ground beyond 5 mm; holster visibly empty; muzzles at least 100 mm off the ground standing. Then crouch and take the same reading.
Adverse: pistol in hand **and** holster; a gun lost inside the pack.

**.22 Second actor · TEST.** Byte-compare the first palette before and after moving the second actor. Both reference the same vertex and index arrays (identity, not equality). Run it with a deliberately shared palette to see it fail.
Open: Filament vertex buffers. Repair: "share vertex buffers" → "share the same mesh arrays on the JVM".

**.23 Civilian · SEE.** Same camera distance, silhouettes in black at 150 px and 60 px. Hands open and visible, no gun, helmet, vest, pack, holster or military cloth colour. Different outline (shawl, longer coat, cap), not the soldier with items removed.
Adverse: civilian holding a stick-like object. Surrendered foe with raised hands must not read as this either. No religious or regional cap or mark. No child.

**.24 Valley light · SEE.** Sun low plus one flare. Highlights on helmet and timber on the same side within 20°. The gaiter's weave survives. No clipped area above 2% on snow, no crushed black over the soldier.
Adverse: flare moved to the other side and the highlights must follow. Open: valley scene and Filament light units. Repair: "our stand-in snow and timber set".

**.25 Contact shadow · WATCH.** Step of 200 mm and a slope. Darkest contact within 20 mm of the tread while loaded, no shadow in the air past the step edge, fading as the boot rises.
Adverse: a disc fixed under the pelvis. Open: Filament shadow map or blob on the phone, where bias will move it.

**.26 Reuse · TEST.** Fill the actor with rifle, pack 3, helmet, raised elbow, IK, blend weights, visibility; release; take as unarmed civilian. Compare every field with a brand new actor.
Adverse: drop one reset line at a time; each must be caught. A test that lists fields by hand misses new ones: compare whole states.

**.27 Cost · RUN.** Print unique mesh bytes, palette bytes per actor and skin updates per frame for a fixed trio, plus triangles and draw calls per level. Bytes must equal the sum of the actual arrays and not grow with a fourth identical actor except by its palette.
Open: all timing on the ₹15,000 phone. Repair: "native cost" → "counted cost on the JVM". No milliseconds may be claimed for the phone.

**.28 Shoulder camera · SEE.** Camera behind the shoulder, soldier 45–60% of picture height, against snow and against dark timber. Helmet edge, rifle line and elbow each differ from the background by at least 25 of 255 in luminance along 80% of their edge.
Adverse: same man, same background tone. Kit colour may not be bright green to pass.

**.29 Full turn · WATCH.** At least 24 headings, equipped. Trigger hand right, holster right, patch on its one sleeve, ejection on the right side. Count drawn nodes: each carried item exactly once in every frame.
Adverse: mirrored camera; a duplicate holster pistol. Text on the sheet proves the image itself is not flipped.

**.30 Gate · WATCH.** Rerun all 29 from a clean build, then a turntable: pack 0–3, head to both limits, every limb to both limits, two hardest combinations (crouch + pack 3 + two long guns; overhead + vest). Overlap and socket numbers over every frame.
Open: every Filament and Android line above, listed one by one. N018 closes as "JVM complete, device pending" and nothing stronger. "Release turntable" needs a repair to say so.

## 2. The man

**Source.** Bare values are ANSUR 1988 and 2012 male means **from memory**, times 1.70/1.756, with girths taken 2–5% leaner for a fit 66–72 kg soldier. Segment ratios: Drillis and Contini, and de Leva 1996, **from memory**. The databases could not be opened here (site blocked), so treat each value as ±2% before its tolerance. Published studies of Indian soldiers exist, but I saw no numbers from them.
Heights below **include the 30 mm sole**. Millimetres. "Dressed" is the outside of winter jacket and trousers, without the plate carrier.

| Part | Bare width | Bare depth | Bare girth | Tolerance | Dressed (added to width / depth) |
|---|---|---|---|---|---|
| Head | 150 | 193 | 558 | ±5 / ±7 / ±15 | helmet +70–100 / +70–95 |
| Face, cheekbones | 137 | – | – | ±5 | gaiter +6–12 |
| Neck, mid | 117 | 118 | 370 | ±8 / ±8 / ±20 | gaiter and collar +30–50 |
| Shoulders, acromion to acromion | 393 | – | – | ±18 | – |
| Shoulders, across deltoids | 480 | – | 1120 | ±22 | +40–70 |
| Chest at nipple | 290 | 228 | 950 | ±18 / ±16 / ±45 | +40–60 / +40–60 |
| Waist at navel | 290 | 205 | 830 | ±20 / ±20 / ±50 | +40–70 (bloused) |
| Hips | 335 | 230 | 945 | ±15 / ±18 / ±40 | +30–50 |
| Thigh, upper | 175 | 185 | 565 | ±12 / ±12 / ±30 | +20–40 |
| Knee | 112 | 125 | 370 | ±8 / ±8 / ±20 | +25–45 |
| Calf, max | 112 | 118 | 362 | ±8 / ±8 / ±20 | +30–50, or boot |
| Ankle, min | 68 | 90 | 218 | ±5 / ±7 / ±12 | boot +30–45 |
| Upper arm, relaxed | 95 | 105 | 305 | ±8 / ±9 / ±22 | +30–50 |
| Forearm, max | 88 | 85 | 275 | ±7 / ±7 / ±18 | +25–45 |
| Wrist | 58 | 40 | 167 | ±4 / ±4 / ±10 | cuff +25–40 |
| Hand | 85 (knuckles), length 186 | 28 at palm | 205 | ±5 / ±8 length | glove +6–10, length +4–8 |
| Foot | 98, length 260 | – | 240 | ±5 / ±8 | boot 105–115 wide, 285–300 long |

Finger widths bare 16–20, gloved 20–25. Middle finger about 80, palm length about 106–113. Pupils 62 ± 3 apart. Upper arm must taper into the elbow and calf into the ankle: **max calf / min ankle girth at least 1.55 bare**.
Shoulder (deltoid) to waist width ratio 1.55–1.75 bare, at least 1.30 dressed without vest.

**Plate carrier allowance, separate.** +40–60 front, +35–50 back; front pouches another +30–50. Sides +15–25 each. Plate about 250 wide × 300–320 tall, top edge 20–40 below the notch of the breastbone, bottom edge above the navel. It must not touch the thigh in a crouch. Total chest depth with jacket, carrier and pouches 370–450. More than 470 is a barrel.

| Height | Expected | Tolerance | DESIGN |
|---|---|---|---|
| Skull top | 1730 | ±5 | 1730 implied |
| Eye | 1615 | ±15 | 1600 |
| Chin | 1507 | ±10 | 1510 implied |
| Notch of breastbone | 1422 | ±20 | – |
| Acromion (bony shoulder point) | 1425 | ±20 | – |
| Shoulder joint centre | 1385–1395 | ±20 | 1420 |
| Elbow | 1105 | ±20 | 1104 |
| Navel | 1050 | ±25 | – |
| Hip joint centre | 930 | ±15 | 930 |
| Wrist | 850 | ±20 | 854 |
| Crotch | 845 | ±20 | – |
| Fingertip | 665 | ±25 | 669 |
| Knee centre | 518 | ±15 | 515 |
| Ankle centre | 100 | ±10 | 100 |
| Helmet crown | 1770–1785 | – | 1780 |

Joint centres sideways: shoulder 170–180, hip 85–92, ankle 60–90 in relaxed stance.

**Range of motion** in degrees, from neutral. From memory of the AAOS tables, cross-checked against search extracts of public tables that vary by about 10° (hip flexion 120–130, knee 135–150, neck rotation 60–80). The last column is for this kit and is my estimate.

| Joint | Normal range | In winter kit |
|---|---|---|
| Neck + head: turn / flex / extend / tilt | 80 / 45–50 / 60–70 / 45 | 75 / 40 / 45 / 35 |
| Spine, all bones: flex / extend / side / twist | 80–90 / 25–30 / 35 / 40–45 | 60 / 15 / 25 / 35 |
| Clavicle: up / down / forward / back | 35–40 / 5–10 / 25–30 / 25 | same |
| Shoulder total: flex / extend / abduct / across | 180 / 60 / 180 / 45 | 165 / 45 / 160 / 40 |
| Of that, upper arm on shoulder blade | about 2/3 (120) | 115 |
| Shoulder turn in / out (arm at 90° out) | 70 / 90 | 60 / 75 |
| Elbow | 0–150 | 0–140 |
| Forearm: palm down / palm up | 80 / 80–85 | same |
| Wrist: flex / extend / thumb side / little side | 80 / 70 / 20 / 30 | 65 / 60 / 20 / 30 |
| Finger knuckle / middle / end joint | 90 / 100–110 / 80–90 | 80 / 95 / 60 |
| Thumb: base / knuckle / tip | 45 out, 50 across / 50–60 / 80 | – |
| Hip: flex / extend / abduct / adduct / in / out | 120 / 20–30 / 45 / 25–30 / 40 / 45 | 110 / 15 / 35 / 20 / 35 / 40 |
| Knee | 0–140 | 0–130 |
| Ankle: toe up / toe down / in / out | 20 / 50 / 35 / 15 | 15 / 35 / 10 / 10 |
| Toe: up / down | 65–70 / 40 | 50 / 15 |

**Signs in DESIGN's axes, a likely bug.** Rotation about +X: elbow flexion **+**, hip flexion **+**, shoulder flexion **+**, toe-up **+**, but knee flexion **−** and forward bend of spine and neck **−**. About +Z: right arm out **+**, left arm out **−**. About +Y: turning to his right is **−**. Test one of each on both sides.

### DESIGN.md against this table
1. **Eye.** 1600 with a 220 head leaves 90 from eye to chin and 130 above. A real face is close to half and half (about 108 / 115). At 1600 he has a tall brow and a short jaw, which reads as a doll. Put the eye at **1612 ± 3**; still inside the card's 2 cm.
2. **Elbow and pronation.** "Elbow and knee being hinges" leaves no place for the forearm to turn, yet no rifle can be held without ±80°. Say which bone owns it: FOREARM = hinge × twist about its own axis, the wrist only flexes and tilts. The forearm twist helper then has something to read.
3. **Shoulder pivot.** 1420 is about the bony shoulder point; the joint centre is 30–35 lower. The hand ends up right, but an arm raised overhead swings from too high and gives square shoulders. Better: joint 1390, upper arm 0.285, forearm 0.250, elbow still 1105. If kept, the deltoid top must still be at or below 1450 bare.
4. **Clavicle.** Nothing in DESIGN drives it. Require coupling: about 1/3 of arm elevation past 30° comes from the clavicle, in the reach helpers and in the clamp.
5. **Shoulder half width.** 175 is right, 185 is the top of the range once a jacket and a vest are added.
6. **Mesh budget and cells.** Surface nets give about **3 × area / cell²** triangles. Estimated: gloves 0.11 m² at 6 mm = 9,200; head 0.09 m² = 7,500; jacket 0.95 m² and trousers 0.90 m² at 17.5 mm = 18,100; boots, helmet, vest and pack add 10,000 or more. That is **about 45,000, not 15,000–18,000**. Mesh fine, then simplify by error (recomputing weights from the bind position), or skip hidden skin. Quietly raising the cells to about 25 mm would fit the count and destroy the hands and folds.
7. **Thin things.** At 15–20 mm cells a 25 mm strap, a 20 mm chin strap, a 6 mm tread lug and a fold shorter than about 70 mm cannot exist. Build straps, tread, buckles and rims as swept or extruded shapes.
8. **Surface detail.** Procedural normals in our renderer do not travel in the GLB. See .14.
9. **Import turn.** The contract says to rotate the glTF actor once; DESIGN says no turn. Both hold only if that turn is identity. glTF viewers take +Z as front, so write the axis into the manifest or somebody will turn him round.
10. Head 155 wide is the high end for this man (150 ± 5) and its length is missing: 193. Everything else in DESIGN's list agrees.

## 3. Guns

Lengths in mm, muzzle to butt, magazine drop below the receiver. **S** = seen in a search extract of a public page today, **M** = from memory. Tolerance ±3% overall, ±5% parts. Generic shapes only: no maker's marks, model names, serial text or proof marks.

| Weapon | Class to model | Length | Barrel | Stock (butt to trigger) | Magazine / feed | Outline that sets it apart at 30 px |
|---|---|---|---|---|---|---|
| KHUKRI | curved knife | 400–450 M | blade 280–330, belly 55–65 deep M | handle 115–125 | – | the elbow in the blade, heavy near the tip |
| PISTOL | 13-round service pistol | 197 M | 118 M | none, 128 tall | in the grip, 13 | an L, about 1/6 of a rifle |
| SMG | 9 mm tube gun, 34 rounds | 686, folded 481 S | 196 S, inside a holed jacket | folding skeleton, 300–340 | **left side**, curved, sticks out 170–200, 34 S | thin tube with nothing hanging below but the grip; from above a T |
| SHOTGUN | 5-round pump | 980–1005 S | 470 S (18.5 in) | solid, 340–360 | tube under barrel, near full length | two parallel tubes, fat fore-end, no magazine, no pistol grip |
| INSAS | 5.56 long rifle | 960 S (945 in some) | 464 S | solid, straight, 340–360 | slightly curved, drops 100–130, 20 | long, with tall front sight, carry handle and **short** magazine |
| AK | 7.62 rifle | 870 S to 880 M | 415 S | solid, drops, 320–340 | strongly curved, drops 190–220, 30 | the big banana magazine, gas tube above the barrel |
| CARBINE | short 5.56 | 840, 757 closed M | 368 M | sliding, thin tube, 270–350 | gently curved, drops 130–150, 30 | short; high flat top, thin tube before the butt, stubby muzzle |
| LMG | belt-fed 7.62 | 1263 S | 630 S | solid, deep, 330–360; body 263 tall S | belt enters **left**; box or pouch 100 | longest and heaviest; bipod, box under the left, handle on barrel |
| DMR | self-loading 7.62 with scope | 1225 S | 620 S | open-frame stock with a hole, 340–360 | short, drops 70–90, 10 | very thin long barrel, hole in stock, scope |
| SNIPER | .338 bolt action | 1200–1250 M | 690 M | deep, adjustable cheek, 330–360 | short box, drops 40–60, 5 | thick barrel with brake, big scope, bolt knob, bipod forward |
| UBGL | 40 mm under-barrel | 320–380 M | 120–305 by type M; bore 40, tube 48–52 | none | one round | a short fat tube under the fore-end; alone it is a can with a grip |
| ROCKET | 84 mm shoulder launcher | 950 S (older 1065 S) | tube is the body, outer about 100–110 M | shoulder rest mid-tube | loaded from the rear | thick pipe with a flared rear cone, two grips |

Proportion checks: magazine curve length AK > CARBINE > INSAS > DMR > SNIPER. Barrel beyond the fore-end: DMR longest. The LMG body is at least 1.6 times as tall as the INSAS receiver.
Traps:
- **INSAS and AK** merge if both get wooden furniture and similar magazines. The INSAS has black furniture and is 80–90 longer.
- **DMR and SNIPER** merge at 30 px because both have scopes. The frame stock against the solid stock, and thin against thick barrel, must carry it.
- **The SMG's side magazine** lands in the support hand's space. The left palm goes on the jacket behind or below it, not around it.
- The table's class names say "carbine" for the 9 mm SMG and for the 5.56. File names must not mix them up.
- At 1.26 m the LMG slung upright runs from helmet to below the knee. It must hang slanted.
- DMR has the X2 sight and SNIPER the X4 in `Weapons.kt`; the bare SMG, INSAS, AK, CARBINE and LMG have iron sights, so no scope on them.

## 4. Is it a toy? One mark for each "yes"

**Outline, seen in black first**
- Is he a stack of parts: sausage arms, no taper to elbow, wrist, knee or ankle?
- Head too big? Bare head height must go into bare stature 7.5–8 times. With helmet, still under 1/6.5.
- Helmet a bowl or a mushroom: wider than half the shoulders, or floating with a gap?
- No neck, or a pole neck? Shoulders level like a coat hanger, without the slope from neck to deltoid?
- Do arms hang straight and parallel, legs like two pipes, feet dead ahead? Relaxed arms bend 5–15°, feet turn out 5–10°.
- Same silhouette left and right to the pixel?

**Body and weight**
- Do hips, chest and head sit on one vertical axis in profile? A man has an S curve: chest forward, pelvis tilted, neck leaning forward 10–20°.
- Does the kit float? Straps must press in, the pack pull the shoulders, the vest crease the jacket.
- Does he touch the ground, or hover on a shadow blob?
- Bent joints: rubber hose, pinched straw, or a candy-wrapper twist at the wrist?

**Hands and face**
- Mitten, claw, spread star or flat paddle? Resting fingers curl 15–35°, more toward the little finger.
- Thumb growing from the wrist or the finger row?
- Eyes: white rings all round, staring, too big, too wide apart, bulging? The lids cover the top of the iris. Eye opening about 30 × 10 mm.
- Face: a smooth egg with features drawn on? Need brow ridge, sockets in shadow, bridge, cheekbone, jaw angle. Ears where the helmet leaves them visible.

**Cloth and surface**
- Folds evenly spaced, all the same size, or present in the shading only? Real folds start from a pull or a pinch and die out.
- Does everything shine like plastic? Cloth has no sharp highlight. Rubber has a wide weak one.
- One flat colour per part, clean edges, no dark in the overlaps, no wear at knee, cuff or boot?
- Weave far too large? Cloth ribs beyond 3 mm read as knitting.
- Edges: no thickness at cuff, hem, collar or flap, or razor-sharp boxes for pouches?
- Facets on the helmet outline, stair-steps from the grid, or smeared normals on hard edges?

**Kit and scale**
- Is the gun a toy next to him? INSAS standing on its butt reaches about 56% of his bare height, mid-abdomen.
- Trigger smaller than the finger, grip thicker than the palm, stock not in the shoulder?
- Pouches random, all identical, or too small for a magazine?
- Cartoon palette: saturated green, pure black, pure white?

**The verdict rule.** Any one of these fails a picture by itself: mitten or claw hand, visible hole or seam, wrong handedness, hovering, head larger than 1/7 of bare stature, a joint bent against its hinge. Otherwise three marks fail it. First ask "is this a tired adult man in the cold?" and write the first word that came to mind before looking at any number. View at full size, at 300 px and at 100 px.
