package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.PARTS
import app.sherdil.actors.rig.tools.looking
import app.sherdil.actors.rig.tools.scanning
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertTrue

/** How far the middle of his neck lies behind the middle of the body. */
private const val NECK = 0.012

/** Gaiter and helmet on a head that turns, tilts and nods to its limits. */
class HeadgearTest {
    private val jacket = PARTS.getValue("jacket").shape()
    private val gaiter = PARTS.getValue("gaiter").shape()
    private val head = PARTS.getValue("head").shape(setOf(Surface.SKIN))
    private val helmet = PARTS.getValue("helmet")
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
        // All round his neck, not only at the highest point of the collar.
        fun way(p: Vec3) = (Math.floorMod(Math.toDegrees(atan2(p.x, p.z - NECK)).toInt(), 360) / 22.5).toInt()
        val hems = (0 until gaiter.vertices).map { gaiter.at(it) }.groupBy(::way)
        val collars = jacket.indices.distinct().map { jacket.at(it) }.filter { it.y > 1.44 && hypot(it.x, it.z - NECK) < 0.11 }.groupBy(::way)
        val overlap = (0..15).map { side -> collars.getValue(side).maxOf { it.y } - hems.getValue(side).minOf { it.y } }
        println("Gaiter over the collar on 16 sides in mm: " + overlap.joinToString { "%.0f".format(it * 1000) })
        assertTrue(overlap.min() > 0.010, "the gaiter leaves the collar on one side: $overlap")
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

    @Test
    fun `the helmet turns with the head, clears the eyes and keeps its strap`() {
        val shell = helmet.shape(setOf(Surface.CAMOUFLAGE))
        val straps = helmet.shape(setOf(Surface.WEBBING))
        // The chin strap begins under the rim. The band round the cover does not count.
        val strap = straps.indices.distinct().filter { straps.at(it).let { p -> p.y < 1.60 && p.z < 0.0 } }
        val chin = strap.filter { straps.at(it).let { p -> p.y < 1.53 && abs(p.x) < 0.03 } }
        val ends = straps.indices.distinct().filter { straps.at(it).let { p -> p.y in 1.60..1.64 && abs(p.x) > 0.095 && abs(p.z) < 0.055 } }
        assertTrue(chin.size > 4 && ends.size > 8, "${chin.size} ${ends.size}")
        val eyes = PARTS.getValue("head").shape(setOf(Surface.GLASS))
        var least = 1.0
        for (frame in 0..32) {
            val pose = scanning(frame / 32.0)
            val skin = palette(pose)
            val man = solve(pose)[Bone.HEAD]
            fun local(shape: Shape, chosen: List<Int>) = Measure.skin(shape, skin).let { s -> chosen.map { man.inverse() * s.at(it) } }
            val brow = local(shell, shell.indices.distinct()).filter { abs(it.x) < 0.05 && it.z < -0.06 }.minOf { it.y }
            val lid = local(eyes, eyes.indices.distinct()).maxOf { it.y } - 0.006
            assertTrue(brow - lid > 0.015, "the rim hangs over the eyes at frame $frame: ${brow - lid}")
            val face = Measure.skin(gaiter, skin)
            val laid = Measure.skin(straps, skin)
            val loose = chin.maxOf { Measure.distance(face.positions, face.indices, laid.at(it).array()) }
            assertTrue(loose < 0.008, "the strap leaves the chin by $loose at frame $frame")
            val dome = Measure.skin(shell, skin)
            // Each end of a strap reaches the shell with at least one corner within 3 mm.
            for (sign in listOf(-1, 1)) assertTrue(ends.filter { straps.at(it).x * sign > 0 }.minOf { Measure.distance(dome.positions, dome.indices, laid.at(it).array()) } < 0.003, "a strap has come off at frame $frame")
            val back = dome.indices.distinct().map { dome.at(it) }.filter { (man.inverse() * it).z > 0.08 }
            val collar = Measure.skin(jacket, skin)
            least = minOf(least, back.minOf { p -> Measure.distance(collar.positions, collar.indices, p.array()).let { if (Measure.winding(collar.positions, collar.indices, p.array()) > 0.5) -it else it } })
        }
        println("Helmet: rim behind clears the jacket by %.0f mm at least".format(least * 1000))
        assertTrue(least > 0.0, "the helmet cuts into his back: $least")
    }
}
