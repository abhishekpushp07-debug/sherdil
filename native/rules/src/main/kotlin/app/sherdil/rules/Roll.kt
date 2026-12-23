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
    if (!soldier.canRoll) {
        world.events += Event.Tired
        return false
    }
    if (action !is Action.Swap && !freeHands(world)) return false
    payForRoll(world)
    val stood = soldier.shelter?.before ?: soldier.change?.to ?: soldier.stance
    soldier.shelter?.let { leaveCover(world, it) }
    soldier.action = Action.Roll(heading, ROLL_TICKS, then = if (stood == Stance.CROUCH) Stance.CROUCH else Stance.STAND)
    breakLocks(world)
    return true
}

private fun breakLocks(world: World) {
    if (world.foes.none { it.aiming }) return
    for (foe in world.foes) foe.aiming = false
    world.events += Event.LockBroken
}

/** One press gives one roll, along the stick or the way he faces. Until it ends he stays low. */
internal fun rollWhenAsked(world: World) {
    val soldier = world.soldier
    val controls = world.controls
    if (controls.roll && !world.lastControls.roll) {
        val stick = Vec2(controls.mx, controls.my)
        startRoll(world, if (stick.length < Stick.WALK) soldier.heading else headingOf(stick))
    }
    if (soldier.action !is Action.Roll) return
    soldier.change = null
    soldier.stance = Stance.CROUCH
}

/** The stick does not move him while he rolls, but it still says where he wants to go when the roll ends. */
internal fun walk(world: World) {
    val controls = world.controls
    if (world.soldier.action is Action.Roll) world.controls = controls.copy(mx = 0.0, my = 0.0)
    moveSoldier(world)
    world.controls = controls
}

internal fun moveRoll(world: World) {
    val soldier = world.soldier
    val roll = soldier.action as? Action.Roll ?: return
    val end = slide(world, soldier.pos, forward(roll.heading) * (Player.ROLL_METRES / ROLL_TICKS)).end
    soldier.velocity = (end - soldier.pos) * TICKS_PER_SECOND.toDouble()
    soldier.pos = end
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
