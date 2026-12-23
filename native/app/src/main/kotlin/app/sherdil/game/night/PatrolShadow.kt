package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.actors.rig.Bone.*
import app.sherdil.rules.World
import java.nio.FloatBuffer

/**
 * Project the same palette that skins the soldier onto a plane facing the dusk sun.
 * The ground samples that plane at its own height so the silhouette bends over the
 * incline. One single-channel upload per new pose, no second scene draw.
 */
internal class PatrolShadow {
    companion object {
        const val WIDTH = 128
        const val HEIGHT = 112
        private const val SCALE = 32.0
        private val bind = solve(BIND)
    }

    private class Point(val offset: Int, val rest: Vec3) {
        constructor(bone: Bone) : this(bone.joint * JOINT_FLOATS, bind[bone].at)
        constructor(socket: Socket) : this(socket.bone.joint * JOINT_FLOATS, bind[socket].at)
        var u = 0.0
        var v = 0.0
        var blur = 0.0

        private fun axis(p: FloatBuffer, i: Int, at: Vec3) =
            p[i] * at.x + p[i+4] * at.y + p[i+8] * at.z + p[i+12]

        fun project(p: FloatBuffer, x: Double, y: Double, z: Double, at: Vec3 = rest) {
            val dx = axis(p, offset, at) - x
            val dy = axis(p, offset + 1, at) - y
            val dz = axis(p, offset + 2, at) - z
            // Orthonormal axes perpendicular to (-.88, .43, -.20). Match valley.mat.
            u = 46 + SCALE * (.419454 * dx + .902757 * dy + .095330 * dz)
            v = 56 + SCALE * (-.221621 * dx + .975133 * dz)
            blur = SCALE * (.018 + .033 * dy.coerceIn(0.0, 2.0))
        }
    }

    private class Segment(val a: Point, val b: Point, val radius: Double)
    private val pixels = ByteArray(WIDTH * HEIGHT)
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
    private val grip = Point(PALETTE_FLOATS, Vec3.ZERO)
    private val stock = Point(PALETTE_FLOATS, Vec3.ZERO)
    private val tip = Point(PALETTE_FLOATS, Vec3.ZERO)

    /** Result is borrowed until the next draw. Never advance the walker here. */
    fun draw(world: World, pose: PatrolPose): ByteArray {
        pixels.fill(0)
        val man = world.soldier
        // No horizontal shadow receiver between the courtyard and the roof.
        if (man.raised != 0.0 && man.raised != 3.0) return pixels
        val p = pose.matrices(world)
        val x = man.pos.x
        val z = man.pos.y
        val y = snowHeight(z) + man.raised
        for (point in points) point.project(p, x, y, z)
        for (part in body) stroke(part.a, part.b, part.radius)
        man.gun?.let {
            val gun = SOCKETS.getValue(it.weapon)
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
        val du = b.u - a.u
        val dv = b.v - a.v
        val invLength2 = 1.0 / maxOf(du * du + dv * dv, .0001)
        val blur = .5 * (a.blur + b.blur)
        val outer = radius * SCALE + blur
        val inner = maxOf(0.0, radius * SCALE - blur)
        val invEdge = 1.0 / (outer * outer - inner * inner)
        // Reserve the outermost texels for clamp-to-edge.
        val left = maxOf(1, (minOf(a.u, b.u) - outer).toInt())
        val right = minOf(WIDTH - 2, (maxOf(a.u, b.u) + outer).toInt())
        val top = maxOf(1, (minOf(a.v, b.v) - outer).toInt())
        val bottom = minOf(HEIGHT - 2, (maxOf(a.v, b.v) + outer).toInt())
        for (row in top..bottom) {
            val y = row + .5 - a.v
            for (column in left..right) {
                val x = column + .5 - a.u
                val t = ((x * du + y * dv) * invLength2).coerceIn(0.0, 1.0)
                val dx = x - du * t
                val dy = y - dv * t
                val f = (outer * outer - dx * dx - dy * dy) * invEdge
                if (f <= 0) continue
                val coverage = if (f >= 1) 255 else (255 * f * f * (3 - 2 * f)).toInt()
                val i = row * WIDTH + column
                if (coverage > (pixels[i].toInt() and 255)) pixels[i] = coverage.toByte()
            }
        }
    }
}
