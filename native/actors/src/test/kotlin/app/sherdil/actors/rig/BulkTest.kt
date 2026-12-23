package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.BODY
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.actors.rig.tools.foeFirm
import app.sherdil.actors.rig.tools.posed
import app.sherdil.rules.FoeKind
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/** The table of what stands out from a foe is what the meshes show. */
class BulkTest {
    private val hands = Bone.entries.filter { it.digit != null }.map { it.joint } + Side.entries.flatMap { listOf(forearm(it), hand(it)) }.map { it.joint } +
        Helper.entries.filter { it.at == Bone.FOREARM_R || it.at == Bone.FOREARM_L }.map { it.joint }

    /** Front, back, left and right of all that lies between these heights on a man at ease, without his forearms and hands. */
    private fun List<Mesh>.reach(heights: ClosedFloatingPointRange<Double>): List<Double> {
        val points = flatMap { mesh ->
            val shape = Shape(mesh.places, mesh.normals, IntArray(0), mesh.joints, mesh.weights)
            val at = Measure.skin(shape, mesh.posed(AT_EASE).palette).positions
            (0 until mesh.vertices).filter { v -> at[v * 3 + 1] in heights && (0..3).sumOf { if (mesh.joints[v * 4 + it] in hands) mesh.weights[v * 4 + it].toDouble() else 0.0 } < 0.5 }
                .map { at[it * 3].toDouble() to at[it * 3 + 2].toDouble() }
        }
        return listOf(-points.minOf { it.second }, points.maxOf { it.second }, -points.minOf { it.first }, points.maxOf { it.first })
    }

    @Test
    fun `the table says how far his gear stands out`() {
        val wrong = FoeKind.entries.mapNotNull { kind ->
            val measured = listOf(0.86..1.00, 1.12..1.45).flatMap { heights ->
                foeFirm(kind).reach(heights).zip(listOf(BODY).reach(heights)) { gear, body -> (gear - body).coerceAtLeast(0.0) }
            }
            val told = kind.bulk.run { listOf(hip, chest).flatMap { listOf(it.front, it.back, it.left, it.right) } }
            "$kind measures ${measured.joinToString { "%.0f".format(it * 1000) }}, the table says ${told.joinToString { "%.0f".format(it * 1000) }}"
                .takeIf { measured.zip(told).any { (a, b) -> abs(a - b) > 0.006 } }
        }
        assertTrue(wrong.isEmpty(), wrong.joinToString("\n", "\n"))
    }
}
