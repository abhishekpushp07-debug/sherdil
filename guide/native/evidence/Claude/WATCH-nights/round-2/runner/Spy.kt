package app.sherdil.firstnight
import app.sherdil.ai.fight.*
import app.sherdil.ai.minds.*
import app.sherdil.rules.*
import java.util.concurrent.*

private val SEE = mapOf("yard" to 3, "staysUp" to 2, "charges" to 5, "shelfPlayer" to 0, "varies" to 1, "waits" to 4, "moves" to 6, "bursts" to 7, "open" to 8, "rises" to 9, "shelf" to 10, "tank" to 11, "follows" to 12)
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
/**
 * Ducks like varies. After nine rounds, or when his man falls, he holds fire and goes 4 to 6 m along the trench, crouched behind the sandbags,
 * and then he fires again. The one who only bursts stays down in his place for as long as such a walk takes.
 */
private suspend fun SequenceScope<Input>.bursts(me: Player, a: Attempt, moves: Boolean, rng: Rng, start: Start, rises: Boolean = false) {
    go(me, start.place)
    val begin = a.world.tick
    var until = 0L
    var fired = 0
    var walked = 0.0
    val due = mutableListOf<Long>()
    while (me.playing && me.screen.step is Step.Defend) {
        val w = a.world
        val open = w.tick - begin >= start.silent
        val hit = w.events.any { it is Event.Hit && it.target == w.soldier.id }
        fired += w.events.count { it is Event.Shot && it.who == w.soldier.id }
        for (e in w.events) if (e is Tell && e.act == Act.SHOT && e.who in w.visible) due += w.tick + 6 + (rng.next() * 24).toInt()
        if (due.removeAll { it <= w.tick } || hit) until = maxOf(until, w.tick + 15 + (rng.next() * 45).toInt())
        if (w.events.any { it is Event.Kill && it.who == w.soldier.id }) fired = BURST
        if (fired >= BURST) {
            fired = 0
            val metres = 4 + rng.next() * 2
            val x = if (me.at.x > 84.0) maxOf(80.9, me.at.x - metres) else minOf(87.1, me.at.x + metres)
            val from = me.at
            val since = w.tick
            if (moves) go(me, Vec2(x, 114.3), stance = Stance.CROUCH, holdFire = true)
            else repeat((metres / 2.2 * 30).toInt()) { yield(Input(holdFire = true, aad = true)) }
            // Without this he stays crouched in the open guard behind the wall, sees nobody and does not fire.
            if (rises) repeat(8) { yield(Input(holdFire = true, aad = true)) }
            if (moves) MOVES.add(doubleArrayOf(distance(from, me.at), (a.world.tick - since).toDouble()))
            continue
        }
        val empty = me.rounds == 0
        if (empty && me.spare == 0 && !me.reloading) yield(Input(holdFire = !open, aad = true, swap = me.other))
        else yield(Input(holdFire = !open, aad = me.reloading || empty || w.tick < until, reload = empty && !me.reloading && me.spare > 0))
    }
}
/** He moves after so many rounds, or when his man falls. */
private val BURST = (System.getenv("SPY_BURST") ?: "9").toInt()
private val MOVES = java.util.Collections.synchronizedList(mutableListOf<DoubleArray>())

private val TWINS = IntArray(4)
private val CHEATS = mutableListOf<String>()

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
    val a = FirstNight.attempt(seed, Options(level)); val me = Player(a); val rng = Rng(seed * 77 + kind)
    val post = if (kind == 3) Vec2(84.0, 108.0) else Vec2(84.0, 114.3)
    val v = Rng(seed * 1009 + 5)
    val start = if (!vary) Start(0, post, 0) else Start((v.next() * 180).toInt(),
        post + if (kind == 3) Vec2(v.between(-5.0, 5.0), v.between(-3.0, 3.0)) else Vec2(v.between(-3.0, 3.0), 0.0), (v.next() * 300).toInt())
    val plan: Plan = { repeat(start.pause) { yield(Input()) }; clearYard(me); equip(me); place(me); secondRifle(me); if (kind == 5) charge(me) else if (kind == 9) bursts(me, a, true, rng, start, rises = true) else if (kind >= 6) bursts(me, a, kind == 6, rng, start) else stand(me, a, kind, rng, start) }
    // M19's pilot in the open, as it is without SPY_VARY.
    val pilot: Plan = if (kind >= 10) ({ repeat(start.pause) { yield(Input()) }; (if (kind == 10) shelf else if (kind == 11) tank else newPlayer)(me) }) else if (kind != 8) plan else if (!vary) inTheOpen else ({
        repeat(start.pause) { yield(Input()) }
        go(me, ARMOURY); equip(me); place(me)
        val at = Vec2(84.0 + v.between(-5.0, 5.0), 108.0 + v.between(-3.0, 3.0))
        go(me, at)
        repeat(start.silent) { yield(Input(holdFire = true)) }
        while (me.screen.step is Step.Defend) yield(Input())
        finish(me)
    })
    val controls = iterator { pilot(me) }
    val fired = hashSetOf<Long>(); val saw = hashSetOf<Long>(); val dead = hashSetOf<Long>(); var rounds = 0; var tells = 0; var lost = 0.0; var hp = 100.0; var mine = 0; var near = 0.0
    val by = sortedMapOf<String, Int>()
    val dev = sortedMapOf<Int, IntArray>(); val in12 = hashMapOf<Int, HashSet<Long>>(); val first = sortedMapOf<Long, String>()
    val press = app.sherdil.ai.pressure.PressProbe()
    val prone = sortedMapOf<Long, IntArray>()
    val told = sortedMapOf<String, Int>()
    val lives = sortedMapOf<Long, Life>(); val shotLog = StringBuilder()
    val hut = { Night.of(a.world).hutHealth }
    while (me.playing && a.world.tick < 27000 && (kind in setOf(8, 10, 11, 12) || a.view().step !is Step.Collect)) {
        val dim = System.getenv("SPY_DIM") != null && Night.of(a.world).pressure.let { it != null && a.world.tick - it < 605 }
        a.step((if (controls.hasNext()) controls.next() else Input()).let { if (dim) it.copy(holdFire = true) else it })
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
        press.tick(w)
        Night.of(w).let { n -> n.plant.spots.forEachIndexed { i, spot ->
            val d = dev.getOrPut(i) { IntArray(8) }
            if (n.spots[i] == SpotState.ARMED) { if (d[0] == 0) d[0] = 1
                for (f in w.foes) if (f.id > 102 && f.hostile && f.hp > 0.0) {
                    val m = distance(spot.at, f.pos)
                    if (d[1] == 0 || m * 10 < d[1]) d[1] = (m * 10).toInt()
                    if (m <= 12.0) { if (f.id !in in12.getOrPut(i) { hashSetOf() }) { in12[i]!! += f.id; d[2]++ }
                        val cone = kotlin.math.abs(turn(spot.heading, headingOf(f.pos - spot.at))) <= Math.PI / 6
                        if (!cone) d[3]++ else if (!lineOfSight(w, spot.at, 0.3, f.pos, f.eyes)) d[4]++ else d[5]++ } } }
            if (w.events.any { it is NightEvent.DeviceFired && it.spot == spot.id }) d[6] = 1
        } }
        for (f in w.foes) if (f.id > 102 && f.hp > 0.0 && f.id !in first && app.sherdil.ai.senses.Senses.of(w)[f].seesNow) first[f.id] = "${"%.1f,%.1f".format(f.pos.x - w.soldier.pos.x, f.pos.y - w.soldier.pos.y)}"
        val p0 = Night.of(w).pressure
        if (System.getenv("SPY_TRACE") != null && p0 != null && (w.tick - p0) % 15 == 0L) for (f in w.foes) if (f.id > 102 && f.hp > 0.0) {
            val g = glimpse(w, f); val h = app.sherdil.ai.senses.Senses.of(w)[f].heard
            val block = if (g.line) "-" else bulletPath(w, w.soldier, f, 0).let { it.stoppedBy?.id?.toString() ?: "ground" }
            shotLog.append("T $level $name $seed ${w.tick - p0} ${f.id} ${"%.1f %.1f d %.1f reach %.1f".format(f.pos.x, f.pos.y, g.metres, g.reach)} line ${g.line} $block cone ${g.inCone} sees ${g.sees} ${g.state} me ${"%.1f,%.1f".format(w.soldier.pos.x, w.soldier.pos.y)} ${w.soldier.stance} ${w.soldier.guard} heard ${h?.let { "%.1f,%.1f r%.0f b%.1f t%d".format(it.at.x, it.at.y, it.radius, it.blur, it.tick - p0) }} lit ${w.lit(w.soldier.pos)}\n")
        }
        for (e in w.events) {
            if (e is Tell && e.act == Act.SHOT) lives[e.who]?.let { it.warned++; it.pending = true }
            if (e is Acted && e.act == Act.SHOT) lives[e.who]?.let { it.pending = false; it.ended++ }
            if (e is Event.Shot && e.who == w.soldier.id) lives[e.target]?.let { if (it.shotAt < 0) it.shotAt = w.tick }
            if (e is Event.Shot && e.who != w.soldier.id) lives[e.who]?.let { l -> l.rounds++
                shotLog.append("R $level $name $seed ${w.tick} ${e.who} ${"%.1f %.1f %.1f".format(distance(e.from, w.soldier.pos), e.from.x, e.from.y)} ${w.soldier.stance} ${w.soldier.guard} ${w.events.any { it is BlindShot && it.who == e.who }} ${w.events.any { it is Event.Hit && it.target == w.soldier.id && it.who == e.who }}\n") }
        }
        if (System.getenv("SPY_LOG") != null) for (e in w.events) {
            val t = w.tick - 1 - (Night.of(w).pressure ?: 0)
            val me0 = w.soldier.id
            if (e is Event.Shot) shotLog.append("L $seed $t ${if (e.who == me0) "HE_FIRES_AT ${e.target}" else "ROUND_FROM ${e.who}"} ${"%.1f".format(distance(e.from, e.to))} m foe at ${(w.foes.find { it.id == if (e.who == me0) e.target else e.who })?.pos?.let { "%.1f,%.1f".format(it.x, it.y) }} me ${"%.1f,%.1f".format(w.soldier.pos.x, w.soldier.pos.y)}\n")
            if (e is Event.Hit && e.target == me0) shotLog.append("L $seed $t HIT_BY ${e.who} ${"%.0f".format(e.damage)} hp ${"%.0f".format(w.soldier.hp)}\n")
            if (e is Event.Kill) shotLog.append("L $seed $t KILL ${e.target}\n")
            if (e is Tell && e.act == Act.SHOT) shotLog.append("L $seed $t WARNING ${e.who}\n")
            if (e is app.sherdil.ai.minds.Changed && e.who > 102) shotLog.append("L $seed $t STATE ${e.who} ${e.to::class.simpleName} ${e.why}\n")
        }
        for (e in w.events) if (e is Event.Kill) lives[e.target]?.let { l ->
            shotLog.append("M $level $name $seed ${e.target} ${w.tick} ${l.why()} dist ${"%.1f".format(l.last!!.metres)} reach ${"%.1f".format(l.last!!.reach)} afterfirst ${if (l.shotAt < 0) -1 else w.tick - l.shotAt} aftersaw ${if (l.saw < 0) -1 else w.tick - l.saw} warned ${l.warned} at ${"%.1f,%.1f".format(l.from.x, l.from.y)} ${l.last!!.state} ${l.last!!.step} cover ${l.last!!.cover} see ${l.ticksSee} noline ${l.noLine} nocone ${l.noCone} inreach ${l.inReach}\n")
        }
        if (w.events.any { it is Event.Shot && it.who == w.soldier.id }) for (f in w.foes) {
            val sense = app.sherdil.ai.senses.Senses.of(w)[f]
            if (f.id <= 102 || !f.hostile || sense.seesNow) continue
            val d = distance(f.pos, w.soldier.pos)
            val key = if (sense.far) "far" else if (d > f.kind.sight) "over45" else {
                val line = lineOfSight(w, f, w.soldier); val cone = app.sherdil.ai.senses.looksAt(f, w.soldier.pos)
                val h = sense.heard?.takeIf { it.tick == w.tick - 1 }
                "line${if (line) 1 else 0}cone${if (cone) 1 else 0}sleep${if (sense.asleep) 1 else 0}blur${h?.blur?.toInt() ?: "none"}"
            }
            told.merge(key, 1, Int::plus)
        }
        for (f in w.foes) if (f.id > 102 && f.hp > 0.0) {
            val p = prone.getOrPut(f.id) { IntArray(3) }
            if (f.stance == Stance.PRONE) { p[0]++; p[1]++; p[2] = maxOf(p[2], p[1]) } else p[1] = 0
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
    val end = when { w.soldier.hp <= 0.0 -> "DEAD"; w.status == Status.LOST -> "HUT"; w.status == Status.WON -> "WON"; a.view().step is Step.Collect -> "HELD"; else -> "TIMEOUT" }
    return "$level $name $seed $end ${w.tick} $rounds $tells ${"%.1f".format(lost)} ${"%.1f".format(hp)} ${dead.size} ${dead.count { it !in fired }} ${w.foes.count { it.hostile && it.id > 102 }} $mine ${"%.1f".format(near)} ${"%.0f".format(hut())} ${w.fingerprint()} ${w.foes.count { it.surrendered }} ${w.foes.size} ${start.pause},${"%.1f".format(start.place.x)},${start.silent},${Night.of(w).pressure} ${by.entries.joinToString(";").ifEmpty { "-" }}\nD $level $name $seed ${dev.entries.joinToString(";") { "${it.key}=${it.value.joinToString(",")}" }}\nV $level $name $seed ${first.entries.joinToString(";") { "${it.key}=${it.value}" }.ifEmpty { "-" }}\nN $level $name $seed ${press.text()}\nE $level $name $seed $end ${a.view().step?.let { it::class.simpleName }} after ${Night.of(w).pressure?.let { w.tick - it }} me ${"%.1f,%.1f".format(w.soldier.pos.x, w.soldier.pos.y)} rounds ${w.soldier.gun?.rounds} left ${me.left} alive ${w.foes.count { it.hostile && it.hp > 0 && it.id > 102 }}\nF $level $name $seed ${prone.entries.joinToString(";") { "${it.key}=${it.value[0]},${it.value[2]}" }.ifEmpty { "-" }}\nH $level $name $seed ${told.entries.joinToString(";")}\n$shotLog".trimEnd()
}
object Spy { @JvmStatic fun main(args: Array<String>) {
    val only = System.getenv("SPY_ONLY")?.split(" "); val vary = System.getenv("SPY_VARY") != null
    val pool = Executors.newFixedThreadPool(4)
    val runs = Difficulty.entries.flatMap { level -> SEE.filterKeys { only == null || it in only }.filter { System.getenv("SPY_LEVELS")?.contains(level.name) ?: true }.flatMap { (name, kind) ->
        (args[0].toLong()..args[1].toLong()).map { seed -> pool.submit(Callable { night(level, name, kind, seed, vary) }) } } }
    runs.forEach { println(it.get()) }
    pool.shutdown()
    if (MOVES.isNotEmpty()) println("W moves ${MOVES.size} metres ${"%.1f".format(MOVES.map { it[0] }.average())} ticks ${"%.0f".format(MOVES.map { it[1] }.average())}")
} }
