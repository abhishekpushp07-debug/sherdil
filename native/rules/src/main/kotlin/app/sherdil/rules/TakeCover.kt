package app.sherdil.rules

/** How far a piece of cover may be from the soldier's centre to its edge for him to use it, in metres. */
const val COVER_REACH = 0.8

/** How a soldier uses cover: not at all, hidden behind it, or up to look and shoot. */
enum class Guard { OPEN, DUCKED, PEEKING }

/** The piece of cover the soldier is using. The heading points from him to the piece. */
data class Shelter(val cover: Long, val heading: Double, val guard: Guard) {
    internal fun digest(into: Digest) = with(into) {
        add(cover)
        add(heading)
        add(guard)
    }
}

val Soldier.guard get() = shelter?.guard ?: Guard.OPEN

/** A piece of cover close enough to use, and the direction to its nearest point, one metre long. */
class Reach(val piece: Cover, val front: Vec2)

/** The nearest piece whose edge is within reach. The lowest id wins a tie. */
fun coverInReach(world: World, at: Vec2): Reach? = TODO("N012.02 for $world and $at")

/** Whether someone at this place faces the front of the cover or shield that this body is using. */
fun insideArc(world: World, body: Body, from: Vec2): Boolean = TODO("N012.04 for $world, $body and $from")
