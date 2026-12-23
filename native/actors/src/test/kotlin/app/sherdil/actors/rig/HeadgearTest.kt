package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.PARTS
import app.sherdil.actors.rig.tools.looking
import kotlin.test.Test
import kotlin.test.assertTrue

/** The gaiter on a head that turns, tilts and nods to its limits. */
class HeadgearTest {
    private val jacket = PARTS.getValue("jacket").shape()
    private val gaiter = PARTS.getValue("gaiter").shape()
    private val head = PARTS.getValue("head").shape(setOf(Surface.SKIN))
    private val looks = listOf(
        "ahead" to AT_EASE, "right 70" to looking(turn = 70.0), "left 70" to looking(turn = -70.0), "tilted 35" to looking(tilt = 35.0), "tilted back 35" to looking(tilt = -35.0),
        "down 40" to looking(down = 40.0), "up 45" to looking(down = -45.0),
    )

    private fun Shape.at(i: Int) = Vec3(positions[i * 3].toDouble(), positions[i * 3 + 1].toDouble(), positions[i * 3 + 2].toDouble())

    /** How far the chosen points of [inner] stand out of [outer], in metres. */
    private fun out(inner: Shape, outer: Shape, chosen: List<Int>) = chosen.maxOf { i ->
        val p = inner.at(i).array()
        if (Measure.winding(outer.positions, outer.indices, p) > 0.5) 0.0 else Measure.distance(outer.positions, outer.indices, p)
    }

    @Test
    fun `the gaiter covers collar, chin and mouth from every side`() {
        val hem = (0 until gaiter.vertices).minOf { gaiter.at(it).y }
        val collar = jacket.indices.distinct().filter { jacket.at(it).y > hem + 0.010 }
        // The mouth and all below it down to the hem. The nape is bare above 1.545 m.
        val mouth = head.indices.distinct().filter { head.at(it).let { p -> p.y in hem + 0.010..(if (p.z < 0.0) 1.562 else 1.540) } }
        assertTrue(collar.size > 30 && mouth.size > 100, "${collar.size} ${mouth.size}")
        assertTrue(collar.maxOf { jacket.at(it).y } - hem > 0.020, "overlap")
        for ((name, pose) in looks) {
            val skin = palette(pose)
            val over = Measure.skin(gaiter, skin)
            val cloth = out(Measure.skin(jacket, skin), over, collar)
            val bare = out(Measure.skin(head, skin), over, mouth)
            println("Gaiter, $name: collar stands out %.1f mm, skin %.1f mm".format(cloth * 1000, bare * 1000))
            assertTrue(cloth < 0.0015 && bare < 0.0005, "$name: collar $cloth, skin $bare")
        }
        val tight = Shape(FloatArray(gaiter.positions.size) { gaiter.positions[it] - 0.015f * gaiter.normals[it] }, gaiter.normals, gaiter.indices, gaiter.joints, gaiter.weights)
        assertTrue(out(head, tight, mouth) > 0.003, "a gaiter 15 mm too tight must show skin")
    }
}
