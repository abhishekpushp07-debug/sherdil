package app.sherdil.ai.fight

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Posture
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BusyTest {
    private val rules = Rules.BASE.withFighting()

    private fun World.play(ticks: Int, each: (List<Event>) -> Unit = {}) = repeat(ticks) {
        rules.step(this, Input(holdFire = true))
        each(events)
    }

    /** High cover, so that he also has to step aside. */
    private fun until(step: Step): World = Scenario(
        "busy", Size(60.0, 60.0), Vec2(30.0, 10.0), cover = listOf(ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(33.0, 32.0, 3.0, 0.8))),
        foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(30.0, 37.0))),
    ).world(seed = 6).also { world ->
        world.soldier.hp = 1e6
        while (Fighting.of(world)[world.foes[0]].plan?.step != step || step == Step.DOWN && world.tick < 90) {
            check(world.tick < 600)
            world.play(1)
        }
        if (step == Step.RUN) world.play(20)
    }

    @Test
    fun `Combat · a man whose hands are busy stands still, and then goes on with his fight`() {
        for (step in Step.entries) {
            val world = until(step)
            val foe = world.foes[0]
            val fighter = fighterOf(world, foe)
            assertEquals(step, fighter.plan?.step)
            fighter.holds = true
            val (at, spot, ready) = Triple(foe.pos, fighter.spot, fighter.plan?.ready)
            val copy = world.copy()
            for (each in listOf(world, copy)) repeat(36) {
                val man = each.foes[0]
                fighterOf(each, man).busy = true
                each.play(1) { events ->
                    assertTrue(events.none { it is Event.Shot || it is Tell }, "$step")
                    assertEquals(at, man.pos, "$step")
                    assertEquals(Triple(Stance.STAND, Posture.OPEN, false), Triple(man.stance, man.posture, man.aiming), "$step")
                    assertEquals(Vec2(0.0, 0.0), man.velocity)
                }
            }
            assertEquals(world.fingerprint(), copy.fingerprint())
            assertEquals(Triple(spot, true, ready), Triple(fighter.spot, fighter.holds, fighter.plan?.ready), "$step")
            assertTrue(fighter.plan!!.step in setOf(Step.RUN, Step.DOWN))

            var tell = -1L
            var shots = 0
            world.play(200) { events ->
                if (events.any { it is Tell && it.act == Act.SHOT }) tell = world.tick
                if (events.any { it is Event.Shot }) {
                    shots++
                    assertTrue(tell >= 0 && world.tick - tell >= 15, "$step: a shot at ${world.tick} after a warning at $tell")
                }
            }
            assertTrue(shots >= 3, "$step: he fights again")
        }
    }

    @Test
    fun `Combat · busy lasts one tick unless somebody says it again`() {
        val world = until(Step.RUN)
        val foe = world.foes[0]
        fighterOf(world, foe).busy = true
        assertTrue(world.fingerprint() != world.copy().also { fighterOf(it, it.foes[0]).busy = false }.fingerprint())
        val at = foe.pos
        world.play(1)
        assertEquals(at, foe.pos)
        world.play(1)
        assertTrue(distance(at, foe.pos) > 0.1, "He runs on in the next tick")
    }

    @Test
    fun `Combat · a mark from before the fight does not delay it`() {
        fun start(marked: Boolean): Long {
            val world = until(Step.RUN).also { it.foes[0].hp = 0.0; it.play(1) }
            val foe = world.foe(world.addFoe(FoeKind.BANDOOKCHI, Vec2(30.0, 30.0)))!!
            world.play(2)
            fighterOf(world, foe).busy = marked
            world.play(1)
            assertEquals(false, fighterOf(world, foe).busy)
            while (fighterOf(world, foe).plan == null) world.play(1)
            return world.tick
        }
        assertEquals(start(marked = false), start(marked = true))
    }
}
