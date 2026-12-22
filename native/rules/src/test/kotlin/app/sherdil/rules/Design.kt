package app.sherdil.rules

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.nio.file.Path
import kotlin.io.path.readText

/** Reads the authored tables, so a test compares the Kotlin numbers with an independent source. */
object Design {
    private val repo: Path = Path.of(checkNotNull(System.getProperty("repo")) { "Run these tests through Gradle" })

    fun text(path: String): String = repo.resolve(path).readText()

    fun table(name: String): JsonElement = JsonParser.parseString(text("design2/$name.json"))
}

/** A missing field is an error, never a zero. */
fun JsonObject.need(name: String): JsonElement = requireNotNull(get(name)) { "Missing field $name" }

fun JsonObject.number(name: String): Double = need(name).asDouble
