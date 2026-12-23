package app.sherdil.rules.scenarios

import app.sherdil.rules.Scenario

/** Every scenario a tool or a test can open by name. */
val SCENARIOS: Map<String, () -> Scenario> = mapOf(
    "range" to ::range,
    "sight" to ::sight,
    "loot" to ::loot,
    "takecover" to ::takeCover,
    "crowd" to ::crowd,
)
