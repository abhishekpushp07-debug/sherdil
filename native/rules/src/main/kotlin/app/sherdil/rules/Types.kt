package app.sherdil.rules

/** Metres on the map. x points east and y points south. */
data class Vec2(val x: Double, val y: Double)

data class Size(val w: Double, val h: Double)

sealed interface Shape {
    /** Centred on x and y. */
    data class Circle(val x: Double, val y: Double, val r: Double) : Shape

    /** x and y are the north-west corner. */
    data class Box(val x: Double, val y: Double, val w: Double, val h: Double) : Shape
}

enum class Stance { STAND, CROUCH, PRONE }

/** The soldier the player controls. Heading is in radians, clockwise from north. */
class Soldier(val id: Long, var pos: Vec2, var hp: Double) {
    var heading = 0.0
    var stance = Stance.STAND

    fun copy() = Soldier(id, pos, hp).also {
        it.heading = heading
        it.stance = stance
    }

    internal fun digest(into: Digest) = with(into) {
        add(id)
        add(pos)
        add(hp)
        add(heading)
        add(stance)
    }
}

enum class Posture { OPEN, PEEK, SHIELD }

sealed interface Routine {
    data object Stand : Routine
    data class Patrol(val points: List<Vec2>) : Routine
}

class Foe(val id: Long, val kind: FoeKind, var pos: Vec2, var hp: Double, val routine: Routine) {
    var heading = 0.0
    var stance = Stance.STAND
    var posture = Posture.OPEN
    var aiming = false
    var surrendered = false

    fun copy() = Foe(id, kind, pos, hp, routine).also {
        it.heading = heading
        it.stance = stance
        it.posture = posture
        it.aiming = aiming
        it.surrendered = surrendered
    }

    internal fun digest(into: Digest) = with(into) {
        add(id)
        add(kind)
        add(pos)
        add(hp)
        add(heading)
        add(stance)
        add(posture)
        add(aiming)
        add(surrendered)
        when (routine) {
            Routine.Stand -> add(0)
            is Routine.Patrol -> addAll(routine.points) { add(it) }
        }
    }
}

class Civilian(val id: Long, var pos: Vec2) {
    fun copy() = Civilian(id, pos)

    internal fun digest(into: Digest) = with(into) {
        add(id)
        add(pos)
    }
}

class Item(val id: Long, val itemId: String, var pos: Vec2, var count: Int) {
    fun copy() = Item(id, itemId, pos, count)

    internal fun digest(into: Digest) = with(into) {
        add(id)
        add(itemId)
        add(pos)
        add(count)
    }
}

class Cover(val id: Long, val kind: CoverKind, val shape: Shape, var hp: Double) {
    fun copy() = Cover(id, kind, shape, hp)

    /** The shape never changes, so the id and the health say everything. */
    internal fun digest(into: Digest) = with(into) {
        add(id)
        add(hp)
    }
}

enum class Surface { GROUND, SNOW, WOOD, GRASS }

/** A patch of map with its surface and its height above sea level in metres. */
data class Zone(val shape: Shape, val surface: Surface, val ground: Double)

/** One tick of player intent. mx points east, my points south, each from -1 to 1. */
data class Input(
    val mx: Double = 0.0,
    val my: Double = 0.0,
    val sprint: Boolean = false,
    val stance: Stance? = null,
    val holdFire: Boolean = false,
    val tap: Long? = null,
)

/** Something that happened during one tick. Other modules add their own kinds. */
interface Event {
    /** The soldier died. */
    data object Lost : Event
}

enum class Status { PLAYING, WON, LOST }
