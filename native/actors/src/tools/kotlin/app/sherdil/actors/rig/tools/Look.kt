package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import java.io.File
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sin

private val MIDDLE = Vec3(0.0, 0.90, 0.0)
private val FACE = Vec3(0.0, 1.60, -0.02)

private fun turning(name: String, meshes: List<Mesh>, target: Vec3, height: Double, angles: List<Int>, width: Int, tall: Int, pose: Pose = AT_EASE, above: Double = 5.0) =
    sheet(name, minOf(angles.size, 4), angles.map { from ->
        Cell("$from°", draw(meshes.posed(pose), Camera.around(target, from.toDouble(), height, above), width, tall))
    })

private val LOOKS: Map<String, () -> File> = mapOf(
    "turn" to { turning("turn", SOLDIER, MIDDLE, 1.95, (0..315 step 45).toList(), 380, 700) },
    "proportions" to { proportions() },
    "pivots" to { pivots() },
    "bare" to { turning("bare", listOf(BODY), MIDDLE, 1.95, (0..315 step 45).toList(), 380, 700) },
    "body" to { view("body", SOLDIER.posed(AT_EASE), Camera.around(MIDDLE, 28.0, 1.95), 700, 1100) },
    "bind" to { view("bind", SOLDIER.posed(BIND), Camera.around(MIDDLE, 0.0, 1.95, 0.0, flat = true), 1100, 1100) },
    "face" to { turning("face", listOf(BODY), FACE, 0.38, listOf(0, 40, 90), 560, 640, above = 2.0) },
    "helmet" to { turning("helmet", SOLDIER, FACE + Vec3(0.0, 0.03, 0.0), 0.46, listOf(0, 40, 90, 180), 460, 560, above = 2.0) },
    "chest" to { turning("chest", SOLDIER, Vec3(0.0, 1.25, 0.0), 0.95, listOf(0, 45, 90, 180), 460, 600) },
    "legs" to { turning("legs", SOLDIER, Vec3(0.0, 0.48, 0.0), 1.05, listOf(0, 45, 90, 180), 420, 640) },
    "boots" to { turning("boots", SOLDIER, Vec3(0.0, 0.12, -0.03), 0.40, listOf(0, 45, 90, 180), 460, 460) },
    "gaiter" to {
        sheet("gaiter", 3, listOf(
            Triple("profile", 90.0, AT_EASE), Triple("rear", 180.0, AT_EASE), Triple("turned 70", 45.0, looking(turn = 70.0)),
            Triple("turned 70, rear", 200.0, looking(turn = 70.0)), Triple("tilted 35", 20.0, looking(tilt = 35.0)), Triple("looking down 40", 60.0, looking(down = 40.0)),
        ).map { (name, from, pose) -> Cell(name, draw(SOLDIER.posed(pose), Camera.around(Vec3(0.0, 1.53, -0.01), from, 0.42, 4.0), 460, 460)) })
    },
    "head-turn" to {
        // Left limit, right limit, down, up, each held for a moment.
        watch("head-turn", 4.0, 16, 8, 240, 300, camera = { Camera.around(Vec3(0.0, 1.60, 0.0), 0.0, 0.52, 3.0) }) { time -> SOLDIER.posed(scanning(time / 4)) }
    },
    "guns" to { guns() },
    "armed" to { armed() },
    "foes" to { foes() },
    "foes-close" to { foesClose() },
    "necks" to { necks() },
    "foes-aiming" to { foesAiming() },
    "foes-moving" to { foesMoving() },
    "foes-lying" to { foesLying() },
    "foes-fallen" to { foesFallen() },
    "foes-yielding" to { foesYielding() },
    "shield" to { shieldHeld() },
    "loose-rounds" to { looseRounds() },
    "foes-far" to { foesFar() },
    "gun-outlines" to { gunOutlines() },
    "toes" to { toes() },
    "gloves" to { gloves() },
    "overhead" to {
        watch("overhead", 2.0, 16, 8, 230, 380, camera = { Camera.around(Vec3(0.0, 1.58, 0.0), 0.0, 1.50) }) { time -> SOLDIER.posed(overhead(sin(PI * time / 2))) }
    },
    "overhead-back" to {
        turning("overhead-back", SOLDIER, Vec3(0.0, 1.50, 0.0), 1.10, listOf(0, 60, 120, 180), 460, 560, overhead(1.0))
    },
    "thigh" to { turning("thigh", SOLDIER, Vec3(0.0, 0.92, -0.10), 0.70, listOf(-40, 20, 60, 150), 460, 560, Pose().apply { bend(thigh(Side.RIGHT), flex = 90.0); bend(shin(Side.RIGHT), flex = 90.0); bend(upperArm(Side.RIGHT), aside = 40.0) }) },
    "crouch" to {
        // Both thighs up, from where the hem and the seat show.
        sheet("crouch", 4, listOf(75.0, 90.0).flatMap { up -> listOf(180, 140, 90, 30).map { from ->
            Cell("%.0f, $from°".format(up), draw(SOLDIER.posed(seated(up)), Camera.around(Vec3(0.0, 0.92, -0.08), from.toDouble(), 0.80, 6.0), 460, 460))
        } })
    },
    "elbow" to {
        watch("elbow", 2.0, 12, 6, 300, 340, camera = { Camera.around(Vec3(0.24, 1.14, -0.10), 75.0, 0.62) }) { time -> SOLDIER.posed(folded(time / 2)) }
    },
    "knee" to {
        watch("knee", 2.0, 12, 6, 300, 340, camera = { Camera.around(Vec3(0.09, 0.62, -0.10), 75.0, 0.95) }) { time -> SOLDIER.posed(folded(time / 2)) }
    },
    "bends" to {
        watch("bends", 2.0, 12, camera = { Camera.around(MIDDLE, 60.0, 2.3) }) { time -> SOLDIER.posed(bends(sin(PI * time / 2))) }
    },
)

/** A head turned to his right, tilted or bowed. Neck and head share the way, as a spine does. */
fun looking(turn: Double = 0.0, tilt: Double = 0.0, down: Double = 0.0) = AT_EASE.copy().apply {
    bend(Bone.NECK, flex = down * 0.45, aside = tilt * 0.45, twist = turn * 0.45)
    bend(Bone.HEAD, flex = down * 0.55, aside = tilt * 0.55, twist = turn * 0.55)
}

/** Looks as far as he can to one side, to the other, down and up. */
fun scanning(share: Double): Pose {
    val round = sin(2 * PI * (share * 2).coerceAtMost(1.0))
    val nod = if (share < 0.5) 0.0 else sin(2 * PI * (share * 2 - 1))
    return looking(turn = 75 * round, down = if (nod > 0) 40 * nod else 45 * nod)
}

/** Both hands open and closed, palm and back, with nothing else in the picture. */
private fun gloves(): File {
    val both = listOf(PARTS.getValue("glove right"), PARTS.getValue("glove left"))
    val cells = listOf("open" to flatHands(), "closed" to fists()).flatMap { (name, pose) ->
        val man = solve(pose)
        listOf("palm" to 1.0, "back" to -1.0).flatMap { (face, sign) ->
            Side.entries.map { side ->
                val hand = man[hand(side)]
                val out = hand.turn * Vec3(-side.sign * sign, 0.0, -0.15)
                val at = hand * Vec3(0.0, -0.075, 0.0)
                // Fingers point up in every picture.
                val from = Math.toDegrees(atan2(out.x, -out.z))
                Cell("$name, ${side.name.lowercase()}, $face", draw(listOf(both[side.ordinal]).posed(pose), Camera.around(at, from, 0.27, 8.0), 420, 440, Light(sun = (out.unit() + Vec3(0.5, 0.9, 0.0)).unit())))
            }
        }
    }
    return sheet("gloves", 4, cells)
}

/** Arms raised so the fingers point up, first with flat hands. */
fun flatHands() = Pose().apply {
    for (side in Side.entries) {
        raiseArm(side, turnX(20.0))
        bend(forearm(side), flex = 140.0)
        for (digit in Digit.entries) curl(side, digit, 0.0)
    }
}

/** Fingertips tucked into the palm and the thumb laid over them from outside. */
fun fists() = flatHands().apply {
    for (side in Side.entries) {
        for (digit in Digit.entries.drop(1)) curl(side, digit, 90.0, 105.0, 70.0)
        bend(knuckle(side, Digit.THUMB, 1), flex = 32.0, aside = 45.0)
        bend(knuckle(side, Digit.THUMB, 2), flex = 28.0)
        bend(knuckle(side, Digit.THUMB, 3), flex = 60.0)
    }
}

/** Right elbow and knee from straight to as far as they go, the thigh out of the way. */
fun folded(share: Double) = Pose().apply {
    bend(Bone.UPPER_ARM_R, flex = 25.0 * share, aside = 14.0)
    bend(Bone.FOREARM_R, flex = 145 * share)
    bend(Bone.THIGH_R, flex = 75 * share, aside = 4.0)
    bend(Bone.SHIN_R, flex = 140 * share)
}

/** Both thighs raised by [up] degrees, the shins hanging, the arms clear of the hips. */
fun seated(up: Double) = Pose().apply {
    for (side in Side.entries) {
        bend(thigh(side), flex = up, aside = 6.0)
        bend(shin(side), flex = up)
        bend(upperArm(side), flex = 30.0, aside = 30.0)
    }
}

/** Both hands from the thighs to a high shelf. */
fun overhead(share: Double) = Pose().apply {
    for (side in Side.entries) {
        val low = Vec3(0.26, 0.90, -0.04)
        val ahead = Vec3(0.24, 1.42, -0.46)
        val high = Vec3(0.17, 2.0, -0.10)
        val at = mix(mix(low, ahead, share), mix(ahead, high, share), share)
        reachWrist(side, if (side == Side.RIGHT) at else at.mirrored())
    }
}

/** Every large joint from straight to folded. */
private fun bends(share: Double) = Pose().apply {
    for (side in Side.entries) {
        raiseArm(side, turnX(110 * share))
        bend(forearm(side), flex = 130 * share)
    }
    bend(thigh(Side.RIGHT), flex = 100 * share)
    bend(shin(Side.RIGHT), flex = 120 * share)
}

/** Draws the named looks, or all of them. */
fun main(args: Array<String>) {
    for (name in args.ifEmpty { LOOKS.keys.toTypedArray() }) {
        val look = requireNotNull(LOOKS[name]) { "No look called $name. There are ${LOOKS.keys}" }
        val start = System.nanoTime()
        look()
        println("%s took %.1f s".format(name, (System.nanoTime() - start) / 1e9))
    }
    println("Body: ${BODY.triangles} triangles, ${BODY.vertices} vertices")
}
