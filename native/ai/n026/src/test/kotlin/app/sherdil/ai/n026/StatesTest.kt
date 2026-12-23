package app.sherdil.ai.n026

import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.plus
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The second table of docs/v2/AI.md is the promise, and the rules are what really happens. */
class StatesTest {
    private data class Row(val move: String, val from: String, val whenever: String, val to: String, val sign: String) {
        val numbers get() = Regex("\\d+").findAll(whenever).map { it.value.toInt() }.toList()
    }

    /** What the rules did: who was what before and after, and the number that decided it. The other numbers of the condition follow. */
    private data class Move(val from: Set<String>, val to: Set<String>, val numbers: List<Int>) {
        constructor(from: Set<String>, to: Set<String>, number: Int) : this(from, to, listOf(number))

        fun with(metres: Double) = copy(numbers = numbers + metres.toInt())
    }

    /** N022 reads every line that starts with a bar and a space as a row of its own table, so these have no space. */
    private val rows = File(System.getProperty("repo"), "docs/v2/AI.md").readText().substringAfter("## When a squad loses its nerve", "").substringBefore("\n## ")
        .lines().filter { it.startsWith("|") }.drop(2)
        .map { line -> line.split("|").map { it.trim() } }.map { Row(it[1], it[2], it[3], it[4], it[5]) }

    private val rules = Rules.BASE.withMorale()

    private fun World.play(input: Input = Input()) {
        check(status == Status.PLAYING)
        rules.step(this, input)
    }

    private fun World.stateOf(man: Long): String {
        val foe = foe(man)
        return when {
            man in Morale.of(this).tied -> "Tied"
            foe == null -> "Gone"
            foe.surrendered -> "Surrendered"
            mindOf(this, foe).out -> "Fleeing"
            else -> "Fighting"
        }
    }

    private fun World.statesOf(men: List<Long>) = men.mapTo(sortedSetOf()) { stateOf(it) }

    /** Three men far from the soldier and one near him, all in the fight. The first two are the weaker half. */
    private fun squad() = field(Vec2(50.0, 20.0)).let { world ->
        val men = world.bringIn(*listOf(28.0, 26.0, 24.0, 40.0).map { FoeKind.BANDOOKCHI to Vec2(50.0, it) }.toTypedArray())
        men.forEach(world::alarm)
        repeat(3) { world.play() }
        world to men
    }

    /** Lowers their morale a point at a time until somebody changes. Only those who did count. */
    private fun fallFrom(morale: Int): Move {
        val (world, men) = squad()
        Morale.of(world)[1]!!.morale = morale + 0.5
        world.play()
        for (left in morale downTo 0) {
            val before = men.associateWith { world.stateOf(it) }
            Morale.of(world)[1]!!.morale = left.toDouble()
            world.play()
            val changed = men.filter { world.stateOf(it) != before[it] }
            if (changed.isNotEmpty()) return Move(changed.mapTo(sortedSetOf()) { before.getValue(it) }, world.statesOf(changed), left)
        }
        error("Nothing broke them")
    }

    /** A man alone gives up ten metres from the soldier. */
    private fun prisoner() = field().let { world ->
        val man = world.bringIn(FoeKind.BANDOOKCHI to Vec2(50.0, 40.0)).single()
        world.alarm(man)
        world.play()
        Morale.of(world)[1]!!.morale = 5.0
        world.play()
        world to man
    }

    /** Whole seconds until he is something else. */
    private fun World.wait(man: Long, input: Input = Input()): Move {
        val from = stateOf(man)
        val ticks = (1..3000).first {
            play(input)
            stateOf(man) != from
        }
        return Move(setOf(from), setOf(stateOf(man)), ticks / 30)
    }

    private val played = mapOf(
        "morale-30" to { fallFrom(60) },
        // The half that is shaken already runs, and the break decides over those who still fight.
        "morale-15" to { fallFrom(29).with(CORNERED) },
        "reach-exit" to {
            val (world, men) = squad()
            Morale.of(world)[1]!!.morale = 30.0
            world.play()
            val man = men.first { world.stateOf(it) == "Fleeing" }
            val exit = Vec2(50.0, 20.0)
            var left = 0.0
            while (world.stateOf(man) == "Fleeing") {
                check(world.tick < 900) { "He never gets there" }
                left = distance(world.foe(man)!!.pos, exit)
                world.play()
            }
            // The step that takes him out begins just over the limit.
            Move(setOf("Fleeing"), setOf(world.stateOf(man)), left.toInt())
        },
        "tie" to {
            val (world, man) = prisoner()
            world.soldier.pos = world.foe(man)!!.pos + Vec2(0.0, 1.0)
            world.wait(man, Input(tie = true))
        },
        "rearm" to {
            val (world, man) = prisoner()
            world.soldier.pos = world.foe(man)!!.pos + Vec2(0.0, WATCHED + 1.0)
            world.wait(man).with(WATCHED)
        },
    )

    @Test
    fun `States · the doc table lists morale moves`() {
        assertEquals(played.keys.toList(), rows.map { it.move })
        for (row in rows) {
            val move = played.getValue(row.move)()
            fun named(states: String) = states.split(" or ").toSortedSet()
            assertEquals(Move(named(row.from), named(row.to), row.numbers), move, row.move)
            assertEquals(true, row.sign.length > 20, "${row.move} says how the player can read it")
        }
    }
}
