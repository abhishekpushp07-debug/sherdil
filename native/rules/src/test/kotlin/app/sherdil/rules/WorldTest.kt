package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
    fun `World · every authored thing arrives and nothing is shared`() {
        val route = mutableListOf(Vec2(1.0, 1.0), Vec2(2.0, 1.0))
        val zones = mutableListOf(Zone(Shape.Box(1.0, 1.0, 3.0, 3.0), Surface.SNOW, ground = 12.0))
        val lamps = mutableListOf(Vec2(4.0, 4.0))
        val camp = Scenario(
            "camp", Size(40.0, 40.0), Vec2(30.0, 30.0),
            items = listOf(ScenarioItem(50, "bandage", Vec2(3.0, 5.0), count = 3)),
            foes = FoeKind.entries.mapIndexed { index, kind -> ScenarioFoe(index + 1L, kind, Vec2(index + 1.0, 9.0), Routine.Patrol(route)) },
            zones = zones,
            weather = Weather.FOG,
            lamps = lamps,
        )
        val world = camp.world(seed = 7)
        val patrol = Routine.Patrol(route.toList())
        assertEquals(FoeKind.entries.map { Triple(it, it.hp, patrol) }, world.foes.map { Triple(it.kind, it.hp, it.routine) })
        assertEquals(listOf(listOf(50L, "bandage", Vec2(3.0, 5.0), 3)), world.items.map { listOf(it.id, it.itemId, it.pos, it.count) })
        assertEquals("camp" to Weather.FOG, world.scenarioId to world.weather)

        val authored = zones.toList() to lamps.toList()
        listOf(route, zones, lamps).forEach { it.clear() }
        assertEquals(authored, world.zones to world.lamps)
        assertEquals(Surface.SNOW, world.terrain.surface(Vec2(2.0, 2.0)))
        assertEquals(patrol, world.foes[0].routine)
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
    fun `World · every foe kind leaves the gun of its table`() {
        val table = Design.table("enemies").asJsonArray.map { it.asJsonObject }.associate { row ->
            row.need("id").asString to (row["drop_weapon"] ?: row.need("weapon")).asString
        }
        assertEquals(table, FoeKind.entries.associate { it.id to it.drops.id })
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
        world.items.removeAll { it.id == 13L }
        assertEquals(14, world.addFoe(FoeKind.SARDAR, Vec2(7.0, 7.0)))

        val crowd = SCENARIOS.getValue("crowd")().world(seed = 7)
        val highest = with(crowd) { foes.map { it.id } + items.map { it.id } + cover.map { it.id } }.max()
        assertTrue(crowd.addFoe(FoeKind.SARDAR, Vec2(1.0, 1.0)) > highest)
        assertNull(crowd.problem(), "Cover without an authored id gets a fresh one")
    }
}
