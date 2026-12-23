package app.sherdil.game.night

import app.sherdil.rules.*
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.joint
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class CoverFramingTest {
    @Test fun holdTheLookIntoTheFirefightAndEaseBackOnDuck() {
        val game = NightSession()
        val world = game.world
        val man = world.soldier
        val actor = PatrolPose(man.id, true)
        val wide = ChaseCamera().apply { resize(960, 540) }
        val fold = ChaseCamera().apply { resize(540, 540) }
        var initial = .0
        var last = .0
        var exchange = 0
        game.frame(0L)
        for (tick in 1..1596) {
            val time = tick * 33_333_334L
            when (tick) {
                23, 122, 170 -> game.pressStance(3, time / 1_000_000L)
                39, 125, 173 -> game.releaseStance(3, time / 1_000_000L, true)
            }
            if ((game.playerShots > 0 && game.autoFire && tick < 1400) || tick == 1400) game.toggleAutoFire()
            if (man.pos.y > 116.42) game.move(.185, 1.0, .0) else {
                game.move(.0, .0, .0)
                game.cover(tick < 295 || tick > 1540)
            }
            game.frame(time)
            actor.observe(world)
            if (tick < 294) continue
            if (tick == 294) assertEquals(Guard.DUCKED, man.guard)
            if (tick in 335..1540) {
                assertEquals("guard at $tick", Guard.PEEKING, man.guard)
                assertEquals(201L, man.shelter?.cover)
            }
            for (camera in listOf(wide, fold)) {
                if (tick == 294) camera.turn(302.0 - camera.yawDegrees, 1.7)
                camera.follow(world)
                val x = camera.eyeX
                camera.follow(world)
                assertEquals("same tick", x, camera.eyeX, .0)
            }
            val distance = hypot(man.pos.x - wide.eyeX, man.pos.y - wide.eyeZ)
            if (tick == 294) initial = distance
            if (tick <= 330) assertEquals("brief look at $tick", initial, distance, 1e-8)
            if (tick > 294) assertTrue("jump at $tick from $last to $distance", abs(distance - last) < .38)
            last = distance
            if (tick in 1331..1540) {
                val m = actor.matrices(world)
                val offset = Bone.HEAD.joint * JOINT_FLOATS
                for (camera in listOf(wide, fold)) {
                    val width = if (camera === wide) 960 else 540
                    // Measure the moving head and a 24 cm helmet span in the actual rig.
                    fun head(side: Double): ScreenPoint {
                        fun axis(i: Int) = m[offset + i] * side + m[offset + i + 4] * 1.64 +
                            m[offset + i + 8] * .012 + m[offset + i + 12]
                        return camera.project(axis(0), axis(1), axis(2))
                    }
                    val centre = head(.0)
                    val span = kotlin.math.hypot(head(.12).x - head(-.12).x, head(.12).y - head(-.12).y)
                    assertTrue("small helmet $span on $width at $tick", span > if (width == 960) 64f else 42f)
                    assertTrue("helmet $centre at $tick", centre.depth > .0 && centre.y in 130f..355f)
                    assertTrue("shoulder $centre on $width", centre.x / width in .13f.. .39f)
                    for (shot in world.events.filterIsInstance<Event.Shot>()) {
                        val foe = world.foe(if (shot.who == man.id) shot.target else shot.who) ?: continue
                        val p = camera.projectFigure(foe)
                        assertTrue("threat $width $p at $tick", p.depth > 0 && p.x in 12f..width - 12f && p.y in 12f..528f)
                        if (shot.who != man.id) exchange++
                    }
                }
            }
        }
        assertTrue(exchange >= 6)
        assertEquals(Guard.DUCKED, man.guard)
        assertEquals(initial, last, 1e-8)
    }
}
