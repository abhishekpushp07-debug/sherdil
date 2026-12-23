package app.sherdil.save

import app.sherdil.rules.Part
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import java.lang.reflect.InvocationTargetException
import kotlin.reflect.KClass
import kotlin.reflect.KType
import kotlin.reflect.full.createType
import kotlin.reflect.full.memberProperties
import kotlin.reflect.full.primaryConstructor
import kotlin.reflect.jvm.isAccessible
import kotlin.test.fail

/** The record takes these from the scenario or the run itself, and capture refuses a world where they differ. */
private val FIXED = setOf(
    "World.scenarioId", "World.size", "World.zones", "World.decks", "World.lamps", "World.weather", "World.terrain", "World.status",
    // The world works it out from its decks.
    "World.highestStep",
    // Capture refuses a dead man, so every world that can be saved has none.
    "World.death",
    // Always the same object as lastControls between two ticks, so the guard changes both together.
    "World.controls",
)

/**
 * The one call for a module that keeps a part in the world. It puts the part into the sample world, changes everything
 * the part reaches, one thing at a time, and fails by name when a change is missing from the copy, from the save or from the fingerprint.
 *
 * Give every value in the part something other than its starting value, and every list two different entries.
 * Name in rebuilt, as "Class.field", what the part works out again after loading, and in notInDigest what its digest leaves
 * out on purpose, with the reason. Add to samples an example of any type
 * that the guard says it cannot build.
 */
fun assertPartIsSaved(
    codec: PartCodec<*>, part: Part,
    rebuilt: Set<String> = emptySet(), samples: List<Any> = emptyList(), notInDigest: Map<String, String> = emptyMap(),
) {
    val world = sampleWorld().also { it.parts[codec.name] = part }
    val records = Records(rules = 1, { Place(SAMPLE) }, listOf(codec))
    Guard(world, rebuilt, Examples(samples), records::saveAndOpen, notInDigest.keys).run(part)
}

/** The same for the whole world. It is the test of State.kt, and other modules do not need it. */
fun assertEveryFieldIsSaved(world: World, saveAndOpen: (World) -> World) =
    // A bag holds only what the game knows by name.
    Guard(world, emptySet(), Examples(samples = listOf("medkit")), saveAndOpen).run(world)

/** The world that comes back from the bytes of a save. */
fun Records.saveAndOpen(world: World): World = when (val captured = capture(world, attempt = 1, step = 1)) {
    is Captured.Refused -> throw NotPlayable(captured.reason)
    is Capture -> when (val reading = read(write(captured))) {
        is Reading.Opened -> reading.world
        else -> error("The save does not open: $reading")
    }
}

/** The changed world could never be saved, so the change proves nothing. */
class NotPlayable(reason: String) : Exception(reason)

private class Guard(
    private val world: World, private val rebuilt: Set<String>, private val examples: Examples, private val saveAndOpen: (World) -> World,
    /** Null means that nobody asks about the fingerprint. */
    private val notInDigest: Set<String>? = null,
) {
    private val start = describe(world, rebuilt)
    private val fingerprint = world.fingerprint()
    private val proved = HashSet<String>()

    /** Why nothing has been proved about a name yet. */
    private val doubts = LinkedHashMap<String, String>()
    private val lost = LinkedHashMap<String, String>()

    /** Reports every name at once, so that one run is enough to mend them all. */
    fun run(root: Any) {
        missing(start, "Something")?.let(::fail)
        assertNothingShared(world, world.copy(), rebuilt)
        visitObject(root)
        difference(start, describe(world, rebuilt))?.let { fail("The guard did not put everything back: $it") }
        val unproved = (doubts - proved - lost.keys).map { (name, why) ->
            "Nothing proves that ${short(name)} is saved: $why. Put two different values of it into the ${root.javaClass.simpleName} you passed"
        }
        if (lost.isNotEmpty() || unproved.isNotEmpty()) fail((lost.values + unproved).joinToString("\n"))
    }

    /** Both the copy and the save must have what the world has now. */
    private fun missing(now: List<String>, name: String): String? {
        difference(now, describe(copyOf(world), rebuilt))?.let { return "$name is missing from the copy, so add it to copy(). $it" }
        val difference = difference(now, describe(saveAndOpen(world), rebuilt)) ?: return null
        val place = if ("world.parts[" in difference) "the part's codec" else "State.kt"
        return "$name is not saved, so write and read it in $place. $difference"
    }

    private fun missingInDigest(name: String): String? {
        if (notInDigest == null || name.removePrefix(ORDER) in notInDigest || world.fingerprint() != fingerprint) return null
        return "$name does not change the fingerprint, so add it to digest(), or name it in notInDigest with the reason"
    }

    /** Set puts another value in the place where this one was found. */
    private fun visit(value: Any?, type: KType?, name: String, set: (Any?) -> Unit) {
        val entries = value?.let(::entriesOf)
        when {
            entries != null -> visitContainer(value, entries, type!!, name, set)
            isMutable(value, type) -> visitObject(value!!)
            else -> change(name, examples.insteadOf(value, type!!), set, undo = { set(value) }, kind = value?.javaClass)
        }
        if (value != null && type?.isMarkedNullable == true) change(name, listOf(null), set, undo = { set(value) })
    }

    private fun visitObject(owner: Any) {
        for (property in propertiesOf(owner.javaClass)) {
            if (property.name in LEFT_OUT + rebuilt + FIXED) continue
            visit(property[owner], property.type, property.fullName) {
                property.field.set(owner, it)
                if (property.name == "World.lastControls") world.controls = world.lastControls
            }
        }
    }

    /** Takes entries away, adds one, turns the order round, and then goes into each entry. */
    private fun visitContainer(container: Any, entries: List<Any?>, type: KType, name: String, set: (Any?) -> Unit) {
        val types = type.arguments.map { it.type }
        val put = { changed: Any? -> if (isReadOnly(type)) set(likewise(container, changed as List<*>)) else refill(container, changed as List<*>) }
        val undo = { if (isReadOnly(type)) set(container) else refill(container, entries) }
        if (!container.javaClass.isArray) {
            change(name, listOfNotNull(entries.drop(1), entries.dropLast(1), examples.entry(container, entries, types)?.let { entries + it }), put, undo)
        }
        if (container is List<*>) change(ORDER + name, listOf(entries.reversed()), put, undo)
        entries.forEachIndexed { index, entry ->
            fun replace(by: Any?) = put(entries.toMutableList().also { it[index] = by })
            if (container is Map<*, *>) {
                val (key, value) = entry as Pair<*, *>
                visit(key, types[0], name) { replace(it to value) }
                visit(value, types[1], name) { replace(key to it) }
            } else visit(entry, types.firstOrNull() ?: container.javaClass.componentType.kotlin.createType(), name) { replace(it) }
        }
    }

    private fun change(field: String, changes: List<Any?>, set: (Any?) -> Unit, undo: () -> Unit, kind: Class<*>? = null) {
        doubts.putIfAbsent(field, "the world holds no two different values of it")
        for (change in changes) {
            // Another kind needs a proof of its own.
            val isOther = change != null && !isPlain(change) && entriesOf(change) == null && change.javaClass != kind
            val name = if (isOther) "$field as ${change!!.javaClass.simpleName}" else field
            set(change)
            try {
                val changed = describe(world, rebuilt)
                if (changed == start) continue
                (missing(changed, short(name)) ?: missingInDigest(short(field)))?.let { lost.putIfAbsent(name, it) }
                proved += listOf(field, name)
            } catch (refused: NotPlayable) {
                doubts[name] = "every other value was refused, the last one because: ${refused.message}"
            } catch (broken: RuntimeException) {
                lost.putIfAbsent(name, "${short(name)} cannot be saved as ${if (isPlain(change)) change else change!!.javaClass.simpleName}: $broken")
            } finally {
                undo()
            }
        }
    }
}

private const val ORDER = "the order of "

/** Names are kept with their package, but nobody wants to read that. */
private fun short(name: String) = name.replace(Regex("""\S+[.$](?=\w+\.\w+)"""), "")

/** Some values are forbidden by the rules themselves, such as a khukri with rounds in it. */
private fun copyOf(world: World) = try {
    world.copy()
} catch (impossible: IllegalArgumentException) {
    throw NotPlayable(impossible.message.orEmpty())
}

@Suppress("UNCHECKED_CAST")
private fun refill(container: Any, entries: List<*>) {
    when {
        container is MutableMap<*, *> -> (container as MutableMap<Any?, Any?>).let {
            it.clear()
            it.putAll(entries as List<Pair<Any?, Any?>>)
        }
        container is MutableCollection<*> -> (container as MutableCollection<Any?>).let {
            it.clear()
            it.addAll(entries)
        }
        else -> entries.forEachIndexed { index, entry -> java.lang.reflect.Array.set(container, index, entry) }
    }
}

/** A read-only list, set or map like this one, with other entries. */
private fun likewise(container: Any, entries: List<*>): Any = when (container) {
    is Map<*, *> -> entries.associate { it as Pair<*, *> }
    is Set<*> -> entries.toSet()
    else -> entries
}

/** Makes other values of any immutable type. */
private class Examples(private val samples: List<Any>) {
    fun insteadOf(value: Any?, type: KType): List<Any?> = when (value) {
        null -> if (canBuild(type)) examples(type) else emptyList()
        is Boolean -> listOf(!value)
        is Int -> listOf(value + 1, value - 1, value + 100_000)
        // Neighbours are often taken by another id. A far value and the very next one show a codec that keeps too few bits.
        is Long -> listOf(value + 1, value - 1, value - 3, value + (1L shl 40))
        is Double -> listOf(value + 0.125, value - 0.125, Math.nextUp(value))
        is Float -> listOf(value + 0.125f, value - 0.125f)
        is String -> samples.filterIsInstance<String>() + (value + "x")
        is Enum<*> -> value.declaringJavaClass.enumConstants.filter { it != value }
        else -> {
            val entries = entriesOf(value)
            if (entries != null) insteadOfEntries(value, entries, type) else otherKinds(value, type) + otherParts(value)
        }
    }

    /** One more entry for a container, when its entries are immutable. */
    fun entry(container: Any, entries: List<Any?>, types: List<KType?>): Any? = when {
        types.isEmpty() || types.any { it == null || !canBuild(it) } || entries.any { isMutable(it, null) } -> null
        container is Map<*, *> -> example(types[0]!!) to example(types[1]!!)
        else -> example(types[0]!!)
    }

    private fun insteadOfEntries(value: Any, entries: List<Any?>, type: KType): List<Any> {
        val types = type.arguments.map { it.type!! }
        val changed = entries.flatMapIndexed { index, entry ->
            val others = if (entry is Pair<*, *> && value is Map<*, *>) {
                insteadOf(entry.first, types[0]).map { it to entry.second } + insteadOf(entry.second, types[1]).map { entry.first to it }
            } else insteadOf(entry, types[0])
            others.map { other -> entries.toMutableList().also { it[index] = other } }
        }
        val more = entry(value, entries, types)?.let { listOf(entries + it) }.orEmpty()
        return (changed + more + listOf(entries.drop(1), entries.reversed())).map { likewise(value, it) }
    }

    private fun otherKinds(value: Any, type: KType) = examples(type).filter { it::class != value::class }

    /** One of every kind of a sealed type, so a new kind that nobody saves is found on the day it is added. Only the samples know the kinds of an open one. */
    private fun examples(type: KType): List<Any> {
        val kind = type.classifier as KClass<*>
        return when {
            kind.isSealed -> leaves(kind).map { example(it) }
            kind.isAbstract || kind.java.isInterface && !isContainer(kind) -> samples.filter(kind::isInstance)
            else -> listOf(example(type))
        }
    }

    private fun isContainer(kind: KClass<*>) = kind in setOf(List::class, Set::class, Map::class)

    private fun leaves(type: KClass<*>): List<KClass<*>> = if (type.isSealed) type.sealedSubclasses.flatMap(::leaves) else listOf(type)

    /** The same thing with one of its parts changed, or the other samples of it when nobody can tell how it is built. */
    private fun otherParts(value: Any): List<Any> {
        if (value::class.objectInstance != null) return emptyList()
        val build = value::class.primaryConstructor
        val parts = build?.parameters?.associateWith { parameter -> value::class.memberProperties.find { it.name == parameter.name } }.orEmpty()
        if (build == null || null in parts.values) {
            return samples.filter { it::class == value::class && it != value }.ifEmpty { cannotBuild(value::class) }
        }
        val now = parts.mapValues { (_, property) -> property!!.also { it.isAccessible = true }.getter.call(value) }
        return now.flatMap { (parameter, part) -> insteadOf(part, parameter.type).map { build.callBy(now + (parameter to it)) } }
    }

    /** An open type or one with changing state has no example, and the world must hold one instead. */
    private fun canBuild(type: KType): Boolean {
        val kind = type.classifier as? KClass<*> ?: return false
        return samples.any(kind::isInstance) || !kind.java.isInterface && !kind.isAbstract && propertiesOrNone(kind).none { it.isVar } ||
            kind.isSealed || isContainer(kind)
    }

    private fun propertiesOrNone(kind: KClass<*>) = if (kind.java.name.startsWith("java.") || kind.java.isPrimitive || kind.java.isEnum) emptyList() else propertiesOf(kind.java)

    private fun example(type: KType): Any {
        val types = type.arguments.map { it.type!! }
        return when (val kind = type.classifier as KClass<*>) {
            List::class -> listOf(example(types[0]))
            Set::class -> setOf(example(types[0]))
            Map::class -> mapOf(example(types[0]) to example(types[1]))
            else -> example(leaves(kind).first())
        }
    }

    private fun example(kind: KClass<*>): Any = samples.find(kind::isInstance) ?: kind.objectInstance ?: when (kind) {
        Boolean::class -> true
        Int::class -> 3
        Long::class -> 2L
        Double::class -> 0.625
        Float::class -> 0.625f
        String::class -> "example"
        else -> kind.java.enumConstants?.first() ?: try {
            val build = kind.primaryConstructor ?: cannotBuild(kind)
            build.callBy(build.parameters.associateWith { example(it.type) })
        } catch (_: InvocationTargetException) {
            cannotBuild(kind)
        }
    }

    private fun cannotBuild(kind: KClass<*>): Nothing = fail("Add another ${kind.simpleName} to samples")
}
