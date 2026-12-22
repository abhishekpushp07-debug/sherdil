package app.sherdil.ai.n027

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.nio.file.Path
import kotlin.io.path.readText

/** Reads the authored tables, so a test compares the Kotlin numbers with an independent source. */
object Design {
    private val repo: Path = Path.of(checkNotNull(System.getProperty("repo")) { "Run these tests through Gradle" })

    private fun table(name: String) = JsonParser.parseString(repo.resolve("design2/$name.json").readText())

    fun section(table: String, name: String): JsonObject = table(table).asJsonObject.getAsJsonObject(name)

    /** The rows of a table by their id. */
    fun rows(name: String): Map<String, JsonObject> =
        table(name).asJsonArray.map { it.asJsonObject }.associateBy { it.get("id").asString }
}

/** A missing field is an error, never a zero. */
fun JsonObject.number(name: String): Double = requireNotNull(get(name)) { "Missing field $name" }.asDouble
