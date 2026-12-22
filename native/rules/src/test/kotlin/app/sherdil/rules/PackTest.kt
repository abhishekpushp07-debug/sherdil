package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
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
}
