package app.sherdil.firstnight

/** What the screen tells him: his task, and during the defence at most one line below it for a spot that is still open. */
fun NightView.lines(): List<Word> {
    val open = step is Step.Defend && SpotState.EMPTY in spots
    val more = when {
        !open -> null
        devices == 0 -> Word.NO_DEVICE
        secondsLeft == 0 -> Word.CLOCK_WAITS
        else -> Word.OPEN_SPOT
    }
    return listOfNotNull(step?.word, more)
}

/** Every spot with its state, so that a frame can mark each empty one. */
fun Night.marks(): List<Pair<Spot, SpotState>> = plant.spots zip spots
