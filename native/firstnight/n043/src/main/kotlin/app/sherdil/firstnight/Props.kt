package app.sherdil.firstnight

import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** What the picture shows of the scout's radio and of the signal fire. The marker is NightView.target. */
data class Props(
    /** The radio in the snow, and the sign that he carries it. From the moment it lies there it is always one of the two. */
    val radioOnGround: Vec2?,
    val radioCarried: Boolean,
    /** How far his lighting movement is, from 0 to 1. It is back at 0 when the hold breaks or he falls. */
    val lighting: Double,
    val flame: Boolean,
)

fun World.props() = with(Night.of(this)) {
    Props(
        radioOnGround = radioAt.takeUnless { radioHeld },
        radioCarried = radioHeld,
        lighting = if (lit) 1.0 else if (status == Status.PLAYING && holding == mark.fire) nightView().progress else 0.0,
        flame = lit,
    )
}
