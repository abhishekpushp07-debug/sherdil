# N018 breaks, by the breaker

Written before the first commit, against YARDSTICK.md section 1 and the builder's uncommitted `Skeleton`, `Pose`, `Palette`, `Reach`, `Limits`, `Socket`.
Names marked (?) do not exist yet and are matched to the real code when it lands.
**Rule.** One break at a time, in the breaker's checkout only, then the pocket's own test, then the whole suite. Log: break, test that failed, or SURVIVED. A survivor is a finding. A break that does not compile or changes nothing is not counted.
**Adverse** is an input the correct code must handle or refuse. **Break** is damage to production code that a test must notice.

## What each instrument can see
Run on a two-armed sample GLB, probe on Filament 1.53.4 web, software WebGL. "Positions" are the node positions the probe prints.

| Damage in the GLB | Validator | Bone length | Positions | Palette and centroid (`--expect`) |
|---|---|---|---|---|
| Left and right swapped in the skin's joint list | 0 errors | passes | **identical, blind** | caught, palette off 0.6 |
| Bind of one forearm turned 20° about its own length | 0 errors | passes | **identical, blind** | caught, palette off 0.342 |
| Left and right swapped in the vertices' joint numbers | 0 errors | passes | **identical, blind** | caught, centroid off 0.6 |
| Left and right names swapped on the nodes | 0 errors | passes | caught, x changes sign | caught |

So comparing printed positions with `solve` proves names, tree and turns only. A node's position never passes through the bind matrices or the vertices. The skin needs `--expect`.

**How the comparison runs.** A JVM test tool writes, for one pose, `locals.json` (every node's local matrix, helpers included) and `ours.json` (`{joint: {world, palette, centroid}}`):
- `world` from `solve`, `palette` from `palette()`, `centroid` from `Measure.skin` over the in-memory mesh, weighted per joint. Never read any of them back from the GLB.
- `probe.mjs soldier.glb --pose locals.json --expect ours.json`, slack 0.0005.
- Pose: asymmetric, every bone turned differently on each side, elbows pronated. A symmetric or resting pose hides swaps.
- Use `--pose`, not `--turn`, once helpers are in the skin: `--turn` leaves the helper nodes behind.

**Blind spot that remains.** If `BIND` itself is wrong, writer and `palette()` agree and the comparison passes. See S4.

## Shared skeleton breaks (run with .01 and .02)
| # | Break | Should be caught by |
|---|---|---|
| S1 | GLB writer: swap UPPER_ARM_R and UPPER_ARM_L in the joint list | `--expect` palette |
| S2 | GLB writer: swap the two in the vertex joint numbers | `--expect` centroid |
| S3 | GLB writer: turn one inverse bind 20° about the limb; then transpose all of them | `--expect` palette |
| S4 | Change one elbow in `BIND` after sculpting, or sculpt from REST | "the palette moves nothing" **cannot** catch it, since both sides come from `BIND`. Needs: limb vertices lie round the bone's own axis in bind, within 15 mm |
| S5 | `Frame.write`: rows for columns; z = y × x | palette on a known turn, not only identity |
| S6 | `helper()`: return the parent's turn (no half bend); drop `bind` | half bend test; depth ratio in .07 |
| S7 | `twin`: return the bone itself | mirror test |
| S8 | Swap two helpers' ordinals in the writer only | `--expect` palette |

## .02 Root
Adverse: heading 90°, plus 0, 180, 270, 37 and −90 and 450; feet at (12, 3, 8), so east, up and south all differ; pelvis offset not zero.
| # | Break | Should be caught by |
|---|---|---|
| 2a | `Quat.about(UP, heading)`, sign flipped | faces east. Blind at 0 and 180 |
| 2b | feet (x, z, y): up and south swapped | position, only because up ≠ south |
| 2c | drop `placement.frame *` for the root | position |
| 2d | `root(pose) * placement`, order reversed | position with heading ≠ 0 |
| 2e | heading taken as degrees | 90° case |
| 2f | negate X of the model (mirror) | right hand to the south, not the nose |
| 2g | renderer camera mirrored in x | yard marks: two marks left and right of centre, not one on it |
| 2h | pelvis offset added in world axes | sideways offset with heading 90° |

## .04 Heights
Adverse: `StanceRow.STAND.eyes` changed to 1.65 must fail, which proves the test reads it.
| # | Break | Should be caught by |
|---|---|---|
| 4a | EYES socket up 30 mm | rules eye height |
| 4b | eyeball in the sculpt up 30 mm, socket untouched | socket against mesh, 5 mm. The present eye test reads only the socket, so I expect **SURVIVED** until the mesh is measured |
| 4c | EYES bound to NECK | pose with the head tilted, not rest |
| 4d | report prints the crown in the eye row | each row checked on its own range |
| 4e | crown measured on the bare skull | crown must come from the helmet mesh |
| 4f | sole thickness left out (all down 30 mm) | lowest vertex is 0 ± 1 mm |
| 4g | eye socket right in height, 40 mm behind the eyeball | depth, not height alone |

## .08 Limb solves
Adverse: targets 0.1, 1 and 100 m too far, exactly at reach, 1 mm either side of it, at the shoulder, NaN; pole parallel to the aim and zero; behind the back; both sides; ankle too; pelvis turned.
| # | Break | Should be caught by |
|---|---|---|
| 8a | stretch: put the hand on the target | bone lengths over **all** limb bones within 0.1 mm |
| 8b | return 0 for the gap | gap = distance − reach |
| 8c | gap measured from the shoulder | same |
| 8d | `bend` sign flipped for the leg | knee points forward |
| 8e | remove `clamp(upper)` | target behind the back |
| 8f | remove `coerceIn(range)` on the hinge | target at 3 cm, elbow ≤ 150° |
| 8g | remove `.coerceIn(-1.0, 1.0)` in `acos` | 1 m too far gives NaN |
| 8h | keep only `pole` in the fallback list | pole parallel to the aim |
| 8i | left side uses the right pole | left elbow goes outward left |
| 8j | `repeat(3)` to `repeat(0)` in `reachWrist` | overhead clavicle lift |
| 8k | `plantFoot` returns the ankle gap only | a slope past the ankle limit |
| 8l | parent turn left out of `reach` | any target with the pelvis turned 40° |

## .16 Packs
Adverse: levels −1 and 4 refused; `Measure.closure` on every pack mesh (open 0, volume > 0).
| # | Break | Should be caught by |
|---|---|---|
| 16a | level 2 scaled to 1.29 of level 1 | ratio ≥ 1.30 |
| 16b | level 3 uses the level 2 mesh | ratio |
| 16c | level 0 returns an empty mesh, a node or loose straps | nothing at all, checked by node list |
| 16d | volume returns the bounding box | an L-shaped solid, not the box: a box cannot tell them apart |
| 16e | volume takes `abs` per triangle | the box placed off the origin |
| 16f | one face removed or one wound backward | closure test |
| 16g | pouches overlap the body and are summed twice | two boxes overlapping by half |
| 16h | level read off by one from the rules' pack | end to end from the carried level |
| 16i | volume grown by width only | side view: depth or height must grow (reviewer) |

## .18 Weapon meshes
Adverse: every `Weapon.entries` value, 12 of them now, with no hand list. Slots `LONG0, LONG1, SIDE, KHUKRI`, each empty in turn, then all empty.
| # | Break | Should be caught by |
|---|---|---|
| 18a | add a 13th enum value in `Weapons.kt` | must fail to compile or fail the test |
| 18b | AK returns the INSAS mesh | no two weapons share a mesh object **or** equal vertices |
| 18c | empty slot returns a default pistol | empty gives nothing |
| 18d | `else ->` branch with a stand-in mesh | with 18a |
| 18e | UBGL returns nothing because it hangs under a rifle | the loop over entries |
| 18f | KHUKRI skipped, since `Gun(KHUKRI)` throws | the loop must use `Weapon`, not `Gun` |
| 18g | ids matched by `ordinal`, then reorder the enum | match by `id` |
| 18h | mesh in memory but left out of the GLB | names read from the file |

## .20 Sockets on weapons
Adverse: every weapon, not only the five on the card. The khukri needs grip and tip only.
| # | Break | Should be caught by |
|---|---|---|
| 20a | muzzle turned 180° | direction · bore > cos 0.5° |
| 20b | muzzle 20 mm inside the barrel | 0 to 10 mm beyond the last **barrel** vertex |
| 20c | muzzle 50 mm out in the air | same, upper bound |
| 20d | muzzle 30 mm above the bore | sideways distance to the barrel centre |
| 20e | feed socket on the opposite side for SMG and LMG | side: both feed from the left, x < 0 |
| 20f | support grip moved to the magazine of the SMG | 15 mm from the jacket |
| 20g | trigger grip and support grip exchanged | trigger is behind support |
| 20h | whole weapon mirrored | ejection and feed side |
| 20i | socket set in the mesh's space before a scale | distance to geometry |
| 20j | one weapon's socket missing | names from the file, per weapon |

## .22 Second actor
Adverse: move the second arm, then the first, then build a third; run both on two threads.
| # | Break | Should be caught by |
|---|---|---|
| 22a | `palette()` writes to one shared array | byte compare before and after |
| 22b | `Pose.copy` shares `turns` | same |
| 22c | mesh arrays copied per actor | identity `===`, not equality |
| 22d | skinning writes into the bind positions | bind arrays hashed before and after |
| 22e | Mesh hands out its array and a caller edits it | same hash |
| 22f | `solve` keeps its frames in a static | two solves held at once, then the threads |
| 22g | second actor ignores its own placement | the two must differ in place |

The test must also show that the second palette **did** change, or a dead update passes.

## .26 Reuse
Adverse: fill everything (rifle in hand, two slung, pack 3, helmet, vest, raised elbow, IK, blend weight, visibility, placement, detail level), release, take as an unarmed civilian. Compare with a new actor. Then twice over, and release twice.
| # | Break | Should be caught by |
|---|---|---|
| 26a… | delete each reset line in turn, one run each | whole-state compare; list every line and its result |
| 26z | add a new field to the actor and no reset | the compare must walk all fields or refuse unknown ones. A hand list is a finding |
| 26p | palette left from the last owner until the first update | palette bytes compared before any update |
| 26q | same actor handed out twice after a double release | two takes are not `===` |
| 26r | reset copies a template that shares `Pose` | change one, look at the next |
| 26s | state kept outside the actor (cache by id) | same id, new owner |
