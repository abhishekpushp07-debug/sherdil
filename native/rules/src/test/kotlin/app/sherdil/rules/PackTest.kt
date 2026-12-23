package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PackTest {
    private fun world() = SCENARIOS.getValue("range")().world(seed = 7)

    @Test
    fun `Pack · capacity is 75, 150, 200, 270`() {
        assertEquals(listOf(75, 150, 200, 270), (0..3).map(::packCapacity))
        val soldier = world().soldier
        assertEquals(0 to emptyList<Stack>(), soldier.pack to soldier.bag)
    }

    @Test
    fun `Pack · the design table agrees and no other level exists`() {
        val effects = Design.table("gear").asJsonObject.need("gear").asJsonArray.map { it.asJsonObject }
            .associate { it.need("id").asString to it.need("effect").asString }
        for (level in 1..3) assertEquals("capacity ${packCapacity(level)}", effects.getValue("pack$level").substringBefore(" ("))
        assertEquals("(${packCapacity(0)} without a pack)", effects.getValue("pack1").substringAfter("150 "))
        for (level in listOf(-1, 4)) assertFailsWith<IllegalArgumentException> { world().soldier.pack = level }
    }

    @Test
    fun `Pack · a copied world owns its bag`() {
        val world = world()
        world.soldier.bag += Stack("frag", 2)
        val copy = world.copy()
        world.soldier.bag[0].count = 1
        assertEquals(2, copy.soldier.bag.single().count)
    }

    /** A soldier with exactly these loose rounds. A new one starts with 90 of 5.56 and 26 of 9mm. */
    private fun soldier(vararg rounds: Pair<Calibre, Int>) = world().soldier.also {
        for (calibre in Calibre.entries) it.ammo.take(calibre, it.ammo[calibre])
        for ((calibre, count) in rounds) it.ammo.add(calibre, count)
    }

    @Test
    fun `Pack · only packed things weigh`() {
        val soldier = soldier(Calibre.MM556 to 100)
        soldier.vest = ArmourLevel.TWO.newVest()
        soldier.bag += listOf(Stack("bandage", 2), Stack("frag", 1))
        assertEquals(Weapon.INSAS, soldier.gun?.weapon)
        assertEquals(59.0, soldier.carriedWeight)
    }

    @Test
    fun `Pack · guns, magazines, worn gear and the pack itself weigh nothing`() {
        val soldier = soldier()
        soldier[Slot.LONG1] = Gun(90, Weapon.LMG)
        soldier.vest = ArmourLevel.THREE.newVest()
        soldier.helmet = ArmourLevel.THREE.newHelmet()
        soldier.pack = 3
        assertEquals(0.0, soldier.carriedWeight)
        soldier.bag += Stack("vest3", 1)
        assertEquals(22.0, soldier.carriedWeight, "A spare vest in the bag is packed, not worn")
    }

    @Test
    fun `Pack · small rounds add up exactly`() {
        val soldier = soldier(Calibre.MM762 to 124)
        assertEquals(74.4, soldier.carriedWeight)
        soldier.ammo.add(Calibre.MM762, 1)
        assertEquals(75.0, soldier.carriedWeight)
    }

    private fun Soldier.stacks() = bag.map { it.itemId to it.count }

    @Test
    fun `Pack · stacks and carry limits hold`() {
        val soldier = soldier()
        assertEquals(0, addToBag(soldier, "bandage", 7))
        assertEquals(listOf("bandage" to 5, "bandage" to 2), soldier.stacks())
        assertEquals(50, addToBag(soldier, "ammo_5.56_ball", 200))
        assertEquals(150, soldier.ammo[Calibre.MM556])
        assertEquals(2, soldier.bag.size, "Rounds never enter the bag")
    }

    @Test
    fun `Pack · a new find tops up an open stack first`() {
        val soldier = soldier()
        for (count in listOf(3, 1, 4)) assertEquals(0, addToBag(soldier, "bandage", count))
        addToBag(soldier, "frag", 1)
        addToBag(soldier, "bandage", 3)
        assertEquals(listOf("bandage" to 5, "bandage" to 5, "frag" to 1, "bandage" to 1), soldier.stacks())
    }

    @Test
    fun `Pack · every kind of round of one calibre shares one limit`() {
        val soldier = soldier()
        assertEquals(0, addToBag(soldier, "ammo_7.62_ball", 100))
        assertEquals(30, addToBag(soldier, "ammo_7.62_ap", 80))
        assertEquals(1, addToBag(soldier, "ammo_7.62_tracer", 1))
        assertEquals(150, soldier.ammo[Calibre.MM762])
    }

    @Test
    fun `Pack · weapons and unknown things stay out of the bag`() {
        val soldier = soldier()
        for (id in Weapon.entries.map { it.id } + "banana") assertEquals(1, addToBag(soldier, id, 1), id)
        assertEquals(0, addToBag(soldier, "frag", 0))
        assertFailsWith<IllegalArgumentException> { addToBag(soldier, "frag", -1) }
        assertEquals(emptyList(), soldier.stacks())
    }

    /** Offers a soldier something lying at his feet, and answers with what is left there and what he was told. */
    private fun take(soldier: Soldier, itemId: String, count: Int): Pair<Int, List<Event>> {
        val world = World(seed = 7, size = Size(60.0, 120.0), soldier = soldier, nextId = 100)
        world.addItem(itemId, soldier.pos, count)
        takeIntoPack(world, world.items.single())
        return (world.items.singleOrNull()?.count ?: 0) to world.events.toList()
    }

    private fun picked(itemId: String, count: Int) = listOf(Event.Picked(itemId, count))

    private fun refused(itemId: String, reason: Refusal) = listOf(Event.PackRefused(itemId, reason))

    @Test
    fun `Pack · an item over capacity is refused`() {
        val soldier = soldier()
        addToBag(soldier, "frag", 14)
        assertEquals(70.0, soldier.carriedWeight)
        assertEquals(1 to refused("medkit", Refusal.HEAVY), take(soldier, "medkit", 1))
        assertEquals(70.0, soldier.carriedWeight)

        assertEquals(10 to picked("ammo_5.56_ball", 10), take(soldier, "ammo_5.56_ball", 20))
        assertEquals(10, soldier.ammo[Calibre.MM556])
        assertEquals(75.0, soldier.carriedWeight)
        assertEquals(20 to refused("ammo_5.56_ball", Refusal.HEAVY), take(soldier, "ammo_5.56_ball", 20))
    }

    @Test
    fun `Pack · what fits is taken and leaves the ground`() {
        val soldier = soldier()
        assertEquals(0 to picked("bandage", 7), take(soldier, "bandage", 7))
        assertEquals(listOf("bandage" to 5, "bandage" to 2), soldier.stacks())
    }

    @Test
    fun `Pack · small rounds fill the last gap exactly`() {
        val nine = soldier(Calibre.MM556 to 140)
        nine.ammo.add(Calibre.MM9, 1)
        assertEquals(4.7, 75.0 - nine.carriedWeight, 1e-9)
        assertEquals(5 to picked("ammo_9mm_ball", 15), take(nine, "ammo_9mm_ball", 20))
        val gap = soldier(Calibre.MM762 to 117)
        assertEquals(4.8, 75.0 - gap.carriedWeight, 1e-9)
        assertEquals(4 to picked("ammo_9mm_ball", 16), take(gap, "ammo_9mm_ball", 20))
        assertEquals(75.0, gap.carriedWeight)
        val last = soldier(Calibre.MM762 to 124)
        assertEquals(1 to picked("ammo_7.62_ball", 1), take(last, "ammo_7.62_ball", 2))
    }

    @Test
    fun `Pack · a full calibre is refused for its limit, even when the pack is full too`() {
        val roomy = soldier(Calibre.MM556 to 145)
        roomy.pack = 1
        assertEquals(15 to picked("ammo_5.56_ball", 5), take(roomy, "ammo_5.56_ball", 20))
        assertEquals(20 to refused("ammo_5.56_ball", Refusal.LIMIT), take(roomy, "ammo_5.56_ball", 20))
        val both = soldier(Calibre.MM556 to 150)
        assertEquals(75.0, both.carriedWeight)
        assertEquals(20 to refused("ammo_5.56_ball", Refusal.LIMIT), take(both, "ammo_5.56_ball", 20))
    }

    @Test
    fun `Pack · an overloaded soldier can still take what weighs nothing`() {
        val soldier = soldier(Calibre.MM556 to 150, Calibre.MM762 to 150)
        assertEquals(165.0, soldier.carriedWeight)
        assertEquals(1 to refused("painkiller", Refusal.HEAVY), take(soldier, "painkiller", 1))
        for (id in listOf("intel", "key", "stone")) assertEquals(0 to picked(id, 1), take(soldier, id, 1), id)
        assertEquals(165.0, soldier.carriedWeight)
    }

    @Test
    fun `State · wear, gear level and the item put down each change the fingerprint`() {
        fun print(change: (World) -> Unit) = world().also(change).fingerprint()
        val vest = print { it.soldier.vest = Armour(ArmourLevel.ONE, 80.0) }
        assertNotEquals(vest, print { it.soldier.vest = Armour(ArmourLevel.ONE, 79.0) }, "durability left")
        assertNotEquals(vest, print { it.soldier.vest = Armour(ArmourLevel.TWO, 80.0) }, "gear level")
        val frag = print { it.lastControls = Input(dropPack = DropPack("frag", 1)) }
        assertNotEquals(frag, print { it.lastControls = Input(dropPack = DropPack("smoke", 1)) }, "item put down")
    }

    /** A soldier with pack 3 and this load, who then takes another pack from the ground. */
    private fun changePack(level: Int, soldier: Soldier, vararg bag: Stack): World {
        soldier.pack = 3
        soldier.bag += bag
        val world = World(seed = 7, size = Size(60.0, 120.0), soldier = soldier, nextId = 100)
        val pack = world.addItem("pack$level", Vec2(soldier.pos.x + 1.0, soldier.pos.y))
        Rules.BASE.step(world, Input(take = pack))
        assertEquals(level, soldier.pack)
        assertEquals("pack3", world.items.first().itemId)
        assertTrue(world.items.all { it.pos == soldier.pos }, "Everything falls at his feet")
        return world
    }

    private fun World.fallen() = items.drop(1).map { it.itemId to it.count }

    @Test
    fun `Pack · a smaller pack drops the heaviest first`() {
        fun load() = arrayOf(Stack("medkit", 2), Stack("frag", 4), Stack("firstaid", 2), Stack("dhaal", 1))
        val first = changePack(1, soldier(Calibre.MM556 to 150), *load())
        assertEquals(listOf("dhaal" to 1), first.fallen())
        assertEquals(131.0, first.soldier.carriedWeight)
        assertEquals(listOf(Event.Dropped("pack3", 1), Event.Picked("pack1", 1), Event.Dropped("dhaal", 1)), first.events.toList())
        val second = changePack(1, soldier(Calibre.MM556 to 150), *load(), Stack("vest3", 1))
        assertEquals(listOf("dhaal" to 1, "vest3" to 1), second.fallen())
        assertEquals(131.0, second.soldier.carriedWeight)
    }

    @Test
    fun `Pack · only as many fall as must`() {
        val one = changePack(1, soldier(Calibre.MM556 to 150), Stack("medkit", 2), Stack("frag", 4), Stack("frag", 4), Stack("firstaid", 2))
        assertEquals(listOf("medkit" to 1), one.fallen(), "151 points lose one medkit of two")
        assertEquals(listOf("medkit" to 1, "frag" to 4, "frag" to 4, "firstaid" to 2), one.soldier.stacks())
        val full = changePack(1, soldier(Calibre.MM556 to 150, Calibre.MM762 to 125))
        assertEquals(emptyList(), full.fallen(), "Exactly 150 points fit")
        val over = changePack(1, soldier(Calibre.MM556 to 150, Calibre.MM762 to 125, Calibre.MM9 to 1))
        assertEquals(listOf("ammo_7.62_ball" to 1), over.fallen())
        assertEquals(emptyList(), changePack(3, soldier(Calibre.MM556 to 150), Stack("dhaal", 1), Stack("mine", 4)).fallen())
    }

    @Test
    fun `Pack · units of one thing fall as one pile and weightless things stay`() {
        val bag = arrayOf(Stack("stone", 99), Stack("intel", 1), Stack("bandage", 5), Stack("bandage", 5), Stack("bandage", 2), Stack("key", 1))
        val world = changePack(1, soldier(Calibre.MM556 to 150, Calibre.MM762 to 100), *bag)
        assertEquals(listOf("bandage" to 5), world.fallen(), "159 points lose 5 bandages of 2 points")
        assertEquals(listOf("stone" to 99, "intel" to 1, "bandage" to 5, "bandage" to 2, "key" to 1), world.soldier.stacks())
    }

    @Test
    fun `Pack · rounds fall by their weight and are last only in a tie`() {
        val heavy = changePack(1, soldier(Calibre.MM84 to 2, Calibre.MM556 to 150), Stack("medkit", 2), Stack("medkit", 1))
        assertEquals(listOf("ammo_84mm_ball" to 1), heavy.fallen(), "A rocket weighs more than a medkit")
        val tie = changePack(1, soldier(Calibre.MM40 to 4, Calibre.MM556 to 150, Calibre.MM9 to 120), Stack("c4", 1))
        assertEquals(listOf("c4" to 1), tie.fallen())
        val (frag, bottle) = "frag" to "firebottle"
        for ((first, second) in listOf(frag to bottle, bottle to frag)) {
            val equal = changePack(1, soldier(Calibre.MM556 to 150, Calibre.MM762 to 115), Stack(first, 1), Stack(second, 1))
            assertEquals(listOf(first to 1), equal.fallen(), "In a tie the first thing in the bag falls")
        }
    }

    @Test
    fun `Pack · the first pack leaves nothing behind`() {
        val soldier = soldier()
        val world = World(seed = 7, size = Size(60.0, 120.0), soldier = soldier, nextId = 100)
        Rules.BASE.step(world, Input(take = world.addItem("pack2", soldier.pos)))
        assertEquals(2 to emptyList<Item>(), soldier.pack to world.items.toList())
    }

    /** What is left in the pack and what lies on the ground after one drop. */
    private fun split(soldier: Soldier, itemId: String, count: Int): Pair<List<Int>, List<Int>> {
        val calibre = itemRow(itemId)?.calibre
        val world = World(seed = 7, size = Size(60.0, 120.0), soldier = soldier, nextId = 100)
        Rules.BASE.step(world, Input(dropPack = DropPack(itemId, count)))
        val packed = if (calibre != null) listOf(soldier.ammo[calibre]) else soldier.bag.map { it.count }
        return packed to world.items.map { it.count }
    }

    @Test
    fun `Pack · part of a stack can be dropped`() {
        fun rounds() = soldier(Calibre.MM556 to 90)
        assertEquals(listOf(60) to listOf(30), split(rounds(), "ammo_5.56_ball", 30))
        assertEquals(listOf(0) to listOf(90), split(rounds(), "ammo_5.56_ball", 91), "More than he has drops all")
        assertEquals(listOf(0) to listOf(90), split(rounds(), "ammo_5.56_ball", Int.MAX_VALUE))

        fun bag(vararg stacks: Stack) = soldier().also { it.bag += stacks }
        assertEquals(listOf(3) to listOf(2), split(bag(Stack("bandage", 5)), "bandage", 2))
        assertEquals(listOf(4) to listOf(3), split(bag(Stack("bandage", 5), Stack("bandage", 2)), "bandage", 3), "One pile from two stacks")
        assertEquals(emptyList<Int>() to listOf(7), split(bag(Stack("bandage", 5), Stack("bandage", 2)), "bandage", 9))
        assertEquals(listOf(1, 1) to listOf(3), split(bag(Stack("frag", 4), Stack("smoke", 1)), "frag", 3), "Only the thing he names")
        for (count in listOf(0, -1, Int.MIN_VALUE)) {
            assertEquals(listOf(5) to emptyList(), split(bag(Stack("bandage", 5)), "bandage", count))
            assertEquals(listOf(90) to emptyList(), split(rounds(), "ammo_5.56_ball", count))
        }
    }

    /** Stamina spent on one second of sprinting. */
    private fun sprintCost(soldier: Soldier): Double {
        val world = World(seed = 7, size = Size(60.0, 120.0), soldier = soldier, nextId = 100)
        repeat(TICKS_PER_SECOND) { Rules.BASE.step(world, Input(my = -1.0, sprint = true)) }
        return Player.STAMINA - soldier.stamina
    }

    @Test
    fun `Pack · over 80 percent drains stamina faster`() {
        // Pack level, painkillers of 1 point each on top of the rounds, and what a second of sprinting costs.
        for ((pack, points, cost) in listOf(
            Triple(0, 60, 12.0), Triple(0, 61, 15.0), Triple(1, 120, 12.0), Triple(1, 121, 15.0),
            Triple(2, 160, 12.0), Triple(2, 161, 15.0), Triple(3, 216, 12.0), Triple(3, 217, 15.0),
        )) {
            val soldier = soldier(Calibre.MM556 to 100)
            soldier.pack = pack
            addToBag(soldier, "painkiller", points - 50)
            assertEquals(points.toDouble(), soldier.carriedWeight)
            assertEquals(cost == 15.0, soldier.overloaded, "$points points with pack $pack")
            assertEquals(cost, sprintCost(soldier), 1e-9, "$points points with pack $pack")
        }
    }

    @Test
    fun `Pack · a find weighs on him from the next tick, and a bigger pack relieves him`() {
        val soldier = soldier(Calibre.MM556 to 120)
        val world = World(seed = 7, size = Size(60.0, 120.0), soldier = soldier, nextId = 100)
        val sprint = Input(my = -1.0, sprint = true)
        fun costOf(input: Input): Double {
            val before = soldier.stamina
            Rules.BASE.step(world, input)
            return (before - soldier.stamina) * TICKS_PER_SECOND
        }
        assertEquals(12.0, costOf(sprint.copy(take = world.addItem("painkiller", soldier.pos))), 1e-9)
        assertEquals(15.0, costOf(sprint), 1e-9)
        assertEquals(15.0, costOf(sprint.copy(take = world.addItem("pack1", soldier.pos))), 1e-9)
        assertEquals(12.0, costOf(sprint), 1e-9)
    }

    @Test
    fun `Pack · an exact excess drops exactly that much, from the last stack`() {
        val medkits = changePack(1, soldier(Calibre.MM556 to 150, Calibre.MM762 to 100), Stack("medkit", 2), Stack("painkiller", 3))
        assertEquals(listOf("medkit" to 1), medkits.fallen(), "162 points lose one medkit of 12")
        assertEquals(150.0, medkits.soldier.carriedWeight)
        val bandages = changePack(1, soldier(Calibre.MM556 to 150, Calibre.MM762 to 100), Stack("bandage", 5), Stack("bandage", 2), Stack("painkiller", 3))
        assertEquals(listOf("bandage" to 1), bandages.fallen(), "152 points lose one bandage of 2")
        assertEquals(listOf("bandage" to 5, "bandage" to 1, "painkiller" to 3), bandages.soldier.stacks())
    }

    /** Fills the pack to the last point and a half with the things named, in this order. */
    private fun full(pack: Int, vararg things: String): Soldier {
        val soldier = soldier()
        soldier.pack = pack
        for (id in things) addToBag(soldier, id, soldier.room(itemRow(id)!!))
        assertTrue(packCapacity(pack) - soldier.carriedWeight < 1.5, "$pack ${things.toList()} ${soldier.carriedWeight}")
        return soldier
    }

    /** Does what the list says with real presses, then takes the thing, and answers with how many of it he has. */
    private fun trade(soldier: Soldier, drops: List<DropPack>, wanted: String, count: Int): Int {
        val world = World(seed = 7, size = Size(60.0, 120.0), soldier = soldier, nextId = 100)
        for (drop in drops) {
            Rules.BASE.step(world, Input(dropPack = drop))
            assertEquals(listOf<Event>(Event.Dropped(drop.itemId, drop.count)), world.events.filterIsInstance<Event.Dropped>())
            Rules.BASE.step(world, Input())
        }
        val item = world.addItem(wanted, soldier.pos, count)
        Rules.BASE.step(world, Input(take = item))
        assertNull(world.items.find { it.id == item })
        return soldier.bag.filter { it.itemId == wanted }.sumOf { it.count }
    }

    @Test
    fun `Pack · a full pack always has something to give up for a mission item`() {
        val mission = listOf("intel" to 1, "key" to 1, "radio" to 1, "claymore" to 2)
        val rounds = arrayOf(".338", "84mm", "40mm", "12b", "7.62", "9mm", "5.56").map { "ammo_${it}_ball" }.toTypedArray()
        val loads = listOf(rounds, arrayOf("bandage", "painkiller"), arrayOf("dhaal", "medkit", "painkiller"), arrayOf("claymore", "painkiller"))
        for (pack in 0..3) for (load in loads) for ((wanted, count) in mission) {
            // More claymores than the two of the mission are his to give up, but not for another claymore.
            if (wanted == load[0]) continue
            val soldier = full(pack, *load)
            val drops = assertNotNull(roomFor(soldier, wanted, count), "$wanted, pack $pack, ${load[0]}")
            assertTrue(itemRow(wanted)!!.tenths > 0 || drops.isEmpty(), "Papers and keys always fit")
            assertEquals(count, trade(soldier, drops, wanted, count))
        }
    }

    @Test
    fun `Pack · what he gives up is never another mission item, and no more than he must`() {
        fun carrying(vararg stacks: Stack) = soldier().also { it.bag += stacks }
        val both = carrying(Stack("claymore", 2), Stack("intel", 1), Stack("key", 1), Stack("radio", 1), Stack("medkit", 2), Stack("medkit", 2), Stack("bandage", 2))
        assertEquals(74.0, both.carriedWeight)
        assertEquals(listOf(DropPack("bandage", 1)), roomFor(both, "radio"), "One bandage is enough")
        assertEquals(listOf(DropPack("medkit", 2)), roomFor(both, "claymore", 2), "19 points are missing, and two medkits are the least that gives them")
        assertEquals(emptyList(), roomFor(carrying(Stack("medkit", 2)), "radio"), "It fits as it is")
        val small = carrying(Stack("claymore", 2), Stack("medkit", 2), Stack("frag", 4), Stack("bandage", 5))
        assertEquals(74.0, small.carriedWeight)
        assertEquals(listOf(DropPack("frag", 4)), roomFor(small, "claymore", 2))
        assertEquals(listOf(DropPack("medkit", 2), DropPack("frag", 1)), roomFor(small, "dhaal"), "No single thing gives 29 points")
        val pair = carrying(Stack("claymore", 2), Stack("medkit", 2), Stack("medkit", 2))
        assertEquals(listOf(DropPack("medkit", 1)), roomFor(pair, "firstaid", 2), "A claymore weighs less, but he needs both")
        pair.bag += Stack("claymore", 1)
        assertEquals(listOf(DropPack("claymore", 1)), roomFor(pair, "decoy", 2), "He can spare a third one")
        assertNull(roomFor(carrying(Stack("radio", 30), Stack("firstaid", 2)), "dhaal"), "Only the radios would make the room")
        assertNull(roomFor(carrying(), "banana"))
        assertNull(roomFor(carrying(), "ak"))
        val print = small.bag.map { it.itemId to it.count }
        roomFor(small, "dhaal")
        assertEquals(print, small.bag.map { it.itemId to it.count }, "Asking changes nothing")
    }

    /**
     * Trades as a screen must: the last drop goes out with the take, and after any other drop he asks again.
     * Answers with the presses it took.
     */
    private fun tradeUnderfoot(world: World, wanted: Long): Int {
        val item = world.items.single { it.id == wanted }
        // A take of a part would lower the count of the pile.
        val count = item.count
        for (press in 1..20) {
            val drops = assertNotNull(roomFor(world.soldier, item.itemId, count), "Nothing helps at press $press")
            Rules.BASE.step(world, Input(dropPack = drops.firstOrNull(), take = wanted.takeIf { drops.size <= 1 }))
            if (drops.size <= 1) {
                assertTrue(Event.Picked(item.itemId, count) in world.events, "$drops made too little room")
                return press
            }
            Rules.BASE.step(world, Input())
        }
        error("He never gets it")
    }

    @Test
    fun `Pack · rounds underfoot take the freed room unless the take comes with the drop`() {
        fun world() = World(seed = 7, size = Size(60.0, 120.0), soldier = soldier(Calibre.MM556 to 50), nextId = 100).also {
            it.soldier.bag += listOf(Stack("medkit", 2), Stack("medkit", 2), Stack("bandage", 1))
            it.addItem("ammo_5.56_ball", it.soldier.pos, 80)
            it.addItem("claymore", it.soldier.pos, 2)
        }
        val apart = world()
        val claymores = apart.items.last().id
        val drop = assertNotNull(roomFor(apart.soldier, "claymore", 2)).single()
        assertEquals(DropPack("ammo_5.56_ball", 40), drop, "20 points, and two medkits weigh 24")
        for (input in listOf(Input(dropPack = drop), Input(), Input(take = claymores))) Rules.BASE.step(apart, input)
        assertEquals(2, apart.items.single { it.id == claymores }.count, "The rounds were quicker")

        val together = world()
        Rules.BASE.step(together, Input(dropPack = drop, take = claymores))
        assertNull(together.items.find { it.id == claymores })
        assertEquals(2, together.soldier.bag.single { it.itemId == "claymore" }.count)
    }

    @Test
    fun `Pack · asking again after each drop always ends with the mission item, whatever lies underfoot`() {
        val fillers = ITEM_ROWS.filter { it.kind != ItemKind.WEAPON && it.wear == null && it.kind != ItemKind.INTEL && it.id != "claymore" && it.tenths > 0 }
        val rng = Rng(11)
        val presses = mutableListOf<Int>()
        for (pack in 0..3) repeat(500) { run ->
            val soldier = soldier()
            soldier.pack = pack
            val scattered = run % 2 == 1
            var tries = 0
            while (tries++ < 60) {
                val row = rng.pick(fillers)
                // Every second man has a little of many things, so no single kind is enough.
                if (scattered && (row.calibre != null || row.tenths > 80 || soldier.bag.any { it.itemId == row.id })) continue
                addToBag(soldier, row.id, minOf(soldier.room(row), if (scattered) 1 else 1 + rng.below(row.stack)))
            }
            val world = World(seed = 7, size = Size(60.0, 120.0), soldier = soldier, nextId = 100)
            for (calibre in listOf("5.56", "9mm")) repeat(3) { world.addItem("ammo_${calibre}_ball", soldier.pos, 1 + rng.below(if (scattered) 8 else 80)) }
            // He has stood there for a moment, so the rounds have filled every gap.
            Rules.BASE.step(world, Input())
            val (id, count) = rng.pick(listOf("claymore" to 2, "radio" to 1, "intel" to 1, "key" to 1))
            val wanted = world.addItem(id, soldier.pos, count)
            presses += tradeUnderfoot(world, wanted)
            assertEquals(count, soldier.bag.filter { it.itemId == id }.sumOf { it.count }, "Pack $pack, run $run, $id")
            assertTrue(soldier.carriedWeight <= packCapacity(pack))
        }
        assertTrue(presses.count { it > 1 } > 30, "Too few runs needed more than one drop")
    }

    /** Nobody to fight and nothing on the ground. */
    private fun bare() = SCENARIOS.getValue("range")().copy(items = emptyList(), foes = emptyList()).world(seed = 7)

    @Test
    fun `Pack · he is not told to give up the rounds a late belt keeps when something else will do`() {
        val world = bare()
        val soldier = world.soldier
        for (calibre in Calibre.entries) soldier.ammo.take(calibre, calibre.carry)
        soldier.ammo.add(Calibre.MM762, 5)
        soldier.bag += listOf(Stack("medkit", 2), Stack("medkit", 2), Stack("medkit", 2))
        val gun = world.newGun(Weapon.LMG, rounds = 0)
        soldier[Slot.LONG0] = gun
        soldier.action = Action.Reload(gun.serial, ReloadStage.MID, 20)
        val drops = checkNotNull(roomFor(soldier, "cutter"))
        Rules.BASE.step(world, Input(dropPack = drops.single(), holdFire = true))
        assertEquals(listOf<Event>(Event.Dropped(drops[0].itemId, drops[0].count)), world.events.filterIsInstance<Event.Dropped>(), "$drops")
    }

    @Test
    fun `Pack · a part that goes onto a gun he carries asks for no room`() {
        val world = bare()
        val soldier = world.soldier
        for (slot in Slot.entries) if (slot != Slot.KHUKRI) soldier[slot] = null
        soldier.hand = Slot.KHUKRI
        for (calibre in Calibre.entries) soldier.ammo.take(calibre, calibre.carry)
        soldier.bag += Stack("painkiller", 75)
        val room = listOf(DropPack("painkiller", itemRow(SUPPRESSOR)!!.tenths / 10))
        assertEquals(room, roomFor(soldier, SUPPRESSOR), "No gun of his takes it")
        soldier[Slot.SIDE] = world.newGun(Weapon.PISTOL)
        assertEquals(emptyList(), roomFor(soldier, SUPPRESSOR), "It goes onto the pistol")
        assertEquals(room, roomFor(soldier, SUPPRESSOR, 2), "The second one goes into the pack")
        soldier[Slot.SIDE]!!.attachments += SUPPRESSOR
        assertEquals(room, roomFor(soldier, SUPPRESSOR), "The pistol has one")
    }

    /** The example of the pack screen in FOR-CODEX.md. */
    @Test
    fun `Pack · a refusal for the weight is enough for the screen to offer an exchange, and one press makes it`() {
        val world = bare()
        val soldier = world.soldier
        for (calibre in Calibre.entries) soldier.ammo.take(calibre, calibre.carry)
        for (id in listOf("medkit", "painkiller")) addToBag(soldier, id, soldier.room(itemRow(id)!!))
        val radio = world.addItem("radio", soldier.pos)
        Rules.BASE.step(world, Input(take = radio))
        val refused = world.events.filterIsInstance<Event.PackRefused>().single()
        assertEquals(Event.PackRefused("radio", Refusal.HEAVY), refused)
        val drops = assertNotNull(roomFor(soldier, refused.itemId))
        assertEquals(1, drops.size)
        // He reads the offer and lets go of the first press meanwhile.
        Rules.BASE.step(world, Input())
        Rules.BASE.step(world, Input(dropPack = drops.single(), take = radio))
        assertEquals(setOf<Event>(Event.Dropped(drops.single().itemId, drops.single().count), Event.Picked("radio", 1)), world.events.toSet())
        assertEquals(1, soldier.bag.single { it.itemId == "radio" }.count)
    }

    @Test
    fun `Pack · room is asked for the wanted thing only`() {
        val soldier = bare().soldier
        soldier.bag += Stack("painkiller", 30)
        assertEquals(emptyList(), roomFor(soldier, "key"), "Papers and keys fit though he carries too much")
        assertNull(roomFor(soldier, "vest1"), "A vest is worn")
        soldier.bag.clear()
        for (calibre in Calibre.entries) soldier.ammo.take(calibre, calibre.carry)
        soldier.bag += Stack("dhaal", 2)
        soldier.bag += Stack("firstaid", 2)
        assertEquals(listOf(DropPack("dhaal", 1)), roomFor(soldier, "medkit", 2), "21 points are missing")
        assertNull(roomFor(soldier, "dhaal"), "Giving up his shields for shields is no exchange")
        soldier.bag.clear()
        soldier.ammo.add(Calibre.MM762, 120)
        assertNull(roomFor(soldier, "ammo_7.62_ap", 30), "Rounds of one calibre are one reserve")
        soldier.bag += Stack("medkit", 1)
        soldier.pack = 3
        assertNull(roomFor(soldier, "ammo_7.62_ball", 31), "The calibre holds 150")
    }

    @Test
    fun `Pack · rounds he has only just reached do not come before the drop and the take`() {
        val world = bare()
        val soldier = world.soldier
        for (calibre in Calibre.entries) soldier.ammo.take(calibre, calibre.carry)
        soldier.bag += listOf(Stack("medkit", 2), Stack("medkit", 2), Stack("bandage", 5))
        world.addItem("ammo_5.56_ball", soldier.pos, 80)
        val claymores = world.addItem("claymore", soldier.pos, 2)
        // 17 points are free, and the rounds would fill them all.
        val drop = checkNotNull(roomFor(soldier, "claymore", 2)).single()
        assertEquals(DropPack("bandage", 2), drop)
        Rules.BASE.step(world, Input(dropPack = drop, take = claymores))
        assertEquals(2, soldier.bag.filter { it.itemId == "claymore" }.sumOf { it.count })
    }

    @Test
    fun `Pack · an absurd count never fits`() {
        val soldier = bare().soldier
        for (count in listOf(1_000, 100_000_000, Int.MAX_VALUE)) for (id in listOf("medkit", "dhaal", "ammo_5.56_ball", "ammo_7.62_ball")) {
            assertNull(roomFor(soldier, id, count), "$count of $id")
        }
        for (count in listOf(0, -1, Int.MIN_VALUE)) assertFailsWith<IllegalArgumentException> { roomFor(soldier, "medkit", count) }
    }

    @Test
    fun `Pack · a late belt keeps one round of its own calibre and no more`() {
        val world = bare()
        val soldier = world.soldier
        val gun = world.newGun(Weapon.LMG, rounds = 0)
        soldier[Slot.LONG0] = gun
        fun asked(radios: Int, rifle: Int, ticksLeft: Int, wanted: String): List<DropPack>? {
            for (calibre in Calibre.entries) soldier.ammo.take(calibre, calibre.carry)
            soldier.ammo.add(Calibre.MM762, 5)
            soldier.ammo.add(Calibre.MM556, rifle)
            soldier.bag.clear()
            soldier.bag += Stack("radio", radios)
            soldier.action = Action.Reload(gun.serial, ReloadStage.MID, ticksLeft)
            assertEquals(75.0, soldier.carriedWeight, 1e-9)
            return roomFor(soldier, wanted)
        }
        assertEquals(listOf(DropPack("ammo_7.62_ball", 2)), asked(36, 0, 20, "painkiller"), "Only the last round is kept")
        assertEquals(listOf(DropPack("ammo_5.56_ball", 8)), asked(34, 8, 20, "cloak"), "Rounds of another calibre may all go")
        assertEquals(listOf(DropPack("ammo_7.62_ball", 5)), asked(36, 0, reloadTicks(Weapon.LMG), "cutter"), "An early reload can be given up")
    }
}
