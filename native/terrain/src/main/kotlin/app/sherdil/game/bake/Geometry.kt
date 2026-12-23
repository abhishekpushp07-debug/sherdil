package app.sherdil.game.bake

import java.nio.ByteBuffer
import java.nio.ByteOrder

/** A build-time batch. The phone uploads the interleaved bytes directly to Filament. */
internal class Geometry(private val layer: Int) {
    private val vertices = ByteBuffer.allocate(65535 * 20).order(ByteOrder.LITTLE_ENDIAN)
    private val indices = ByteBuffer.allocate(65535 * 12).order(ByteOrder.LITTLE_ENDIAN)
    val size get() = vertices.position() / 20

    fun vertex(x: Float, y: Float, z: Float, rgb: Int, u: Float = 0f, v: Float = 0f): Int {
        require(u in 0f..1f && v in 0f..1f)
        require(x.isFinite() && y.isFinite() && z.isFinite() && size < 65535)
        val id = size
        vertices.putFloat(x).putFloat(y).putFloat(z)
        vertices.put((rgb shr 16).toByte()).put((rgb shr 8).toByte()).put(rgb.toByte()).put(layer.toByte())
        vertices.putShort((u * 65535f + 0.5f).toInt().toShort()).putShort((v * 65535f + 0.5f).toInt().toShort())
        return id
    }

    fun face(a: Int, b: Int, c: Int) {
        require(a in 0 until size && b in 0 until size && c in 0 until size)
        require(a != b && b != c && c != a)
        indices.putShort(a.toShort()).putShort(b.toShort()).putShort(c.toShort())
    }

    fun faces(source: ShortArray) {
        for (i in source.indices step 3) {
            face(source[i].toInt() and 65535, source[i + 1].toInt() and 65535, source[i + 2].toInt() and 65535)
        }
    }

    /** Filament Box order is centre XYZ followed by half extents. A centimetre covers rounding. */
    fun bounds(): FloatArray {
        require(size > 0)
        val box = FloatArray(6)
        for (axis in 0..2) {
            var low = Float.POSITIVE_INFINITY
            var high = Float.NEGATIVE_INFINITY
            for (i in 0 until size) {
                val p = vertices.getFloat(i * 20 + axis * 4)
                low = minOf(low, p)
                high = maxOf(high, p)
            }
            box[axis] = (low + high) * .5f
            box[axis + 3] = (high - low) * .5f + .01f
        }
        return box
    }

    fun encode(): ByteArray {
        require(indices.position() > 0)
        return ByteBuffer.allocate(8 + vertices.position() + indices.position()).order(ByteOrder.LITTLE_ENDIAN)
            .putInt(size).putInt(indices.position() / 2)
            .put(vertices.array(), 0, vertices.position()).put(indices.array(), 0, indices.position()).array()
    }
}
