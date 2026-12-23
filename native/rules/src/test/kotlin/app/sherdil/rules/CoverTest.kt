package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals

class CoverTest {
    private val table = Design.table("cover").asJsonObject

    @Test
    fun `Cover · 15 kinds match the table`() {
        val authored = table.need("kinds").asJsonArray.map { it.asJsonObject }.associate {
            it.need("id").asString to Triple(it.need("height").asString, it.need("material").asString, it.number("hp"))
        }
        assertEquals(15, authored.size)
        assertEquals(15, CoverKind.entries.size)
        assertEquals(authored, CoverKind.entries.associate { it.id to Triple(it.height.name.lowercase(), it.material.name.lowercase(), it.hp) })
    }

    @Test
    fun `Cover · penetration follows the material table`() {
        val authored = table.need("materials").asJsonObject.entrySet().associate { (name, stops) -> name to stops.asInt }
        assertEquals(authored.keys, CoverMaterial.entries.map { it.name.lowercase() }.toSet())
        // Weapons reach class 3, and armour-piercing rounds one more.
        for (material in CoverMaterial.entries) for (penetration in 0..4) {
            val wanted = penetration >= authored.getValue(material.name.lowercase())
            assertEquals(wanted, material.lets(penetration), "$material against class $penetration")
        }
    }

    @Test
    fun `Cover · a crate breaks, a stone wall does not`() {
        val kinds = listOf(CoverKind.STONE_WALL_LOW, CoverKind.CRATE, CoverKind.LOG_PILE, CoverKind.CRATE, CoverKind.TREE)
        val world = Scenario(
            "yard", Size(40.0, 40.0), Vec2(5.0, 5.0),
            cover = kinds.mapIndexed { index, kind -> ScenarioCover(kind, Shape.Box(10.0 + index * 3, 20.0, 2.0, 1.0), id = index + 1L) },
        ).world(seed = 7)
        fun left() = world.cover.map { it.id to it.hp }
        val whole = left()

        for (amount in listOf(0.0, -60.0, Double.NaN, Double.POSITIVE_INFINITY)) damageCover(world, 2, amount)
        // Rounds pass through a tree, but it never falls.
        for (id in listOf(1L, 5L, 100L)) damageCover(world, id, 500.0)
        assertEquals(whole, left())

        // Half a point of health still holds the piece together.
        damageCover(world, 4, 119.5)
        assertEquals(0.5, world.cover[3].hp)
        damageCover(world, 2, 60.0)
        assertEquals(listOf(1L to 0.0, 2L to 60.0, 3L to 200.0, 4L to 0.5, 5L to 0.0), left())
        assertEquals(emptyList(), world.events)
        repeat(2) { damageCover(world, 2, 60.0) }
        assertEquals(listOf(1L to 0.0, 3L to 200.0, 4L to 0.5, 5L to 0.0), left())
        assertEquals(listOf<Event>(Event.CoverBroken(2)), world.events)
        damageCover(world, 4, 1e9)
        assertEquals(listOf(1L, 3L, 5L), world.cover.map { it.id })
        assertEquals(listOf<Event>(Event.CoverBroken(2), Event.CoverBroken(4)), world.events)
    }
}
