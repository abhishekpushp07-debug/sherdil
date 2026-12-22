package app.sherdil.rules

/** What only the rules may set while a run is played. A saved game must be able to read it and put it back. */
data class Moment(val tick: Long, val random: Int, val lastControls: Input)

val World.moment get() = Moment(tick, rng.state, lastControls)

/** For a world that was just built from a saved game. */
fun World.resumeAt(moment: Moment) {
    tick = moment.tick
    rng = Rng(moment.random.toLong())
    lastControls = moment.lastControls
}
