package app.sherdil.actors.hold

import app.sherdil.rules.Action
import app.sherdil.rules.Soldier
import app.sherdil.rules.ready

/** What the arms and the chest are mainly doing. Exactly one holds after every tick. */
enum class UpperPose {
    IDLE,
    SETTLING,

    /** The gun is steady on a target. It stays up between shots and while he waits for a better chance. */
    SHOOTING,
    LOADING,
    SWAPPING,
    ROLLING,
    CLIMBING,
    HURT,
    DOWN,
}

/** How long a wound rules the upper body, in ticks. */
const val HURT_TICKS = 9

/**
 * The first line that applies wins. A round that left during this tick is always seen leaving the gun, even when
 * the same tick starts a swap. A wound takes the hands from a reload, but not from a steady gun, because the rules
 * go on aiming and firing it. There the wound may only shake the chest.
 */
fun upperPose(soldier: Soldier, sinceShot: Long? = null, sinceHurt: Long? = null): UpperPose {
    val action = soldier.action
    return when {
        soldier.hp <= 0.0 -> UpperPose.DOWN
        sinceShot == 0L -> UpperPose.SHOOTING
        action is Action.Roll -> UpperPose.ROLLING
        action is Action.Climb -> UpperPose.CLIMBING
        action == null && soldier.ready -> UpperPose.SHOOTING
        sinceHurt != null && sinceHurt < HURT_TICKS -> UpperPose.HURT
        action is Action.Reload -> UpperPose.LOADING
        action is Action.Swap -> UpperPose.SWAPPING
        soldier.aim.settledOn != null -> UpperPose.SETTLING
        else -> UpperPose.IDLE
    }
}
