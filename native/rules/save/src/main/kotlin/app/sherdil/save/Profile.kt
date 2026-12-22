package app.sherdil.save

enum class Language { HINGLISH, HINDI, ENGLISH }

/** A result that pays once, however often the player reaches it again from a checkpoint. */
data class Claim(val attempt: Long, val result: String)

/** What belongs to the player and not to one run. It has its own file, so loading a checkpoint never changes it. */
data class Profile(val language: Language = Language.HINGLISH, val claimed: Set<Claim> = emptySet()) {
    fun write(): ByteArray = TODO("N034.06")

    companion object {
        /** Null when the bytes are damaged or come from a newer game. */
        fun read(bytes: ByteArray): Profile? = TODO("N034.06")
    }
}
