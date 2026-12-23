package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.rules.*
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.*
import org.junit.Test

class LowCrawlTest {
    private fun FloatBuffer.aboveSnow(tip: Socket): Double {
        val point = tip.rest.at
        fun axis(n: Int): Double {
            val i = tip.bone.joint * JOINT_FLOATS + n
            return get(i) * point.x + get(i + 4) * point.y + get(i + 8) * point.z + get(i + 12)
        }
        return axis(1) - snowHeight(axis(2))
    }

    @Test fun proneBootsAlternateWithoutTheWalkersDownhillDip() {
        for (z in listOf(118.5, 142.5)) for (step in listOf(4, 3, 5, 0)) {
            val heading = step * PI / 4
            val from = Vec2(80.0, z + cos(heading))
            val world = Scenario("crawl", Size(160.0, 180.0), from).world(7L)
            val man = world.soldier
            man.stance = Stance.PRONE
            man.heading = heading
            val actor = PatrolPose(man.id, true)
            actor.observe(world)
            val crawl = Input(mx = .75 * sin(heading), my = -.75 * cos(heading), holdFire = true)
            var left = .0
            var right = .0
            repeat(100) {
                Rules.BASE.step(world, crawl)
                actor.observe(world)
                val draw = actor.matrices(world)
                val a = draw.aboveSnow(Socket.TOE_L)
                val b = draw.aboveSnow(Socket.TOE_R)
                // The tip markers sit above the rubber. One boot supports the body as the other lifts.
                val support = minOf(a, b)
                assertTrue("Support $support at ${man.pos} on tick ${world.tick}", support in .005.. .040)
                left = maxOf(left, a - b)
                right = maxOf(right, b - a)
            }
            assertTrue("Did not alternate boots", minOf(left, right) > .06)
            assertEquals(2.0, distance(from, man.pos), .0001)
        }
    }
}
