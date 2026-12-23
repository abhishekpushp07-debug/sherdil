package app.sherdil.ai.n027

import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.CallStage
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.HelpCall
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.Reinforcements
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The smallest cases in which being far costs a man something, in the whole real chain. */
class FaultsRealChainTest {
    private val game = Rules.BASE.withDirector().with(Stage.INPUT) { it.soldier.hp = 100.0 }
    private val allNear = game.with(Stage.NOISE) { world -> for (foe in world.foes) Senses.of(world)[foe].far = false }
    private val wait = Input(holdFire = true)

    /** One man on a beat 160 m from a soldier behind closed walls. */
    private fun beat(from: Vec2, to: Vec2, vararg walls: Shape) = Scenario(
        "beat", Size(300.0, 300.0), Vec2(40.0, 150.0),
        cover = (listOf(Shape.Box(50.0, 100.0, 0.5, 100.0)) + walls).map { ScenarioCover(CoverKind.BRICK_WALL, it) },
        foes = listOf(ScenarioFoe(1, FoeKind.BANDOOKCHI, from, Routine.Patrol(listOf(from, to)))),
    )

    @Test
    fun `Real fault · a far man walks round a wall on his beat`() {
        val scenario = beat(Vec2(200.0, 145.0), Vec2(200.0, 155.0), Shape.Box(195.0, 150.0, 10.0, 0.5))
        val world = scenario.world(1)
        val near = scenario.world(1)
        var reached = false
        var nearReached = false
        repeat(900) {
            game.step(world, wait)
            allNear.step(near, wait)
            assertTrue(Senses.of(world)[1].far)
            reached = reached || distance(world.foes[0].pos, Vec2(200.0, 155.0)) < 1.0
            nearReached = nearReached || distance(near.foes[0].pos, Vec2(200.0, 155.0)) < 1.0
        }
        assertTrue(nearReached, "The way exists")
        assertTrue(reached, "After 30 s he stands at ${world.foes[0].pos}")
    }

    @Test
    fun `Real fault · coming near ten times costs a man no steps`() {
        fun behind(taps: Int): Double {
            val scenario = beat(Vec2(200.0, 150.0), Vec2(260.0, 150.0))
            val world = scenario.world(1)
            val near = scenario.world(1)
            repeat(500) { tick ->
                val on = tick >= 200 && tick % 20 == 0 && (tick - 200) / 20 < taps
                game.step(world, Input(holdFire = true, tap = if (on) 1 else null))
                allNear.step(near, wait)
            }
            return near.foes[0].pos.x - world.foes[0].pos.x
        }
        assertEquals(behind(0), behind(10), 0.001, "Metres behind a man who was near all the time")
    }

    /** All see him. The last man, farthest off but one, is the only one the cap leaves out. */
    private fun crowd(): World {
        val me = Vec2(150.0, 150.0)
        val men = List(25) { ScenarioFoe(1L + it, if (it == 23) FoeKind.RADIOWALA else FoeKind.BANDOOKCHI, me + forward(it * 2.4) * if (it == 24) 45.0 else if (it == 23) 40.0 else 15.0 + it) }
        // Nobody calls for help that does not exist.
        val help = Reinforcements(listOf(listOf(FoeKind.BANDOOKCHI)))
        val plan = SquadPlan(listOf(PlannedSquad(1, (1L..25L).toList())), listOf(EntryPoint(1, Vec2(0.5, 5.0), EntryKind.EDGE)), help)
        return Scenario("crowd", Size(300.0, 300.0), me, foes = men, setups = listOf(plan)).world(3).also { world ->
            for (foe in world.foes) foe.heading = headingOf(me - foe.pos)
        }
    }

    @Test
    fun `Real fault · a tap on another man does not cut a radio call`() {
        val world = crowd()
        // Two dozen men who fire in the same tick do him more harm than his health.
        val sturdy = game.with(Stage.INPUT) { it.soldier.hp = 1e6 }
        val calls = mutableListOf<CallStage>()
        var tap: Long? = null
        var ticks = 0
        while (ticks++ < 900 && CallStage.SENT !in calls && CallStage.CUT !in calls) {
            sturdy.step(world, Input(holdFire = true, tap = tap))
            tap = null
            for (event in world.events) if (event is HelpCall) {
                calls += event.stage
                if (event.stage == CallStage.START) tap = 25
            }
            assertEquals(Status.PLAYING, world.status)
        }
        assertEquals(world.foe(24)!!.kind.hp, world.foe(24)!!.hp, "Nobody touched him")
        assertEquals(listOf(CallStage.START, CallStage.SENT), calls)
    }
}
