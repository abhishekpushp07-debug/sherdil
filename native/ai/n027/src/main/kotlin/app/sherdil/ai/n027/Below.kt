package app.sherdil.ai.n027

import app.sherdil.rules.Foe
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.hostile

/** What a living foe is to the soldier, from no part in the fight at all to shooting at him. */
enum class Threat {
    /** He runs for a way out, has given up or is tied. */
    OUT, CALM, SUSPICIOUS, ALERT, FIGHTING
}

/** Everything the director asks of the phases below it. Tests hand in a small one of their own. */
interface Below {
    fun threat(world: World, foe: Foe): Threat

    /** A far foe does not look, plan or fight. He still hears. */
    fun isFar(world: World, foe: Foe): Boolean

    fun setFar(world: World, foe: Foe, far: Boolean)

    /**
     * Lets a calm man live this many ticks of his routine at once: he walks straight on, pauses and turns, and looks
     * for nobody. A near man lives through the same code one tick at a time, so both take the same way.
     */
    fun walkRoutine(world: World, foe: Foe, ticks: Int)

    /** While true, no new flank, push or grenade starts. Running ones finish. */
    fun holdPushes(world: World, hold: Boolean)

    /** Squads whose time has come and who are not in the world yet, in the order they should arrive. */
    fun due(world: World): List<DueSquad>

    /** Puts one man on each spot and takes the squad off the due list. */
    fun arrive(world: World, squad: DueSquad, spots: List<Vec2>)
}

/** The dead and those who gave up are out of the fight, whatever the phases below still say. */
internal fun Below.threatOf(world: World, foe: Foe) = if (foe.hostile) threat(world, foe) else Threat.OUT

/** A squad that may come in at any of these entries. The one nearest its caller is best. */
data class DueSquad(
    val id: Long,
    val caller: Vec2,
    val entries: List<Vec2>,
    val men: Int,
    /** The tick from which it was ready to arrive. */
    val since: Long,
    /** Help that may wait while the fight is hot. The story's own squads never wait for that. */
    val optional: Boolean = true,
) {
    init {
        require(men in 1..MOST_MEN) { "Squad $id has $men men, not 1 to $MOST_MEN" }
    }

    companion object {
        /** One at the entry and two rings of men round it. */
        const val MOST_MEN = 1 + 2 * DIRECTIONS
    }
}
