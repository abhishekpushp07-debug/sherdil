package app.sherdil.rules

import app.sherdil.rules.tools.KillTimeRow
import app.sherdil.rules.tools.Measured
import app.sherdil.rules.tools.Tables
import app.sherdil.rules.tools.VestRow
import app.sherdil.rules.tools.expect
import app.sherdil.rules.tools.killTimeProblems
import app.sherdil.rules.tools.killTimes
import app.sherdil.rules.tools.measure
import app.sherdil.rules.tools.tableProblems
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
        assertEquals(emptyList(), killTimeProblems(tables.guns, rows))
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
        assertEquals(emptyList(), killTimeProblems(tables.guns, rows))
        // Both sides wear the vest that was asked for.
        val worn = killTimes(tables, vest = 2, only = "insas", trials = 200)[1]
        assertEquals(measure(Weapon.INSAS, metres = 45.0, trials = 200, ArmourLevel.TWO), worn.real)
        assertEquals(expect(insas, metres = 45.0, tables.vests[2]), worn.expected)
        // The check must notice a man who was dressed for only one of the two.
        assertTrue(rows.map { it.copy(expected = expect(gun(it.weapon), it.metres)) }.any { it.problems.isNotEmpty() })
    }

    @Test
    fun `Range2 · the check names what is missing, unreal, unfinished or too far off`() {
        val dmr = gun("dmr")
        val said = Measured(shots = 100, hits = 50, seconds = 2.0, spent = 100)
        fun problems(real: Measured) =
            killTimeProblems(listOf(dmr), dmr.distances.map { KillTimeRow("dmr", it, vest = 0, if (it == 90.0) real else said, said) })

        assertEquals(emptyList(), problems(said.copy(hits = 54, seconds = 2.19)), "Less than ten percent is allowed")
        assertEquals(listOf("dmr at 90 m, vest 0: hit rate 0.56, expected 0.5"), problems(said.copy(hits = 56)))
        assertEquals(listOf("dmr at 90 m, vest 0: seconds 1.79, expected 2.0"), problems(said.copy(seconds = 1.79)))
        assertEquals(listOf("dmr at 90 m, vest 0: seconds NaN, expected 2.0"), problems(said.copy(seconds = Double.NaN)))
        assertEquals(listOf("dmr at 90 m, vest 0: hit rate NaN, expected 0.5"), problems(said.copy(shots = 0, hits = 0, spent = 0)))
        assertEquals(listOf("dmr at 90 m, vest 0: 3 duels never ended"), problems(said.copy(timeouts = 3)))
        assertEquals(listOf("dmr at 90 m, vest 0: spent 99 rounds on 100 shots"), problems(said.copy(spent = 99)))
        assertEquals(listOf("dmr at 90 m, vest 0: 1 dry events"), problems(said.copy(dry = 1)))
        assertEquals(listOf("dmr at 90 m, vest 0: 2 reload events"), problems(said.copy(reloads = 2)))
        val once = dmr.distances.map { KillTimeRow("dmr", it, vest = 0, said, said) }
        assertEquals(listOf("dmr at 145 m: 2 rows, expected 1"), killTimeProblems(listOf(dmr), once + once.last()))
        val stray = KillTimeRow("dmr", 50.0, vest = 0, said.copy(seconds = 99.0), said)
        assertEquals(listOf("dmr at 50 m: not asked for"), killTimeProblems(listOf(dmr), once + stray))
        assertEquals(listOf("ak at 45 m: not asked for"), killTimeProblems(listOf(dmr), once + once[0].copy(weapon = "ak")))
        assertEquals(3, killTimeProblems(listOf(dmr), emptyList()).size)
        assertEquals("dmr at 45 m: 0 rows, expected 1", killTimeProblems(listOf(dmr), emptyList()).first())

        // The tick is for seconds only, so two hits too many in a hundred still count when ten are expected.
        val poor = said.copy(hits = 10)
        assertEquals(1, KillTimeRow("dmr", 90.0, vest = 0, poor.copy(hits = 12), poor).problems.size)
        assertEquals(3, measure(Weapon.PISTOL, metres = 60.0, trials = 3).timeouts, "Too far to hit, so no duel ends")
        // A kill in a tenth of a second is judged by the tick, because ten percent of it is less than one.
        val quick = said.copy(seconds = 0.1)
        fun off(by: Double) = KillTimeRow("dmr", 90.0, vest = 0, quick.copy(seconds = 0.1 + by), quick).problems.size
        assertEquals(0 to 1, off(0.033) to off(0.034))
    }

    @Test
    fun `Range2 · every duel ends in a kill, with a counted supply and no reload`() {
        for (weapon in listOf(Weapon.INSAS, Weapon.PISTOL)) {
            val real = measure(weapon, metres = 20.0, trials = 200)
            assertEquals(200, real.kills)
            assertTrue(real.hits in 200 until real.shots, "$real")
            assertEquals(real.shots, real.spent)
            assertEquals(listOf(0, 0, 0), listOf(real.timeouts, real.dry, real.reloads))
        }
        val lost = measure(Weapon.PISTOL, metres = 60.0, trials = 3)
        assertEquals(0 to 3, lost.kills to lost.timeouts)
        assertEquals(lost.shots, lost.spent)
    }

    @Test
    fun `Range2 · half the authored damage fails every row of that gun`() {
        val insas = gun("insas")
        val weak = killTimes(tables, vest = 0, only = "insas").map { it.copy(expected = expect(insas.copy(damage = insas.damage / 2), it.metres)) }
        assertEquals(listOf("insas at 22.5 m", "insas at 45 m", "insas at 77.5 m"), killTimeProblems(listOf(insas), weak).map { it.substringBefore(",") })
    }

    @Test
    fun `Range2 · a gun missing from the table or from the rules is named`() {
        assertEquals(9, tables.guns.size)
        assertEquals(emptyList(), tableProblems(tables.guns))
        assertEquals(listOf("ak is missing from the table"), tableProblems(tables.guns.filter { it.id != "ak" }))
        val stray = gun("ak").copy(id = "musket")
        assertEquals(listOf("musket is missing from the rules"), tableProblems(tables.guns + stray))
    }
}
