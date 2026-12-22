package app.sherdil.ai.senses

import app.sherdil.rules.Cover
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Routine
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.math.PI

val SOLDIER_AT = Vec2(50.0, 250.0)

/** The authored documents, so a test compares the Kotlin numbers with an independent source. */
fun repoText(path: String): String =
    Path.of(checkNotNull(System.getProperty("repo")) { "Run these tests through Gradle" }).resolve(path).readText()

/** One foe, number 1, stands north of the soldier and looks straight at him. */
fun duel(
    metres: Double,
    kind: FoeKind = FoeKind.BANDOOKCHI,
    cover: List<Cover> = emptyList(),
    weather: Weather = Weather.CLEAR,
    lamps: List<Vec2> = emptyList(),
): World {
    val foe = Foe(1, kind, SOLDIER_AT.copy(y = SOLDIER_AT.y - metres), kind.hp, Routine.Stand)
    foe.heading = PI
    return World(
        seed = 1, size = Size(100.0, 300.0), soldier = Soldier(0, SOLDIER_AT, 100.0), nextId = 100,
        foes = listOf(foe), cover = cover, weather = weather, lamps = lamps,
    )
}
