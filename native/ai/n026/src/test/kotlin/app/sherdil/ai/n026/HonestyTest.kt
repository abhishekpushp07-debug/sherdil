package app.sherdil.ai.n026

import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.assertNoCheating
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.test.Test
import kotlin.test.assertEquals

/** A man who loses his nerve acts on what he knows, never on where the soldier really is. */
class HonestyTest {
    private val rules = Rules.BASE.withMorale()

    /** His squad's nerve falls to this in the next tick. */
    private fun World.fall(morale: Double) {
        Morale.of(this)[1]!!.morale = morale
        rules.step(this, Input())
    }

    /** Where the weaker of two men runs while the soldier hides at one place and they remember another. */
    private fun wayOut(soldier: Vec2, remembered: Vec2?): Vec2 {
        val world = field(Vec2(20.0, 40.0), Vec2(81.0, 40.0))
        for (x in listOf(30.0, 69.0)) world.addCover(CoverKind.BRICK_WALL, Shape.Box(x, 30.0, 1.0, 20.0))
        world.soldier.pos = soldier
        val men = world.bringIn(FoeKind.BANDOOKCHI to Vec2(50.0, 40.0), FoeKind.BANDOOKCHI to Vec2(52.0, 40.0))
        remembered?.let { for (man in men) Senses.of(world)[world.foe(man)!!].heard = Heard(it, world.tick, radius = 60.0, blur = 0.0) }
        rules.step(world, Input())
        world.fall(30.0)
        assertEquals(false, Senses.of(world)[world.foe(men[0])!!].seesNow)
        return Morale.of(world).fleeing.getValue(men[0]).to
    }

    @Test
    fun `Izzat · a runner turns away from the place he knows and not from the one who hides`() {
        val (west, east) = Vec2(20.0, 40.0) to Vec2(81.0, 40.0)
        for (hiding in listOf(Vec2(25.0, 40.0), Vec2(75.0, 40.0))) {
            assertEquals(west, wayOut(hiding, remembered = null), "He knows of nobody, so he takes the nearest")
            assertEquals(east, wayOut(hiding, remembered = Vec2(40.0, 40.0)), "He hides at $hiding")
            assertEquals(west, wayOut(hiding, remembered = Vec2(60.0, 40.0)), "He hides at $hiding")
        }
    }

    @Test
    fun `Izzat · nobody gives up to a man he has not seen`() {
        val world = field(Vec2(50.0, 2.0))
        val man = world.bringIn(FoeKind.BANDOOKCHI to Vec2(50.0, 40.0)).single()
        rules.step(world, Input())
        world.foe(man)!!.heading = 0.0
        world.fall(10.0)
        assertEquals(false, world.foe(man)!!.surrendered, "The soldier stands ten metres behind his back")
        assertEquals(setOf(man), Morale.of(world).fleeing.keys)

        world.soldier.pos = Vec2(50.0, 25.0)
        val seen = (1..120).first {
            rules.step(world, Input())
            Senses.of(world)[world.foe(man)!!].seesNow
        }
        assertEquals(true, world.foe(man)!!.surrendered, "He gives up in the tick he sees him, $seen after he began to run")
    }

    @Test
    fun `Izzat · a squad that breaks does not know where a hidden soldier is`() {
        // The part counts how long nobody has watched a prisoner. Whatever a man does because of it is still a cheat.
        // N024 still throws grenades at a soldier who hides, so nobody here is a grenadier. Once it does not, that line can go.
        val plan = SquadPlan(listOf(PlannedSquad(1, (1L..8L).toList())))
        val report = assertNoCheating(rules, notesOnHim = setOf("n024", "n026")) { scenario ->
            val foes = scenario.foes.map { if (it.kind == FoeKind.GOLABAAZ) it.copy(kind = FoeKind.BANDOOKCHI) else it }
            scenario.copy(foes = foes, setups = listOf(plan))
        }
        assertEquals(true, report.gaveUp > 10, "Some of them must break, or this proves nothing: $report")
    }
}
