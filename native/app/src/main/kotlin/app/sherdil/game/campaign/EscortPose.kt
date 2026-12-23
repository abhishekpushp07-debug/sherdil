package app.sherdil.game.campaign

import app.sherdil.game.expedition.Batch
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Build on the asset worker. Zero is the rest pose, frames 1 through 12 loop. */
internal fun escortPose(kind: Feature, frame: Int): Batch {
    require(frame in 0..STRIDE_FRAMES)
    if (frame == 0) return requireNotNull(routeProp(kind))
    val phase = (frame - 1).toDouble() / STRIDE_FRAMES
    if (kind == Feature.MULE) return muleMesh(phase)
    val variant = kind.ordinal - Feature.FAMILY.ordinal
    require(variant in 0..5)
    return villagerMesh(variant, phase)
}

internal class EscortClip(val batch: Batch, val first: IntArray) {
    fun start(frame: Int) = first[frame]
    fun length(frame: Int) = first[frame + 1] - first[frame]
}

/** Pack all poses for one actor into one vertex and one index buffer. Per-frame work
 * is just selecting triangles. Reuse scratch storage across the six outfits. */
internal fun escortClips(operation: Int): Map<Feature, EscortClip> {
    if (operation !in 2..3) return emptyMap()
    val packer = ClipBuilder()
    val result = mutableMapOf<Feature, EscortClip>()
    if (operation == 3) result[Feature.MULE] = packer.pack(Feature.MULE)
    else for (index in Feature.FAMILY.ordinal..Feature.FAMILY_F.ordinal) {
        val kind = Feature.entries[index]
        result[kind] = packer.pack(kind)
    }
    return result
}

private class ClipBuilder {
    private val order = ByteOrder.nativeOrder()
    private val points = ByteBuffer.allocate(65535 * 20).order(order)
    private val faces = ByteBuffer.allocate((STRIDE_FRAMES + 1) * 15000 * 2).order(order)
    private val offsets = IntArray(131072)
    private val remap = IntArray(15000)

    fun pack(kind: Feature): EscortClip {
        points.clear()
        faces.clear()
        offsets.fill(-1)
        val first = IntArray(STRIDE_FRAMES + 2)
        val lo = FloatArray(3) { Float.POSITIVE_INFINITY }
        val hi = FloatArray(3) { Float.NEGATIVE_INFINITY }
        for (frame in 0..STRIDE_FRAMES) {
            val pose = escortPose(kind, frame)
            for (axis in 0..2) {
                lo[axis] = minOf(lo[axis], pose.bounds[axis] - pose.bounds[axis + 3])
                hi[axis] = maxOf(hi[axis], pose.bounds[axis] + pose.bounds[axis + 3])
            }
            val verts = pose.vertices.duplicate().order(order)
            val indices = pose.indices.duplicate().order(order)
            for (i in 0 until pose.count) remap[i] = vertex(verts)
            repeat(pose.indexCount) { faces.putShort(remap[indices.short.toInt() and 65535].toShort()) }
            first[frame + 1] = faces.position() / 2
        }
        val bounds = FloatArray(6)
        for (axis in 0..2) {
            bounds[axis] = (lo[axis] + hi[axis]) * .5f
            bounds[axis + 3] = (hi[axis] - lo[axis]) * .5f
        }
        return EscortClip(Batch(bounds, points.position() / 20, first.last(), finish(points), finish(faces)), first)
    }

    private fun finish(source: ByteBuffer): ByteBuffer {
        source.flip()
        return ByteBuffer.allocateDirect(source.remaining()).order(order).also { it.put(source).flip() }
    }

    // Match all 20 bytes, including the colour and material tag. Two faces can
    // share a seam without sharing colour. Offsets, including zero, are in bytes.
    private fun vertex(src: ByteBuffer): Int {
        val xy = src.long
        val zAndTint = src.long
        val uv = src.int
        val key = (xy xor (xy ushr 32)).toInt() * 31 + (zAndTint xor (zAndTint ushr 32)).toInt() + uv
        val mask = offsets.lastIndex
        var index = (key * -1640531527) ushr 15
        while (true) {
            val offset = offsets[index]
            if (offset < 0) {
                val start = points.position()
                check(points.remaining() >= 20) { "Escort geometry exceeds the 16-bit index range" }
                offsets[index] = start
                points.putLong(xy).putLong(zAndTint).putInt(uv)
                return start / 20
            }
            if (points.getLong(offset) == xy && points.getLong(offset + 8) == zAndTint &&
                points.getInt(offset + 16) == uv) return offset / 20
            index = (index + 1) and mask
        }
    }
}
