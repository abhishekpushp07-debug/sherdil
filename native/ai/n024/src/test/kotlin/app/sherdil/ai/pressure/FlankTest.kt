package app.sherdil.ai.pressure

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal fun degrees(angle: Double) = angle * PI / 180

class FlankTest {
    @Test
    fun `Flank · front arc and roles`() {
        val at = Vec2(40.0, 30.0)
        val east = degrees(90.0)
        assertTrue(inFrontArc(at, east, Vec2(50.0, 30.0)), "East is ahead")
        assertFalse(inFrontArc(at, east, Vec2(30.0, 30.0)), "West is behind")
        assertFalse(inFrontArc(at, east, Vec2(40.0, 20.0)), "North is beside")

        // The last three arcs cross a place where headings start again.
        for (facing in listOf(east, 0.0, degrees(350.0), degrees(179.0), degrees(-179.0))) {
            fun ahead(off: Double) = inFrontArc(at, facing, at + forward(facing + degrees(off)) * 10.0)
            for (off in listOf(0.0, 20.0, 59.0, -59.0)) assertTrue(ahead(off), "$off degrees off $facing")
            for (off in listOf(61.0, -61.0, 180.0)) assertFalse(ahead(off), "$off degrees off $facing")
            assertTrue(inFrontArc(at, facing, at), "Nobody stands behind a man in his own place")
        }
    }

    /** Runs the whole game for some ticks and keeps every event with its tick. The act happens in the thinking stage. */
    private fun World.play(ticks: Int, act: World.(Long) -> Unit = {}): List<Pair<Long, Event>> {
        val rules = Rules.BASE.with(Stage.AI) { it.act(it.tick) }.withPressure()
        return (1..ticks).flatMap {
            val now = tick
            rules.step(this, Input(holdFire = true))
            events.map { event -> now to event }
        }
    }

    private inline fun <reified T : Event> List<Pair<Long, Event>>.ticks() = filter { it.second is T }.map { it.first }

    private fun Vec2.isFree(world: World) = this in world.size && world.cover.none { this in it.shape }

    @Test
    fun `Flank · the grenade lands and warns`() {
        val target = Vec2(50.0, 30.0)
        val hand = Vec2(50.0, 10.0)
        val world = field(Vec2(50.0, 90.0))
        val events = world.play(150) { now ->
            if (now == 10L) throwGrenade(this, by = 5, hand, target)
            if (now == 17L) throwGrenade(this, by = 6, hand, Vec2(20.0, 30.0))
            if (now == 10L + 26) assertTrue(distance(Pressure.of(this).grenades[0].at(now), target) > 0.7, "Still in the air")
        }
        val danger = events.map { it.second }.filterIsInstance<Danger>()
        assertEquals(listOf(10L, 17L), events.ticks<Danger>(), "The circle shows as soon as he throws")
        assertTrue(distance(danger[0].at, target) in 0.01..1.5)
        assertEquals(6.0, danger[0].radius)
        assertEquals((1..6).flatMap { listOf(10L + 15 * it, 17L + 15 * it) }.sorted(), events.ticks<Beep>().sorted(), "A beep every half second")
        assertEquals(listOf(115L, 122L), events.ticks<Exploded>(), "Each bursts once, three and a half seconds after its own throw")
        assertEquals(danger.map { Exploded(it.by, it.at, 6.0, it.thrownTick) }, events.map { it.second }.filterIsInstance<Exploded>())
        assertEquals(listOf(5L to 10L, 6L to 17L), danger.map { it.by to it.thrownTick })
        assertTrue(Pressure.of(world).grenades.isEmpty())

        val grenade = Grenade(by = 5, hand, target, thrownTick = 10)
        assertEquals(listOf(hand, target, target), listOf(10L, 37L, 90L).map(grenade::at), "It lands after 0.9 seconds and lies there")
        assertEquals(Vec2(50.0, 10.0 + 20.0 * 26 / 27), grenade.at(36))
        val numbers = Regex("[0-9.]*[0-9]").findAll(row("throwables", "frag")["effect"].asString).map { it.value.toDouble() }.toList()
        assertEquals(listOf(Frag.DAMAGE, 0.0, Frag.RADIUS, Frag.FUSE_SECONDS, 3.0, Frag.NOISE), numbers)
    }

    @Test
    fun `Flank · a grenade never lands in a wall or off the map`() {
        for ((name, target) in listOf("corner" to Vec2(0.2, 0.2), "sandbags" to Vec2(50.0, 30.4), "gap" to Vec2(50.0, 30.4))) {
            val metres = (1L..300L).map { seed ->
                val world = field(seed = seed)
                world.piece(CoverKind.SANDBAG_WALL, 45.0, 29.0, 55.0, 30.0)
                if (name == "gap") world.piece(CoverKind.SANDBAG_WALL, 45.0, 30.6, 55.0, 33.0)
                throwGrenade(world, by = 5, Vec2(50.0, 10.0), target)
                val landing = Pressure.of(world).grenades.single().landing
                assertTrue(landing.isFree(world), "$name, seed $seed: $landing")
                distance(landing, target)
            }
            assertTrue(metres.max() in 1.3..1.5, "$name scatters up to ${metres.max()} m")
        }
    }
}
