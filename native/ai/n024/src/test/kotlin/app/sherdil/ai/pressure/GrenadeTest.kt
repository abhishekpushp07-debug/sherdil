package app.sherdil.ai.pressure

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** What a live grenade does, whoever threw it. FlankTest says when a foe throws one. */
class GrenadeTest {
    private val rules = Rules.BASE.withPressure()
    private val hand = Vec2(50.0, 10.0)
    private val target = Vec2(50.0, 30.0)
    private val World.grenades get() = Pressure.of(this).grenades

    private fun World.play(ticks: Int, input: Input = Input(holdFire = true)): List<Pair<Long, Event>> = (1..ticks).flatMap {
        val now = tick
        rules.step(this, input)
        events.map { event -> now to event }
    }

    @Test
    fun `Grenade · it beeps where it is and is gone once it has burst`() {
        val world = field()
        throwGrenade(world, by = 5, hand, target)
        val grenade = world.grenades.single()
        val beeps = world.play(105).mapNotNull { (tick, event) -> (event as? Beep)?.let { tick to it.at } }
        assertEquals((1L..6L).map { it * 15 to grenade.at(it * 15) }, beeps)
        assertNotEquals(grenade.landing, beeps[0].second, "The first beep comes from the air")
        assertEquals(1, world.grenades.size)
        world.play(1)
        assertTrue(world.grenades.isEmpty())
    }

    @Test
    fun `Grenade · the circle marks the place where it lands`() {
        for (seed in 1L..50L) for (from in listOf(hand, target)) for (by in listOf(0L, 5L)) {
            val world = field(seed = seed)
            throwGrenade(world, by, from, target)
            assertEquals(Danger(by, world.grenades.single().landing, 6.0, thrownTick = 0), world.events.single())
        }
    }

    @Test
    fun `Grenade · with no room around it lands exactly where he stood`() {
        for (seed in 1L..50L) {
            val world = field(seed = seed)
            world.piece(CoverKind.STONE_WALL_HIGH, 45.0, 25.0, 55.0, 29.999)
            world.piece(CoverKind.STONE_WALL_HIGH, 45.0, 30.001, 55.0, 35.0)
            world.piece(CoverKind.STONE_WALL_HIGH, 45.0, 25.0, 49.999, 35.0)
            world.piece(CoverKind.STONE_WALL_HIGH, 50.001, 25.0, 55.0, 35.0)
            throwGrenade(world, by = 5, hand, target)
            assertEquals(target, world.grenades.single().landing)
        }
    }

    @Test
    fun `Grenade · it never crosses a building beside the target`() {
        for (seed in 1L..300L) {
            val world = field(seed = seed)
            world.piece(CoverKind.HUT_WALL, 40.0, 30.6, 60.0, 30.9)
            throwGrenade(world, by = 5, hand, target)
            assertTrue(world.grenades.single().landing.y < 30.6, "Seed $seed")
        }
    }

    @Test
    fun `Grenade · it finishes whatever becomes of the thrower, and while new ones are held back`() {
        val runs = listOf("lives", "dies", "leaves", "holds").map { fate ->
            val world = field(Vec2(50.0, 32.0))
            val man = world.man(50.0, 10.0, FoeKind.GOLABAAZ)
            throwGrenade(world, man.id, man.pos, target)
            when (fate) {
                "dies" -> man.hp = 0.0
                "leaves" -> world.foes.clear()
                "holds" -> Pressure.of(world).hold = true
            }
            world.play(120).also { events -> assertTrue(events.any { (_, event) -> event is Event.Hit && event.who == man.id }, fate) }
        }
        for (run in runs) assertEquals(runs[0], run)
    }

    @Test
    fun `Grenade · two of one tick warn, burst and hurt twice`() {
        val world = field(Vec2(50.0, 32.0))
        world.soldier.hp = 1000.0
        repeat(2) { throwGrenade(world, by = 5, hand, target) }
        val warned = world.events.filterIsInstance<Danger>().map { it.at }
        assertEquals(2, warned.distinct().size)
        assertEquals(warned, world.play(120).map { it.second }.filterIsInstance<Exploded>().map { it.at })
        assertEquals(1000 - world.options.difficulty.damage * warned.sumOf { 150 * (1 - distance(it, Vec2(50.0, 32.0)) / 6) }, world.soldier.hp, 1e-9)
    }

    @Test
    fun `Grenade · a ducked man who waits for the landing still walks out unhurt`() {
        for (seed in 1L..20L) {
            val world = field(target, seed)
            world.soldier.stance = Stance.CROUCH
            throwGrenade(world, by = 5, hand, target)
            world.play(27, Input(holdFire = true, stance = Stance.CROUCH))
            world.play(100, Input(holdFire = true, stance = Stance.STAND, mx = 1.0))
            assertEquals(100.0, world.soldier.hp, "Seed $seed")
        }
    }

    @Test
    fun `Grenade · the soldier's own hurts him and is heard where it bursts`() {
        val world = field(Vec2(53.0, 30.0))
        Pressure.of(world).live += Grenade(world.soldier.id, hand, target, thrownTick = -105)
        val events = world.play(1).map { it.second }
        assertTrue(world.soldier.hp < 100.0)
        assertTrue(Event.Noise(world.soldier.id, target, 150.0) in events)
    }

    @Test
    fun `Grenade · every part of a live one counts in the fingerprint`() {
        val lives = listOf(
            emptyList(), listOf(Grenade(5, hand, target, 3)), listOf(Grenade(6, hand, target, 3)), listOf(Grenade(5, target, target, 3)),
            listOf(Grenade(5, hand, hand, 3)), listOf(Grenade(5, hand, target, 4)),
        )
        assertEquals(lives.size, lives.map { live -> field().also { Pressure.of(it).live += live }.fingerprint() }.distinct().size)
    }
}
