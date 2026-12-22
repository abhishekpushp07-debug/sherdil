package app.sherdil.actors.rig.tools

import app.sherdil.actors.rig.AT_EASE
import app.sherdil.actors.rig.BIND
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.bend
import app.sherdil.actors.rig.forearm
import app.sherdil.actors.rig.raiseArm
import app.sherdil.actors.rig.shin
import app.sherdil.actors.rig.thigh
import app.sherdil.actors.rig.turnX
import java.io.File
import kotlin.math.sin
import kotlin.math.PI

private val MIDDLE = Vec3(0.0, 0.90, 0.0)
private val FACE = Vec3(0.0, 1.60, -0.02)

private val LOOKS: Map<String, () -> File> = mapOf(
    "turn" to {
        sheet("turn", 4, listOf(0, 45, 90, 135, 180, 225, 270, 315).map { from ->
            Cell("$from°", draw(listOf(BODY.posed(AT_EASE)), Camera.around(MIDDLE, from.toDouble(), 1.95), 380, 700))
        })
    },
    "body" to { view("body", listOf(BODY.posed(AT_EASE)), Camera.around(MIDDLE, 28.0, 1.95), 700, 1100) },
    "bind" to { view("bind", listOf(BODY.posed(BIND)), Camera.around(MIDDLE, 0.0, 1.95, 0.0, flat = true), 1100, 1100) },
    "face" to {
        sheet("face", 3, listOf(0, 40, 90).map { from ->
            Cell("$from°", draw(listOf(BODY.posed(AT_EASE)), Camera.around(FACE, from.toDouble(), 0.38, 2.0), 560, 640))
        })
    },
    "hand" to {
        val hand = app.sherdil.actors.rig.solve(AT_EASE)[Bone.HAND_R].at - Vec3(0.0, 0.07, 0.0)
        sheet("hand", 4, listOf(0, 90, 180, 270).map { from ->
            Cell("$from°", draw(listOf(BODY.posed(AT_EASE)), Camera.around(hand, from.toDouble(), 0.34), 420, 480))
        })
    },
    "bends" to {
        watch("bends", 2.0, 12, camera = { Camera.around(MIDDLE, 60.0, 2.3) }) { time -> listOf(BODY.posed(bends(sin(PI * time / 2)))) }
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
