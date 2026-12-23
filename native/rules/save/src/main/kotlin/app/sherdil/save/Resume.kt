package app.sherdil.save

import app.sherdil.rules.Input
import app.sherdil.rules.World
import app.sherdil.rules.moment
import app.sherdil.rules.resumeAt

/**
 * Makes a restored world forget the fingers that were on the screen when it was saved. Only the cover button stays down, so a
 * man who hid does not step out before the player is ready. The host calls it before the
 * player goes on, see the README of native/checkpoint-adapter. A replay does not, because its input continues where it stopped.
 */
fun World.forgetFingers() {
    controls = Input(aad = lastControls.aad)
    // The same object, as after any finished tick, so the world can be saved again at once.
    resumeAt(moment.copy(lastControls = controls))
    soldier.fullPushTick = null
    soldier.sprintArmed = false
}

/** Controls, and the play session whose fingers gave them. The host makes one only when a finger touches or leaves the screen. */
data class SessionInput(val session: Long, val input: Input)

/**
 * The controls for the next tick, from the latest touch. That is null when no finger has touched the screen since the game
 * started. Until this session has a touch of its own, a man who hid when the world was saved stays hidden, and nothing else happens.
 */
fun World.inputFrom(latest: SessionInput?, session: Long): Input = if (latest?.session == session) latest.input else Input(aad = lastControls.aad)
