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
        // Two seconds, and three more while a mate runs.
        assertTrue(longest <= 150, "Flat for $longest ticks")
        assertTrue(met > 84, "Only $met of 168 see the soldier or fire, and $dead die before that")
    }

    @Test
    fun `Combat · far away without cover they lie still`() {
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
            // Later they go to look, and then they come so near that they go on.
            assertTrue(early >= 155, "$gap m: only $early of 160 are alive")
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
    fun `Combat · far away he only leaves the light`() {
        for (lamps in listOf(true, false)) {
            val lamp = Vec2(50.0, 50.0)
            val world = Scenario(
                "lamp", Size(120.0, 140.0), Vec2(50.0, 125.0), foes = listOf(ScenarioFoe(1, FoeKind.BANDOOKCHI, lamp)),
                weather = if (lamps) Weather.NIGHT else Weather.CLEAR, lamps = if (lamps) listOf(lamp) else emptyList(),
            ).world(4)
            val foe = world.foes.single()
            var last = 0L
            while (world.tick < 900 && (last == 0L || world.tick < last + 240)) {
                world.soldier.hp = 1e6
                foe.hp = 100.0
                rules.step(world, Input())
                if (world.events.any { it is Event.Shot }) last = world.tick
            }
            assertTrue(last > 0)
            assertEquals(lamps, distance(foe.pos, lamp) > 10, "He is at ${foe.pos}")
            assertEquals(Stance.PRONE, foe.stance)
        }
    }

    @Test
    fun `Combat · on open ground he runs at once, and looking for far cover costs its time`() {
        val rocks = List(5) { ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(20.0 + 14 * it, 28.0, 1.0, 1.0)) }
        val world = day(75.0, 2, rocks)
        val before = mutableSetOf<Long>()
        var runs = 0
        repeat(30 * 30) {
            world.soldier.hp = 1e6
            rules.step(world, Input())
            val on = world.foes.filter { it.hp > 0 && fighterOf(world, it).dash?.runs == true }
            for (foe in on) if (before.add(foe.id)) {
                runs++
                assertTrue(Fighting.of(world).spentLastTick >= 2 * 40, "${Fighting.of(world).spentLastTick}")
            } else assertTrue(!Fighting.of(world).waits(foe), "tick ${world.tick}: ${foe.id} waits for a way")
        }
        assertTrue(runs >= 6, "$runs")
    }

    @Test
    fun `Combat · no two run to one place, and nobody gets up with an empty gun`() {
        val rocks = List(3) { ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(30.0 + 12 * it, 30.0, 1.0, 1.0)) }
        var runs = 0
        for (seed in 1L..8L) {
            val world = day(72.0, seed, rocks)
            repeat(40 * 30) { tick ->
                world.soldier.hp = 1e6
                for (foe in world.foes) foe.hp = 100.0
                if (tick == 60) for (foe in world.foes) Fighting.attach(world).gunOf(world, foe).rounds = 0
                val before = world.foes.filter { fighterOf(world, it).dash?.runs == true }
                rules.step(world, Input())
                val on = world.foes.filter { fighterOf(world, it).dash?.runs == true }
                for (foe in on - before.toSet()) {
                    runs++
                    val left = reloadLeft(world, foe)
                    assertTrue(left == null || left > 60, "$seed: tick ${world.tick}, ${foe.id} runs $left ticks before his gun is ready")
                }
                val goals = on.associateWith { fighterOf(world, it).dash!!.to!! }
                for ((one, to) in goals) for ((two, there) in goals) if (one.id < two.id) {
                    assertTrue(distance(to, there) >= 0.7, "$seed: tick ${world.tick}, ${one.id} and ${two.id} run to $to")
                }
            }
        }
        assertTrue(runs > 100, "only $runs runs")
    }

    @Test
    fun `Combat · nobody gets up beside a man who runs, and nobody knows more than he heard`() {
        for (seed in 1L..6L) neighbours(seed)
    }

    private fun neighbours(seed: Long) {
        val world = night(seed)
        while (world.events.none { it is Event.Shot }) rules.step(world, Input())
        var copy: World? = null
        var beside = 0
        var begun = 0
        var before = emptySet<Long>()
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
                    assertEquals(foe.pos, other.foe(foe.id)?.pos, "$seed: tick $tick: ${foe.id}")
                }
            }
            val on = world.foes.filter { running(world, it) }
            // Two who began far apart may still meet on their way.
            val up = on.filter { it.id !in before }
            begun += up.size
            beside += up.count { one -> on.any { it !== one && distance(it.pos, one.pos) < 10 } }
            before = on.map { it.id }.toSet()
        }
        assertTrue(begun >= 5, "$seed: $begun runs")
        assertEquals(0, beside, "$seed: runs of $begun that begin beside a man who runs")
        val late = world.copy()
        rules.step(world, Input())
        rules.step(late, Input())
        assertEquals(world.fingerprint(), late.fingerprint())
    }

    /** Eight men 37 m from the soldier at night, and rows of boxes between them. They see 22.5 m. */
    private fun rows(seed: Long, boxes: Boolean = true) = Scenario(
        "rows", Size(100.0, 100.0), Vec2(50.0, 62.0),
        if (boxes) List(15) { ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(33.0 + 7 * (it % 5) + 3 * (it / 5 % 2), 30.0 + 6 * (it / 5), 2.0, 1.0)) } else emptyList(),
        foes = List(8) { ScenarioFoe(100L + it, FoeKind.BANDOOKCHI, Vec2(36.0 + 4 * it, 25.0)) }, weather = Weather.NIGHT,
    ).world(seed)

    @Test
    fun `Combat · whoever is shot at does not walk, and goes on from cover to cover`() {
        for (boxes in listOf(true, false)) {
            var met = 0
            val waits = mutableListOf<Int>()
            for (seed in 1L..12L) {
                val world = rows(seed, boxes)
                val saw = mutableSetOf<Long>()
                val down = mutableMapOf<Long, Int>()
                val last = mutableMapOf<Long, Long>()
                repeat(60 * 30) {
                    val from = world.foes.associate { it.id to it.pos }
                    world.soldier.hp = 1e6
                    // This is about where they go. How many live depends on his aim.
                    for (foe in world.foes) foe.hp = 100.0
                    rules.step(world, Input())
                    for (foe in world.foes) {
                        if (Senses.of(world)[foe].seesNow) saw += foe.id
                        val metres = distance(foe.pos, from.getValue(foe.id))
                        // A shot from very far away, or from behind walls, may not reach his ears.
                        Senses.of(world)[foe].heard?.let { if (it.radius >= 55) last[foe.id] = it.tick }
                        val far = distance(foe.pos, world.soldier.pos) > 24
                        // N022's search goes at 1.8 m/s. A man who turns or steps up to a corner is slower for a moment.
                        val shot = last[foe.id]
                        if (shot != null && world.tick in shot + 3..shot + 380 && far && foe.id !in saw) {
                            val searches = fighterOf(world, foe).plan == null && metres > 0.03
                            assertTrue(!searches, "$seed: tick ${world.tick}, ${foe.id} walks upright, shot at $shot")
                        }
                        val plan = fighterOf(world, foe).plan
                        if (plan?.step == Step.DOWN && plan.spot != null) down.merge(foe.id, 1, Int::plus)
                        else if (plan?.step == Step.RUN) down.remove(foe.id)?.let { waits += it }
                    }
                }
                met += saw.size
            }
            println("DASH rows $boxes: see him $met of 96, shortest time down ${waits.minOrNull()}")
            assertTrue(met >= 60, "$boxes: only $met of 96 get so near that they see him")
            assertTrue(waits.count { it < 85 } * 10 <= waits.size, "$waits")
        }
    }
}
