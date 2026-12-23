package app.sherdil.ai.n026

import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Holding
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.distanceToLine
import kotlin.test.Test
import kotlin.test.assertEquals

class TiedLineTest {
    private val rules = Rules.BASE.withMorale()
    private val prisonerAt = Vec2(50.0, 48.6)

    /** What he did in two seconds against an armed man who stands straight behind the prisoner. */
    private data class Fight(val roundsPastHim: Int, val holding: Holding?)

    private fun fight(tie: Boolean, metresBack: Double): Fight {
        val prisoner = Foe(1, FoeKind.BANDOOKCHI, prisonerAt, 100.0, Routine.Stand).apply { surrendered = true }
        val world = World(7, Size(100.0, 100.0), Soldier(0, Vec2(50.0, 50.0), 100.0), nextId = 100, foes = listOf(prisoner))
        world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS)
        repeat(TIE_TICKS + 5) { rules.step(world, Input(tie = tie)) }
        assertEquals(if (tie) mapOf(1L to TiedMan(prisonerAt, 0.0)) else emptyMap(), Morale.of(world).tied)
        assertEquals(!tie, world.foe(1) != null)

        // He steps back, and an armed man comes up straight behind the prisoner.
        world.soldier.pos = Vec2(50.0, 50.0 + metresBack)
        world.foes += Foe(2, FoeKind.BANDOOKCHI, Vec2(50.0, 35.0), 100_000.0, Routine.Stand)
        var past = 0
        var holding: Holding? = null
        repeat(60) {
            rules.step(world, Input(tap = 2))
            past += world.events.filterIsInstance<Event.Shot>().count { it.who == 0L && distanceToLine(prisonerAt, it.from, it.to) <= 1.0 }
            holding = world.soldier.holding ?: holding
        }
        return Fight(past, holding)
    }

    @Test
    fun `Morale · a prisoner in the line holds his fire before he is tied`() {
        for (back in listOf(0.0, 10.0)) assertEquals(Fight(0, Holding.PRISONER), fight(tie = false, back), "$back m back")
    }

    @Test
    fun `Morale · a tied man in the line holds his fire too`() {
        for (back in listOf(0.0, 10.0)) assertEquals(Fight(0, Holding.PRISONER), fight(tie = true, back), "$back m back")
    }
}
