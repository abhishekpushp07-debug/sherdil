package app.sherdil.ai.senses

import app.sherdil.rules.Gait
import app.sherdil.rules.Stance
import app.sherdil.rules.Steps
import app.sherdil.rules.Surface
import app.sherdil.rules.loudness

/** Metres that a footstep carries. */
fun stepRadius(stance: Stance, gait: Gait, surface: Surface) =
    if (gait == Gait.STILL) 0.0 else Steps.noise(stance, gait) * surface.loudness
