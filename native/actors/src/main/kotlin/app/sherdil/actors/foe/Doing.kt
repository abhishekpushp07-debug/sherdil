package app.sherdil.actors.foe

import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Vec3
import app.sherdil.rules.Weapon

/** What a foe is busy with, as far as it shows on him. His walk and his stance the body reads from the world itself. */
enum class Deed {
    /** His gun is low and he watches. */
    WATCH,

    /** He warns that he will fire, and then he fires. */
    AIM,
    RELOAD, THROW, SHOUT,

    /** He kneels and speaks into his radio. */
    CALL,

    /** He runs for a way out. */
    FLEE,
    SURRENDER, TIED,
    WARM, LIE, TALK, WORK, SIT,
}

/**
 * One thing he does. It began on the tick [from]. After [ticks] it is done, and a warning ends with the first shot. Null means
 * that nobody knows how long it takes. [target] is the place in the world (east, up, south) where he believes the other is.
 * That may be wrong, and the body must show it that way. [weapon] is what he holds, which may be another than his kind brings,
 * and null means empty hands. [place] is where a tied man stands, because the world no longer lists him among its foes.
 */
data class Doing(val deed: Deed, val from: Long, val ticks: Int? = null, val target: Vec3? = null, val weapon: Weapon?, val place: Placement? = null)
