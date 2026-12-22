package app.sherdil.rules

import app.sherdil.rules.scenarios.range
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AmmoTest {
    @Test
    fun `Ammo · seven calibres match the table`() {
        val table = Design.table("ammo").asJsonObject.need("calibres").asJsonObject.entrySet().associate { (id, row) ->
            id to (row.asJsonObject.number("weight") to row.asJsonObject.number("carry"))
        }
        assertEquals(7, table.size)
        assertEquals(table, Calibre.entries.associate { it.id to (it.weight to it.carry.toDouble()) })
    }

    @Test
    fun `Ammo · a weapon takes only its calibre`() {
        val authored = Design.table("weapons").asJsonArray.associate { row ->
            val calibre = row.asJsonObject.need("cal")
            row.asJsonObject.need("id").asString to if (calibre.isJsonNull) emptyList() else listOf(calibre.asString)
        }
        assertEquals(12, authored.size)
        assertEquals(emptyList(), authored["khukri"])
        assertEquals(authored, Weapon.entries.associate { gun -> gun.id to Calibre.entries.filter(gun::accepts).map { it.id } })
    }

    private fun Reserve.all() = Calibre.entries.associateWith { this[it] }

    @Test
    fun `Ammo · reserve stops at the carry limit`() {
        val ammo = range().world(seed = 7).soldier.ammo
        val start = Calibre.entries.associateWith { 0 } + mapOf(Calibre.MM556 to 90, Calibre.MM9 to 26)
        assertEquals(start, ammo.all())

        assertEquals(0, ammo.add(Calibre.MM556, 10))
        assertEquals(150, ammo.add(Calibre.MM556, 200), "What does not fit comes back")
        assertEquals(start + (Calibre.MM556 to 150), ammo.all(), "The other calibres stay as they were")
        assertEquals(start, range().world(seed = 7).soldier.ammo.all(), "Another soldier has his own rounds")

        val copy = ammo.copy()
        ammo.take(Calibre.MM556, 5)
        copy.take(Calibre.MM9, 1)
        assertEquals(listOf(145, 26, 150, 25), listOf(ammo, copy).flatMap { listOf(it[Calibre.MM556], it[Calibre.MM9]) }, "A copy shares nothing")

        for (calibre in Calibre.entries) {
            val pocket = Reserve(calibre to calibre.carry - 1)
            assertEquals(1, pocket.add(calibre, 2))
            assertEquals(1, pocket.add(calibre, 1), "Full")
            assertEquals(calibre.carry, pocket[calibre])
            assertEquals(calibre.carry, pocket.take(calibre, calibre.carry + 5), "Only what is there comes out")
            assertEquals(0, pocket[calibre])
        }
        assertFailsWith<IllegalArgumentException> { ammo.add(Calibre.MM556, -1) }
        assertFailsWith<IllegalArgumentException> { ammo.take(Calibre.MM556, -1) }
    }

    /** A soldier who carries this many 5.56 rounds and nothing else in reserve. */
    private fun carrying(rounds: Int) = range().world(seed = 7).also { world ->
        val ammo = world.soldier.ammo
        for (calibre in Calibre.entries) ammo.take(calibre, calibre.carry)
        ammo.add(Calibre.MM556, rounds)
    }

    /** What one second of sprinting takes from him. */
    private fun sprintCost(rounds: Int): Double {
        val world = carrying(rounds)
        repeat(TICKS_PER_SECOND) { Rules.BASE.step(world, Input(my = -1.0, sprint = true)) }
        return Player.STAMINA - world.soldier.stamina
    }

    @Test
    fun `Ammo · rounds weigh on the load`() {
        val capacity = 75.0
        for ((id, row) in Design.table("ammo").asJsonObject.need("calibres").asJsonObject.entrySet()) {
            val calibre = Calibre.entries.first { it.id == id }
            val world = carrying(0)
            world.soldier.ammo.add(calibre, 2)
            assertEquals(2 * row.asJsonObject.number("weight") / capacity, world.soldier.load, 1e-9, id)
        }
        assertEquals(100 * 0.5 / capacity, carrying(100).soldier.load, 1e-9)
        assertEquals(130 * 0.5 / capacity, carrying(130).soldier.load, 1e-9)

        assertEquals(12.0, sprintCost(120), 1e-9, "Four fifths is not yet too much")
        assertEquals(15.0, sprintCost(122), 1e-9)
        assertEquals(15.0, sprintCost(130), 1e-9)

        val guns = carrying(100).soldier
        val load = guns.load
        guns[Slot.LONG0] = null
        guns[Slot.SIDE]?.rounds = 0
        assertEquals(load, guns.load, "Guns and the rounds inside them weigh nothing here")
    }
}
