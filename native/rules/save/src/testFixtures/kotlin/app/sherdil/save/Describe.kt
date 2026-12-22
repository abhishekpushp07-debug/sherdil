package app.sherdil.save

import app.sherdil.rules.World
import java.lang.reflect.Modifier
import kotlin.test.fail

/** What a save leaves out on purpose. */
private val LEFT_OUT = setOf(
    // Rebuilt from the cover when somebody next looks.
    "World.coverGrid",
    // They belong to the tick before. Bringing them back would play their sounds again.
    "World.events",
)

/** Every value that can be reached from here, one line each, with the path that leads to it. */
fun describe(value: Any?, path: String = "world"): List<String> = when (value) {
    null, is Number, is Boolean, is Char, is String, is Enum<*> -> listOf("$path = $value")
    is IntArray -> describe(value.toList(), path)
    is Array<*> -> describe(value.toList(), path)
    is Collection<*> -> listOf("$path.size = ${value.size}") + value.flatMapIndexed { index, each -> describe(each, "$path[$index]") }
    is Map<*, *> -> describe(value.entries.map { listOf(it.key, it.value) }, path)
    else -> listOf("$path is ${value.javaClass.simpleName}") + generateSequence<Class<*>>(value.javaClass) { it.superclass }
        .flatMap { it.declaredFields.asSequence() }
        .filter { !Modifier.isStatic(it.modifiers) && "${it.declaringClass.simpleName}.${it.name}" !in LEFT_OUT }
        .flatMap {
            it.isAccessible = true
            describe(it.get(value), "$path.${it.name}")
        }
}

/** Stricter than the fingerprint, which knows nothing of a field that somebody forgot to add to it. */
fun assertSameWorld(expected: World, actual: World) {
    val want = describe(expected)
    val got = describe(actual)
    for (index in 0 until maxOf(want.size, got.size)) {
        if (want.getOrNull(index) != got.getOrNull(index)) fail("Expected ${want.getOrNull(index)} but found ${got.getOrNull(index)}")
    }
}
