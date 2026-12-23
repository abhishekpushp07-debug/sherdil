package app.sherdil.save

import app.sherdil.rules.Input
import app.sherdil.rules.World
import app.sherdil.rules.moment
import app.sherdil.rules.resumeAt

/**
 * Makes a restored world forget the fingers that were on the screen when it was saved. The host calls it before the
 * player goes on, see the README of native/checkpoint-adapter. A replay does not, because its input continues where it stopped.
 */
fun World.forgetFingers() {
    controls = Input()
    // The same object, as after any finished tick, so the world can be saved again at once.
    resumeAt(moment.copy(lastControls = controls))
    soldier.fullPushTick = null
    soldier.sprintArmed = false
}

/** Controls, and the play session whose fingers gave them. */
data class SessionInput(val session: Long, val input: Input) {
    /** Input from an older session counts as no input. */
    fun during(session: Long): Input = if (session == this.session) input else Input()
}
