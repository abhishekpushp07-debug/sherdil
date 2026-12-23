package app.sherdil.rules

import app.sherdil.rules.scenarios.loot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class LootReplayTest {
    private val rules = Rules.BASE

    /** The test player, who also puts something down every two seconds. */
    private fun looter(): Pilot {
        val pilot = lootPilot
        return { world ->
            val stack = world.soldier.bag.lastOrNull()
            val drop = if (stack != null && world.tick % 60 == 0L) DropPack(stack.itemId, 1) else null
            pilot(world).copy(dropPack = drop)
        }
    }

    @Test
    fun `Loot · pickups replay to the same fingerprint`() {
        for (seed in 1L..3) {
            val world = loot().world(seed)
            val log = InputLog("loot", seed)
            val pilot = looter()
            var half: World? = null
            val seen = mutableSetOf<String>()
            repeat(900) {
                if (it == 450) half = world.copy()
                val input = pilot(world)
                log.record(world, input)
                rules.step(world, input)
                world.events.mapTo(seen) { event -> event::class.simpleName.orEmpty() }
            }
            assertTrue(seen.containsAll(listOf("Picked", "Dropped")), "$seen")
            assertEquals(world.fingerprint(), log.play(loot(), rules).fingerprint(), "Seed $seed from the start")

            val second = checkNotNull(half)
            val script = script(*log.entries.toTypedArray())
            while (second.tick < log.end) rules.step(second, script(second))
            assertEquals(world.fingerprint(), second.fingerprint(), "Seed $seed from a copy in the middle")

            val without = log.entries.map { (tick, input) -> tick to input.copy(dropPack = null) }
            assertNotEquals(world.fingerprint(), InputLog("loot", seed, without, log.end).play(loot(), rules).fingerprint(), "The log keeps what he puts down")
        }
    }

    @Test
    fun `Loot · one difference in his things or on the ground changes the fingerprint`() {
        fun world(change: World.() -> Unit = {}) = loot().world(seed = 1).also {
            it.soldier.pack = 1
            it.soldier.vest = Armour(ArmourLevel.TWO, 100.0)
            it.soldier.helmet = Armour(ArmourLevel.TWO, 100.0)
            it.soldier.bag += listOf(Stack("bandage", 2), Stack("frag", 1))
            it.addItem("vest1", Vec2(20.0, 8.0), left = 50.0)
            it.addItem("ak", Vec2(22.0, 8.0), gun = it.newGun(Weapon.AK))
            it.change()
        }
        fun World.replace(index: Int, make: (Item) -> Item) { items[index] = make(items[index]) }
        fun World.gun() = checkNotNull(items.last().gun)
        val changes = mapOf<String, World.() -> Unit>(
            "place" to { items[0].pos = Vec2(7.5, 6.1) },
            "count" to { items[3].count-- },
            "held" to { items[0].held = true },
            "what lies there" to { replace(0) { Item(it.id, "pack2", it.pos, it.count) } },
            "wear on the ground" to { replace(30) { Item(it.id, it.itemId, it.pos, it.count, left = 49.0) } },
            "one thing less" to { items.removeAt(5) },
            "order on the ground" to { items.add(items.removeAt(0)) },
            "rounds in a gun" to { gun().rounds-- },
            "special rounds" to { gun().ammoType = "ap" },
            "attachments" to { gun().attachments = listOf("att_reddot") },
            "bag count" to { soldier.bag[0].count-- },
            "bag thing" to { soldier.bag[1] = Stack("smoke", 1) },
            "bag order" to { soldier.bag.reverse() },
            "pack" to { soldier.pack = 2 },
            "vest wear" to { soldier.vest = Armour(ArmourLevel.TWO, 99.0) },
            "vest level" to { soldier.vest = Armour(ArmourLevel.THREE, 100.0) },
            "helmet" to { soldier.helmet = null },
            "reserve" to { soldier.ammo.add(Calibre.MM9, 1) },
            "last drop" to { lastControls = Input(dropPack = DropPack("frag", 1)) },
        )
        val prints = changes.mapValues { (_, change) -> world(change).fingerprint() } + ("nothing" to world().fingerprint())
        assertEquals(prints.size, prints.values.toSet().size, prints.entries.groupBy({ it.value }, { it.key }).values.filter { it.size > 1 }.toString())
    }

    @Test
    fun `Loot · two runs agree on every tick`() {
        val worlds = listOf(loot().world(seed = 1), loot().world(seed = 1))
            repeat(900) {
            for (world in worlds) rules.step(world, lootPilot(world))
            assertEquals(worlds[0].fingerprint(), worlds[1].fingerprint(), "tick ${worlds[0].tick}")
        }
    }

    @Test
    fun `State · a copy remembers which buttons are down`() {
        val world = loot().world(seed = 1)
        val near = world.addItem("bandage", world.soldier.pos)
        rules.step(world, Input(take = near + 1))
        val copy = world.copy()
        for (each in listOf(world, copy)) rules.step(each, Input(take = near))
        assertEquals(listOf(0, 0), listOf(world, copy).map { it.soldier.bag.size }, "A press that was held is no new press")
    }
}
