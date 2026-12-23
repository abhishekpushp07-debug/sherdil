package app.sherdil.actors.walk

import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.forward
import app.sherdil.rules.gap
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.max

/** Lying he reaches this far ahead of his place with his arms out, and this far with his forearms turned in. */
private const val ARMS_OUT = 1.40
private const val ARMS_IN = 0.89

/** His first step back brings him to the ground no more than this ahead of his place. */
private const val AHEAD = 0.15

/** Half as wide as he lies. */
private const val SHOULDERS = 0.35

/** The room of one who lies down [clear] metres before a wall. */
internal class Room(val clear: Double) {
    /** How far his forearms turn in, from 0 to 1. */
    val armsIn = ((ARMS_OUT - clear) / (ARMS_OUT - ARMS_IN - AHEAD)).coerceIn(0.0, 1.0)

    /** How far behind his place he lies. */
    val back = max(0.0, ARMS_IN - clear)

    /** How little room he has even in a crouch, from 0 to 1. */
    val tight = ((0.6 - clear) / 0.25).coerceIn(0.0, 1.0)

    /** One step back is not enough, so the knee that went first steps again. */
    val again = clear < ARMS_IN + AHEAD
}

/** The room [at] a place on the way that he faces, across his shoulders. Cover that already touches him there does not count. */
internal fun roomOf(world: World, at: Vec2, heading: Double): Room {
    val near = world.cover.filter { it.shape.gap(at) < ARMS_OUT + SHOULDERS }
    return Room(listOf(-SHOULDERS, 0.0, SHOULDERS).minOf { aside ->
        val from = at + right(heading) * aside
        val ahead = near.filter { it.shape.gap(from) > 0 }
        (0..100).map { it * ARMS_OUT / 100 }.firstOrNull { far -> ahead.any { it.shape.gap(from + forward(heading) * far) == 0.0 } } ?: ARMS_OUT
    })
}
