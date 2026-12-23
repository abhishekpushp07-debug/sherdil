package app.sherdil.ai.senses

import app.sherdil.rules.Cover
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.math.PI

val SOLDIER_AT = Vec2(50.0, 250.0)

/** The authored documents, so a test compares the Kotlin numbers with an independent source. */
fun repoText(path: String): String =
    Path.of(checkNotNull(System.getProperty("repo")) { "Run these tests through Gradle" }).resolve(path).readText()

/** One foe, number 3, stands north of the soldier and looks straight at him. By his number he looks on the first tick. */
fun duel(
    metres: Double,
    kind: FoeKind = FoeKind.BANDOOKCHI,
    cover: List<Cover> = emptyList(),
    weather: Weather = Weather.CLEAR,
    lamps: List<Vec2> = emptyList(),
    /** What the soldier stands or lies on. */
    surface: Surface = Surface.GROUND,
    size: Size = Size(100.0, 300.0),
): World {
    val foe = Foe(3, kind, SOLDIER_AT.copy(y = SOLDIER_AT.y - metres), kind.hp, Routine.Stand)
    foe.heading = PI
    return World(
        seed = 1, size = size, soldier = Soldier(0, SOLDIER_AT, 100.0), nextId = 100,
        foes = listOf(foe), cover = cover, weather = weather, lamps = lamps,
        zones = listOf(Zone(Shape.Circle(SOLDIER_AT.x, SOLDIER_AT.y, 3.0), surface, ground = 0.0)),
    )
}

val GAME = Rules.BASE.withSenses()

fun Rules.play(world: World, ticks: Int, input: Input = Input()) = repeat(ticks) { step(world, input) }

/** What the one foe of a duel knows. */
val World.sense get() = Senses.of(this)[foes[0]]
