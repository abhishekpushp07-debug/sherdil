package app.sherdil.ai.n027

import app.sherdil.ai.squads.Arrived
import app.sherdil.ai.squads.Squads
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.randomPilot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The soldier roams a fenced lane that looks onto the bait, an entry nearest every caller. */
class EntryRun {
    private val bait = Vec2(80.0, 100.0)

    /** Always hidden behind a wall, and often less than 25 m from the soldier. */
    private val close = Vec2(80.0, 193.0)
    private val lane = Shape.Box(70.0, 145.0, 20.0, 40.0)

    private class Count(val squads: Int, val men: Int, val refused: Int, val used: Int, val closeRefused: Int, val tooNear: Int, val inSight: Int, val strays: Int, val places: List<Vec2>)

    @Test
    fun `Run · five hundred seeds and nobody pops in`() {
        val counts = eachSeed(1L..500L, ::play)
        val men = counts.sumOf { it.men }
        val refused = counts.sumOf { it.refused }
        val used = counts.sumOf { it.used }
        val close = counts.sumOf { it.closeRefused }
        val bad = counts.sumOf { it.tooNear + it.inSight + it.strays }
        println("seeds=${counts.size} squads=${counts.sumOf { it.squads }} bait refused=$refused bait used=$used hidden but too close refused=$close")
        println("under 25 m=${counts.sumOf { it.tooNear }} in sight within 150 m=${counts.sumOf { it.inSight }} not through the gate=${counts.sumOf { it.strays }}")
        val sound = counts.size == 500 && used == 0 && bad == 0 && men >= 300 && refused >= 300 && close >= 300
        println("arena entry: ${if (sound) "OK" else "FAIL"} checked $men")
        assertTrue(sound)
        assertEquals(counts[0].places, play(1).places, "A seed repeats exactly")
    }

    private fun play(seed: Long): Count {
        val world = map(seed).world(seed)
        val rules = Rules.BASE.withDirector()
        val pilot = randomPilot(seed)
        val rng = Rng(seed + 10_000)
        val entries = listOf(
            bait, Vec2(80.0, 1.0), close, Vec2(150.0, 1.0), Vec2(1.0, 30.0), Vec2(159.0, 30.0), Vec2(1.0, 219.0), Vec2(159.0, 219.0),
        )
        var squads = 0
        val places = mutableListOf<Vec2>()
        var refused = 0
        var used = 0
        var closeRefused = 0
        var tooNear = 0
        var inSight = 0
        var strays = 0
        repeat(600) { tick ->
            if (tick % 150 == 20) world.expect(Vec2(bait.x + rng.between(-5.0, 5.0), bait.y + rng.between(-5.0, 5.0)), entries, men = 1 + rng.below(5))
            val asked = Squads.of(world).due.associate { it.id to it.men }
            val before = world.foes.associate { it.id to it.pos }
            rules.step(world, pilot(world))
            val soldier = world.soldier.pos
            // Nobody walks this far in a tick, so a man so far from where he was has been put there. The men who are new are the men who were asked for.
            val fresh = world.foes.filter { it.id !in before }
            strays += world.foes.count { man -> before[man.id]?.let { distance(it, man.pos) > MOST_WALKED } ?: false }
            if (fresh.size != world.events.filterIsInstance<Arrived>().sumOf { asked.getValue(it.squad) }) strays++
            for (arrival in world.events.filterIsInstance<Arrived>()) {
                squads++
                if (distance(arrival.at, bait) <= 4.5) used++ else if (plainSight(world, soldier, bait)) refused++
                // Only the bait is nearer to a caller than this one.
                if (distance(arrival.at, close) > 4.5 && distance(soldier, close) < 25.0 && !plainSight(world, soldier, close)) closeRefused++
            }
            for (man in fresh) {
                places += man.pos
                if (distance(soldier, man.pos) < 25.0) tooNear++
                if (distance(soldier, man.pos) <= 150.0 && plainSight(world, soldier, man.pos)) inSight++
            }
        }
        return Count(squads, places.size, refused, used, closeRefused, tooNear, inSight, strays, places)
    }

    /** Walls and huts stand anywhere except in the lane and between it and the bait. */
    private fun map(seed: Long): Scenario {
        val rng = Rng(seed)
        fun fence(x: Double, y: Double, w: Double, h: Double) = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(x, y, w, h))
        val fences = with(lane) { listOf(fence(x, y, w, 0.5), fence(x, y + h, w, 0.5), fence(x, y, 0.5, h), fence(x + w, y, 0.5, h)) }
        val screen = ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(62.0, 188.0, 36.0, 1.0))
        val walls = List(30) {
            val left = rng.next() < 0.5
            val wide = rng.next() < 0.5
            val kind = rng.pick(listOf(CoverKind.BRICK_WALL, CoverKind.HUT_WALL, CoverKind.STONE_WALL_HIGH, CoverKind.CRATE))
            val x = if (left) rng.between(4.0, 48.0) else rng.between(100.0, 144.0)
            ScenarioCover(kind, Shape.Box(x, rng.between(4.0, 204.0), if (wide) 12.0 else 1.0, if (wide) 1.0 else 12.0))
        }
        return Scenario("entry", Size(160.0, 220.0), soldier = Vec2(80.0, 165.0), cover = fences + screen + walls)
    }

    private companion object {
        /** The fastest foe runs 5.2 m in a second. */
        const val MOST_WALKED = 0.2
    }
}
