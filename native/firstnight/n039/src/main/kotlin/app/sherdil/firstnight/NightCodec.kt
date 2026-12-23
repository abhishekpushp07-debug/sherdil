package app.sherdil.firstnight

import app.sherdil.save.PartCodec
import app.sherdil.save.Place
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter

/** The ground of this mission for `Records`. A save from another edition of the night does not open. */
fun Mission.place() = Place(scenario, content = content)

/** Saves the facts of the night. The mission is not in the save, because [place] already refuses the save of another one. */
class NightCodec(private val mission: Mission) : PartCodec<Night> {
    override val name = Night.NAME
    override val version = 1

    override fun write(part: Night, to: SaveWriter) = with(to) {
        optional(part.arrived) { long(it) }
        optional(part.pressure) { long(it) }
        list(part.spots) { choice(it) }
        int(part.hutLoss)
        list(part.orders.entries) { (foe, goal) ->
            long(foe)
            point(goal)
        }
        flag(part.postHeld)
        optional(part.radioAt) { point(it) }
        optional(part.scoutAt) { point(it) }
        flag(part.clueSeen)
        flag(part.radioHeld)
        flag(part.lit)
        choice(part.floor)
        optional(part.holding) { long(it) }
        int(part.heldTicks)
        double(part.health)
        flag(part.cacheFound)
        int(part.coverKills)
    }

    override fun read(from: SaveReader, version: Int) = Night(mission).apply {
        with(from) {
            arrived = optional { long() }
            pressure = optional { long() }
            spotStates.clear()
            spotStates += list { choice(SpotState.entries) }
            hutLoss = int()
            givenOrders += list { long() to point() }
            postHeld = flag()
            radioAt = optional { point() }
            scoutAt = optional { point() }
            clueSeen = flag()
            radioHeld = flag()
            lit = flag()
            floor = choice(Floor.entries)
            holding = optional { long() }
            heldTicks = int()
            health = double()
            cacheFound = flag()
            coverKills = int()
        }
    }
}
