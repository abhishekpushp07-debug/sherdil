package app.sherdil.actors.rig

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.tools.GUNS
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.rules.Gun
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.WeaponClass
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Every weapon of the rules has one mesh that fits its sockets and is known by its outline. */
class WeaponTest {
    private fun Mesh.points(chosen: Iterable<Int> = 0 until vertices) = chosen.map { Vec3(places[it * 3].toDouble(), places[it * 3 + 1].toDouble(), places[it * 3 + 2].toDouble()) }
    private val Mesh.corners get() = parts.values.flatMap { it.asList() }.toIntArray()

    /** Metres from a point to the metal, and nothing for a point inside it. */
    private fun Mesh.gap(p: Vec3) = corners.let { if (Measure.winding(places, it, p.array()) > 0.5) 0.0 else Measure.distance(places, it, p.array()) }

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

    @Test
    fun `hands, eye and shoulder find the part that each socket names`() {
        for ((weapon, sockets) in SOCKETS) {
            val gun = GUNS.getValue(weapon)
            val named = listOf("grip" to sockets.grip.at, "support" to sockets.support?.at, "butt" to sockets.butt, "feed" to sockets.feed, "bolt" to sockets.bolt, "rear" to sockets.sight?.rear, "front" to sockets.sight?.front)
            for ((name, at) in named) if (at != null) gun.whole.gap(at).let { assertTrue(it < 0.015, "$weapon: $name lies ${it * 1000} mm off the metal") }
            gun.action?.gap(sockets.bolt!!)?.let { assertTrue(it < 0.015, "$weapon: he pulls ${it * 1000} mm beside the bolt") }
            gun.box?.gap(Vec3.ZERO)?.let { assertTrue(it < 0.015, "$weapon: the box hangs ${it * 1000} mm from the feed") }
            if (weapon == Weapon.SMG) assertTrue(gun.box!!.points().all { it.x < 0.01 } && gun.box!!.points().minOf { it.x } < -0.15, "the box goes in from the left")
            if (weapon == Weapon.LMG) assertTrue(gun.body.points(gun.body.parts.getValue(Surface.CANVAS).asList()).map { it.x }.average() < -0.03, "the belt comes from the left")
        }
    }

    @Test
    fun `every muzzle sits just outside the bore`() {
        for ((weapon, sockets) in SOCKETS) if (weapon.type != WeaponClass.MELEE) {
            fun fault(muzzle: Vec3): String? {
                val barrel = GUNS.getValue(weapon).whole.points().filter { hypot(it.x - muzzle.x, it.y - muzzle.y) < 0.08 }
                val out = barrel.minOf { it.z } - muzzle.z
                val crown = barrel.filter { it.z < barrel.minOf { p -> p.z } + 0.0005 }
                val centre = crown.reduce { a, b -> a + b } * (1.0 / crown.size)
                val aside = hypot(centre.x - muzzle.x, centre.y - muzzle.y)
                return if (out !in 0.0..0.010 || aside > 0.003) "$weapon: muzzle ${out * 1000} mm out and ${aside * 1000} mm aside" else null
            }
            assertNull(fault(sockets.muzzle))
            for (wrong in listOf(Vec3(0.0, 0.0, 0.02), Vec3(0.0, 0.0, -0.05), Vec3(0.0, 0.03, 0.0))) assertTrue(fault(sockets.muzzle + wrong) != null, "$weapon: a muzzle $wrong off must be caught")
        }
    }

    @Test
    fun `no two weapons share an outline at 60 pixels`() {
        val masks = GUNS.mapValues { mask(it.value.far) }
        val pairs = Weapon.entries.flatMap { a -> Weapon.entries.filter { it > a }.map { b -> Triple(a, b, overlap(masks.getValue(a), masks.getValue(b))) } }
        println("Weapon outlines, most alike: " + pairs.sortedByDescending { it.third }.take(6).joinToString { "%s %s %.2f".format(it.first, it.second, it.third) })
        for ((a, b, share) in pairs) assertTrue(share < 0.85, "$a and $b overlap by $share")
        assertTrue(overlap(masks.getValue(Weapon.INSAS), mask(GUNS.getValue(Weapon.INSAS).far)) > 0.99, "a copy must be caught")
    }

    /** The pixels that a weapon covers from the side, with 60 pixels for the longest. */
    private fun mask(mesh: Mesh): Set<Pair<Int, Int>> {
        val pixel = 1.25 / 60
        val p = mesh.points()
        return mesh.corners.toList().chunked(3).flatMap { (a, b, c) ->
            val t = listOf(p[a], p[b], p[c]).map { -it.z / pixel to it.y / pixel }
            fun side(u: Pair<Double, Double>, v: Pair<Double, Double>, x: Double, y: Double) = (v.first - u.first) * (y - u.second) - (v.second - u.second) * (x - u.first)
            val whole = side(t[0], t[1], t[2].first, t[2].second)
            if (abs(whole) < 1e-9) return@flatMap emptyList()
            (Math.floor(t.minOf { it.first }).toInt()..t.maxOf { it.first }.toInt()).flatMap { x ->
                (Math.floor(t.minOf { it.second }).toInt()..t.maxOf { it.second }.toInt()).filter { y ->
                    (0..2).all { side(t[it], t[(it + 1) % 3], x + 0.5, y + 0.5) * whole >= 0 }
                }.map { x to it }
            }
        }.toSet()
    }

    /** What two outlines share at best when one may slide over the other. */
    private fun overlap(a: Set<Pair<Int, Int>>, b: Set<Pair<Int, Int>>) = (-6..6).maxOf { dx ->
        (-3..3).maxOf { dy -> b.count { (x, y) -> (x + dx to y + dy) in a }.let { it.toDouble() / (a.size + b.size - it) } }
    }
}
