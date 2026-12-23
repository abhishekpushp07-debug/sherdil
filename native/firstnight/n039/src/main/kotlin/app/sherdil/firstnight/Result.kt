package app.sherdil.firstnight

import app.sherdil.ai.n026.Deed
import app.sherdil.ai.n026.DeedKind
import app.sherdil.ai.n026.Grade
import app.sherdil.ai.n026.Harmed
import app.sherdil.ai.n026.Tied
import app.sherdil.ai.n026.gradeAfter
import app.sherdil.ai.n026.izzatAfter
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Status
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.hostile

/** What the result screen shows. Everything but the goals covers the whole sitting, with the parts he had to play again. */
data class NightResult(
    val status: Status,
    val grade: Grade,
    val ticks: Int,
    /** No weapon means a device or a grenade. */
    val kills: Map<Weapon?, Int>,
    val shots: Int,
    val hits: Int,
    val silentKills: Int,
    val damageTaken: Double,
    val retries: Int,
    val deeds: List<Deed>,
    val goals: Goals,
) {
    val accuracy get() = if (shots == 0) 0.0 else hits.toDouble() / shots
}

/** Counts from the events of each tick. It lives outside the world, so a retry takes nothing back. */
internal class Tally {
    private var ticks = 0
    private val kills = linkedMapOf<Weapon?, Int>()
    private var shots = 0
    private var hits = 0
    private var silentKills = 0
    private var damageTaken = 0.0
    private val deeds = linkedSetOf<Deed>()
    private val settled = hashSetOf<Deed>()

    fun count(world: World) {
        ticks++
        val soldier = world.soldier.id
        for (event in world.events) when (event) {
            is Event.Shot -> if (event.who == soldier) shots++
            is Event.Hit -> when {
                event.target == soldier -> damageTaken += event.damage
                event.who == soldier && event.cause == Cause.BULLET -> hits++
            }
            is Event.Kill -> if (event.who == soldier && event.target != soldier) {
                kills.merge(event.weapon, 1, Int::plus)
                if (isSilent(world, event)) silentKills++
            }
            is Harmed -> deeds += Deed(event.who, DeedKind.HARM)
            is Tied -> deeds += Deed(event.who, DeedKind.TIE)
        }
    }

    fun result(world: World, retries: Int) = NightResult(
        world.status, gradeAfter(Grade.S, deeds.toList()), ticks, kills.toMap(), shots, hits, silentKills, damageTaken,
        retries, deeds.toList(), world.nightView().goals,
    )

    fun settleDeeds(izzat: Int) = izzatAfter(izzat, deeds.filter(settled::add))
}

/** A blade makes no sound. Anything else is heard by everyone its noise reaches. */
private fun isSilent(world: World, kill: Event.Kill) = kill.cause == Cause.BLADE || world.events.none { noise ->
    noise is Event.Noise && noise.at == kill.from && world.foes.any { it.hostile && distance(it.pos, noise.at) <= noise.radius }
}
