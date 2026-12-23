package app.sherdil.firstnight.loss

import app.sherdil.rules.Event
import app.sherdil.rules.Status
import app.sherdil.rules.World

/** What the host's mixer can do. */
interface Mixer {
    /** Plays or queues the sounds of one tick. */
    fun play(events: List<Event>)

    /** Drops every round that is queued and has not sounded yet. */
    fun dropQueued()

    /** Lets everything that still sounds from the field die away. */
    fun fadeField()

    /** The short cue of a lost run. It does not belong to the field, so it does not fade. */
    fun playLoss()
}

/**
 * Hands each finished tick to the mixer, and settles the field once when the run is lost. The host calls it from the
 * clock's callback. The last tick may come again, and then it stays quiet, or its shots would sound a second time.
 */
class BattleSound(private val mixer: Mixer) {
    /** The world that was lost. A retry plays in a new one. */
    private var settled: World? = null

    fun after(world: World) {
        if (world === settled) return
        mixer.play(world.events)
        if (world.status != Status.LOST) return
        settled = world
        mixer.dropQueued()
        mixer.fadeField()
        mixer.playLoss()
    }
}
