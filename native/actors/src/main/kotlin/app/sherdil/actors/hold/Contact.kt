package app.sherdil.actors.hold

import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Feed
import app.sherdil.rules.Weapon
import app.sherdil.rules.WeaponClass

/** A sound the hands make when rounds go into a gun. */
enum class ContactName { BOX_SEAT, SHELL_FEED, BOLT_CLOSE, LID_CLOSE }

/** The tick is the one its events carry. An actor makes at most one contact in a tick, so the tick tells them apart. */
data class Contact(val name: ContactName, val tick: Long, val at: Vec3)

internal fun contactOf(weapon: Weapon) = when (weapon.feed) {
    Feed.CLOSED_BOLT -> ContactName.BOX_SEAT
    Feed.PER_ROUND -> if (weapon.type == WeaponClass.SNIPER) ContactName.BOLT_CLOSE else ContactName.SHELL_FEED
    Feed.WHOLE -> ContactName.SHELL_FEED
    Feed.BELT -> ContactName.LID_CLOSE
}
