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

    /** Everything the trade screen can ask: what is offered, what each thing would cost him, and what there is. */
    private fun World.trades() = listOf(
        offeredItem(this)?.id, soldier.carriedWeight, units(), serials(), nextId,
        (ITEM_ROWS.map { it.id } + "intel" + "key").map { id -> listOf(1, 2, 5).map { roomFor(soldier, id, it) } },
    )

    @Test
    fun `Loot · a full load of 270 comes back the same from a copy and from the controls`() {
        val things = listOf(
            "pack3" to 1, "vest2" to 1, "helmet3" to 1, "ak" to 1, "ammo_9mm_ball" to 200, "ammo_7.62_ball" to 200, "ammo_5.56_ball" to 200,
            "claymore" to 2, "medkit" to 2, "radio" to 1, "bandage" to 5, "frag" to 1, "att_reddot" to 1, "cutter" to 1, "painkiller" to 3,
            "intel" to 1, "key" to 1, "decoy" to 1, "vest1" to 1, "stone" to 5,
        )
        val scenario = SCENARIOS.getValue("range")().copy(
            id = "full", foes = emptyList(),
            items = things.mapIndexed { index, (id, count) -> lying(3L + index, id, 0.02 * index, count) },
        )
        val presses = things.indices.filter { things[it].first !in listOf("decoy", "vest1") }.map { Input(take = 3L + it) } +
            DropPack("painkiller", 2).let { Input(dropPack = it) } + Input(take = 3L + things.indexOfFirst { it.first == "decoy" })
        val world = scenario.world(seed = 7)
        val log = InputLog("full", seed = 7)
        fun World.go(input: Input) {
            if (this === world) log.record(this, input)
            Rules.BASE.step(this, input)
        }
        for (press in presses) for (input in listOf(press, Input())) world.go(input)

        val soldier = world.soldier
        assertEquals(listOf(3, 270.0), listOf(soldier.pack, soldier.carriedWeight), "Full to the last tenth")
        assertEquals(ItemKind.entries.toSet() - ItemKind.WEAPON - ItemKind.AMMO, soldier.bag.map { itemRow(it.itemId)!!.kind }.toSet())
        assertEquals(listOf("painkiller" to 2), world.items.filter { it.held }.map { it.itemId to it.count })
        assertEquals(1, world.items.count { it.itemId == "ammo_5.56_ball" && it.count == 140 }, "A box he emptied in part")
        assertEquals(world.trades(), log.play(scenario, Rules.BASE).trades())
        assertEquals(world.fingerprint(), log.play(scenario, Rules.BASE).fingerprint())

        // What only play or another phase can bring about.
        soldier.vest = Armour(ArmourLevel.TWO, 0.5)
        soldier.gun!!.attachments = listOf("att_scope2", "att_foregrip")
        soldier[Slot.LONG1]!!.ammoType = "ap"
        val finger = Input(take = world.items.single { it.itemId == "vest1" }.id)
        world.lastControls = finger
        val copy = world.copy()
        val before = copy.fingerprint()
        val answers = copy.trades()
        assertEquals(world.trades(), answers)

        fun World.playOn(): List<String> = (0 until 300).map {
            val input = when {
                it == 0 -> finger
                it % 40 == 3 -> Input(dropPack = DropPack("medkit", 1))
                it % 40 == 9 -> Input(take = offeredItem(this)?.id)
                it % 40 == 20 -> Input(reload = true, drop = it > 200)
                else -> Input(mx = if (it % 80 < 40) 1.0 else -1.0)
            }
            Rules.BASE.step(this, input)
            fingerprint()
        }
        val played = world.playOn()
        assertEquals(before, copy.fingerprint(), "The copy did not move")
        assertEquals(answers, copy.trades())
        assertEquals(played, copy.playOn(), "Both go on in the same way")
        assertEquals(answers[2], copy.trades()[2], "Nothing was made or lost on the way")
    }
}
