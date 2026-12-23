package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Whatever the player does with loot, nothing is made or lost. */
class UnitsTest {
    private fun world(vararg items: ScenarioItem) =
        SCENARIOS.getValue("range")().copy(items = items.toList(), foes = emptyList()).world(seed = 7)

    private fun lying(id: Long, itemId: String, east: Double, count: Int = 1) = ScenarioItem(id, itemId, Vec2(30.0 + east, 110.0), count)

    /** Counted here on purpose, without the sums of the game. */
    private fun World.units(): Map<String, Int> {
        val all = mutableListOf<Pair<String, Int>>()
        for (it in items) {
            assertTrue(it.count > 0, "An empty pile lies about")
            all += (if (it.itemId.startsWith("ammo_")) it.itemId.split("_")[1] else it.itemId) to it.count
            it.gun?.let { gun -> all += gun.weapon.calibre!!.id to gun.rounds }
        }
        if (soldier.pack > 0) all += "pack${soldier.pack}" to 1
        soldier.vest?.let { all += "vest${it.level.ordinal + 1}" to 1 }
        soldier.helmet?.let { all += "helmet${it.level.ordinal + 1}" to 1 }
        for (it in soldier.bag) all += it.itemId to it.count
        for (it in Calibre.entries) all += it.id to soldier.ammo[it]
        for (slot in Slot.entries) soldier[slot]?.let { all += listOf(it.weapon.id to 1, it.weapon.calibre!!.id to it.rounds) }
        return all.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }.filterValues { it > 0 }.toSortedMap()
    }

    private fun World.serials() = items.mapNotNull { it.gun?.serial } + Slot.entries.mapNotNull { soldier[it]?.serial }

    @Test
    fun `Loot · no unit appears or vanishes in 40 random runs`() {
        val ids = listOf("ak", "smg", "pistol", "ammo_5.56_ap", "ammo_9mm_ball", "ammo_7.62_ball", "medkit", "bandage", "stone", "intel", "dhaal", "frag", "vest1", "vest3", "helmet2", "pack1", "pack2")
        var moved = 0
        for (seed in 1L..40) {
            val world = world(*ids.mapIndexed { i, id -> lying(3L + i, id, i * 0.15, if (id.startsWith("ammo")) 90 else if (id == "stone") 120 else 1) }.toTypedArray())
            val start = world.units()
            val serials = world.serials().sorted()
            val rng = Rng(seed)
            repeat(200) {
                val target = world.items.getOrNull((rng.next() * world.items.size).toInt())?.id
                Rules.BASE.step(world, Input(
                    take = if (rng.next() < 0.3) null else if (rng.next() < 0.1) world.nextId else target,
                    dropPack = if (rng.next() < 0.7) null else DropPack(rng.pick(ids + "ammo_5.56_ball"), rng.below(40) - 3),
                    mx = rng.between(-1.0, 1.0), drop = rng.next() < 0.2, reload = rng.next() < 0.3, swap = if (rng.next() < 0.1) Slot.entries[(rng.next() * 4).toInt()] else null,
                ))
                assertEquals(start, world.units(), "seed $seed tick ${world.tick}")
                assertEquals(serials, world.serials().sorted())
                assertTrue(world.soldier.carriedWeight <= packCapacity(world.soldier.pack))
                assertNull(world.problem())
                moved += world.events.count { it is Event.Picked }
            }
        }
        assertTrue(moved > 100, "only $moved")
    }

    @Test
    fun `Loot · full loot story in one run`() {
        for (load in listOf(90, 110)) {
            val world = world(
                lying(3, "bandage", 0.5, 3), lying(4, "ammo_5.56_ball", 4.0, 40), lying(5, "ak", 6.0), lying(6, "smg", 6.5),
            )
            val soldier = world.soldier
            soldier.ammo.take(Calibre.MM556, 150)
            soldier.ammo.add(Calibre.MM556, load)
            val start = world.units()
            val serials = world.serials().sorted()
            val story = mutableListOf<Event>()
            var walkedOver = 0
            fun step(input: Input) {
                Rules.BASE.step(world, input)
                val news = world.events.filter { it is Event.Picked || it is Event.Dropped || it is Event.PackRefused }
                story += news
                if (input.take == null) walkedOver += news.filterIsInstance<Event.Picked>().sumOf { it.count }
                assertEquals(start, world.units(), "Tick ${world.tick}, $input")
                assertEquals(serials, world.serials().sorted(), "Tick ${world.tick}")
                assertNull(world.problem())
            }

            step(Input(take = 3))
            repeat(43) { step(Input(mx = 1.0)) }
            step(Input(take = 5))
            step(Input())
            val rifle = soldier.gun?.serial
            step(Input(take = 6))
            step(Input())
            val carbine = checkNotNull(soldier.gun)
            assertEquals(Weapon.SMG, carbine.weapon)
            step(Input(drop = true))
            step(Input())
            val dropped = world.items.single { it.gun === carbine }
            step(Input(take = dropped.id))

            // Three bandages weigh 6 of his 75 points and 26 rounds of 9mm weigh 7.8, so 122 rounds of 5.56 fit.
            val fits = minOf(40, 122 - load)
            assertEquals(
                listOf(
                    Event.Picked("bandage", 3), Event.Picked("ammo_5.56_ball", fits), Event.Picked("ak", 1), Event.Dropped("insas", 1),
                    Event.Picked("smg", 1), Event.Dropped("smg", 1), Event.Picked("smg", 1),
                ),
                story,
            )
            assertEquals(fits, walkedOver, "Only the rounds came without a press")
            assertEquals(40 - fits, world.items.single { it.id == 4L }.count)
            assertEquals(listOf(carbine.serial, Weapon.AK), listOf(soldier[Slot.LONG0]?.serial, soldier[Slot.LONG1]?.weapon))
            assertEquals(rifle, world.items.single { it.itemId == "insas" }.gun?.serial)
        }
    }
}
