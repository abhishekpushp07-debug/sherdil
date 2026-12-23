package app.sherdil.ai.n027

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.squads.EntryKind
import app.sherdil.ai.squads.EntryPoint
import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.Reinforcements
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Kit
import app.sherdil.rules.Pilot
import app.sherdil.rules.Routine
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.fighter
import app.sherdil.rules.hostile
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.sightLimit

/** Two hidden places in the camp where a wave can come in: behind the wall in the north and behind the one in the west. */
val CAMP_ENTRIES = listOf(Vec2(100.0, 25.0), Vec2(25.0, 110.0))

/** A camp among sandbags, with this many riflemen on patrol in it. The soldier wears a vest and a helmet of level 2. */
fun camp(men: Int) = camp(List(men) { FoeKind.BANDOOKCHI })

/**
 * The same camp with these men in one squad, or in the squads that the ids name. The ids count from 1. Help comes in at
 * the two hidden places when a radio man calls for it.
 */
fun camp(men: List<FoeKind>, help: Reinforcements? = null, squads: List<List<Long>> = listOf(List(men.size) { 1L + it })): Scenario {
    val bags = listOf(100.0 to 118.8, 90.0 to 90.0, 100.0 to 82.0, 112.0 to 90.0, 84.0 to 78.0, 118.0 to 78.0, 100.0 to 66.0, 90.0 to 60.0, 112.0 to 58.0)
    val foes = men.mapIndexed { index, kind ->
        val from = Vec2(90.0 + index % 3 * 10.0, 70.0 - index / 3 * 14.0)
        ScenarioFoe(1L + index, kind, from, Routine.Patrol(listOf(from, Vec2(from.x, from.y + 8.0))))
    }
    return Scenario(
        "camp", Size(200.0, 200.0), soldier = Vec2(100.0, 122.0),
        cover = bags.map { (x, y) -> ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(x - 1.5, y, 3.0, 0.6)) } +
            ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(60.0, 30.0, 80.0, 1.0)) + ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(30.0, 70.0, 1.0, 80.0)),
        kit = Kit(ArmourLevel.TWO, ArmourLevel.TWO),
        foes = foes,
        setups = listOf(
            SquadPlan(
                squads.mapIndexed { index, ids -> PlannedSquad(1L + index, ids) },
                if (help == null) emptyList() else CAMP_ENTRIES.mapIndexed { index, at -> EntryPoint(1L + index, at, EntryKind.DOOR) }, help,
            ),
        ),
    )
}

/**
 * The fighter of the rules, who also finds his way round cover. Like him he knows where the nearest foe is. He has the
 * player's controls and nothing else.
 */
val hunter: Pilot = { world ->
    val here = world.soldier.pos
    val weapon = world.soldier.gun?.weapon
    val foe = world.foes.filter { it.hostile }.minByOrNull { distance(here, it.pos) }
    val inReach = world.visible.any { id -> world.foe(id)?.let { it.hostile && weapon != null && distance(here, it.pos) <= minOf(weapon.bestRange, sightLimit(world, weapon, it.pos)) } ?: false }
    val corner = if (foe == null || inReach) null else findPath(gridOf(world), here, foe.pos)?.points?.find { distance(here, it) > 0.2 }
    val way = corner?.minus(here)
    fighter(world).copy(mx = way?.let { it.x / it.length } ?: 0.0, my = way?.let { it.y / it.length } ?: 0.0)
}
