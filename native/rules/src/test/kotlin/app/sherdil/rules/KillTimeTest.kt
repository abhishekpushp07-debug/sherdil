package app.sherdil.rules

import app.sherdil.rules.tools.Tables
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

        val rows = killTimes(tables)
        assertEquals(9 to 27, rows.map { it.weapon }.toSet().size to rows.size)
        assertEquals(emptyList(), rows.flatMap { it.problems })
    }
}
