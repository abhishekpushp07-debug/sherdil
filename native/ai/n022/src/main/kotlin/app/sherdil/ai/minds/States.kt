package app.sherdil.ai.minds

import app.sherdil.rules.Digest
import app.sherdil.rules.Vec2

/** What a foe believes, and so what he is busy with. Every place comes from his own eyes and ears. */
sealed interface State {
    /** He knows of nothing and does his job. */
    data object Routine : State

    /** Something was not right at this spot, so he goes to look. */
    data class Suspicious(val spot: Vec2) : State

    /** Someone is here. He searches these points, weapon up. */
    data class Alert(val lastKnown: Vec2, val points: List<Vec2> = emptyList()) : State

    /** He knows exactly whom he fights. */
    data class Combat(val lastKnown: Vec2) : State

    /** The other man slipped out of sight during the fight. */
    data class Lost(val lastKnown: Vec2) : State
}

internal fun State.digest(into: Digest) = with(into) {
    when (val state = this@digest) {
        State.Routine -> add(0)
        is State.Suspicious -> {
            add(1)
            add(state.spot)
        }
        is State.Alert -> {
            add(2)
            add(state.lastKnown)
            addAll(state.points) { add(it) }
        }
        is State.Combat -> {
            add(3)
            add(state.lastKnown)
        }
        is State.Lost -> {
            add(4)
            add(state.lastKnown)
        }
    }
}
