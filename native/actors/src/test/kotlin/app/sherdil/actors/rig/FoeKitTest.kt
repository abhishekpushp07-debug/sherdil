package app.sherdil.actors.rig

import app.sherdil.actors.foe.tools.fall
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.tools.AHEAD
import app.sherdil.actors.hold.tools.stand
import app.sherdil.actors.rig.tools.BOUND
import app.sherdil.actors.rig.tools.Garment
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.JACKET
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.actors.rig.tools.PARTS
import app.sherdil.actors.rig.tools.PLAIN_MAN
import app.sherdil.actors.rig.tools.SHIELD
import app.sherdil.actors.rig.tools.SHIELD_GRIP
import app.sherdil.actors.rig.tools.TROUSERS
import app.sherdil.actors.rig.tools.WORK_TROUSERS
import app.sherdil.actors.rig.tools.foeClothes
import app.sherdil.actors.rig.tools.foeItems
import app.sherdil.actors.rig.tools.foeLoads
import app.sherdil.actors.rig.tools.handsUp
import app.sherdil.actors.rig.tools.lying
import app.sherdil.actors.rig.tools.points
import app.sherdil.actors.rig.tools.foeWithGun
import app.sherdil.actors.rig.tools.holdingShield
import app.sherdil.actors.rig.tools.posed
import app.sherdil.actors.rig.tools.shieldFrame
import app.sherdil.rules.FoeKind
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Each kind of foe has clothes and gear of his own and is known by his outline. */
class FoeKitTest {
    init {
        // Made side by side once and then shared by all tests.
        FoeKind.entries.parallelStream().forEach { foeClothes(it) }
    }

    /** The corners of all items where they are drawn, as one mesh. */
    private fun outline(items: List<Item>, turned: Double) = items.flatMap { item ->
        val mesh = item.mesh
        val shape = Shape(mesh.places, mesh.normals, mesh.parts.values.flatMap { it.asList() }.toIntArray(), mesh.joints, mesh.weights)
        Outline.mask(Measure.skin(shape, item.palette).positions, shape.indices, 1.76 / 45, turned)
    }.toSet()

    @Test
    fun `every kind can be told from every other at 45 pixels`() {
        // From ahead, from the side and slantwise. Two kinds may look alike from one side but not from all three.
        val views = listOf(90.0, 0.0, 45.0)
        val seen = FoeKind.entries.associateWith { kind -> foeWithGun(kind).let { items -> views.map { outline(items, it) } } }
        val pairs = FoeKind.entries.flatMap { a -> FoeKind.entries.filter { it > a }.map { b -> Triple(a, b, views.indices.map { Outline.overlap(seen.getValue(a)[it], seen.getValue(b)[it]) }) } }
        println("Foe outlines, most alike: " + pairs.sortedByDescending { it.third.min() }.take(8).joinToString { "%s %s %s".format(it.first, it.second, it.third.joinToString("/") { s -> "%.2f".format(s) }) })
        for ((a, b, alike) in pairs) assertTrue(alike.min() < 0.90, "$a and $b overlap by $alike")
    }

    @Test
    fun `what each kind wears and carries changes his outline`() {
        val views = listOf(90.0, 0.0, 45.0)
        fun seen(items: List<Item>) = views.map { outline(items, it) }
        val plain = seen(listOf(PLAIN_MAN.posed(AT_EASE)))
        val alike = FoeKind.entries.associateWith { kind ->
            val gun = Frame(Vec3(0.14, 1.40, -0.55))
            seen(foeItems(kind, AT_EASE, gun = gun.takeIf { kind == FoeKind.DHAALWALA })).mapIndexed { i, it -> Outline.overlap(it, plain[i]) }.min()
        }
        println("Foe outlines against a plain man: " + alike.entries.joinToString { "%s %.2f".format(it.key.id, it.value) })
        // Close above what was measured, so that a lost item shows. The runner and the man with the tablet are known by how they move and what flies over them.
        val limits = listOf(0.77, 0.945, 0.96, 0.89, 0.83, 0.86, 0.53, 0.80, 0.71, 0.965, 0.845, 0.75)
        // A lantern, satchel, radio, tube, tablet, or his field glasses and map case.
        val loads = mapOf(FoeKind.PEHREDAR to 1, FoeKind.GOLABAAZ to 1, FoeKind.RADIOWALA to 1, FoeKind.TOPWALA to 1, FoeKind.DRONEWALA to 1, FoeKind.SARDAR to 2)
        assertEquals(loads, FoeKind.entries.associateWith { foeLoads(it).size }.filterValues { it > 0 })
        val gun = Frame(Vec3(0.14, 1.40, -0.55))
        for (kind in loads.keys) foeItems(kind, AT_EASE, gun = gun).let { all ->
            for (load in all.drop(1)) {
                val shown = views.maxOf { outline(all, it).size - outline(all - load, it).size }
                println("%s: %d of the 45 pixel outline are his load".format(kind.id, shown))
                assertTrue(shown >= 3, "$kind carries something that nobody sees, $shown")
            }
        }
        for ((kind, share) in alike) assertTrue(share < limits[kind.ordinal], "$kind has lost something of his own, $share")
    }

    @Test
    fun `mouth and jaw stay free of the scarf, also while he aims`() {
        for (kind in FoeKind.entries) for (garment in listOf(Garment.SCARF, Garment.SHORT_SCARF, Garment.WIDE_SCARF)) for (pose in listOf(AT_EASE, hold(kind.weapon, stand(0.0), crouch = 0.0, pitch = 0.0, bearing = AHEAD, raised = 1.0).pose)) with(garment.mesh) {
            val head = solve(pose)[Bone.HEAD]
            val moved = Measure.skin(Shape(places, normals, IntArray(0), joints, weights), posed(pose).palette).positions
            // Seen from his head as it was sculpted, where the lips part at 1.543 m.
            val top = (0 until vertices).map { BOUND[Bone.HEAD] * (head.inverse() * Vec3(moved[it * 3].toDouble(), moved[it * 3 + 1].toDouble(), moved[it * 3 + 2].toDouble())) }
                .filter { abs(it.x) < 0.045 && it.z < -0.075 }.maxOf { it.y }
            assertTrue(top < 1.530, "$kind, $garment: up to $top")
        }
    }

    @Test
    fun `no scarf comes through the cloak behind`() = with(Garment.SHORT_SCARF.mesh) {
        val cloak = Garment.CLOAK.mesh
        val pieces = listOf(cloak, Garment.RAGGED_HOOD.mesh)
        val out = (0 until vertices).map { Vec3(places[it * 3].toDouble(), places[it * 3 + 1].toDouble(), places[it * 3 + 2].toDouble()) }.filter { it.z > 0.06 && it.y < 1.44 }.filter { p ->
            // How far the cloth over it reaches, along the line from the middle of the neck.
            fun Mesh.reach() = (0 until vertices).map { Vec3(places[it * 3].toDouble(), places[it * 3 + 1].toDouble(), places[it * 3 + 2].toDouble()) }
                .filter { abs(it.y - p.y) < 0.02 && abs(kotlin.math.atan2(it.x, it.z) - kotlin.math.atan2(p.x, p.z)) < 0.15 }.maxOfOrNull { kotlin.math.hypot(it.x, it.z) } ?: 0.0
            pieces.maxOf { it.reach() } < kotlin.math.hypot(p.x, p.z) + 0.004
        }
        assertTrue(out.isEmpty(), "${out.size} corners show, first ${out.firstOrNull()}")
    }

    @Test
    fun `his trousers hang over the boots, the soldier's are gathered in above them`() {
        fun shaft(field: app.sherdil.actors.rig.tools.Field) = listOf("boot right", "boot left").map(PARTS::getValue).flatMap { boots -> (0 until boots.vertices).map { Vec3(boots.places[it * 3].toDouble(), boots.places[it * 3 + 1].toDouble(), boots.places[it * 3 + 2].toDouble()) } }
            .filter { it.y in 0.12..0.18 }.count { field.at(it) > 0 }
        assertEquals(0, shaft(WORK_TROUSERS), "the shaft of his boot shows")
        assertTrue(shaft(TROUSERS) > 50)
    }

    @Test
    fun `no cap is as wide as a plate and none has a wide brim`() {
        fun Mesh.across() = (0 until vertices).filter { places[it * 3 + 1] > 1.6 }.let { all -> (all.maxOf { places[it * 3] } - all.minOf { places[it * 3] }).toDouble() }
        val wide = listOf(Garment.WOOL_CAP, Garment.SLACK_CAP, Garment.PLAIN_HELMET).associateWith { it.mesh.across() }
        println("Headwear across in mm: " + wide.entries.joinToString { "%s %.0f".format(it.key, it.value * 1000) })
        for ((cap, width) in wide) assertTrue(width < 0.235, "$cap is $width wide")
    }

    @Test
    fun `tube and radio lie against the back`() {
        for (kind in listOf(FoeKind.TOPWALA, FoeKind.RADIOWALA)) with(foeLoads(kind).single().mesh) {
            val load = 0 until vertices
            val waistcoat = Garment.WAISTCOAT.mesh.takeIf { kind == FoeKind.TOPWALA }
            val gap = load.minOf { v -> Vec3(places[v * 3].toDouble(), places[v * 3 + 1].toDouble(), places[v * 3 + 2].toDouble()).let { p ->
                if (waistcoat == null) JACKET.at(p) else Measure.distance(waistcoat.places, waistcoat.parts.values.flatMap { it.asList() }.toIntArray(), p.array())
            } }
            println("%s: the load is %.0f mm from the back".format(kind.id, gap * 1000))
            assertTrue(gap < 0.015, "$kind: $gap")
        }
    }

    @Test
    fun `each half of a long coat lies on its own thigh and the back hangs from the hips`() {
        val pose = hold(FoeKind.PEHREDAR.weapon, stand(1.0), crouch = 1.0, pitch = 0.0, bearing = AHEAD, raised = 1.0).pose
        val solved = solve(pose)
        for (garment in listOf(Garment.COAT, Garment.TUNIC, Garment.CLOAK)) with(garment.mesh) {
            val moved = Measure.skin(Shape(places, normals, parts.values.flatMap { it.asList() }.toIntArray(), joints, weights), posed(pose).palette).positions
            fun off(v: Int, bone: Bone): Double {
                val rest = Vec3(places[v * 3].toDouble(), places[v * 3 + 1].toDouble(), places[v * 3 + 2].toDouble())
                return (solved[bone] * BOUND[bone].inverse() * rest - Vec3(moved[v * 3].toDouble(), moved[v * 3 + 1].toDouble(), moved[v * 3 + 2].toDouble())).length
            }
            val skirt = (0 until vertices).filter { places[it * 3 + 1] in 0.45f..0.72f }
            val lap = skirt.filter { places[it * 3 + 2] < -0.12 && abs(places[it * 3]) > 0.04 }.maxOfOrNull { off(it, if (places[it * 3] > 0) Bone.THIGH_R else Bone.THIGH_L) } ?: 0.0
            val rear = skirt.filter { places[it * 3 + 2] > 0.12 && abs(places[it * 3]) < 0.10 }.maxOf { off(it, Bone.PELVIS) }
            println("%s in a crouch: lap %.0f mm off the thigh, back %.0f mm off the hips".format(garment, lap * 1000, rear * 1000))
            assertTrue(lap < 0.06 && rear < 0.12, "$garment: $lap $rear")
        }
    }

    @Test
    fun `his left hand holds the shield, his right the pistol, and the shield stays out of the ground`() {
        for (crouch in listOf(0.0, 0.5, 1.0)) for (pitch in listOf(-20.0, 0.0, 15.0)) for (raised in listOf(0.6, 1.0)) {
            val held = hold(FoeKind.DHAALWALA.weapon, stand(crouch), crouch = crouch, pitch = pitch, bearing = AHEAD, raised = raised)
            val shield = shieldFrame(held.gun, 0.0)
            val frames = solve(held.pose.holdingShield(shield))
            val left = (frames[Socket.PALM_L].at - (shield * SHIELD_GRIP).at).length
            val right = (frames[Socket.PALM_R].at - solve(held.pose)[Socket.PALM_R].at).length
            val low = SHIELD.places.toList().chunked(3).minOf { (shield * Vec3(it[0].toDouble(), it[1].toDouble(), it[2].toDouble())).y }
            assertTrue(left < 0.012 && right < 1e-6 && low >= 0.0, "crouch $crouch, pitch $pitch, raised $raised: left %.0f mm, right %.0f mm, foot %.0f mm".format(left * 1000, right * 1000, low * 1000))
        }
    }

    @Test
    fun `what a fallen man carried lies on the ground or on him, and nothing goes under it`() {
        val falls = (1L..8L).map { seed -> fall(seed).let { it.at(it.seconds) } }
        var deepest = 0.0 to ""
        for (kind in FoeKind.entries) for ((name, pose, placement) in listOf(0.0, 90.0, 180.0, 270.0).map { Triple("%.0f".format(it), lying(kind, it), Placement()) } +
            falls.mapIndexed { i, it -> Triple("fall ${i + 1}", it.pose, it.placement) }) {
            val items = foeItems(kind, pose, placement, ground = 0.0)
            assertTrue(items.none { it.mesh === SHIELD })
            val plain = PLAIN_MAN.posed(pose, placement).points().minOf { it.y }
            val cloth = items[0].points()
            (plain - cloth.minOf { it.y }).let { if (it > deepest.first) deepest = it to "$kind $name" }
            // How high a fall lays him over his radio is for the fall to say.
            if (foeLoads(kind).all { it.slips } || !name.startsWith("fall")) for (load in items.drop(1)) load.points().let { all ->
                val low = all.minOf { it.y }
                assertTrue(low > -0.005, "$kind $name: its foot is $low m under the ground")
                // It lies on the ground, or its underside rests on his back or chest.
                val rests = low < 0.02 || all.any { p -> cloth.any { (it - p).length < 0.035 } }
                assertTrue(rests, "$kind $name: it hangs $low m up")
                assertTrue(all.sumOf { it.y } / all.size < 0.55, "$kind $name: it stands")
            }
        }
        // A cloak spread under his back is the deepest. The ground hides it.
        println("Clothes go at most %.0f mm deeper than a plain man, %s".format(deepest.first * 1000, deepest.second))
        assertTrue(deepest.first < 0.12, "$deepest")
    }

    @Test
    fun `his things slip off without a jump while he falls`() {
        for (kind in FoeKind.entries.filter { kind -> foeLoads(kind).any { it.slips } }) for (seed in 1L..4L) {
            val fall = fall(seed)
            var last: List<Vec3>? = null
            for (frame in 0..(fall.seconds * 60).toInt() + 2) {
                val moment = fall.at(frame / 60.0)
                val now = foeItems(kind, moment.pose, moment.placement, ground = 0.0).drop(1).map { item -> item.points().let { all -> all.reduce { a, b -> a + b } * (1.0 / all.size) } }
                last?.zip(now)?.forEach { (a, b) -> assertTrue((b - a).length * 60 < 9.0, "$kind, seed $seed: ${(b - a).length * 60} m/s at frame $frame") }
                last = now
            }
        }
    }

    @Test
    fun `nothing he wears is torn into points when he raises his hands`() {
        fun Mesh.stretch(): Double {
            val shape = Shape(places, normals, parts.values.flatMap { it.asList() }.toIntArray(), joints, weights)
            return Measure.stretch(shape, Measure.skin(shape, posed(handsUp()).palette), 0.004).high
        }
        val worn = Garment.entries.associate { it.name to it.mesh.stretch() } + FoeKind.entries.associate { it.id to foeClothes(it).stretch() }
        println("Longest edge with raised hands: " + worn.entries.joinToString { "%s %.1f".format(it.key, it.value) })
        // The armpit of any jacket opens like this. What he wears over it stays together.
        val sleeved = setOf("COAT", "TUNIC", "CLOAK", "SHOULDERS") + FoeKind.entries.map { it.id }
        for ((name, most) in worn) assertTrue(most < if (name == "machinegun") 11.0 else if (name in sleeved) 7.0 else 4.0, "$name is drawn out to $most times its length")
    }

    @Test
    fun `a foe keeps to the triangles of a dressed man and hangs on the common skeleton`() {
        println(FoeKind.entries.joinToString(prefix = "Foe triangles, clothes and loads: ") { "${it.id} ${foeClothes(it).triangles}+${foeLoads(it).sumOf { load -> load.mesh.triangles }}" })
        for (kind in FoeKind.entries) with(foeClothes(kind)) {
            assertTrue(triangles + foeLoads(kind).sumOf { it.mesh.triangles } <= 18_000, "$kind has $triangles")
            assertTrue(Surface.CAMOUFLAGE !in parts, "$kind wears the soldier's print")
            for (v in 0 until vertices) {
                assertTrue(abs((0..3).sumOf { weights[v * 4 + it].toDouble() } - 1) < 1e-3, "$kind vertex $v")
                assertTrue((0..3).all { joints[v * 4 + it] in 0 until JOINTS })
            }
        }
        assertEquals(FoeKind.entries.size, FoeKind.entries.map { foeClothes(it).places.asList() }.toSet().size)
    }

    @Test
    fun `only the shield bearer has a shield, upright before his gun, and not after he has given up`() {
        for (kind in FoeKind.entries) {
            val gun = Frame(Vec3(0.1, 1.4, -0.5), turnY(30.0) * turnX(-20.0))
            val shield = foeItems(kind, AT_EASE, gun = gun, ground = 0.0).filter { it.mesh === SHIELD }
            assertEquals(if (kind == FoeKind.DHAALWALA) 1 else 0, shield.size)
            assertTrue(foeItems(kind, AT_EASE).none { it.mesh === SHIELD })
            for (item in shield) {
                assertTrue(abs(item.palette[4]) < 1e-6 && abs(item.palette[5] - 1) < 1e-6, "it leans")
                assertTrue(SHIELD.places.toList().chunked(3).maxOf { it[2] } < 0.0, "it stands behind the gun")
            }
        }
    }
}
