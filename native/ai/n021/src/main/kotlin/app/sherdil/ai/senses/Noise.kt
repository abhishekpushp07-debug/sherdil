package app.sherdil.ai.senses

import app.sherdil.rules.Action
import app.sherdil.rules.Event
import app.sherdil.rules.World

/** Everything loud except steps and shots, with the metres it carries. A shot carries as far as its weapon says. */
enum class Sound(val radius: Double) {
    BLAST(150.0), QUIET_DOOR(4.0), KICKED_DOOR(25.0), GLASS(20.0), STONE(12.0), RELOAD(5.0), ROLL(14.0), PICKUP(8.0), HEAL(5.0)
}

/** Every container has its own noise, but none is quieter or louder than these limits. */
fun containerRadius(metres: Double) = metres.coerceIn(8.0, 15.0)

/** The rules say when a reload, a pickup, healing or a roll begins. This gives each of them its noise, once and at the soldier. */
internal fun makeNoise(world: World) {
    val soldier = world.soldier
    val senses = Senses.of(world)
    fun sound(sound: Sound) { world.events += Event.Noise(soldier.id, soldier.pos, sound.radius, soldier.raised) }

    if (world.events.any { it is Event.ReloadStarted }) sound(Sound.RELOAD)
    if (world.events.any { it is Event.Picked }) sound(Sound.PICKUP)
    if (world.events.any { it is Event.HealStarted }) sound(Sound.HEAL)
    val rolling = soldier.action is Action.Roll
    if (rolling && !senses.rolling) sound(Sound.ROLL)
    senses.rolling = rolling
}
