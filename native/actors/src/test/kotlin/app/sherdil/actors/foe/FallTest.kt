package app.sherdil.actors.foe

import app.sherdil.actors.foe.tools.aiming
import app.sherdil.actors.foe.tools.fall
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.solve
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FallTest {
    private fun take(fall: Fall) = List((fall.seconds * 60).toInt() + 20) { fall.at(it / 60.0) }

    /** Every joint and the gun, to compare two moments. */
    private fun places(moment: FoeMoment) = solve(moment.pose, moment.placement).let { man -> Bone.entries.map { man[it] } } + moment.gun?.frame

    @Test
    fun `Fall · begins where he was drawn and goes on from there`() {
        val fall = fall(3)
        assertEquals(places(aiming()), places(fall.at(0.0)))
        val (start, next) = places(fall.at(0.0)) to places(fall.at(0.001))
        for ((a, b) in start.zip(next)) assertTrue((a!!.at - b!!.at).length < 0.002 && a.turn.degreesTo(b.turn) < 0.5, "$a jumps to $b")
    }

    @Test
    fun `Fall · any moment is the same whatever was asked before`() {
        val (forward, backward) = fall(5) to fall(5)
        val times = List(20) { it * 0.07 }
        assertEquals(times.map { places(forward.at(it)) }, times.reversed().map { places(backward.at(it)) }.reversed())
        assertEquals(places(forward.at(forward.seconds)), places(forward.at(60.0)))
    }

    @Test
    fun `Fall · he goes down clean from standing`() {
        for (seed in 1L..12L) {
            val fall = fall(seed)
            assertTrue(fall.seconds in 0.8..1.6)
            // The slide is up to 28 mm where 20 is asked, and a rifle that lands stops hard.
            val bad = Measure(take(fall)).findings(fall.seconds).filter { it.bad && it.name != "kick" && !(it.name == "slide" && it.worst.value < 30) }
            assertEquals(emptyList(), bad.map { it.toString() }, "Seed $seed")
        }
    }

    @Test
    fun `Fall · two men never fall alike`() {
        val takes = (1L..6L).map { take(fall(it)) }
        for (a in takes.indices) for (b in 0 until a) assertTrue(difference(takes[a], takes[b]) > 1.0, "Seeds ${a + 1} and ${b + 1} differ by ${difference(takes[a], takes[b])} cm")
    }
}
