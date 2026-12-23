package app.sherdil.rules

import kotlin.math.ceil

val ROLL_TICKS = ceil(Player.ROLL_SECONDS * TICKS_PER_SECOND).toInt()

/** After a roll he can neither fire nor roll again for this long. */
val RECOVER_TICKS = ceil(0.3 * TICKS_PER_SECOND).toInt()

/**
 * Starts a roll that way, or refuses, spends nothing and answers false. It drops a swap or a reload, but not a belt past its middle.
 * Call it between ticks or before he moves. From then until the end of the tick it costs him one of his steps.
 */
fun startRoll(world: World, heading: Double): Boolean {
    val soldier = world.soldier
    val action = soldier.action
    if (!heading.isFinite() || soldier.hp <= 0.0 || action is Action.Roll || action is Action.Recover || action is Action.Climb) return false
    if (world.onStair(soldier.pos, soldier.raised)) return false
    if (!soldier.canRoll) {
        world.events += Event.Tired
        return false
    }
    if (action !is Action.Swap && !freeHands(world)) return false
    payForRoll(world)
    val then = soldier.stanceAfter
    soldier.shelter?.let { leaveCover(world, it) }
    soldier.action = Action.Roll(heading, ROLL_TICKS, then)
    breakLocks(world)
    return true
}

/** How he gets up after a roll or a climb: crouched if he had chosen that, and standing otherwise. */
internal val Soldier.stanceAfter: Stance get() {
    val stood = shelter?.before ?: change?.to ?: stance
    return if (stood == Stance.CROUCH) Stance.CROUCH else Stance.STAND
}

/** A roll or a climb carries him, so neither the stick nor cover moves him. */
internal val Soldier.carried get() = action is Action.Roll || action is Action.Climb

/** The way he pushes the stick, or null when it rests. */
internal val World.stickHeading: Double? get() {
    val stick = Vec2(controls.mx, controls.my)
    return if (stick.length < Stick.WALK) null else headingOf(stick)
}

private fun breakLocks(world: World) {
    if (world.foes.none { it.hostile && it.aiming }) return
    for (foe in world.foes) foe.aiming = false
    world.events += Event.LockBroken
}

/** One press gives one roll, along the stick or the way he faces. */
internal fun rollWhenAsked(world: World) {
    if (world.controls.roll && !world.lastControls.roll) startRoll(world, world.stickHeading ?: world.soldier.heading)
}

/** He cannot stand up or lie down before a roll or a climb is over. */
internal fun stayLow(world: World) {
    val soldier = world.soldier
    if (!soldier.carried) return
    soldier.change = null
    soldier.stance = Stance.CROUCH
}

/** The stick does not move him while he rolls or climbs, but it still says where he wants to go when that ends. */
internal fun walk(world: World) {
    val controls = world.controls
    if (world.soldier.carried) world.controls = controls.copy(mx = 0.0, my = 0.0)
    moveSoldier(world)
    world.controls = controls
}

internal fun moveRoll(world: World) {
    val soldier = world.soldier
    // While he gets up his feet move him, but something can still come down on him.
    if (soldier.action is Action.Recover) comeClear(world)
    val roll = soldier.action as? Action.Roll ?: return
    val moved = slide(world, soldier.pos, forward(roll.heading) * (Player.ROLL_METRES / ROLL_TICKS), soldier.raised, stairs = false)
    soldier.velocity = (moved.end - soldier.pos) * TICKS_PER_SECOND.toDouble()
    soldier.pos = moved.end
    soldier.raised = moved.raised
    comeClear(world)
    soldier.heading = roll.heading
}

/** Counts at the end of the tick, so each tick of the roll and of the rest after it counts in full. */
internal fun advanceRoll(world: World) {
    val soldier = world.soldier
    val action = soldier.action
    if (action is Action.Recover) soldier.action = if (action.ticksLeft > 1) Action.Recover(action.ticksLeft - 1) else null
    if (action !is Action.Roll) return
    if (action.ticksLeft > 1) soldier.action = action.copy(ticksLeft = action.ticksLeft - 1)
    else {
        soldier.action = Action.Recover(RECOVER_TICKS)
        if (action.then != soldier.stance) soldier.change = StanceChange(action.then, CROUCH_TICKS)
        duckAfterRoll(world)
    }
}
