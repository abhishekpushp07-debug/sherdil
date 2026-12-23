package app.sherdil.checkpoint

import app.sherdil.ai.minds.Changed
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.ai.squads.Squads
import app.sherdil.ai.squads.withSquads
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.headingOf
import app.sherdil.save.assertSameWorld
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull

/** The senses, the minds and the squads are the real ones. Only their codecs stand in, until their owners write them. */
class EnemyMemoryTest {
    /** A guard to the north of him, a long wall to hide behind, and a second man who only hears what the first one shouts. */
    private val yard = Scenario(
        "yard", Size(80.0, 80.0), soldier = Vec2(30.0, 40.0),
        cover = listOf(ScenarioCover(CoverKind.HUT_WALL, Shape.Box(32.0, 36.0, 16.0, 0.5), id = 1)),
        foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(30.0, 25.0)), ScenarioFoe(6, FoeKind.BANDOOKCHI, Vec2(24.0, 18.0))),
    )
    private val rules = Rules.BASE.withSquads()

    private fun World.play(ticks: Int, mx: Double = 0.0) = repeat(ticks) { rules.step(this, Input(mx = mx, holdFire = true)) }

    /** What this man believes and what he is about to do. */
    private fun World.memory(foe: Foe) = Senses.of(this)[foe].let {
        listOf(it.lastSeen, it.lastSeenTick, it.lastSeenHeading, it.heard, mindOf(this, foe).state, Squads.of(this)[foe]?.members?.map { man -> man.id to man.contact }, foe.pos)
    }

    /** The guard sees him, he slips behind the wall, and the guard is on the way to the place where he saw him last. */
    private fun hunted() = yard.copy(setups = listOf(SquadPlan(listOf(PlannedSquad(id = 1, members = listOf(5, 6)))))).world(seed = 7).also {
        it.foes[0].heading = headingOf(Vec2(0.0, 1.0))
        rules.step(it, Input(stance = Stance.CROUCH, holdFire = true))
        it.play(90)
        it.play(150, mx = 1.0)
        assertIs<State.Lost>(mindOf(it, it.foes[0]).state)
        assertNotNull(Senses.of(it)[5].lastSeen)
        assertNotNull(Squads.of(it)[it.foes[1]]?.members?.find { man -> man.id == 6L }?.contact, "The second man should have been told")
    }

    @Test
    fun `Memory · after loading, he moves unseen and they still go to where they saw him last`() {
        val stays = hunted()
        val moves = savedAndOpened(yard, stays)
        assertSameWorld(stays, moves)

        val sighting = Senses.of(stays)[5].lastSeen
        repeat(100) {
            stays.play(1)
            moves.play(1, mx = 1.0)
            for ((one, other) in stays.foes.zip(moves.foes)) assertEquals(stays.memory(one), moves.memory(other), "Tick ${stays.tick}")
        }
        assertEquals(sighting, Senses.of(moves)[5].lastSeen)
        assertNotEquals(stays.soldier.pos, moves.soldier.pos)
        assertNotEquals(Vec2(30.0, 25.0), moves.foes[0].pos)
    }

    @Test
    fun `Memory · the hunt goes on and ends on the same ticks as it would have without loading`() {
        val live = hunted()
        val loaded = savedAndOpened(yard, live)
        val changes = mutableListOf<Changed>()
        repeat(60 * 30) {
            for (world in listOf(live, loaded)) world.play(1)
            assertEquals(live.events, loaded.events)
            changes += loaded.events.filterIsInstance<Changed>()
        }
        assertSameWorld(live, loaded)
        // The guard stopped looking for him where he saw him last. Whether he then gives up or finds him is up to the enemies.
        assertContains(changes.map { it.who to it.from::class }, 5L to State.Lost::class)
    }
}
