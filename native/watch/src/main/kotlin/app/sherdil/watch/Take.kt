package app.sherdil.watch

import app.sherdil.ai.minds.scenarios.camp
import app.sherdil.ai.n026.tools.breakingScene
import app.sherdil.ai.n026.tools.steadyPlayer
import app.sherdil.ai.n027.withDirector
import app.sherdil.ai.senses.Senses
import app.sherdil.firstnight.FirstNight
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gun
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Pilot
import app.sherdil.rules.Player
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import kotlin.math.cos
import kotlin.math.sin

/** A run of the real game that plays the same way every time. The high camera stands [side] degrees clockwise from north. */
class Take(val name: String, val seed: Long, val world: World, val side: Double, val step: () -> Unit)

private fun fight(name: String, seed: Long, world: World, side: Double, pilot: Pilot) =
    Rules.BASE.withDirector().let { rules -> Take(name, seed, world, side) { rules.step(world, pilot(world)) } }

private fun night(name: String, seed: Long, waits: Boolean): Take {
    val attempt = FirstNight.attempt(seed, Options(Difficulty.JAWAN))
    val controls = nightPlayer(attempt, seed, waits).iterator()
    return Take(name, seed, attempt.world, 80.0) { attempt.step(if (controls.hasNext()) controls.next() else Input()) }
}

val TAKES: Map<String, () -> Take> = mapOf(
    // One soldier behind sandbags against a squad of eight under their lamps.
    "breaking" to { fight("breaking", 14, breakingScene().world(14), 80.0, steadyPlayer()) },
    // The same scene. Here man 7 gives up at 23.1 s.
    "surrender" to { fight("surrender", 3, breakingScene().world(3), 80.0, steadyPlayer()) },
    // The same scene again: man 4 is hit at 25.2 s and stays on his feet, and man 5 at 36.2 s and stays crouched.
    "hit-stands" to { fight("hit-stands", 74, breakingScene().world(74), 80.0, steadyPlayer()) },
    "hit-crouches" to { fight("hit-crouches", 4, breakingScene().world(4), 80.0, steadyPlayer()) },
    "slope" to { fight("slope", 1, hillside(), 170.0, ::upAndDown) },
    "shuffle" to { fight("shuffle", 1, wall(), 170.0, ::alongTheWall) },
    // His gun is empty, and he loads it without once coming up.
    "reload" to {
        val world = wall(Options(autoReload = false)).also { it.soldier.gun!!.rounds = 0 }
        fight("reload", 1, world, 170.0) { Input(aad = true, holdFire = true, reload = it.tick == 30L) }
    },
    "crouch" to { fight("crouch", 1, alone(null), 170.0, ::upDownAndRound) },
    "crouch-slope" to { fight("crouch-slope", 1, alone(Hill), 170.0, ::upDownAndRound) },
    // The same slope rises to the east, so he turns uphill and then about, downhill.
    "crouch-slope-east" to { fight("crouch-slope-east", 1, alone(HillEast), 170.0, ::upDownAndRound) },
    // Nobody knows of the soldier, and he keeps still.
    "camp" to { fight("camp", 1, camp().world(1), 150.0) { Input(holdFire = true) } },
    // Man 1 is the first kind in the table of the rules, man 12 the last.
    "kinds" to { fight("kinds", 1, everyKind(), 170.0) { Input(holdFire = true) } },
    // He turns from one target to the next, first on his feet and from 7 s on crouched. Nobody shoots back.
    "targets" to { ring().let { world -> Take("targets", 1, world, 170.0) { Rules.BASE.step(world, allAround(world)) } } },
    // Pehli Raat. One player holds his fire until they are within 25 metres, the other shoots as soon as he sees them.
    "chowki7-waits" to { night("chowki7-waits", 1, waits = true) },
    "chowki7-waits8" to { night("chowki7-waits8", 8, waits = true) },
    "chowki7-varies" to { night("chowki7-varies", 1, waits = false) },
)

/** Snow that rises one metre in four toward the north between two level fields. The scenarios of the rules know only terraces. */
private object Hill : Terrain {
    override fun height(at: Vec2) = 0.25 * (50 - at.y).coerceIn(0.0, 30.0)
    override fun surface(at: Vec2) = Surface.SNOW
}

private object HillEast : Terrain {
    override fun height(at: Vec2) = 0.25 * at.x
    override fun surface(at: Vec2) = Surface.SNOW
}

/** The soldier on the slope, and far out of his sight two men who walk their beats, one up and down it and one along it. */
private fun hillside() = World(
    seed = 1, Size(140.0, 70.0), Soldier(0, Vec2(20.0, 54.0), Player.HP).also { it[Slot.LONG0] = Gun(3, Weapon.INSAS) }, nextId = 4, terrain = Hill,
    foes = listOf(listOf(Vec2(105.0, 53.0), Vec2(105.0, 17.0)), listOf(Vec2(112.0, 35.0), Vec2(134.0, 35.0))).mapIndexed { i, beat ->
        Foe(i + 1L, FoeKind.PEHREDAR, beat[0], FoeKind.PEHREDAR.hp, Routine.Patrol(beat))
    },
)

/** One man of every kind in a row, and the soldier far behind their backs. */
private fun everyKind() = World(
    seed = 1, Size(70.0, 120.0), Soldier(0, Vec2(35.0, 115.0), Player.HP), nextId = 100,
    foes = FoeKind.entries.mapIndexed { i, kind -> Foe(i + 1L, kind, Vec2(5.0 + 5 * i, 20.0), kind.hp, Routine.Stand) },
)

/** Four men in a half circle twelve metres before the soldier, 50 degrees apart, who can take a great deal. */
private fun ring() = World(
    seed = 1, Size(40.0, 40.0), Soldier(0, Vec2(20.0, 25.0), Player.HP).also { it[Slot.LONG0] = Gun(9, Weapon.INSAS) }, nextId = 10,
    foes = listOf(-75.0, -25.0, 25.0, 75.0).mapIndexed { i, side ->
        val turn = Math.toRadians(side)
        Foe(i + 1L, FoeKind.BANDOOKCHI, Vec2(20 + 12 * sin(turn), 25 - 12 * cos(turn)), 5000.0, Routine.Stand)
    },
).also { Senses.of(it) } // Filming reads their senses. Without this only the filmed world would have that empty part.

/** A second and a half for each man: from left to right, back in long turns, then the same crouched. */
private fun allAround(world: World): Input {
    val turn = (world.tick / 45).toInt()
    val order = listOf(1L, 2L, 3L, 4L, 1L)
    return Input(tap = order[turn % order.size].takeIf { world.tick % 45 == 0L }, stance = if (world.tick < 210) Stance.STAND else Stance.CROUCH)
}

/** One soldier behind a low wall twenty metres long, and nobody else. */
private fun wall(options: Options = Options()) = Scenario(
    "shuffle", Size(40.0, 30.0), soldier = Vec2(20.0, 15.1), cover = listOf(ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(10.0, 14.0, 20.0, 0.6))), foes = emptyList(),
).world(1, options)

/** He holds the button that keeps him down: a second at rest, two to the right, one at rest, two to the left and one at rest. */
private fun alongTheWall(world: World) = Input(mx = when (world.tick / 30) { 1L, 2L -> 1.0; 4L, 5L -> -1.0; else -> 0.0 }, aad = true, holdFire = true)

/** One soldier in the open, on level ground or in the middle of the slope with his face uphill, and nobody else. */
private fun alone(hill: Terrain?): World {
    val size = Size(40.0, 70.0)
    val soldier = Soldier(0, Vec2(20.0, 35.0), Player.HP).also { it[Slot.LONG0] = Gun(3, Weapon.INSAS) }
    return if (hill == null) World(seed = 1, size, soldier, nextId = 4) else World(seed = 1, size, soldier, nextId = 4, terrain = hill)
}

/**
 * He stands for a second, crouches for three, stands for two and crouches again. Then he taps the stick north three times, turns
 * right by 90 degrees and about by 180, and stands up. Only the stick turns him, so each turn is a push of one tick.
 */
private fun upDownAndRound(world: World): Input {
    val tick = world.tick
    val stance = if (tick in 30..119 || tick in 180..449) Stance.CROUCH else Stance.STAND
    val (east, south) = when (tick) {
        in 240..242, in 270..272, in 300..302 -> 0.0 to -0.5
        330L -> 0.5 to 0.0
        390L -> -0.5 to 0.0
        else -> 0.0 to 0.0
    }
    return Input(mx = east, my = south, stance = stance, holdFire = true)
}

/** Three seconds each: he walks up, stands, runs up, runs along the slope, runs down and walks down. */
private fun upAndDown(world: World): Input {
    val (east, south) = when (world.tick / 90) {
        0L -> 0.0 to -0.4
        1L -> 0.0 to 0.0
        2L -> 0.0 to -0.9
        3L -> 0.9 to 0.0
        4L -> 0.0 to 0.9
        5L -> 0.0 to 0.4
        else -> 0.0 to 0.0
    }
    return Input(mx = east, my = south, holdFire = true)
}
