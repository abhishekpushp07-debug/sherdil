package app.sherdil.save

import java.util.zip.CRC32

/**
 * The outside of every saved file: magic, format, both lengths, header, payload and a checksum of all that.
 * This layout is the same in every format for ever, so an old game can tell a newer file from a damaged one.
 *
 * Another module may keep its own kind of file in it. Such a kind needs a magic number and a format number of its own.
 * Both open() and SaveReader throw on bad bytes, so the caller must turn that into a result. Compare the size of the file with
 * Records.MAX_BYTES before you read it into memory.
 *
 * Magic numbers in use: 0x53485244 for checkpoints, 0x53485052 for profiles and 0x5348524C for run logs. Add yours here.
 */
class Envelope(val format: Int, val header: ByteArray, val payload: ByteArray) {
    /** The whole file. The magic number says which kind it is. Throws when it is larger than Records.MAX_BYTES. */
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

        /** Throws when the bytes are not a whole file of this kind. Compare the format before you read any further. */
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
