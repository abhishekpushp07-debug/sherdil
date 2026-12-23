package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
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
    fun `Loot · one scenario item is never two guns or two things to wear`() {
        val here = Vec2(31.0, 110.0)
        assertEquals(emptyList(), problems(ScenarioItem(3, "ak", here)))
        assertEquals(listOf("Item 3 is one piece, so its count must be 1"), problems(ScenarioItem(3, "ak", here, count = 2)))
        for (id in listOf("vest1", "helmet3", "pack2")) assertEquals(1, problems(ScenarioItem(3, id, here, count = 2)).size, id)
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

    @Test
    fun `Loot · nearest item in reach is offered`() {
        val world = world(lying(3, "bandage", 1.5), lying(4, "bandage", 0.8), lying(5, "bandage", 2.5))
        assertEquals(4L, offeredItem(world)?.id)
        world.items.removeAll { it.id != 5L }
        assertNull(offeredItem(world))
        world.items.single().pos = Vec2(32.0, 110.0)
        assertEquals(5L, offeredItem(world)?.id, "Exactly 2 metres is in reach")
        world.items.single().pos = Vec2(Double.NaN, 110.0)
        assertNull(offeredItem(world))
    }

    @Test
    fun `Loot · rounds that walking over would take are not offered`() {
        fun offer(itemId: String, metres: Double, change: Soldier.() -> Unit = {}) =
            world(lying(3, itemId, metres), lying(4, "bandage", 1.9)).also { it.soldier.change() }.let(::offeredItem)?.itemId
        assertEquals("bandage", offer("ammo_5.56_ball", 0.5))
        assertEquals("bandage", offer("ammo_5.56_ap", 1.5), "He only has to walk one step further")
        assertEquals("bandage", offer("ammo_5.56_ball", 0.5) { hand = Slot.KHUKRI }, "The gun on his back counts")
        assertEquals("bandage", offer("ammo_9mm_ball", 0.5))
        assertEquals("ammo_5.56_ball", offer("ammo_5.56_ball", 0.5) { pack = 3; ammo.add(Calibre.MM556, 60) }, "At the carry limit")
        assertEquals("ammo_5.56_ball", offer("ammo_5.56_ball", 0.5) { bag += Stack("medkit", 2) }, "Too heavy")
        assertEquals("ammo_7.62_ball", offer("ammo_7.62_ball", 0.5), "No gun of his fires it")
        assertEquals("ammo_9mm_ball", offer("ammo_9mm_ball", 0.5) { this[Slot.SIDE] = null })
    }

    @Test
    fun `Loot · equal distance goes to the lowest id and the offer changes nothing`() {
        val world = world(lying(9, "frag", 1.0), lying(3, "smoke", -1.0), lying(5, "bandage", 1.0))
        val before = world.fingerprint()
        assertEquals(3L, offeredItem(world)?.id)
        world.items.reverse()
        assertEquals(3L, offeredItem(world)?.id)
        world.items.reverse()
        assertEquals(before, world.fingerprint())
    }

    @Test
    fun `Loot · guns and gear are offered, a khukri never, and a dead man nothing`() {
        for (id in listOf("ak", "pistol", "vest1", "helmet3", "pack2", "intel", "key")) assertEquals(id, offeredItem(world(lying(3, id, 1.0)))?.itemId)
        val world = world(lying(3, "khukri", 0.5), lying(4, "bandage", 1.0))
        assertEquals("bandage", offeredItem(world)?.itemId)
        world.soldier.hp = 0.0
        assertNull(offeredItem(world))
    }

    @Test
    fun `Loot · a scenario gun comes loaded`() {
        for (weapon in Weapon.entries - Weapon.KHUKRI) {
            val world = world(lying(3, weapon.id, 1.0), lying(4, weapon.id, 9.0))
            for (slot in listOf(Slot.LONG0, Slot.SIDE)) world.soldier[slot] = null
            rules.step(world, Input(take = 3))
            val gun = Slot.entries.firstNotNullOf { world.soldier[it] }
            assertEquals(listOf(weapon, weapon.magazine, weapon.firstMode), listOf(gun.weapon, gun.rounds, gun.mode), weapon.id)
            assertEquals(listOf(0.0, 0.0), listOf(gun.bloom, gun.cooldown), "${weapon.id} is ready to fire")
            assertEquals(2, setOf(gun.serial, world.items.single().gun?.serial).size, "Two guns of one model are two guns")
            assertTrue(gun.serial !in listOf(0L, 3L, 4L))
        }
        assertEquals(1, world(lying(3, "khukri", 1.0)).items.count { it.gun == null }, "A blade is no gun")
    }

    private fun World.trades() = events.filter { it is Event.Dropped || it is Event.Picked }

    @Test
    fun `Loot · a swap keeps the dropped gun whole`() {
        val world = world(lying(3, "ak", 1.5), lying(4, "smg", 9.0))
        val insas = world.soldier.gun!!.apply { rounds = 12; ammoType = "ap"; attachments = listOf("att_reddot"); mode = FireMode.SINGLE }
        world.soldier[Slot.LONG1] = world.newGun(Weapon.DMR)
        rules.step(world, Input(take = 3))
        assertEquals(Weapon.AK, world.soldier.gun?.weapon)
        val dropped = world.items.single { it.itemId == "insas" }
        assertEquals(world.soldier.pos to 1, dropped.pos to dropped.count, "At his feet, not where the other gun lay")
        fun whole(gun: Gun?) = listOf(gun?.serial, gun?.rounds, gun?.ammoType, gun?.attachments, gun?.mode)
        val before = listOf(insas.serial, 12, "ap", listOf("att_reddot"), FireMode.SINGLE)
        assertEquals(before, whole(dropped.gun))
        assertEquals(listOf(Event.Dropped("insas", 1), Event.Picked("ak", 1)), world.trades())

        rules.step(world, Input())
        rules.step(world, Input(take = dropped.id))
        assertEquals(before, whole(world.soldier.gun), "A second tap takes it back unchanged")
        assertEquals(listOf(Event.Dropped("ak", 1), Event.Picked("insas", 1)), world.trades())
    }

    @Test
    fun `Loot · an empty place takes a gun and nothing is dropped`() {
        val world = world(lying(3, "ak", 1.5))
        rules.step(world, Input(take = 3))
        assertEquals(listOf<Event>(Event.Picked("ak", 1)), world.trades())
        rules.step(world, Input(drop = true))
        assertEquals(listOf<Event>(Event.Dropped("insas", 1)), world.trades())
        assertEquals(world.soldier.pos, world.items.single().pos)
    }

    @Test
    fun `Loot · with the pistol in hand the first long gun makes room`() {
        val world = world(lying(3, "ak", 1.5))
        world.soldier[Slot.LONG1] = world.newGun(Weapon.DMR)
        world.soldier.hand = Slot.SIDE
        rules.step(world, Input(take = 3))
        assertEquals(listOf(Weapon.AK, Weapon.DMR, Weapon.PISTOL), listOf(Slot.LONG0, Slot.LONG1, Slot.SIDE).map { world.soldier[it]?.weapon })
        assertEquals("insas", world.items.single().itemId)
    }

    @Test
    fun `Loot · a belt reload past its middle keeps the gun in his hands`() {
        fun taken(stage: ReloadStage, ticksLeft: Int): World {
            val world = world(lying(3, "ak", 1.5))
            world.soldier[Slot.LONG0] = world.newGun(Weapon.LMG, rounds = 10)
            world.soldier[Slot.LONG1] = world.newGun(Weapon.DMR)
            world.soldier.ammo.add(Calibre.MM762, 100)
            world.soldier.action = Action.Reload(world.soldier.gun!!.serial, stage, ticksLeft)
            rules.step(world, Input(take = 3))
            assertEquals(100, world.soldier.ammo[Calibre.MM762])
            return world
        }
        val late = taken(ReloadStage.MID, 60)
        assertEquals(Weapon.LMG to listOf("ak"), late.soldier.gun?.weapon to late.items.map { it.itemId })
        assertEquals(emptyList(), late.trades())
        assertEquals(59, (late.soldier.action as? Action.Reload)?.ticksLeft)

        val early = taken(ReloadStage.START, 150)
        assertEquals(Weapon.AK to null, early.soldier.gun?.weapon to early.soldier.action)
        assertEquals(listOf(Event.Dropped("lmg", 1), Event.Picked("ak", 1)), early.trades())
        assertEquals(10, early.items.single().gun?.rounds)
    }


    @Test
    fun `Loot · a bigger pack takes more`() {
        for ((pack, left) in listOf(0 to 1, 1 to 0)) {
            val world = world(lying(3, "dhaal", 0.5))
            world.soldier.pack = pack
            rules.step(world, Input(take = 3))
            assertEquals(left, world.items.size, "Pack $pack")
        }
    }

    @Test
    fun `Loot · a weapon he cannot take now stays on the ground`() {
        val world = world(lying(3, "ak", 0.5), lying(4, "khukri", 0.5))
        val before = world.ground()
        world.soldier.action = Action.Swap(Slot.SIDE, 20)
        rules.step(world, Input(take = 3))
        rules.step(world, Input())
        rules.step(world, Input(take = 4))
        assertEquals(before, world.ground())
    }

    @Test
    fun `Loot · a dead man takes no gun`() {
        val world = world(lying(3, "ak", 0.5))
        rules.with(Stage.INPUT) { it.soldier.hp = 0.0 }.step(world, Input(take = 3))
        assertEquals(listOf(3L), world.items.map { it.id })
    }

    private fun World.pieces() = items.map { it.itemId to it.left }

    @Test
    fun `Loot · worn gear swaps and keeps durability`() {
        val world = world(lying(3, "vest3", 1.5), lying(4, "helmet2", 1.0))
        world.soldier.vest = Armour(ArmourLevel.ONE, 40.0)
        rules.step(world, Input(take = 3))
        assertEquals(Armour(ArmourLevel.THREE, 240.0), world.soldier.vest)
        assertEquals(listOf("helmet2" to null, "vest1" to 40.0), world.pieces())
        assertEquals(world.soldier.pos, world.items.last().pos, "At his feet")
        assertEquals(listOf(Event.Dropped("vest1", 1), Event.Picked("vest3", 1)), world.trades())
        val old = world.items.last().id
        rules.step(world, Input())
        rules.step(world, Input(take = 4))
        assertEquals(ArmourLevel.TWO.newHelmet(), world.soldier.helmet)
        assertEquals(Armour(ArmourLevel.THREE, 240.0), world.soldier.vest, "A helmet leaves the vest alone")
        assertEquals(listOf(Event.Picked("helmet2", 1)), world.trades(), "He wore no helmet, so none falls")
        rules.step(world, Input())
        rules.step(world, Input(take = old))
        assertEquals(Armour(ArmourLevel.ONE, 40.0), world.soldier.vest, "Taken back as worn as it was")
        assertEquals(listOf("vest3" to 240.0), world.pieces())
    }

    @Test
    fun `Loot · the same level can be swapped and a worn out piece is not new`() {
        val world = world()
        world.soldier.helmet = Armour(ArmourLevel.TWO, 10.0)
        world.soldier.bag += Stack("dhaal", 2)
        val better = world.addItem("helmet2", world.soldier.pos, left = 90.0)
        repeat(5) { rules.step(world, Input(take = better)) }
        assertEquals(Armour(ArmourLevel.TWO, 90.0), world.soldier.helmet, "A full pack does not matter, and one press swaps once")
        assertEquals(listOf("helmet2" to 10.0), world.pieces())
        val broken = world.addItem("vest3", world.soldier.pos, left = 1.0)
        rules.step(world, Input())
        rules.step(world, Input(take = broken))
        assertEquals(Armour(ArmourLevel.THREE, 1.0), world.soldier.vest)
        assertEquals(listOf("dhaal" to 2), world.stacks())
    }

    @Test
    fun `State · the durability of a piece on the ground is copied and fingerprinted`() {
        fun print(left: Double?) = world().also { it.addItem("vest1", Vec2(1.0, 1.0), left = left) }.let { it.fingerprint() to it.copy().fingerprint() }
        val prints = listOf(null, 0.0, 40.0).map(::print)
        assertEquals(3, prints.toSet().size)
        for ((original, copy) in prints) assertEquals(original, copy)
    }

    @Test
    fun `Loot · walking over carried ammo takes it`() {
        for (free in listOf(null, 5)) {
            val world = world(lying(3, "ammo_5.56_ball", 4.0, count = 30))
            // 45 points of rounds and this load leave exactly 5.
            world.soldier.ammo.take(Calibre.MM9, 26)
            if (free != null) world.soldier.bag += listOf(Stack("frag", 4), Stack("frag", 1))
            var reachedAt: Long? = null
            while (world.tick < 90 && world.soldier.ammo[Calibre.MM556] == 90) {
                rules.step(world, Input(mx = 1.0))
                if (reachedAt == null && distance(world.soldier.pos, Vec2(34.0, 110.0)) <= 1.0) reachedAt = world.tick
            }
            assertTrue(world.tick - reachedAt!! < 9, "Later than 9 ticks")
            val taken = if (free == null) 30 else 10
            assertEquals(90 + taken, world.soldier.ammo[Calibre.MM556])
            assertEquals(listOf(Event.Picked("ammo_5.56_ball", taken)), world.picked())
            assertEquals(if (free == null) emptyList() else listOf(Triple(3L, "ammo_5.56_ball", 20)), world.ground())
            repeat(60) {
                rules.step(world, Input())
                assertEquals(emptyList(), world.events.filterIsInstance<Event.PackRefused>(), "Walking never complains")
            }
        }
    }

    @Test
    fun `Loot · two piles underfoot share the room, and only within 1 metre`() {
        val world = world(lying(3, "ammo_5.56_ap", 1.0, 40), lying(4, "ammo_9mm_ball", -0.5, 10), lying(5, "ammo_5.56_ball", 0.2, 40), lying(6, "ammo_5.56_ball", 1.01, 9))
        world.soldier.pack = 1
        rules.step(world, Input())
        assertEquals(listOf(Triple(5L, "ammo_5.56_ball", 20), Triple(6L, "ammo_5.56_ball", 9)), world.ground())
        assertEquals(listOf(150, 36), listOf(Calibre.MM556, Calibre.MM9).map { world.soldier.ammo[it] })
    }

    @Test
    fun `Loot · a press on rounds underfoot takes them once and a dead man takes none`() {
        val world = world(lying(3, "ammo_5.56_ball", 0.5, 30))
        rules.step(world, Input(take = 3))
        assertEquals(listOf(Event.Picked("ammo_5.56_ball", 30)), world.picked())
        assertEquals(120, world.soldier.ammo[Calibre.MM556])
        val dead = world(lying(3, "ammo_5.56_ball", 0.5, 30))
        rules.with(Stage.DAMAGE) { it.soldier.hp = 0.0 }.step(dead, Input())
        assertEquals(1, dead.items.size)
    }

    @Test
    fun `Loot · nothing else is ever auto taken`() {
        val ids = ITEM_ROWS.map { it.id } + "intel" + "key"
        val world = world(*ids.mapIndexed { index, id -> lying(3L + index, id, 0.0) }.toTypedArray())
        with(world.soldier) {
            this[Slot.SIDE] = null
            hand = Slot.KHUKRI
            pack = 3
            for (calibre in Calibre.entries) ammo.take(calibre, ammo[calibre])
        }
        repeat(30) { rules.step(world, Input(mx = if (it % 10 < 5) 0.3 else -0.3)) }
        val carried = ids.filter { itemRow(it)?.calibre == Calibre.MM556 }
        assertEquals(3, carried.size)
        assertEquals(ids - carried.toSet(), world.items.map { it.itemId })
        assertEquals(3, world.soldier.ammo[Calibre.MM556])
        assertEquals(emptyList(), world.stacks())
    }

    private fun drop(itemId: String, count: Int) = Input(dropPack = DropPack(itemId, count))

    @Test
    fun `Loot · a dropped item can be taken again`() {
        val world = world()
        rules.step(world, drop("ammo_5.56_ball", 30))
        assertEquals(listOf(Event.Dropped("ammo_5.56_ball", 30)), world.trades())
        repeat(60) { rules.step(world, Input()) }
        assertEquals(60 to 30, world.soldier.ammo[Calibre.MM556] to world.items.single().count, "They stay where he put them")
        assertEquals("ammo_5.56_ball", offeredItem(world)?.itemId, "Walking would not take them, so the button offers them")
        while (world.soldier.pos.x < 32.0) rules.step(world, Input(mx = 1.0))
        while (world.soldier.pos.x > 30.5) rules.step(world, Input(mx = -1.0))
        assertEquals(90 to 0, world.soldier.ammo[Calibre.MM556] to world.items.size)
    }

    @Test
    fun `Loot · what he puts down out of the bag can be taken back into it at once`() {
        for (id in listOf("bandage", "frag", "radio", "intel", "claymore")) {
            val world = world()
            val bag = world.soldier.bag
            bag.clear()
            addToBag(world.soldier, id, 2)
            rules.step(world, drop(id, 1))
            assertEquals(listOf(id to 1) to listOf(id to 1), world.stacks() to world.items.map { it.itemId to it.count })
            rules.step(world, Input())
            val lying = checkNotNull(offeredItem(world))
            rules.step(world, Input(take = lying.id))
            assertEquals(listOf(Event.Picked(id, 1)), world.trades(), id)
            assertEquals(2 to 0, bag.sumOf { it.count } to world.items.size, id)
        }
    }

    @Test
    fun `Loot · whatever he puts down on a roof stays on the roof`() {
        fun roof(act: (World) -> Input): World = world().also {
            it.soldier.raised = 3.0
            it.soldier.bag.clear()
            rules.step(it, act(it))
        }
        fun swap(worn: String, found: String) = roof { world ->
            rules.step(world, Input(take = world.addItem(worn, world.soldier.pos, raised = 3.0)))
            rules.step(world, Input())
            Input(take = world.addItem(found, world.soldier.pos, raised = 3.0))
        }
        val dropped = mapOf(
            "vest1" to swap("vest1", "vest2"), "helmet1" to swap("helmet1", "helmet2"), "pack2" to swap("pack2", "pack1"),
            "bandage" to roof { addToBag(it.soldier, "bandage", 2); drop("bandage", 1) },
            "ammo_5.56_ball" to roof { drop("ammo_5.56_ball", 30) },
            // It falls out because the smaller pack cannot hold it.
            "medkit" to roof { world ->
                world.soldier.pack = 3
                addToBag(world.soldier, "medkit", 16)
                Input(take = world.addItem("pack1", world.soldier.pos, raised = 3.0))
            },
        )
        for ((id, world) in dropped) {
            assertTrue(world.items.any { it.itemId == id }, "$id was put down: ${world.ground()}")
            assertEquals(setOf(3.0), world.items.map { it.raised }.toSet(), id)
            world.soldier.raised = 0.0
            assertNull(offeredItem(world), "$id is out of reach from the room below")
        }
    }

    @Test
    fun `Loot · he must go more than one and a half metres away first`() {
        for ((away, left) in listOf(1.5 to 1, 1.51 to 0)) {
            val world = world()
            rules.step(world, drop("ammo_5.56_ball", 30))
            val here = world.soldier.pos
            for (x in listOf(here.x + away, here.x)) {
                world.soldier.pos = Vec2(x, here.y)
                rules.step(world, Input())
            }
            assertEquals(left, world.items.size, "$away metres")
        }
    }

    @Test
    fun `Loot · a press takes a dropped pile at once, and what does not fit stays held`() {
        val world = world()
        rules.step(world, drop("ammo_5.56_ball", 30))
        world.soldier.bag += Stack("medkit", 2)
        rules.step(world, Input(take = world.items.single().id))
        assertEquals(86 to 4, world.soldier.ammo[Calibre.MM556] to world.items.single().count, "13.2 points were free")
        world.soldier.bag.clear()
        repeat(9) { rules.step(world, Input()) }
        assertEquals(4, world.items.single().count)
    }

    @Test
    fun `Loot · one press drops once, and the pile that was there before is still taken`() {
        val world = world(lying(3, "ammo_5.56_ball", 5.0, 12))
        world.soldier.bag += Stack("bandage", 5)
        repeat(30) { rules.step(world, drop("bandage", 1)) }
        assertEquals(listOf("bandage" to 4), world.stacks())
        rules.step(world, Input())
        rules.step(world, drop("bandage", 1))
        assertEquals(listOf("bandage" to 3), world.stacks())
        rules.step(world, Input())
        world.soldier.pos = Vec2(35.0, 110.0)
        rules.step(world, drop("ammo_5.56_ball", 30))
        assertEquals(72 to listOf(1, 1, 30), world.soldier.ammo[Calibre.MM556] to world.items.map { it.count })
    }

    @Test
    fun `Loot · rounds leave as plain rounds of a calibre and nothing else can be dropped by a wrong name`() {
        for (id in listOf("ammo_5.56_ap", "ammo_5.56", "insas", "khukri", "frag", "vest1", "banana", "")) {
            val world = world()
            val twin = world.copy()
            rules.step(world, drop(id, 5))
            rules.step(twin, Input())
            rules.step(world, Input())
            rules.step(twin, Input())
            assertEquals(twin.fingerprint(), world.fingerprint(), id)
        }
        val dead = world()
        rules.with(Stage.DAMAGE) { it.soldier.hp = 0.0 }.step(dead, drop("ammo_5.56_ball", 5))
        assertEquals(0, dead.items.size)
    }

    @Test
    fun `Loot · putting down the last rounds gives up the reload, and a late belt keeps them`() {
        fun reserve(weapon: Weapon, calibre: Calibre, ticksLeft: Int, count: Int): Pair<Int, Boolean> {
            val world = world()
            val gun = world.newGun(weapon, rounds = 1)
            world.soldier[Slot.LONG0] = gun
            world.soldier.ammo.take(calibre, 150)
            world.soldier.ammo.add(calibre, 40)
            world.soldier.action = Action.Reload(gun.serial, reloadStage(reloadTicks(weapon), ticksLeft), ticksLeft)
            rules.step(world, drop("ammo_${calibre.id}_ball", count))
            return world.soldier.ammo[calibre] to (world.soldier.action is Action.Reload)
        }
        assertEquals(1 to true, reserve(Weapon.INSAS, Calibre.MM556, 20, count = 39))
        assertEquals(0 to false, reserve(Weapon.INSAS, Calibre.MM556, 20, count = 40))
        assertEquals(0 to false, reserve(Weapon.LMG, Calibre.MM762, 150, count = 40))
        assertEquals(40 to true, reserve(Weapon.LMG, Calibre.MM762, 60, count = 40))
    }

    @Test
    fun `Loot · walking takes rounds at exactly 1 metre and no farther`() {
        for ((metres, left) in listOf(1.0 to 0, 1.01 to 1)) {
            val world = world(lying(3, "ammo_5.56_ball", metres, 9))
            rules.step(world, Input())
            assertEquals(left, world.items.size, "$metres metres")
        }
    }


    @Test
    fun `Loot · a swapped gun is no readier than before and the new one must be aimed`() {
        val world = world(lying(3, "ak", 1.5))
        world.soldier[Slot.LONG1] = world.newGun(Weapon.DMR)
        world.soldier.gun!!.apply { cooldown = 0.9; bloom = 0.5; burstShots = 2 }
        world.soldier.aim.apply { settle = 5; settledOn = 8; settledGun = 9 }
        takeGun(world, world.items.single())
        val insas = world.items.single().gun!!
        assertEquals(listOf(0.9, 0.5, 2), listOf(insas.cooldown, insas.bloom, insas.burstShots))
        assertEquals(listOf(0, null, null), world.soldier.aim.let { listOf(it.settle, it.settledOn, it.settledGun) })
    }

    @Test
    fun `Loot · a drop and a take in one tick trade one gun for one`() {
        val world = world(lying(3, "ak", 1.5))
        rules.step(world, Input(drop = true, take = 3))
        assertEquals(listOf(Event.Dropped("insas", 1), Event.Picked("ak", 1)), world.trades())
        assertEquals(listOf("insas"), world.items.map { it.itemId })
        assertEquals(Weapon.AK, world.soldier[Slot.LONG0]?.weapon)
        assertNull(world.soldier[Slot.LONG1])
    }

    @Test
    fun `Loot · a pistol only ever changes places with the pistol`() {
        val world = world(lying(3, "pistol", 1.5))
        val old = world.soldier[Slot.SIDE]
        rules.step(world, Input(take = 3))
        assertEquals(old?.serial, world.items.single().gun?.serial)
        assertEquals(Weapon.INSAS, world.soldier.gun?.weapon)
        assertNull(world.soldier[Slot.LONG1])
    }

    @Test
    fun `Loot · the long gun in his hand is the one he trades`() {
        val world = world(lying(3, "ak", 1.5))
        world.soldier[Slot.LONG1] = world.newGun(Weapon.DMR)
        world.soldier.hand = Slot.LONG1
        rules.step(world, Input(take = 3))
        assertEquals("dmr", world.items.single().itemId)
        assertEquals(Weapon.AK, world.soldier.gun?.weapon)
    }

    @Test
    fun `State · which attachment a gun carries changes the fingerprint`() {
        val prints = listOf("att_reddot", "att_scope2").map { id ->
            world().also { it.soldier.gun!!.attachments = listOf(id) }.fingerprint()
        }
        assertEquals(2, prints.toSet().size)
    }

    @Test
    fun `Loot · a dead man and a far piece change nothing he wears`() {
        val dead = world(lying(3, "vest3", 0.5))
        rules.with(Stage.DAMAGE) { it.soldier.hp = 0.0 }.step(dead, Input(take = 3))
        val far = world(lying(3, "vest3", 2.1))
        rules.step(far, Input(take = 3))
        for (world in listOf(dead, far)) assertEquals(null to 1, world.soldier.vest to world.items.size)
    }

    @Test
    fun `Loot · armour on the ground is never broken, better than new or no number`() {
        for (left in listOf(0.0, -5.0, 121.0, Double.NaN)) {
            val world = world().also { it.addItem("vest1", it.soldier.pos, left = left) }
            assertNotNull(world.problem(), "$left")
        }
        assertNull(world().also { it.addItem("vest1", it.soldier.pos, left = 120.0) }.problem())
    }

    @Test
    fun `Loot · the loot range holds 30 items`() {
        val loot = SCENARIOS["loot"]?.invoke()
        assertNotNull(loot)
        assertEquals(emptyList(), loot.problems())
        assertEquals(30, loot.items.size)
        assertEquals(ItemKind.entries.toSet(), loot.items.map { itemRow(it.itemId)!!.kind }.toSet())
        val ids = loot.items.map { it.itemId }
        for (id in listOf("ak", "smg", "pistol", "pack1", "pack3", "vest2", "ammo_5.56_ball", "ammo_9mm_ball", "intel", "key")) assertTrue(id in ids, id)
        val line = listOf(loot.soldier) + loot.items.map { it.pos }
        for ((west, east) in line.zipWithNext()) assertEquals(Vec2(west.x + 2.5, west.y), east)
        assertEquals(0, loot.foes.size)

        val world = loot.world(seed = 7)
        world.items.removeAt(0)
        world.items[0].count = 99
        assertEquals(loot.items.map { it.count }, loot.world(seed = 7).items.map { it.count }, "Each run starts with everything")
    }

    @Test
    fun `Loot · a smaller pack that sheds the last rounds never ends in an empty reload`() {
        val world = world(lying(3, "pack1", 0.5))
        val soldier = world.soldier
        val rocket = world.newGun(Weapon.ROCKET, rounds = 0)
        soldier[Slot.LONG0] = rocket
        soldier.pack = 3
        for (calibre in Calibre.entries) soldier.ammo.take(calibre, 150)
        soldier.ammo.add(Calibre.MM84, 1)
        soldier.ammo.add(Calibre.MM762, 150)
        soldier.ammo.add(Calibre.MM556, 120)
        soldier.action = Action.Reload(rocket.serial, ReloadStage.START, 40)
        rules.step(world, Input(take = 3))
        assertEquals(0, soldier.ammo[Calibre.MM84])
        var done = 0
        repeat(60) {
            rules.step(world, Input())
            done += world.events.count { it is Event.ReloadDone }
        }
        assertEquals(0 to 0, done to rocket.rounds, "The reload said it was done with nothing to load")
    }

    @Test
    fun `Pack · random overflow keeps every unit and drops no more than it must`() {
        val rows = ITEM_ROWS.filter { it.kind != ItemKind.WEAPON && it.calibre == null && it.wear == null } + itemRow("intel")!! + itemRow("key")!!
        var fell = 0
        for (seed in 1L..400) {
            val rng = Rng(seed)
            val world = world()
            val soldier = world.soldier
            for (it in Calibre.entries) { soldier.ammo.take(it, 200); soldier.ammo.add(it, (rng.next() * it.carry * 0.4).toInt()) }
            soldier.pack = 3
            while (soldier.carriedWeight < 230.0) {
                val row = rows[(rng.next() * rows.size).toInt()]
                addToBag(soldier, row.id, minOf(soldier.room(row), 1 + (rng.next() * row.stack).toInt()))
            }
            val twin = world.copy()
            val level = 1 + (rng.next() * 2).toInt()
            fun World.units() = (this.soldier.bag.map { it.itemId to it.count } + items.map { it.itemId.replace(Regex("_(ap|tracer|slug)$"), "_ball") to it.count } +
                Calibre.entries.map { "ammo_${it.id}_ball" to this.soldier.ammo[it] })
                .groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }.filterValues { it > 0 }.toSortedMap()
            val pack = world.addItem("pack$level", soldier.pos)
            val before = world.units() - "pack$level" + ("pack3" to 1)
            val twinPrint = twin.fingerprint()
            rules.step(world, Input(take = pack))
            assertEquals(before.toSortedMap() as Map<String, Int>, world.units() as Map<String, Int>, "seed $seed")
            assertEquals(twinPrint, twin.fingerprint())
            assertNull(world.problem())
            assertTrue(soldier.carriedWeight <= packCapacity(level))
            assertTrue(soldier.bag.all { it.count > 0 } && world.items.all { it.count > 0 })
            val lost = world.items.filter { it.itemId != "pack3" }.map { itemRow(it.itemId)!! }
            assertTrue(lost.none { it.tenths == 0 })
            assertEquals(lost.map { it.tenths }.sortedDescending(), lost.map { it.tenths })
            if (lost.isNotEmpty()) {
                fell++
                assertTrue(soldier.carriedWeight + lost.last().weight > packCapacity(level) - 1e-9, "seed $seed: one unit too many fell")
            }
            // Nothing jumps back while he stands on it.
            val lying = world.ground()
            repeat(10) { rules.step(world, Input()) }
            assertEquals(lying, world.ground())
        }
        assertTrue(fell > 200, "$fell")
    }

    @Test
    fun `Loot · what he presses for gets the last room before the rounds underfoot`() {
        val world = world(lying(3, "ammo_5.56_ball", 0.5, 60), lying(4, "frag", 0.5))
        world.soldier.bag += Stack("frag", 3)
        rules.step(world, Input(take = 4))
        assertEquals(listOf("frag" to 4), world.stacks())
        assertTrue(world.items.single().count > 50)
    }

    @Test
    fun `Loot · a drop button that slides to another thing drops only the first`() {
        val world = world()
        world.soldier.bag += listOf(Stack("bandage", 2), Stack("frag", 2))
        rules.step(world, drop("bandage", 1))
        rules.step(world, drop("frag", 1))
        rules.step(world, drop("frag", 2))
        assertEquals(listOf("bandage" to 1, "frag" to 2), world.stacks())
    }

    @Test
    fun `Loot · putting something down makes room for what he takes in the same tick`() {
        val world = world(lying(3, "medkit", 0.5))
        world.soldier.bag += Stack("frag", 4)
        rules.step(world, Input(take = 3, dropPack = DropPack("frag", 4)))
        assertEquals(listOf("medkit" to 1), world.stacks())
        assertEquals(listOf(Event.Dropped("frag", 4), Event.Picked("medkit", 1)), world.trades())
    }

    @Test
    fun `Loot · held is per pile, and a turn back too early keeps it`() {
        val world = world()
        rules.step(world, drop("ammo_5.56_ball", 30))
        val here = world.soldier.pos
        world.addItem("ammo_5.56_ball", here, 7)
        rules.step(world, Input())
        assertEquals(67, world.soldier.ammo[Calibre.MM556])
        for (x in listOf(1.2, 0.0, 1.4, 0.0)) { world.soldier.pos = Vec2(here.x + x, here.y); rules.step(world, Input()) }
        assertEquals(67, world.soldier.ammo[Calibre.MM556])
        val copy = world.copy()
        for (w in listOf(world, copy)) for (x in listOf(1.6, 0.0)) { w.soldier.pos = Vec2(here.x + x, here.y); rules.step(w, Input()) }
        assertEquals(97, world.soldier.ammo[Calibre.MM556])
        assertEquals(world.fingerprint(), copy.fingerprint())
    }

    @Test
    fun `Loot · dropping during a reload never makes a round`() {
        for (count in 1..90 step 7) {
            val world = world()
            world.soldier.gun!!.rounds = 3
            rules.step(world, Input(reload = true))
            repeat(20) { rules.step(world, Input()) }
            rules.step(world, drop("ammo_5.56_ball", count))
            repeat(120) { rules.step(world, Input()) }
            assertEquals(93, world.soldier.ammo[Calibre.MM556] + world.soldier.gun!!.rounds + world.items.sumOf { it.count })
        }
    }

    @Test
    fun `Loot · rounds that fell with a pack swap wait for him like any other drop`() {
        val world = world(lying(3, "pack1", 0.5))
        val soldier = world.soldier
        soldier[Slot.LONG1] = world.newGun(Weapon.AK)
        soldier.pack = 3
        soldier.ammo.add(Calibre.MM556, 150)
        soldier.ammo.add(Calibre.MM762, 150)
        rules.step(world, Input(take = 3))
        val pile = world.items.single { it.itemId == "ammo_7.62_ball" }
        val fallen = pile.count
        soldier.ammo.take(Calibre.MM556, 100)
        world.items.removeAll { it.itemId == "pack3" }
        repeat(10) { rules.step(world, Input()) }
        assertEquals(fallen, pile.count)
        assertEquals(pile.id, offeredItem(world)?.id)
    }

    @Test
    fun `Loot · the exact edge of 80 percent in tenths`() {
        val soldier = world().soldier
        for (it in Calibre.entries) soldier.ammo.take(it, 150)
        soldier.ammo.add(Calibre.MM762, 100)
        assertTrue(!soldier.overloaded)
        soldier.ammo.add(Calibre.MM9, 1)
        assertTrue(soldier.overloaded)
    }

    @Test
    fun `Loot · of two things on one spot he is offered the one that fits`() {
        val world = world(lying(3, "medkit", 0.5), lying(4, "bandage", 0.5), lying(5, "intel", 0.5), lying(6, "dhaal", 0.4))
        fun fill(points: Int) {
            world.soldier.bag.clear()
            world.soldier.bag += Stack("painkiller", points)
        }
        world.items.removeAll { it.id == 6L }
        assertEquals(3, offeredItem(world)?.id, "Both fit, so the lowest id")
        // He carries 52.8 points of rounds and has 75.
        fill(12)
        assertEquals(4, offeredItem(world)?.id, "A medkit weighs 12 and does not fit")
        world.items.reverse()
        assertEquals(4, offeredItem(world)?.id, "The order of the list says nothing")
        fill(22)
        assertEquals(5, offeredItem(world)?.id, "Only the papers fit")
        world.items.removeAll { it.id == 5L }
        assertEquals(3, offeredItem(world)?.id, "None fits, so the lowest id, and a press says why")
        world.addItem("vest1", world.items[0].pos)
        assertEquals("vest1", offeredItem(world)?.itemId, "A vest never needs room")
        val closer = world.addItem("dhaal", Vec2(world.items[0].pos.x - 0.1, world.items[0].pos.y))
        assertEquals(closer, offeredItem(world)?.id, "The closest still comes first")
    }

    @Test
    fun `Loot · overflow ends only the reload it leaves with nothing, and says so`() {
        // The gun he loads, his 84mm rounds, and whether the reload goes on after the heaviest rounds fall.
        for ((weapon, rockets, goesOn) in listOf(Triple(Weapon.ROCKET, 1, false), Triple(Weapon.ROCKET, 2, true), Triple(Weapon.INSAS, 1, true))) {
            val world = world()
            val soldier = world.soldier
            val gun = world.newGun(weapon, rounds = 0)
            soldier[Slot.LONG0] = gun
            soldier.pack = 3
            for (calibre in Calibre.entries) soldier.ammo.take(calibre, 150)
            soldier.ammo.add(Calibre.MM84, rockets)
            soldier.ammo.add(Calibre.MM762, 150)
            // 151 points with these, so one round of 20 has to fall.
            soldier.ammo.add(Calibre.MM556, 122 - 40 * rockets)
            soldier.action = Action.Reload(gun.serial, ReloadStage.START, 40)
            rules.step(world, Input(take = world.addItem("pack1", soldier.pos)))
            assertEquals(rockets - 1, soldier.ammo[Calibre.MM84])
            assertEquals(goesOn, soldier.action is Action.Reload, "$weapon with $rockets")
            assertEquals(if (goesOn) 0 else 1, world.events.count { it == Event.ReloadCancelled(weapon) })
        }
    }

    @Test
    fun `Loot · a thing that vanishes under his finger never turns the press to its neighbour`() {
        val things = arrayOf(
            lying(3, "bandage", 0.5), lying(4, "medkit", 0.6), lying(5, "ak", 0.7), lying(6, "vest1", 0.8), lying(7, "pack1", 0.9), lying(8, "ammo_7.62_ball", 1.0, 20),
        )
        for (gone in things.map { it.id }) for (tick in 0..2) {
            val world = world(*things)
            val left = things.map { it.id } - gone
            val twin = world.copy()
            repeat(6) {
                // Somebody else takes it just before the press, on the next tick or on the one after.
                if (it == tick) world.items.removeAll { item -> item.id == gone }
                rules.step(world, Input(take = gone.takeIf { _ -> it >= tick }))
                rules.step(twin, Input())
                assertEquals(emptyList(), world.trades(), "Item $gone, tick $it")
            }
            assertEquals(left, world.items.map { it.id })
            assertEquals(twin.stacks() to twin.soldier.pack, world.stacks() to world.soldier.pack)
        }
    }

    @Test
    fun `Loot · a button that follows the offer takes one thing until he lets go`() {
        val ids = listOf("bandage", "ak", "vest1", "pack1", "ammo_.338_ball", "intel")
        for (first in ids) {
            val rest = ids - first
            val world = world(lying(3, first, 0.3), *rest.mapIndexed { index, id -> lying(4L + index, id, 0.5 + index * 0.1) }.toTypedArray())
            val trades = mutableListOf<Event>()
            fun hold(ticks: Int) = repeat(ticks) {
                rules.step(world, Input(take = offeredItem(world)?.id))
                trades += world.trades()
            }
            hold(10)
            assertEquals(listOf<Event>(Event.Picked(first, 1)), trades, "Holding on after $first")
            rules.step(world, Input())
            hold(10)
            assertEquals(2, trades.size, "A new press takes one more after $first")
        }
    }

    @Test
    fun `Loot · what he drops never gets the number of a thing that is gone`() {
        val world = world(lying(3, "bandage", 0.5))
        rules.step(world, Input(take = 3))
        rules.step(world, Input(take = 3, dropPack = DropPack("bandage", 1)))
        assertEquals(listOf("bandage" to 1), world.items.map { it.itemId to it.count })
        assertTrue(world.items.single().id > 3)
        repeat(5) { rules.step(world, Input(take = 3)) }
        assertEquals(1, world.items.size)
    }

    /** Fills him with painkillers of 1 point each until only this many more fit. */
    private fun World.leaveRoomFor(units: Int) {
        soldier.bag.clear()
        soldier.bag += Stack("painkiller", soldier.room(itemRow("painkiller")!!) - units)
    }

    @Test
    fun `Loot · a box he emptied in part offers exactly the rest on the next visit`() {
        val world = world(lying(3, "heatpack", 0.5, 20))
        val at = world.items[0].pos
        fun visit(room: Int): List<Event> {
            world.leaveRoomFor(room)
            // He goes away between two visits, which also lets the button go.
            for (metres in listOf(5.0, 0.0)) {
                world.soldier.pos = Vec2(30.0 + metres, 110.0)
                rules.step(world, Input())
            }
            assertEquals(3, offeredItem(world)?.id)
            rules.step(world, Input(take = 3))
            return world.events.filter { it is Event.Picked || it is Event.PackRefused }
        }
        fun lies(count: Int) = assertEquals(listOf(listOf<Any>(3L, "heatpack", at, count, false)), world.items.map { listOf<Any>(it.id, it.itemId, it.pos, it.count, it.held) })

        assertEquals(listOf<Event>(Event.Picked("heatpack", 10)), visit(room = 10))
        lies(10)
        val copy = world.copy()
        assertEquals(listOf<Event>(Event.PackRefused("heatpack", Refusal.HEAVY)), visit(room = 0))
        lies(10)
        assertEquals(listOf<Event>(Event.Picked("heatpack", 3)), visit(room = 3))
        lies(7)
        assertEquals(10, copy.items.single().count, "The copy has its own box")
        assertEquals(listOf<Event>(Event.Picked("heatpack", 7)), visit(room = 7))
        assertEquals(0, world.items.size, "An empty box is gone")
    }

    @Test
    fun `Loot · rounds he walked over in part leave exactly the rest, by weight and by the limit`() {
        val world = world(lying(3, "ammo_5.56_ball", 5.0, 200))
        val soldier = world.soldier
        fun pass(): Int {
            for (metres in listOf(5.0, 0.0)) {
                soldier.pos = Vec2(30.0 + metres, 110.0)
                rules.step(world, Input())
            }
            return world.items.single { it.id == 3L }.count
        }
        world.leaveRoomFor(10)
        assertEquals(180, pass(), "10 points are 20 rounds")
        assertEquals(180, pass())
        soldier.pack = 3
        assertEquals(140, pass(), "110 rounds become the limit of 150")
        soldier.ammo.take(Calibre.MM556, 30)
        assertEquals(110, pass())
        soldier.ammo.take(Calibre.MM556, 150)
        soldier.pos = Vec2(35.0, 110.0)
        rules.step(world, Input())
        assertEquals(0, world.items.size)
        assertEquals(110, soldier.ammo[Calibre.MM556])
    }

    @Test
    fun `Loot · what an exchange leaves lying is offered back exactly`() {
        val world = world(lying(3, "radio", 0.5))
        world.leaveRoomFor(0)
        val drop = checkNotNull(roomFor(world.soldier, "radio")).single()
        assertEquals(DropPack("ammo_9mm_ball", 6), drop, "1.8 points are missing, and these weigh no more")
        rules.step(world, Input(dropPack = drop))
        rules.step(world, Input(take = 3))
        val pile = world.items.single()
        assertEquals("ammo_9mm_ball" to 6, pile.itemId to pile.count)

        world.soldier.bag.first { it.itemId == "painkiller" }.count -= 1
        rules.step(world, Input())
        assertEquals(pile.id, offeredItem(world)?.id)
        rules.step(world, Input(take = pile.id))
        assertEquals(listOf<Event>(Event.Picked("ammo_9mm_ball", 3)), world.trades(), "One point holds three of them")
        assertEquals(listOf(pile.id to 3), world.items.map { it.id to it.count })
        world.soldier.bag.first { it.itemId == "painkiller" }.count -= 1
        rules.step(world, Input())
        rules.step(world, Input(take = pile.id))
        assertEquals(0, world.items.size)

        // Ten rounds down, and room for four of them again.
        world.soldier.bag.clear()
        rules.step(world, Input())
        rules.step(world, Input(dropPack = DropPack("ammo_5.56_ball", 10)))
        val rounds = world.items.single()
        world.soldier.ammo.add(Calibre.MM556, 6)
        world.soldier.bag += Stack("painkiller", world.soldier.room(itemRow("painkiller")!!) - 2)
        rules.step(world, Input(take = rounds.id))
        assertEquals(listOf(rounds.id to 6), world.items.map { it.id to it.count })
        assertTrue(rounds.held, "He put it down, so walking still leaves it")
    }

    /** The game keeps nothing while he chooses how much to put down. So a cancelled split is only a drop that never comes, or one that says nothing. */
    @Test
    fun `Loot · a cancelled split leaves him as a man who did nothing`() {
        val wrong = listOf(
            null, DropPack("bandage", 0), DropPack("bandage", -1), DropPack("bandage", Int.MIN_VALUE), DropPack("ammo_5.56_ball", 0), DropPack("ammo_5.56_ball", -30),
            DropPack("banana", 2), DropPack("", 1), DropPack("medkit", 1), DropPack("ammo_5.56_ap", 5), DropPack("ammo_7.62_ball", 5),
            DropPack("insas", 1), DropPack("vest1", 1), DropPack("pack1", 1),
        )
        fun start() = world(lying(3, "bandage", 0.5, 2)).also {
            it.soldier.bag += listOf(Stack("bandage", 5), Stack("bandage", 2), Stack("frag", 1))
            it.soldier.vest = Armour(ArmourLevel.ONE, 50.0)
            it.soldier.pack = 1
            it.soldier.gun!!.rounds = 5
        }
        for (reloading in listOf(false, true)) for (split in wrong) {
            val world = start()
            val twin = world.copy()
            for (each in listOf(world, twin)) rules.step(each, Input(reload = reloading))
            repeat(3) {
                rules.step(world, Input(dropPack = split))
                assertEquals(emptyList(), world.trades(), "$split")
                rules.step(twin, Input())
                // The button is up again, so nothing but a trace of the split could tell the two apart.
                for (each in listOf(world, twin)) rules.step(each, Input())
                assertEquals(twin.fingerprint(), world.fingerprint(), "$split, reloading: $reloading")
            }
            val weight = world.soldier.carriedWeight
            rules.step(world, drop("bandage", 3))
            assertEquals(listOf("bandage" to 4, "frag" to 1), world.stacks(), "A real split still works after $split")
            assertEquals(weight - 6.0, world.soldier.carriedWeight, 1e-9)
        }
    }

    @Test
    fun `Loot · a man who dies while he chooses puts nothing down`() {
        val world = world()
        world.soldier.bag += Stack("bandage", 5)
        rules.step(world, Input())
        world.soldier.hp = 0.0
        val twin = world.copy()
        for (each in listOf(world, twin)) repeat(3) { rules.step(each, if (each === world) drop("bandage", 2) else Input()) }
        assertEquals(emptyList(), world.items.toList())
        assertEquals(listOf("bandage" to 5), world.stacks())
        world.lastControls = twin.lastControls
        world.controls = twin.controls
        assertEquals(twin.fingerprint(), world.fingerprint())
    }

    @Test
    fun `Loot · a gun on one spot with a refused thing is offered`() {
        val world = world()
        val soldier = world.soldier
        soldier.bag += Stack("painkiller", 22)
        val at = Vec2(soldier.pos.x + 0.5, soldier.pos.y)
        world.addItem("medkit", at)
        val gun = world.addItem("ak", at, gun = world.newGun(Weapon.AK, rounds = 30))
        assertEquals(gun, offeredItem(world)?.id)
    }
}
