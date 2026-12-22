package app.sherdil.rules

import kotlin.math.ceil

val ROLL_TICKS = ceil(Player.ROLL_SECONDS * TICKS_PER_SECOND).toInt()

/** Starts a roll that way, or refuses and answers false. */
fun startRoll(world: World, heading: Double): Boolean {
    val soldier = world.soldier
    if (soldier.hp <= 0.0 || soldier.action is Action.Roll) return false
    soldier.shelter?.let { leaveCover(world, it) }
    soldier.action = Action.Roll(heading, ROLL_TICKS)
    return true
}

/** One press gives one roll, along the stick or the way he faces. Until it ends he stays low and the stick does nothing. */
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
    world.controls = controls.copy(mx = 0.0, my = 0.0)
}

internal fun moveRoll(world: World) {
    val soldier = world.soldier
    val roll = soldier.action as? Action.Roll ?: return
    val end = slide(world, soldier.pos, forward(roll.heading) * (Player.ROLL_METRES / ROLL_TICKS)).end
    soldier.velocity = (end - soldier.pos) * TICKS_PER_SECOND.toDouble()
    soldier.pos = end
    soldier.heading = roll.heading
}

/** Counts at the end of the tick, so all of its ticks count as rolling. Then he gets up. */
internal fun advanceRoll(world: World) {
    val soldier = world.soldier
    val roll = soldier.action as? Action.Roll ?: return
    if (roll.ticksLeft > 1) {
        soldier.action = roll.copy(ticksLeft = roll.ticksLeft - 1)
        return
    }
    soldier.action = null
    soldier.change = StanceChange(Stance.STAND, CROUCH_TICKS)
}
