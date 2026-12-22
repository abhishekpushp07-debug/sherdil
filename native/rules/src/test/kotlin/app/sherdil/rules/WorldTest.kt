package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class WorldTest {
    private val range = SCENARIOS.getValue("range")()

    @Test
    fun `World · the world builder places the scenario`() {
        val world = range.world(seed = 7)
        assertEquals(0, world.tick)
        assertEquals(Status.PLAYING, world.status)
        assertEquals(100.0, world.soldier.hp)
        assertEquals(range.soldier, world.soldier.pos)
        assertEquals(range.foes.map { it.id to it.pos }, world.foes.map { it.id to it.pos })
        assertEquals(range.cover.map { it.kind to it.shape }, world.cover.map { it.kind to it.shape })
        assertEquals(listOf(0.0, 250.0), world.cover.map { it.hp })
        assertEquals(range.items.map { it.itemId to it.count }, world.items.map { it.itemId to it.count })

        world.foes[0].pos = Vec2(1.0, 1.0)
        world.cover[1].hp = 1.0
        world.items.clear()
        assertEquals(SCENARIOS.getValue("range")(), range)
        assertEquals(250.0, range.world(seed = 7).cover[1].hp)
    }

    @Test
    fun `World · every foe kind has its table health`() {
        val table = Design.table("enemies").asJsonArray.associate { row ->
            row.asJsonObject.need("id").asString to row.asJsonObject.number("hp")
        }
        assertEquals(12, table.size)
        assertEquals(table, FoeKind.entries.associate { it.id to it.hp })
    }

    @Test
    fun `World · an invalid scenario is refused`() {
        assertFailsWith<IllegalArgumentException> { range.copy(soldier = Vec2(-1.0, 0.0)).world(seed = 7) }
        val soldierId = range.foes[0].copy(id = 0)
        assertFailsWith<IllegalArgumentException> { range.copy(foes = listOf(soldierId)).world(seed = 7) }
    }

    @Test
    fun `World · new ids are unique and repeatable`() {
        fun grow(): Pair<World, List<Long>> {
            val world = range.world(seed = 7)
            assertEquals(10, world.nextId, "Two guns follow the seven placed things")
            val ids = listOf(
                world.addFoe(FoeKind.BANDOOKCHI, Vec2(5.0, 5.0)),
                world.addItem("bandage", Vec2(6.0, 6.0), count = 2),
                world.addFoe(FoeKind.PEHREDAR, Vec2(7.0, 7.0)),
            )
            return world to ids
        }
        val (world, ids) = grow()
        val all = with(world) { listOf(soldier.id) + foes.map { it.id } + items.map { it.id } + cover.map { it.id } + Slot.entries.mapNotNull { soldier[it]?.serial } }
        assertEquals(all.size, all.toSet().size)
        assertEquals(listOf(10L, 11L, 12L), ids)
        assertEquals(ids, grow().second)

        world.foes.removeAll { it.id == 12L }
        assertEquals(13, world.addItem("bandage", Vec2(6.0, 6.0)))
    }
}
