package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LootTest {
    @Test
    fun `Loot · every design item has a row`() {
        val design = Design.table("items").asJsonArray.map { it.asJsonObject }.map { row ->
            val words = listOf("id", "kind", "tier").map { row.need(it).asString }
            words to listOf(row.number("weight"), row.number("stack"))
        }
        assertEquals(77, design.size)
        assertEquals(design, ITEM_ROWS.map { listOf(it.id, it.kind.id, it.tier.id) to listOf(it.weight, it.stack.toDouble()) })
        for (row in ITEM_ROWS) assertEquals(row, itemRow(row.id), "${row.id} is found by its id")
    }

    @Test
    fun `Loot · papers and keys weigh nothing and a wrong id has no row`() {
        for ((id, kind) in listOf("intel" to ItemKind.INTEL, "key" to ItemKind.KEY)) {
            val row = itemRow(id)
            assertEquals(listOf(kind, 0.0, Tier.AAM, 1), listOf(row?.kind, row?.weight, row?.tier, row?.stack))
        }
        for (id in listOf("banana", "", "Bandage", "ammo_5.56", "ammo_9mm_ap")) assertNull(itemRow(id), id)
    }

    @Test
    fun `Loot · every round knows its calibre and nothing else has one`() {
        for (row in ITEM_ROWS) {
            assertEquals(row.id.takeIf { row.kind == ItemKind.AMMO }?.split("_")?.get(1), row.calibre?.id, row.id)
        }
    }

    private val range = SCENARIOS.getValue("range")()

    private fun problems(vararg items: ScenarioItem) = range.copy(items = items.toList()).problems()

    @Test
    fun `Loot · a scenario with an unknown item is refused`() {
        val here = Vec2(31.0, 110.0)
        assertEquals(emptyList(), range.problems())
        assertEquals(
            listOf("Item 3 has the unknown id banana", "Item 4 needs a count of 1 or more"),
            problems(ScenarioItem(3, "banana", here), ScenarioItem(4, "bandage", here, count = 0)),
        )
        assertEquals(1, problems(ScenarioItem(3, "bandage", here, count = -1)).size)
        assertEquals(emptyList(), problems(ScenarioItem(3, "intel", here), ScenarioItem(4, "ammo_5.56_ball", here, count = 200)))
    }

    @Test
    fun `Loot · one scenario item is never two guns`() {
        val here = Vec2(31.0, 110.0)
        assertEquals(emptyList(), problems(ScenarioItem(3, "ak", here)))
        assertEquals(listOf("Item 3 is a weapon, so its count must be 1"), problems(ScenarioItem(3, "ak", here, count = 2)))
    }

    private val rules = Rules.BASE

    /** The range without its foes, and with only these things on the ground. The soldier stands at 30, 110. */
    private fun world(vararg items: ScenarioItem) = range.copy(items = items.toList(), foes = emptyList()).world(seed = 7)

    private fun lying(id: Long, itemId: String, metresEast: Double, count: Int = 1) =
        ScenarioItem(id, itemId, Vec2(30.0 + metresEast, 110.0), count)

    private fun World.ground() = items.map { Triple(it.id, it.itemId, it.count) }

    private fun World.stacks() = soldier.bag.map { it.itemId to it.count }

    private fun World.picked() = events.filterIsInstance<Event.Picked>()

    @Test
    fun `Loot · a take reaches 2 metres`() {
        val world = world(lying(3, "bandage", 1.9), lying(4, "bandage", 2.1))
        rules.step(world, Input(take = 3))
        assertEquals(listOf("bandage" to 1), world.stacks())
        assertEquals(listOf(Event.Picked("bandage", 1)), world.picked())
        rules.step(world, Input())
        rules.step(world, Input(take = 4))
        assertEquals(listOf(Triple(4L, "bandage", 1)), world.ground())
        assertEquals(emptyList(), world.picked())
    }

    @Test
    fun `Loot · exactly 2 metres is in reach and a broken place is not`() {
        fun taken(at: Vec2): Boolean {
            val world = world(lying(3, "bandage", 1.0), lying(4, "ak", 1.0))
            for (item in world.items) item.pos = at
            rules.step(world, Input(take = 3))
            rules.step(world, Input())
            rules.step(world, Input(take = 4))
            assertTrue(world.items.size in listOf(0, 2), "A gun and a bandage have the same reach")
            return world.items.isEmpty()
        }
        assertEquals(listOf(true, false, false), listOf(Vec2(32.0, 110.0), Vec2(32.01, 110.0), Vec2(Double.NaN, 110.0)).map(::taken))
    }

    @Test
    fun `Loot · a take puts rounds in the reserve and leaves the rest lying`() {
        val world = world(lying(3, "ammo_5.56_ap", 1.5, count = 100))
        rules.step(world, Input(take = 3))
        assertEquals(134, world.soldier.ammo[Calibre.MM556], "44 rounds of 0.5 go into the 22.2 points that were free")
        assertEquals(listOf(Triple(3L, "ammo_5.56_ap", 56)), world.ground())
        assertEquals(Vec2(31.5, 110.0), world.items.single().pos)
        assertEquals(listOf(Event.Picked("ammo_5.56_ap", 44)), world.picked())
    }

    @Test
    fun `Loot · one press takes one thing and the next needs a release`() {
        val world = world(lying(3, "bandage", 0.5), lying(4, "frag", 0.6), lying(5, "ak", 0.7), lying(6, "smg", 0.8))
        for (id in listOf(3L, 3L, 4L, 5L, 6L)) rules.step(world, Input(take = id))
        assertEquals(listOf(4L, 5L, 6L), world.items.map { it.id }, "The button slid to a neighbour")
        rules.step(world, Input())
        rules.step(world, Input(take = 5))
        rules.step(world, Input(take = 6))
        assertEquals(listOf(4L, 6L), world.items.map { it.id })
        rules.step(world, Input())
        rules.step(world, Input(take = 4))
        assertEquals(listOf("bandage" to 1, "frag" to 1), world.stacks())
    }

    @Test
    fun `Loot · a held press that was refused is not tried again`() {
        val world = world(lying(3, "medkit", 0.5))
        world.soldier.bag += Stack("dhaal", 1)
        rules.step(world, Input(take = 3))
        assertEquals(listOf(Event.PackRefused("medkit", Refusal.HEAVY)), world.events.filterIsInstance<Event.PackRefused>())
        world.soldier.bag.clear()
        repeat(5) { rules.step(world, Input(take = 3)) }
        assertEquals(emptyList(), world.stacks())
    }

    @Test
    fun `Loot · a wrong id, a dead hand and a worn thing move nothing into the bag`() {
        val things = arrayOf(lying(3, "bandage", 0.5), lying(4, "vest1", 0.5), lying(5, "helmet1", 0.5), lying(6, "pack1", 0.5), lying(7, "khukri", 0.5))
        for (id in listOf(-1L, 0L, 4L, 5L, 6L, 7L, 999L, Long.MAX_VALUE)) {
            val world = world(*things)
            rules.step(world, Input(take = id))
            assertEquals(emptyList(), world.stacks(), "$id")
        }
        val dead = world(*things)
        rules.with(Stage.DAMAGE) { it.soldier.hp = 0.0 }.step(dead, Input(take = 3))
        assertEquals(5, dead.items.size)
    }
}
