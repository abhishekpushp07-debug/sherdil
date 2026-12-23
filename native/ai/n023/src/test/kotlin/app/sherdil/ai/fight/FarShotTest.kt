package app.sherdil.ai.fight

import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.distance
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.row
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Shots from farther away than a man can see. The soldier has 80 m of range and a rifleman sees 45 m. */
class FarShotTest {
    private val rules = Rules.BASE.withFighting()
    private val soldier = Vec2(50.0, 5.0)

    /** Eight riflemen 70 to 78 m from the soldier with their backs to him, and a piece of cover within some steps of each. */
    private fun camp(seed: Long, cover: Boolean = true): World {
        val rng = Rng(seed)
        return Scenario(
            "camp", Size(100.0, 100.0), soldier,
            cover = if (cover) List(8) { ScenarioCover(if (it % 2 == 0) CoverKind.SANDBAG_WALL else CoverKind.STONE_WALL_HIGH, Shape.Box(33.0 + 4.5 * it, 75.0, 2.0, 1.0)) } else emptyList(),
            foes = List(8) { ScenarioFoe(100L + it, FoeKind.BANDOOKCHI, Vec2(35.5 + 4.2 * it, rng.between(76.6, 83.0))) },
        ).world(seed).also { world -> world.foes.forEach { it.heading = PI } }
    }

    private fun World.hides(at: Vec2) = !lineOfSight(this, soldier.pos, Stance.STAND.row.eyes, at, Stance.CROUCH.row.eyes)

    @Test
    fun `Combat · men shot at from beyond their sight take cover`() {
        var alive = 0
        var hidden = 0
        var metres = 0.0
        for (seed in 1L..20L) {
            val world = camp(seed)
            repeat(22 * 30) {
                val before = world.foes.associate { it.id to it.pos }
                rules.step(world, Input())
                assertTrue(world.events.none { it is Event.Shot && world.foe(it.who).let { foe -> foe != null && distance(foe.pos, soldier) > FoeKind.BANDOOKCHI.sight } }, "$seed: nobody fires at what he cannot see")
                for (foe in world.foes) if (foe.hp > 0 && !world.hides(foe.pos)) metres += distance(foe.pos, before.getValue(foe.id))
            }
            alive += world.foes.count { it.hp > 0 }
            hidden += world.foes.count { it.hp > 0 && world.hides(it.pos) }
        }
        assertTrue(alive >= 130, "$alive of 160 are alive and $hidden of them behind cover")
        assertTrue(hidden >= alive * 9 / 10, "$hidden of $alive are behind cover")
        assertTrue(metres / 160 < 6, "${metres / 160} m in the open each")
    }

    @Test
    fun `Combat · a man who runs to his next cover does not turn back at the next shot`() {
        // Five rows of high walls. The place he hears moves by some metres from shot to shot.
        val world = Scenario(
            "to and fro", Size(140.0, 160.0), Vec2(60.0, 140.0),
            cover = List(40) { ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(30.0 + 8 * (it % 8) + 3 * (it / 8 % 2), 84.0 + 10 * (it / 8), 2.5, 1.0)) },
            foes = List(8) { ScenarioFoe(100L + it, FoeKind.entries[it % 5], Vec2(34.0 + 7 * it, 80.0)) },
        ).world(1)
        val goals = world.foes.associate { it.id to mutableListOf<Vec2>() }
        repeat(25 * 30) {
            world.soldier.hp = 1e6
            // He never has to reload, so he fires all the time.
            world.soldier.gun?.let { it.rounds = it.weapon.magazine }
            rules.step(world, Input())
            for (foe in world.foes) {
                foe.hp = 1e6
                val plan = fighterOf(world, foe).plan
                val to = plan?.spot?.at
                if (mindOf(world, foe).state !is State.Alert || plan?.step != Step.RUN || to == null) continue
                val before = goals.getValue(foe.id)
                // The same place, or one less than a metre beside it, is no new goal.
                if (before.isNotEmpty() && distance(before.last(), to) < 1) continue
                assertTrue(before.none { distance(it, to) < 1 }, "tick ${world.tick}: ${foe.id} turns back to $to")
                before += to
            }
        }
        assertTrue(goals.values.sumOf { it.size } > 16, "$goals")
    }

    @Test
    fun `Combat · whoever runs to cover finishes his run inside his own sight as well`() {
        var crossed = 0
        for (seed in 1L..4L) {
            // The rows begin 45 m from the soldier, as far as a rifleman sees.
            val world = Scenario(
                "edge", Size(140.0, 160.0), Vec2(60.0, 140.0),
                cover = List(40) { ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(30.0 + 8 * (it % 8) + 3 * (it / 8 % 2), 69.0 + 10 * (it / 8), 2.5, 1.0)) },
                foes = List(8) { ScenarioFoe(100L + it, FoeKind.BANDOOKCHI, Vec2(34.0 + 7 * it, 65.0)) },
            ).world(seed)
            repeat(25 * 30) {
                world.soldier.hp = 1e6
                world.soldier.gun?.let { it.rounds = it.weapon.magazine }
                val runs = world.foes.filter { mindOf(world, it).state is State.Alert }.mapNotNull { foe ->
                    val plan = fighterOf(world, foe).plan
                    plan?.spot?.takeIf { plan.step == Step.RUN && distance(foe.pos, it.at) > 1 }?.let { foe to it }
                }
                rules.step(world, Input())
                for ((foe, spot) in runs) {
                    foe.hp = 1e6
                    if (mindOf(world, foe).state !is State.Alert || world.cover.none { it.id == spot.cover }) continue
                    if (distance(foe.pos, world.soldier.pos) < 45) crossed++
                    assertTrue(fighterOf(world, foe).plan != null, "$seed: tick ${world.tick}, ${foe.id} is let go ${distance(foe.pos, spot.at)} m before his cover")
                }
            }
        }
        assertTrue(crossed > 60, "Only $crossed ticks")
    }

    @Test
    fun `Combat · men look for whoever fires within their own sight and do not hide from him`() {
        for (seed in 1L..6L) {
            // At 40 m they would see him standing, but he lies in the grass. At 50 m they would not.
            for ((metres, hides) in listOf(40.0 to false, 50.0 to true)) {
                val world = Scenario(
                    "prone", Size(100.0, 100.0), Vec2(50.0, 80.0 - metres),
                    cover = List(8) { ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(32.0 + 5 * it, 75.0, 2.0, 1.0)) },
                    foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(45.5, 80.0))),
                ).world(seed)
                val foe = world.foes[0]
                foe.heading = PI
                foe.hp = 1e6
                var plans = 0
                repeat(4 * 30) {
                    world.soldier.stance = Stance.PRONE
                    world.soldier.hp = 1e6
                    rules.step(world, Input())
                    if (!Senses.of(world)[foe].seesNow && mindOf(world, foe).state is State.Alert && fighterOf(world, foe).plan != null) plans++
                }
                assertEquals(hides, plans > 0, "$seed: $plans ticks at $metres m")
            }
        }
    }

    @Test
    fun `Combat · a call from a mate does not end the danger of a far shot`() {
        val world = camp(3, cover = false)
        rules.step(world, Input())
        while (world.events.none { it is Event.Shot }) rules.step(world, Input())
        val still = Input(holdFire = true)
        repeat(40) { rules.step(world, still) }
        val men = world.foes.filter { it.hp > 0 }
        assertTrue(men.isNotEmpty())
        for (foe in men) Senses.of(world)[foe].let { it.heard = checkNotNull(it.heard).copy(tick = world.tick, radius = 25.0) }
        repeat(60) {
            rules.step(world, still)
            for (foe in men) assertTrue(foe.stance == Stance.PRONE || fighterOf(world, foe).dash?.runs == true, "tick ${world.tick}")
        }
    }

    @Test
    fun `Combat · behind cover they stay down for about fifteen seconds and do not all come out at once`() {
        val out = mutableListOf<Double>()
        for (seed in 1L..4L) {
            val world = camp(seed)
            var last = 0L
            val left = hashMapOf<Long, Long>()
            repeat(40 * 30) {
                // He fires for ten seconds.
                rules.step(world, Input(holdFire = it > 300))
                if (world.events.any { event -> event is Event.Shot && event.who == world.soldier.id }) {
                    last = world.tick
                    left.clear()
                }
                // Whoever has not found his place after two seconds is not on his way out.
                for (foe in world.foes) if (foe.hp > 0 && it > 360 && !world.hides(foe.pos)) left.putIfAbsent(foe.id, world.tick)
            }
            val times = left.values.map { (it - last) / 30.0 }.sorted()
            println("FAR out $seed $times")
            assertTrue(times.size >= 5)
            assertTrue(times.last() - times.first() > 2, "$seed: they come out together, $times")
            out += times
        }
        assertTrue(out.all { it in 13.0..19.0 }, "$out")
    }

    @Test
    fun `Combat · without cover he drops low, and nobody knows more than he heard`() {
        val world = camp(3, cover = false)
        rules.step(world, Input())
        while (world.events.none { it is Event.Shot }) rules.step(world, Input())
        // The soldier goes elsewhere without a sound. Nobody may notice.
        val copy = world.copy()
        val still = Input(holdFire = true)
        repeat(3) { for (one in listOf(world, copy)) rules.step(one, still) }
        copy.soldier.pos = Vec2(90.0, 5.0)
        repeat(100) {
            for (one in listOf(world, copy)) rules.step(one, still)
            for (foe in world.foes) if (foe.hp > 0) {
                assertTrue(foe.stance == Stance.PRONE || fighterOf(world, foe).dash?.runs == true)
                assertEquals(foe.pos to foe.heading, copy.foe(foe.id)!!.let { it.pos to it.heading })
            }
        }
        // After a while without a shot he goes to look, as before.
        repeat(450) { rules.step(world, still) }
        val foe = world.foes.first { it.hp > 0 }
        val from = foe.pos.y
        repeat(60) { rules.step(world, still) }
        assertTrue(mindOf(world, foe).state is State.Alert)
        assertEquals(Stance.STAND, foe.stance)
        assertTrue(foe.pos.y < from - 1)
    }

    @Test
    fun `Combat · a man in cover from far shots waits his reaction time once he sees the soldier`() {
        val world = camp(5)
        val foe = world.foes[0]
        while (fighterOf(world, foe).plan?.step != Step.DOWN) {
            check(world.tick < 600)
            world.foes.forEach { it.hp = 100.0 }
            rules.step(world, Input())
        }
        world.soldier.hp = 1e6
        world.soldier.pos = Vec2(foe.pos.x + 4, foe.pos.y - 25)
        val still = Input(holdFire = true)
        while (mindOf(world, foe).state !is State.Combat) {
            check(world.tick < 900)
            world.foes.drop(1).forEach { Senses.of(world)[it].asleep = true }
            rules.step(world, still)
        }
        val start = world.tick
        while (world.events.none { it is Event.Shot && it.who == foe.id }) {
            check(world.tick < start + 300)
            rules.step(world, still)
        }
        assertTrue(world.tick - start >= 26, "He fires ${world.tick - start} ticks after he sees him")
    }
}
