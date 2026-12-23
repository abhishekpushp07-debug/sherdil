package app.sherdil.game.night

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.JOINT_FLOATS
import app.sherdil.actors.rig.joint
import app.sherdil.rules.*
import java.nio.FloatBuffer
import kotlin.math.cos
import kotlin.math.sin

// A swap changes the visible kit when the rules transfer the hand. Two copies
// of the same model may be owned, but never draw the same serial twice.
private fun Soldier.stowed(slot: Slot): Weapon? {
    val item = this[slot] ?: return null
    if (item.serial == gun?.serial || slot == Slot.LONG1 && item.serial == this[Slot.LONG0]?.serial) return null
    return item.weapon
}

/** Chest skin matrix times a rigid back mount. The weapon's narrow axis faces
 * aft. The barrels diverge over the shoulders when both slots are occupied. */
internal class Sling(private val slot: Slot) {
    init { require(slot == Slot.LONG0 || slot == Slot.LONG1) }

    private val model = FloatArray(16).apply { this[15] = 1f }
    private val side = if (slot == Slot.LONG0) -1f else 1f

    fun weapon(man: Soldier) = man.stowed(slot)

    fun matrix(pose: FloatBuffer, man: Soldier, weapon: Weapon): FloatArray {
        val dual = man.stowed(Slot.LONG0) != null && man.stowed(Slot.LONG1) != null
        val radians = Math.toRadians(if (dual) 9.0 else 16.0)
        val along = cos(radians).toFloat()
        val across = sin(radians).toFloat()
        val x = side * if (dual) .148f else .005f
        val y = when (weapon) {
            Weapon.ROCKET -> 1.24f
            Weapon.LMG, Weapon.SNIPER, Weapon.DMR -> 1.035f
            else -> 1.115f
        }
        val z = (if (man.pack == 0) .139f else .294f) + when (weapon) {
            Weapon.ROCKET -> .118f
            Weapon.SMG, Weapon.UBGL -> .058f
            else -> .021f
        }
        for (row in 0..2) {
            val i = Bone.CHEST.joint * JOINT_FLOATS + row
            val a = pose.get(i)
            val b = pose.get(i + 4)
            val c = pose.get(i + 8)
            model[row] = -side * c
            model[4 + row] = side * along * a - across * b
            model[8 + row] = -side * across * a - along * b
            model[12 + row] = pose.get(i + 12) + x * a + y * b + z * c
        }
        return model
    }
}

// Millimetres of support under the spare on the six back-contact frames.
// The two sides touch down at different times. A pack moves the mount 155 mm
// along chest Z, projected onto the same ground normal used by the roll.
// Each profile lists LONG0 alone, LONG1 alone, then the two together.
private val packDepth = intArrayOf(68, 132, 155, 126, 75, 21)
private val rifle = intArrayOf(-83,18,61,132,-87,-242, 13,149,47,70,-28,-215, 79,192,64,176,42,-150)
private val longBarrel = intArrayOf(-56,18,73,177,-29,-121, 78,205,55,86,45,-91, 116,233,76,202,111,-25)
private val tube = intArrayOf(-19,103,190,233,57,-42, 51,255,223,175,123,-11, 164,327,221,288,225,73)
private val other = intArrayOf(-16,65,85,120,-79,-206, -21,132,103,125,46,-138, 72,193,99,183,64,-106)

internal fun slingLift(body: Soldier, tick: Int): Int {
    if (tick !in 7..12) return 0
    val left = body.stowed(Slot.LONG0)
    val right = body.stowed(Slot.LONG1)
    if (left == null && right == null) return 0
    val i = tick - 7
    val j = i + when {
        right == null -> 0
        left == null -> 6
        else -> 12
    }
    fun rest(gun: Weapon?) = when (gun) {
        null -> Int.MIN_VALUE
        Weapon.INSAS, Weapon.AK -> rifle[j]
        Weapon.LMG, Weapon.DMR, Weapon.SNIPER -> longBarrel[j]
        Weapon.ROCKET -> tube[j]
        else -> other[j]
    }
    return maxOf(rest(left), rest(right)) + if (body.pack > 0) packDepth[i] else 0
}
