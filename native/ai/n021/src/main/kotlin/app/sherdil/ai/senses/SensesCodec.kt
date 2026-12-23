package app.sherdil.ai.senses

import app.sherdil.save.PartCodec
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter

/** Saves what every foe knows. The writer and the reader name the same values in the same order. */
object SensesCodec : PartCodec<Senses> {
    override val name get() = Senses.NAME
    override val version get() = 1

    override fun write(part: Senses, to: SaveWriter) = with(to) {
        list(part.byFoe.toSortedMap().entries) { (id, sense) ->
            long(id)
            sense(sense)
        }
        flag(part.rolling)
        list(part.threats) { long(it) }
    }

    override fun read(from: SaveReader, version: Int) = Senses().also {
        from.list { it.byFoe[long()] = sense() }
        it.rolling = from.flag()
        it.threats = from.list { long() }
    }

    private fun SaveWriter.sense(sense: Sense) {
        double(sense.aware)
        double(sense.base)
        double(sense.noticeFactor)
        flag(sense.asleep)
        flag(sense.far)
        flag(sense.seesNow)
        optional(sense.lastSeen) { point(it) }
        optional(sense.lastSeenHeading) { double(it) }
        optional(sense.lastSeenTick) { long(it) }
        int(sense.unseenTicks)
        optional(sense.heard) {
            point(it.at)
            long(it.tick)
            double(it.radius)
            double(it.blur)
        }
    }

    private fun SaveReader.sense() = Sense().also {
        it.aware = double()
        it.base = double()
        it.noticeFactor = double()
        it.asleep = flag()
        it.far = flag()
        it.seesNow = flag()
        it.lastSeen = optional { point() }
        it.lastSeenHeading = optional { double() }
        it.lastSeenTick = optional { long() }
        it.unseenTicks = int()
        it.heard = optional { Heard(at = point(), tick = long(), radius = double(), blur = double()) }
    }
}
