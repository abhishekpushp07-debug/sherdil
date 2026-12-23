package app.sherdil.rules

import app.sherdil.rules.tools.Picture
import app.sherdil.rules.tools.ink
import app.sherdil.rules.tools.loadText
import app.sherdil.rules.tools.loot
import app.sherdil.rules.tools.lootGround
import java.awt.Color
import java.io.File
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


    @Test
    fun `Picture · everything lies there as grey, green, blue or gold`() {
        val world = lootGround()
        val picture = Picture(world).loot(world)
        for (item in world.items) {
            val seen = Color(picture.image.getRGB(picture.x(item.pos).toInt(), picture.y(item.pos).toInt()))
            val hue = Color.RGBtoHSB(seen.red, seen.green, seen.blue, null)[0] * 360
            val name = when {
                seen.blue - seen.red in 0..25 -> Tier.AAM
                hue in 90f..150f -> Tier.ACHHA
                hue in 200f..240f -> Tier.DURLABH
                hue in 35f..55f -> Tier.KHAAS
                else -> null
            }
            assertEquals(itemRow(item.itemId)?.tier, name, item.itemId)
        }
    }

    @Test
    fun `Picture · the load is in the bottom left corner`() {
        fun ink(change: (World) -> Unit): List<Int> {
            val world = lootGround().also(change)
            val picture = Picture(world).loot(world)
            picture.write(File.createTempFile("loot", ".png").also { it.deleteOnExit() })
            val bottom = picture.y(Vec2(0.0, world.size.h)).toInt()
            return (0..150).flatMap { x -> (bottom - 25 until bottom).map { y -> picture.image.getRGB(x, y) } }
        }
        val light = ink {}
        assertTrue(light.toSet().size > 1, "Nothing is written there")
        assertTrue(light != ink { it.soldier.pack = 3 }, "It does not follow the soldier")
    }
}
