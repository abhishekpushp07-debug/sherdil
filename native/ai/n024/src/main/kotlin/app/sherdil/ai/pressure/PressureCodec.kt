package app.sherdil.ai.pressure

import app.sherdil.ai.fight.Avoid
import app.sherdil.ai.fight.Spot
import app.sherdil.save.PartCodec
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter

/** Keeps what this phase remembers in a saved run. Raise the version when the order below changes. */
object PressureCodec : PartCodec<Pressure> {
    override val name = "n024"
    override val version = 4

    override fun write(part: Pressure, to: SaveWriter) = with(to) {
        flag(part.hold)
        list(part.strains.entries) { (who, strain) ->
            long(who)
            double(strain.value)
            long(strain.since)
        }
        list(part.live) {
            long(it.by)
            point(it.from)
            point(it.landing)
            long(it.thrownTick)
            double(it.raised)
        }
        optional(part.spell) {
            point(it.at)
            long(it.since)
            long(it.lastDown)
        }
        optional(part.lastTry) { long(it) }
        optional(part.windUp) {
            long(it.by)
            point(it.target)
            double(it.raised)
        }
        optional(part.lastPush) { long(it) }
        list(part.used.entries) { (who, count) ->
            long(who)
            int(count)
        }
        list(part.flanks.entries) { (who, flank) ->
            long(who)
            point(flank.front.at)
            double(flank.front.heading)
            optional(flank.goal) { point(it) }
            flag(flank.runs)
            int(flank.ticks)
            flag(flank.yelled)
        }
        list(part.pushes.entries) { (who, spot) ->
            long(who)
            long(spot.cover)
            point(spot.at)
            point(spot.peek)
        }
        list(part.hurt.entries) { (who, hurt) ->
            long(who)
            optional(hurt.goal) { point(it) }
            int(hurt.quiet)
        }
        list(part.healed) { long(it) }
        list(part.shots.entries) { (who, shot) ->
            long(who)
            point(shot.at)
            double(shot.front.heading)
            long(shot.tick)
            double(shot.raised)
        }
        list(part.floors.entries) { (who, raised) ->
            long(who)
            double(raised)
        }
    }

    override fun read(from: SaveReader, version: Int) = Pressure().also {
        with(from) {
            // Until the fourth version everything lay on the ground.
            fun raised() = if (version >= 4) double() else 0.0
            it.hold = flag()
            it.strains += list { long() to Strain(double(), long()) }
            it.live += list { Grenade(long(), point(), point(), long(), raised()) }
            it.spell = optional { Spell(point(), long(), long()) }
            it.lastTry = optional { long() }
            it.windUp = optional { WindUp(long(), point(), raised()) }
            it.lastPush = optional { long() }
            it.used += list { long() to int() }
            it.flanks += list { long() to Flank(Avoid(point(), double()), optional { point() }, flag(), int(), flag()) }
            it.pushes += list { long() to Spot(long(), point(), point()) }
            it.hurt += list { long() to Hurt(optional { point() }, int()) }
            if (version >= 2) it.healed += list { long() }
            if (version >= 3) it.shots += list { long() to Known(Avoid(point(), double()), long(), raised()) }
            if (version >= 4) it.floors += list { long() to double() }
        }
    }
}
