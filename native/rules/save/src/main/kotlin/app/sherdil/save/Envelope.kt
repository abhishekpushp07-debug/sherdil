package app.sherdil.save

/**
 * The outside of every saved file: magic, format, both lengths, header and payload.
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
        done()
    }

    companion object {
        fun open(magic: Int, bytes: ByteArray): Envelope {
            val from = SaveReader(bytes)
            require(from.int() == magic) { "This is another kind of file" }
            val format = from.int()
            val header = from.int()
            val payload = from.int()
            return Envelope(format, from.raw(header), from.raw(payload))
        }
    }
}
