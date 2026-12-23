package app.sherdil.actors.hold.tools

import app.sherdil.actors.hold.Handling
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.lidEnds
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.FAR
import app.sherdil.actors.rig.tools.FAR_GUNS
import app.sherdil.actors.rig.tools.GUNS
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.at
import app.sherdil.rules.Weapon

/**
 * The gun in his hands, seen from [away] metres. While he loads, the box or the loose round is where [hands] have it, the bolt as far
 * back as they pulled it and the feed cover as far open.
 */
fun heldGun(weapon: Weapon, gun: Frame, hands: Handling? = null, away: Double = 0.0): List<Item> {
    val models = if (away > FAR) FAR_GUNS else GUNS
    val model = models.getValue(weapon)
    // The grenade launcher hangs under a rifle, in the place of its box.
    val host = if (weapon == Weapon.UBGL) models.getValue(Weapon.INSAS).run { listOfNotNull(body, action) } else emptyList()
    if (hands == null) return (host + model.whole).map { it.at(gun) }
    val back = Frame(Vec3(0.0, 0.0, model.travel * hands.bolt), Quat.IDENTITY)
    return (host + model.body).map { it.at(gun) } + listOfNotNull(
        model.action?.at(gun * back),
        model.lid?.at(gun * cover(weapon, hands.lid)),
        hands.box?.let { (model.box ?: model.loose)?.at(gun * it.place) },
    )
}

/** The feed cover on its hinge, [open] from 0 to 1. */
private fun cover(weapon: Weapon, open: Double) = lidEnds(SOCKETS.getValue(weapon).feed!!, open).let { (hinge, end) ->
    Frame(hinge, Quat.aligning(Vec3.FORWARD, Vec3.RIGHT, hinge - end, Vec3.RIGHT))
}

/** The name that the hold pictures and the film call it by, from the days when it drew blocks. */
fun blockGun(weapon: Weapon, gun: Frame, hands: Handling? = null, away: Double = 0.0) = heldGun(weapon, gun, hands, away)
