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
import app.sherdil.rules.distance
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val LINE = colour(0x5a5f63)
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

/** Everything that stands still, as plain blocks. A line on the ground every five metres shows how far a man goes. */
fun stage(world: World, around: Vec2, metres: Double): List<Item> = buildList {
    for (piece in world.cover) add(solid(world, piece).at(Frame(Vec3.ZERO)))
    for (lamp in world.lamps) if (distance(lamp, around) <= metres) {
        val foot = world.terrain.height(lamp)
        add(block(Vec3(lamp.x + 0.6, foot + 1.5, lamp.y), Vec3(0.06, 3.0, 0.06), colourOf(CoverMaterial.WOOD)).at(Frame(Vec3.ZERO)))
        add(block(Vec3(lamp.x + 0.6, foot + 3.0, lamp.y), Vec3(0.2, 0.2, 0.2), LAMP).at(Frame(Vec3.ZERO)))
    }
    fun near(at: Double) = (at / 5).toInt() * 5
    // Short pieces, because the renderer leaves out whatever begins behind the camera.
    for (x in near(around.x - metres)..near(around.x + metres)) for (y in near(around.y - metres)..near(around.y + metres)) {
        if (x < 0 || y < 0 || x > world.size.w || y > world.size.h) continue
        fun dash(along: Boolean) {
            val at = if (along) Vec2(x + 0.5, y.toDouble()) else Vec2(x.toDouble(), y + 0.5)
            add(block(Vec3(at.x, world.terrain.height(at) + 0.004, at.y), if (along) Vec3(1.0, 0.008, 0.05) else Vec3(0.05, 0.008, 1.0), LINE).at(Frame(Vec3.ZERO)))
        }
        if (y % 5 == 0) dash(along = true)
        if (x % 5 == 0) dash(along = false)
    }
}

private fun solid(world: World, piece: Cover) = colourOf(piece.kind.material).let { colour ->
    val tall = piece.kind.height.metres
    when (val shape = piece.shape) {
        is Shape.Box -> {
            val middle = Vec2(shape.x + shape.w / 2, shape.y + shape.h / 2)
            block(Vec3(middle.x, world.terrain.height(middle) + tall / 2, middle.y), Vec3(shape.w, tall, shape.h), colour)
        }
        is Shape.Circle -> pillar(Vec2(shape.x, shape.y), shape.r, world.terrain.height(Vec2(shape.x, shape.y)), tall, colour)
    }
}

private fun pillar(at: Vec2, radius: Double, foot: Double, tall: Double, colour: Vec3) = MeshBuilder().apply {
    val sides = 12
    fun out(i: Int) = (2 * PI * i / sides).let { Vec3(sin(it), 0.0, -cos(it)) }
    fun corner(i: Int, up: Double, normal: Vec3) = vertex(Vec3(at.x, foot + up, at.y) + out(i) * radius, normal, i * 0.3, up, colour)
    val middle = vertex(Vec3(at.x, foot + tall, at.y), Vec3.UP, 0.0, 0.0, colour)
    for (i in 0 until sides) {
        val (a, b, c, d) = listOf(corner(i, 0.0, out(i)), corner(i + 1, 0.0, out(i + 1)), corner(i + 1, tall, out(i + 1)), corner(i, tall, out(i)))
        triangle(Surface.RUBBER, a, c, b)
        triangle(Surface.RUBBER, a, d, c)
        triangle(Surface.RUBBER, middle, corner(i + 1, tall, Vec3.UP), corner(i, tall, Vec3.UP))
    }
}.build()
