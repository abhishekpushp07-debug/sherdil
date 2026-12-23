package app.sherdil.ai.squads

import app.sherdil.ai.minds.State
import app.sherdil.ai.senses.Noticed
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Rng
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Man 1 sees the soldier and shouts. Eleven others stand behind a high wall, at any distance from him, and can learn of
 * it only from somebody else. What each should learn, and when, is worked out here from the distances alone. Everybody
 * learns the place man 1 saw, and whoever learned nothing never stirs.
 */
class LearnRun {
    private enum class By { SHOUT, RADIO, RELAY }

    private data class Learned(val tick: Long, val by: By)

    private class Row(val metres: Double, val mate: Boolean, val radio: Boolean, val got: Learned?, val want: Learned?, val shouted: Long) {
        override fun toString() = "%7.2f m  %-5s  %-5s  ".format(metres, if (mate) "same" else "other", if (radio) "radio" else "-") +
            (got?.let { "tick ${it.tick} (${it.tick - shouted} later) by ${it.by}" } ?: "nothing") + if (got == want) "" else "  WRONG, expected $want"
    }

    @Test
    fun `Run · two hundred seeds and distant squads learn only by radio`() {
        val rows = eachSeed(1L..200L, ::play)
        val shown = rows.indexOfFirst { men -> By.entries.all { by -> men.any { it.got?.by == by } } }
        println("seed ${shown + 1}: metres from the shouter, squad, radio, learned")
        rows[maxOf(shown, 0)].sortedBy { it.metres }.forEach(::println)
        val all = rows.flatten()
        for ((group, men) in all.groupBy { Triple(it.mate, it.radio, it.metres <= SquadTable.SHOUT_METRES) }.toSortedMap(compareBy({ !it.first }, { !it.second }, { !it.third }))) {
            val (mate, radio, near) = group
            println("${if (mate) "same" else "other"} squad, ${if (radio) "radio" else "no radio"}, ${if (near) "within" else "beyond"} 25 m: ${men.size} men, " +
                men.groupingBy { it.got?.run { "$by after ${tick - it.shouted}" } ?: "nothing" }.eachCount().toSortedMap())
        }
        val wrong = all.filter { it.got != it.want }
        wrong.take(10).forEach(::println)
        // The table proves nothing when nobody stood at the edge, or when a way of learning never came up.
        val mates = all.filter { it.mate && !it.radio }
        val edge = listOf(24.99, 25.01).map { metres -> mates.count { abs(it.metres - metres) < 0.001 } }
        val ways = By.entries.map { by -> all.count { it.got?.by == by } }
        val silent = all.count { !it.mate && !it.radio && it.metres <= SquadTable.SHOUT_METRES && it.got == null }
        println("a centimetre inside the edge=${edge[0]} outside=${edge[1]} shout, radio, relay=$ways strangers in earshot who learned nothing=$silent")
        val sound = wrong.isEmpty() && (edge + ways + silent).all { it >= 50 }
        println("arena learn: ${if (sound) "OK" else "FAIL"} checked ${all.size}, wrong ${wrong.size}")
        assertTrue(sound)
    }

    private fun play(seed: Long): List<Row> {
        val rng = Rng(seed)
        val shouter = man(1, 50.0, 60.0, if (rng.below(2) == 0) FoeKind.RADIOWALA else FoeKind.BANDOOKCHI)
        val bare = walled("bare").world(seed)
        val men = mutableListOf(shouter)
        // A mate and a stranger stand a centimetre inside his reach and a mate a centimetre outside. The others may stand anywhere.
        for (id in 2L..12L) {
            val metres = when (id) { 2L, 4L -> 24.99; 3L -> 25.01; else -> null }
            val at = generateSequence {
                if (metres == null && id % 2 == 0L) Vec2(rng.between(57.0, 195.0), rng.between(52.0, 195.0))
                else rng.between(0.2, 1.4).let { shouter.pos + Vec2(cos(it), sin(it)) * (metres ?: rng.between(5.0, 60.0)) }
            }.first { at -> at.y > 52.0 && !plainSight(bare, bare.soldier.pos, at) && men.none { distance(it.pos, at) < 1.5 } }
            val kind = if (metres != null) FoeKind.BANDOOKCHI else rng.pick(listOf(FoeKind.BANDOOKCHI, FoeKind.DHAAVA, FoeKind.RADIOWALA, FoeKind.SARDAR))
            men += ScenarioFoe(id, kind, at)
        }
        val squads = men.associate { it.id to when { it.id <= 3 -> 1L; it.id == 4L -> 2L; else -> 1L + rng.below(4) } }
        val scenario = walled("learn", *men.toTypedArray())
            .with(SquadPlan(squads.entries.groupBy({ it.value }, { it.key }).map { (id, members) -> PlannedSquad(id, members) }))
        val world = scenario.world(seed)
        val shouted = world.tick + 18
        // Once man 1 has called out, the soldier slips away, or the men who come round the wall would see him too and shout themselves.
        val log = (play(world, 19) + run {
            world.soldier.pos = Vec2(190.0, 20.0)
            play(world, 60)
        }).toMutableList()
        // The report has just been delivered, and a squad forgets again at once when none of its men knows anything.
        for (squad in Squads.of(world).all) assertEquals(squad.members.any { it.contact != null }, squad.lastKnown != null, "Seed $seed, squad ${squad.id} at the report")
        log += play(world, 20)
        assertEquals(shouted to 1L, log.only<Shout>().first().let { (tick, shout) -> tick to shout.who })

        val want = expected(men, squads, shouted)
        for ((_, words) in log.only<Told>()) assertEquals(SEEN to shouted, words.contact.place to words.contact.seen, "Seed $seed: what man ${words.receiver} was told")
        val got = log.only<Told>().groupBy { it.second.receiver }.mapValues { (_, told) ->
            val (tick, words) = told.first()
            val shout = log.only<Shout>().find { it.first == tick && it.second.contact.message == words.contact.message }?.second
            val radio = log.only<Radio>().filter { it.second.contact.message == words.contact.message }
            if (radio.isNotEmpty()) assertEquals(listOf(RadioStage.START, RadioStage.DONE), radio.map { it.second.stage })
            Learned(tick, if (shout == null) By.RADIO.also { checkNotNull(radio.firstOrNull()) } else if (shout.relays == null) By.SHOUT else By.RELAY)
        }
        assertEquals(got.keys + 1L, log.only<Noticed>().map { it.second.foe }.toSet(), "Seed $seed: the men who noticed anything")
        // Whoever holds a contact was told of it and is alarmed. Nobody but man 1 ever saw or heard anything himself.
        for (member in Squads.of(world).all.flatMap { it.members }.filter { it.id != 1L }) {
            val who = "Seed $seed, man ${member.id}"
            assertEquals(if (member.id in got) SEEN else null, member.contact?.place, who)
            assertEquals(member.id !in got, world.state(member.id) == State.Routine, "$who is ${world.state(member.id)}")
        }
        return men.drop(1).map { Row(distance(shouter.pos, it.pos), squads[it.id] == 1L, it.kind.hasRadio, got[it.id], want[it.id], shouted) }
    }

    /** A shout reaches his own squad within 25 m at once. Two seconds later the radio reaches every radio, and each of those men tells his own squad within 25 m. */
    private fun expected(men: List<ScenarioFoe>, squads: Map<Long, Long>, shouted: Long): Map<Long, Learned> {
        fun hears(from: ScenarioFoe, to: ScenarioFoe) = from !== to && squads[from.id] == squads[to.id] && distance(from.pos, to.pos) <= 25.0
        val first = men.drop(1).filter { hears(men[0], it) }
        val known = first.associateTo(mutableMapOf()) { it.id to Learned(shouted, By.SHOUT) }
        if ((first + men[0]).none { it.kind.hasRadio }) return known
        val done = shouted + 60
        val reached = men.drop(1).filter { it.kind.hasRadio && it.id !in known }
        for (man in reached) known[man.id] = Learned(done, By.RADIO)
        for (man in reached.filter { squads[it.id] != 1L }) for (mate in men) if (hears(man, mate)) known.getOrPut(mate.id) { Learned(done, By.RELAY) }
        return known
    }

    private companion object {
        /** Where the soldier stands while man 1 looks at him. */
        val SEEN = Vec2(50.0, 40.0)
    }
}
