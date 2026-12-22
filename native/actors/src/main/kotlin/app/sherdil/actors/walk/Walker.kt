package app.sherdil.actors.walk

import app.sherdil.rules.Body
import app.sherdil.rules.Surface
import app.sherdil.rules.World

enum class Side { LEFT, RIGHT }

/** A foot met the ground during this tick. Sound and snow prints use it. */
data class Contact(val foot: Side, val at: P3, val surface: Surface, val tick: Long)

/** Moves one body's limbs by what the finished ticks of the world show. It only reads the world. */
class Walker(val id: Long, private val build: Build = Build(), private val seed: Long = 0) {
    /** Steps covered since the start. It grows only with ground really covered. */
    var phase = 0.0
        private set

    /** The feet that landed in the last observed tick. */
    var contacts: List<Contact> = emptyList()
        private set
    private var body: Body? = null

    /** Call once after every finished tick. The same tick again changes nothing. */
    fun observe(world: World) {
        body = if (world.soldier.id == id) world.soldier else world.foe(id)
    }

    /** The figure a share of the way from the tick before to the last one. */
    fun sample(fraction: Double): Figure {
        val at = checkNotNull(body) { "Observe a tick first" }.pos
        return Figure(Joint.entries.associateWith { P3(at.x, 0.0, at.y) }, emptySet())
    }
}
