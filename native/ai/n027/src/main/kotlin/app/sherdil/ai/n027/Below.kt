package app.sherdil.ai.n027

import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** Everything the director asks of the phases below it. Tests hand in a small one of their own. */
interface Below {
    /** Squads whose time has come and who are not in the world yet, in the order they should arrive. */
    fun due(world: World): List<DueSquad>

    /** Puts one man on each spot and takes the squad off the due list. */
    fun arrive(world: World, squad: DueSquad, spots: List<Vec2>)
}

/** A squad that may come in at any of these entries. The one nearest its caller is best. */
data class DueSquad(val id: Long, val caller: Vec2, val entries: List<Vec2>, val men: Int) {
    init {
        require(men in 1..MOST_MEN) { "Squad $id has $men men, not 1 to $MOST_MEN" }
    }

    companion object {
        /** One at the entry and two rings of men round it. */
        const val MOST_MEN = 1 + 2 * DIRECTIONS
    }
}
