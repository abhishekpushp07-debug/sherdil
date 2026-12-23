package app.sherdil.save

import app.sherdil.rules.Deck
import app.sherdil.rules.Scenario
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Surface
import app.sherdil.rules.Up
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weather
import app.sherdil.rules.Zone
import java.lang.reflect.Modifier
import app.sherdil.rules.scenarios.range
import kotlin.test.assertIs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** A save holds everything that can change in play. Its header holds a hash of the rest of the scenario. */
class MapTest {
    private val box = Shape.Box(0.0, 60.0, 60.0, 60.0)
    private val circle = Shape.Circle(10.0, 10.0, 5.0)
    private val map = SAMPLE.copy(zones = listOf(Zone(box, Surface.SNOW, 4.0), Zone(circle, Surface.WOOD, 1.0)), lamps = listOf(Vec2(1.0, 2.0)))

    private val stair = Deck.Stair(Shape.Box(20.0, 20.0, 1.3, 5.1), Up.SOUTH, 0.0, 3.0, 17)
    private val floor = Deck.Floor(Shape.Box(20.0, 25.1, 1.3, 1.3), 3.0)
    private val built = map.copy(decks = listOf(stair, floor))
    private fun boxed(shape: Shape) = map.copy(zones = listOf(map.zones[0].copy(shape = shape), map.zones[1]))
    private fun round(shape: Shape) = map.copy(zones = listOf(map.zones[0], map.zones[1].copy(shape = shape)))

    /** The same map with one field changed. */
    private val hashed = mapOf(
        "Scenario.size" to map.copy(size = Size(60.0, 121.0)),
        "Scenario.zones" to map.copy(zones = map.zones.reversed()),
        "Scenario.weather" to map.copy(weather = Weather.STORM),
        "Scenario.lamps" to map.copy(lamps = emptyList()),
        "Size.w" to map.copy(size = Size(61.0, 120.0)),
        "Size.h" to map.copy(size = Size(60.0, 121.0)),
        "Vec2.x" to map.copy(lamps = listOf(Vec2(1.5, 2.0))),
        "Vec2.y" to map.copy(lamps = listOf(Vec2(1.0, 2.5))),
        "Zone.shape" to boxed(circle),
        "Zone.surface" to map.copy(zones = map.zones.map { it.copy(surface = Surface.GRASS) }),
        "Zone.ground" to map.copy(zones = map.zones.map { it.copy(ground = 9.0) }),
        "Zone.ceiling" to map.copy(zones = map.zones.map { it.copy(ceiling = 2.0) }),
        "Box.x" to boxed(box.copy(x = 1.0)),
        "Box.y" to boxed(box.copy(y = 59.0)),
        "Box.w" to boxed(box.copy(w = 59.0)),
        "Box.h" to boxed(box.copy(h = 59.0)),
        "Circle.x" to round(circle.copy(x = 11.0)),
        "Circle.y" to round(circle.copy(y = 11.0)),
        "Circle.r" to round(circle.copy(r = 6.0)),
    )

    /** The same decks with one field changed. */
    private val rebuilt = mapOf(
        "Scenario.decks" to listOf(floor, stair),
        "Floor.box" to listOf(stair, floor.copy(box = floor.box.copy(w = 1.4))),
        "Stair.box" to listOf(stair.copy(box = stair.box.copy(w = 1.4)), floor),
        "Floor.height" to listOf(stair, floor.copy(height = 2.9)),
        "Floor.solid" to listOf(stair, floor.copy(solid = true)),
        "Stair.up" to listOf(stair.copy(up = Up.NORTH), floor),
        "Stair.foot" to listOf(stair.copy(foot = 0.1), floor),
        "Stair.head" to listOf(stair.copy(head = 3.1), floor),
        "Stair.treads" to listOf(stair.copy(treads = 18), floor),
    )

    private val leftOut = mapOf(
        "Scenario.id" to "the header names it",
        "Scenario.soldier" to "his place is in the record",
        "Scenario.cover" to "every piece is in the record",
        "Scenario.items" to "every item is in the record",
        "Scenario.foes" to "every foe is in the record",
        "Scenario.civilians" to "every civilian is in the record",
        "Scenario.level" to "it only sets how many foes a new run begins with, and the record holds the foes and the difficulty",
        "Scenario.setups" to "every part they made is in the record",
        "Scenario.kit" to "what he wears is in the record",
    )

    @Test
    fun `Map · any change to the ground, the light or the air is noticed`() {
        assertNotEquals(map.map, built.map)
        for ((name, decks) in rebuilt) assertNotEquals(built.map, built.copy(decks = decks).map, "$name can change without anybody noticing")
        for ((name, changed) in hashed) assertNotEquals(map.map, changed.map, "$name can change without anybody noticing")
    }

    @Test
    fun `Map · a mission with other content is noticed, and without any the number is the scenario's own`() {
        val numbers = listOf(0L, 1L, 2L, -1L).map { Place(map, content = it).map }
        assertEquals(map.map, numbers.first())
        assertEquals(4, numbers.toSet().size)
    }

    @Test
    fun `Map · a save of a mission that has been edited since is refused before any codec is called`() {
        val world = played(ticks = 3).also { it.parts["n021"] = Memory() }
        fun game(content: Long, codec: MemoryCodec) = Records(RULES, { Place(range(), content = content) }, listOf(codec))
        val saved = game(content = 5, MemoryCodec()).save(world)
        val silent = object : MemoryCodec() {
            override fun read(from: SaveReader, version: Int) = error("Nobody may ask me")
        }
        assertIs<Reading.Opened>(game(content = 5, MemoryCodec()).read(saved))
        for (content in listOf(0L, 6L)) assertEquals("range", assertIs<Reading.MapChanged>(game(content, silent).read(saved)).header.scenario)
    }

    @Test
    fun `Map · every field of a scenario is hashed, or has a reason not to be`() {
        val types = listOf(Scenario::class, Zone::class, Size::class, Vec2::class, Deck.Floor::class, Deck.Stair::class) + Shape::class.java.declaredClasses.map { it.kotlin }
        val fields = types.flatMap { type ->
            type.java.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.map { "${type.java.simpleName}.${it.name}" }
        }
        assertEquals(emptyList(), fields - hashed.keys - rebuilt.keys - leftOut.keys, "Hash these in Scenario.map, or say here why a save does not need them")
        assertEquals(emptySet(), hashed.keys + rebuilt.keys + leftOut.keys - fields.toSet(), "These are gone")
    }
}
