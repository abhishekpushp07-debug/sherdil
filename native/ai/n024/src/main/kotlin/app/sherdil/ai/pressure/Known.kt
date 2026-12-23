package app.sherdil.ai.pressure

import app.sherdil.ai.fight.Avoid
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Hearing
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.Sound
import app.sherdil.rules.Foe
import app.sherdil.rules.World
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus

/** Where one man knows the soldier was, on a floor how high, which way he faced there, and since which tick he has known no better. */
internal data class Known(val front: Avoid, val tick: Long, val raised: Double = 0.0) {
    val at get() = front.at
}

/** A shot whose place he heard exactly. Steps and shouts carry less far, a blast farther, and a wall blurs the place. */
private val Heard.isShot get() = blur == 0.0 && radius >= Hearing.ALARM_METRES && radius < Sound.BLAST.radius

/** The senses do not keep the height of the floor he was seen on. */
internal fun rememberFloors(world: World) {
    val floors = Pressure.of(world).floors
    floors -= floors.keys - world.foes.map { it.id }.toSet()
    for (foe in world.foes) if (Senses.of(world)[foe].lastSeenTick == world.tick) {
        val raised = world.lies(world.soldier.pos, world.soldier.raised)
        if (raised > 0.0) floors[foe.id] = raised else floors -= foe.id
    }
}

/** The senses keep only the last sound, so a step would hide the shot before it. Whoever hears one takes it that it was meant for him. */
internal fun rememberShots(world: World) {
    val shots = Pressure.of(world).shots
    // When his search is over he forgets it.
    shots -= shots.keys - world.foes.filter { isAlarmed(world, it) }.map { it.id }.toSet()
    for (foe in world.foes) {
        val heard = Senses.of(world)[foe].heard?.takeIf { it.tick == world.tick && it.isShot } ?: continue
        shots[foe.id] = Known(Avoid(heard.at, headingOf(foe.pos - heard.at)), heard.tick, world.lies(heard.at, world.soldier.raised))
    }
}

/** The newest place at which he saw the soldier or heard him fire. Who sees him looks in every tick, so no shot is newer. */
internal fun newest(world: World, foe: Foe): Known? {
    val sense = Senses.of(world)[foe]
    val shot = Pressure.of(world).shots[foe.id]
    val at = sense.lastSeen ?: return shot
    val seen = checkNotNull(sense.lastSeenTick)
    if (shot != null && shot.tick > seen) return shot
    // Whoever does not know which way he faced takes it that he faced him.
    return Known(Avoid(at, sense.lastSeenHeading ?: headingOf(foe.pos - at)), seen, Pressure.of(world).floors[foe.id] ?: 0.0)
}
