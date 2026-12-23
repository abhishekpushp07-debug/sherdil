package app.sherdil.firstnight.pacing

import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Plan
import app.sherdil.firstnight.Player
import app.sherdil.firstnight.SaveSlot
import app.sherdil.firstnight.Sitting
import app.sherdil.firstnight.Step
import app.sherdil.firstnight.beginnerByTheHut
import app.sherdil.firstnight.beginnerByTheMarks
import app.sherdil.firstnight.charges
import app.sherdil.firstnight.clearYard
import app.sherdil.firstnight.finish
import app.sherdil.firstnight.go
import app.sherdil.firstnight.hold
import app.sherdil.firstnight.ignoresTheHut
import app.sherdil.firstnight.inTheOpen
import app.sherdil.firstnight.knowsTheMap
import app.sherdil.firstnight.loss.FatalHit
import app.sherdil.firstnight.loss.LossCause
import app.sherdil.firstnight.loss.Reason
import app.sherdil.firstnight.loss.loss
import app.sherdil.firstnight.loss.lossReport
import app.sherdil.firstnight.loss.metresFrom
import app.sherdil.firstnight.loss.text
import app.sherdil.firstnight.noDevices
import app.sherdil.firstnight.place
import app.sherdil.firstnight.shelf
import app.sherdil.firstnight.tank
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.guard
import app.sherdil.rules.hostile
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.save.Language

private val PILOTS = mapOf(
    "hut" to beginnerByTheHut, "marks" to beginnerByTheMarks, "map" to knowsTheMap, "shelf" to shelf, "tank" to tank,
    "open" to inTheOpen, "armoury" to ignoresTheHut, "nodevices" to noDevices, "charges" to charges,
)

private const val LONGEST = 15 * 60 * TICKS_PER_SECOND

/** So long after the end he must still be alive to count as saved. */
private const val SAFE = 15 * TICKS_PER_SECOND

/** The places a better player holds when he tries again. The luck is the same in every try, so only the place differs. */
private val POSTS = mapOf(
    "trench" to Vec2(84.0, 114.3), "bank" to Vec2(74.0, 105.0), "rock" to Vec2(103.0, 107.0), "tank" to Vec2(112.5, 119.4), "west trench" to Vec2(73.5, 114.3),
)

/** One night and every control in it. */
private class Night(val attempt: Attempt, val inputs: List<Input>)

/** The players of N039 know a night without a door, so each of them pushes it open first. The careful ones come back to the yard. */
private fun withDoor(attempt: Attempt, plan: Plan) = iterator {
    val outside = Player(attempt)
    if (plan === shelf || plan === tank || plan === noDevices) clearYard(outside)
    go(outside, Vec2(54.3, 91.2))
    for (tick in 1..30) if (attempt.world.cover.any { it.id == ARMOURY_DOOR }) yield(Input(my = 1.0, stance = Stance.CROUCH))
    plan(Player(attempt))
}

private fun play(attempt: Attempt, controls: Iterator<Input>, until: Long = LONGEST.toLong()): Night {
    val inputs = mutableListOf<Input>()
    while (attempt.world.status == Status.PLAYING && attempt.world.tick < until) {
        inputs += if (controls.hasNext()) controls.next() else Input()
        attempt.step(inputs.last())
    }
    return Night(attempt, inputs)
}

/** What he could have done instead, from this world on. The danger is where the fatal shot came from. */
private enum class Act { RUN, COVER, STAY }

private fun lives(from: World, end: Long, act: Act, danger: Vec2, blast: Boolean): String {
    val attempt = FirstNight.resume(from.copy(), Sitting(), SaveSlot.PRACTICE)
    val me = Player(attempt)
    val controls = when (act) {
        Act.STAY -> iterator { while (true) yield(Input()) }
        Act.RUN -> iterator {
            while (true) {
                val near = attempt.world.foes.filter { it.hostile }.minByOrNull { distance(it.pos, me.at) }?.pos
                val away = me.at - (if (blast) danger else near ?: danger)
                val far = maxOf(away.length, 1e-6)
                yield(Input(mx = away.x / far, my = away.y / far, sprint = true, holdFire = true))
            }
        }
        Act.COVER -> {
            val spot = me.shelter(danger) ?: return "none"
            iterator {
                go(me, spot, holdFire = true)
                while (true) yield(Input(aad = true, holdFire = true))
            }
        }
    }
    return if (play(attempt, controls, end + SAFE).attempt.world.soldier.hp > 0.0) "yes" else "no"
}

private fun stepOf(world: World) = FirstNight.mission.steps[FirstNight.stepOf(world) - 1]

/** Goes on from the last checkpoint with a better player, who holds one place after another. Each place is one try. */
private fun retries(lost: World): String {
    val step = stepOf(lost)
    if (step is Step.Reach) return "retry from the beginning of the night"
    val won = POSTS.filterValues { post ->
        val attempt = FirstNight.resume(lost.copy(), Sitting(), SaveSlot.PRACTICE)
        val again = iterator {
            val me = Player(attempt)
            place(me)
            hold(me, listOf(post) + (POSTS.values - post).take(2))
            finish(me)
        }
        play(attempt, again).attempt.world.status == Status.WON
    }
    return "health ${lost.soldier.hp.toInt()} at the checkpoint of ${step.id}, retries won ${won.size} of ${POSTS.size} ${won.keys}"
}

/** Arguments: the player, the first and the last seed, and the level. */
fun main(args: Array<String>) {
    val (name, first, last, level) = args
    val plan = requireNotNull(PILOTS[name]) { "There is no player $name, only ${PILOTS.keys}" }
    val options = Options(Difficulty.valueOf(level.uppercase()))
    val lines = (first.toLong()..last.toLong()).toList().parallelStream().map { seed -> seed to report(plan, seed, options) }.toList()
    lines.forEach { (seed, line) -> println("seed $seed: ${line.second}") }
    println("$name on $level: " + lines.groupingBy { (_, line) -> line.first }.eachCount())
}

/** A short word for the count, and the whole story. */
private fun report(plan: Plan, seed: Long, options: Options): Pair<String, String> {
    val night = FirstNight.attempt(seed, options).let { play(it, withDoor(it, plan)) }
    val world = night.attempt.world
    val seconds = world.tick / TICKS_PER_SECOND
    if (world.status != Status.LOST) return "${world.status}" to "${world.status} after $seconds s with health ${world.soldier.hp.toInt()}"
    val report = checkNotNull(world.lossReport(0.0))
    val words = report.text(Language.ENGLISH).run { "$title | ${facts.joinToString()} | ${advice ?: "no advice"}" }
    val fell = world.loss?.primary as? LossCause.SoldierFell
    val short = if (fell == null) "hut" else "fell, ${fell.reason ?: "no reason"}"
    val stood = fell?.let { "\n    ${stood(world, it)}" }.orEmpty()
    // The other things he could have done are played from copies of this night, on the ticks before its end.
    val befores = fell?.hit?.let { hit -> alternatives(night, seed, options, hit) }.orEmpty()
    // stepOf knows no step once the night is over, so the checkpoint has to tell it.
    night.attempt.retry()
    return short to "lost in ${stepOf(night.attempt.world).id} after $seconds s | $words$stood$befores\n    ${retries(night.attempt.world)}"
}

/** How he stood when he was hit, and the cover beside him. */
private fun stood(world: World, fell: LossCause.SoldierFell): String {
    val near = world.cover.map { it to it.shape.metresFrom(fell.at) }.sortedBy { it.second }.take(2)
    return "He was ${world.soldier.guard} ${world.soldier.stance} at ${fell.at}, shot from ${fell.hit?.origin}, " +
        "beside " + near.joinToString { (piece, metres) -> "${piece.kind} ${"%.1f".format(metres)} m" }
}

private fun alternatives(night: Night, seed: Long, options: Options, hit: FatalHit): String {
    val end = night.attempt.world.tick
    val again = FirstNight.attempt(seed, options)
    val seconds = listOf(5, 3)
    val worlds = seconds.map { before -> play(again, night.inputs.drop(again.world.tick.toInt()).iterator(), end - before * TICKS_PER_SECOND).attempt.world.copy() }
    val same = play(FirstNight.resume(worlds.last().copy(), Sitting(), SaveSlot.PRACTICE), night.inputs.drop(worlds.last().tick.toInt()).iterator()).attempt.world
    check(same.tick == end && same.status == Status.LOST) { "The copy of seed $seed did not end like the night itself" }
    val blast = night.attempt.world.loss?.primary.let { it is LossCause.SoldierFell && it.reason == Reason.BLAST }
    return seconds.zip(worlds).joinToString("") { (before, world) ->
        "\n    $before s before, health ${world.soldier.hp.toInt()}: " + Act.entries.joinToString { "$it ${lives(world, end, it, hit.origin, blast)}" }
    }
}
