package app.sherdil.firstnight

import app.sherdil.ai.fight.withFighting
import app.sherdil.ai.minds.Duty
import app.sherdil.ai.minds.Place
import app.sherdil.ai.minds.Roster
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.assign
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.n026.withMorale
import app.sherdil.ai.n027.withDirector
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.raise
import app.sherdil.firstnight.loss.PostLost
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.plus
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
    private fun attack(rules: Rules = NIGHT_RULES, at: Vec2 = Vec2(20.0, 20.0), mission: Mission = chowki7()) = Attempt(mission, rules, seed = 5).apply {
        world.foes.clear()
        world.soldier.pos = at
        world.soldier.hp = 1e9
        with(Night.of(world)) {
            arrived = 0
            spotStates.fill(SpotState.SPENT)
        }
    }

    /** Unless it may burn, the hut stands whatever they do, so the night goes on. */
    private fun Attempt.wait(ticks: Int, burns: Boolean = false, each: () -> Unit = {}) = repeat(ticks) {
        assertEquals(Status.PLAYING, world.status, "The night is over too early")
        step(Input(holdFire = true))
        if (!burns) night.hutLoss = 0
        each()
    }

    private val Attempt.night get() = Night.of(world)
    private fun Attempt.man(id: Long) = world.foe(id)!!

    @Test
    fun `Orders · while he idles out of sight the first group reaches the hut and harms it`() {
        for ((name, enemy) in enemies) {
            val attempt = attack(enemy.withOrders())
            attempt.wait(ticks(42), burns = true)
            assertEquals(listOf(103L, 104L), attempt.atHut(), name)
            assertTrue(attempt.night.hutHealth < 100.0, name)
            for (id in 103L..106L) assertTrue(distance(attempt.man(id).pos, attempt.night.orders.getValue(id)) < 0.05, "$name: man $id stops short of his place")
        }
    }

    private fun Attempt.atHut() = world.foes.filter { night.isAtHut(it.pos) }.map { it.id }.sorted()

    @Test
    fun `Orders · two men need at least 12 s to burn an ignored hut`() {
        val attempt = attack()
        while (attempt.atHut().isEmpty()) attempt.wait(1, burns = true)
        val come = attempt.world.tick
        while (attempt.world.status == Status.PLAYING) attempt.wait(1, burns = true)
        val stood = attempt.world.tick - come
        assertTrue(stood >= ticks(12), "It burned $stood ticks after the first man had reached it")
    }

    @Test
    fun `Orders · two men of a group burn the hut, and the others stand guard around it and look outward`() {
        val attempt = attack()
        attempt.wait(ticks(200))
        assertEquals(listOf(103L, 104L, 107L, 108L, 112L, 113L), attempt.atHut())
        val hut = attempt.night.defend.hut.walls
        for (man in attempt.world.foes) {
            val wall = hut.nearest(man.pos)
            if (man.id !in attempt.atHut()) assertTrue(distance(wall, man.pos) in 5.0..8.0, "Guard ${man.id} is at ${man.pos}")
            assertTrue(abs(turn(headingOf(man.pos - wall), man.heading)) <= PI / 4 + 1e-9, "Man ${man.id} looks at the hut")
        }
    }

    @Test
    fun `Orders · when one of the two is gone the next moves up once, and nobody has to go back`() {
        val gone = mapOf<String, Attempt.(Foe) -> Unit>(
            "falls" to { it.hp = 0.0 }, "gives up" to { it.surrendered = true }, "runs away" to { mindOf(world, it).out = true },
        )
        for ((name, change) in gone) {
            // Morale would lead them away by itself.
            val attempt = attack(Rules.BASE.withFighting().withOrders())
            val others = { attempt.world.foes.removeAll { it.id !in 103L..106L }; Unit }
            attempt.wait(ticks(45), each = others)
            assertEquals(listOf(103L, 104L), attempt.atHut(), name)
            val man = attempt.man(103)
            attempt.change(man)
            attempt.wait(1, each = others)
            val orders = attempt.night.orders.toMap()
            attempt.wait(ticks(10)) {
                others()
                assertEquals(orders, attempt.night.orders, name)
            }
            assertTrue(attempt.night.isAtHut(attempt.man(105).pos), "$name: 105 is at ${attempt.man(105).pos}")
            assertFalse(attempt.night.isAtHut(attempt.man(106).pos), name)
            // He takes up arms again. The two at the hut stay, and he stands guard.
            if (man.hp <= 0.0) continue
            man.surrendered = false
            mindOf(attempt.world, man).out = false
            attempt.wait(ticks(10), each = others)
            assertEquals(listOf(104L, 105L), attempt.atHut(), name)
        }
    }

    @Test
    fun `Orders · a hut that nobody defends is lost`() {
        val attempt = attack()
        val lost = mutableListOf<Event>()
        while (attempt.world.status == Status.PLAYING && attempt.world.tick < ticks(200)) attempt.wait(1, burns = true) { lost += attempt.world.events.filterIsInstance<PostLost>() }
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
        fun near(place: Vec2) = west.men.all { distance(attempt.man(it.id).pos, place) < 1.5 }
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
        attempt.wait(ticks(45), each = alone)
        val order = attempt.night.orders.getValue(104)
        attempt.wait(ticks(10)) {
            alone()
            assertTrue(distance(attempt.man(104).pos, order) <= 0.3)
            assertTrue(abs(turn(PI, attempt.man(104).heading)) <= PI / 4 + 1e-9, "South is in front of the hut there")
        }
    }

    @Test
    fun `Orders · when he hides far away all three groups come to the hut, and no two men stand on one spot`() {
        val attempt = attack()
        attempt.wait(ticks(200))
        assertEquals((103L..115L).toSet(), attempt.world.foes.map { it.id }.toSet())
        for (man in attempt.world.foes) assertTrue(distance(man.pos, attempt.night.orders.getValue(man.id)) < 0.05, "Man ${man.id} is at ${man.pos}")
        for (a in attempt.world.foes) for (b in attempt.world.foes) if (a.id < b.id) {
            assertTrue(distance(a.pos, b.pos) >= 2 * BODY_RADIUS, "Men ${a.id} and ${b.id} at ${a.pos} and ${b.pos}")
        }
    }

    @Test
    fun `Orders · a man far away behind a wall finds the way round it`() {
        val attempt = attack()
        attempt.world.addCover(CoverKind.BRICK_WALL, Shape.Box(60.0, 170.0, 50.0, 1.0))
        attempt.wait(ticks(60))
        assertEquals(listOf(103L, 104L), attempt.atHut())
    }

    @Test
    fun `Orders · after a fight he goes to the goal of now, not to the one before it`() {
        val slow = chowki7().let { night ->
            night.copy(steps = night.steps.map { step ->
                if (step !is Step.Defend) step
                else step.copy(probes = step.probes.mapIndexed { index, probe -> if (index == 0) probe.copy(wait = Vec2(84.0, 160.0), hide = Vec2(84.0, 160.0), advances = ticks(40)) else probe })
            })
        }
        val attempt = attack(at = Vec2(84.0, 150.0), mission = slow)
        val alone = { attempt.world.foes.removeAll { it.id != 104L }; Unit }
        while (attempt.world.tick < ticks(39) && attempt.world.foe(104)?.let { mindOf(attempt.world, it).state is State.Combat } != true) attempt.wait(1, each = alone)
        assertTrue(attempt.world.tick < ticks(39), "The fight begins before he is sent on")
        while (attempt.world.tick < ticks(42)) attempt.wait(1, each = alone)
        assertFalse(mindOf(attempt.world, attempt.man(104)).state is State.Routine)
        attempt.world.soldier.pos = Vec2(20.0, 20.0)
        attempt.wait(ticks(90)) {
            alone()
            attempt.night.hutLoss = 0
        }
        assertTrue(attempt.night.isAtHut(attempt.man(104).pos), "He is at ${attempt.man(104).pos}")
    }

    @Test
    fun `Orders · nobody fires at a soldier he never saw, and those who meet him near the hut do`() {
        fun shooters(at: Vec2): Set<Long> {
            val attempt = attack(at = at)
            val who = mutableSetOf<Long>()
            attempt.wait(ticks(60)) { attempt.world.events.filterIsInstance<Event.Shot>().mapTo(who) { it.who } }
            return who
        }
        assertEquals(emptySet(), shooters(Vec2(20.0, 20.0)))
        assertTrue(shooters(Vec2(84.0, 106.0)).size >= 2)
    }

    @Test
    fun `Orders · every man's post is the very place he was sent to`() {
        val attempt = attack()
        // N022 moves a man aside when a neighbour is too near. He would then get the same order in every tick and never settle.
        // In the saddle, in hiding, and on the way to the hut.
        for (seconds in listOf(19, 79, 142)) {
            attempt.wait(ticks(seconds) - attempt.world.tick.toInt())
            for (foe in attempt.world.foes) assertEquals(listOf(attempt.night.orders.getValue(foe.id)), mindOf(attempt.world, foe).route)
        }
    }

    @Test
    fun `Orders · a man whose bed is where he is sent gets up and keeps the post`() {
        val attempt = attack()
        attempt.wait(1)
        val order = attempt.night.orders.getValue(104)
        attempt.world.assign(Roster(listOf(Place("bed", order)), mapOf(104L to Duty.Sleep("bed"))))
        attempt.wait(2)
        assertTrue(mindOf(attempt.world, attempt.man(104)).duty is Duty.Post)
    }

    @Test
    fun `Orders · a man on his last steps to one place does not jump when he is sent to another`() {
        val attempt = attack()
        attempt.wait(ticks(45))
        val man = attempt.man(105)
        val guards = attempt.night.orders.getValue(105)
        // He runs up from the south, and the hut lies farther on in the same direction.
        man.pos = guards + Vec2(0.0, 3.0)
        while (distance(man.pos, guards) > 0.3) attempt.wait(1)
        attempt.man(104).hp = 0.0
        var before = man.pos
        attempt.wait(10) {
            val step = distance(before, attempt.man(105).pos)
            assertTrue(step <= man.kind.speed / TICKS_PER_SECOND + 1e-9, "He covers $step m in one tick")
            before = attempt.man(105).pos
        }
        assertTrue(distance(before, attempt.night.orders.getValue(105)) < 2.5, "He is on his way")
    }

    @Test
    fun `Orders · a man who hears something in the tick he sets off stops and turns to it`() {
        val attempt = attack()
        attempt.wait(ticks(45))
        attempt.man(104).hp = 0.0
        attempt.wait(1)
        val man = attempt.man(105)
        val noise = man.pos + Vec2(0.0, 12.0)
        Senses.of(attempt.world)[man].heard = Heard(noise, attempt.world.tick, 20.0, 0.0)
        raise(attempt.world, man, Notice.SUSPICIOUS, noise)
        attempt.wait(2)
        val at = man.pos
        attempt.wait(10)
        assertTrue(mindOf(attempt.world, man).state is State.Suspicious)
        assertEquals(at, man.pos)
        assertTrue(abs(turn(headingOf(noise - man.pos), man.heading)) < 0.1, "He looks at the noise")
        attempt.wait(ticks(2))
        assertTrue(distance(at, man.pos) > 0.5, "Then he goes and looks")
    }

    @Test
    fun `Orders · nobody who gave up or runs away harms the hut`() {
        fun loss(change: Attempt.(Foe) -> Unit): Int {
            val attempt = attack(Rules.BASE)
            attempt.wait(1)
            attempt.world.foes.removeAll { it.id != 103L }
            attempt.man(103).pos = attempt.night.orders.getValue(103)
            attempt.change(attempt.man(103))
            attempt.wait(10, burns = true)
            return attempt.night.hutLoss
        }
        assertEquals(10, loss {})
        assertEquals(0, loss { it.surrendered = true })
        assertEquals(0, loss { mindOf(world, it).out = true })
    }

    @Test
    fun `Orders · once the post is safe nobody goes on to it`() {
        // Near enough that the man is not far for the director, and too far to be seen in the dark.
        val attempt = attack(at = Vec2(40.0, 165.0))
        val alone = { attempt.world.foes.removeAll { it.id != 104L }; Unit }
        attempt.wait(ticks(20), each = alone)
        attempt.night.pressure = attempt.world.tick - ticks(210)
        attempt.wait(1, each = alone)
        assertTrue(attempt.night.postHeld)
        val at = attempt.man(104).pos
        assertFalse(attempt.night.isAtHut(at))
        val hut = attempt.night.defend.hut.foot
        attempt.wait(ticks(5), each = alone)
        assertTrue(distance(hut, attempt.man(104).pos) > distance(hut, at) + 5.0, "He went from $at to ${attempt.man(104).pos}")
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
