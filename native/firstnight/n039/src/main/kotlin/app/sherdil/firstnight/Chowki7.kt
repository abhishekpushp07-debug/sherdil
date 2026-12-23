package app.sherdil.firstnight

import app.sherdil.ai.squads.PlannedSquad
import app.sherdil.ai.squads.SquadPlan
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Deck
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Routine
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.ScenarioItem
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Surface
import app.sherdil.rules.Up
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weather
import app.sherdil.rules.Zone
import app.sherdil.rules.headingOf

/** The ids that art, sound and saved runs hold on to. */
object ChowkiId {
    const val WEST_SPOT = 1L

    /** The old name. N041, N043 and N044 still use it. */
    const val SOUTH_SPOT = WEST_SPOT
    const val EAST_SPOT = 2L
    const val RADIO = 3L
    const val FIRE = 4L

    /** The rifleman of the west group carries the radio. */
    const val SCOUT = 112L
    const val WEST_FENCE = 206L
    const val TANK = 208L
    const val CACHE = 209L
}

/** The marker inside the armoury, and the foot and the landing of the stair to the signal roof. */
val ARMOURY = Vec2(54.0, 96.0)
val STAIR_FOOT = Vec2(87.65, 91.9)
val LANDING = Vec2(87.65, 98.0)

private const val WALL = 0.3
private val SIZE = Size(160.0, 220.0)

/** The door is at the west end of the north wall. The gap that leads to the roof is at the south end of the east wall. */
private val SIGNAL_HUT = Hut(
    walls = Shape.Box(81.0, 93.0, 6.0, 6.0),
    floor = Shape.Box(81.3, 93.3, 5.4, 5.4),
    stair = Shape.Box(86.7, 97.4, WALL, 1.3),
    foot = STAIR_FOOT,
)

/** The stair goes up from north to south outside the east wall. From its landing he goes west through the gap onto the roof. */
private val DECKS = listOf(
    Deck.Stair(Shape.Box(87.0, 92.3, 1.3, 5.1), Up.SOUTH, foot = 0.0, head = ROOF_METRES, treads = 17),
    Deck.Floor(Shape.Box(87.0, 97.4, 1.3, 1.3), ROOF_METRES, solid = true),
    Deck.Floor(SIGNAL_HUT.walls, ROOF_METRES),
)

private val WALLS = listOf(
    Shape.Box(82.6, 93.0, 4.1, WALL),
    Shape.Box(81.0, 93.0, WALL, 5.7),
    Shape.Box(81.0, 98.7, 6.0, WALL),
    Shape.Box(86.7, 93.0, WALL, 4.4),
    // The armoury. Its door is in the middle of the north wall, away from the yard.
    Shape.Box(49.5, 92.0, 4.0, WALL),
    Shape.Box(55.1, 92.0, 3.4, WALL),
    Shape.Box(49.5, 92.3, WALL, 7.4),
    Shape.Box(49.5, 99.7, 9.0, WALL),
    Shape.Box(58.2, 92.3, WALL, 7.4),
).mapIndexed { index, box -> ScenarioCover(CoverKind.HUT_WALL, box, 230L + index) }

private val COVER = WALLS + listOf(
    // The trench looks down the slope from the lip of the shelf.
    ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(70.0, 115.0, 7.0, 0.8), 200),
    ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(80.5, 115.0, 7.0, 0.8), 201),
    ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(91.0, 115.0, 7.0, 0.8), 202),
    // The snowbank hides a crouching man from the two guards on the long way to the armoury.
    ScenarioCover(CoverKind.BERM, Shape.Box(52.0, 103.0, 24.0, 1.2), 203),
    // The west ridge, and the fence that closes the saddle until the flare burns out.
    ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(5.0, 84.0, 1.5, 32.5), 204),
    ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(5.0, 119.5, 1.5, 16.5), 205),
    ScenarioCover(CoverKind.FENCE, Shape.Box(5.5, 116.5, 0.4, 3.0), ChowkiId.WEST_FENCE),
    ScenarioCover(CoverKind.WRECK, Shape.Circle(110.0, 117.0, 1.6), ChowkiId.TANK),
    ScenarioCover(CoverKind.CRATE, Shape.Box(112.0, 117.8, 1.0, 1.0), ChowkiId.CACHE),
    // The way up from the south. The first piece hides the men who gather behind it.
    ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(75.0, 214.0, 11.0, 1.2), 210),
    ScenarioCover(CoverKind.ROCK, Shape.Box(74.5, 195.0, 3.0, 1.4), 211),
    ScenarioCover(CoverKind.LOG_PILE, Shape.Box(76.0, 173.5, 4.0, 1.2), 212),
    ScenarioCover(CoverKind.ROCK, Shape.Box(76.0, 152.0, 3.0, 1.4), 214),
    ScenarioCover(CoverKind.ROCK, Shape.Circle(78.0, 131.0, 1.1), 215),
    // The way up from the south-east.
    ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(153.0, 170.0, 1.2, 15.0), 216),
    ScenarioCover(CoverKind.TREE, Shape.Circle(141.0, 157.0, 0.6), 217),
    ScenarioCover(CoverKind.LOG_PILE, Shape.Box(127.5, 138.0, 3.5, 1.2), 218),
    // It hides them until they are near the trench.
    ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(115.0, 122.0, 1.2, 16.0), 219),
    ScenarioCover(CoverKind.ROCK, Shape.Box(102.0, 105.0, 2.0, 1.4), 220),
    // The way in from the west.
    ScenarioCover(CoverKind.BOULDER, Shape.Circle(19.0, 110.0, 1.3), 221),
    ScenarioCover(CoverKind.ROCK, Shape.Box(33.0, 102.0, 2.5, 1.4), 222),
)

/** From the first sandbag to the last, and as deep as a man behind them stands. */
private val TRENCH = Shape.Box(70.0, 113.0, 28.0, 2.0)

private fun loot(id: Long, itemId: String, x: Double, y: Double, count: Int = 1) = ScenarioItem(id, itemId, Vec2(x, y), count)

/** It lies in the hidden crate under the water tank. */
private const val SUPPRESSOR = 310L

/** A quick run to the armoury finds what the night needs. The rest costs time, and more of it farther out. */
private val LOOT = listOf(
    loot(300, "pack1", 74.0, 113.8),
    // The armoury.
    loot(301, "vest1", 51.0, 94.0),
    loot(302, "helmet1", 51.0, 95.2),
    loot(303, DEVICE, 54.0, 98.8),
    loot(304, DEVICE, 55.5, 98.8),
    loot(305, "pistol", 57.2, 98.5),
    loot(306, "bandage", 52.5, 93.2, 2),
    loot(307, "ammo_5.56_ball", 51.0, 98.0, 24),
    loot(308, "ammo_5.56_ball", 52.2, 98.8, 24),
    loot(309, "ammo_9mm_ball", 56.8, 97.0, 30),
    // Hidden under the water tank.
    loot(SUPPRESSOR, "att_suppressor", 112.5, 119.4),
    loot(311, "ammo_9mm_subsonic", 108.0, 119.4, 25),
    // The trench and the signal room.
    loot(312, "chai", 84.0, 113.8),
    loot(313, "ammo_7.62_ball", 95.0, 113.8, 30),
    loot(314, "firstaid", 82.2, 97.8),
    loot(315, "frag", 86.0, 94.0),
    // A rifle lost on the way up, with the rounds for it spread over the hill.
    loot(316, "ak", 102.0, 103.8),
    loot(317, "ammo_7.62_ball", 103.5, 103.8, 30),
    // Along the snowbank and behind the armoury.
    loot(318, "frag", 63.0, 105.0),
    loot(319, "ammo_9mm_ball", 61.5, 105.0, 20),
    loot(320, "chai", 47.8, 91.0),
    // Far out.
    loot(321, "bandage", 34.0, 104.2),
    loot(322, "ammo_7.62_ball", 20.8, 111.8, 30),
    loot(323, "smoke", 36.5, 102.5),
    loot(324, "ammo_7.62_ball", 120.0, 133.2, 24),
    loot(325, "painkiller", 77.5, 149.2),
)

private const val SHELF = 4.0
private const val LIP = 120.0
private const val FOOT = 141.0

/** A man can walk down edges this low. They are the same distance apart, with level ground between them. */
private const val EDGE = 0.2
private const val EDGES = 20
private const val BETWEEN_EDGES = (FOOT - LIP) / (EDGES - 1)

/** The post stands on a shelf 4 m above the south slope, so a man at the lip has the high ground. */
private val ZONES = listOf(
    Zone(SIGNAL_HUT.walls, Surface.WOOD, SHELF),
    Zone(Shape.Box(49.5, 92.0, 9.0, 8.0), Surface.WOOD, SHELF),
    Zone(Shape.Box(0.0, 0.0, SIZE.w, LIP), Surface.GROUND, SHELF),
) + List(EDGES - 1) { index ->
    Zone(Shape.Box(0.0, LIP + index * BETWEEN_EDGES, SIZE.w, BETWEEN_EDGES), Surface.SNOW, SHELF - (index + 1) * EDGE)
} + Zone(Shape.Box(0.0, FOOT, SIZE.w, SIZE.h - FOOT), Surface.SNOW, 0.0)

private fun men(first: Long, kinds: List<FoeKind>, at: (Int) -> Vec2) =
    kinds.mapIndexed { index, kind -> ScenarioFoe(first + index, kind, at(index)) }

private fun guard(id: Long, vararg beat: Vec2) = ScenarioFoe(id, FoeKind.PEHREDAR, beat[0], Routine.Patrol(beat.toList()))

/** One walks past the armoury door, the other from the yard to the lamp before the hut. */
private val GUARDS = listOf(
    guard(101, Vec2(61.0, 89.0), Vec2(61.0, 98.0)),
    guard(102, Vec2(70.0, 97.0), Vec2(84.0, 90.5)),
)

private val SOUTH = Probe(
    men = men(103, listOf(FoeKind.PEHREDAR) + List(3) { FoeKind.BANDOOKCHI }) { Vec2(77.0 + it * 2, 219.0) },
    enters = 0, wait = Vec2(84.0, 101.5), advances = 0, goal = Vec2(84.0, 101.5),
)
private val SOUTH_EAST = Probe(
    men = men(107, listOf(FoeKind.PEHREDAR) + List(4) { FoeKind.BANDOOKCHI }) { Vec2(159.0, 174.0 + it * 2) },
    enters = ticks(70), wait = Vec2(90.5, 94.0), advances = ticks(70), goal = Vec2(90.5, 94.0),
)

/** They gather behind the ridge and wait in the saddle, where the flare shows them. In the dark they hide again, and come when the others are busy. */
private val WEST = Probe(
    men = men(ChowkiId.SCOUT, listOf(FoeKind.BANDOOKCHI) + List(3) { FoeKind.DHAAVA }) { Vec2(2.0, 97.0 + it * 2) }.map { if (it.id == ChowkiId.SCOUT) it.copy(always = true) else it },
    enters = 0, wait = Vec2(3.0, 118.0), advances = ticks(140), goal = Vec2(78.5, 96.0), hide = Vec2(3.0, 113.0),
)

/** It hangs over the west side, so the saddle, the yard and the west trench are all in its light. */
private val FLARE = Shape.Circle(35.0, 108.0, 55.0)

/** Pehli Raat. The places are in metres, x to the east and y to the south. */
fun chowki7() = Mission(
    Scenario(
        id = "chowki7",
        size = SIZE,
        soldier = Vec2(80.0, 138.0),
        cover = COVER,
        items = LOOT,
        foes = GUARDS,
        zones = ZONES,
        decks = DECKS,
        weather = Weather.NIGHT,
        lamps = listOf(Vec2(60.0, 93.0), Vec2(84.0, 91.5)),
        // The guards help each other. Nobody calls for more men, because the night sends everyone it has.
        setups = listOf(SquadPlan(listOf(PlannedSquad(1, GUARDS.map { it.id })))),
    ),
    listOf(
        Step.Reach("chowki7_reach", ARMOURY),
        Step.Plant(
            "chowki7_plant",
            listOf(
                // Each looks at the way its group comes: the west group before the yard, the south-east group behind the wall.
                Spot(ChowkiId.WEST_SPOT, Vec2(37.0, 108.0), headingOf(Vec2(-1.0, -1.73))),
                Spot(ChowkiId.EAST_SPOT, Vec2(119.0, 127.0), headingOf(Vec2(1.0, 1.73))),
            ),
            seconds = 60,
        ),
        Step.Defend("chowki7_defend", SIGNAL_HUT, listOf(SOUTH, SOUTH_EAST, WEST), 210, FLARE, ChowkiId.WEST_FENCE, trench = TRENCH),
        Step.Collect("chowki7_collect", ChowkiId.RADIO, ChowkiId.SCOUT),
        Step.Mark("chowki7_mark", ChowkiId.FIRE, Vec2(84.0, 95.0)),
    ),
    cache = SUPPRESSOR,
)
