# Actors

A man, how he bends, and pictures of him. Package `app.sherdil.actors.rig` is plain Kotlin and ships with the game. `src/tools` sculpts and draws on a developer's machine and never ships.

```sh
export LC_ALL=C.UTF-8
native/rules/gradlew -p native/actors test
native/rules/gradlew -p native/actors look --args="turn bends"   # pictures in native/actors/build/pictures
```

`look` draws `turn`, `body`, `bind`, `face`, `hand` and `bends`. With no names it draws them all.

## Pose him

Metres. Model +X is his right, +Y up, −Z ahead, and the origin is the ground between his soles. The world is (east, up, south). At rest he stands straight with his palms to his thighs.

```kotlin
val pose = AT_EASE.copy()
pose.pelvis = Vec3(0.0, -0.10, 0.0)                       // from rest
pose.bend(Bone.CHEST, flex = 10.0, twist = -15.0)         // forward, and to his left
pose.plantFoot(Side.RIGHT, Frame(Vec3(0.12, 0.0, -0.10))) // the point under the ankle joint
pose.reachHand(Side.RIGHT, rifleGrip)                     // Frame of the handle, in model space
val man = solve(pose, Placement(Vec3(12.0, 0.0, 8.0), heading))
man[Bone.HEAD]; man[Socket.PALM_R]                        // Frames in the world
```

| Call | Does |
|---|---|
| `pose[bone]`, `pose.both(rightBone, turn)` | raw turns relative to rest, `both` mirrors onto the left |
| `pose.bend(bone, flex, aside, twist)` | anatomical degrees, the same signs on both sides |
| `pose.curl(side, digit, degrees)` | folds a finger toward the palm |
| `pose.raiseArm(side, attitude)` | points the upper arm and lets the clavicle follow |
| `reachHand`, `reachWrist`, `plantFoot`, `reachAnkle` | two-bone reach in **model space**, returning the gap in metres |
| `pose.clamp()`, `pose.clamp(bone)` | the nearest pose a body can make |
| `copy`, `mirrored`, `blend(to, amount, mask)` | new poses. `Mask.UPPER` lays arms and head over a walk |
| `palette(solved, floats)` | skinning matrices for Filament into the actor's own array |

Reaches change the arm or leg and the clavicle, never the pelvis or back. A point in the world becomes model space through `placement.frame.inverse()`. Raw turns: about +X a hanging limb swings forward, so elbow, hip and shoulder flexion are positive, knee flexion and bowing are negative.

A palm frame belongs to the thing held: the handle passes through the origin, −Z is where the barrel points, +Y is its top. A weapon modelled that way sits in the hand with `rifle.at(man[Socket.PALM_R])`.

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
