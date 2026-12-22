package app.sherdil.ai.n026

import app.sherdil.rules.Foe
import app.sherdil.rules.Gun
import app.sherdil.rules.Vec2
import app.sherdil.rules.World

/** The men of one squad who are still in the world, lowest id first. */
data class Roster(val id: Long, val men: List<Long>)

/** An explosion of this tick, and the tick it left his hand. Nobody beyond the radius feels it. */
data class Blast(val by: Long, val at: Vec2, val radius: Double, val thrown: Long)

/** Everything morale asks of the phases below it. Tests hand in a small one of their own. */
interface Below {
    fun squads(world: World): List<Roster>

    /** Where men may enter and leave the map. */
    fun exits(world: World): List<Vec2>

    /** He knows about the soldier and is in the fight. A squad finds its nerve again only when nobody is. */
    fun engaged(world: World, foe: Foe): Boolean

    /** Moves him one tick along a path, at his running speed. */
    fun run(world: World, foe: Foe, to: Vec2)

    /** From now on he takes no orders, speaks to nobody and leaves his weapon alone. */
    fun stopFighting(world: World, foe: Foe)

    /** Takes the gun out of his hands, or answers null when he has none. */
    fun disarm(world: World, foe: Foe): Gun?

    /** He is alert again, with this gun. */
    fun rejoin(world: World, foe: Foe, gun: Gun)

    fun blasts(world: World): List<Blast>

    /** Where reinforcements came in this tick. */
    fun arrivals(world: World): List<Vec2>
}
