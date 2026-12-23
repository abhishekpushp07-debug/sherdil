package app.sherdil.save

import app.sherdil.rules.Vec2
import java.nio.ByteBuffer

/** Reads what SaveWriter wrote. Anything impossible throws, so the caller must turn that into a result. */
class SaveReader(bytes: ByteArray) {
    private val from = ByteBuffer.wrap(bytes)

    fun flag(): Boolean = when (val byte = from.get().toInt()) {
        0 -> false
        1 -> true
        else -> throw IllegalArgumentException("$byte is neither yes nor no")
    }

    fun int(): Int = from.getInt()
    fun long(): Long = from.getLong()
    fun double(): Double = Double.fromBits(from.getLong())
    fun text(): String = bytes().decodeToString(throwOnInvalidSequence = true)

    /** Call it with the entries of the enum, as in choice(Stance.entries). */
    fun <E : Enum<E>> choice(among: List<E>): E {
        val name = text()
        return requireNotNull(among.find { it.name == name }) { "$name is not one of $among" }
    }

    fun point() = Vec2(double(), double())
    fun <T : Any> optional(read: SaveReader.() -> T): T? = if (flag()) read() else null
    fun <T> list(read: SaveReader.() -> T): List<T> = List(count()) { read() }

    internal fun bytes() = raw(count())
    internal fun raw(size: Int) = ByteArray(size).also { from.get(it) }

    /** Everything takes at least one byte, so a damaged count is caught before it can claim memory. */
    private fun count() = int().also { require(it in 0..from.remaining()) { "A count of $it does not fit" } }

    /** Call it last. Bytes that nobody read mean that writer and reader do not agree. */
    fun finish(what: String) = require(!from.hasRemaining()) { "$what has ${from.remaining()} bytes too many" }
}
