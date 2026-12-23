package app.sherdil.watch

import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Surface
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.colour
import app.sherdil.actors.rig.tools.Item
import app.sherdil.actors.rig.tools.MeshBuilder
import app.sherdil.actors.rig.tools.at
import app.sherdil.actors.rig.tools.block
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverMaterial
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val LAMP = Vec3(3.0, 2.4, 1.2)

private fun colourOf(material: CoverMaterial) = when (material) {
    CoverMaterial.WOOD -> colour(0x7a5c3c)
    CoverMaterial.TIN, CoverMaterial.STEEL -> colour(0x6c7378)
    CoverMaterial.SANDBAG -> colour(0x9a8a63)
    CoverMaterial.STONE -> colour(0x77756f)
    CoverMaterial.ICE -> colour(0xa9c0cc)
    CoverMaterial.EARTH -> colour(0x6d6350)
    CoverMaterial.THINWALL -> colour(0x8c8069)
}

fun World.place(at: Vec2) = Vec3(at.x, terrain.height(at), at.y)

/** The ground in squares of one metre. Every fifth line is darker, so that a step can be measured by eye. One item is ten metres deep. */
fun ground(world: World): List<Item> = (0 until world.size.h.toInt()).chunked(10).map { rows -> strip(world, rows).at(Frame(Vec3.ZERO)) }

private fun strip(world: World, rows: List<Int>) = MeshBuilder().apply {
    val pale = colour(0x5d5a50)
    for (y in rows) for (x in 0 until world.size.w.toInt()) {
        val shade = pale * (if ((x + y) % 2 == 0) 1.0 else 0.93) * (if (x % 5 == 0 || y % 5 == 0) 0.8 else 1.0)
        val corners = listOf(0 to 0, 0 to 1, 1 to 1, 1 to 0).map { (dx, dy) -> world.place(Vec2(x + dx.toDouble(), y + dy.toDouble())) }
        val normal = ((corners[1] - corners[0]) cross (corners[2] - corners[0])).unit()
        val (a, b, c, d) = corners.map { vertex(it, normal, 0.0, 0.0, shade) }
        triangle(Surface.RUBBER, a, b, c)
        triangle(Surface.RUBBER, a, c, d)
    }
}.build()

/** Cover and lamps as plain blocks, each with the height of the ground it stands on. */
fun blocks(world: World): List<Pair<Item, Double>> =
    world.cover.map { solid(world, it).at(Frame(Vec3.ZERO)) to world.terrain.height(it.shape.middle) } + world.lamps.flatMap { lamp ->
        val foot = world.place(lamp) + Vec3(0.6, 0.0, 0.0)
        listOf(
            block(foot + Vec3.UP * 1.5, Vec3(0.06, 3.0, 0.06), colourOf(CoverMaterial.WOOD)),
            block(foot + Vec3.UP * 3.0, Vec3(0.2, 0.2, 0.2), LAMP),
        ).map { it.at(Frame(Vec3.ZERO)) to foot.y }
    }

private val Shape.middle get() = when (this) {
    is Shape.Box -> Vec2(x + w / 2, y + h / 2)
    is Shape.Circle -> Vec2(x, y)
}

private fun solid(world: World, piece: Cover) = colourOf(piece.kind.material).let { colour ->
    val tall = piece.kind.height.metres
    val foot = world.place(piece.shape.middle)
    when (val shape = piece.shape) {
        is Shape.Box -> block(foot + Vec3.UP * (tall / 2), Vec3(shape.w, tall, shape.h), colour)
        is Shape.Circle -> pillar(foot, shape.r, tall, colour)
    }
}

private fun pillar(foot: Vec3, radius: Double, tall: Double, colour: Vec3) = MeshBuilder().apply {
    val sides = 12
    fun out(i: Int) = (2 * PI * i / sides).let { Vec3(sin(it), 0.0, -cos(it)) }
    fun corner(i: Int, up: Double, normal: Vec3) = vertex(foot + Vec3.UP * up + out(i) * radius, normal, 0.0, 0.0, colour)
    val middle = vertex(foot + Vec3.UP * tall, Vec3.UP, 0.0, 0.0, colour)
    for (i in 0 until sides) {
        val (a, b, c, d) = listOf(corner(i, 0.0, out(i)), corner(i + 1, 0.0, out(i + 1)), corner(i + 1, tall, out(i + 1)), corner(i, tall, out(i)))
        triangle(Surface.RUBBER, a, c, b)
        triangle(Surface.RUBBER, a, d, c)
        triangle(Surface.RUBBER, middle, corner(i + 1, tall, Vec3.UP), corner(i, tall, Vec3.UP))
    }
}.build()
