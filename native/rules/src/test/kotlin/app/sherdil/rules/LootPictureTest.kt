package app.sherdil.rules

import app.sherdil.rules.tools.Picture
import app.sherdil.rules.tools.ink
import app.sherdil.rules.tools.loadText
import app.sherdil.rules.tools.loot
import app.sherdil.rules.tools.lootGround
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LootPictureTest {
    private val place = Vec2(15.0, 5.0)

    /** Which pixels around a thing on the ground have the colour of its tier. */
    private fun mark(itemId: String): Set<Pair<Int, Int>> {
        val world = lootGround()
        world.items.clear()
        world.addItem(itemId, place)
        val picture = Picture(world).loot(world)
        val ink = itemRow(itemId)!!.tier.ink.rgb
        val x = picture.x(place).toInt()
        val y = picture.y(place).toInt()
        return buildSet { for (dx in -14..14) for (dy in -14..14) if (picture.image.getRGB(x + dx, y + dy) == ink) add(dx to dy) }
    }

    @Test
    fun `Picture · every tier has its own colour and its own shape`() {
        assertEquals(4, Tier.entries.map { it.ink }.toSet().size)
        val marks = listOf("bandage", "frag", "medkit", "sniper").map(::mark)
        for (mark in marks) assertTrue(mark.size > 60, "${mark.size} pixels are too few to see")
        for ((index, one) in marks.withIndex()) for (other in marks.drop(index + 1)) {
            assertTrue((one - other).size + (other - one).size > 30, "Two tiers look alike without their colours")
        }
        assertEquals(marks[0], mark("chai"), "One tier is one shape")
    }

    @Test
    fun `Picture · the load is written as it is`() {
        val soldier = lootGround().soldier
        assertEquals("Jhola: 61 / 75", loadText(soldier))
        soldier.pack = 3
        soldier.ammo.add(Calibre.MM9, 1)
        assertEquals("Jhola: 61.3 / 270", loadText(soldier))
    }

    @Test
    fun `Picture · the loot scene has things of every tier`() =
        assertEquals(Tier.entries.toSet(), lootGround().items.map { itemRow(it.itemId)!!.tier }.toSet())
}
