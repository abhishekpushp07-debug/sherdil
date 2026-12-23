package app.sherdil.game.night

import app.sherdil.rules.DT
import app.sherdil.rules.World
import kotlin.math.ceil

/** Display the firing rule's remaining ticks. No frame clock or parallel countdown. */
internal class SettleArc {
    var progress = 0f
        private set
    var held = false
        private set

    fun read(world: World, autoFire: Boolean) {
        progress = 0f
        held = false
        val man = world.soldier
        val gun = man.gun ?: return
        val aim = man.aim
        val target = aim.target ?: return
        held = !autoFire || world.controls.holdFire || man.holding != null
        if (held || aim.settle <= 0 || aim.settledOn != target || aim.settledGun != gun.serial) return
        val ticks = ceil(gun.weapon.settle / DT).toInt()
        if (ticks > 0) progress = 1f - aim.settle.toFloat() / ticks
    }
}
