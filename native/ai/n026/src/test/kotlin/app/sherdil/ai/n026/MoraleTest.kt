package app.sherdil.ai.n026

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class MoraleTest {
    private val below = FakeBelow()
    private val rules = Rules.BASE.withMorale(below)
    private val world = field()

    /** Adds a squad in a row along the north of the field. */
    private fun squad(id: Long, vararg kinds: FoeKind): List<Long> {
        val men = kinds.mapIndexed { index, kind -> world.addFoe(kind, Vec2(40.0 + index, 30.0)) }
        below.squads += Roster(id, men)
        return men
    }

    private fun squad(id: Long, size: Int) = squad(id, *Array(size) { FoeKind.BANDOOKCHI })

    private fun morale(squad: Long) = Morale.of(world)[squad]?.morale

    @Test
    fun `Morale · a squad starts at a hundred`() {
        squad(1, size = 3)
        squad(2, size = 6)
        rules.step(world, Input())
        assertEquals(listOf<Double?>(100.0, 100.0), listOf(morale(1), morale(2)))
        assertEquals(listOf<Int?>(3, 6), listOf(Morale.of(world)[1]?.size, Morale.of(world)[2]?.size))

        below.squads = below.squads.map { Roster(it.id, it.men.drop(1)) }
        rules.step(world, Input())
        assertEquals(3, Morale.of(world)[1]?.size, "A squad remembers how many it was")
        assertEquals(world.fingerprint(), world.copy().fingerprint())
        val without = world.copy().also { it.parts[Morale.NAME] = Morale() }
        assertNotEquals(world.fingerprint(), without.fingerprint())

        val amounts = with(Nerve) { listOf(START, DEATH, CROSSFIRE, SARDAR, SARDAR_FLOOR, GRENADE, HELP, RECOVER, SHAKEN, BROKEN) }
        assertEquals(listOf(100.0, 80.0, 10.0, 40.0, 31.0, 10.0, 25.0, 1.0, 30.0, 15.0), amounts)
    }
}
