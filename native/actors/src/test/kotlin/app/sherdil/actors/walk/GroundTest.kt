package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.Gait
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Surface
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.abs
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertTrue

/** Boots on ground that is not level. */
class GroundTest {
    private val moving = listOf(Gait.WALK, Gait.RUN)

    private fun ground(height: (Vec2) -> Double) = object : Terrain {
        override fun height(at: Vec2) = height(at)
        override fun surface(at: Vec2) = Surface.GROUND
    }

    private fun on(terrain: Terrain, at: Vec2 = Vec2(20.0, 50.0)) =
        World(seed = 7, Size(100.0, 100.0), Soldier(0, at, 100.0), nextId = 1, terrain = terrain)

    // N019.13

    @Test fun `heel and ball each meet their own ground where the slope changes`() {
        val slopes = listOf(
            "up" to ground { max(0.0, it.x - 24) * 0.3 },
            "over a ridge" to ground { 2 - abs(it.x - 24) * 0.3 },
            "through a dip" to ground { abs(it.x - 24) * 0.3 },
        )
        for ((name, terrain) in slopes) for (gait in moving) {
            val take = film(on(terrain), 90) { stick(gait) }
            var flat = 0
            for ((f, man) in take.figures.withIndex()) for (joint in listOf(LEFT_HEEL, LEFT_BALL, RIGHT_HEEL, RIGHT_BALL)) if (joint in man.loaded) {
                flat++
                val off = man[joint].y - terrain.height(Vec2(man[joint].x, man[joint].z))
                assertTrue(abs(off) < 0.006, "$name, $gait: the $joint is $off m off its ground at frame $f")
            }
            assertTrue(flat > 200, "$name, $gait: boots carry him")
        }
    }
}
