package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Gun
import app.sherdil.rules.Player
import app.sherdil.rules.Routine
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.fitsIn
import app.sherdil.rules.isSolid

/** Nothing a man does with his hands or his body takes a minute. */
private val WITHIN_A_MINUTE = 0..60 * TICKS_PER_SECOND

/** Longer than any step he takes, in metres. */
private const val LONGEST_STRIDE = 10.0

/**
 * Throws the first reason why this world cannot be played on.
 * Saving and opening share it, so a save that was made can always be opened, and it can always be finished.
 */
internal fun World.requirePlayable() {
    require(status == Status.PLAYING) { "The run is over" }
    require(options.difficulty != Difficulty.SHERDIL) { "Sherdil has no checkpoints" }
    require(soldier.hp > 0.0) { "The soldier is dead" }
    problem()?.let { throw IllegalArgumentException(it) }
    require(tick >= 0) { "Tick $tick is before the start" }
    requireIds()
    soldier.requirePlayable(tick)
    for (item in items) item.gun?.requirePlayable()
    for (foe in foes) {
        require(foe.velocity.isFinite()) { "Foe ${foe.id} has an impossible speed" }
        val routine = foe.routine
        require(routine !is Routine.Patrol || routine.points.all { it in size }) { "Foe ${foe.id} patrols outside the map" }
    }
    for (piece in cover) {
        require(piece.shape.isSolid() && piece.shape.fitsIn(size)) { "Cover ${piece.id} does not fit the map" }
        require(piece.hp <= piece.kind.hp) { "Cover ${piece.id} is stronger than new" }
    }
}

/** An id that is given out twice would turn one thing into another. */
private fun World.requireIds() {
    val serials = (Slot.entries.map { soldier[it] } + items.map { it.gun }).mapNotNull { it?.serial }
    require(serials.size == serials.toSet().size) { "Two guns have the same serial" }
    val aim = soldier.aim
    val used = foes.map { it.id } + civilians.map { it.id } + items.map { it.id } + cover.map { it.id } + soldier.id + serials + visible +
        listOfNotNull(aim.target, aim.settledOn, aim.settledGun, aim.tapped)
    require(used.max() < nextId) { "The next id is $nextId, but ${used.max()} is still in use" }
}

private fun Soldier.requirePlayable(now: Long) {
    require(velocity.isFinite()) { "The soldier has an impossible speed" }
    require(stamina in 0.0..Player.STAMINA) { "His stamina is $stamina" }
    require(stride in 0.0..LONGEST_STRIDE) { "His stride is $stride" }
    require(fullPushTick.let { it == null || it in 0..now }) { "The last full push was at $fullPushTick" }
    val action = action
    require(action !is Action.Roll || action.heading.isFinite()) { "The roll has no heading" }
    for (ticks in listOfNotNull(lockTicks, change?.ticksLeft, action?.ticksLeft, aim.settle, aim.tappedHiddenTicks)) requireTicks(ticks)
    for (slot in Slot.entries) this[slot]?.requirePlayable()
}

private fun Gun.requirePlayable() {
    // One round may wait in the chamber.
    require(rounds in 0..weapon.magazine + 1) { "A ${weapon.id} holds $rounds rounds" }
    require(mode in weapon.modes) { "A ${weapon.id} has no mode $mode" }
    require(bloom in 0.0..1.0) { "The bloom is $bloom" }
    require(cooldown in 0.0..60.0) { "The cooldown is $cooldown" }
    require(burstShots in 0..weapon.burstRounds) { "The burst is at $burstShots" }
    requireTicks(bloomIdleTicks)
}

private fun requireTicks(ticks: Int) = require(ticks in WITHIN_A_MINUTE) { "$ticks ticks is not a possible time" }

private fun Vec2.isFinite() = x.isFinite() && y.isFinite()
