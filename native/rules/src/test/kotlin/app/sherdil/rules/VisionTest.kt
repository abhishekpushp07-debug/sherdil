package app.sherdil.rules

import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val DEGREE = PI / 180

class VisionTest {
    /** A bandookchi in the middle of an empty map looks east. */
    private val watcher = ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(250.0, 250.0))
    private val open = Scenario("open", Size(600.0, 600.0), Vec2(270.0, 250.0), foes = listOf(watcher))
    private fun east(metres: Double) = watcher.pos + Vec2(metres, 0.0)

    @Test
    fun `Vision · three metres up gives fifteen percent`() {
        val from = Vec2(12.0, 11.0)
        val to = Vec2(22.0, 20.0)
        fun factor(shooter: Double, target: Double) = heightFactor(
            World(
                seed = 7, Size(60.0, 60.0), Soldier(0, from, 100.0), nextId = 1,
                zones = listOf(
                    Zone(Shape.Box(10.0, 10.0, 2.0, 2.0), Surface.GROUND, shooter),
                    Zone(Shape.Circle(20.0, 20.0, 2.0), Surface.GROUND, target),
                ),
            ),
            from, to,
        )
        // 4.1 less 1.1 falls a hair short of 3 in binary, yet the map says three metres.
        for ((shooter, target) in listOf(5.0 to 2.0, 5.25 to 2.0, 4.1 to 1.1, 1.0 to -2.0)) {
            assertEquals(1.15, factor(shooter, target), "$shooter over $target")
        }
        for ((shooter, target) in listOf(4.999 to 2.0, 2.0 to 7.0, 4.0 to 4.0)) assertEquals(1.0, factor(shooter, target), "$shooter over $target")
    }

    @Test
    fun `Vision · a world carries weather and lamps`() {
        val lamps = mutableListOf(Vec2(20.0, 30.0))
        val zones = mutableListOf(Zone(Shape.Circle(20.0, 30.0, 2.0), Surface.SNOW, 5.0))
        val world = open.copy(weather = Weather.FOG, lamps = lamps, zones = zones).world(seed = 7)
        // The map may be edited afterwards without touching a run that is under way.
        lamps += Vec2(1.0, 1.0)
        zones.clear()
        for (each in listOf(world, world.copy())) {
            assertEquals(Weather.FOG, each.weather)
            assertEquals(listOf(Vec2(20.0, 30.0)), each.lamps)
            assertEquals(1, each.zones.size)
            assertEquals(5.0, each.terrain.height(Vec2(20.0, 30.0)))
        }
        val plain = open.world(seed = 7)
        assertEquals(Weather.CLEAR, plain.weather)
        assertEquals(emptyList(), plain.lamps)
    }

    @Test
    fun `Vision · every foe kind has its eyes`() {
        val authored = Design.table("enemies").asJsonArray.map { it.asJsonObject }
            .associate { it.need("id").asString to (it.number("vision") to it.number("cone")) }
        assertEquals(12, authored.size)
        assertEquals(authored, FoeKind.entries.associate { it.id to (it.sight to it.cone) })

        for (kind in FoeKind.entries) {
            val world = open.copy(foes = listOf(watcher.copy(kind = kind))).world(seed = 7)
            fun seen(metres: Double, degrees: Double): Boolean {
                world.soldier.pos = watcher.pos + forward(degrees * DEGREE) * metres
                return canSee(world, world.foes[0], world.soldier)
            }
            val (sight, cone) = authored.getValue(kind.id)
            assertEquals(true to false, seen(sight - 0.01, 0.0) to seen(sight + 0.01, 0.0), "Range of $kind")
            for (side in listOf(-1, 1)) {
                assertEquals(true to false, seen(5.0, side * (cone / 2 - 0.1)) to seen(5.0, side * (cone / 2 + 0.1)), "Cone of $kind")
            }
        }

        // The soldier sees all round him, so he sees a man straight behind as far off as any other.
        val world = open.copy(soldier = Vec2(250.0, 10.0), foes = listOf(watcher.copy(pos = Vec2(250.0, 350.0)))).world(seed = 7)
        val foe = world.foes[0]
        assertEquals(0.0, world.soldier.heading)
        assertTrue(canSee(world, world.soldier, foe))
        foe.pos = Vec2(250.0, 350.01)
        assertEquals(false, canSee(world, world.soldier, foe))
    }

    @Test
    fun `Vision · weather sets the range`() {
        val authored = Design.table("weather").asJsonArray.map { it.asJsonObject }.associate { it.need("id").asString to it.number("vision") }
        assertEquals(authored, Weather.entries.associate { it.name.lowercase() to it.sight })

        val ranges = mapOf(
            Weather.CLEAR to listOf(45.0, 35.0, 340.0), Weather.DUSK to listOf(36.0, 28.0, 272.0), Weather.NIGHT to listOf(22.5, 17.5, 170.0),
            Weather.FOG to listOf(27.0, 21.0, 204.0), Weather.BLIZZARD to listOf(18.0, 14.0, 136.0), Weather.STORM to listOf(18.0, 14.0, 136.0),
        )
        assertEquals(Weather.entries.toSet(), ranges.keys)
        for ((weather, wanted) in ranges) {
            val world = open.copy(weather = weather, foes = listOf(watcher, watcher.copy(id = 6, kind = FoeKind.PEHREDAR))).world(seed = 7)
            val foe = world.foes[0]
            assertEquals(wanted, listOf(foe, world.foes[1], world.soldier).map { visionRange(world, it, east(0.0)) }, "$weather")
            foe.heading = PI / 2
            for ((past, seen) in listOf(-0.01 to true, 0.01 to false)) {
                world.soldier.pos = east(wanted[0] + past)
                assertEquals(seen, canSee(world, foe, world.soldier), "$weather, $past past the range")
            }
        }
    }

    @Test
    fun `Vision · lamplight beats the night`() {
        assertTrue("within 10 m of a lamp or fire: full" in Design.table("senses").asJsonObject.need("light").asString)
        // One lamp stands beside the watcher, which helps nobody he looks at.
        val lamps = listOf(watcher.pos, Vec2(300.0, 300.0), Vec2(6.1, 20.0))
        fun range(weather: Weather, at: Vec2): Double {
            val world = open.copy(weather = weather, lamps = lamps).world(seed = 7)
            return visionRange(world, world.foes[0], at)
        }
        for ((weather, dark) in listOf(Weather.NIGHT to 22.5, Weather.DUSK to 36.0)) {
            // Ten metres is the edge: along a diagonal, and where 16.1 less 6.1 rounds to a hair more.
            for (at in listOf(Vec2(300.0, 300.0), Vec2(306.0, 308.0), Vec2(16.1, 20.0))) assertEquals(45.0, range(weather, at), "$weather at $at")
            for (at in listOf(Vec2(306.0, 308.01), Vec2(16.11, 20.0), east(20.0))) assertEquals(dark, range(weather, at), "$weather at $at")
        }
        // Light does not cut through fog or snow, and a clear day needs none.
        for ((weather, range) in listOf(Weather.FOG to 27.0, Weather.STORM to 18.0, Weather.BLIZZARD to 18.0, Weather.CLEAR to 45.0)) {
            assertEquals(range, range(weather, Vec2(300.0, 300.0)), "$weather")
        }
    }
}
