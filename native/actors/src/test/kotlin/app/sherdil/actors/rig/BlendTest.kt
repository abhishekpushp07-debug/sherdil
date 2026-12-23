package app.sherdil.actors.rig

import java.util.stream.IntStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Breaks H2, H2b, H3, H3b, H5, H7, I1, I1b, I2, I3, I5, I6, I8 and I9: what lies between the two ends of a blend, and whose memory is written. */
class BlendTest {
    private fun Quat.negated() = Quat(-x, -y, -z, -w)
    private fun assertSamePose(want: Pose, got: Pose, what: String) {
        assertNear(want.pelvis, got.pelvis, 1e-12)
        for (bone in Bone.entries) assertTrue(want[bone].degreesTo(got[bone]) < 1e-6, "$what: $bone is ${want[bone].degreesTo(got[bone])} degrees off")
    }

    private val low = Pose().apply {
        pelvis = Vec3(0.1, -0.2, 0.3)
        for (side in Side.entries) { bend(forearm(side), flex = 20.0, twist = -40.0); bend(shin(side), flex = 10.0); bend(upperArm(side), flex = 15.0) }
    }
    private val high = Pose().apply {
        pelvis = Vec3(-0.3, -0.6, 0.1)
        for (side in Side.entries) { bend(forearm(side), flex = 120.0, twist = 60.0); bend(shin(side), flex = 90.0); bend(upperArm(side), flex = 80.0) }
    }

    @Test
    fun `a quarter of a blend is a quarter of the bend and a quarter of the roll`() {
        val want = Pose().apply {
            pelvis = Vec3(0.0, -0.3, 0.25)
            for (side in Side.entries) { bend(forearm(side), flex = 45.0, twist = -15.0); bend(shin(side), flex = 30.0); bend(upperArm(side), flex = 31.25) }
        }
        assertSamePose(want, low.blend(high, 0.25), "plain")
        // Both signs of a quaternion are one attitude, and long chains of turns give either.
        for (flipped in listOf(low to high.copy(), low.copy() to high)) {
            val other = if (flipped.first === low) flipped.second else flipped.first
            for (side in Side.entries) for (bone in listOf(forearm(side), shin(side), upperArm(side))) other[bone] = other[bone].negated()
            assertSamePose(want, flipped.first.blend(flipped.second, 0.25), "negated")
        }
    }

    @Test
    fun `a mask holds an elbow and a knee as it holds any other joint`() {
        val upper = low.blend(high, 1.0, Mask.UPPER)
        val half = low.blend(high, 0.5, Mask { if (it.side == Side.LEFT) 0.5 else 0.0 })
        for (side in Side.entries) {
            assertTrue(upper[shin(side)].degreesTo(low[shin(side)]) < 1e-6, "the knee belongs to the walk")
            assertTrue(upper[forearm(side)].degreesTo(high[forearm(side)]) < 1e-6)
        }
        assertTrue(half[Bone.FOREARM_R].degreesTo(low[Bone.FOREARM_R]) < 1e-6)
        assertTrue(half[Bone.FOREARM_L].degreesTo(low.blend(high, 0.25)[Bone.FOREARM_L]) < 1e-6)
    }

    @Test
    fun `a blend may be written over either of its own poses or over an old one`() {
        for (mask in listOf(null, Mask.UPPER, Mask { 0.5 })) {
            val want = low.blend(high, 0.3, mask)
            val first = low.copy()
            assertSame(first, first.blend(high, 0.3, mask, first))
            assertSamePose(want, first, "over the first")
            val second = high.copy()
            assertSame(second, low.blend(second, 0.3, mask, second))
            assertSamePose(want, second, "over the second")
            val old = high.mirrored()
            assertSame(old, low.blend(high, 0.3, mask, old))
            assertSamePose(want, old, "over an old one")
        }
    }

    @Test
    fun `two men asked without memory of their own never share it`() {
        val one = low.blend(high, 0.0)
        val two = low.blend(high, 1.0)
        assertSamePose(low, one, "the first pose after the second was made")
        val a = solve(one)
        val b = solve(two)
        assertNear(solve(low)[Bone.HAND_R].at, a[Bone.HAND_R].at, 1e-12)
        assertTrue((a[Bone.HAND_R].at - b[Bone.HAND_R].at).length > 0.1)
        val skin = palette(one)
        val before = skin.copyOf()
        palette(two)
        assertTrue(before.contentEquals(skin), "the first palette changed with the second man")
        assertSame(a, solve(two, into = a))
    }

    @Test
    fun `eight men on eight threads each get their own palette`() {
        val men = (0 until 64).map { low.blend(high, it / 63.0) }
        val alone = men.map { palette(it, Placement(Vec3(it.pelvis.x * 10, 0.0, 0.0), it.pelvis.y)) }
        repeat(50) {
            val wrong = IntStream.range(0, men.size).parallel().filter { i ->
                !alone[i].contentEquals(palette(men[i], Placement(Vec3(men[i].pelvis.x * 10, 0.0, 0.0), men[i].pelvis.y)))
            }.count()
            assertEquals(0, wrong, "palettes mixed up between threads")
        }
    }

    @Test
    fun `a helper does not care which sign its bone's quaternion has`() {
        val flipped = high.copy().apply { for (bone in Bone.entries) this[bone] = this[bone].negated() }
        val want = palette(high)
        val got = palette(flipped)
        for (i in want.indices) assertEquals(want[i], got[i], 1e-5f, "joint ${i / JOINT_FLOATS}")
    }
}
