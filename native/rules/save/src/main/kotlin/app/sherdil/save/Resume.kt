package app.sherdil.save

import app.sherdil.rules.Input
import app.sherdil.rules.World

/** Makes a restored world forget the fingers that were on the screen when it was saved. */
fun World.forgetFingers(): Unit = TODO("N034.20")

/** Controls, and the play session whose fingers gave them. */
data class SessionInput(val session: Long, val input: Input) {
    /** Input from an older session counts as no input. */
    fun during(session: Long): Input = TODO("N034.20")
}
