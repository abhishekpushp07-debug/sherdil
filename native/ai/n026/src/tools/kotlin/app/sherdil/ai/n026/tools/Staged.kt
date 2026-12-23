package app.sherdil.ai.n026.tools

import app.sherdil.ai.n026.Morale
import app.sherdil.ai.n026.tyingPilot
import app.sherdil.ai.n026.withMorale
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Kit
import app.sherdil.rules.Pilot
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weather
import app.sherdil.rules.World

/** The leader and three men, whom the player means to shoot. */
private val TARGETS = 1L..4L

/** The one behind the wall, near the way out, and the one whose way out leads past the soldier. */
const val RUNNER = 5L
const val LAST_MAN = 6L

/**
 * A squad of six that breaks in the same way on every seed. Balance decides [breakingScene], and must not decide this one.
 *
 * Staged are the places, the walls, the night, his armour and whom he shoots:
 * - Four men stand under lamps, forty metres from a soldier in the dark. They fall before they find him.
 * - With the leader and three men gone, morale is at 20 and one of the last two loses heart. It is the one near the way out,
 *   because he has the lower id. A wall hides him from the fight, so he is unhurt and soon gone.
 * - That takes morale below 15. The same wall leaves the last man only one way out, past the soldier, and he gives up when he meets him.
 *
 * Every shot, loss of morale, flight, surrender and tie comes from the rules. On 400 seeds all of it happened each time, and on 400
 * others with every place moved by up to a metre.
 *
 * On none of those 400 seeds does anybody fire at the soldier. So this proves the rules about nerve and not a hard fight. How a hard
 * fight ends is counted by the arena "measure".
 */
fun stagedScene(): Scenario {
    val places = listOf(48 to 20, 52 to 20, 44 to 20, 56 to 20, 88 to 70, 46 to 14)
    val men = places.mapIndexed { index, (x, y) ->
        ScenarioFoe(index + 1L, if (index == 0) FoeKind.SARDAR else FoeKind.BANDOOKCHI, Vec2(x.toDouble(), y.toDouble()))
    }
    val way = EntryPoint(1, Vec2(92.0, 72.0), EntryKind.DOOR)
    return Scenario(
        "staged", Size(100.0, 100.0), soldier = Vec2(50.0, 60.0),
        cover = listOf(
            ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(46.0, 58.6, 8.0, 0.6)),
            ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(61.0, 0.0, 0.4, 66.0)),
        ),
        foes = men, weather = Weather.NIGHT, lamps = men.map { it.pos }, kit = Kit(ArmourLevel.THREE, ArmourLevel.THREE),
        setups = listOf(SquadPlan(listOf(PlannedSquad(1, men.map { it.id })), listOf(way))),
    )
}

fun stagedPlayer(): Pilot = steadyPlayer(TARGETS)

/** Plays it until the last man is tied, for a minute at most or until the soldier falls. The caller only watches, after every tick. */
fun playStaged(seed: Long, watch: (World) -> Unit): World {
    val world = stagedScene().world(seed)
    val rules = Rules.BASE.withMorale()
    val player = tyingPilot(stagedPlayer())
    while (Morale.of(world).tied.isEmpty() && world.status == Status.PLAYING && world.tick < 60 * 30) {
        rules.step(world, player(world))
        watch(world)
    }
    return world
}
