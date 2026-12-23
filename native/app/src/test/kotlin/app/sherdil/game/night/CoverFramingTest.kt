package app.sherdil.game.night

import app.sherdil.rules.*
import kotlin.math.abs
import kotlin.math.hypot
import org.junit.Assert.*
import org.junit.Test

class CoverFramingTest {
    @Test fun holdTheLookIntoTheFirefightAndEaseBackOnDuck() {
        val game = NightSession()
        val world = game.world
        val man = world.soldier
        val wide = ChaseCamera().apply { resize(960, 540) }
        val fold = ChaseCamera().apply { resize(540, 540) }
        var initial = .0
        var last = .0
        var exchange = 0
        game.frame(0L)
        for (tick in 1..1580) {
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
                val y = snowHeight(man.pos.y)
                for (camera in listOf(wide, fold)) {
                    val boot = camera.project(man.pos.x, y, man.pos.y)
                    val head = camera.project(man.pos.x, y + 1.8, man.pos.y)
                    val height = boot.y - head.y
                    val width = if (camera === wide) 960 else 540
                    assertTrue("framing $width, soldier height $height", height in (if (width == 960) 155f else 125f)..232f)
                    assertTrue("foot $boot", boot.y < 518 && head.y > 20 && boot.depth > 0)
                    assertTrue("shoulder offset $boot", boot.x / width in .34f.. .455f)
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
