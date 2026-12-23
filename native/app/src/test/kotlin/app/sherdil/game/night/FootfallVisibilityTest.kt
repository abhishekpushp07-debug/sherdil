package app.sherdil.game.night

import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class FootfallVisibilityTest {
    @Test fun hiddenMovementNeverDrawsAndARealStepStaysPutAfterTheActorMoves() {
        val world = chowki7().start(7L)
        val guard = world.foes.first()
        val pool = NightBursts()
        guard.velocity = Vec2(1.0, .0)
        val step = Event.Step(guard.id, guard.pos, Surface.SNOW, 7.0)
        fun stepTick() {
            Rules.EMPTY.step(world, Input())
            world.events += step
            val before = world.fingerprint()
            pool.observe(world)
            pool.observe(world)
            assertEquals(before, world.fingerprint())
        }
        world.visible.clear()
        stepTick()
        assertTrue(pool.effects.isEmpty())
        world.visible += guard.id
        guard.stance = Stance.PRONE
        stepTick()
        assertTrue(pool.effects.isEmpty())
        guard.stance = Stance.STAND
        stepTick()
        val puff = pool.effects.single()
        assertEquals(BurstKind.STEP, puff.kind)
        assertEquals(Surface.SNOW, puff.surface)
        assertTrue(checkNotNull(puff.incoming).x < puff.from.x)
        val first = puff.from
        guard.pos = Vec2(9.0, 9.0)
        world.visible.clear()
        repeat(5) {
            stepTick()
            assertEquals(first, pool.effects.single().from)
        }
        stepTick()
        assertTrue(pool.effects.isEmpty())
    }

    @Test fun nativeSessionUsesThePosedSoleOnARealStride() {
        val game = NightSession()
        val patrol = PatrolStart(game)
        val world = game.world
        val actor = patrol.pose(world.soldier.id)
        game.frame(0L)
        game.move(.0, 1.0, .0)
        var checked = 0
        for (tick in 1..70) {
            game.frame(tick * 33_333_334L)
            val step = world.events.filterIsInstance<Event.Step>().firstOrNull { it.who == world.soldier.id } ?: continue
            val contact = actor.bootContact(world, step) ?: continue
            val effect = game.bursts.effects.single { it.kind == BurstKind.STEP && it.age == 0 }
            assertEquals(contact, effect.from)
            assertEquals(step.surface, effect.surface)
            checked++
        }
        assertTrue(checked >= 3)
    }
}
