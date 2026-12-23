package app.sherdil.checkpoint

import app.sherdil.rules.Part
import app.sherdil.save.PartCodec
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter
import java.lang.reflect.Field
import java.lang.reflect.Array as JavaArray
import java.lang.reflect.Modifier

/**
 * Saves any part field by field, private ones too, until its owner has written a real codec. It shows that what the part
 * remembers is enough to play on. It belongs to tests only, because a renamed field would lose a player's save.
 */
class StandInCodec(override val name: String) : PartCodec<Part> {
    override val version = 1
    override fun write(part: Part, to: SaveWriter) = Writing(to).value(part)
    override fun read(from: SaveReader, version: Int) = Reading(from).value() as Part
}

private const val AGAIN = "again"
private val UNSAFE = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null) as sun.misc.Unsafe

private fun fieldsOf(type: Class<*>): List<Field> =
    generateSequence(type) { it.superclass }.flatMap { it.declaredFields.asSequence() }.filter { !Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }.toList()

/** One thing that two others point at is written once, so it comes back as one thing. */
private class Writing(private val to: SaveWriter) {
    private val known = java.util.IdentityHashMap<Any, Int>()

    fun value(value: Any?) {
        if (value is List<*> || value is Set<*> || value is Map<*, *> || value != null && value !is Number && value !is Boolean && value !is String && value !is Enum<*>) {
            known[value]?.let {
                to.text(AGAIN)
                return to.int(it)
            }
            known[value] = known.size
        }
        when (value) {
            null -> to.text("null")
            is Boolean -> tagged("flag") { flag(value) }
            is Byte -> tagged("byte") { int(value.toInt()) }
            is Int -> tagged("int") { int(value) }
            is Long -> tagged("long") { long(value) }
            is Double -> tagged("double") { double(value) }
            is String -> tagged("text") { text(value) }
            is Enum<*> -> tagged("enum") {
                text(value.declaringJavaClass.name)
                text(value.name)
            }
            is List<*> -> tagged(if (value is ArrayDeque<*>) "queue" else "list") { list(value) { this@Writing.value(it) } }
            is Set<*> -> tagged(if (value is java.util.SortedSet<*>) "sorted set" else "set") { list(value) { this@Writing.value(it) } }
            is Map<*, *> -> tagged(if (value is java.util.SortedMap<*, *>) "sorted map" else "map") {
                list(value.entries) {
                    this@Writing.value(it.key)
                    this@Writing.value(it.value)
                }
            }
            else -> if (value.javaClass.isArray) tagged("array") {
                text(value.javaClass.name)
                list(List(JavaArray.getLength(value)) { JavaArray.get(value, it) }) { this@Writing.value(it) }
            } else tagged("object") {
                check(value.javaClass.name.startsWith("app.sherdil.")) { "The stand-in cannot save a ${value.javaClass.name} yet" }
                text(value.javaClass.name)
                if (value.javaClass.kotlinObject() == null) for (field in fieldsOf(value.javaClass)) this@Writing.value(field.get(value))
            }
        }
    }

    private fun tagged(tag: String, write: SaveWriter.() -> Unit) {
        to.text(tag)
        to.write()
    }
}

/** The one instance of a Kotlin object, or null for a class with many. */
private fun Class<*>.kotlinObject(): Any? = declaredFields.find { it.name == "INSTANCE" && it.type == this }?.get(null)

private class Reading(private val from: SaveReader) {
    private val known = ArrayList<Any>()

    fun value(): Any? = when (val tag = from.text()) {
        "null" -> null
        AGAIN -> known[from.int()]
        "flag" -> from.flag()
        "byte" -> from.int().toByte()
        "int" -> from.int()
        "long" -> from.long()
        "double" -> from.double()
        "text" -> from.text()
        "enum" -> Class.forName(from.text()).enumConstants.let { all -> from.text().let { name -> all.first { (it as Enum<*>).name == name } } }
        "list" -> ArrayList<Any?>().also { known += it; from.list { this@Reading.value() }.let(it::addAll) }
        "queue" -> ArrayDeque<Any?>().also { known += it; from.list { this@Reading.value() }.let(it::addAll) }
        "set" -> LinkedHashSet<Any?>().also { known += it; from.list { this@Reading.value() }.let(it::addAll) }
        "sorted set" -> java.util.TreeSet<Any?>().also { known += it; from.list { this@Reading.value() }.let(it::addAll) }
        "map" -> LinkedHashMap<Any?, Any?>().also { known += it; from.list { this@Reading.value() to this@Reading.value() }.toMap(it) }
        "sorted map" -> java.util.TreeMap<Any?, Any?>().also { known += it; from.list { this@Reading.value() to this@Reading.value() }.toMap(it) }
        "array" -> {
            val type = Class.forName(from.text()).componentType
            // Its place comes before those of its elements, which are read next.
            val place = known.size.also { known += type }
            val elements = from.list { this@Reading.value() }
            JavaArray.newInstance(type, elements.size).also { made ->
                known[place] = made
                elements.forEachIndexed { index, element -> JavaArray.set(made, index, element) }
            }
        }
        "object" -> {
            val type = Class.forName(from.text())
            type.kotlinObject()?.also { known += it } ?: UNSAFE.allocateInstance(type).also { made ->
                known += made
                for (field in fieldsOf(type)) field.set(made, value())
            }
        }
        else -> error("Nothing is called $tag")
    }
}
