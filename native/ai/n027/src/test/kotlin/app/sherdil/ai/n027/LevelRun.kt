package app.sherdil.ai.n027

import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import kotlin.test.Test
import kotlin.test.assertTrue

/** What a level changes, measured on a soldier who stands in the open and never fires. */
class LevelRun {
    /** One run. The delay is in ticks, from the first look at him to the first shot. */
    private class Run(val foes: Int, val delay: Long, val shots: Int, val hits: Int, val damage: Double, val ticks: Long)

    @Test
    fun `Run · numbers, reaction, accuracy and damage move with the level`() {
        val measures = Difficulty.entries.map { level ->
            val runs = eachSeed(1L..SEEDS) { play(it, level) }
            val foes = runs.map { it.foes }.distinct().single().toDouble()
            val delay = runs.sumOf { it.delay }.toDouble() / runs.size / TICKS_PER_SECOND
            val hitRate = runs.sumOf { it.hits }.toDouble() / runs.sumOf { it.shots }
            val damage = runs.sumOf { it.damage } / runs.sumOf { it.ticks } * TICKS_PER_SECOND * 60
            val perHit = runs.sumOf { it.damage } / runs.sumOf { it.hits }
            println("$level: foes %.0f, first shot after %.2f s, hit rate %.1f%% of ${runs.sumOf { it.shots }} shots, damage a minute %.0f, a hit %.1f".format(foes, delay, hitRate * 100, damage, perHit))
            listOf(foes, delay, hitRate, damage, perHit)
        }
        val (foes, delay, hitRate, damage, perHit) = List(5) { number -> measures.map { it[number] } }
        val sound = foes == listOf(8.0, 10.0, 12.0, 13.0) && delay.zipWithNext().all { (easier, harder) -> harder < easier } &&
            listOf(hitRate, damage).all { row -> row.zipWithNext().all { (easier, harder) -> harder > easier } } &&
            // More men do more damage in a minute on any level. The damage of one hit shows the level itself, and chance alone never moves it by a tenth.
            perHit.zipWithNext().all { (easier, harder) -> harder > easier * 1.1 }
        println("arena levels: ${if (sound) "OK" else "FAIL"} checked ${measures.sumOf { it.size }}")
        assertTrue(sound)
    }

    private fun play(seed: Long, level: Difficulty): Run {
        val world = yard.atLevel(seed, level).world(seed, Options(level))
        val rules = Rules.BASE.withDirector()
        var seen: Long? = null
        var first: Long? = null
        var shots = 0
        var hits = 0
        var damage = 0.0
        for (tick in 0L until 60L * TICKS_PER_SECOND) {
            rules.step(world, Input(holdFire = true))
            if (seen == null && world.foes.any { Senses.of(world)[it].seesNow }) seen = tick
            val fired = world.events.count { it is Event.Shot && it.who != world.soldier.id }
            if (first == null && fired > 0) first = tick
            shots += fired
            for (hit in world.events) if (hit is Event.Hit && hit.target == world.soldier.id) {
                hits++
                damage += hit.damage
            }
            if (world.status != Status.PLAYING) break
        }
        val start = checkNotNull(first) { "Seed $seed: nobody fired on $level" }
        return Run(world.foes.size, start - checkNotNull(seen), shots, hits, damage, world.tick - start)
    }

    private companion object {
        const val SEEDS = 60L

        /** Ten riflemen in two rows walk towards the soldier over open ground. */
        val yard = List(10) { index ->
            val from = Vec2(82.0 + index % 5 * 9.0, 100.0 - index / 5 * 6.0)
            ScenarioFoe(1L + index, FoeKind.BANDOOKCHI, from, Routine.Patrol(listOf(from, Vec2(from.x, from.y + 20.0))))
        }.let { foes -> Scenario("yard", Size(200.0, 200.0), soldier = Vec2(100.0, 150.0), foes = foes, setups = listOf(SquadPlan(listOf(PlannedSquad(1, foes.map { it.id }))))) }
    }
}
