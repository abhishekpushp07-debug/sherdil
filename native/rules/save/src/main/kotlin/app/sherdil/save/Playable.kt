package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.Calibre
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Gun
import app.sherdil.rules.ItemKind
import app.sherdil.rules.Remedy
import app.sherdil.rules.Routine
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stack
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.fitsIn
import app.sherdil.rules.isSolid
import app.sherdil.rules.itemRow
import app.sherdil.rules.length

/** Nothing a man does with his hands or his body takes a minute. */
private val WITHIN_A_MINUTE = 0..60 * TICKS_PER_SECOND

/** Longer than any step he takes, in metres. */
private const val LONGEST_STRIDE = 10.0

/** Higher than any roof in any map, in metres. */
private const val HIGHEST_FLOOR = 1_000.0

// Of health or stamina, and of rounds in one gun. Far above every table. A rule may change after a save, so what was right then must not be refused now.
private const val MOST_POINTS = 10_000.0
private const val MOST_ROUNDS = 1_000

/**
 * Throws the first reason why this world cannot be played on.
 * Saving and opening share it, so a save that was made can always be opened, and it can always be finished.
 */
internal fun World.requirePlayable() {
    require(status == Status.PLAYING) { "The run is over" }
    require(options.difficulty != Difficulty.SHERDIL) { "Sherdil has no checkpoints" }
    require(soldier.hp > 0.0 && death == null) { "The soldier is dead" }
    problem()?.let { throw IllegalArgumentException(it) }
    require(tick > 0) { "No tick is complete" }
    requireIds()
    val healthiest = maxOf(soldier.hp, foes.maxOfOrNull { it.hp } ?: 0.0, cover.maxOfOrNull { it.hp } ?: 0.0)
    require(healthiest <= MOST_POINTS) { "Somebody has a health of $healthiest" }
    require(((foes + soldier).map { it.raised } + items.map { it.raised }).max() <= HIGHEST_FLOOR) { "Something is higher than any floor" }
    soldier.requirePlayable(tick)
    require(soldier.way.let { it == null || it.from in size && it.to in size }) { "He climbs outside the map" }
    for (gun in guns) gun.requirePlayable(tick)
    for (foe in foes) {
        require(foe.velocity.isFinite()) { "Foe ${foe.id} has an impossible speed" }
        val routine = foe.routine
        require(routine !is Routine.Patrol || routine.points.all { it in size }) { "Foe ${foe.id} patrols outside the map" }
    }
    for (piece in cover) {
        require(piece.shape.isSolid() && piece.shape.fitsIn(size)) { "Cover ${piece.id} does not fit the map" }
    }
}

private val Soldier.way get() = (action as? Action.Climb)?.way

/** Null when the game no longer has the thing he heals with. */
internal val Action.Heal.remedy get() = Remedy.entries.find { it.id == itemId }

/** Every gun, on him and on the ground. */
internal val World.guns get() = Slot.entries.mapNotNull { soldier[it] } + items.mapNotNull { it.gun }

/** An id that is given out twice would turn one thing into another. */
private fun World.requireIds() {
    val aim = soldier.aim
    val reload = soldier.action as? Action.Reload
    val used = foes.map { it.id } + civilians.map { it.id } + items.map { it.id } + cover.map { it.id } + guns.map { it.serial } + soldier.id + visible +
        listOfNotNull(aim.target, aim.settledOn, aim.settledGun, aim.tapped, aim.watched, soldier.shelter?.cover, soldier.shelter?.mark, reload?.gun, soldier.way?.piece)
    require(used.max() < nextId) { "The next id is $nextId, but ${used.max()} is still in use" }
}

private fun Soldier.requirePlayable(now: Long) {
    require(velocity.isFinite()) { "The soldier has an impossible speed" }
    require(lowestHp in 0.0..MOST_POINTS) { "His lowest health was $lowestHp" }
    require(aim.seenAt.let { it == null || it.isFinite() }) { "The foe he faces was seen nowhere" }
    require(stamina in 0.0..MOST_POINTS) { "His stamina is $stamina" }
    require(stride in 0.0..LONGEST_STRIDE) { "His stride is $stride" }
    require(fullPushTick.let { it == null || it in 0..now }) { "The last full push was at $fullPushTick" }
    for (calibre in Calibre.entries) require(ammo[calibre] in 0..calibre.carry) { "He carries ${ammo[calibre]} rounds of $calibre" }
    for (slot in Slot.entries) this[slot]?.let { require(slot.fits(it.weapon)) { "A ${it.weapon.id} does not fit $slot" } }
    for (stack in bag) {
        require(fitsInBag(stack)) { "A bag cannot hold ${stack.itemId}" }
        require(stack.count in 1..itemRow(stack.itemId)!!.stack) { "The bag holds ${stack.count} of ${stack.itemId}" }
    }
    shelter?.let {
        require(it.heading.isFinite() && it.side in -1..1 && it.lean.length <= LONGEST_STRIDE) { "He cannot use cover like this: $it" }
        requireTicks(it.ticks)
    }
    val action = action
    require(action !is Action.Roll || action.heading.isFinite()) { "The roll has no heading" }
    // The rules divide what is left by the ticks that are left.
    require(action !is Action.Heal || action.limit in 0.0..MOST_POINTS && action.left in 0.0..MOST_POINTS && action.ticksLeft in 1..(action.remedy?.ticks ?: 0)) {
        "He cannot heal like this: $action"
    }
    for (ticks in listOfNotNull(lockTicks, change?.ticksLeft, action?.ticksLeft, aim.settle, aim.tappedHiddenTicks, aim.coveredTicks)) requireTicks(ticks)
}

/** Guns and rounds have their own places. */
internal fun fitsInBag(stack: Stack): Boolean = itemRow(stack.itemId).let { it != null && it.kind != ItemKind.WEAPON && it.calibre == null }

private fun Gun.requirePlayable(now: Long) {
    require(rounds in 0..MOST_ROUNDS) { "A ${weapon.id} holds $rounds rounds" }
    require(mode in weapon.modes) { "A ${weapon.id} has no mode $mode" }
    require(bloom in 0.0..1.0) { "The bloom is $bloom" }
    require(cooldown in 0.0..60.0) { "The cooldown is $cooldown" }
    require(burstShots in 0..MOST_ROUNDS) { "The burst is at $burstShots" }
    // This one has no end, because near misses can shake his aim for as long as the fight lasts.
    require(bloomIdleTicks in 0..now) { "$bloomIdleTicks ticks since the last shot is not a possible time" }
}

private fun requireTicks(ticks: Int) = require(ticks in WITHIN_A_MINUTE) { "$ticks ticks is not a possible time" }

private fun Vec2.isFinite() = x.isFinite() && y.isFinite()
