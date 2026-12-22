package app.sherdil.ai.n026

import app.sherdil.rules.Body
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.fingerprint
import app.sherdil.rules.shootAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class MoraleTest {
    private val below = FakeBelow()
    private var shooting = {}
    private val rules = Rules.BASE.with(Stage.FIRE) { shooting() }.withMorale(below)
    private val world = field()

    /** Adds a squad in a row along the north of the field. */
    private fun squad(id: Long, vararg kinds: FoeKind): List<Long> {
        val men = kinds.mapIndexed { index, kind -> world.addFoe(kind, Vec2(40.0 + index, 30.0)) }
        below.squads += Roster(id, men)
        return men
    }

    private fun squad(id: Long, size: Int) = squad(id, *Array(size) { FoeKind.BANDOOKCHI })

    private fun morale(squad: Long) = Morale.of(world)[squad]?.morale

    private fun tick(shots: () -> Unit = {}) {
        shooting = shots
        rules.step(world, Input())
    }

    /** A real round that always finds him. */
    private fun shoot(man: Long, by: Body = world.soldier) = shootAt(world, by, Weapon.INSAS, world.foe(man)!!, chance = 1.0)

    private fun kill(man: Long, by: Body = world.soldier) {
        world.foe(man)!!.hp = 1.0
        shoot(man, by)
    }

    @Test
    fun `Morale · a squad starts at a hundred`() {
        squad(1, size = 3)
        squad(2, size = 6)
        tick()
        assertEquals(listOf<Double?>(100.0, 100.0), listOf(morale(1), morale(2)))
        assertEquals(listOf<Int?>(3, 6), listOf(Morale.of(world)[1]?.size, Morale.of(world)[2]?.size))

        below.squads = below.squads.map { Roster(it.id, it.men.drop(1)) }
        tick()
        assertEquals(3, Morale.of(world)[1]?.size, "A squad remembers how many it was")
        assertEquals(world.fingerprint(), world.copy().fingerprint())
        val without = world.copy().also { it.parts[Morale.NAME] = Morale() }
        assertNotEquals(world.fingerprint(), without.fingerprint())

        val amounts = with(Nerve) { listOf(START, DEATH, CROSSFIRE, SARDAR, SARDAR_FLOOR, GRENADE, HELP, RECOVER, SHAKEN, BROKEN) }
        assertEquals(listOf(100.0, 80.0, 10.0, 40.0, 31.0, 10.0, 25.0, 1.0, 30.0, 15.0), amounts)
    }

    @Test
    fun `Morale · a death costs its share`() {
        val four = squad(1, size = 4)
        val eight = squad(2, size = 8)
        tick { kill(four[0]) }
        assertEquals(listOf<Double?>(80.0, 100.0), listOf(morale(1), morale(2)))
        tick()
        assertEquals(80.0, morale(1), "One death counts once")

        // The squad below may forget a man as soon as he falls, and another man's bullet hurts just as much.
        tick {
            kill(four[1])
            kill(eight[0], by = world.foe(eight[1])!!)
            below.squads = listOf(Roster(1, four.drop(2)), Roster(2, eight.drop(1)))
        }
        assertEquals(listOf<Double?>(60.0, 90.0), listOf(morale(1), morale(2)))

        Morale.of(world)[1]!!.morale = 5.0
        tick { kill(four[2]) }
        assertEquals(0.0, morale(1))
    }

    @Test
    fun `Morale · a man without a squad is a squad of one`() {
        val pair = squad(1, size = 2)
        val loner = world.addFoe(FoeKind.PEHREDAR, Vec2(60.0, 30.0))
        val dead = world.addFoe(FoeKind.PEHREDAR, Vec2(62.0, 30.0))
        world.foe(dead)!!.hp = 0.0
        tick()
        assertEquals(1 to 100.0, Morale.of(world)[-loner - 1]?.let { it.size to it.morale })
        assertNull(Morale.of(world)[-dead - 1])
        tick { kill(loner) }
        assertEquals(listOf<Double?>(20.0, 100.0), listOf(morale(-loner - 1), morale(1)))

        // His new squad pays for him, not the one he left.
        val last = world.addFoe(FoeKind.PEHREDAR, Vec2(64.0, 30.0))
        tick()
        below.squads = listOf(Roster(1, pair + last))
        tick { kill(last) }
        assertEquals(listOf<Double?>(100.0, 60.0), listOf(morale(-last - 1), morale(1)))
    }
}
