package app.sherdil.actors.rig

import app.sherdil.actors.hold.Box
import app.sherdil.actors.hold.Handling
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.hold.tools.heldGun
import app.sherdil.actors.rig.tools.FAR
import app.sherdil.actors.rig.tools.FAR_GUNS
import app.sherdil.actors.rig.tools.GUNS
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.rules.Gun
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.WeaponClass
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** 60 pixels for the longest weapon. */
private const val PIXEL = 1.25 / 60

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
        println(Weapon.entries.joinToString(prefix = "Weapon triangles: ") { "${it.id} ${GUNS.getValue(it).whole.triangles}/${FAR_GUNS.getValue(it).whole.triangles}" })
        val belt = GUNS.getValue(Weapon.LMG).let { it.loose!!.triangles to FAR_GUNS.getValue(Weapon.LMG).loose!!.triangles }
        println("The belt in his hand: $belt")
        assertTrue(belt.first <= 400 && belt.second <= 300, "$belt")
        for ((weapon, gun) in GUNS) assertTrue(gun.whole.triangles <= 1550 && FAR_GUNS.getValue(weapon).whole.triangles <= 330, "$weapon")
    }

    @Test
    fun `hands, eye and shoulder find the part that each socket names`() {
        for ((weapon, sockets) in SOCKETS) {
            val gun = GUNS.getValue(weapon)
            // The launcher borrows the stock of its rifle.
            val needed = if (weapon == Weapon.KHUKRI) emptyList()
            else listOf(sockets.support, sockets.sight, sockets.feed, sockets.bolt) + if (weapon in listOf(Weapon.PISTOL, Weapon.UBGL)) emptyList() else listOf(sockets.butt)
            assertTrue(null !in needed, "$weapon lacks a socket")
            val named = listOf("grip" to sockets.grip.at, "support" to sockets.support?.at, "butt" to sockets.butt, "feed" to sockets.feed, "bolt" to sockets.bolt, "rear" to sockets.sight?.rear, "front" to sockets.sight?.front)
            for ((name, at) in named) if (at != null) gun.whole.gap(at).let { assertTrue(it < 0.015, "$weapon: $name lies ${it * 1000} mm off the metal") }
            gun.action?.gap(sockets.bolt!!)?.let { assertTrue(it < 0.015, "$weapon: he pulls ${it * 1000} mm beside the bolt") }
            gun.box?.gap(Vec3.ZERO)?.let { assertTrue(it < 0.015, "$weapon: the box hangs ${it * 1000} mm from the feed") }
            if (weapon == Weapon.SMG) assertTrue(gun.box!!.points().all { it.x < 0.01 } && gun.box!!.points().minOf { it.x } < -0.15, "the box goes in from the left")
            if (weapon == Weapon.LMG) assertTrue(gun.body.points(gun.body.parts.getValue(Surface.CANVAS).asList()).map { it.x }.average() < -0.03, "the belt comes from the left")
        }
    }

    @Test
    fun `the box of the AK bends forward more than any other`() {
        /** How far the foot of a box lies ahead of its top, for the length it hangs down. */
        fun bend(weapon: Weapon): Double = GUNS.getValue(weapon).box!!.points().let { all ->
            val (low, high) = all.minOf { it.y } to all.maxOf { it.y }
            fun middle(y: Double) = all.filter { abs(it.y - y) < 0.2 * (high - low) }.let { near -> (near.minOf { it.z } + near.maxOf { it.z }) / 2 }
            (middle(high) - middle(low)) / (high - low)
        }
        val bends = listOf(Weapon.AK, Weapon.INSAS, Weapon.CARBINE, Weapon.DMR).associateWith(::bend)
        println("Bend of the box: " + bends.entries.joinToString { "%s %.2f".format(it.key.id, it.value) })
        assertTrue(bends.getValue(Weapon.AK) > 0.35 && bends.filterKeys { it != Weapon.AK }.values.all { it < 0.25 }, "$bends")
    }

    @Test
    fun `the plain mesh takes over beyond 15 metres and a loose round is drawn in the hand`() {
        val hand = Box(Frame(Vec3(0.1, -0.2, 0.1)), fresh = true, empty = false)
        for (weapon in Weapon.entries) for ((away, models) in listOf(FAR - 0.1 to GUNS, FAR + 0.1 to FAR_GUNS)) {
            val model = models.getValue(weapon)
            assertTrue(heldGun(weapon, Frame(Vec3.ZERO), away = away).any { it.mesh === model.whole }, "$weapon at $away m")
            val drawn = heldGun(weapon, Frame(Vec3.ZERO), Handling(Frame(Vec3.ZERO), Vec3.ZERO, box = hand), away)
            assertTrue(drawn.any { it.mesh === model.body }, "$weapon while he loads at $away m")
            (model.box ?: model.loose)?.let { part ->
                val item = drawn.single { it.mesh === part }
                assertTrue(part.triangles > 0 && abs(item.palette[13] + 0.2f) < 1e-6, "$weapon: the round is not in his hand")
            }
        }
        // The rocket tube is loaded whole.
        val fed = (Weapon.entries - Weapon.ROCKET).filter { it.type != WeaponClass.MELEE && GUNS.getValue(it).box == null }
        assertTrue(fed.isNotEmpty() && fed.all { GUNS.getValue(it).loose != null }, "$fed are fed by nothing")
    }

    @Test
    fun `from afar nothing floats beside the gun`() {
        /** The widest gap that has to be bridged before all pieces hang together as one gun. */
        fun loose(mesh: Mesh): Double {
            val pieces = Measure.shells(mesh.places, mesh.corners)
            // Points along all edges, since two parts may cross without a corner of one inside the other.
            val edges = pieces.map { piece ->
                piece.indices.flatMap { i ->
                    val (a, b) = mesh.points(listOf(piece[i], piece[if (i % 3 == 2) i - 2 else i + 1]))
                    val steps = ceil((b - a).length / 0.005).toInt().coerceAtLeast(1)
                    (0..steps).map { mix(a, b, it / steps.toDouble()).array() }
                }
            }
            fun inside(points: List<DoubleArray>, piece: IntArray) = points.any { Measure.winding(mesh.places, piece, it) > 0.5 }
            fun gap(one: Int, two: Int) = if (inside(edges[one], pieces[two]) || inside(edges[two], pieces[one])) 0.0
            else minOf(edges[one].minOf { Measure.distance(mesh.places, pieces[two], it) }, edges[two].minOf { Measure.distance(mesh.places, pieces[one], it) })
            // Start from one piece and take in the nearest of the rest until all belong to it.
            val away = DoubleArray(pieces.size) { if (it == 0) 0.0 else Double.MAX_VALUE }
            val rest = pieces.indices.toMutableSet()
            var widest = 0.0
            while (rest.isNotEmpty()) {
                val next = rest.minBy { away[it] }
                rest -= next
                widest = maxOf(widest, away[next])
                for (other in rest) if (away[other] > 0) away[other] = minOf(away[other], gap(next, other))
            }
            return widest
        }
        val gaps = FAR_GUNS.mapValues { loose(it.value.whole) * 1000 }
        println("Widest gap from afar in mm: " + gaps.entries.joinToString { "%s %.1f".format(it.key.id, it.value) })
        for ((weapon, gap) in gaps) assertTrue(gap < 4, "$weapon: a part or a group of parts floats $gap mm off")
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
        val masks = FAR_GUNS.mapValues { it.value.whole.let { mesh -> Outline.mask(mesh.places, mesh.corners, PIXEL) } }
        val pairs = Weapon.entries.flatMap { a -> Weapon.entries.filter { it > a }.map { b -> Triple(a, b, Outline.overlap(masks.getValue(a), masks.getValue(b))) } }
        println("Weapon outlines, most alike: " + pairs.sortedByDescending { it.third }.take(6).joinToString { "%s %s %.2f".format(it.first, it.second, it.third) })
        for ((a, b, share) in pairs) assertTrue(share < 0.85, "$a and $b overlap by $share")
        assertTrue(masks.getValue(Weapon.INSAS).let { Outline.overlap(it, it) } > 0.99, "a copy must be caught")
    }
}
