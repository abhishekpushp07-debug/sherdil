package app.sherdil.save

enum class Language { HINGLISH, HINDI, ENGLISH }

/** A result that pays once, however often the player reaches it again from a checkpoint. */
data class Claim(val attempt: Long, val result: String)

/** What belongs to the player and not to one run. It has its own file, so loading a checkpoint never changes it. */
data class Profile(
    val language: Language = Language.HINGLISH, val claimed: Set<Claim> = emptySet(),
    /** Every attempt that began while this profile kept count. Of any other attempt nobody knows what it was paid. */
    val attempts: Set<Long> = emptySet(),
) {
    fun write(): ByteArray {
        val payload = with(SaveWriter()) {
            choice(language)
            list(claimed) {
                long(it.attempt)
                text(it.result)
            }
            list(attempts) { long(it) }
            done()
        }
        return Envelope(FORMAT, header = ByteArray(0), payload).seal(MAGIC)
    }

    companion object {
        /** Null when the bytes are damaged or come from a newer game. */
        fun read(bytes: ByteArray): Profile? = try {
            val envelope = Envelope.open(MAGIC, bytes)
            require(envelope.format == FORMAT) { "Format ${envelope.format} is unknown" }
            val from = SaveReader(envelope.payload)
            Profile(from.choice(Language.entries), from.list { Claim(long(), text()) }.toSet(), from.list { long() }.toSet()).also { from.finish("The profile") }
        } catch (_: Exception) {
            null
        }

        /** "SHPR" */
        private const val MAGIC = 0x53485052
        private const val FORMAT = 1
    }
}
