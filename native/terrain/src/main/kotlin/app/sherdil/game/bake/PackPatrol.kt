package app.sherdil.game.bake

import app.sherdil.actors.hold.tools.blockGun
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.JOINTS
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.Mesh
import app.sherdil.actors.rig.tools.SOLDIER
import app.sherdil.rules.Weapon
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.pow
import kotlin.math.roundToInt

private const val STRIDE = 28
private val SENTRY_DYE = intArrayOf(50, 42, 40)

/** Host only. Sculpt once, then fit the patrol and optional opposing uniform to the same rig. */
fun main(args: Array<String>) {
    val includeWeapon = args.lastOrNull() != "--body-only"
    val paths = if (includeWeapon) args.toList() else args.dropLast(1)
    require(paths.size in 1..2)
    val uniforms = listOf(Weapon.INSAS, Weapon.AK)
    paths.forEachIndexed { i, path ->
        val file = File(path)
        file.parentFile?.mkdirs()
        val bytes = packPatrol(SOLDIER, uniforms[i], includeWeapon)
        file.writeBytes(bytes)
        println("Packed " + file.name + " with " + (JOINTS + 1) + " joints and " + bytes.size + " bytes")
    }
}

/** An empty body selects just the weapon. All variants share one palette and vertex format. */
internal fun packPatrol(body: List<Mesh>, weapon: Weapon, includeWeapon: Boolean = true, kit: Boolean = false, webbing: Mesh? = null, carrier: Mesh? = null): ByteArray {
    require((body.isNotEmpty() || includeWeapon) && JOINTS < 256)
    val magazine = mutableListOf<Item>()
    val action = mutableListOf<Item>()
    val loose = if (includeWeapon) patrolRounds(weapon) else emptyList()
    val rifle = when {
        !includeWeapon -> emptyList()
        weapon == Weapon.INSAS -> patrolRifle(magazine)
        weapon == Weapon.AK -> patrolGuardRifle(magazine)
        weapon == Weapon.PISTOL -> patrolPistol(magazine)
        weapon == Weapon.SHOTGUN -> patrolShotgun()
        weapon == Weapon.SNIPER || weapon == Weapon.LMG -> patrolActionGun(weapon, action)
        else -> blockGun(weapon, Frame(Vec3.ZERO))
    }
    val triangles = body.sumOf { it.triangles } + (rifle + magazine + action + loose).sumOf { it.mesh.triangles } +
        (webbing?.triangles ?: 0) + (carrier?.triangles ?: 0)
    val vertices = ByteBuffer.allocate(STRIDE * minOf(65535, triangles * 3)).order(ByteOrder.LITTLE_ENDIAN)
    val indices = ByteBuffer.allocate(triangles * 6).order(ByteOrder.LITTLE_ENDIAN)

    // Share vertices within each material. Seams can have different prints even where positions meet.
    fun append(mesh: Mesh, rigid: FloatArray? = null, role: Int = if (kit) 192 else 255) {
        for ((surface, corners) in mesh.parts) {
            val ids = IntArray(mesh.vertices) { -1 }
            for (i in corners) {
                if (ids[i] == -1) {
                    val next = vertices.position() / STRIDE
                    require(next < 65534)
                    ids[i] = next
                    val p = mesh.places.vector(i, rigid, 1f)
                    val n = mesh.normals.vector(i, rigid, 0f)
                    vertices.putFloat(p.x.toFloat()).putFloat(p.y.toFloat()).putFloat(p.z.toFloat())
                    vertices.shade(mesh, i, surface, n, rigid == null && weapon == Weapon.AK)
                    if (rigid == null) {
                        // The jacket shader must not print its braces on top of worn gear.
                        vertices.put(role.toByte())
                        vertices.skin(mesh, i * 4)
                    } else {
                        // Each rifle part is already in grip space. At runtime joint JOINTS is
                        // placement.frame * hold.gun, with no body inverse-bind transform.
                        vertices.put(role.toByte())
                        vertices.putInt(JOINTS)
                        vertices.putShort((-1).toShort()).putShort(0).putShort(0).putShort(0)
                    }
                }
                indices.putShort(ids[i].toShort())
            }
        }
    }
    for (mesh in body) append(mesh, role = if (webbing != null) 240 else if (kit) 192 else 255)
    if (webbing != null) append(webbing, role = 208)
    if (carrier != null) append(carrier, role = 176)
    for (part in rifle) append(part.mesh, part.palette, 128)
    for (part in magazine) append(part.mesh, part.palette, 120)
    for (part in action) append(part.mesh, part.palette, 124)
    for (part in loose) append(part.mesh, part.palette, 112)
    val result = ByteArrayOutputStream(16 + vertices.position() + indices.position())
    DataOutputStream(result).use { out ->
        out.writeInt(0x53444131)
        out.writeInt(JOINTS + 1)
        out.writeInt(vertices.position() / STRIDE)
        out.writeInt(indices.position() / 2)
        out.write(vertices.array(), 0, vertices.position())
        out.write(indices.array(), 0, indices.position())
    }
    return result.toByteArray()
}

// Preserve the sculptor's bind-space coordinates. Only the rigid rifle parts have local transforms.
private fun FloatArray.vector(i: Int, m: FloatArray?, w: Float): Vec3 {
    val j = 3 * i
    fun axis(k: Int) = if (m == null) this[j + k].toDouble() else
        (m[k] * this[j] + m[4 + k] * this[j + 1] + m[8 + k] * this[j + 2] + m[12 + k] * w).toDouble()
    return Vec3(axis(0), axis(1), axis(2))
}

private fun ByteBuffer.skin(mesh: Mesh, base: Int) {
    var sum = 0.0
    for (k in base until base + 4) {
        val joint = mesh.joints[k]
        val weight = mesh.weights[k]
        require(joint in 0 until JOINTS && weight in 0f..1f)
        put(joint.toByte())
        sum += weight
    }
    require(sum > 0.0)
    // Quantise cumulative boundaries. Even at elbows with four influences, the sum is exactly 65535.
    var cumulative = 0.0
    var previous = 0
    for (k in base until base + 4) {
        cumulative += mesh.weights[k]
        val end = (65535 * cumulative / sum).roundToInt()
        putShort((end - previous).toShort())
        previous = end
    }
}

private fun ByteBuffer.shade(mesh: Mesh, i: Int, surface: Surface, n: Vec3, foe: Boolean) {
    // The sculptor already darkens seams, creases and contact between layers of clothing.
    // Apply the printed cloth in metre UVs, then a cool sky fill and warm light from the west.
    val print = surface.colour(mesh.uvs[2 * i].toDouble(), mesh.uvs[2 * i + 1].toDouble())
    val sun = maxOf(0.0, -.76 * n.x + .60 * n.y - .24 * n.z)
    val sky = .72 + .30 * n.y
    val uniform = surface == Surface.CAMOUFLAGE
    val green = if (uniform && !foe) 1.22 else 1.0
    val earth = if (uniform && foe) 1.75 else 1.0
    // The jacket and trousers disappear against the dusk yard. Keep the lighter
    // helmet cover, rigidly skinned to HEAD, above a darker earth print.
    val darkCloth = uniform && foe && mesh.joints[4 * i] != Bone.HEAD.ordinal
    fun channel(k: Int, scale: Double) {
        val c = (mesh.colours[3 * i + k] * scale).coerceIn(0.0, 1.0)
        val srgb = if (c <= .0031308) 12.92 * c else 1.055 * c.pow(1.0 / 2.4) - .055
        val code = (srgb * 255).roundToInt()
        put((if (darkCloth) (code * SENTRY_DYE[k] + 50) / 100 else code).toByte())
    }
    channel(0, print.x * earth * (.93 * sky + 1.12 * sun))
    channel(1, print.y * green * (sky + .97 * sun))
    channel(2, print.z * (1.13 * sky + .72 * sun))
}
