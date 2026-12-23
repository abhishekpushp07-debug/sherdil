package app.sherdil.firstnight.loss

import app.sherdil.rules.Event
import app.sherdil.rules.Status
import app.sherdil.rules.World

/** The host connects its mixer here. The calls come in the order they are to be carried out. */
interface Mixer {
    /** Starts every sound of this tick that is due now, before it returns, and queues the later rounds of a burst. */
    fun play(events: List<Event>)

    /** Drops the rounds that are due later. A sound that has started plays on, so the fatal shot is always heard. */
    fun dropQueued()

    /** Lets everything that still sounds from the field die away. */
    fun fadeField()

    /** The short cue of a lost run. It does not belong to the field, so it does not fade. */
    fun playLoss()
}

/**
 * Hands each finished tick to the mixer, and settles the field once when the run is lost. After a win it dies away by
 * itself. The host calls it from the clock's callback. The last tick may come again, and then it stays quiet, or its
 * shots would sound a second time.
 */
class BattleSound(private val mixer: Mixer) {
    /** The world that was won or lost. A retry plays in a new one. */
    private var settled: World? = null

    fun after(world: World) {
        if (world === settled) return
        mixer.play(world.events)
        if (world.status == Status.PLAYING) return
        settled = world
        if (world.status != Status.LOST) return
        mixer.dropQueued()
        mixer.fadeField()
        mixer.playLoss()
    }
}
