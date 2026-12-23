package app.sherdil.ai.n026.tools

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.n026.NerveLevel
import app.sherdil.ai.n026.NerveLost
import app.sherdil.ai.pressure.careful
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weather
import app.sherdil.rules.distance
import kotlin.math.max

/** The men the player means to shoot, the one near him and the one by the door. */
val MARKED = 1L..6L
const val NEAR = 7L
const val AT_DOOR = 8L
val DOOR = Vec2(50.0, 14.0)

/**
 * A fight that one man can win by his place alone. He crouches in the dark behind sandbags. They stand under their lamps
 * with their backs to him, and most of them are thirty metres away.
 */
fun breakingScene(): Scenario {
    val places = listOf(50 to 30, 44 to 30, 56 to 30, 38 to 30, 62 to 30, 68 to 30, 53 to 42, 50 to 20)
    val men = places.mapIndexed { index, (x, y) ->
        ScenarioFoe(index + 1L, if (index == 0) FoeKind.SARDAR else FoeKind.BANDOOKCHI, Vec2(x.toDouble(), y.toDouble()))
    }
    val door = EntryPoint(1, DOOR, EntryKind.DOOR)
    return Scenario(
        "breaking", Size(100.0, 100.0), soldier = Vec2(50.0, 60.0),
        cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(46.0, 58.6, 8.0, 0.6))),
        foes = men, weather = Weather.NIGHT, lamps = men.map { it.pos },
        setups = listOf(SquadPlan(listOf(PlannedSquad(1, men.map { it.id })), listOf(door))),
    )
}

/** Ticks from a warning to the button, and how long he then stays down. After a hit he stays down longer. */
private const val REACTION = 12
private const val DOWN = 15
private const val DOWN_HURT = 45

/**
 * A steady player. He shoots the nearest marked man he sees, ducks when he is hit or sees someone about to fire,
 * runs from grenades and lowers his rifle when the squad breaks.
 */
fun steadyPlayer(marked: LongRange = MARKED): Pilot {
    val warnings = mutableListOf<Long>()
    var downUntil = 0L
    var broken = false
    val fight: Pilot = { world ->
        if (world.events.any { it is Event.Hit && it.target == world.soldier.id }) downUntil = max(downUntil, world.tick + DOWN_HURT)
        if (world.events.any { it is Tell && it.act == Act.SHOT && it.who in world.visible }) warnings += world.tick + REACTION
        if (warnings.removeAll { it <= world.tick }) downUntil = max(downUntil, world.tick + DOWN)
        broken = broken || world.events.any { it is NerveLost && it.level == NerveLevel.BROKEN }
        val mark = marked.mapNotNull(world::foe).filter { it.hp > 0.0 && it.id in world.visible }.minByOrNull { distance(it.pos, world.soldier.pos) }
        Input(tap = mark?.id, holdFire = broken || mark == null, aad = world.tick < downUntil)
    }
    return careful(fight)
}
