package app.sherdil.firstnight

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.World

/** One sitting with a mission: the world he plays, and the place a loss sends him back to. */
class Attempt(mission: Mission, rules: Rules, seed: Long, options: Options = Options()) {
    private val rules = rules.withMission()
    var world = mission.start(seed, options)
        private set

    /** Counts the retries. A retry turns the tick back, so an event is known by run, tick and place in the tick. */
    var run = 0
        private set

    /** Kept outside the world, so a copy of the world never carries another world. */
    private var checkpoint = world.copy()

    fun step(input: Input) {
        val before = Night.of(world).step
        rules.step(world, input)
        // On the hardest level the only checkpoint is the start.
        if (world.options.difficulty != Difficulty.SHERDIL && Night.of(world).step !== before) checkpoint = world.copy()
    }

    fun view() = world.nightView()

    /** After a loss he plays the last step again. A second press does nothing. */
    fun retry() {
        if (world.status != Status.LOST) return
        world = checkpoint.copy()
        run++
    }
}
