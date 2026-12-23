package app.sherdil.save

import app.sherdil.rules.Difficulty

const val MOST_IZZAT = 100

enum class Language { HINGLISH, HINDI, ENGLISH }

/** A result that pays once, however often the player reaches it again from a checkpoint. */
data class Claim(val attempt: Long, val result: String)

/** What belongs to the player and not to one run. It has its own file, so loading a checkpoint never changes it. */
data class Profile(
    val language: Language = Language.HINGLISH, val claimed: Set<Claim> = emptySet(),
    /** Every attempt that began while this profile kept count, the last one at the end. Of any other attempt nobody knows what it was paid. */
    val attempts: Set<Long> = emptySet(),
    /** How honourably he has fought so far, from 0 to MOST_IZZAT. The rules for it are not here. */
    val izzat: Int = MOST_IZZAT,
    /** The attempts that he has won. They are over, and their saves are not offered any more. */
    val counted: Set<Long> = emptySet(),
    val levels: LevelBook = LevelBook(),
) {
    init {
        require(izzat in 0..MOST_IZZAT) { "Izzat cannot be $izzat" }
    }

    fun write(): ByteArray {
        val payload = with(SaveWriter()) {
            choice(language)
            list(claimed) {
                long(it.attempt)
                text(it.result)
            }
            list(attempts) { long(it) }
            int(izzat)
            list(counted) { long(it) }
            choice(levels.chosen)
            list(levels.best.entries) { (scenario, win) ->
                text(scenario)
                long(win.ticks)
                int(win.kills)
                choice(win.level)
            }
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
            Profile(
                from.choice(Language.entries), from.list { Claim(long(), text()) }.toSet(), from.list { long() }.toSet(),
                from.int(), from.list { long() }.toSet(), from.levels(),
            ).also { from.finish("The profile") }
        } catch (_: Exception) {
            null
        }

        /** A whole profile of a game that is newer than this one. */
        fun isNewer(bytes: ByteArray): Boolean = try {
            Envelope.open(MAGIC, bytes).format > FORMAT
        } catch (_: Exception) {
            false
        }

        private fun SaveReader.levels(): LevelBook {
            val chosen = choice(Difficulty.entries)
            val best = list { text() to Best(long(), int(), choice(Difficulty.entries)) }
            return LevelBook(chosen, best.toMap()).also { require(it.best.size == best.size) { "A mission has two best wins" } }
        }

        /** "SHPR" */
        private const val MAGIC = 0x53485052
        private const val FORMAT = 1
    }
}
