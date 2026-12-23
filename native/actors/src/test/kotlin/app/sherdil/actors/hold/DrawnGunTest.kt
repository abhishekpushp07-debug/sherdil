package app.sherdil.actors.hold

import app.sherdil.actors.foe.FoeBody
import app.sherdil.actors.hold.tools.heldGun
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Measure
import app.sherdil.actors.rig.Shape
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.array
import app.sherdil.actors.rig.mesh
import app.sherdil.actors.rig.meshIn
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.tools.FAR_GUNS
import app.sherdil.actors.rig.tools.GUNS
import app.sherdil.actors.rig.tools.GunModel
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.rules.Feed
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Weapon
import app.sherdil.rules.reloadTicks
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Wide nets under what is drawn of a weapon: at rest, at work, near, far, in his gloves and once it is gone. */
class DrawnGunTest {
    /** Some way off and turned, so that nothing can pass by lying at the origin. */
    private val place = Frame(Vec3(2.0, 1.0, -3.0), turnY(70.0) * turnX(20.0))
    private val rests = Weapon.entries.associateWith { Drawn(heldGun(it, place), place) }

    private fun Mesh.shape() = Shape(places, normals, parts.values.flatMap { it.asList() }.toIntArray(), joints, weights)

    @Test
    fun `the parts in his hands add up to the whole weapon, whose far picture has the same ends and is no other's`() {
        val masks = GUNS.mapValues { mask(it.value.whole) }
        for ((weapon, gun) in GUNS) {
            val rest = rests.getValue(weapon)
            val afar = FAR_GUNS.getValue(weapon).whole
            if (weapon != Weapon.UBGL) assertEquals(gun.whole.vertices, rest.points.size, "$weapon is drawn with something else")
            if (weapon.calibre != null) {
                val hands = Handling(SOCKETS.getValue(weapon).support!!, Vec3.ZERO, box = if (weapon.feed == Feed.CLOSED_BOLT) Box(Frame(SOCKETS.getValue(weapon).feed!!), fresh = false, empty = false) else null)
                for (away in listOf(NEAR, BEYOND)) {
                    val whole = Drawn(heldGun(weapon, place, away = away), place)
                    val parts = Drawn(heldGun(weapon, place, hands, away), place)
                    val (a, b) = whole.keys.toSet() to parts.keys.toSet()
                    assertTrue(whole.points.size == parts.points.size && (a - b).size <= a.size / 50, "$weapon $away m away: ${(a - b).size} of ${a.size} corners differ between the whole and its parts")
                }
            }
            for ((axis, name) in listOf("side", "height", "length").withIndex()) {
                fun ends(mesh: Mesh) = (axis until mesh.places.size step 3).let { all -> all.minOf { mesh.places[it] } to all.maxOf { mesh.places[it] } }
                val (near, far) = ends(gun.whole) to ends(afar)
                val apart = maxOf(abs(near.first - far.first), abs(near.second - far.second))
                // A bolt handle is too small to be seen from afar.
                assertTrue(apart < if (axis == 0) 0.045 else 0.022, "$weapon from afar is ${apart * 1000} mm off in $name")
            }
            val small = mask(afar)
            val like = masks.mapValues { shared(small, it.value) }
            assertEquals(weapon, like.maxBy { it.value }.key, "the far $weapon")
            assertTrue(like.getValue(weapon) > 0.90, "$weapon from afar shares only ${like[weapon]} with itself")
            gun.box?.let { mask(it, SOCKETS.getValue(weapon).feed!!) }?.let { box -> assertTrue(box.count { it in small } > box.size * 0.7, "$weapon has lost its box from afar") }
        }
        // The port through which cases leave is on the right.
        for (weapon in listOf(Weapon.PISTOL, Weapon.SHOTGUN)) assertTrue(rests.getValue(weapon).points.sumOf { it.x } > 0.01, "$weapon is mirrored")
    }

    private fun GunModel.parts() = listOf("body" to body, "box" to box, "loose round" to loose, "action" to action, "cover" to lid, "whole" to whole)

    @Test
    fun `up to 15 metres away he holds the near weapon and beyond it the far one, also while he loads`() {
        for (weapon in Weapon.entries) for (working in listOf(false, true)) {
            if (working && weapon.calibre == null) continue
            val hands = if (working) Handling(SOCKETS.getValue(weapon).support!!, Vec3.ZERO, box = Box(Frame(Vec3(0.0, -0.3, 0.1)), fresh = true, empty = false)) else null
            for ((away, guns) in listOf(NEAR to GUNS, 14.9 to GUNS, 15.1 to FAR_GUNS, BEYOND to FAR_GUNS)) {
                fun GunModel.shown() = if (working) listOfNotNull(body, box ?: loose, action, lid) else listOf(whole)
                val host = if (weapon == Weapon.UBGL) guns.getValue(Weapon.INSAS).let { listOfNotNull(it.body, it.action) } else emptyList()
                val expected = (host + guns.getValue(weapon).shown()).sumOf { it.triangles }
                assertEquals(expected, heldGun(weapon, place, hands, away).sumOf { it.mesh.triangles }, "$weapon $away m away, loading $working")
            }
            assertTrue(FAR_GUNS.getValue(weapon).whole.triangles < GUNS.getValue(weapon).whole.triangles / 2)
        }
    }

    /** WeaponTest finds a part that floats, but a corner of the bag that nearly touches the fore-end is enough for it. */
    @Test
    fun `the bag of the belt hangs on the receiver itself, near and far`() {
        for ((name, guns) in listOf("near" to GUNS, "far" to FAR_GUNS)) {
            val mesh = guns.getValue(Weapon.LMG).body
            val at = mesh.points()
            val cloth = mesh.parts.getValue(Surface.CANVAS).toSet()
            val (bag, metal) = Measure.shells(mesh.places, mesh.shape().indices).partition { piece -> piece.all { it in cloth } }
            val receiver = metal.single { Measure.winding(mesh.places, it, IN_RECEIVER.array()) > 0.5 }
            // Points along all edges, since two parts may cross without a corner of one inside the other.
            fun meet(one: IntArray, two: IntArray) = one.indices.any { i ->
                val (a, b) = at[one[i]] to at[one[if (i % 3 == 2) i - 2 else i + 1]]
                val steps = 1 + (gap(a, b) / 0.005).toInt()
                (0..steps).any { step -> mix(a, b, step / steps.toDouble()).array().let { Measure.winding(mesh.places, two, it) > 0.5 || Measure.distance(mesh.places, two, it) < TOUCH } }
            }
            assertTrue(bag.any { meet(it, receiver) || meet(receiver, it) }, "$name: the bag hangs free under the receiver")
        }
    }

    @Test
    fun `every mesh of a weapon is solid, faces outward and is lit from the side it faces`() {
        for (guns in listOf(GUNS, FAR_GUNS)) for ((weapon, gun) in guns) for ((name, mesh) in gun.parts()) {
            val shape = mesh?.shape() ?: continue
            assertTrue(mesh.normals.all { it.isFinite() } && mesh.colours.all { it.isFinite() && it >= 0 } && mesh.places.all { it.isFinite() })
            val turned = Measure.inverted(shape)
            assertTrue(turned.share < 0.01, "$weapon $name: $turned")
            // Just under every triangle there is metal, unless a plate has lost a side. Marks are painted a third of a millimetre above it.
            val drawn = Drawn(listOf(mesh.at(Frame(Vec3.ZERO))), Frame(Vec3.ZERO))
            val faces = drawn.corners.toList().chunked(3).filterIndexed { i, _ -> i % 7 == 0 }.mapNotNull { t ->
                val (a, b, c) = t.map { drawn.points[it] }
                val out = (b - a) cross (c - a)
                if (out.length < 1e-6) null else drawn.holds((a + b + c) * (1 / 3.0) - out.unit() * 0.0008)
            }
            assertTrue(faces.count { !it } <= faces.size * 0.10, "$weapon $name: ${faces.count { !it }} of ${faces.size} faces have nothing behind them")
        }
    }

    @Test
    fun `while he loads, box, bolt, cover and round are drawn where his hands have them`() {
        for (away in listOf(NEAR, BEYOND)) for (weapon in Weapon.entries.filter { it.calibre != null && it != Weapon.ROCKET }) for (left in listOf(0, weapon.magazine - 1).distinct()) {
            val model = (if (away == NEAR) GUNS else FAR_GUNS).getValue(weapon)
            val pouch = pouchFrom(weapon)
            val well = SOCKETS.getValue(weapon).feed!!
            assertTrue(model.box != null || model.loose != null, "$weapon is fed with nothing")
            val boxPoints = (model.box ?: model.loose)?.points()?.let { all -> listOf(all.maxBy { it.length }, all.minBy { it.y }, all.maxBy { it.z }, all.minBy { it.x }) }.orEmpty()
            // The part that sticks out of the gun.
            val foot = boxPoints.filter { Drawn(listOf(model.body.at(Frame(Vec3.ZERO))), Frame(Vec3.ZERO)).gap(well + it) > 0.004 }
            assertTrue(foot.isNotEmpty() || model.box == null)
            val boltPoints = model.action?.points()?.let { all -> listOf(all.maxBy { it.x }, all.minBy { it.z }, all.maxBy { it.z }) }.orEmpty()
            // Something new in his hand, and a cover that stands open.
            var carried = 0
            var seenAway = 0
            var opened = 0
            var drawnBack = 0
            var last: Handling? = null
            val world = alone().also { it.arm(weapon) }
            val recent = Recent(world.soldier.id)
            Rules.BASE.step(world, Input(holdFire = true))
            recent.observe(world)
            world.soldier.gun!!.rounds = left
            for (tick in 1..reloadTicks(weapon) + 12) {
                val rounds = world.soldier.gun!!.rounds
                Rules.BASE.step(world, Input(reload = tick == 1, holdFire = true))
                recent.observe(world)
                val hands = recent.hands(pouch)!!
                val said = "$weapon with $left rounds, $away m away, tick $tick"
                if (weapon.feed != Feed.CLOSED_BOLT && world.soldier.gun!!.rounds > rounds) assertNotNull(last!!.box, "$said: the round was gone before it was in")
                last = hands
                if (tick % 3 != 0) continue
                val drawn by lazy { Drawn(heldGun(weapon, place, hands, away), place) }
                hands.box?.let { box ->
                    assertTrue(drawn.gap(box.place.at) < 0.016, "$said: nothing is drawn where the round or box is")
                    for (p in boxPoints) assertTrue(drawn.gap(box.place * p) < 0.001, "$said: the box is not drawn as he holds it")
                    if (weapon.feed == Feed.BELT) assertTrue(drawn.gap(box.place * Vec3(-0.07, -0.10, 0.0)) < 0.02, "$said: the belt does not hang from his hand")
                    if (gap(box.at, well) > 0.06) {
                        carried++
                        // A box still covers the place of its foot until it has gone its own length.
                        if (gap(box.at, well) > boxPoints[0].length + 0.04) for (p in foot) assertTrue(drawn.gap(well + p).also { seenAway++ } > 0.002, "$said: a second box is still in the gun")
                    }
                }
                val back = Vec3(0.0, 0.0, model.travel * hands.bolt)
                for (p in boltPoints) assertTrue(drawn.gap(p + back) < 0.001, "$said: the bolt is not where it is pulled to")
                if (hands.bolt == 1.0) {
                    drawnBack++
                    assertTrue(model.travel > 0.03, "$weapon: its bolt never moves")
                }
                if (hands.lid > 0.5) {
                    opened++
                    assertTrue(drawn.gap(lidHinge(well, hands.lid) * LID_END) < 0.01, "$said: the cover is not drawn open")
                }
            }
            assertTrue(carried > 0, "$weapon: nothing came from the pouch")
            assertTrue(seenAway > 0 || model.box == null, "$weapon: box")
            assertEquals(weapon == Weapon.LMG, opened > 0, "$weapon: cover")
            assertEquals(weapon == Weapon.SNIPER || weapon == Weapon.PISTOL && left == 0, drawnBack > 0, "$weapon: bolt")
        }
    }

    @Test
    fun `an empty gun is still seen, and a gun that is gone is seen nowhere`() {
        val world = duel().also { it.arm(Weapon.AK) }
        val soldier = world.soldier
        val slot = soldier.hand
        val recent = Recent(soldier.id)
        Rules.BASE.step(world, Input(holdFire = true))
        recent.observe(world)
        soldier.gun!!.rounds = 0
        assertEquals(Weapon.AK.mesh, soldier.meshIn(slot))
        assertNotNull(recent.hands(POUCH))
        soldier[slot] = null
        Rules.BASE.step(world, Input(holdFire = true))
        recent.observe(world)
        assertNull(soldier.meshIn(slot))
        assertNull(recent.hands(POUCH), "his hands still work on a gun that he has dropped")

        val foe = world.foes[0]
        val body = FoeBody(foe.id)
        body.observe(world)
        assertEquals(foe.kind.weapon, body.sample(1.0)!!.gun?.weapon)
        foe.surrendered = true
        Rules.BASE.step(world, Input(holdFire = true))
        body.observe(world)
        assertNull(body.sample(1.0)!!.gun, "a man who has given up still shows his gun")
    }

    /**
     * Holds what the hands have reached, with 2 mm to spare. It does not approve it: a palm should lie within a centimetre of the metal
     * and no finger more than 5 mm inside.
     */
    @Test
    fun `no glove comes off its weapon or sinks deeper into it than it does today`() {
        val all = Weapon.entries.flatMap(::grips)
        val got = all.associate { "${it.weapon} ${it.side}" to listOf(Math.round(it.near * 100).toInt(), Math.round(it.deep.values.max()).toInt()) }
        val worse = got.filter { (name, now) -> TODAY[name].let { it == null || now[0] < it[0] - 8 || now[1] > it[1] + 2 } }
        assertTrue(worse.isEmpty(), "$worse\nIf the hands were moved on purpose, put this in TODAY:\n" + got.entries.joinToString("\n") { """"${it.key}" to listOf(${it.value.joinToString()}),""" })
    }

    private companion object {
        const val NEAR = 0.0
        const val BEYOND = 30.0

        /** Parts nearer to each other than this touch. */
        const val TOUCH = 0.002

        /** Behind the trigger of the LMG, in the middle of its receiver. */
        val IN_RECEIVER = Vec3(0.0, 0.09, 0.03)

        /** The share of the palm within a centimetre of the metal in percent, and how deep the deepest finger goes in millimetres. */
        val TODAY = mapOf(
            "KHUKRI RIGHT" to listOf(65, 9),
            "PISTOL RIGHT" to listOf(42, 13),
            "PISTOL LEFT" to listOf(53, 8),
            "SMG RIGHT" to listOf(41, 11),
            "SMG LEFT" to listOf(2, 16),
            "SHOTGUN RIGHT" to listOf(90, 16),
            "SHOTGUN LEFT" to listOf(70, 20),
            "INSAS RIGHT" to listOf(57, 10),
            "INSAS LEFT" to listOf(69, 21),
            "AK RIGHT" to listOf(57, 10),
            "AK LEFT" to listOf(68, 7),
            "CARBINE RIGHT" to listOf(57, 10),
            "CARBINE LEFT" to listOf(65, 19),
            "LMG RIGHT" to listOf(41, 10),
            "LMG LEFT" to listOf(75, 21),
            "DMR RIGHT" to listOf(55, 9),
            "DMR LEFT" to listOf(58, 17),
            "SNIPER RIGHT" to listOf(62, 10),
            "SNIPER LEFT" to listOf(83, 19),
            "UBGL RIGHT" to listOf(57, 18),
            "UBGL LEFT" to listOf(58, 20),
            "ROCKET RIGHT" to listOf(47, 10),
            "ROCKET LEFT" to listOf(68, 13),
        )
    }

    /** The side view in pixels of 15 mm, as corners and middles of small steps over every triangle. */
    private fun mask(mesh: Mesh, from: Vec3 = Vec3.ZERO): Set<Pair<Int, Int>> {
        val p = mesh.points().map { it + from }
        return mesh.shape().indices.toList().chunked(3).flatMap { (a, b, c) ->
            val n = 1 + (maxOf(gap(p[a], p[b]), gap(p[b], p[c]), gap(p[c], p[a])) / 0.010).toInt()
            (0..n).flatMap { i -> (0..n - i).map { j -> (p[a] * (i.toDouble() / n) + p[b] * (j.toDouble() / n) + p[c] * ((n - i - j).toDouble() / n)).let { Math.floor(it.z / 0.015).toInt() to Math.floor(it.y / 0.015).toInt() } } }
        }.toSet()
    }

    private fun shared(a: Set<Pair<Int, Int>>, b: Set<Pair<Int, Int>>) = a.count { it in b }.let { it.toDouble() / (a.size + b.size - it) }
}
