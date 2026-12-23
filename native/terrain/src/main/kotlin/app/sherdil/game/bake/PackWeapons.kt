package app.sherdil.game.bake

import app.sherdil.actors.rig.tools.SOLDIER
import app.sherdil.rules.Weapon
import java.io.File

/** The caller supplies the patrol asset directory. A blade has no firing mode. */
internal fun packWeapons(folder: File) {
    folder.mkdirs()
    for (weapon in Weapon.entries) {
        if (weapon.firstMode == null) continue
        folder.resolve(weapon.id + ".bin").writeBytes(packPatrol(emptyList(), weapon))
    }
}

/** Separate uniforms and firearms for changing equipment without reloading the body. */
fun main(args: Array<String>) = bakePatrolAssets(File(args.single()))

internal fun bakePatrolAssets(folder: File) {
    packWeapons(folder)
    folder.resolve("soldier.bin").writeBytes(packPatrol(SOLDIER, Weapon.INSAS, includeWeapon = false, webbing = patrolWebbing()))
    folder.resolve("sentry.bin").writeBytes(packPatrol(SOLDIER, Weapon.AK, includeWeapon = false, carrier = sentryCarrier()))
    packFieldKit(folder)
}

internal fun packFieldKit(folder: File) {
    for (level in 1..3) {
        val part = packPatrol(listOf(fieldPack(level)), Weapon.INSAS, includeWeapon = false, kit = true)
        folder.resolve("ruck$level.bin").writeBytes(part)
    }
}
