package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals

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
}
