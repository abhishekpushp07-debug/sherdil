package app.sherdil.firstnight
import app.sherdil.ai.fight.*
import app.sherdil.ai.minds.*
import app.sherdil.rules.*
import java.util.concurrent.*

private val SEE = mapOf("yard" to 3, "staysUp" to 2, "charges" to 5, "shelfPlayer" to 0, "varies" to 1, "waits" to 4)
private class Start(val pause: Int, val place: Vec2, val silent: Int)

private suspend fun SequenceScope<Input>.stand(me: Player, a: Attempt, kind: Int, rng: Rng, start: Start) {
    go(me, start.place)
    val begin = a.world.tick
    if (kind == 0) { repeat(start.silent) { yield(Input(holdFire = true)) }; hold(me, listOf(start.place)); return }
    var until = 0L
    val due = mutableListOf<Long>()
    while (me.playing && me.screen.step is Step.Defend) {
        val w = a.world
        val near = me.nearest?.let { distance(it.pos, me.at) } ?: 999.0
        val open = if (kind == 4) near < 25.0 else w.tick - begin >= start.silent
        val hit = w.events.any { it is Event.Hit && it.target == w.soldier.id }
        if (kind == 1 || kind == 3 || kind == 4) {
            for (e in w.events) if (e is Tell && e.act == Act.SHOT && e.who in w.visible) due += w.tick + 6 + (rng.next() * 24).toInt()
            if (due.removeAll { it <= w.tick } || hit) until = maxOf(until, w.tick + 15 + (rng.next() * 45).toInt())
        } else if (hit) until = maxOf(until, w.tick + 20)
        val empty = me.rounds == 0
        if (empty && me.spare == 0 && !me.reloading) yield(Input(holdFire = !open, aad = true, swap = me.other))
        else yield(Input(holdFire = !open, aad = me.reloading || empty || w.tick < until, reload = empty && !me.reloading && me.spare > 0))
    }
}
/** Runs at every man he sees. */
private suspend fun SequenceScope<Input>.charge(me: Player) {
    while (me.playing && me.screen.step is Step.Defend) {
        val foe = me.nearest
        if (foe == null || distance(foe.pos, me.at) < 12.0) yield(Input(reload = me.rounds == 0 && !me.reloading && me.spare > 0))
        else { val d = distance(foe.pos, me.at); yield(Input(mx = (foe.pos.x - me.at.x) / d, my = (foe.pos.y - me.at.y) / d)) }
    }
}
/** What one man went through until he died. */
private class Life {
    var born = -1L; var shotAt = -1L; var saw = -1L; var fought = -1L; var warned = 0; var ended = 0; var pending = false; var rounds = 0; var last: Glimpse? = null; var closest = 1e9
    var inReach = 0; var noLine = 0; var noCone = 0; var ticksDown = 0; var ticksSee = 0; var hits = 0; var alarmed = -1L; var from = Vec2(0.0, 0.0)
    fun why(): String { val g = last ?: return "gone"; return when {
        rounds > 0 -> "FIRED"
        saw < 0 && inReach == 0 -> "1_beyond_his_sight"
        saw < 0 && noLine >= noCone -> "2_near_but_no_line"
        saw < 0 -> "3_near_but_looked_away"
        fought < 0 -> "4_saw_him_not_yet_sure"
        pending -> "7_died_in_the_warning"
        ended > 0 -> "8_warning_ended_silent"
        g.waitsToReact -> "5_within_reaction"
        g.step == "RUN" -> "6_ran_to_cover"
        g.step == "DOWN" -> "9_in_the_pause"
        else -> "10_up_without_chance" } }
}
private fun night(level: Difficulty, name: String, kind: Int, seed: Long, vary: Boolean): String {
    val a = Attempt(chowki7(), NIGHT_RULES, seed, Options(level)); val me = Player(a); val rng = Rng(seed * 77 + kind)
    val post = if (kind == 3) Vec2(84.0, 108.0) else Vec2(84.0, 114.3)
    val v = Rng(seed * 1009 + 5)
    val start = if (!vary) Start(0, post, 0) else Start((v.next() * 180).toInt(),
        post + if (kind == 3) Vec2(v.between(-5.0, 5.0), v.between(-3.0, 3.0)) else Vec2(v.between(-3.0, 3.0), 0.0), (v.next() * 300).toInt())
    val plan: Plan = { repeat(start.pause) { yield(Input()) }; clearYard(me); equip(me); place(me); secondRifle(me); if (kind == 5) charge(me) else stand(me, a, kind, rng, start) }
    val controls = iterator { plan(me) }
    val fired = hashSetOf<Long>(); val saw = hashSetOf<Long>(); val dead = hashSetOf<Long>(); var rounds = 0; var tells = 0; var lost = 0.0; var hp = 100.0; var mine = 0; var near = 0.0
    val by = sortedMapOf<String, Int>()
    val lives = sortedMapOf<Long, Life>(); val shotLog = StringBuilder()
    val hut = { Night.of(a.world).hutHealth }
    while (me.playing && a.world.tick < 15000 && a.view().step !is Step.Collect) {
        a.step(if (controls.hasNext()) controls.next() else Input())
        val w = a.world
        for (f in w.foes) if (f.id > 102) {
            val l = lives.getOrPut(f.id) { Life().also { it.born = w.tick } }
            if (l.last != null && f.hp <= 0.0 && l.closest < 0) continue
            val g = glimpse(w, f)
            if (f.hp > 0.0) {
                l.last = g; l.closest = minOf(l.closest, g.metres); l.from = f.pos
                if (g.sees) { l.ticksSee++; if (l.saw < 0) l.saw = w.tick }
                if (l.alarmed < 0 && g.state != "Routine") l.alarmed = w.tick
                if (l.fought < 0 && (g.state == "Combat" || g.state == "Lost")) l.fought = w.tick
                if (g.metres <= g.reach) { l.inReach++; if (!g.line) l.noLine++ else if (!g.inCone) l.noCone++ }
                if (g.step == "DOWN") l.ticksDown++
            }
        }
        for (e in w.events) {
            if (e is Tell && e.act == Act.SHOT) lives[e.who]?.let { it.warned++; it.pending = true }
            if (e is Acted && e.act == Act.SHOT) lives[e.who]?.let { it.pending = false; it.ended++ }
            if (e is Event.Shot && e.who == w.soldier.id) lives[e.target]?.let { if (it.shotAt < 0) it.shotAt = w.tick }
            if (e is Event.Shot && e.who != w.soldier.id) lives[e.who]?.let { l -> l.rounds++
                shotLog.append("R $level $name $seed ${w.tick} ${e.who} ${"%.1f %.1f %.1f".format(distance(e.from, w.soldier.pos), e.from.x, e.from.y)} ${w.soldier.stance} ${w.soldier.guard} ${w.events.any { it is BlindShot && it.who == e.who }} ${w.events.any { it is Event.Hit && it.target == w.soldier.id && it.who == e.who }}\n") }
        }
        for (e in w.events) if (e is Event.Kill) lives[e.target]?.let { l ->
            shotLog.append("M $level $name $seed ${e.target} ${w.tick} ${l.why()} dist ${"%.1f".format(l.last!!.metres)} reach ${"%.1f".format(l.last!!.reach)} afterfirst ${if (l.shotAt < 0) -1 else w.tick - l.shotAt} aftersaw ${if (l.saw < 0) -1 else w.tick - l.saw} warned ${l.warned} at ${"%.1f,%.1f".format(l.from.x, l.from.y)} ${l.last!!.state} ${l.last!!.step} cover ${l.last!!.cover} see ${l.ticksSee} noline ${l.noLine} nocone ${l.noCone} inreach ${l.inReach}\n")
        }
        if (w.soldier.hp < hp) lost += hp - w.soldier.hp
        hp = w.soldier.hp
        for (e in w.events) when {
            e is Tell && e.act == Act.SHOT -> tells++
            e is Event.Shot && e.who == w.soldier.id -> { mine++; if (e.target > 102) near = maxOf(near, distance(e.from, e.to)) }
            e is Event.Shot -> { rounds++; fired += e.who
                val n = Night.of(w); val light = if (n.pressure != null && w.tick - n.pressure!! < FLARE_TICKS) "flare" else if (n.pressure == null) "before" else "dark"
                by.merge((when (e.who) { in 103..106L -> "S"; in 107..111L -> "SE"; in 112..115L -> "W"; else -> "guard" }) + light, 1, Int::plus) }
            e is Event.Kill && e.target > 102 -> dead += e.target
        }
    }
    val w = a.world
    val end = when { w.soldier.hp <= 0.0 -> "DEAD"; w.status == Status.LOST -> "HUT"; a.view().step is Step.Collect -> "HELD"; else -> "TIMEOUT" }
    return "$level $name $seed $end ${w.tick} $rounds $tells ${"%.1f".format(lost)} ${"%.1f".format(hp)} ${dead.size} ${dead.count { it !in fired }} ${w.foes.count { it.hostile && it.id > 102 }} $mine ${"%.1f".format(near)} ${"%.0f".format(hut())} ${w.fingerprint()} ${w.foes.count { it.surrendered }} ${w.foes.size} ${start.pause},${"%.1f".format(start.place.x)},${start.silent},${Night.of(w).pressure} ${by.entries.joinToString(";").ifEmpty { "-" }}\n$shotLog".trimEnd()
}
object Spy { @JvmStatic fun main(args: Array<String>) {
    val only = System.getenv("SPY_ONLY")?.split(" "); val vary = System.getenv("SPY_VARY") != null
    val pool = Executors.newFixedThreadPool(4)
    val runs = Difficulty.entries.flatMap { level -> SEE.filterKeys { only == null || it in only }.flatMap { (name, kind) ->
        (args[0].toLong()..args[1].toLong()).map { seed -> pool.submit(Callable { night(level, name, kind, seed, vary) }) } } }
    runs.forEach { println(it.get()) }
    pool.shutdown()
} }
