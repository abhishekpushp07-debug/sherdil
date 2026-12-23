package app.sherdil.firstnight

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.save.forgetFingers

/** One sitting with a mission: the world he plays, and the place a loss sends him back to. */
class Attempt(
    private val mission: Mission, private val given: Rules, world: World, val sitting: Sitting,
    private val hut: String = Word.HUT.hinglish, val slot: SaveSlot,
) {
    /** The night from its beginning. The other way goes on with a world and a sitting that came from a save, which does not know its slot. */
    constructor(
        mission: Mission, rules: Rules, seed: Long, options: Options = Options(), hut: String = Word.HUT.hinglish, slot: SaveSlot = SaveSlot.CAMPAIGN,
    ) : this(mission, rules, mission.start(seed, options), Sitting(), hut, slot)

    private val rules = given.withNight(hut)
    var world = world
        private set

    /** Counts the retries. A retry turns the tick back, so an event is known by run, tick and place in the tick. */
    val run get() = sitting.retries

    /** Kept outside the world, so a copy of the world never carries another world. After a save was opened it is that save. */
    private var checkpoint = world.copy()

    /** The next tick is the first one of this world, after a start, an opened save or a retry. */
    private var goesOn = true

    /** Nothing happens after the end, until a retry. */
    fun step(input: Input) {
        if (world.status != Status.PLAYING) return
        // A finger that was down before must begin its hold again. Until this tick the world is exactly the checkpoint, for the save.
        if (goesOn) world.forgetFingers()
        goesOn = false
        val before = Night.of(world).step
        rules.step(world, input)
        sitting.count(world)
        // On the hardest level the only checkpoint is the start.
        if (world.options.difficulty != Difficulty.SHERDIL && Night.of(world).step !== before) checkpoint = world.copy()
    }

    fun view() = world.nightView()

    /** What the night came to, won or lost. Null while he plays. */
    fun result() = if (world.status == Status.PLAYING) null else sitting.result(world)

    /** What izzatAfter needs once he has won. A lost night and practice change nothing, so there it is empty. */
    val deeds get() = if (world.status == Status.WON && slot != SaveSlot.PRACTICE) sitting.deeds.toList() else emptyList()

    /** After a loss he plays the last step again. A second press does nothing. Until the next tick the world is exactly the checkpoint. */
    fun retry() {
        if (world.status != Status.LOST) return
        // The host has shown what happened before the checkpoint already.
        world = checkpoint.copy().also { it.events.clear() }
        sitting.retries++
        goesOn = true
    }

    /** The night from its beginning: same mission, rules, seed, options and slot. */
    fun startOver() = Attempt(mission, given, world.seed, world.options, hut, slot)
}
