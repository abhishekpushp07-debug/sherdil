package app.sherdil.actors.hold

import app.sherdil.rules.Action
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.Soldier
import app.sherdil.rules.reloadStage
import app.sherdil.rules.reloadTicks

/** Where the hands are in the live reload: its stage, and how much of that stage is behind them, from 0 to 1. */
data class Loading(val stage: ReloadStage, val share: Double)

/**
 * Null means that no reload is under way. The rounds arrive on the tick after the last share.
 * All ticks count completed ticks, and the first is the one that carries the request.
 */
fun loading(soldier: Soldier): Loading? {
    val reload = soldier.action as? Action.Reload ?: return null
    val total = reloadTicks(soldier.gun?.weapon ?: return null)
    val done = total - reload.ticksLeft
    // The rules own the edges of a stage, so ask them instead of repeating the numbers.
    val from = (0..done).first { reloadStage(total, total - it) == reload.stage }
    val to = (done..total).first { it == total || reloadStage(total, total - it) != reload.stage }
    return Loading(reload.stage, (done - from).toDouble() / (to - from))
}
