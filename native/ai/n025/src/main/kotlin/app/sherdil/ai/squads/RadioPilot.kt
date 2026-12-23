package app.sherdil.ai.squads

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Pilot
import app.sherdil.rules.hostile

/** Asks for a radio man whenever the soldier sees one, before he can call for help. In everything else the other pilot plays. */
fun radioPilot(base: Pilot): Pilot = { world ->
    val input = base(world)
    val radio = world.visible.find { id -> world.foe(id)?.let { it.kind == FoeKind.RADIOWALA && it.hostile } == true }
    if (radio == null) input else input.copy(tap = radio)
}
