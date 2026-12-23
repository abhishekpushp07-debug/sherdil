package app.sherdil.save

import app.sherdil.rules.Status
import app.sherdil.rules.World

/**
 * Plays until something has happened. Fails when that takes more ticks than this, and also when the game is over. Then the tick
 * stands still, and a test that only watched the tick would wait for ever.
 */
inline fun World.waitFor(what: String, within: Int, happened: () -> Boolean, play: () -> Unit) {
    var ticks = 0
    while (!happened()) {
        if (status != Status.PLAYING || ticks++ == within) throw AssertionError("$what did not come. The game stands at tick $tick, $status")
        play()
    }
}
