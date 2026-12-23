package app.sherdil.actors.walk.tools

import app.sherdil.actors.hold.tools.skinOf
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.tools.Camera
import app.sherdil.actors.rig.tools.Cell
import app.sherdil.actors.rig.tools.SOLDIER
import app.sherdil.actors.rig.tools.draw
import app.sherdil.actors.rig.tools.posed
import app.sherdil.actors.rig.tools.sheet
import app.sherdil.actors.walk.Moment
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2

private val SPOT = Vec2(20.0, 20.0)

/** One drawing at the end of every tick, from his right side and from ahead. */
private fun film(name: String, ticks: Int, from: Stance, turns: List<Double> = listOf(90.0, 40.0), before: Int = 0, cover: List<ScenarioCover> = emptyList(), input: (Int) -> Input) {
    val world = Scenario("floor", Size(40.0, 40.0), SPOT, cover = cover).world(seed = 7)
    world.soldier.stance = from
    val floor = Walker(world.soldier.id, 7)
    floor.observe(world)
    repeat(before) {
        Rules.BASE.step(world, Input(my = -0.8))
        floor.observe(world)
    }
    val spot = world.soldier.pos
    val stills = mutableListOf(floor.sample(1.0))
    for (tick in 1..ticks) {
        Rules.BASE.step(world, input(tick))
        floor.observe(world)
        stills += floor.sample(1.0)
    }
    for (turn in turns) sheet("$name-${turn.toInt()}", 5, stills.mapIndexed { tick, still ->
        val camera = Camera.around(Vec3(spot.x, 0.75, spot.y + 0.1), turn, 2.0, 8.0)
        Cell("tick $tick", draw(SOLDIER.posed(still.pose, still.placement), camera, 380, 380))
    })
    stills.forEachIndexed { tick, still -> println("$tick ${measured(still)}") }
}

/** The man at rest on his belly, from four sides. */
private fun lying() {
    val world = Scenario("floor", Size(40.0, 40.0), SPOT).world(seed = 7)
    world.soldier.stance = Stance.PRONE
    val walker = Walker(world.soldier.id, 7)
    walker.observe(world)
    val still = walker.sample(1.0)
    sheet("floor-prone", 2, listOf(90.0 to "from the side", 0.0 to "from ahead", 40.0 to "from ahead and beside", 215.0 to "from behind").map { (turn, name) ->
        Cell(name, draw(SOLDIER.posed(still.pose, still.placement), Camera.around(Vec3(SPOT.x, 0.4, SPOT.y + 0.1), turn, 2.0, 8.0), 620, 460))
    })
    println(measured(still))
}

private fun measured(still: Moment): String {
    val man = solve(still.pose, still.placement)
    val lowest = Bone.entries.filter { it.digit == null }.associateWith { bone -> skinOf(still.pose, setOf(bone)).minOfOrNull { it.at.y } ?: 9.0 }.minBy { it.value }
    return "head %.2f, hips %.2f at %.2f, lowest %s %.3f, on %s".format(
        man[Bone.HEAD].at.y, man[Bone.PELVIS].at.y, man[Bone.PELVIS].at.z - still.placement.feet.z, lowest.key, lowest.value,
        (Side.entries.flatMap { side -> still.loaded(side).map { "$it ${side.name[0]}" } } + still.props.keys.map { "${it.prop} ${it.side?.name?.get(0)}" }).joinToString(),
    )
}

private val LOOKS: Map<String, () -> Unit> = mapOf(
    "prone" to ::lying,
    "down" to { film("floor-down", 19, Stance.CROUCH) { Input(stance = Stance.PRONE) } },
    "drop" to { film("floor-drop", 19, Stance.STAND) { Input(stance = Stance.PRONE) } },
    "dive" to { film("floor-dive", 19, Stance.STAND, listOf(90.0), before = 35) { Input(my = -0.8, stance = Stance.PRONE) } },
    "rise" to { film("floor-rise", 19, Stance.PRONE) { Input(stance = Stance.STAND) } },
    "squat" to { film("floor-squat", 19, Stance.PRONE, listOf(90.0)) { Input(stance = Stance.CROUCH) } },
    // The wall itself is not drawn. Here it is 0.35 m before him.
    "wall" to {
        val wall = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(10.0, 19.05, 20.0, 0.6))
        film("floor-wall", 39, Stance.STAND, listOf(90.0), cover = listOf(wall)) { Input(stance = if (it <= 20) Stance.PRONE else Stance.STAND) }
    },
    "tuck" to {
        val wall = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(10.0, 18.9, 20.0, 0.6))
        film("floor-tuck", 24, Stance.PRONE, cover = listOf(wall)) { Input(aad = true) }
    },
)

/** Draws the named looks, or all of them. */
fun main(args: Array<String>) {
    for (name in args.ifEmpty { LOOKS.keys.toTypedArray() }) requireNotNull(LOOKS[name]) { "No look called $name. There are ${LOOKS.keys}" }()
}
