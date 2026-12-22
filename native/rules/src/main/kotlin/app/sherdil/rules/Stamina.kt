package app.sherdil.rules

import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** Points of weight a man carries with no pack. */
const val BARE_CAPACITY = 75.0
const val CLIMB_COST = 6.0
val EXHAUSTED_TICKS = ceil(1.5 * TICKS_PER_SECOND).toInt()

/** A gun of this weight or more counts as heavy wherever it hangs. */
private const val HEAVY_GUN = 34.0
private const val HEAVY_LOAD = 0.8
private const val HEAVY_COST = 1.25

/** Carried weight as a share of what he can carry. */
val Soldier.load get() = ammo.weight / BARE_CAPACITY

val Soldier.heavyGun get() = Slot.entries.any { (this[it]?.weapon?.weight ?: 0.0) >= HEAVY_GUN }

private val Soldier.effort get() = (if (load > HEAVY_LOAD) HEAVY_COST else 1.0) * (if (heavyGun) HEAVY_COST else 1.0)

private fun spend(world: World, cost: Double) {
    val soldier = world.soldier
    if (soldier.stamina <= 0.0) return
    soldier.stamina = max(0.0, soldier.stamina - cost * soldier.effort)
    if (soldier.stamina > 0.0) return
    soldier.lockTicks = EXHAUSTED_TICKS
    world.events += Event.Tired
}

val Soldier.canRoll get() = lockTicks <= 0 && stamina >= Player.ROLL_COST * effort

/** Pays for one roll, or refuses and takes nothing. */
fun payForRoll(world: World): Boolean {
    if (!world.soldier.canRoll) return false
    spend(world, Player.ROLL_COST)
    return true
}

internal fun spendStamina(world: World) {
    val soldier = world.soldier
    // Count down first, so running out on this tick starts the whole wait.
    if (soldier.lockTicks > 0) soldier.lockTicks--
    when {
        soldier.action is Action.Climb -> spend(world, CLIMB_COST * DT)
        soldier.action is Action.Roll -> {}
        soldier.gait == Gait.SPRINT -> spend(world, Player.SPRINT_COST * DT)
        else -> soldier.stamina = min(Player.STAMINA, soldier.stamina + Player.REFILL * DT)
    }
}
