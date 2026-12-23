package app.sherdil.save

import app.sherdil.rules.Terrain
import app.sherdil.rules.World
import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.util.IdentityHashMap
import kotlin.reflect.KMutableProperty
import kotlin.reflect.KType
import kotlin.reflect.jvm.kotlinProperty
import kotlin.test.fail

/** What a save leaves out of every world on purpose. */
internal val LEFT_OUT = setOf(
    // Rebuilt from the cover when somebody next looks.
    "World.coverGrid",
    // They belong to the tick before. Bringing them back would play their sounds again.
    "World.events",
    // Only a log that begins at the first tick asks for it, and no save is made before a tick is complete.
    "World.authored",
)

/** Kotlin's read-only collections, which two owners may safely share. Everything else that holds things can change. */
private val READ_ONLY = Regex("""kotlin\.collections\.(List|Set|Map|Collection|Iterable)<.*""")

internal class Property(val owner: Class<*>, val field: Field, val type: KType, val isVar: Boolean) {
    val name = "${owner.simpleName}.${field.name}"

    /** Two modules may give a class the same name. */
    val fullName = "${owner.name}.${field.name}"
    operator fun get(of: Any): Any? = field.get(of)
}

private val properties = HashMap<Class<*>, List<Property>>()

/** Every stored property of an object, private and inherited ones too. */
internal fun propertiesOf(type: Class<*>): List<Property> = properties.getOrPut(type) {
    generateSequence(type) { it.superclass }.flatMap { it.declaredFields.asSequence() }.filter { !Modifier.isStatic(it.modifiers) }.map {
        it.isAccessible = true
        val property = it.kotlinProperty ?: fail("${type.simpleName}.${it.name} is not a plain Kotlin property, so nobody can tell whether it is saved")
        Property(it.declaringClass, it, property.returnType, property is KMutableProperty<*>)
    }.toList()
}

internal fun isPlain(value: Any?) = value == null || value is Number || value is Boolean || value is Char || value is String || value is Enum<*>

/** The entries of a list, a set, a map or an array, or null for anything else. */
internal fun entriesOf(value: Any): List<Any?>? = when {
    value is Map<*, *> -> value.entries.map { it.key to it.value }
    value is Collection<*> -> value.toList()
    value.javaClass.isArray -> List(java.lang.reflect.Array.getLength(value)) { java.lang.reflect.Array.get(value, it) }
    else -> null
}

/** Types are slow to print, and the guard asks for the same few thousands of times. */
private val readOnly = IdentityHashMap<KType, Boolean>()

internal fun isReadOnly(type: KType) = readOnly.getOrPut(type) { READ_ONLY.matches(type.toString()) }

/** Whether somebody who holds this can see it change. The type is needed, because a read-only list looks like any other at run time. */
internal fun isMutable(value: Any?, type: KType?): Boolean {
    if (value == null || isPlain(value)) return false
    val entries = entriesOf(value)
    if (entries != null) return type != null && !isReadOnly(type) || entries.any { isMutable(it, null) }
    if (value is Pair<*, *>) return isMutable(value.first, null) || isMutable(value.second, null)
    return propertiesOf(value.javaClass).any { it.isVar || isMutable(it[value], it.type) }
}

/** Calls back for everything that can be reached, with the path that leads there. Something mutable is entered once. */
private class Walk(private val leftOut: Set<String>) {
    val lines = ArrayList<String>()
    val mutable = IdentityHashMap<Any, String>()

    /** Everything, because a property with a read-only type may still hold a list that somebody else changes. */
    val reached = IdentityHashMap<Any, String>()

    /** The ground never changes once it is made, whatever it is kept in, so a copy may stand on the same one. */
    private var ground = false

    fun walk(value: Any?, type: KType?, path: String) {
        if (value == null || isPlain(value)) {
            lines += "$path = $value"
            return
        }
        if (value is Terrain && !ground) {
            ground = true
            walk(value, type, path)
            ground = false
            return
        }
        reached[value] = path
        if (!ground && isMutable(value, type)) {
            mutable[value]?.let {
                lines += "$path is the same as $it"
                return
            }
            mutable[value] = path
        }
        val entries = entriesOf(value)
        if (entries == null) {
            lines += "$path is ${value.javaClass.simpleName}"
            for (property in propertiesOf(value.javaClass)) if (property.name !in leftOut) walk(property[value], property.type, "$path.${property.field.name}")
            return
        }
        lines += "$path.size = ${entries.size}"
        entries.forEachIndexed { index, entry ->
            if (entry is Pair<*, *> && value is Map<*, *>) {
                walk(entry.first, type?.arguments?.getOrNull(0)?.type, "$path[$index].key")
                walk(entry.second, type?.arguments?.getOrNull(1)?.type, "$path[$index].value")
            } else walk(entry, type?.arguments?.getOrNull(0)?.type, "$path[$index]")
        }
    }
}

/** Every value that can be reached, one line each. Two paths to one mutable thing show as such. */
fun describe(world: World, rebuilt: Set<String> = emptySet()): List<String> = Walk(LEFT_OUT + rebuilt).also { it.walk(world, null, "world") }.lines

/** Stricter than the fingerprint, which knows nothing of a field that somebody forgot to add to it. */
fun assertSameWorld(expected: World, actual: World, rebuilt: Set<String> = emptySet()) {
    difference(describe(expected, rebuilt), describe(actual, rebuilt))?.let(::fail)
}

internal fun difference(want: List<String>, got: List<String>): String? {
    val at = (0 until maxOf(want.size, got.size)).find { want.getOrNull(it) != got.getOrNull(it) } ?: return null
    return "Expected ${want.getOrNull(at)} but found ${got.getOrNull(at)}"
}

/** A copy that shares something mutable changes while the worker is still writing it. */
fun assertNothingShared(world: World, copy: World, rebuilt: Set<String> = emptySet()) {
    val live = Walk(LEFT_OUT + rebuilt).also { it.walk(world, null, "world") }.mutable
    val copied = Walk(LEFT_OUT + rebuilt).also { it.walk(copy, null, "world") }.reached
    live.entries.find { it.key in copied }?.let { fail("The copy shares ${it.value} with the live world") }
}
