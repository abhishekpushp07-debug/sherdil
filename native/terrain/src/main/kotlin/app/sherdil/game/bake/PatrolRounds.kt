package app.sherdil.game.bake

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.colour
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.rules.Weapon

/** Only the loose item visible in a palm or tray. No invisible stacks of reserve rounds. */
internal fun patrolRounds(weapon: Weapon): List<Item> = buildList {
    if (weapon != Weapon.SHOTGUN && weapon != Weapon.SNIPER && weapon != Weapon.LMG) return@buildList
    val port = SOCKETS.getValue(weapon).feed!!
    val brass = 0xD4A255
    val copper = 0xC57945
    fun ring(ahead: Double, d: Double) = Ring(ahead, .0, d, d)
    fun casing(at: Vec3, tint: Int, vararg rings: Ring) {
        add(shell(tint, *rings, cut = .414).mesh.at(Frame(at)))
    }
    when (weapon) {
        Weapon.SHOTGUN -> {
            casing(port, brass, ring(-.035,.021), ring(-.032,.021), ring(-.032,.019), ring(-.021,.019))
            casing(port, 0xAC3927, ring(-.021,.019), ring(.033,.019), ring(.035,.017))
        }
        Weapon.SNIPER -> {
            casing(port, brass, ring(-.045,.014), ring(.012,.014), ring(.019,.009), ring(.027,.009))
            casing(port, copper, ring(.027,.008), ring(.035,.007), ring(.045,.001))
        }
        Weapon.LMG -> {
            // Feed strip over the tray, then the hanging links down the left side.
            val link = colour(0x32383C)
            fun strip(x: Double, y: Double, w: Double, h: Double) {
                add(block(Vec3.ZERO, Vec3(w,h,.019), link, Surface.METAL)
                    .at(Frame(port + Vec3(x,y,.001))))
            }
            strip(-.026,.0,.094,.011)
            strip(-.070,-.061,.011,.133)
            val cartridge = shell(brass, ring(-.028,.013), ring(.028,.010), cut = .414).mesh
            for (i in 0..3) add(cartridge.at(Frame(port + Vec3(.011 - .021*i,.0,.0))))
            for (i in 0..5) add(cartridge.at(Frame(port + Vec3(-.070,-.011 - .022*i,.0))))
        }
        else -> error("Unexpected loose round for $weapon")
    }
}
