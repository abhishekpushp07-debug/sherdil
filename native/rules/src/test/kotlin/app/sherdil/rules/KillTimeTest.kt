package app.sherdil.rules

import app.sherdil.rules.tools.Tables
import app.sherdil.rules.tools.VestRow
import app.sherdil.rules.tools.expect
import app.sherdil.rules.tools.killTimes
import app.sherdil.rules.tools.measure
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KillTimeTest {
    private val tables = Tables(File(System.getProperty("repo"), "design2"))
    private fun gun(id: String) = tables.guns.single { it.id == id }

    @Test
    fun `Range2 · head hits shorten the kill`() {
        val dmr = gun("dmr")
        assertEquals(0.4, dmr.head, "Still and scoped")
        val bodyOnly = expect(dmr.copy(head = 0.0), metres = 90.0)
        assertTrue(expect(dmr, metres = 90.0).seconds < 0.9 * bodyOnly.seconds)
        assertTrue(measure(Weapon.DMR, metres = 90.0, trials = 2000).seconds < 0.9 * bodyOnly.seconds, "In the game too")

        val rows = killTimes(tables, vest = 0)
        assertEquals(9 to 27, rows.map { it.weapon }.toSet().size to rows.size)
        assertEquals(emptyList(), rows.flatMap { it.problems })
    }

    @Test
    fun `Range2 · a vest lengthens the kill`() {
        assertEquals(listOf(null, VestRow(0.30, 120.0), VestRow(0.40, 170.0), VestRow(0.55, 240.0)), tables.vests)
        val insas = gun("insas")
        fun seconds(level: ArmourLevel?) = measure(Weapon.INSAS, metres = 45.0, trials = 2000, level).seconds
        assertTrue(seconds(ArmourLevel.TWO) > 1.2 * seconds(null))
        assertTrue(expect(insas, metres = 45.0, tables.vests[2]).seconds > 1.2 * expect(insas, metres = 45.0).seconds)

        val rows = killTimes(tables, vest = 2)
        assertEquals(27, rows.size)
        assertTrue(rows.all { " vest 2 " in it.toString() })
        assertEquals(emptyList(), rows.flatMap { it.problems })
        // The check must notice a man who was dressed for only one of the two.
        assertTrue(rows.map { it.copy(expected = expect(gun(it.weapon), it.metres)) }.any { it.problems.isNotEmpty() })
    }
}
