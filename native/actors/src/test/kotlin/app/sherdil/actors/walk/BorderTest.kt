package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.DT
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Surface
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.plus
import kotlin.math.abs
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertTrue

/** Speeds between two gaits, the lean of a man who backs off, and the way down a slope. */
class BorderTest {
    private fun slope(rise: Double) = object : Terrain {
        override fun height(at: Vec2) = 40 + at.x * rise
        override fun surface(at: Vec2) = Surface.GROUND
    }

    private fun on(terrain: Terrain) = World(seed = 7, Size(100.0, 100.0), Soldier(0, Vec2(20.0, 50.0), 100.0), nextId = 1, terrain = terrain)

    // N019.08

    @Test fun `his step does not flicker at a speed between a walk and a run`() {
        val world = field(Vec2(5.0, 5.0), listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(20.0, 50.0))))
        val foe = world.foe(5)!!.also { it.heading = Math.PI / 2 }
        val walker = Walker(5, 7).also { it.observe(world) }
        val steps = (1..90).map { tick ->
            val speed = min(tick * 0.4, if (tick / 3 % 2 == 0) 3.02 else 3.18)
            val from = foe.pos
            Rules.BASE.step(world, Input(holdFire = true))
            foe.pos = from + Vec2(speed * DT, 0.0)
            foe.velocity = Vec2(speed, 0.0)
            val before = walker.phase
            walker.observe(world)
            (walker.phase - before) / (speed * DT)
        }.drop(30)
        assertTrue(steps.max() < steps.min() * 1.02, "He takes ${steps.min()} to ${steps.max()} steps in a metre")
    }

    // N019.11

    @Test fun `he never leans back while he backs off`() {
        for (gait in listOf(Gait.WALK, Gait.RUN)) {
            val world = field(Vec2(50.0, 50.0), listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(50.0, 35.0))))
            val figures = film(world, 60, 2) { stick(gait, Vec2(0.0, 1.0)).copy(holdFire = true) }.ticks(30, 60).figures
            val back = figures.map { it[CHEST].z - it[PELVIS].z }.average()
            assertTrue(back < 0.02, "$gait: his chest is $back m behind his hips")
        }
    }

    // N019.13

    @Test fun `heel and ball meet a steep slope`() {
        for (rise in listOf(-0.4, 0.4)) {
            val terrain = slope(rise)
            val take = film(on(terrain), 60) { stick(Gait.WALK) }
            val off = take.figures.flatMap { man ->
                listOf(LEFT_HEEL, LEFT_BALL, RIGHT_HEEL, RIGHT_BALL).filter { it in man.loaded }.map { abs(man[it].y - terrain.height(Vec2(man[it].x, man[it].z))) }
            }
            assertTrue(off.size > 100 && off.max() < 0.006, "On a slope of $rise boots are up to ${off.max()} m off their ground")
        }
    }

    @Test fun `he goes down a slope with lower hips`() {
        fun hips(rise: Double, gait: Gait): Double {
            val terrain = slope(rise)
            return film(on(terrain), 70, 2) { stick(gait) }.ticks(30, 70).figures.map { it[PELVIS].y - terrain.height(Vec2(it[PELVIS].x, it[PELVIS].z)) }.average()
        }
        for (gait in listOf(Gait.WALK, Gait.RUN)) {
            val lower = hips(0.0, gait) - hips(-0.3, gait)
            assertTrue(lower > 0.03, "$gait: his hips are only $lower m lower")
        }
    }
}
