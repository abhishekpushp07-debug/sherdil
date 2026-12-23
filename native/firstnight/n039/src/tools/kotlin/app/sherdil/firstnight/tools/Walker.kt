package app.sherdil.firstnight.tools

import app.sherdil.firstnight.ChowkiId
import app.sherdil.rules.Input
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.length
import app.sherdil.rules.minus

/** A place to go to and how, and what to use there for how long. */
data class Leg(
    val to: Vec2, val take: Long? = null, val ticks: Int = 1,
    val sprint: Boolean = false, val stance: Stance = Stance.STAND, val holdFire: Boolean = false,
)

/** The pack, the armoury with both devices, then both spots. The attack begins on the way. */
val WALK = listOf(
    Leg(Vec2(78.7, 119.0), sprint = true), Leg(Vec2(78.7, 113.8)), Leg(Vec2(75.5, 113.8), take = 300),
    Leg(Vec2(77.5, 105.0), stance = Stance.CROUCH, holdFire = true), Leg(Vec2(77.5, 102.0)),
    Leg(Vec2(59.5, 101.5)), Leg(Vec2(59.5, 91.0)), Leg(Vec2(54.3, 91.0)), Leg(Vec2(54.3, 97.5), take = 303), Leg(Vec2(55.5, 97.5), take = 304),
    Leg(Vec2(54.3, 96.0)), Leg(Vec2(54.3, 91.0)), Leg(Vec2(47.0, 91.0)), Leg(Vec2(47.0, 106.0)),
    Leg(Vec2(38.0, 108.0), take = ChowkiId.WEST_SPOT, ticks = 62), Leg(Vec2(47.0, 107.0)), Leg(Vec2(105.0, 107.0)),
    Leg(Vec2(114.0, 114.0)), Leg(Vec2(119.0, 119.0)), Leg(Vec2(119.0, 126.0), take = ChowkiId.EAST_SPOT, ticks = 62),
    Leg(Vec2(119.0, 119.0)), Leg(Vec2(114.0, 114.0)), Leg(Vec2(89.2, 113.5)),
)

/** Walks the legs one after another and looks at nothing but his own place. */
class Walker(private val legs: List<Leg> = WALK) {
    /** The leg he is on, and for how many ticks he has used the thing at its end. A retry puts an earlier one back. */
    var progress = 0 to 0

    fun next(world: World): Input {
        val (index, used) = progress
        val leg = legs.getOrNull(index) ?: return Input()
        val way = leg.to - world.soldier.pos
        val still = Input(stance = leg.stance, holdFire = leg.holdFire)
        return when {
            way.length > 0.15 && used == 0 -> still.copy(mx = way.x / way.length, my = way.y / way.length, sprint = leg.sprint)
            used < leg.ticks -> still.copy(take = leg.take).also { progress = index to used + 1 }
            else -> still.also { progress = index + 1 to 0 }
        }
    }
}
