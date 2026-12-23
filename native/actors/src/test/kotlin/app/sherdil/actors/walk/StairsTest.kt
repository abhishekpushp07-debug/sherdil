package app.sherdil.actors.walk

import app.sherdil.actors.rig.Side
import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Steps
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.floor
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertTrue

/** A slope that tips over while he crosses it, and stairs. He goes east, and the first edge is at x = 24. */
class StairsTest {
    private class Walk(val take: Take, val ground: (Vec2) -> Double) {
        val measure get() = Measure(take.figures, take.dt) { x, z -> ground(Vec2(x, z)) }
    }

    private fun walk(ticks: Int, input: Input = stick(Gait.WALK), ground: (Vec2) -> Double): Walk {
        val terrain = object : Terrain {
            override fun height(at: Vec2) = ground(at)
            override fun surface(at: Vec2) = Surface.GROUND
        }
        return Walk(film(World(seed = 7, Size(100.0, 100.0), Soldier(0, Vec2(20.0, 50.0), 100.0), nextId = 1, terrain = terrain), ticks, 2) { input }, ground)
    }

    /** Treads this deep that go up, or down where [high] is negative. */
    private fun stairs(deep: Double, high: Double): (Vec2) -> Double = { 40 + max(0.0, floor((it.x - 24) / deep) + 1) * high }

    private val step = Steps.length(Stance.STAND, Gait.WALK)

    // N019.14

    @Test fun `his low boot stays seated and no knee locks as a cross-slope tips over`() {
        for (tilt in listOf(-0.3, 0.3)) {
            // The high side changes from one hand to the other within a metre.
            val measure = walk(110) { 40 + (it.y - 50) * tilt * (24.5 - it.x).coerceIn(-0.5, 0.5) * 2 }.measure
            assertTrue(measure.hover().value < 6 && measure.slide().value < 5, "$tilt: hovers ${measure.hover()}, slides ${measure.slide()}")
            assertTrue(measure.flight().value == 0.0, "$tilt: in the air for ${measure.flight()}")
            assertTrue(measure.leastBend().value >= 5, "$tilt: ${measure.leastBend()}")
        }
    }

    // N019.16

    @Test fun `the lower tread takes a boot before the other one lets go`() {
        val walk = walk(110, ground = stairs(step, -0.17))
        var last = 40.0
        for (contact in walk.take.contacts.filter { it.at.x > 24 }) {
            if (contact.at.y > last - 0.1) continue
            last = contact.at.y
            // The figure half a tick before the landing tick ends still has the other boot down.
            val before = walk.take.figures[(contact.tick.toInt() - 1) * 2 - 1]
            val other = if (contact.foot == Side.LEFT) listOf(RIGHT_HEEL, RIGHT_BALL, RIGHT_TOE) else listOf(LEFT_HEEL, LEFT_BALL, LEFT_TOE)
            val figure = walk.take.atTick(contact.tick.toInt())
            assertTrue(other.any { it in before.loaded } && other.any { it in figure.loaded }, "at tick ${contact.tick} nothing carries him onto the tread at ${contact.at.y - 40}")
        }
        assertTrue(last < 39.6, "he goes down")
        assertTrue(walk.measure.flight().value == 0.0, "in the air for ${walk.measure.flight()}")
    }
}
