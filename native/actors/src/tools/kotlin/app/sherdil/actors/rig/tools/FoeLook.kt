package app.sherdil.actors.rig.tools

import app.sherdil.actors.foe.tools.fall
import app.sherdil.actors.hold.hold
import app.sherdil.actors.foe.tools.fall
import app.sherdil.actors.hold.tools.AHEAD
import app.sherdil.actors.foe.tools.fall
import app.sherdil.actors.hold.tools.heldGun
import app.sherdil.actors.foe.tools.fall
import app.sherdil.actors.hold.tools.stand
import app.sherdil.actors.rig.*
import app.sherdil.rules.FoeKind
import java.awt.image.BufferedImage

/** A foe of each kind with his gun as he aims it, seen from [away] metres. */
fun foeWithGun(kind: FoeKind, crouch: Double = 0.0, raised: Double = 1.0, away: Double = 0.0): List<Item> {
    val held = hold(kind.weapon, stand(crouch), crouch = crouch, pitch = 0.0, bearing = AHEAD, raised = raised)
    return foeItems(kind, held.pose, gun = held.gun) + heldGun(kind.weapon, held.gun, away = away)
}

private val WAIST = Vec3(0.0, 1.0, -0.05)

fun foes() = sheet("foes", 6, listOf(20.0, 110.0, 200.0).flatMap { from ->
    FoeKind.entries.map { kind -> Cell("${kind.id} %.0f°".format(from), draw(foeWithGun(kind), Camera.around(WAIST, from, 2.3), 300, 460)) }
})

fun foesClose() = sheet("foes-close", 4, FoeKind.entries.map { kind ->
    Cell(kind.id, draw(foeItems(kind, AT_EASE), Camera.around(Vec3(0.0, 1.42, 0.0), 30.0, 0.80, 3.0), 460, 460))
})

/** Head and shoulders while he aims, from ahead and from behind. */
fun foesAiming() = sheet("foes-aiming", 6, FoeKind.entries.flatMap { kind ->
    listOf(-35.0, 165.0, 235.0).map { from -> Cell("${kind.id} %.0f°".format(from), draw(foeWithGun(kind), Camera.around(Vec3(0.0, 1.42, -0.05), from, 0.95, 2.8), 300, 300)) }
})

/** Into every collar from above, as the game's camera looks, at ease and aiming. The soldier comes last. */
fun necks() = sheet("necks", 8, listOf(0.0, 1.0).flatMap { raised ->
    (FoeKind.entries.map { it.id to if (raised > 0) foeWithGun(it) else foeItems(it, AT_EASE) } + ("soldier" to SOLDIER.posed(if (raised > 0) hold(app.sherdil.rules.Weapon.INSAS, stand(0.0), pitch = 0.0, bearing = AHEAD, raised = 1.0, crouch = 0.0).pose else AT_EASE)))
        .flatMap { (name, items) -> listOf(-30.0, 30.0, 150.0, 210.0).map { from -> Cell("$name %.0f°".format(from), draw(items, Camera.around(Vec3(0.0, 1.46, 0.0), from, 0.45, 50.0), 220, 220)) } }
})

/** What a crouch and a stride do to the long and the hard things they wear. */
fun foesMoving() = sheet("foes-moving", 6, FoeKind.entries.flatMap { kind ->
    val stride = AT_EASE.copy().apply {
        bend(Bone.THIGH_R, flex = 32.0); bend(Bone.SHIN_R, flex = 25.0)
        bend(Bone.THIGH_L, flex = -14.0); bend(Bone.SHIN_L, flex = 45.0)
    }
    listOf(
        Cell("${kind.id} crouch", draw(foeWithGun(kind, crouch = 1.0), Camera.around(Vec3(0.0, 0.75, -0.05), 60.0, 1.9), 300, 340)),
        Cell("${kind.id} stride", draw(foeItems(kind, stride), Camera.around(Vec3(0.0, 0.95, -0.05), 110.0, 2.1), 300, 340)),
    )
})

/** The shield in his left hand from all round, standing and crouched. */
fun shieldHeld() = sheet("shield", 4, listOf(0.0, 1.0).flatMap { crouch -> listOf(0.0, 150.0, 215.0, 260.0).map { from ->
    Cell("crouch %.0f, %.0f°".format(crouch, from), draw(foeWithGun(FoeKind.DHAALWALA, crouch), Camera.around(Vec3(0.0, 0.92, -0.25), from, 2.0), 440, 440))
} })

/** A foe as stiff as a board who has gone down, as high as his gear holds him: 0 on his back, 90 on his right side, 180 on his chest, 270 on his left. */
fun lying(kind: FoeKind, roll: Double) = AT_EASE.copy().also { pose ->
    val turn = turnX(90.0) * turnY(roll)
    pose[Bone.PELVIS] = turn * AT_EASE[Bone.PELVIS]
    pose.pelvis = Vec3(0.0, 0.0, 0.0)
    pose.pelvis = Vec3(0.0, -lowest(PLAIN_MAN.posed(pose)) + listOf(kind.bulk.hip, kind.bulk.chest).maxOf { when (roll) { 0.0 -> it.back; 90.0 -> it.right; 180.0 -> it.front; else -> it.left } }, 0.0)
}

/** Both open hands beside his head, the palms ahead. */
fun handsUp() = AT_EASE.copy().also { pose ->
    val head = pose.frame(Bone.HEAD).at
    for (side in Side.entries) pose.reachHand(side, Frame(head + Vec3(0.30 * side.sign, 0.16, -0.12), Quat.aligning(Vec3.FORWARD, Vec3.UP, Vec3.UP, -Vec3.FORWARD)), Vec3(side.sign, -0.6, 0.0))
}

fun Item.points() = (0 until mesh.vertices).map { v ->
    fun row(r: Int) = (0..3).sumOf { k -> mesh.weights[v * 4 + k].toDouble() * (mesh.joints[v * 4 + k] * JOINT_FLOATS).let { j -> (0..2).sumOf { palette[j + it * 4 + r].toDouble() * mesh.places[v * 3 + it] } + palette[j + 12 + r] } }
    Vec3(row(0), row(1), row(2))
}
private fun lowest(item: Item) = item.points().minOf { it.y }

fun foesLying() = sheet("foes-lying", 4, FoeKind.entries.flatMap { kind -> listOf(0.0, 90.0, 180.0, 270.0).map { roll ->
    Cell("${kind.id} %.0f".format(roll), draw(foeItems(kind, lying(kind, roll), ground = 0.0), Camera.around(Vec3(0.0, 0.1, 0.0), 60.0, 1.7, 28.0), 420, 270))
} })

/** The same as they really come down, each kind from another seed. */
fun foesFallen() = sheet("foes-fallen", 4, FoeKind.entries.flatMap { kind -> listOf(1L, 2L).map { it + kind.ordinal * 2 }.flatMap { seed ->
    val fall = fall(seed)
    listOf(0.6, 1.0).map { share ->
        val moment = fall.at(fall.seconds * share)
        val hips = solve(moment.pose, moment.placement)[Bone.PELVIS].at
        val gun = moment.gun!!
        Cell("${kind.id} $seed", draw(foeItems(kind, moment.pose, moment.placement) + heldGun(kind.weapon, gun.frame), Camera.around(Vec3(hips.x, 0.25, hips.z), 60.0, 2.0, 24.0), 420, 300))
    }
} })

fun foesYielding() = sheet("foes-yielding", 6, FoeKind.entries.flatMap { kind -> listOf(20.0, 200.0).map { from ->
    Cell("${kind.id} %.0f°".format(from), draw(foeItems(kind, handsUp()), Camera.around(Vec3(0.0, 1.25, 0.0), from, 1.6), 300, 400))
} })

/** 45 pixels tall as in the film at 20 metres, each picture enlarged four times without smoothing. */
fun foesFar() = sheet("foes-far", 12, listOf(20.0, 90.0, 200.0).flatMap { from ->
    FoeKind.entries.map { kind -> Cell(kind.id, enlarged(draw(foeWithGun(kind, away = 20.0), Camera(turnY(-from) * Vec3(0.0, 2.6, -20.0), WAIST, 2.6), 46, 68), 4)) }
})

private fun enlarged(small: BufferedImage, by: Int) = BufferedImage(small.width * by, small.height * by, BufferedImage.TYPE_INT_RGB).also { big ->
    for (y in 0 until big.height) for (x in 0 until big.width) big.setRGB(x, y, small.getRGB(x / by, y / by))
}
