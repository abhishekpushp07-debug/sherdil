package app.sherdil.firstnight

import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import kotlin.test.Test
import kotlin.test.assertTrue

/** The men of the pilots must be fair before a result with them means anything. */
class MarchTest {
    private fun attack(at: Vec2) = Attempt(chowki7(), Rules.BASE.withMarch(), seed = 5).apply {
        world.foes.clear()
        world.soldier.pos = at
        world.soldier.hp = 1e9
        with(Night.of(world)) {
            arrived = 0
            spotStates.fill(SpotState.SPENT)
        }
    }

    private fun Attempt.wait(seconds: Int, each: () -> Unit = {}) = repeat(ticks(seconds)) {
        step(Input(holdFire = true))
        each()
    }

    @Test
    fun `March · every group walks to the hut and burns it when nobody stops it`() {
        val attempt = attack(Vec2(20.0, 20.0))
        val night = Night.of(attempt.world)
        attempt.wait(60)
        for (man in 103L..106L) assertTrue(distance(attempt.world.foe(man)!!.pos, night.orders.getValue(man)) < 1.5, "Man $man is still at ${attempt.world.foe(man)!!.pos}")
        assertTrue(night.hutHealth < 100.0)
        attempt.wait(60)
        assertTrue(night.hutHealth <= 0.0)
    }

    @Test
    fun `March · nobody fires at a soldier he never saw`() {
        val attempt = attack(Vec2(20.0, 20.0))
        attempt.wait(60) { assertTrue(attempt.world.events.none { it is Event.Shot }) }
    }

    @Test
    fun `March · a man who meets him near the hut shoots`() {
        val attempt = attack(Vec2(84.0, 106.0))
        val shooters = mutableSetOf<Long>()
        attempt.wait(60) { attempt.world.events.filterIsInstance<Event.Shot>().mapTo(shooters) { it.who } }
        assertTrue(shooters.size >= 2)
    }
}
