package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.GUNS
import app.sherdil.rules.Gun
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Every weapon of the rules has one mesh. */
class WeaponTest {
    @Test
    fun `every weapon has a mesh of its own and an empty place shows nothing`() {
        assertEquals(Weapon.entries.toSet(), GUNS.keys)
        assertEquals(Weapon.entries.size, Weapon.entries.map { it.mesh }.toSet().size)
        assertEquals(Weapon.entries.size, GUNS.values.map { it.whole.places.asList() }.toSet().size, "two weapons share a shape")
        val man = Soldier(1, Vec2(0.0, 0.0), 100.0)
        for (slot in Slot.entries - Slot.KHUKRI) {
            assertNull(man[slot], "he starts with empty hands")
            assertNull(man.meshIn(slot))
            for (weapon in Weapon.entries.filter { slot.fits(it) }) {
                man[slot] = Gun(7, weapon)
                assertEquals("weapon-${weapon.id}", man.meshIn(slot))
            }
            man[slot] = null
            assertNull(man.meshIn(slot))
        }
        assertEquals("weapon-khukri", man.meshIn(Slot.KHUKRI))
    }

    @Test
    fun `near meshes keep to about 1500 triangles and far ones to about 300`() {
        println(Weapon.entries.joinToString(prefix = "Weapon triangles: ") { "${it.id} ${GUNS.getValue(it).whole.triangles}/${GUNS.getValue(it).far.triangles}" })
        for ((weapon, gun) in GUNS) assertTrue(gun.whole.triangles <= 1550 && gun.far.triangles <= 330, "$weapon ${gun.whole.triangles} ${gun.far.triangles}")
    }
}
