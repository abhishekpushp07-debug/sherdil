package app.sherdil.watch

import app.sherdil.actors.walk.Contact
import app.sherdil.ai.fight.Fighting
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Acted
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Tell
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.length
import app.sherdil.rules.guard
import kotlin.math.roundToInt

/** How long a finished act stays on his label, so that an eye can catch it. */
private const val ACT_TICKS = TICKS_PER_SECOND / 3

/** What a judge may know about one foe after a tick. [believes] is where he thinks the soldier is, or where he heard something. */
class Note(
    val foe: Foe, val state: String, val pose: String, val believes: Vec2?, val spot: Vec2?,
    /** The act he warns of, and the one he has just done. */
    val warns: Act?, val does: Act?,
) {
    val dead = foe.hp <= 0
    val name = if (foe.kind == FoeKind.SARDAR) "Mukhiya" else foe.kind.id

    override fun toString() = listOfNotNull(
        "${foe.id} $name", if (dead) "DEAD" else null, "at %.1f, %.1f".format(foe.pos.x, foe.pos.y),
        "heading %.0f".format(Math.toDegrees(foe.heading).mod(360.0)), "${foe.stance}", "health %.0f".format(foe.hp), state, "pose $pose",
        believes?.let { "believes %.1f, %.1f".format(it.x, it.y) }, spot?.let { "spot %.1f, %.1f".format(it.x, it.y) },
        warns?.let { "WARNS $it" }, does?.let { "DOES $it" },
        if (foe.aims) "aims" else null, if (foe.surrendered) "surrendered" else null,
    ).joinToString("  ")
}

/** Reads each finished tick for the labels and the log. */
class Watcher {
    private val warnings = mutableMapOf<Long, Pair<Act, Long>>()
    private val acts = mutableMapOf<Long, Pair<Act, Long>>()

    fun observe(world: World): List<Note> {
        for (event in world.events) when (event) {
            is Tell -> warnings[event.who] = event.act to world.tick + (event.seconds * TICKS_PER_SECOND).roundToInt()
            is Acted -> {
                warnings -= event.who
                acts[event.who] = event.act to world.tick + ACT_TICKS
            }
        }
        val minds = Minds.of(world)
        // Asking for a fighter who has not fought yet stores one, so a copy is asked.
        val fighting = Fighting.of(world.copy())
        fun Map<Long, Pair<Act, Long>>.now(foe: Foe) = get(foe.id)?.takeIf { world.tick < it.second && foe.hp > 0 }?.first
        return world.foes.map { foe ->
            val mind = minds[foe]
            Note(foe, mind.state::class.simpleName!!, mind.pose.name, mind.state.place, fighting[foe].spot?.at, warnings.now(foe), acts.now(foe))
        }
    }
}

private val State.place get() = when (this) {
    State.Routine -> null
    is State.Suspicious -> spot
    is State.Alert -> lastKnown
    is State.Combat -> lastKnown
    is State.Lost -> lastKnown
}

/** One line for each man and one for each thing that happened in the tick. [landed] are the feet of the soldier that met the ground. */
fun tickLog(world: World, notes: List<Note>, landed: List<Contact>) = buildString {
    val soldier = world.soldier
    appendLine("tick ${world.tick}  %.2f s".format(world.tick * DT))
    appendLine("  soldier  at %.1f, %.1f  heading %.0f  ${soldier.stance}  ${soldier.gait}  ${soldier.guard}  health %.0f  speed %.2f".format(soldier.pos.x, soldier.pos.y, Math.toDegrees(soldier.heading).mod(360.0), soldier.hp, soldier.velocity.length))
    for (note in notes) appendLine("  $note")
    for (contact in landed) appendLine("  footfall ${contact.foot}  at %.2f, %.2f".format(contact.at.x, contact.at.z))
    for (event in world.events) if (event !is Event.Noise) appendLine("  > $event")
}
