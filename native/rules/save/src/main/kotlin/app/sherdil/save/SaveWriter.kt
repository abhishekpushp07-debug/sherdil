package app.sherdil.save

import app.sherdil.rules.Vec2
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

/** Writes typed values. SaveReader has a twin for each function, and both sides must name the same values in the same order. */
class SaveWriter {
    private val bytes = ByteArrayOutputStream()
    private val out = DataOutputStream(bytes)

    fun flag(value: Boolean) = out.writeBoolean(value)
    fun int(value: Int) = out.writeInt(value)
    fun long(value: Long) = out.writeLong(value)

    /** Every bit is kept. */
    fun double(value: Double) = out.writeLong(value.toRawBits())
    fun text(value: String) = bytes(value.encodeToByteArray(throwOnInvalidSequence = true))

    /** By name, because other modules may add entries anywhere in the list. */
    fun choice(value: Enum<*>) = text(value.name)

    fun point(value: Vec2) {
        double(value.x)
        double(value.y)
    }

    fun <T : Any> optional(value: T?, write: SaveWriter.(T) -> Unit) {
        flag(value != null)
        if (value != null) write(value)
    }

    fun <T> list(values: Collection<T>, write: SaveWriter.(T) -> Unit) {
        int(values.size)
        for (value in values) write(value)
    }

    internal fun bytes(value: ByteArray) {
        int(value.size)
        raw(value)
    }

    internal fun raw(value: ByteArray) = out.write(value)

    /** Everything written so far. */
    fun done(): ByteArray = bytes.toByteArray()
}
