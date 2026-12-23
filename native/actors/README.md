# Actors

A man, how he bends, and pictures of him. The packages under `src/main` are plain Kotlin and ship with the game. `src/tools` sculpts and draws on a developer's machine and never ships.

| Package | Holds | Owner |
|---|---|---|
| `rig` | skeleton, poses, clothes, helmet, guns, the foes' kit | N018 |
| `walk` | how he stands, walks, runs and crouches | N019, M09 |
| `hold` | how he holds, loads and raises each gun | N020, M10 |
| `foe` | how a foe moves, falls and yields | N020, M02 |
| `cues` (its own build) | how a foe's body shows what he is about to do | N020, foe bodies |

```sh
export LC_ALL=C.UTF-8
native/rules/gradlew -p native/actors test
native/rules/gradlew -p native/actors look --args="turn bends"   # pictures in native/actors/build/pictures
```

Each name draws one picture. With no names `look` draws them all, and a wrong name prints the list. `proportions` lays the measurements of a real soldier over him.

## Pose him

Metres. Model +X is his right, +Y up, −Z ahead, and the origin is the ground between his soles. The world is (east, up, south). At rest he stands straight with his palms to his thighs.

```kotlin
val pose = AT_EASE.copy()
pose.pelvis = Vec3(0.0, -0.10, 0.0)                        // from rest
pose.plantFoot(Side.RIGHT, Frame(Vec3(0.12, 0.0, -0.10)))  // the point under the ankle of a flat boot
pose.plantFoot(Side.LEFT, Frame(Vec3(-0.10, 0.0, 0.25)), heelUp = 35.0) // the toes stay in the print
val man = solve(pose, Placement(Vec3(12.0, 0.0, 8.0), heading))
man[Bone.HEAD]; man[Socket.PALM_R]                         // Frames in the world
```

| Call | Does |
|---|---|
| `pose[bone]`, `pose.both(rightBone, turn)` | raw turns relative to rest, `both` mirrors onto the left |
| `pose.bend(bone, flex, aside, twist)` | anatomical degrees, the same signs on both sides |
| `pose.curl(side, digit, degrees)` | folds a finger toward the palm |
| `pose.raiseArm(side, attitude)` | points the upper arm and lets the clavicle follow |
| `reachWrist`, `reachAnkle` | puts the joint at a point in **model space** and returns the gap in metres |
| `reachHand`, `plantFoot` | puts the palm on a handle or the boot in a footprint, in model space, and returns `Miss(metres, degrees)` |
| `pose.clamp()`, `pose.clamp(bone)` | the nearest pose a body can make |
| `copy`, `mirrored`, `blend(to, amount, mask, into)` | poses. `Mask.UPPER` lays arms and head over a walk |
| `solve(pose, placement, into)` | every bone placed. `into` reuses memory |
| `palette(solved, floats)` | skinning matrices for Filament into the actor's own array |

Reaches change the arm or leg and the clavicle, never the pelvis or back. The same trunk and target always give the same arm. A point in the world becomes model space through `placement.frame.inverse()`. Raw turns: about +X a hanging limb swings forward, so elbow, hip and shoulder flexion are positive, knee flexion and bowing are negative.

A limb never stretches. The last millimetre before it is straight turns the knee by almost 3 degrees, so keep hand targets under 98% of `ARM_REACH` from the shoulder and feet under 99% of `LEG_REACH`. The solver does not soften this, because a softened foot would leave the ground.

Waist, spine and chest together turn 45 degrees each way over the pelvis, so he can face his man while his legs follow his path.

Start and blend from `AT_EASE`, never from a bare `Pose()`. That one is the skeleton at zero, with the arms straight down and the hands sunk into the thighs.

### Hold a gun

`heldGun(weapon, gun, hands)` in `hold/tools` draws the real mesh, with box and bolt where `Handling` has them. `GUNS` holds each weapon's near mesh (about 1,500 triangles at most) and far mesh (about 300). `soldier.meshIn(slot)` names the mesh for a place on him, or null when it is empty.

Do it in this order. **Any change to the trunk after a reach breaks the hold.** Turn the trunk before the left hand goes to the fore-end.

1. Blend the walk and the upper body.
2. Turn the trunk. For a long gun about 40 degrees to his right brings the left shoulder forward: `bend(bone, twist = 13.0)` for `WAIST`, `SPINE` and `CHEST`, and turn the head back. Square to the target, his left hand falls short of the fore-end.
3. Read `solve(pose)[Socket.SHOULDER_POCKET]` and put the butt there.
4. Reach: `reachHand(Side.RIGHT, gun * grip)`, then `reachHand(Side.LEFT, foreEnd(Side.LEFT, at, barrel))`.

A shouldered long gun uses about 40 of the trunk's 45 degrees to one side. When he walks away from his heading while aiming, the walk must turn the pelvis part of the way, or step sideways or backwards. The back cannot make up the difference.

A palm frame lies in the thing held. Its origin is the middle of the handle, **+Y is the axis the fingers wrap around** with the first finger at the top, and −Z points where a pistol barrel would. A weapon drawn with its grip upright at the origin sits in the right hand with `rifle.at(man[Socket.PALM_R])`. Under a barrel the wrapped axis is the barrel itself, so use `foreEnd`, which also slants the hand as a wrist needs. Where a wrist cannot bend that far, `Miss.degrees` tells how far the hand is turned and `Miss.metres` how far the palm is off.

For a pistol stretch the arm until the grip is 0.54 m or more from the shoulder, or pass `pole = Vec3(1.0, -0.4, 0.0)` for the right hand. With the arm bent to 0.42 m the hand is 26 degrees off.

Always read `Miss.degrees` as well as `Miss.metres`: a palm can sit on the handle and still be turned wrong. Leave the elbow pole out unless a hold needs one, because the arm finds its own elbow and keeps it steady. To grip a helmet, first take the palm's angle from the arm's natural pose, `reachWrist(side, rim)` then `solve(pose)[Socket.PALM_R].turn`, and ask for a handle turned like that.

A knee needs no pole either. It follows the pelvis, standing, prone or supine, and rises as the boot comes forward.

### Sockets

`PALM_R` `PALM_L` `SHOULDER_POCKET` `EYES` `HEAD` `PATCH` `HEEL_R` `TOE_R` `HEEL_L` `TOE_L` are firm. `BACK` `SLING_R` `SLING_L` `HOLSTER` are provisional until packs and guns are fitted in N018.21. They say where a thing hangs, so never aim a hand at `SLING_*`: a slung gun gets its own grab point in .21. A hand goes over its own shoulder to the top of the pack near the spine, not straight behind the shoulder.

### On the phone

Every piece is sculpted fine and then thinned to a fixed number of triangles, so the pictures show the mesh the phone will draw. Printed cloth takes its colour from `Surface.colour`, a tiling texture over UVs in metres. Vertex colours only tint and darken it.

A palette already contains the world placement. Leave the entity's transform at identity and move its culling box to the man yourself. Still to come: the bake (`soldier.glb` with a manifest) and packs 1 to 3.

### Dress a foe

`foeItems(kind, pose, placement, gun)` in the tools gives everything drawn of him but his gun. Pass `gun` while he holds it: the shield bearer then holds his shield before it. Without a gun he has no shield, and whoever draws the fall says where that lies. `FoeKind.bulk` says how far his gear stands out, so that a fall can lay him on it. Lantern, satchel, map case, field glasses and tablet slip off a man who goes down and lie beside him.

## Draw him

```kotlin
import app.sherdil.actors.rig.tools.*

view("crouch", listOf(BODY.posed(pose)), Camera.around(Vec3(0.0, 0.9, 0.0), from = 30.0, height = 2.0))

watch("walk", seconds = 1.2, frames = 18, camera = { t -> side.moved(Vec3(0.0, 0.0, -1.4 * t)) }) { t ->
    listOf(BODY.posed(walk(t), Placement(Vec3(0.0, 0.0, -1.4 * t))), step)
}
```

`from` circles him clockwise as seen from above: 0 meets his face, 90 his right side, 180 his back. `block(centre, size, colour).at(Frame(Vec3.ZERO))` makes a step or a wall. `draw` returns the image, `sheet` lays out any labelled images. To add a Gradle task for your own pictures, call `toolTask` in `build.gradle.kts`.

The pictures are ours, not Filament's. They show shape and motion, and say nothing about a phone.
