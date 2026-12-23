package app.sherdil.firstnight

import app.sherdil.ai.n026.Deed
import app.sherdil.ai.n026.DeedKind
import app.sherdil.ai.n026.Grade
import app.sherdil.ai.n026.Harmed
import app.sherdil.ai.n026.Tied
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.shootAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ResultTest {
    /** What happens in the damage stage of the next tick, and only there. */
    private var now: (World) -> Unit = {}

    private val attempt = Attempt(Yard.mission, Rules.BASE.with(Stage.DAMAGE) { world -> now(world).also { now = {} } }, seed = 7)
    private val soldier get() = attempt.world.soldier

    private fun tick(happens: (World) -> Unit = {}) {
        now = happens
        attempt.step(Input(holdFire = true))
    }

    private fun foe(id: Long, at: Vec2) {
        attempt.world.foes += Foe(id, FoeKind.BANDOOKCHI, at, 1.0, Routine.Stand)
    }

    private fun lose() = tick { it.soldier.hp = 0.0 }

    /** Everything but the fire is done, and lighting it takes 90 ticks. */
    private fun win() {
        with(Night.of(attempt.world)) {
            arrived = 0
            pressure = 0
            postHeld = true
            radioHeld = true
            floor = Floor.ROOF
        }
        soldier.pos = Yard.FIRE_AT
        soldier.raised = ROOF_METRES
        repeat(90) { attempt.step(Input(take = Yard.FIRE, holdFire = true)) }
        assertEquals(Status.WON, attempt.world.status)
    }

    @Test
    fun `Result · mission end counts, grades and saves deeds`() {
        tick { it.events += Harmed(50) }
        assertNull(attempt.result(), "The night still goes on")
        win()
        val result = assertNotNull(attempt.result())
        assertEquals(Status.WON, result.status)
        assertEquals(Grade.A, result.grade)
        assertEquals(91, result.ticks)
        assertEquals(listOf(Deed(50, DeedKind.HARM)), attempt.deeds)
        assertEquals(100.0, result.health)
    }

    @Test
    fun `Result · a clean night is graded S and keeps his izzat`() {
        win()
        assertEquals(Grade.S, attempt.result()?.grade)
        assertEquals(0.0, attempt.result()?.accuracy)
        assertEquals(emptyList(), attempt.deeds)
    }

    @Test
    fun `Result · a lost night is graded too, and its deeds cost nothing`() {
        tick { it.events += Harmed(50) }
        lose()
        assertEquals(Grade.A, attempt.result()?.grade)
        assertEquals(emptyList(), attempt.deeds)
    }

    @Test
    fun `Result · a tied man is remembered after a retry, and only a won night is paid`() {
        tick { it.events += Tied(50) }
        lose()
        assertEquals(listOf(Deed(50, DeedKind.TIE)), attempt.result()?.deeds)
        assertEquals(0.0, attempt.result()?.health)
        assertEquals(emptyList(), attempt.deeds, "A lost night costs and earns nothing")
        attempt.retry()
        assertNull(attempt.result())
        tick { it.events += Tied(50) }
        tick { it.events += Harmed(50) }
        assertEquals(emptyList(), attempt.deeds, "The night still goes on")
        win()
        assertEquals(listOf(Deed(50, DeedKind.TIE), Deed(50, DeedKind.HARM)), attempt.deeds)
        assertEquals(Grade.A, attempt.result()?.grade)
        assertEquals(1, attempt.result()?.retries)
    }

    @Test
    fun `Result · shots, hits, kills by weapon and damage come from the events of the whole night`() {
        foe(50, Vec2(20.0, 45.0))
        foe(51, Vec2(20.0, 44.0))
        foe(54, Vec2(20.0, 43.0))
        tick { world ->
            shootAt(world, soldier, Weapon.INSAS, world.foes[0], chance = 1.0)
            shootAt(world, soldier, Weapon.INSAS, world.foes[1], chance = 0.0)
            shootAt(world, world.foes[1], Weapon.AK, soldier, chance = 1.0)
            shootAt(world, world.foes[2], Weapon.AK, world.foes[1], chance = 1.0)
        }
        val hurt = 100.0 - soldier.hp
        assertTrue(hurt > 0.0)
        lose()
        attempt.retry()
        assertEquals(100.0, soldier.hp)
        foe(52, Vec2(20.0, 45.0))
        tick { world -> applyHit(world, Hit(52, 200.0, Cause.BLAST, soldier.pos, by = soldier.id)) }
        lose()
        with(assertNotNull(attempt.result())) {
            assertEquals(2, shots)
            assertEquals(1, hits)
            assertEquals(0.5, accuracy)
            assertEquals(mapOf(Weapon.INSAS to 1, null to 1), kills)
            assertEquals(hurt, damageTaken)
            assertEquals(4, ticks)
        }
        attempt.step(Input())
        assertEquals(4, attempt.result()?.ticks, "Nothing is counted after the end")
    }

    @Test
    fun `Result · a kill is silent by blade or when no living enemy could hear it`() {
        for (at in 1..3) foe(49L + at, Vec2(20.0, 46.0 - at))
        foe(53, Vec2(90.0, 90.0))
        tick { applyHit(it, Hit(50, 200.0, Cause.BLADE, soldier.pos, by = soldier.id, weapon = Weapon.KHUKRI)) }
        tick { world -> shootAt(world, soldier, Weapon.INSAS, assertNotNull(world.foe(51)), chance = 1.0) }
        tick { world ->
            applyHit(world, Hit(52, 200.0, Cause.BULLET, soldier.pos, by = soldier.id, weapon = Weapon.PISTOL))
            world.events += Event.Noise(soldier.id, soldier.pos, 20.0)
        }
        lose()
        assertEquals(3, attempt.result()?.kills?.values?.sum())
        assertEquals(2, attempt.result()?.silentKills)
    }

    @Test
    fun `Result · the health is what he has left at the end, and not the lowest`() {
        tick { applyHit(it, Hit(soldier.id, 40.0, Cause.FALL, soldier.pos, by = null)) }
        tick { it.soldier.hp = 90.0 }
        win()
        assertEquals(90.0, attempt.result()?.health)
        assertEquals(60.0, attempt.result()?.goals?.lowestHealth)
    }

    @Test
    fun `Goals · forty health and five kills from cover are enough`() {
        with(Goals(40.0, cacheFound = false, coverKills = 5)) { assertTrue(healthKept && coverKillsDone) }
        with(Goals(39.9, cacheFound = false, coverKills = 4)) { assertFalse(healthKept || coverKillsDone) }
    }
}
