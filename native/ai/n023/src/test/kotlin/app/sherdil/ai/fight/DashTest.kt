package app.sherdil.ai.fight

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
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
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Men without cover under shots from beyond their sight. */
class DashTest {
    private val rules = Rules.BASE.withFighting()

    /** Seven men under their lamps at night, and the soldier 30 m away in the dark behind sandbags. They see 22.5 m. */
    private fun night(seed: Long): World {
        val men = listOf(50 to 30, 44 to 30, 56 to 30, 38 to 30, 62 to 30, 68 to 30, 53 to 42).map { (x, y) -> Vec2(x.toDouble(), y.toDouble()) }
        return Scenario(
            "night", Size(100.0, 100.0), Vec2(50.0, 60.0), listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(46.0, 58.6, 8.0, 0.6))),
            foes = men.mapIndexed { index, at -> ScenarioFoe(index + 1L, FoeKind.BANDOOKCHI, at) }, weather = Weather.NIGHT, lamps = men,
        ).world(seed)
    }

    private fun day(gap: Double, seed: Long, cover: List<ScenarioCover> = emptyList()) = Scenario(
        "day", Size(120.0, 140.0), Vec2(50.0, 125.0), cover,
        foes = List(8) { ScenarioFoe(100L + it, FoeKind.BANDOOKCHI, Vec2(40.0 + 3 * it, 125 - gap)) },
    ).world(seed)

    /** How long each man has been flat in view without a shot, and the longest of all. */
    private inner class Flat(private val world: World) {
        private val ticks = mutableMapOf<Long, Int>()
        var longest = 0

        fun step(input: Input) {
            rules.step(world, input)
            for (foe in world.foes) {
                val waits = foe.hp > 0 && foe.stance == Stance.PRONE && !hides(world, foe.pos, world.soldier.pos)
                ticks[foe.id] = if (waits) (ticks[foe.id] ?: 0) + 1 else 0
                longest = maxOf(longest, ticks.getValue(foe.id))
            }
        }
    }

    @Test
    fun `Combat · nobody lies in the open and waits to be shot`() {
        var met = 0
        var dead = 0
        var longest = 0
        for (seed in 1L..24L) {
            val world = night(seed)
            val flat = Flat(world)
            val saw = mutableSetOf<Long>()
            repeat(60 * 30) {
                world.soldier.hp = 1e6
                flat.step(Input())
                for (foe in world.foes) if (foe.hp > 0 && Senses.of(world)[foe].seesNow || world.events.any { it is Event.Shot && it.who == foe.id }) saw += foe.id
            }
            longest = maxOf(longest, flat.longest)
            met += saw.size
            dead += world.foes.count { it.hp <= 0 && it.id !in saw }
        }
        println("DASH night longest flat ${longest / 30.0} s, saw or fired $met of 168, dead before that $dead")
        assertTrue(longest <= 90, "Flat for $longest ticks")
        assertTrue(met > 84, "Only $met of 168 see the soldier or fire, and $dead die before that")
    }

    @Test
    fun `Combat · beyond the reach of their guns they fall back`() {
        for (gap in listOf(70.0, 78.0)) {
            var early = 0
            var late = 0
            for (seed in 1L..20L) {
                val world = day(gap, seed)
                val flat = Flat(world)
                repeat(60 * 30) {
                    world.soldier.hp = 1e6
                    flat.step(Input())
                    if (it == 22 * 30) early += world.foes.count { foe -> foe.hp > 0 }
                }
                late += world.foes.count { it.hp > 0 }
            }
            println("DASH day $gap m alive after 22 s $early and after 60 s $late of 160")
            assertTrue(early > 11, "$gap m: $early of 160 are alive")
        }
    }

    @Test
    fun `Combat · they run to cover far away when there is some`() {
        val rocks = List(8) { ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(20.0 + 9 * it, 22.0, 3.0, 1.0)) }
        var hidden = 0
        for (seed in 1L..6L) {
            val world = day(75.0, seed, rocks)
            val behind = mutableSetOf<Long>()
            repeat(30 * 30) {
                rules.step(world, Input())
                behind += world.foes.filter { it.hp > 0 && it.stance == Stance.CROUCH && it.pos.y < 22 }.map { it.id }
            }
            hidden += behind.size
        }
        assertTrue(hidden >= 40, "$hidden of 48 get behind it")
    }

    @Test
    fun `Combat · of two neighbours only one runs at a time, and nobody knows more than he heard`() {
        val world = night(3)
        while (world.events.none { it is Event.Shot }) rules.step(world, Input())
        var copy: World? = null
        var both = 0
        var runs = 0
        fun running(one: World, foe: Foe) = foe.hp > 0 && fighterOf(one, foe).dash?.runs == true
        repeat(20 * 30) { tick ->
            // The soldier stops firing for a moment, and in the copy he goes elsewhere without a sound.
            val quiet = tick in 60 until 150
            if (tick == 60) copy = world.copy()
            world.soldier.hp = 1e6
            rules.step(world, Input(holdFire = quiet))
            copy?.takeIf { quiet }?.let { other ->
                other.soldier.hp = 1e6
                if (tick == 60) other.soldier.pos = Vec2(50.0, 63.0)
                rules.step(other, Input(holdFire = true))
                for (foe in world.foes) if (!Senses.of(world)[foe].seesNow && !Senses.of(other)[foe].seesNow && tick < 100) {
                    assertEquals(foe.pos, other.foe(foe.id)?.pos, "tick $tick: ${foe.id}")
                }
            }
            val on = world.foes.filter { running(world, it) }
            if (on.isNotEmpty()) runs++
            if (on.any { one -> on.any { it !== one && distance(it.pos, one.pos) < 6 } }) both++
        }
        assertTrue(runs > 60, "$runs ticks")
        assertTrue(both * 5 < runs, "$both of $runs ticks with two neighbours on their feet")
        val late = world.copy()
        rules.step(world, Input())
        rules.step(late, Input())
        assertEquals(world.fingerprint(), late.fingerprint())
    }
}
