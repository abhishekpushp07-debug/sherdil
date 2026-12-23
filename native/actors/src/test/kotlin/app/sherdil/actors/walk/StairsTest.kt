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

        /** How far ahead of his hips the boot comes down, for each landing after he has got going. */
        fun reach(from: Int) = take.contacts.filter { it.tick > from }.map { it.at.x - take.atTick(it.tick.toInt())[PELVIS].x }
    }

    private fun walk(ticks: Int, input: Input = stick(Gait.WALK), frames: Int = 2, ground: (Vec2) -> Double): Walk {
        val terrain = object : Terrain {
            override fun height(at: Vec2) = ground(at)
            override fun surface(at: Vec2) = Surface.GROUND
        }
        return Walk(film(World(seed = 7, Size(100.0, 100.0), Soldier(0, Vec2(20.0, 50.0), 100.0), nextId = 1, terrain = terrain), ticks, frames) { input }, ground)
    }

    /** Treads this deep that go up, or down where [high] is negative. */
    private fun stairs(deep: Double, high: Double): (Vec2) -> Double = { 40 + max(0.0, floor((it.x - 24) / deep) + 1) * high }

    private val step = Steps.length(Stance.STAND, Gait.WALK)
    private val slow = Input(mx = 0.3)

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

    // N019.15

    private fun Walk.landings() = take.contacts.filter { it.at.x > 24 }.map { it.at.y }

    @Test fun `every step up the stairs lands on a higher tread and no boot is in the stairs`() {
        for ((deep, high) in listOf(step to 0.17, 0.28 to 0.16)) {
            val walk = walk(170, slow, ground = stairs(deep, high))
            val lands = walk.landings()
            assertTrue(lands.size > 3 && lands.zipWithNext().all { (a, b) -> b > a + high / 2 }, "$deep m treads: lands at ${lands.map { "%.2f".format(it - 40) }}")
            assertTrue(walk.measure.sunk().value < 5, "$deep m treads: a boot is in the stairs: ${walk.measure.sunk()}")
        }
    }

    @Test fun `he climbs stairs as deep as his step with a boot always down`() {
        val flight = walk(170, slow, ground = stairs(step, 0.17)).measure.flight()
        assertTrue(flight.value == 0.0, "in the air for $flight")
    }

    /** How high heel, ball and toe are above each edge at the moment they cross it, in millimetres. */
    private fun overEdges(deep: Double, high: Double) = (0 until 8).flatMap { part ->
        val first = 24 + part * deep / 8
        val ground = { at: Vec2 -> 40 + max(0.0, floor((at.x - first) / deep + 1e-9) + 1) * high }
        walk(100, frames = 8, ground = ground).take.figures.zipWithNext().flatMap { (a, b) ->
            BOOTS.mapNotNull { joint ->
                val edge = first + floor((b[joint].x - first) / deep) * deep
                if (edge < first || a[joint].x >= edge || b[joint].x < edge) null
                else (a[joint].y + (b[joint].y - a[joint].y) * (edge - a[joint].x) / (b[joint].x - a[joint].x) - max(ground(Vec2(edge - 0.01, 50.0)), ground(Vec2(edge + 0.01, 50.0)))) * 1000
            }
        }
    }

    @Test fun `on stairs as deep as his step a boot goes well over every edge`() {
        assertTrue(overEdges(step, 0.17).min() > 15, "${overEdges(step, 0.17).min()} mm going up")
        assertTrue(overEdges(step, -0.17).min() > 20, "${overEdges(step, -0.17).min()} mm going down")
    }

    // N019.16

    /** The average and the farthest place of all landings on a lower tread, wherever the stairs begin. */
    private fun reaches(deep: Double, high: Double): Pair<Double, Double> {
        val all = listOf(0.0, 0.1, 0.2, 0.35, 0.5).flatMap { later -> walk(110) { stairs(deep, high)(Vec2(it.x - later, it.y)) }.reach(40) }
        return all.average() to all.max()
    }

    private val down = listOf(step to -0.17, 0.30 to -0.17, 0.28 to -0.16)

    @Test fun `going down stairs his boot lands nearer to him than on level ground`() {
        val (level, farthest) = reaches(step, 0.0)
        for ((deep, high) in down) assertTrue(reaches(deep, high).first < 0.9 * level, "$deep m treads: ${reaches(deep, high).first} m ahead, against $level on level ground")
        for ((deep, high) in down) assertTrue(reaches(deep, high).second < farthest, "$deep m treads: ${reaches(deep, high).second} m ahead at most, against $farthest on level ground")
    }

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
