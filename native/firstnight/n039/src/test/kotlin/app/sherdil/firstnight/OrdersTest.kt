package app.sherdil.firstnight

import app.sherdil.ai.fight.withFighting
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.n026.withMorale
import app.sherdil.ai.n027.withDirector
import app.sherdil.firstnight.loss.PostLost
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The men of the night go where the mission sends them, with the real rules of the enemy. */
class OrdersTest {
    private val enemies = mapOf("fighting" to Rules.BASE.withFighting(), "morale" to Rules.BASE.withMorale(), "director" to Rules.BASE.withDirector())

    /** The attack is about to begin. He stands far from everything, and nothing he does can matter. */
    private fun attack(rules: Rules = NIGHT_RULES, at: Vec2 = Vec2(20.0, 20.0)) = Attempt(chowki7(), rules, seed = 5).apply {
        world.foes.clear()
        world.soldier.pos = at
        world.soldier.hp = 1e9
        with(Night.of(world)) {
            arrived = 0
            spotStates.fill(SpotState.SPENT)
        }
    }

    private fun Attempt.wait(ticks: Int, each: () -> Unit = {}) = repeat(ticks) {
        step(Input(holdFire = true))
        each()
    }

    private val Attempt.night get() = Night.of(world)
    private fun Attempt.man(id: Long) = world.foe(id)!!

    @Test
    fun `Orders · while he idles out of sight the first group reaches the hut and harms it`() {
        for ((name, enemy) in enemies) {
            val attempt = attack(enemy.withOrders())
            attempt.wait(ticks(60))
            for (id in 103L..106L) assertTrue(attempt.night.isAtHut(attempt.man(id).pos), "$name: man $id is at ${attempt.man(id).pos}")
            assertTrue(attempt.night.hutHealth < 100.0, name)
        }
    }

    @Test
    fun `Orders · a hut that nobody defends is lost`() {
        val attempt = attack()
        val lost = mutableListOf<Event>()
        while (attempt.world.status == Status.PLAYING && attempt.world.tick < ticks(200)) attempt.wait(1) { lost += attempt.world.events.filterIsInstance<PostLost>() }
        assertEquals(Status.LOST, attempt.world.status)
        assertEquals(1, lost.size)
    }

    @Test
    fun `Orders · nobody moves twice in a tick, near or far`() {
        for ((name, enemy) in enemies) {
            val attempt = attack(enemy.withOrders())
            val before = mutableMapOf<Long, Vec2>()
            attempt.wait(ticks(60)) {
                for (foe in attempt.world.foes) {
                    before.put(foe.id, foe.pos)?.let { assertTrue(distance(it, foe.pos) <= foe.kind.speed * DT + 1e-9, "$name: man ${foe.id} at ${foe.pos}") }
                }
            }
        }
    }

    @Test
    fun `Orders · the west group stands in the saddle, hides after the flare and comes at 140 s`() {
        val attempt = attack()
        val west = attempt.night.defend.probes[2]
        fun near(place: Vec2) = west.men.all { distance(attempt.man(it.id).pos, place) < 1.0 }
        // Only this group may play, or the hut is lost before it comes.
        fun wait(ticks: Int) = attempt.wait(ticks) { attempt.world.foes.removeAll { man -> west.men.none { it.id == man.id } } }
        wait(599)
        assertTrue(near(west.wait))
        wait(ticks(140) - 599)
        assertTrue(near(west.hide))
        wait(ticks(40))
        assertTrue(west.men.any { attempt.night.isAtHut(attempt.man(it.id).pos) })
    }

    @Test
    fun `Orders · a man who fights follows his own mind, and goes back to his order when he has given up`() {
        val attempt = attack(at = Vec2(84.0, 130.0))
        val first = attempt.night.defend.probes[0].men.map { it.id }
        fun fighting() = attempt.world.foes.filter { it.id in first && mindOf(attempt.world, it).state is State.Combat }
        while (attempt.world.tick < ticks(60) && fighting().isEmpty()) attempt.wait(1)
        val man = fighting().first()
        assertFalse(attempt.night.isAtHut(man.pos))
        attempt.world.foes.removeAll { it !== man }
        // Nobody runs him on to the hut while he fights.
        attempt.wait(60) { if (mindOf(attempt.world, man).state is State.Combat) assertFalse(attempt.night.isAtHut(man.pos)) }
        attempt.world.soldier.pos = Vec2(20.0, 20.0)
        attempt.wait(ticks(100)) { attempt.world.foes.removeAll { it !== man } }
        assertEquals<State>(State.Routine, mindOf(attempt.world, man).state)
        assertTrue(attempt.night.isAtHut(man.pos), "He is at ${man.pos}")
    }

    @Test
    fun `Orders · at the hut he keeps his post and watches the ground in front of it`() {
        val attempt = attack()
        val alone = { attempt.world.foes.removeAll { it.id != 104L }; Unit }
        attempt.wait(ticks(45), alone)
        val order = attempt.night.orders.getValue(104)
        attempt.wait(ticks(10)) {
            alone()
            assertTrue(distance(attempt.man(104).pos, order) <= 0.3)
            assertTrue(abs(turn(PI, attempt.man(104).heading)) <= PI / 4 + 1e-9, "South is in front of the hut there")
        }
    }

    @Test
    fun `Orders · a man who gave up or runs away is never sent to the hut`() {
        for ((name, change) in mapOf<String, Attempt.(Foe) -> Unit>("gave up" to { it.surrendered = true }, "runs away" to { mindOf(world, it).out = true })) {
            // Morale would lead both of them away, so here only the orders could move them.
            val attempt = attack(Rules.BASE.withFighting().withOrders())
            attempt.wait(30)
            val man = attempt.man(103)
            attempt.change(man)
            man.stance = Stance.CROUCH
            val at = man.pos
            attempt.wait(ticks(60))
            assertEquals(at to Stance.CROUCH, man.pos to man.stance, name)
            assertTrue(attempt.night.isAtHut(attempt.man(104).pos), "The others go on")
        }
    }
}
