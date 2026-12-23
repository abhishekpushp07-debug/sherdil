package app.sherdil.actors.hold.tools

import app.sherdil.actors.hold.Handling
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.GUNS
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.at
import app.sherdil.rules.Weapon

/** The gun in his hands. While he loads, the box is where [hands] have it and the bolt as far back as they pulled it. */
fun heldGun(weapon: Weapon, gun: Frame, hands: Handling? = null): List<Item> {
    val model = GUNS.getValue(weapon)
    // The grenade launcher hangs under a rifle, in the place of its box.
    val host = if (weapon == Weapon.UBGL) GUNS.getValue(Weapon.INSAS).run { listOfNotNull(body, action) } else emptyList()
    if (hands == null) return (host + model.whole).map { it.at(gun) }
    val back = Frame(Vec3(0.0, 0.0, model.travel * hands.bolt), Quat.IDENTITY)
    return (host + model.body).map { it.at(gun) } + listOfNotNull(model.action?.at(gun * back), hands.box?.let { model.box?.at(gun * it.place) })
}

/** The name that the hold pictures and the film call it by, from the days when it drew blocks. */
fun blockGun(weapon: Weapon, gun: Frame, hands: Handling? = null) = heldGun(weapon, gun, hands)
