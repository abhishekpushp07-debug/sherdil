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
}

class Civilian(val id: Long, var pos: Vec2)

class Item(val id: Long, val itemId: String, var pos: Vec2, var count: Int)

class Cover(val id: Long, val kind: CoverKind, val shape: Shape, var hp: Double)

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
