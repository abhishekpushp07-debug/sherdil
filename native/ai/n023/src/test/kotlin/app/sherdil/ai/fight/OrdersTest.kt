package app.sherdil.ai.fight

import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** What a squad can tell a man in the fight. */
class OrdersTest {
    private val rules = Rules.BASE.withFighting()
    private val soldier = Vec2(40.0, 10.0)

    /** Four men behind four of eight sandbag walls, 28 m from a soldier who holds his fire and cannot fall. */
    private fun line(): World = Scenario(
        "line", Size(80.0, 60.0), soldier,
        cover = List(8) { ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(14.0 + 7 * it, 36.0, 2.0, 0.8)) },
        foes = List(4) { ScenarioFoe(100L + it, FoeKind.BANDOOKCHI, Vec2(29.0 + 7 * it, 40.0)) },
    ).world(seed = 4).also {
        it.soldier.hp = 1e6
        it.play(240)
        for (foe in it.foes) assertEquals(0.0, distance(foe.pos, it.fighter(foe).spot!!.at), 0.002)
    }

    private fun World.play(ticks: Int, each: () -> Unit = {}) = repeat(ticks) {
        rules.step(this, Input(holdFire = true))
        each()
    }

    private fun World.fighter(foe: Foe) = fighterOf(this, foe)

    @Test
    fun `Orders · one man is sent to other cover while three hold`() {
        val world = line()
        val before = world.foes.map { it.pos }
        val (sent) = world.foes
        val order = coverSpots(world, sent, soldier).first { spot -> world.foes.all { distance(it.pos, spot.at) > 3 } }
        world.fighter(sent).spot = order
        for (foe in world.foes.drop(1)) world.fighter(foe).holds = true
        world.play(240)
        assertEquals(order, world.fighter(sent).spot)
        assertTrue(distance(sent.pos, order.at) < 0.002, "He is at ${sent.pos}")
        for ((foe, at) in world.foes.zip(before).drop(1)) assertTrue(distance(foe.pos, at) < 0.002, "${foe.id} moved")
        var shots = 0
        world.play(150) { shots += world.events.count { it is Event.Shot && it.who == sent.id } }
        assertTrue(shots >= 3, "He fights from there")
    }

    @Test
    fun `Orders · a man who holds stays down exactly 0,8 s`() {
        val world = line()
        val foe = world.foes[0]
        world.fighter(foe).holds = true
        val waits = mutableListOf<Int>()
        var down = 0
        world.play(900) {
            if (foe.stance == Stance.CROUCH) down++ else if (down > 0) {
                waits += down
                down = 0
            }
        }
        assertTrue(waits.size > 8)
        assertEquals(setOf(24), waits.drop(1).filter { it < 60 }.toSet(), "All but the changes of magazine")
    }

    @Test
    fun `Orders · a place that is taken, gone, open or out of reach is not obeyed`() {
        val world = line()
        val foe = world.foes[0]
        val own = assertNotNull(world.fighter(foe).spot)
        val free = coverSpots(world, foe, soldier).first { spot -> world.foes.all { distance(it.pos, spot.at) > 3 } }
        val bad = listOf(
            assertNotNull(world.fighter(world.foes[1]).spot), free.copy(cover = 999), free.copy(at = Vec2(20.0, 33.0), peek = Vec2(20.0, 33.0)),
            free.copy(at = Vec2(15.0, 36.4), peek = Vec2(15.0, 36.4)),
        )
        for (order in bad) {
            val copy = world.copy()
            val man = copy.foe(foe.id)!!
            copy.fighter(man).spot = order
            copy.play(200)
            assertNotEquals(order, copy.fighter(man).spot)
            assertTrue(distance(man.pos, assertNotNull(copy.fighter(man).spot).at) < 0.002, "He hides somewhere else, $order")
        }
        assertEquals(own, world.fighter(foe).spot)
    }

    @Test
    fun `Orders · a man whose place is cleared chooses again once`() {
        val world = line()
        val foe = world.foes[0]
        // Planks right beside his sandbags.
        val planks = world.addCover(CoverKind.CRATE, Shape.Box(foe.pos.x + 2.5, foe.pos.y - 1.0, 1.0, 1.0))
        val own = assertNotNull(world.fighter(foe).spot)
        val order = coverSpots(world, foe, soldier).first { it.cover == planks }
        world.fighter(foe).spot = order
        world.play(240)
        assertTrue(distance(foe.pos, order.at) < 0.002)
        assertEquals(own.cover, assertNotNull(bestSpot(world, foe, soldier)).cover)
        world.fighter(foe).spot = null
        world.play(90)
        val chosen = assertNotNull(world.fighter(foe).spot)
        assertEquals(own.cover, chosen.cover)
        world.play(200) { assertEquals(chosen, world.fighter(foe).spot) }
    }

    @Test
    fun `Orders · a man told before the fight goes there once it begins, and the dead give everything back`() {
        val world = line()
        val foe = world.foe(world.addFoe(FoeKind.BANDOOKCHI, Vec2(50.0, 45.0)))!!
        val order = coverSpots(world, foe, soldier).last()
        assertNotEquals(order, bestSpot(world, foe, soldier))
        world.fighter(foe).spot = order
        assertTrue(world.foes.dropLast(1).none { order in coverSpots(world, it, soldier) }, "An order is a claim")
        world.play(300)
        assertEquals(order, world.fighter(foe).spot)
        assertTrue(distance(foe.pos, order.at) < 0.002)
        world.fighter(foe).holds = true
        foe.hp = 0.0
        world.play(1)
        assertEquals(null, world.fighter(foe).spot)
        assertEquals(false, world.fighter(foe).holds)
    }

    @Test
    fun `Orders · a man who is out of the fight does nothing in it`() {
        val world = line()
        val foe = world.foes[0]
        mindOf(world, foe).out = true
        val at = foe.pos
        world.play(300) {
            assertTrue(world.events.none { it is Event.Shot && it.who == foe.id })
            assertEquals(null, Fighting.of(world).spotOf(foe))
        }
        assertEquals(at, foe.pos)
        assertEquals(false, foe.aiming)
    }
}
