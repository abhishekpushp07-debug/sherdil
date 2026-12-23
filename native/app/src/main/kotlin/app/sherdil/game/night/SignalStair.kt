package app.sherdil.game.night

import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.STAIR_FOOT
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Gait
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Steps
import app.sherdil.rules.Surface
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.slide
import app.sherdil.rules.stepRadius
import kotlin.math.abs
import kotlin.math.floor

/** East stair of Chowki 7. The mission still owns the landing and indoor IDs.
 * Each attempt gets its own scratch state, overwritten before every movement.
 * Position and elevation alone describe a halt, reversal or restored checkpoint.
 */
internal fun Rules.withSignalStair(): Rules {
    val stair = SignalStair()
    return with(Stage.INPUT, stair::begin)
        .with(Stage.MOVE, stair::constrain)
        // Attempt resolves the new floor at the end of MOVE. Support the body
        // between floors before noise, visibility, targeting and shots use it.
        .with(Stage.STAMINA, stair::support)
}

private const val FLIGHT = 1.20
private const val DECK = 3.0
private const val SIDE = .20 // .56 m centre to rail, allowing a .35 m body
private const val STEP = FLIGHT / (2 * TICKS_PER_SECOND)
private val landing = STAIR_FOOT.x - FLIGHT

private class SignalStair {
    private var from = STAIR_FOOT
    private var stride = 0.0
    private var supportHeight = 0.0

    fun begin(world: World) {
        from = world.soldier.pos
        stride = world.soldier.stride
        supportHeight = 0.0
    }

    fun constrain(world: World) {
        val man = world.soldier
        val at = man.pos
        val foot = STAIR_FOOT
        if (from.x < landing - .5 || from.x > foot.x + .5 || abs(from.y - foot.y) > 1.3) return
        val floor = Night.of(world).floor
        if (floor == Floor.ROOM) return
        val dx = at.x - from.x
        val centred = abs(from.y - foot.y) <= SIDE
        val onStair = floor == Floor.OUTSIDE && man.raised > 0.0 && from.x > landing && from.x < foot.x
        val boarding = centred && when (floor) {
            Floor.ROOF -> dx > 0 && at.x > landing
            else -> dx < 0 && from.x >= foot.x - .1 && at.x < foot.x
        }
        if (onStair || boarding) {
            // A north/south walk past the foot does not catch the stair. Once
            // between rails the east/west stick governs speed and direction.
            val start = when {
                onStair -> from.x
                floor == Floor.ROOF -> landing
                else -> foot.x
            }
            val walked = if (onStair) dx else at.x - start
            val x = start + walked.coerceIn(-STEP, STEP)
            val end = when {
                x <= landing + 1e-8 -> landing
                x >= foot.x - 1e-8 -> foot.x
                else -> x
            }
            supportHeight = (DECK * (foot.x - end) / FLIGHT).coerceIn(0.0, DECK)
            // Count a boot strike when passing a tread in the travel direction.
            // Rounding to the nearest tread would fire halfway through the swing.
            val direction = if (supportHeight >= man.raised) 1.0 else -1.0
            fun crossed(height: Double) = floor(direction * height * 4.0 + 1e-6)
            place(world, Vec2(end, from.y))
            if (crossed(man.raised) != crossed(supportHeight)) {
                world.events += Event.Step(man.id, man.pos, Surface.WOOD,
                    stepRadius(man.stance, Gait.WALK, Surface.WOOD), supportHeight)
            }
        } else if (floor == Floor.ROOF && at.x > landing) {
            // Keep an oblique exit on the roof until the boots clear both rails.
            place(world, from)
        } else if (floor == Floor.OUTSIDE && at.x in landing..(foot.x - .1) &&
            abs(at.y - foot.y) < .76) {
            // The rail stops the inward component. Preserve travel along it
            // so a diagonal approach can still round the foot of the stair.
            val along = if (abs(from.y - foot.y) >= .76) Vec2(dx, 0.0) else Vec2(0.0, at.y - from.y)
            val end = slide(world, from, along).end
            val gait = man.gait
            place(world, end)
            man.bumped = true
            if (end != from) {
                man.gait = gait
                man.stride += distance(from, end)
                val length = Steps.length(man.stance, gait)
                if (man.stride >= length) {
                    man.stride %= length
                    val surface = world.terrain.surface(end)
                    world.events += Event.Step(man.id, end, surface, stepRadius(man.stance, gait, surface), 0.0)
                }
            }
        }
    }

    private fun place(world: World, end: Vec2) {
        val man = world.soldier
        // Replace the provisional level-ground step, including its noise source.
        world.events.removeAll { it is Event.Step && it.who == man.id }
        man.stride = stride
        man.bumped = end == from && man.pos != from
        man.pos = end
        man.velocity = Vec2((end.x - from.x) / DT, (end.y - from.y) / DT)
        man.gait = if (distance(end, from) < .001) Gait.STILL else Gait.WALK
    }

    fun support(world: World) {
        if (supportHeight > 0.0 && Night.of(world).floor == Floor.OUTSIDE) {
            world.soldier.raised = supportHeight.coerceAtMost(DECK)
        }
    }
}
