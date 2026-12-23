package app.sherdil.ai.pressure

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Whole runs of a plain scenario. Nothing is set by hand, so these hold only when every phase below works too. */
class RealTest {
    private val thrower = 10L

    /** He looks north, at a soldier behind sandbags. */
    private val sandbags = Scenario(
        id = "sandbags",
        size = Size(100.0, 100.0),
        soldier = Vec2(50.0, 40.0),
        cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(45.0, 40.7, 10.0, 0.6))),
        foes = listOf(ScenarioFoe(thrower, FoeKind.GOLABAAZ, Vec2(50.0, 64.0))),
    )

    /** The soldier shows himself for two seconds and then holds the button. */
    private val ducks: Pilot = { Input(aad = it.tick >= 60, holdFire = true) }

    @Test
    fun `Real · from the warning until the grenade leaves his hand he neither moves nor fires`() {
        for (seed in 1L..5L) {
            val world = sandbags.world(seed)
            val rules = Rules.BASE.withPressure()
            // He stands up now and then, so there is somebody to shoot at as well.
            val pilot: Pilot = { Input(aad = it.tick >= 60 && it.tick % 250 !in 0..13, holdFire = true) }
            var start: Vec2? = null
            var throws = 0
            while (world.tick < 1000 && world.status == Status.PLAYING) {
                rules.step(world, pilot(world))
                val man = world.foes[0]
                start?.let {
                    assertEquals(it, man.pos, "Seed $seed, tick ${world.tick}")
                    assertTrue(world.events.none { event -> event is Event.Shot && event.who == thrower }, "Seed $seed, tick ${world.tick}")
                }
                if (world.events.any { it is Tell && it.act == Act.THROW }) start = man.pos
                if (world.events.any { it is Danger }) {
                    start = null
                    throws++
                }
            }
            assertTrue(throws > 0, "Seed $seed")
        }
    }

    @Test
    fun `Real · whoever stays behind his cover gets a grenade, and whoever leaves its circle does not feel it`() {
        for (seed in 1L..5L) {
            /** All three grenades, or as many as he lives to see. */
            fun play(pilot: Pilot): List<Event> {
                val world = sandbags.world(seed)
                val rules = Rules.BASE.withPressure()
                return buildList {
                    while (world.tick < 1000 && world.status == Status.PLAYING) {
                        rules.step(world, pilot(world))
                        addAll(world.events)
                    }
                }
            }
            fun List<Event>.blasts() = count { it is Event.Hit && it.target != thrower && it.cause == Cause.BLAST }

            val stays = play(ducks)
            val circle = assertNotNull(stays.filterIsInstance<Danger>().firstOrNull(), "Seed $seed: nobody threw")
            assertEquals(thrower, circle.by)
            assertTrue(distance(circle.at, sandbags.soldier) < circle.radius, "Seed $seed: the circle lies around him")
            // One that lands beyond the sandbags does him no harm, but not all three do.
            assertTrue(stays.blasts() > 0, "Seed $seed: he stayed")
            val leaves = play(careful(ducks))
            assertTrue(leaves.any { it is Exploded }, "Seed $seed: he lived to see it")
            assertEquals(0, leaves.blasts(), "Seed $seed: he left the circle")
        }
    }

    @Test
    fun `Real · cover does not save him from a rusher, who comes from the side`() {
        val rushed = sandbags.copy(id = "rushed", foes = listOf(ScenarioFoe(10, FoeKind.DHAAVA, Vec2(50.0, 64.0)), ScenarioFoe(11, FoeKind.DHAAVA, Vec2(48.0, 17.0))))
        for (seed in 1L..5L) {
            val world = rushed.world(seed)
            // The second one comes from behind and looks his way.
            world.foes[1].heading = PI
            val rules = Rules.BASE.withPressure()
            var hits = 0
            while (world.tick < 960 && world.status == Status.PLAYING) {
                rules.step(world, ducks(world))
                val inFront = world.events.filterIsInstance<Event.Shot>().filter { it.who != world.soldier.id && inFrontArc(world.soldier.pos, world.soldier.heading, it.from) }
                assertEquals(emptyList(), inFront, "Seed $seed: nobody fires from the front")
                if (world.tick > 60) hits += world.events.count { it is Event.Hit && it.target == world.soldier.id && it.cause == Cause.BULLET }
            }
            assertTrue(hits > 0, "Seed $seed")
        }
    }

    @Test
    fun `Real · a soldier who stays is flanked, and one who moves on is not`() {
        val long = sandbags.copy(
            id = "long sandbags", foes = listOf(ScenarioFoe(10, FoeKind.DHAAVA, Vec2(50.0, 64.0))),
            cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(45.0, 40.7, 45.0, 0.6))),
        )
        // He ducks as before, and creeps on behind his cover from the third second to the end.
        val moves: Pilot = { ducks(it).copy(mx = if (it.tick >= 90) 1.0 else 0.0) }
        for (seed in 1L..20L) {
            /** Hits from his side. Whoever has given up may still fire at him from far away. */
            fun hits(pilot: Pilot): Int {
                val world = long.world(seed)
                val rules = Rules.BASE.withPressure()
                var hits = 0
                while (world.tick < 600 && world.status == Status.PLAYING) {
                    rules.step(world, pilot(world))
                    if (world.tick > 60) hits += world.events.count { it is Event.Hit && it.target == world.soldier.id && distance(it.from, it.at) < 12 }
                }
                return hits
            }
            assertTrue(hits(ducks) > 0, "Seed $seed: who stays is hit")
            assertEquals(0, hits(moves), "Seed $seed: who moves on is not")
        }
    }

    @Test
    fun `Real · a rusher who comes round a long wall fires soon after his yell`() {
        for (seed in 1L..5L) {
            val world = longWall.world(seed)
            val rules = Rules.BASE.withPressure()
            var yell: Long? = null
            var shot: Long? = null
            while (world.tick < 960 && world.status == Status.PLAYING) {
                rules.step(world, slips(world))
                if (world.events.any { it is Yell }) yell = yell ?: world.tick
                if (yell != null && world.events.any { it is Event.Shot }) shot = shot ?: world.tick
            }
            val wait = assertNotNull(shot, "Seed $seed: no shot") - assertNotNull(yell, "Seed $seed: no yell")
            assertTrue(wait < 90, "Seed $seed: $wait ticks after his yell")
        }
    }

    /** The soldier goes behind the west end of a long wall while a rusher sees him. */
    private val longWall = Scenario(
        id = "long wall",
        size = Size(100.0, 100.0),
        soldier = Vec2(33.5, 40.0),
        cover = listOf(ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(35.0, 40.7, 30.0, 0.6))),
        foes = listOf(ScenarioFoe(10, FoeKind.DHAAVA, Vec2(48.0, 64.0))),
    )
    private val slips: Pilot = { Input(mx = if (it.tick in 40..75) 1.0 else 0.0, aad = it.tick > 75, holdFire = true) }
}
