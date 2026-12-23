package app.sherdil.actors.rig

import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Weapon

/** The name of a weapon's mesh. The launcher that hangs under a rifle has one too, for the ground and for his back. */
val Weapon.mesh get() = "weapon-$id"

/** The mesh that belongs in a place on the soldier, or null when the place is empty. The khukri never leaves its sheath's place. */
fun Soldier.meshIn(slot: Slot): String? = if (slot == Slot.KHUKRI) Weapon.KHUKRI.mesh else this[slot]?.weapon?.mesh
