package app.sherdil.ai.n027

import app.sherdil.save.PartCodec
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter

/** Keeps what the director remembers in a saved run. Raise the version when the order below changes. */
object DirectorCodec : PartCodec<Director> {
    override val name = Director.NAME
    override val version = 1

    override fun write(part: Director, to: SaveWriter) = with(to) {
        double(part.intensity)
        long(part.lastFight)
        optional(part.easedAt) { long(it) }
        list(part.lived.entries) { (id, tick) ->
            long(id)
            long(tick)
        }
        list(part.wounded) { long(it) }
    }

    override fun read(from: SaveReader, version: Int) = Director().also {
        with(from) {
            it.intensity = double()
            it.lastFight = long()
            it.easedAt = optional { long() }
            it.lived += list { long() to long() }
            it.wounded += list { long() }
        }
    }
}
