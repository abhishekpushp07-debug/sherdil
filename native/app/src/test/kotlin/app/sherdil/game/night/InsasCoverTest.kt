package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.*
import kotlin.math.abs
import kotlin.math.ceil
import org.junit.Assert.*
import org.junit.Test

class InsasCoverTest {
    private class Peek {
        private val post = chowki7().withArmouryDoor()
        private val scenario = post.scenario.copy(
            soldier = Vec2(84.0, 116.3),
            foes = listOf(ScenarioFoe(101L, FoeKind.PEHREDAR, Vec2(84.0, 104.0))),
        )
        val game = NightSession(Attempt(post.copy(scenario = scenario), Rules.BASE, 7L))
        val world = game.world
        val man = world.soldier
        val gun = requireNotNull(man.gun)
        val target = world.foes.single()
        val actor = PatrolPose(man.id, player = true)
        private var frame = 0L

        init {
            game.afterTick = actor::observe
            game.frame(frame)
            game.cover(true)
            step()
            assertEquals(201L, man.shelter?.cover)
            game.cover(false)
            repeat(PEEK_TICKS) { step() }
            assertEquals(Guard.PEEKING, man.guard)
            assertEquals(target.id, man.aim.target)
        }

        fun step(): List<Event.Shot> {
            frame += 33_333_334L
            assertEquals(1, game.frame(frame))
            return world.events.filterIsInstance<Event.Shot>().filter { it.who == man.id }
        }
    }

    @Test fun loweringDuringSettlementTucksTheStockAndRestartsTheAimClock() {
        val interrupted = Peek()
        val uninterrupted = Peek()
        val rifle = Weapon.INSAS
        val sockets = SOCKETS.getValue(rifle)
        val butt = requireNotNull(sockets.butt)
        val settleTicks = ceil(rifle.settle / DT).toInt()
        val rounds = interrupted.gun.rounds
        for (peek in listOf(interrupted, uninterrupted)) {
            assertEquals(rifle, peek.gun.weapon)
            assertEquals(settleTicks - 1, peek.man.aim.settle)
            repeat(settleTicks - 1 - DUCK_TICKS) { assertTrue(peek.step().isEmpty()) }
            assertEquals(DUCK_TICKS, peek.man.aim.settle)
            assertEquals(rounds, peek.gun.rounds)
        }

        val raised = requireNotNull(interrupted.actor.receiver(interrupted.world))
        val raisedStock = raised * butt
        val raisedBore = (raised * sockets.muzzle - raisedStock).unit()
        interrupted.game.cover(true)
        repeat(DUCK_TICKS) { tick ->
            assertTrue(interrupted.step().isEmpty())
            val shots = uninterrupted.step()
            if (tick < DUCK_TICKS - 1) assertTrue(shots.isEmpty())
            else assertEquals(uninterrupted.target.id, shots.single().target)
        }

        assertEquals(Guard.DUCKED, interrupted.man.guard)
        assertNull(interrupted.man.aim.settledOn)
        assertEquals(rounds, interrupted.gun.rounds)
        val tucked = requireNotNull(interrupted.actor.receiver(interrupted.world))
        val tuckedStock = tucked * butt
        val tuckedBore = (tucked * sockets.muzzle - tuckedStock).unit()
        assertTrue("Stock stayed raised: $raisedStock to $tuckedStock", raisedStock.y - tuckedStock.y > .30)
        assertTrue("Raised rifle did not point across the bags: $raisedBore", raisedBore.z < -.90)
        assertTrue("Tucked rifle did not turn along the bags: $tuckedBore", abs(tuckedBore.x) > .90)

        interrupted.game.cover(false)
        repeat(PEEK_TICKS - 1) {
            assertTrue(interrupted.step().isEmpty())
            assertEquals(Guard.DUCKED, interrupted.man.guard)
        }
        repeat(settleTicks - 1) { tick ->
            assertTrue(interrupted.step().isEmpty())
            assertEquals(Guard.PEEKING, interrupted.man.guard)
            assertEquals(interrupted.target.id, interrupted.man.aim.target)
            assertEquals(settleTicks - 1 - tick, interrupted.man.aim.settle)
            assertEquals(rounds, interrupted.gun.rounds)
        }
        val shot = interrupted.step().single()
        assertEquals(rifle, shot.weapon)
        assertEquals(interrupted.target.id, shot.target)
        assertEquals(rounds - 1, interrupted.gun.rounds)
    }
}
