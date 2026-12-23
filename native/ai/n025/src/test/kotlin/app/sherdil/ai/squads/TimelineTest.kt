package app.sherdil.ai.squads

import app.sherdil.ai.minds.Changed
import app.sherdil.ai.minds.State
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

/** One cause and its effect in a fight. The message id joins the two, and the last tick is when it was delivered. */
private data class Link(val from: String, val to: String, val message: Long, val at: Long, val delivered: Long, val men: List<Long>) {
    val name get() = "$from to $to"
    override fun toString() = "message $message: $name, tick $at to $delivered, men $men"
}

/** The names of all links a whole fight has. */
private val WHOLE = listOf("shout to alert", "radio to alert", "call to arrival", "arrival to alert")

class TimelineTest {
    private val help = listOf(FoeKind.SARDAR, FoeKind.BANDOOKCHI)
    private val away = Vec2(190.0, 20.0)
    private val door = Vec2(150.0, 100.0)

    /** Man 1 sees the soldier. Man 2 is a mate in earshot, and the radio man 3 and his mate 4 are ninety metres away. */
    private val scenario = walled(
        "timeline", man(1, 50.0, 60.0, FoeKind.RADIOWALA), man(2, 70.0, 60.0), man(3, 140.0, 60.0, FoeKind.RADIOWALA), man(4, 150.0, 60.0),
    ).with(SquadPlan(
        listOf(PlannedSquad(1, listOf(1, 2)), PlannedSquad(2, listOf(3, 4))),
        listOf(EntryPoint(1, door, EntryKind.DOOR)), Reinforcements(listOf(help)),
    ))

    private fun fight(): Pair<World, List<Pair<Long, Event>>> {
        val world = scenario.world(1)
        val rules = real.withArrivals()
        val log = play(world, 400, rules).toMutableList()
        // The call is out. Now he slips away, so that nobody who comes sees him himself.
        world.soldier.pos = away
        return world to log + play(world, 1_900, rules)
    }

    /** Joins every message to what it did. A message that did nothing, or an alarm that cannot be traced to one, is an error. */
    private fun timeline(world: World, log: List<Pair<Long, Event>>): List<Link> {
        val alarms = log.only<Changed>().filter { (_, change) -> change.to is State.Alert && change.from !is State.Lost && change.from !is State.Combat }
        /** The men who turned alert in the tick after they were told. */
        fun alarmed(men: List<Long>, tick: Long) = alarms.filter { it.first == tick + 1 && it.second.who in men }.map { it.second.who }
        val told = log.only<Told>()
        val links = buildList {
            fun told(from: String, contact: Contact, sender: Long, sent: Long, delivered: Long) {
                val message = contact.message
                val words = told.filter { it.second.contact.message == message }
                check(words.all { it.second.contact == contact }) { "Message $message changed on its way" }
                check(words.all { it.second.sender == sender }) { "Message $message came from another man than $sender" }
                check(words.all { it.first == delivered && it.second.tick == delivered }) { "Message $message came at another tick than $delivered" }
                val men = alarmed(words.map { it.second.receiver }, delivered)
                if (men.isNotEmpty()) add(Link(from, "alert", message, sent, delivered, men))
            }
            for ((tick, shout) in log.only<Shout>()) told("shout", shout.contact, shout.who, tick, tick)
            val radio = log.only<Radio>().groupBy { it.second.contact.message }
            for ((message, stages) in radio) {
                val done = stages.find { it.second.stage == RadioStage.DONE } ?: continue
                val start = checkNotNull(stages.find { it.second.stage == RadioStage.START }) { "Report $message never began" }
                told("radio", start.second.contact, start.second.sender, start.first, done.first)
            }
            val calls = log.only<HelpCall>().filter { it.second.eta != null }
            for ((_, arrival) in log.only<Arrived>()) {
                val named = arrival.call?.message
                check(calls.isEmpty() || calls.any { it.second.contact.message == named }) { "Help names call $named, which nobody made" }
                check(arrival.at == door) { "Help came in at ${arrival.at}, not at the door" }
            }
            for ((tick, call) in calls) {
                val message = call.contact.message
                val (came, arrival) = checkNotNull(log.only<Arrived>().find { it.second.call?.message == message }) { "Nobody came for call $message" }
                val men = Squads.of(world).all.single { it.id == arrival.squad }.members.map { it.id }
                add(Link("call", "arrival", message, tick, came, men))
                val woken = alarmed(men, came)
                check(woken.toSet() == men.toSet()) { "Call $message woke $woken, not $men" }
                add(Link("arrival", "alert", message, came, came + 1, woken))
            }
        }
        val traced = links.flatMap { it.men }.toSet()
        // Man 1 is the only one who needs no message, because he saw for himself.
        val alone = alarms.map { it.second.who }.toSet() - traced
        check(1L in alone) { "Man 1 never saw for himself" }
        check(alone.size == 1) { "Nobody told ${alone - 1L}" }
        check(links.map { it.name }.toSet() == WHOLE.toSet()) { "Missing: ${WHOLE - links.map { it.name }.toSet()}" }
        return links
    }

    @Test
    fun `Timeline · every link names its message and tick`() {
        val (world, log) = fight()
        val links = timeline(world, log)
        links.forEach(::println)
        val by = links.groupBy { it.name }

        // Man 1 shouts and man 2 hears. The report reaches man 3 two seconds later, and he calls out to man 4 in the same tick.
        val (shout, relay) = by.getValue("shout to alert")
        assertEquals(listOf(listOf(2L), listOf(4L)), listOf(shout.men, relay.men))
        val radio = by.getValue("radio to alert").single()
        assertEquals(listOf(3L), radio.men)
        assertEquals(listOf(60L, radio.delivered), listOf(radio.delivered - radio.at, relay.at))
        assertEquals(radio.message, log.only<Shout>().single { it.second.contact.message == relay.message }.second.relays)
        // The call and the arrival carry one id, and help comes at the second the call promised.
        val call = by.getValue("call to arrival").single()
        val eta = assertNotNull(log.only<HelpCall>().single { it.second.stage == CallStage.SENT }.second.eta)
        assertEquals(eta * 30L, call.delivered - call.at)
        assertEquals(call.message to call.delivered, by.getValue("arrival to alert").single().let { it.message to it.at })
        assertEquals(links.size - 1, links.map { it.message }.toSet().size, "Only the call and its arrival share an id")
    }

    @Test
    fun `Timeline · a missing link or an empty list fails`() {
        val (world, log) = fight()
        // The ids of men and messages depend on what came before them, so they are read from the whole log.
        val links = timeline(world, log)
        val shout = links.first { it.name == "shout to alert" }
        val report = links.single { it.name == "radio to alert" }.message
        val call = links.single { it.name == "call to arrival" }
        val came = call.men
        assertEquals(help.size, came.size)
        fun without(gone: (Event) -> Boolean) = log.filterNot { gone(it.second) }
        // The fault that each broken log must be refused for.
        val faults = mapOf(
            "nothing" to "Man 1 never saw for himself",
            "no shout" to "Nobody told [2]",
            "no radio" to "Nobody told [3]",
            "no start" to "Report $report never began",
            "no words" to "Nobody told [2, 3, 4]",
            "no call" to "Nobody told $came",
            "no arrival" to "Nobody came for call ${call.message}",
            "no alarm" to "Call ${call.message} woke [], not $came",
            "another message" to "Help names call -1, which nobody made",
            "words a tick late" to "Message ${shout.message} came at another tick than ${shout.delivered}",
            "other words" to "Message ${shout.message} changed on its way",
            "another sender" to "Message ${shout.message} came from another man than 1",
            "another door" to "Help came in at $away, not at the door",
        )
        val broken = mapOf(
            "nothing" to emptyList(),
            "no shout" to without { it is Shout && it.relays == null },
            "no radio" to without { it is Radio },
            "no start" to without { it is Radio && it.stage == RadioStage.START },
            "no words" to without { it is Told },
            "no call" to without { it is HelpCall },
            "no arrival" to without { it is Arrived },
            "no alarm" to without { it is Changed && it.to is State.Alert },
            "another message" to log.map { (tick, event) -> tick to if (event is Arrived) event.copy(call = event.call!!.copy(message = -1)) else event },
            "words a tick late" to log.map { (tick, event) -> tick + (if (event is Told) 1 else 0) to event },
            "other words" to log.map { (tick, event) -> tick to if (event is Told) event.copy(contact = event.contact.copy(place = away)) else event },
            "another sender" to log.map { (tick, event) -> tick to if (event is Told) event.copy(sender = -1) else event },
            "another door" to log.map { (tick, event) -> tick to if (event is Arrived) event.copy(at = away) else event },
        )
        assertEquals(faults, broken.mapValues { (name, other) -> assertFailsWith<IllegalStateException>(name) { timeline(world, other) }.message })
    }
}
