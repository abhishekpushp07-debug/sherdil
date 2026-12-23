package app.sherdil.game.night

import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.Night
import app.sherdil.rules.fingerprint
import java.io.DataOutputStream
import kotlin.math.asin
import org.junit.Assert.assertEquals

/** A read-only capture of the same world, joint palette and visible batch IDs as the Android frame. */
internal class NightRouteRecorder(
    private val patrol: PatrolStart,
    private val weaponUniforms: DataOutputStream? = null,
    private val dressing: DataOutputStream? = null,
) {
    private val shade = PatrolShadow()
    private val matrix = FloatArray(16)

    /** NightApproach header, followed by a counted list of signed 64-bit visible batch keys. */
    fun write(out: DataOutputStream, lens: ChaseCamera, index: Int, climbing: Boolean = false,
              armoury: Boolean = false) {
        val world = patrol.session.world
        val man = world.soldier
        val before = world.fingerprint()
        val visible = world.foes.filter { it.hp > 0 && it.id in world.visible }
        out.writeInt(index)
        for (value in doubleArrayOf(lens.eyeX, lens.eyeY, lens.eyeZ, lens.yawDegrees,
            Math.toDegrees(asin(lens.forwardY)), man.pos.x, man.pos.y)) out.writeFloat(value.toFloat())
        out.writeInt(visible.size + 1 + patrol.falls.bodies.size)
        if (climbing) out.writeFloat(man.raised.toFloat())
        val door = patrol.session.armouryLeaf
        if (armoury) {
            // Use the Android matrix, including the anchored translation.
            door.writeMatrix(matrix)
            matrix.forEach(out::writeFloat)
        }
        val keys = buildList {
            for (id in -3L..-1L) if (lens.showPiece(id, world)) add(id)
            for (piece in world.cover) {
                if (piece.id != ARMOURY_DOOR && lens.showPiece(piece.id, world)) add(piece.id)
                if (piece.id == ARMOURY_DOOR && door.shown(lens, world)) add(piece.id)
            }
            if (armoury && door.radians != 0.0 && door.shown(lens, world)) add(ARMOURY_DOOR)
            for (item in world.items) add(10_000L + item.id)
        }
        out.writeInt(keys.size)
        keys.forEach(out::writeLong)
        val shadow = shade.draw(world, patrol.pose(man.id))
        if (climbing) {
            val ink = shadow.any { it != 0.toByte() }
            assertEquals("Shadow receiver at frame $index", man.raised == 0.0 || Night.of(world).floor == Floor.ROOF, ink)
        }
        out.write(shadow)
        fun actor(id: Long, gun: String) {
            out.writeUTF(gun)
            val rig = patrol.pose(id)
            val bones = rig.matrices(world)
            while (bones.hasRemaining()) out.writeFloat(bones.get())
            if (id == man.id && dressing != null) {
                val opacity = rig.dressingOpacity
                val length = rig.dressingLength
                require(opacity in 0f..1f && length in 0f..1f)
                dressing.writeFloat(opacity)
                dressing.writeFloat(length)
            }
            // This sidecar has one record per main trace frame, for the player only.
            if (id == man.id && weaponUniforms != null) {
                val box = rig.magazineDelta
                val action = rig.mechanism
                repeat(16) { weaponUniforms.writeFloat(box?.get(it) ?: 0f) }
                repeat(4) { weaponUniforms.writeFloat(action?.get(it) ?: 0f) }
            }
        }
        // Keep bare weapon records compatible with earlier route captures.
        val kit = if (man.pack == 0) "" else "+${man.pack}"
        actor(man.id, requireNotNull(man.gun).weapon.id + kit)
        for (foe in visible) actor(foe.id, foe.kind.weapon.id)
        for (down in patrol.falls.bodies) {
            out.writeUTF(down.foe.kind.weapon.id)
            val bones = down.rig.matrices(world)
            while (bones.hasRemaining()) out.writeFloat(bones.get())
        }
        assertEquals(before, world.fingerprint())
    }
}
