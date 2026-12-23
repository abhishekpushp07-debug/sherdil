package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.actors.rig.Bone.*
import app.sherdil.rules.Body
import app.sherdil.rules.Foe
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import java.nio.FloatBuffer

/**
 * Project the same palette that skins the soldier onto a plane facing the dusk sun.
 * The ground samples that plane at its own height so the silhouette bends over the
 * incline. One single-channel upload per new pose, no second scene draw.
 */
internal class PatrolShadow(halfSize: Boolean = false) {
    companion object {
        const val WIDTH = 128
        const val HEIGHT = 112
        private const val SCALE = 32.0
        private val bind = solve(BIND)
    }

    private class Point(val offset: Int, val rest: Vec3, private val spineWeight: Double = 0.0) {
        constructor(bone: Bone) : this(bone.joint * JOINT_FLOATS, bind[bone].at)
        constructor(socket: Socket) : this(socket.bone.joint * JOINT_FLOATS, bind[socket].at)
        var u = 0.0
        var v = 0.0
        var blur = 0.0

        private fun axis(p: FloatBuffer, i: Int, at: Vec3) =
            p[i] * at.x + p[i+4] * at.y + p[i+8] * at.z + p[i+12]

        private fun coordinate(p: FloatBuffer, i: Int, at: Vec3): Double {
            val value = axis(p, offset + i, at)
            if (spineWeight == 0.0) return value
            return value + spineWeight * (axis(p, SPINE.joint * JOINT_FLOATS + i, at) - value)
        }

        fun project(p: FloatBuffer, x: Double, y: Double, z: Double, at: Vec3 = rest) {
            val dx = coordinate(p, 0, at) - x
            val dy = coordinate(p, 1, at) - y
            val dz = coordinate(p, 2, at) - z
            // Orthonormal axes perpendicular to (-.88, .43, -.20). Match valley.mat.
            u = 46 + SCALE * (.419454 * dx + .902757 * dy + .095330 * dz)
            v = 56 + SCALE * (-.221621 * dx + .975133 * dz)
            blur = SCALE * (.018 + .033 * dy.coerceIn(0.0, 2.0))
        }
    }

    private class Segment(val a: Point, val b: Point, val radius: Double)
    private val resolution = if (halfSize) .5 else 1.0
    private val width = (WIDTH * resolution).toInt()
    private val height = (HEIGHT * resolution).toInt()
    private val pixels = ByteArray(width * height)
    private val joints = mutableMapOf<Bone, Point>()
    private val sockets = mutableMapOf<Socket, Point>()
    private fun at(bone: Bone) = joints.getOrPut(bone) { Point(bone) }
    private fun at(socket: Socket) = sockets.getOrPut(socket) { Point(socket) }
    private val body = arrayOf(
        Segment(at(PELVIS), at(SPINE), .151),
        Segment(at(SPINE), at(CHEST), .175),
        Segment(at(CHEST), at(Socket.BACK), .164),
        Segment(at(UPPER_ARM_L), at(UPPER_ARM_R), .104),
        Segment(at(CHEST), at(NECK), .095),
        Segment(at(HEAD), at(Socket.HEAD), .136),
        Segment(at(UPPER_ARM_L), at(FOREARM_L), .077),
        Segment(at(UPPER_ARM_R), at(FOREARM_R), .077),
        Segment(at(FOREARM_L), at(Socket.PALM_L), .062),
        Segment(at(FOREARM_R), at(Socket.PALM_R), .062),
        Segment(at(THIGH_L), at(SHIN_L), .097),
        Segment(at(THIGH_R), at(SHIN_R), .097),
        Segment(at(SHIN_L), at(FOOT_L), .076),
        Segment(at(SHIN_R), at(FOOT_R), .076),
        Segment(at(Socket.HEEL_L), at(Socket.TOE_L), .069),
        Segment(at(Socket.HEEL_R), at(Socket.TOE_R), .069)
    )
    private val points = (joints.values + sockets.values).toTypedArray()
    // Match the chest/spine blend in FieldPack. Each level adds to the same silhouette.
    private fun kit(x: Double, y: Double, z: Double) = Point(CHEST.joint * JOINT_FLOATS,
        Vec3(x, y, z), .32 * smooth(1.31, 1.03, y))
    private val pack = arrayOf(
        Segment(kit(-.061, 1.331, .190), kit(.061, 1.331, .190), .087),
        Segment(kit(-.061, 1.171, .190), kit(.061, 1.171, .190), .093),
        Segment(kit(-.165, 1.120, .207), kit(-.165, 1.250, .207), .049),
        Segment(kit(.165, 1.120, .207), kit(.165, 1.250, .207), .049),
        Segment(kit(-.164, 1.027, .204), kit(.164, 1.027, .204), .071)
    )
    private val packEnd = intArrayOf(0, 2, 4, 5)
    private val grip = Point(PALETTE_FLOATS, Vec3.ZERO)
    private val stock = Point(PALETTE_FLOATS, Vec3.ZERO)
    private val tip = Point(PALETTE_FLOATS, Vec3.ZERO)

    /** Result is borrowed until the next draw. Never advance the walker here. */
    fun draw(world: World, pose: PatrolPose) =
        cast(world, pose, world.soldier, world.soldier.pack, world.soldier.gun?.weapon)

    fun drawGuard(world: World, pose: PatrolPose, foe: Foe) =
        cast(world, pose, foe, 0, foe.kind.weapon)

    private fun cast(world: World, pose: PatrolPose, man: Body, level: Int, weapon: Weapon?): ByteArray {
        pixels.fill(0)
        // No horizontal shadow receiver between the courtyard and the roof.
        if (man.raised != 0.0 && man.raised != 3.0) return pixels
        val p = pose.matrices(world)
        val x = man.pos.x
        val z = man.pos.y
        val y = snowHeight(z) + man.raised
        for (point in points) point.project(p, x, y, z)
        for (part in body) stroke(part.a, part.b, part.radius)
        for (i in 0 until packEnd[level]) {
            val part = pack[i]
            part.a.project(p, x, y, z)
            part.b.project(p, x, y, z)
            stroke(part.a, part.b, part.radius)
        }
        weapon?.let {
            val gun = SOCKETS.getValue(it)
            grip.project(p, x, y, z)
            gun.butt?.let { butt ->
                stock.project(p, x, y, z, butt)
                stroke(stock, grip, .057)
            }
            tip.project(p, x, y, z, gun.muzzle)
            stroke(grip, tip, .039)
        }
        return pixels
    }

    // Evaluate squared distance only inside each limb's rectangle. Take the union
    // so overlapping hands, sleeves and rifle never make a double-dark patch.
    private fun stroke(a: Point, b: Point, radius: Double) {
        val u0 = a.u * resolution
        val v0 = a.v * resolution
        val u1 = b.u * resolution
        val v1 = b.v * resolution
        val du = u1 - u0
        val dv = v1 - v0
        val invLength2 = 1.0 / maxOf(du * du + dv * dv, .0001)
        val blur = .5 * (a.blur + b.blur)
        val outer = (radius * SCALE + blur) * resolution
        val inner = maxOf(0.0, radius * SCALE - blur) * resolution
        val invEdge = 1.0 / (outer * outer - inner * inner)
        // Reserve the outermost texels for clamp-to-edge.
        val left = maxOf(1, (minOf(u0, u1) - outer).toInt())
        val right = minOf(width - 2, (maxOf(u0, u1) + outer).toInt())
        val top = maxOf(1, (minOf(v0, v1) - outer).toInt())
        val bottom = minOf(height - 2, (maxOf(v0, v1) + outer).toInt())
        for (row in top..bottom) {
            val y = row + .5 - v0
            for (column in left..right) {
                val x = column + .5 - u0
                val t = ((x * du + y * dv) * invLength2).coerceIn(0.0, 1.0)
                val dx = x - du * t
                val dy = y - dv * t
                val f = (outer * outer - dx * dx - dy * dy) * invEdge
                if (f <= 0) continue
                val coverage = if (f >= 1) 255 else (255 * f * f * (3 - 2 * f)).toInt()
                val i = row * width + column
                if (coverage > (pixels[i].toInt() and 255)) pixels[i] = coverage.toByte()
            }
        }
    }
}
