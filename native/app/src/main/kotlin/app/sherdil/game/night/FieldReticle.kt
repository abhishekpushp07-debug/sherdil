package app.sherdil.game.night

import app.sherdil.rules.Foe
import app.sherdil.rules.World
import app.sherdil.rules.canSee
import app.sherdil.rules.hitChance
import app.sherdil.rules.hostile

internal enum class FieldReticle(val radius: Float) {
    BLOCKED(44f), LOW(44f), FAIR(34f), GOOD(26f), HIGH(18f)
}

internal fun reticleFor(chance: Double) = when {
    chance <= 0.0 -> FieldReticle.BLOCKED
    chance < .25 -> FieldReticle.LOW
    chance < .5 -> FieldReticle.FAIR
    chance < .75 -> FieldReticle.GOOD
    else -> FieldReticle.HIGH
}

internal fun World.reticleFor(foe: Foe): FieldReticle? {
    if (soldier.aim.target != foe.id || !foe.hostile || foe.id !in visible) return null
    val gun = soldier.gun ?: return null
    // The firing threshold disregards peeking. The bullet's actual chance includes it.
    val chance = hitChance(this, soldier, foe, gun.weapon, gun.bloom, range = gun.range)
    // An obstruction may have appeared since the last tick. A visible shield still gets a slash.
    if (chance <= 0.0 && !canSee(this, soldier, foe)) return null
    return reticleFor(chance)
}
