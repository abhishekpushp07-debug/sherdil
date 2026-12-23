package app.sherdil.firstnight

import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.squads.Squads
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Options
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LevelsTest {
    private val mission = chowki7()

    private fun Mission.groups() = (steps[2] as Step.Defend).probes.map { probe -> probe.men.map { it.id } }

    /** The guards, the south, the south-east and the west group. */
    private fun Mission.counts() = listOf(scenario.foes.size) + groups().map { it.size }

    @Test
    fun `Levels · every group grows and shrinks for itself, and Jawan is the night as it was written`() {
        val wanted = mapOf(
            Difficulty.RANGROOT to listOf(2, 3, 4, 3), Difficulty.JAWAN to listOf(2, 4, 5, 4),
            Difficulty.COMMANDO to listOf(2, 5, 6, 4), Difficulty.SHERDIL to listOf(3, 5, 6, 5),
        )
        for ((level, counts) in wanted) for (seed in 1L..20L) assertEquals(counts, mission.atLevel(seed, level).counts(), "$level, seed $seed")
        assertEquals(mission.roster, mission.atLevel(3, Difficulty.JAWAN).roster)
    }

    @Test
    fun `Levels · the scout with the radio always comes, and every night can be played`() {
        for (level in Difficulty.entries) for (seed in 1L..20L) {
            val night = mission.atLevel(seed, level)
            assertEquals(night, Night.of(mission.start(seed, Options(level))).mission, "$level, seed $seed")
            assertTrue(ChowkiId.SCOUT in night.groups()[2], "$level, seed $seed")
            assertEquals(emptyList(), night.problems(), "$level, seed $seed")
        }
    }

    @Test
    fun `Levels · on every level each group comes whole, is one squad and burns the hut with two men`() {
        for (level in Difficulty.entries) {
            val attempt = Attempt(mission, NIGHT_RULES, seed = 5, Options(level))
            val night = Night.of(attempt.world)
            attempt.world.soldier.pos = Vec2(140.0, 60.0)
            night.arrived = -1L * ticks(60)
            while (attempt.world.tick < ticks(75)) {
                // Nobody defends the hut here.
                night.hutLoss = 0
                attempt.step(Input(holdFire = true))
                assertEquals(Status.PLAYING, attempt.world.status, "$level")
            }
            val squads = Squads.of(attempt.world).all.map { squad -> squad.members.map { it.id }.sorted() }
            val groups = night.mission.groups()
            for (group in groups + listOf(night.mission.scenario.foes.map { it.id })) assertTrue(group.sorted() in squads, "$level: $group in $squads")
            assertEquals(2, groups[0].count { night.isAtHut(night.orders.getValue(it)) }, "$level")
        }
    }

    @Test
    fun `Levels · no two men of a group share a place, at the edge of the map or around the hut`() {
        fun assertApart(places: List<Vec2>, where: String) {
            for ((index, one) in places.withIndex()) for (other in places.drop(index + 1)) {
                assertTrue(distance(one, other) >= 0.8, "$where, $one and $other")
            }
        }
        for (level in Difficulty.entries) for (seed in 1L..20L) {
            val world = mission.start(seed, Options(level))
            val night = Night.of(world)
            val grid = gridOf(world)
            for (group in night.defend.probes) {
                for (entry in night.defend.probes) {
                    val where = "$level, seed $seed, ${group.men.size} men at the entry of ${entry.men[0].id}"
                    val places = group.placesAt(entry)
                    assertApart(places, where)
                    assertTrue(places.size >= group.men.size, "$where find only ${places.size} places")
                }
                val posts = group.men.indices.map { night.postOf(group, it, isBurner = it < 2) }
                assertApart(posts, "$level, posts of ${group.men[0].id}")
                for (post in posts) assertTrue(grid.clear(post, post), "$level, nobody can stand at $post")
            }
        }
    }

    @Test
    fun `Levels · a recorded night plays again on its own level`() {
        for (level in Difficulty.entries) {
            val attempt = Attempt(mission, NIGHT_RULES, seed = 9, Options(level))
            val log = InputLog(mission.scenario.id, seed = 9, options = Options(level))
            repeat(ticks(20)) {
                val input = Input(mx = -1.0, holdFire = true)
                log.record(attempt.world, input)
                attempt.step(input)
            }
            assertEquals(attempt.world.fingerprint(), mission.replay(log, NIGHT_RULES).fingerprint(), "$level")
        }
    }
}
