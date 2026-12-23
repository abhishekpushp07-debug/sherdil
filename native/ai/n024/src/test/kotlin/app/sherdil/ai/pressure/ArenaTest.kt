package app.sherdil.ai.pressure

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Pilot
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
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Full fights in one arena: the soldier has sandbags before him and more cover to his right, and four men come from the south. */
class ArenaTest {
    private val rules = Rules.BASE.withPressure()
    private val places = listOf(Vec2(50.0, 64.0), Vec2(43.0, 62.0), Vec2(57.0, 63.0), Vec2(50.0, 67.0))
    private fun arena(vararg kinds: FoeKind) = Scenario(
        id = "arena",
        size = Size(100.0, 100.0),
        soldier = Vec2(48.0, 40.0),
        cover = listOf(
            ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(45.0, 40.7, 15.0, 0.6)),
            ScenarioCover(CoverKind.ROCK, Shape.Box(44.0, 58.0, 3.0, 1.0)),
            ScenarioCover(CoverKind.ROCK, Shape.Box(53.0, 59.0, 3.0, 1.0)),
            ScenarioCover(CoverKind.ROCK, Shape.Box(40.0, 65.0, 3.0, 1.0)),
            ScenarioCover(CoverKind.ROCK, Shape.Box(57.0, 66.0, 3.0, 1.0)),
            ScenarioCover(CoverKind.ROCK, Shape.Box(44.0, 71.0, 3.0, 1.0)),
            ScenarioCover(CoverKind.ROCK, Shape.Box(53.0, 72.0, 3.0, 1.0)),
        ),
        foes = kinds.mapIndexed { i, kind -> ScenarioFoe(10L + i, kind, places[i]) },
    )

    @Test
    fun `Arena · grenades, retreat and suppression keep their numbers in full fights`() {
        val count = sortedMapOf<String, Int>()
        fun counts(what: String) = count.merge(what, 1, Int::plus)
        // He shoots back for two seconds of every fifteen.
        val pilot = careful { Input(aad = it.tick % 450 >= 60) }
        for (seed in 1L..20L) {
            val world = arena(FoeKind.BANDOOKCHI, FoeKind.GOLABAAZ, FoeKind.BANDOOKCHI, FoeKind.GOLABAAZ).world(seed)
            var warned: Pair<Long, Long>? = null
            var lastThrow = -1000L
            var quiet = -1000L
            val back = mutableSetOf<Long>()
            while (world.tick < 1800 && world.status == Status.PLAYING) {
                val now = world.tick
                val seen = world.foes.associate { it.id to Senses.of(world)[it].lastSeenTick }
                rules.step(world, pilot(world))
                val at = "Seed $seed, tick $now"
                for (event in world.events) when (event) {
                    is Tell -> if (event.act == Act.THROW) {
                        assertTrue(now - checkNotNull(seen[event.who]) > 180, "$at: he has not lost sight for six seconds")
                        assertTrue(now - lastThrow >= 240, "$at: ${now - lastThrow} ticks after the last throw")
                        lastThrow = now
                        warned = event.who to now
                        counts("warnings")
                    }
                    is Danger -> {
                        val (who, since) = checkNotNull(warned)
                        val hit = world.events.any { it is Event.Hit && it.target == who }
                        assertTrue(who == event.by && (hit || now - since == 36L), "$at: ${now - since} ticks after the warning")
                        counts(if (hit) "dropped" else "thrown")
                    }
                    is Exploded -> {
                        assertEquals(105, now - event.thrownTick, at)
                        counts("bursts")
                    }
                    is Suppressed -> {
                        assertTrue(event.strength > 0 && event.strength <= 1, at)
                        quiet = now
                        if (pinned(world, world.soldier.id)) counts("pinned")
                    }
                    is PatchesUp -> counts("healing")
                    else -> {}
                }
                val soldiers = suppression(world, world.soldier.id)
                assertEquals(now - quiet < 60, soldiers > 0, "$at: his fright lasts two seconds")
                for (foe in world.foes) {
                    val goal = Pressure.of(world).hurt[foe.id]?.goal ?: continue
                    if (!back.add(foe.id)) continue
                    val known = checkNotNull(quarryOf(world, foe.id))
                    assertTrue(foe.hp < 35 && distance(goal, known) >= distance(foe.pos, known) + 5.8, "$at: he falls back from ${foe.pos} to $goal")
                    counts("retreats")
                }
            }
            counts(world.status.name)
        }
        for (what in listOf("thrown", "bursts", "pinned", "retreats", "healing")) assertTrue(count.getOrDefault(what, 0) > 0, "$what: $count")
    }

    private fun quarryOf(world: World, who: Long) = Senses.of(world)[checkNotNull(world.foe(who))].lastSeen

    private fun World.isQuiet() = events.none { it is Event.Shot } && Pressure.of(this).grenades.isEmpty()

    /** He shows himself for two seconds and ducks. If he moves, he creeps behind the sandbags to a new place once it is quiet for a second. */
    private fun ducks(moves: Boolean): Pilot {
        var quiet = 0
        return { world ->
            if (quiet <= 30) quiet = if (world.tick >= 60 && world.isQuiet()) quiet + 1 else 0
            Input(mx = if (moves && quiet > 30 && world.soldier.pos.x < 55.5) 1.0 else 0.0, aad = world.tick >= 60, holdFire = true)
        }
    }

    @Test
    fun `Arena · the lull lets him change his place`() {
        for (seed in 1L..20L) {
            // The men come from another place in every run.
            val scenario = arena(FoeKind.GOLABAAZ, FoeKind.BANDOOKCHI).let { arena ->
                arena.copy(foes = arena.foes.map { it.copy(pos = it.pos + Vec2(seed % 5 - 2.0, seed % 4 - 1.5)) })
            }
            val world = scenario.world(seed)
            val log = InputLog(scenario.id, seed)
            val pilot = ducks(moves = true)
            while (world.tick < 600 && world.status == Status.PLAYING) {
                val input = pilot(world)
                log.record(world, input)
                rules.step(world, input)
            }
            assertTrue(world.soldier.pos.x - scenario.soldier.x > 6, "Seed $seed: he is at ${world.soldier.pos}")
            assertEquals(100.0, world.soldier.hp, "Seed $seed: unhurt")

            // The replay shows the lull: no shot and no grenade on the ground.
            val replay = scenario.world(seed)
            var lull = 0
            var longest = 0
            log.play(replay, rules.with(Stage.END) {
                lull = if (it.tick >= 60 && it.isQuiet()) lull + 1 else 0
                longest = maxOf(longest, lull)
            })
            assertEquals(world.fingerprint(), replay.fingerprint())
            assertTrue(longest >= 90, "Seed $seed: $longest quiet ticks")

            val stays = scenario.world(seed)
            val still = ducks(moves = false)
            while (stays.tick < 600 && stays.status == Status.PLAYING) rules.step(stays, still(stays))
            assertTrue(stays.soldier.hp < 100, "Seed $seed: who stays is hurt")
        }
    }
}
