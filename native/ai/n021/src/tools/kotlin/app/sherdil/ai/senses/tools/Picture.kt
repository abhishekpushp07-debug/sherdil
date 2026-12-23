package app.sherdil.ai.senses.tools

import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.Sound
import app.sherdil.ai.senses.withSenses
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.visionRange
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.PI

private const val FACE_SOUTH = PI

/** Draws three foes, one wall and one noise: one foe sees the soldier, one only heard a stone, and one near him looks away. */
fun Report.picture() {
    fun foe(id: Long, kind: FoeKind, at: Vec2, heading: Double) = Foe(id, kind, at, kind.hp, Routine.Stand).also { it.heading = heading }
    val watcher = foe(3, FoeKind.PEHREDAR, Vec2(30.0, 28.0), FACE_SOUTH)
    val listener = foe(6, FoeKind.BANDOOKCHI, Vec2(66.0, 14.0), FACE_SOUTH)
    val idle = foe(9, FoeKind.PEHREDAR, Vec2(50.0, 58.0), PI / 2)
    val wall = Cover(50, CoverKind.HUT_WALL, Shape.Box(56.0, 28.0, 14.0, 0.6), CoverKind.HUT_WALL.hp)
    val world = field(Vec2(28.0, 50.0), listOf(watcher, listener, idle), listOf(wall), size = Size(122.0, 88.0))

    val stone = Event.Noise(world.soldier.id, Vec2(71.0, 20.0), Sound.STONE.radius)
    val rules = Rules.BASE.with(Stage.NOISE) { if (it.tick == 20L) it.events += stone }.withSenses()
    val noises = mutableListOf<Event.Noise>()
    repeat(60) {
        rules.step(world, Input())
        world.events.filterIsInstance<Event.Noise>().toCollection(noises)
    }

    val file = File("build/senses.png")
    ImageIO.write(draw(world, noises), "png", file)
    println("Wrote ${file.absolutePath}")
    for (each in world.foes) println("%-10s aware %.0f".format(each.kind.id, Senses.of(world)[each].aware))

    require(noises == listOf(stone)) { "The picture has ${noises.size} noise rings" }
    require(world.foes.map { Senses.of(world)[it].aware } == listOf(100.0, 35.0, 0.0)) { "The three foes do not show three levels" }
    require(world.foes.map { colourOf(Senses.of(world)[it].aware) }.toSet().size == 3) { "Three levels do not have three colours" }
    val cut = viewOf(world, listener).count { distance(it, listener.pos) < visionRange(world, listener, listener.pos) - 1 }
    require(cut in 1..59) { "The wall cuts $cut of 60 rays" }
    checked = world.foes.size
}
