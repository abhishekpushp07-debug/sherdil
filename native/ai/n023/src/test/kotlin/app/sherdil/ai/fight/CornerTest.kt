package app.sherdil.ai.fight

import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Places that are too few and ways that are gone. */
class CornerTest {
    private val rules = Rules.BASE.withFighting()

    @Test
    fun `Combat · two guards never claim the same standing space on one tick`() {
        var ticks = 0
        for (seed in 1L..12L) {
            // One short piece of stone for three men, and nothing else within their reach.
            val world = Scenario(
                "slot", Size(60.0, 60.0), Vec2(30.0, 10.0), listOf(ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(29.5, 32.0, 1.0, 0.6))),
                foes = List(3) { ScenarioFoe(100L + it, FoeKind.BANDOOKCHI, Vec2(27.0 + 3 * it, 38.0)) },
            ).world(seed)
            repeat(40 * 30) {
                world.soldier.hp = 1e6
                rules.step(world, Input(holdFire = true))
                val claims = world.foes.mapNotNull { foe -> fighterOf(world, foe).spot }
                if (claims.isNotEmpty()) ticks++
                for (a in claims.indices) for (b in 0 until a) {
                    assertTrue(distance(claims[a].at, claims[b].at) >= 2 * BODY_RADIUS, "$seed: tick ${world.tick}, ${claims[a].at} and ${claims[b].at}")
                }
            }
        }
        assertTrue(ticks > 1000, "Only $ticks ticks with a claim")
    }

    @Test
    fun `Combat · a man whose way out is gone fights from where he is and crosses no wall`() {
        for (seed in 1L..8L) {
            // A yard with one gate towards the soldier. He takes cover in it, then the cover goes and the gate is closed with a low wall.
            val yard = listOf(
                Shape.Box(24.0, 30.0, 4.0, 0.6), Shape.Box(32.0, 30.0, 4.0, 0.6), Shape.Box(24.0, 40.0, 12.0, 0.6), Shape.Box(24.0, 30.0, 0.6, 10.0), Shape.Box(35.4, 30.0, 0.6, 10.0),
            ).map { ScenarioCover(CoverKind.BRICK_WALL, it) }
            val world = Scenario(
                "trap", Size(60.0, 60.0), Vec2(30.0, 12.0), yard + ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(29.0, 34.0, 2.0, 0.6)),
                foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(30.0, 37.0))),
            ).world(seed)
            val man = world.foes[0]
            var rounds = 0
            fun play(seconds: Int) = repeat(seconds * 30) {
                world.soldier.hp = 1e6
                val before = man.pos
                rules.step(world, Input(holdFire = true))
                rounds += world.events.count { it is Event.Shot }
                assertTrue(man.pos.x in 24.6..35.4 && man.pos.y in 30.0..40.0, "$seed: tick ${world.tick}, from $before to ${man.pos}")
                assertTrue(world.cover.none { it.shape.gapTo(man.pos) < BODY_RADIUS - 0.01 }, "$seed: tick ${world.tick}, he stands in a wall at ${man.pos}")
            }
            play(8)
            world.removeCover(world.piece(CoverKind.SANDBAG_WALL).id)
            world.addCover(CoverKind.STONE_WALL_LOW, Shape.Box(28.0, 30.0, 4.0, 0.6))
            rounds = 0
            play(20)
            assertTrue(rounds >= 6, "$seed: only $rounds rounds in twenty seconds")
        }
    }

    @Test
    fun `Fingerprint · combat sub-state and claim count`() {
        val world = Scenario(
            "print", Size(60.0, 60.0), Vec2(30.0, 10.0), listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(33.0, 32.0, 3.0, 0.8)), ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(22.0, 32.0, 3.0, 0.8))),
            foes = List(2) { ScenarioFoe(100L + it, FoeKind.BANDOOKCHI, Vec2(28.0 + 4 * it, 37.0)) },
        ).world(3)
        // Stop while one of them still runs, so that he has a path.
        while (world.foes.none { fighterOf(world, it).plan?.step == Step.RUN && Fighting.of(world).pathOf(it) != null }) {
            check(world.tick < 600)
            rules.step(world, Input(holdFire = true))
        }
        val runs = world.foes.first { fighterOf(world, it).plan?.step == Step.RUN && Fighting.of(world).pathOf(it) != null }.id
        assertEquals(world.fingerprint(), world.copy().fingerprint())
        val changes = mapOf<String, (Fighter, Fighting) -> Unit>(
            "sub-state" to { man, _ -> man.plan = man.plan!!.copy(step = Step.LOOK) },
            "ticks left in it" to { man, _ -> man.plan = man.plan!!.copy(ticks = man.plan!!.ticks + 1) },
            "no claim any more" to { man, _ -> man.spot = null },
            "another claim" to { man, _ -> man.spot = man.spot!!.copy(at = man.spot!!.at.copy(x = man.spot!!.at.x + 0.01)) },
            "rounds" to { _, fighting -> fighting.guns.getValue(runs).rounds-- },
            "path" to { man, _ -> man.route.path = null },
            "next corner" to { man, _ -> man.route.next++ },
        )
        for ((name, change) in changes) {
            val copy = world.copy()
            change(fighterOf(copy, copy.foe(runs)!!), Fighting.of(copy))
            assertNotEquals(world.fingerprint(), copy.fingerprint(), name)
        }
    }
}
