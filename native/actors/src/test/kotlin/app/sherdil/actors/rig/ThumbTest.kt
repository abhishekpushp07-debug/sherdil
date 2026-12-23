package app.sherdil.actors.rig

import kotlin.math.acos
import kotlin.test.Test
import kotlin.test.assertTrue

/** Breaks N8 and N9: which way a thumb closes, and a thumb joint placed off its thumb. */
class ThumbTest {
    @Test
    fun `a closing thumb comes to the handle and an opening thumb leaves it`() {
        for (side in Side.entries) {
            val last = if (side == Side.RIGHT) Bone.THUMB_3_R else Bone.THUMB_3_L
            val first = last.parent!!.parent!!
            fun gap(flex: Double): Double {
                val man = solve(Pose().apply { bend(first, flex = flex); bend(last.parent!!, flex = flex) })
                return (man[last].at - man[palm(side)].at).length
            }
            assertTrue(gap(25.0) < gap(0.0) - 0.003, "$side closing: ${gap(0.0)} to ${gap(25.0)}")
            assertTrue(gap(-25.0) > gap(0.0) + 0.003, "$side opening: ${gap(0.0)} to ${gap(-25.0)}")
        }
    }

    @Test
    fun `the thumb at rest runs in one gentle line`() {
        for (last in listOf(Bone.THUMB_3_R, Bone.THUMB_3_L)) {
            val middle = last.parent!!
            val turn = Math.toDegrees(acos(((middle.rest - middle.parent!!.rest).unit() dot (last.rest - middle.rest).unit()).coerceIn(-1.0, 1.0)))
            assertTrue(turn < 35, "$middle bends by $turn degrees at rest")
        }
    }
}
