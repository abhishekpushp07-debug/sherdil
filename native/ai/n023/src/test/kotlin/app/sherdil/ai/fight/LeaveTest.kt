package app.sherdil.ai.fight

import app.sherdil.ai.minds.Acted
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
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
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.length
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.row
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** A place that no longer protects a man is left. The soldier walks on his own feet, holds his fire and cannot fall. */
class LeaveTest {
    private val rules = Rules.BASE.withFighting()
    private val middle = Vec2(40.0, 40.0)

    /** Where the soldier is on his way round the middle, by the share of a full circle. */
    private fun round(share: Double) = middle + Vec2(sin(2 * PI * share), -cos(2 * PI * share)) * 24.0

    private operator fun Vec2.plus(other: Vec2) = Vec2(x + other.x, y + other.y)

    /** Eight pieces in a ring round the middle, and the soldier 24 m from it. */
    private fun ring(cover: CoverKind, seed: Long, vararg kinds: FoeKind, metres: Double = 7.0): World = Scenario(
        "ring", Size(80.0, 80.0), round(0.0),
        cover = List(8) {
            val at = middle + Vec2(sin(PI * it / 4), -cos(PI * it / 4)) * metres
            ScenarioCover(cover, Shape.Box(at.x - 1.0, at.y - 1.0, 2.0, 2.0))
        },
        foes = kinds.mapIndexed { index, kind -> ScenarioFoe(100L + index, kind, Vec2(38.0 + index, 40.0)) },
    ).world(seed).also { it.soldier.hp = 1e6 }

    private fun World.play(ticks: Int, input: () -> Input = { still }, each: (List<Event>) -> Unit = {}) = repeat(ticks) {
        rules.step(this, input())
        each(events)
    }

    /** The soldier walks round the middle, from corner to corner. */
    private inner class Circle(private val world: World) : () -> Input {
        var share = 0.0

        override fun invoke(): Input {
            while (distance(world.soldier.pos, round(share)) < 0.5) share += 0.02
            val way = round(share) - world.soldier.pos
            return Input(mx = way.x / way.length, my = way.y / way.length, holdFire = true)
        }
    }

    private fun World.known(foe: Foe) = when (val state = mindOf(this, foe).state) {
        is State.Combat -> state.lastKnown
        is State.Lost -> state.lastKnown
        else -> null
    }

    /** Whether a crouched man there is out of sight for a standing one, by the common rule. */
    private fun World.hides(at: Vec2, from: Vec2) = !lineOfSight(this, from, Stance.STAND.row.eyes, at, Stance.CROUCH.row.eyes)

    @Test
    fun `Combat · he runs to cover and moves when flanked`() {
        var moves = 0
        for (cover in listOf(CoverKind.CRATE, CoverKind.STONE_WALL_HIGH)) for (kind in listOf(FoeKind.BANDOOKCHI, FoeKind.DHAAVA)) for (seed in 1L..3L) {
            val name = "$cover $kind $seed"
            val world = ring(cover, seed, kind)
            val foe = world.foes[0]
            world.play(300)
            var spot: Spot? = checkNotNull(fighterOf(world, foe).spot) { "$name: he has no cover" }
            assertTrue(distance(foe.pos, spot!!.at) < 2.0, "$name: he is not at his cover")
            val circle = Circle(world)
            var bad = 0
            while (circle.share < 1.0) {
                val firing = Fighting.of(world)[foe].plan?.step == Step.FIRE
                world.play(1, circle)
                val threat = world.known(foe)
                val now = fighterOf(world, foe).spot
                val last = spot
                spot = now
                if (threat == null) continue
                if (now != last && last != null) {
                    moves++
                    // He keeps a place that still does its work, however good another one looks.
                    assertTrue(!world.hides(last.at, threat), "$name: tick ${world.tick}, he left a good place")
                    if (now != null) assertTrue(world.hides(now.at, threat), "$name: he runs to a bad place")
                }
                bad = if (firing || now != null && world.hides(now.at, threat)) 0 else bad + 1
                assertTrue(bad < 3, "$name: tick ${world.tick}, he stays at a bad place")
            }
        }
        assertTrue(moves >= 24, "Only $moves moves")
    }

    @Test
    fun `Combat · he thinks again while he runs, and never leaves a good place for a better one`() {
        var turned = 0
        for (kind in listOf(FoeKind.MACHINEGUN, FoeKind.BANDOOKCHI)) for (seed in 1L..4L) {
            val world = ring(CoverKind.CRATE, seed, kind, metres = 14.0)
            val foe = world.foes[0]
            val circle = Circle(world)
            var stale = 0
            repeat(900) {
                val before = Fighting.of(world)[foe].plan
                world.play(1, circle)
                val plan = Fighting.of(world)[foe].plan
                val threat = world.known(foe)
                if (before?.step == Step.RUN && plan?.step == Step.RUN && before.spot != plan.spot) turned++
                stale = if (plan?.step == Step.RUN && threat != null && !world.hides(plan.spot!!.at, threat)) stale + 1 else 0
                assertTrue(stale < 3, "$kind $seed: tick ${world.tick}, he runs on to a bad place")
            }
        }
        assertTrue(turned >= 3, "Only $turned times he turned on his way")

        // Planks stop no round. Stone comes up right beside him, and he stays.
        val world = ring(CoverKind.CRATE, 1, FoeKind.BANDOOKCHI)
        val foe = world.foes[0]
        world.play(300)
        val spot = checkNotNull(fighterOf(world, foe).spot)
        world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(spot.at.x + 1.5, spot.at.y - 1.5, 2.0, 0.8))
        val best = checkNotNull(bestSpot(world, foe, world.soldier.pos))
        assertNotEquals(spot, best)
        world.play(300) { assertEquals(spot, fighterOf(world, foe).spot) }
        // A bad order, said again in every tick, changes nothing for him either.
        var shots = 0
        world.play(300) { events ->
            assertEquals(spot, fighterOf(world, foe).spot)
            shots += events.count { it is Event.Shot }
            fighterOf(world, foe).spot = spot.copy(cover = 999)
        }
        assertTrue(shots > 9, "$shots shots")
    }

    @Test
    fun `Combat · he leaves cover that breaks, even if something else still hides him`() {
        for (cover in listOf(CoverKind.CRATE, CoverKind.STONE_WALL_HIGH)) for (step in Step.entries) for (rear in listOf(false, true)) {
            val name = "$cover $step $rear"
            // Above low cover he warns on the tick in which he rises.
            if (cover == CoverKind.CRATE && step == Step.LOOK) continue
            val world = ring(cover, 2, FoeKind.BANDOOKCHI)
            val foe = world.foes[0]
            if (step != Step.RUN) world.play(200)
            while (Fighting.of(world)[foe].plan?.step != step) {
                check(world.tick < 2000) { name }
                world.play(1)
            }
            val spot = checkNotNull(fighterOf(world, foe).spot)
            fighterOf(world, foe).holds = true
            val gun = Fighting.attach(world).gunOf(world, foe)
            world.removeCover(spot.cover)
            // Something else takes its place and hides the same spot.
            if (rear) {
                world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(spot.at.x - 2.0, spot.at.y - 1.3, 4.0, 0.6))
                assertTrue(world.hides(spot.at, world.soldier.pos), name)
            }
            var fired = 0
            var ticks = 0
            while (fighterOf(world, foe).spot.let { it == spot || it == null }) {
                world.play(1) { events -> fired += events.count { it is Event.Shot } }
                assertTrue(++ticks < 60, "$name: he stays")
            }
            // Only a burst that was in the air is finished. New cover takes the searches a tick of its own.
            if (step != Step.FIRE) assertTrue(ticks <= 2 && fired == 0, "$name: after $ticks ticks and $fired rounds")
            else assertTrue(fired <= gun.weapon.burstRounds, name)
            val next = checkNotNull(fighterOf(world, foe).spot)
            assertNotEquals(spot.cover, next.cover, name)
            assertTrue(fighterOf(world, foe).holds, name)
            // He goes there without a shot, and the old warning brings none.
            while (Fighting.of(world)[foe].plan?.step == Step.RUN) {
                check(world.tick < 3000) { name }
                world.play(1) { events -> assertTrue(events.none { it is Event.Shot || it is Acted }, name) }
            }
            assertTrue(distance(foe.pos, next.at) < 0.002, name)
        }
    }

    @Test
    fun `Combat · with his hands full he gives his place up at once and leaves on the first free tick`() {
        val world = ring(CoverKind.CRATE, 2, FoeKind.BANDOOKCHI)
        val foe = world.foes[0]
        world.play(200)
        val spot = checkNotNull(fighterOf(world, foe).spot)
        world.removeCover(spot.cover)
        repeat(20) {
            fighterOf(world, foe).busy = true
            world.play(1)
            assertEquals(null, fighterOf(world, foe).spot)
        }
        world.play(1)
        assertEquals(Step.RUN, Fighting.of(world)[foe].plan?.step)
    }

    @Test
    fun `Combat · copies of a man on his way to new cover stay equal`() {
        val world = ring(CoverKind.STONE_WALL_HIGH, 2, FoeKind.BANDOOKCHI, FoeKind.DHAAVA)
        world.play(200)
        world.removeCover(checkNotNull(fighterOf(world, world.foes[0]).spot).cover)
        val copies = mutableListOf<World>()
        repeat(120) {
            if (it % 5 == 0 && it < 60) copies += world.copy()
            for (one in copies + world) rules.step(one, still)
            for (copy in copies) assertEquals(world.fingerprint(), copy.fingerprint(), "tick ${world.tick}")
        }
    }

    @Test
    fun `Combat · the rest of a reload goes with him to his new cover`() {
        val world = ring(CoverKind.STONE_WALL_HIGH, 2, FoeKind.BANDOOKCHI)
        val foe = world.foes[0]
        val gun = Fighting.attach(world).gunOf(world, foe)
        while (gun.rounds > 0) {
            check(world.tick < 3000)
            world.play(1)
        }
        val low = { foe.stance == Stance.CROUCH }
        var down = 0
        repeat(40) {
            world.play(1)
            if (low()) down++
        }
        world.removeCover(checkNotNull(fighterOf(world, foe).spot).cover)
        var noises = 0
        while (gun.rounds == 0) {
            check(world.tick < 4000)
            world.play(1) { events -> noises += events.count { it is Event.Noise && it.radius == 5.0 } }
            if (low() && gun.rounds == 0) down++
        }
        assertEquals(gun.weapon.magazine, gun.rounds)
        assertEquals(0, noises, "It is one reload, so it makes one noise")
        assertTrue(down in 75..81, "He was down for $down ticks")
    }

    private companion object {
        val still = Input(holdFire = true)
    }
}
