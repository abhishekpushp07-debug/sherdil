package app.sherdil.firstnight

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.World

/** One sitting with a mission: the world he plays, and the place a loss sends him back to. */
class Attempt(
    private val mission: Mission, private val given: Rules, private val seed: Long, private val options: Options = Options(),
    private val hut: String = Word.HUT.hinglish, val slot: SaveSlot = SaveSlot.CAMPAIGN,
) {
    private val rules = given.withNight(hut)
    var world = mission.start(seed, options)
        private set

    /** Counts the retries. A retry turns the tick back, so an event is known by run, tick and place in the tick. */
    var run = 0
        private set

    /** Kept outside the world, so a copy of the world never carries another world. */
    private var checkpoint = world.copy()
    private val tally = Tally()

    /** Nothing happens after the end, until a retry. */
    fun step(input: Input) {
        if (world.status != Status.PLAYING) return
        val before = Night.of(world).step
        rules.step(world, input)
        tally.count(world)
        // On the hardest level the only checkpoint is the start.
        if (world.options.difficulty != Difficulty.SHERDIL && Night.of(world).step !== before) checkpoint = world.copy()
    }

    fun view() = world.nightView()

    /** What the night came to, won or lost. Null while he plays. */
    fun result() = if (world.status == Status.PLAYING) null else tally.result(world, retries = run)

    /** What izzatAfter needs once he has won. A lost night and practice change nothing, so there it is empty. */
    val deeds get() = if (world.status == Status.WON && slot != SaveSlot.PRACTICE) tally.deeds.toList() else emptyList()

    /** After a loss he plays the last step again. A second press does nothing. */
    fun retry() {
        if (world.status != Status.LOST) return
        // The host has shown what happened before the checkpoint already.
        world = checkpoint.copy().also { it.events.clear() }
        run++
    }

    /** The night from its beginning: same mission, rules, seed, options and slot. */
    fun startOver() = Attempt(mission, given, seed, options, hut, slot)
}
