package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.*
import java.io.File
import kotlin.math.PI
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
    "bends" to {
        watch("bends", 2.0, 12, camera = { Camera.around(MIDDLE, 60.0, 2.3) }) { time -> SOLDIER.posed(bends(sin(PI * time / 2))) }
    },
)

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
