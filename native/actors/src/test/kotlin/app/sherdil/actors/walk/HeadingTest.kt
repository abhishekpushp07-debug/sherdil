package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The drawn soldier shows no more than the soldier knows. */
class HeadingTest {
    /** Which way a line from left to right makes him face, in degrees clockwise from north. */
    private fun Figure.faces(left: Joint, right: Joint) = (this[right] - this[left]).let { Math.toDegrees(atan2(it.z, it.x)) }
    private fun Figure.looks() = (this[FACE] - this[HEAD]).let { Math.toDegrees(atan2(it.x, -it.z)) }

    @Test fun `a tapped man who hides does not pull the soldier round after him`() {
        val world = field(Vec2(30.0, 40.0), listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(30.0, 20.0))))
        val walker = Walker(0).also { it.observe(world) }
        repeat(30) {
            Rules.BASE.step(world, Input(holdFire = true, tap = if (it == 0) 5 else null))
            walker.observe(world)
        }
        assertEquals(5, world.soldier.aim.target, "The case needs a target")
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(20.0, 25.0, 60.0, 1.0))
        var kept = 0
        for (tick in 1..40) {
            world.foe(5)!!.pos = Vec2(30.0 + tick * 0.5, 20.0 - tick * 0.3)
            Rules.BASE.step(world, Input(holdFire = true))
            walker.observe(world)
            if (world.soldier.aim.target != 5L) break
            kept++
            val man = figure(walker.sample(1.0))
            for ((part, faces) in listOf("hips" to man.faces(LEFT_HIP, RIGHT_HIP), "chest" to man.faces(LEFT_SHOULDER, RIGHT_SHOULDER), "head" to man.looks()))
                assertTrue(abs(faces) < 6, "The $part point $faces degrees aside $tick ticks after he hid")
        }
        assertTrue(kept >= 20, "He kept his target for $kept ticks only")
    }

    @Test fun `a man who sprints past a target turns his chest where he runs`() {
        val world = field(Vec2(30.0, 40.0), listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(40.0, 20.0))))
        val take = film(world, 45, 1) { stick(Gait.SPRINT).copy(holdFire = true, tap = if (it == 1) 5 else null) }
        for (tick in 25..45) take.atTick(tick).faces(LEFT_SHOULDER, RIGHT_SHOULDER).let { assertTrue(abs(it - 90) < 20, "The chest points at $it at tick $tick") }
    }
}
