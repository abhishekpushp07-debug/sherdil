package app.sherdil.save

import java.util.zip.CRC32

/**
 * The outside of every saved file: magic, format, both lengths, header, payload and a checksum of all that.
 * This layout is the same in every format for ever, so an old game can tell a newer file from a damaged one.
 */
internal class Envelope(val format: Int, val header: ByteArray, val payload: ByteArray) {
    fun seal(magic: Int): ByteArray = with(SaveWriter()) {
        int(magic)
        int(format)
        int(header.size)
        int(payload.size)
        raw(header)
        raw(payload)
        int(checksum(done()))
        done()
    }.also { check(it.size <= Records.MAX_BYTES) { "The record is too large to be read again" } }

    companion object {
        /** Four whole numbers before and the checksum after. It is a Long, so no sum of lengths overflows. */
        private const val OUTSIDE = 20L

        fun open(magic: Int, bytes: ByteArray): Envelope {
            require(bytes.size <= Records.MAX_BYTES) { "The record is too large" }
            val from = SaveReader(bytes)
            require(from.int() == magic) { "This is another kind of file" }
            val format = from.int()
            val header = from.int()
            val payload = from.int()
            // Neither length may claim memory before the bytes are known to be there.
            require(header >= 0 && payload >= 0 && OUTSIDE + header + payload == bytes.size.toLong()) { "The lengths do not match the file" }
            val envelope = Envelope(format, from.raw(header), from.raw(payload))
            // The format comes from the same bytes, so nobody may believe it before this.
            require(from.int() == checksum(bytes, bytes.size - Int.SIZE_BYTES)) { "The checksum does not match" }
            return envelope
        }

        private fun checksum(bytes: ByteArray, size: Int = bytes.size) = CRC32().also { it.update(bytes, 0, size) }.value.toInt()
    }
}
