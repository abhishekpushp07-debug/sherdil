package app.sherdil.game.night

import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.DoorOpened
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.canSee
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import org.junit.Assert.*
import org.junit.Test

/** Send the same stick through the west trench gap. The two branches meet
 * again at the north door. Use the live mission, including both sentries. */
class ArmouryPassageTest {
    private data class Visit(val metres: Double, val ticks: Int, val exposed: Int, val rounds: Int)

    private fun travel(bank: Boolean, delay: Int = 0): Visit {
        var exposed = 0
        val rules = NIGHT_RULES.withArmouryDoor().withSignalStair().with(Stage.SENSES) { world ->
            if (world.foes.any { it.hostile && it.id in 101L..102L && canSee(world, it, world.soldier) }) {
                exposed++
            }
        }
        val game = NightSession(Attempt(chowki7().withArmouryDoor(), rules, 7L))
        val world = game.world
        val man = world.soldier
        var metres = 0.0
        var opened = 0
        fun step() {
            val before = man.pos
            assertEquals(1, game.frame((world.tick + 1) * 33_333_334L))
            assertEquals("Lost at ${man.pos} after ${world.tick} ticks", Status.PLAYING, world.status)
            val length = distance(before, man.pos)
            assertTrue(length <= .141)
            metres += length
            if (world.events.any { it is DoorOpened && it.door == ARMOURY_DOOR }) {
                assertTrue("Door opened from inside", man.pos.y < 92.0)
                opened++
            }
        }
        fun go(x: Double, z: Double) {
            val end = Vec2(x, z)
            val start = world.tick
            while (distance(man.pos, end) > .08) {
                assertTrue("Blocked at ${man.pos} en route to $end", world.tick - start < 600)
                val push = .85 / distance(man.pos, end)
                game.move((x - man.pos.x) * push, (man.pos.y - z) * push, 0.0)
                step()
            }
        }
        assertEquals(Vec2(80.0, 138.0), man.pos)
        assertEquals(2, world.foes.count { it.hostile && it.id in 101L..102L })
        assertTrue(world.cover.any { it.id == ARMOURY_DOOR })
        game.frame(0)
        repeat(delay) { step() }
        assertEquals(0, exposed)
        go(78.7, 121.0)
        go(78.7, 113.8)
        if (bank) {
            go(75.0, 104.8)
            game.toggleCrouch()
            go(53.0, 104.8)
            game.toggleCrouch()
            go(48.7, 101.0)
            go(48.7, 91.0)
        } else {
            go(76.75, 101.6)
            go(59.1, 91.1)
        }
        go(54.3, 91.0)
        go(54.3, 93.1)
        assertEquals(1, opened)
        assertTrue(world.cover.none { it.id == ARMOURY_DOOR })
        assertTrue(distance(man.pos, Vec2(54.3, 93.1)) <= .08)
        return Visit(metres, world.tick.toInt() - delay, exposed, game.enemyShots)
    }

    @Test fun crossingTheOpenYardSavesDistanceAtTheCostOfExposure() {
        var openTicks = 0
        var bankTicks = 0
        for (delay in 0..720 step 120) {
            val yard = travel(false, delay)
            val bank = travel(true, delay)
            println("delay=$delay yard=$yard bank=$bank")
            assertTrue(yard.metres < bank.metres && yard.ticks < bank.ticks)
            openTicks += yard.exposed
            bankTicks += bank.exposed
        }
        assertTrue("Yard $openTicks vs bank $bankTicks", openTicks > bankTicks)
    }
}
