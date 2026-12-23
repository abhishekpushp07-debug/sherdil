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
import app.sherdil.rules.Surface as Ground
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.PI
import kotlin.math.abs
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

/**
 * The ground of the rules in squares of one metre, so that a step can be measured by eye. Every fifth line is darker.
 * A square takes its heights from inside itself, and a wall closes the gap to a neighbour who is higher or lower: a slope
 * stays a slope and a terrace a terrace. One item is ten metres deep.
 */
fun ground(world: World): List<Item> = (0 until world.size.h.toInt()).chunked(10).map { rows -> strip(world, rows).at(Frame(Vec3.ZERO)) }

private const val INSIDE = 1e-6

private fun strip(world: World, rows: List<Int>) = MeshBuilder().apply {
    fun corner(x: Int, y: Int, dx: Int, dy: Int) =
        Vec3(x + dx.toDouble(), world.terrain.height(Vec2(x + if (dx == 0) INSIDE else 1 - INSIDE, y + if (dy == 0) INSIDE else 1 - INSIDE)), y + dy.toDouble())
    fun face(a: Vec3, b: Vec3, c: Vec3, d: Vec3, shade: Vec3) {
        val normal = ((b - a) cross (c - a)).unit()
        val (i, j, k, l) = listOf(a, b, c, d).map { vertex(it, normal, 0.0, 0.0, shade) }
        triangle(Surface.RUBBER, i, j, k)
        triangle(Surface.RUBBER, i, k, l)
    }
    /** Between the edges of two squares, seen from the lower side. */
    fun wall(a: Vec3, b: Vec3, otherA: Vec3, otherB: Vec3, shade: Vec3) {
        if (abs(a.y - otherA.y) < 0.001 && abs(b.y - otherB.y) < 0.001) return
        face(a, otherA, otherB, b, shade)
        face(b, otherB, otherA, a, shade)
    }
    for (y in rows) for (x in 0 until world.size.w.toInt()) {
        val shade = colourOf(world.terrain.surface(Vec2(x + 0.5, y + 0.5))) * (if ((x + y) % 2 == 0) 1.0 else 0.93) * (if (x % 5 == 0 || y % 5 == 0) 0.8 else 1.0)
        face(corner(x, y, 0, 0), corner(x, y, 0, 1), corner(x, y, 1, 1), corner(x, y, 1, 0), shade)
        if (x + 1 < world.size.w) wall(corner(x, y, 1, 0), corner(x, y, 1, 1), corner(x + 1, y, 0, 0), corner(x + 1, y, 0, 1), shade * 0.8)
        if (y + 1 < world.size.h) wall(corner(x, y, 0, 1), corner(x, y, 1, 1), corner(x, y + 1, 0, 0), corner(x, y + 1, 1, 0), shade * 0.8)
    }
}.build()

private fun colourOf(surface: Ground) = when (surface) {
    Ground.SNOW -> colour(0xb4bac0)
    Ground.GROUND -> colour(0x9da1a4)
    Ground.WOOD -> colour(0x77685a)
    Ground.GRASS -> colour(0x7e8573)
}

/** Cover and lamps as plain blocks. */
fun blocks(world: World): List<Item> =
    world.cover.map { solid(world, it).at(Frame(Vec3.ZERO)) } + world.lamps.flatMap { lamp ->
        val foot = world.place(lamp) + Vec3(0.6, 0.0, 0.0)
        listOf(
            block(foot + Vec3.UP * 1.5, Vec3(0.06, 3.0, 0.06), colourOf(CoverMaterial.WOOD)),
            block(foot + Vec3.UP * 3.0, Vec3(0.2, 0.2, 0.2), LAMP),
        ).map { it.at(Frame(Vec3.ZERO)) }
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
