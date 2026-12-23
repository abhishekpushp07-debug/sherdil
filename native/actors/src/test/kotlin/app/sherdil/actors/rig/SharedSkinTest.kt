package app.sherdil.actors.rig

import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.SOLDIER
import app.sherdil.actors.rig.tools.foeItems
import app.sherdil.actors.rig.tools.posed
import app.sherdil.rules.FoeKind
import java.util.stream.IntStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

/** Two men of one kind are one mesh and two palettes. The mesh is what a renderer puts into its vertex buffers once. */
class SharedSkinTest {
    private val dressers = mapOf<String, (Pose, Placement) -> List<Item>>(
        "soldier" to { pose, placement -> SOLDIER.posed(pose, placement) },
        "foe" to { pose, placement -> foeItems(FoeKind.BANDOOKCHI, pose, placement) },
    )

    private val arm = generateSequence(listOf(Bone.UPPER_ARM_L)) { some -> Bone.entries.filter { it.parent in some }.ifEmpty { null } }.flatten().toSet()
    private val armJoints = arm.map { it.joint } + Helper.entries.filter { it.at in arm }.map { it.joint }

    private fun List<Item>.palettes() = map { it.palette.toList() }
    private fun List<Item>.arrays() = map { it.mesh }.flatMap { listOf(it.places, it.normals, it.uvs, it.colours, it.joints, it.weights) + it.parts.values }
    private fun List<Item>.contents() = arrays().map { if (it is FloatArray) it.contentHashCode() else (it as IntArray).contentHashCode() }

    @Test
    fun `moving the second man's arm changes his palette alone and no vertex of the mesh they share`() {
        for ((name, dress) in dressers) {
            val one = AT_EASE.copy()
            val two = one.copy()
            val (here, there) = Placement(Vec3(1.0, 0.0, 0.0)) to Placement(Vec3(3.0, 0.0, 2.0), 1.0)
            val first = dress(one, here)
            val second = dress(two, there)
            val (firstWas, secondWas) = first.palettes() to second.palettes()
            val mesh = first.contents()

            two[Bone.UPPER_ARM_L] = turnX(80.0) * two[Bone.UPPER_ARM_L]
            two[Bone.FOREARM_L] = turnX(60.0) * two[Bone.FOREARM_L]
            val moved = dress(two, there)

            assertEquals(firstWas, first.palettes(), "$name: the first man moves too")
            assertEquals(firstWas, dress(one, here).palettes(), "$name: the first man's pose has changed")
            for ((was, now) in secondWas.zip(moved.palettes())) {
                val changed = (0 until JOINTS).filter { joint -> (0 until JOINT_FLOATS).any { was[joint * JOINT_FLOATS + it] != now[joint * JOINT_FLOATS + it] } }
                assertEquals(armJoints.sorted(), changed, "$name: the joints that moved")
            }
            assertTrue(firstWas.zip(secondWas).all { (a, b) -> a != b }, "$name: both stand in one place")

            for (other in listOf(second, moved)) for ((a, b) in first.arrays().zip(other.arrays())) assertSame(a, b, "$name: a second copy of the mesh")
            assertEquals(mesh, first.contents(), "$name: posing wrote into the mesh")
        }
    }

    @Test
    fun `many men posed at once each get their own palette`() {
        fun man(i: Int) = foeItems(FoeKind.BANDOOKCHI, AT_EASE.copy().also { it[Bone.UPPER_ARM_L] = turnX(i.toDouble()) * it[Bone.UPPER_ARM_L] }, Placement(Vec3(i.toDouble(), 0.0, 0.0))).palettes()
        val alone = List(400) { man(it) }
        val together = IntStream.range(0, 400).parallel().mapToObj { man(it) }.toList()
        assertEquals(alone, together)
        assertEquals(400, alone.toSet().size)
    }
}
