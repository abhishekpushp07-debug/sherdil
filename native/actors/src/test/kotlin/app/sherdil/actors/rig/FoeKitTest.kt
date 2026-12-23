package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.SHIELD
import app.sherdil.actors.rig.tools.foeClothes
import app.sherdil.actors.rig.tools.foeItems
import app.sherdil.actors.rig.tools.foeWithGun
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
    fun `a foe keeps to the triangles of a dressed man and hangs on the common skeleton`() {
        println(FoeKind.entries.joinToString(prefix = "Foe triangles: ") { "${it.id} ${foeClothes(it).triangles}" })
        for (kind in FoeKind.entries) with(foeClothes(kind)) {
            assertTrue(triangles <= 18_000, "$kind has $triangles")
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
            val shield = foeItems(kind, AT_EASE, gun = gun).filter { it.mesh === SHIELD }
            assertEquals(if (kind == FoeKind.DHAALWALA) 1 else 0, shield.size)
            assertEquals(1, foeItems(kind, AT_EASE).size)
            for (item in shield) {
                assertTrue(abs(item.palette[4]) < 1e-6 && abs(item.palette[5] - 1) < 1e-6, "it leans")
                assertTrue(SHIELD.places.toList().chunked(3).maxOf { it[2] } < 0.0, "it stands behind the gun")
            }
        }
    }
}
