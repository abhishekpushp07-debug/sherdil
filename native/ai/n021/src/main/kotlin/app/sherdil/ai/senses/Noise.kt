package app.sherdil.ai.senses

import app.sherdil.rules.Gait
import app.sherdil.rules.Stance
import app.sherdil.rules.Steps
import app.sherdil.rules.Surface
import app.sherdil.rules.loudness

/** Metres that a footstep carries. */
fun stepRadius(stance: Stance, gait: Gait, surface: Surface) =
    if (gait == Gait.STILL) 0.0 else Steps.noise(stance, gait) * surface.loudness

/** Everything loud except steps and shots, with the metres it carries. A shot carries as far as its weapon says. */
enum class Sound(val radius: Double) {
    BLAST(150.0), QUIET_DOOR(4.0), KICKED_DOOR(25.0), GLASS(20.0), STONE(12.0), RELOAD(5.0), ROLL(14.0), PICKUP(8.0)
}

/** Every container has its own noise, but none is quieter or louder than these limits. */
fun containerRadius(metres: Double) = metres.coerceIn(8.0, 15.0)
