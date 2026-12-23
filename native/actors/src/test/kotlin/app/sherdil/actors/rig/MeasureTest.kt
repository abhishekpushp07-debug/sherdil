package app.sherdil.actors.rig

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every measurement is tried on a shape whose answer is known, then on the same shape damaged. */
class MeasureTest {
    private val r = 0.05
    private val x = doubleArrayOf(1.0, 0.0, 0.0)

    /** A capped tube along Y with a UV seam of copied vertices. Its weights name joints 0 (below), 1 (above) and 2 (the half-bend helper). */
    private fun tube(low: Double = -0.3, high: Double = 0.3, radius: Double = r, rings: Int = 48, helper: Boolean = false, blend: Double = 0.06): Shape {
        val p = ArrayList<Float>(); val n = ArrayList<Float>(); val i = ArrayList<Int>(); val j = ArrayList<Int>(); val w = ArrayList<Float>()
        fun vertex(px: Double, py: Double, pz: Double, nx: Double, ny: Double, nz: Double) {
            p += listOf(px, py, pz).map { it.toFloat() }; n += listOf(nx, ny, nz).map { it.toFloat() }
            val t = ((py / blend + 1) / 2).coerceIn(0.0, 1.0)
            j += listOf(0, 1, 2, 0)
            w += (if (!helper) listOf(1 - t, t, 0.0, 0.0) else listOf((1 - 2 * t).coerceAtLeast(0.0), (2 * t - 1).coerceAtLeast(0.0), 1 - abs(2 * t - 1), 0.0)).map { it.toFloat() }
        }
        val around = 32
        for (k in 0..rings) for (s in 0..around) {
            val a = 2 * PI * (s % around) / around
            vertex(radius * cos(a), low + (high - low) * k / rings, radius * sin(a), cos(a), 0.0, sin(a))
        }
        for (k in 0 until rings) for (s in 0 until around) {
            val a = k * (around + 1) + s; val b = a + around + 1
            i += listOf(a, b, a + 1, a + 1, b, b + 1)
        }
        for ((y, up) in listOf(low to -1.0, high to 1.0)) {
            val c = p.size / 3
            vertex(0.0, y, 0.0, 0.0, up, 0.0)
            for (s in 0 until around) { val a = 2 * PI * s / around; vertex(radius * cos(a), y, radius * sin(a), 0.0, up, 0.0) }
            for (s in 0 until around) { val a = c + 1 + s; val b = c + 1 + (s + 1) % around; i += if (up > 0) listOf(c, b, a) else listOf(c, a, b) }
        }
        return Shape(p.toFloatArray(), n.toFloatArray(), i.toIntArray(), j.toIntArray(), w.toFloatArray())
    }

    private fun turn(degrees: Double, y: Double = 0.0): List<Float> {
        val c = cos(degrees * PI / 180).toFloat(); val s = sin(degrees * PI / 180).toFloat()
        return listOf(1f, 0f, 0f, 0f, 0f, c, s, 0f, 0f, -s, c, 0f, 0f, y.toFloat(), 0f, 1f)
    }
    private fun pose(degrees: Double) = (turn(0.0) + turn(degrees) + turn(degrees / 2)).toFloatArray()
    private fun lift(shape: Shape, y: Double, pitch: Double = 0.0) = Measure.skin(shape, (0..2).flatMap { turn(pitch, y) }.toFloatArray())
    private fun join(degrees: Double, helper: Boolean, blend: Double = 0.06): Measure.Bend {
        val bind = tube(helper = helper, blend = blend); val a = degrees * PI / 180
        val chain = listOf(doubleArrayOf(0.0, -0.3, 0.0), doubleArrayOf(0.0, 0.0, 0.0))
        return Measure.bend(bind, Measure.skin(bind, pose(degrees)), chain + doubleArrayOf(0.0, 0.3, 0.0), chain + doubleArrayOf(0.0, 0.3 * cos(a), 0.3 * sin(a)), x, x)
    }
    private fun with(shape: Shape, positions: FloatArray = shape.positions, indices: IntArray = shape.indices, weights: FloatArray = shape.weights) =
        Shape(positions, shape.normals, indices, shape.joints, weights)

    @Test fun `closure accepts a seamed tube and rejects a hole and an inside out shell`() {
        val t = tube(); val whole = Measure.closure(t.positions, t.indices)
        assertTrue(whole.watertight, "$whole")
        assertEquals(0, whole.crowded)
        assertEquals(16 * r * r * sin(PI / 16) * 0.6, whole.volume, 1e-7)
        val hole = Measure.closure(t.positions, t.indices.copyOfRange(3, t.indices.size))
        assertEquals(3, hole.open)
        val inside = t.indices.copyOf().also { for (k in it.indices step 3) { val s = it[k]; it[k] = it[k + 1]; it[k + 1] = s } }
        assertTrue(!Measure.closure(t.positions, inside).watertight)
        val one = t.indices.copyOf().also { val s = it[0]; it[0] = it[1]; it[1] = s }
        assertTrue(Measure.closure(t.positions, one).open > 0, "one flipped face must break the closure")
    }

    @Test fun `weights that do not sum or name no joint are counted`() {
        val t = tube()
        assertEquals(0, Measure.badWeights(t, 3))
        assertEquals(1, Measure.badWeights(with(t, weights = t.weights.copyOf().also { it[1] += 0.1f }), 3))
        assertTrue(Measure.badWeights(t, 1) > 0)
    }

    @Test fun `a gentle bend turns no face and a tight one turns the inner cloth`() {
        val gentle = Measure.inverted(Measure.skin(tube(blend = 0.15), pose(45.0)))
        assertEquals(0, gentle.count, "$gentle")
        val tight = Measure.inverted(Measure.skin(tube(blend = 0.02), pose(140.0)))
        println("tight fold $tight")
        assertTrue(tight.count > 0 && tight.worst < 0, "$tight")
    }

    @Test fun `plain two bone skinning loses the known depth and a half bend helper keeps it`() {
        val plain = join(90.0, helper = false); val helped = join(90.0, helper = true)
        println("depth at 90 degrees, plain $plain helped $helped")
        assertEquals(cos(PI / 4), plain.depth, 0.03)
        assertEquals(1.0, plain.width, 0.01)
        assertEquals(0.0, plain.at, 0.1)
        assertTrue(helped.depth > 0.9 && helped.depth > plain.depth + 0.15, "$helped")
        assertEquals(1.0, join(0.0, helper = false).depth, 1e-6)
        assertEquals(0, plain.missed + helped.missed)
    }

    @Test fun `a slice takes the loop at its own centre and reports a hole`() {
        val a = tube(); val b = tube(radius = 0.02)
        val moved = b.positions.copyOf().also { for (k in it.indices step 3) it[k] += 0.2f }
        val both = a.positions + moved; val faces = a.indices + b.indices.map { it + a.vertices }.toIntArray()
        val y = doubleArrayOf(0.0, 1.0, 0.0)
        assertEquals(0.1, Measure.section(both, faces, doubleArrayOf(0.0, 0.01, 0.0), y, x)!!.width, 1e-4)
        assertEquals(0.04, Measure.section(both, faces, doubleArrayOf(0.2, 0.01, 0.0), y, x)!!.width, 1e-4)
        val nested = a.positions + b.positions.copyOf().also { for (k in it.indices step 3) it[k] += 0.028f }
        assertEquals(0.1, Measure.section(nested, faces, doubleArrayOf(0.0, 0.01, 0.0), y, x)!!.width, 1e-4, "the loop around the centre wins over a nearer one")
        val holed = a.indices.copyOfRange(0, 24 * 32 * 6) + a.indices.copyOfRange(24 * 32 * 6 + 6, a.indices.size)
        assertTrue(!Measure.section(a.positions, holed, doubleArrayOf(0.0, 0.005, 0.0), y, x)!!.closed)
        assertEquals(null, Measure.section(both, faces, doubleArrayOf(0.0, 1.0, 0.0), y, x))
    }

    @Test fun `a tucked cuff holds in a sleeve and a pulled one reports its gap`() {
        val sleeve = tube(-0.3, 0.0); val cuff = tube(-0.04, 0.2, radius = 0.04, rings = 24)
        val y = doubleArrayOf(0.0, 1.0, 0.0); val centre = doubleArrayOf(0.0, -0.02, 0.0)
        val held = Measure.seam(cuff, sleeve, cuff, sleeve, centre, y)
        assertEquals(0.0, held.gap); assertEquals(0, held.open + held.unsewn); assertEquals(1.0, held.held)
        assertEquals(0.0, Measure.seam(cuff, sleeve, lift(cuff, 0.03), sleeve, centre, y).gap)
        val pulled = Measure.seam(cuff, sleeve, lift(cuff, 0.05), sleeve, centre, y)
        println("cuff pulled 50 mm out of a 40 mm overlap $pulled")
        assertEquals(0.01, pulled.gap, 1e-3); assertEquals(16, pulled.open)
        assertEquals(16, Measure.seam(lift(cuff, 0.05), sleeve, lift(cuff, 0.05), sleeve, centre, y).unsewn)
    }

    @Test fun `stretch reads the longest edge and split finds seam copies that part`() {
        val t = tube(); val still = Measure.stretch(t, t)
        assertEquals(1.0, still.high, 1e-9)
        val tall = Measure.stretch(t, with(t, t.positions.copyOf().also { for (k in 1 until it.size step 3) it[k] *= 1.5f }))
        assertEquals(1.5, tall.high, 1e-4); assertEquals(1.0, tall.low, 1e-4)
        assertEquals(0.0, Measure.split(t, Measure.skin(t, pose(60.0))))
        val seam = 40 * 33 + 32
        val torn = with(t, weights = t.weights.copyOf().also { it[seam * 4] = 1f; it[seam * 4 + 1] = 0f })
        assertTrue(Measure.split(torn, Measure.skin(torn, pose(60.0))) > 0.1)
    }

    @Test fun `soles report float sink pitch and the height of a step`() {
        val box = floatArrayOf(-.05f, 0f, -.2f, .05f, 0f, -.2f, -.05f, 0f, .1f, .05f, 0f, .1f, 0f, .1f, 0f)
        val boot = Shape(box, box, intArrayOf(0, 1, 2, 1, 3, 2, 0, 4, 1, 1, 4, 3, 3, 4, 2, 2, 4, 0), IntArray(20), FloatArray(20) { if (it % 4 == 0) 1f else 0f })
        val flat = Measure.sole(boot, boot)
        assertEquals(0.0, flat.floating + flat.sunk); assertEquals(1.0, flat.touching)
        assertEquals(0.02, Measure.sole(boot, lift(boot, 0.02)).floating, 1e-6)
        assertEquals(0.03, Measure.sole(boot, lift(boot, -0.03)).sunk, 1e-6)
        val pitched = Measure.sole(boot, lift(boot, 0.0, 10.0))
        println("boot pitched toes up $pitched")
        assertEquals(0.2 * sin(10 * PI / 180), pitched.toe, 1e-5); assertTrue(pitched.heel < 0)
        assertEquals(0.05, Measure.sole(boot, boot) { _, z -> if (z > 0) -0.05 else 0.0 }.heel, 1e-6)
    }

    @Test fun `distance and winding match a known point`() {
        val t = tube()
        assertEquals(1.0, Measure.winding(t.positions, t.indices, doubleArrayOf(0.0, 0.1, 0.0)), 1e-6)
        assertEquals(0.0, Measure.winding(t.positions, t.indices, doubleArrayOf(0.2, 0.1, 0.0)), 1e-6)
        assertEquals(0.1 * sqrt(2.0), Measure.distance(t.positions, t.indices, doubleArrayOf(0.0, 0.4, 0.15)), 1e-5)
    }
}
