package app.sherdil.watch

import app.sherdil.ai.n026.tools.breakingScene
import app.sherdil.ai.n026.tools.steadyPlayer
import app.sherdil.ai.n027.withDirector
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** A run of the real game that plays the same way every time, and the place from which all of it can be seen. */
class Take(val name: String, val seed: Long, val world: World, private val rules: Rules, val high: () -> High, private val pilot: (World) -> Input) {
    fun step() = rules.step(world, pilot(world))
}

val TAKES: Map<String, () -> Take> = mapOf(
    // One soldier behind sandbags against a squad of eight under their lamps.
    "breaking" to { Take("breaking", 14, breakingScene().world(14), Rules.BASE.withDirector(), { High(Vec2(53.0, 41.0), 47.0, 80.0) }, steadyPlayer()) },
)
