package app.sherdil.ai.squads

import app.sherdil.rules.SquadRole
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.minus

/** Divides the line of every squad that fights. The halves stay as they are until a man joins or leaves the line. */
internal fun Squads.splitLines(world: World) {
    val active = activeFoes(world)
    for (squad in all) {
        val target = squad.lastKnown?.place
        val line = if (squad.state != Mood.ENGAGED || target == null) emptyList()
        else squad.members.filter { it.id in active && it.job == SquadRole.LINE && it.contact != null }
        if (line == squad.members.filter { it.half != null }) continue

        for (member in squad.members) {
            member.half = null
            member.order = null
        }
        if (target == null) continue
        val places = line.associateWith { active.getValue(it.id).pos }
        val ahead = target - Vec2(places.values.sumOf { it.x } / line.size, places.values.sumOf { it.y } / line.size)
        // How far to the right he stands, as seen by a man who faces the target.
        val fromLeft = line.sortedBy { ahead.x * places.getValue(it).y - ahead.y * places.getValue(it).x }
        for ((index, member) in fromLeft.withIndex()) {
            // The larger half fires first, so one man alone fires.
            val left = index < (line.size + 1) / 2
            member.half = if (left) Half.LEFT else Half.RIGHT
            member.order = if (left) Order.FIRE else Order.MOVE
        }
    }
}
