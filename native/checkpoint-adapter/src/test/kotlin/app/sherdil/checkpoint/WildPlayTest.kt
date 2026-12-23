package app.sherdil.checkpoint

import app.sherdil.ai.fight.Fighting
import app.sherdil.ai.fight.fireBlind
import app.sherdil.ai.minds.Duty
import app.sherdil.ai.minds.Place as Named
import app.sherdil.ai.minds.Roster
import app.sherdil.ai.minds.assign
import app.sherdil.ai.n026.Knowledge
import app.sherdil.ai.n026.Morale
import app.sherdil.ai.n026.Surrendered
import app.sherdil.ai.n026.free
import app.sherdil.ai.n027.withDirector
import app.sherdil.ai.pressure.Pressure
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.*
import app.sherdil.firstnight.NightEvent
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withMission
import app.sherdil.rules.*
import app.sherdil.rules.scenarios.*
import app.sherdil.save.*
import kotlin.math.PI
import kotlin.random.Random
import kotlin.test.*

/** A private memory of a phase, only to choose the moments at which a save hurts. */
private fun Any.peek(name: String): Any? = javaClass.getDeclaredField(name).also { it.isAccessible = true }[this]

/** One map with its rules. */
private class Ground(val name: String, val scenario: Scenario, val rules: () -> Rules, val start: (Long) -> World) {
    fun recordsFor(world: World) = Records(1, { Place(scenario).takeIf { _ -> it == scenario.id } }, codecsFor(world))
}

private val HELP = Reinforcements(listOf(listOf(FoeKind.SARDAR, FoeKind.BANDOOKCHI), listOf(FoeKind.DHAAVA)), cap = 2)

/** No way leads to the entry inside, so whoever wants to flee there has to turn back. */
private val SEALED_ROOM = listOf(Shape.Box(80.0, 80.0, 6.0, 0.6), Shape.Box(80.0, 85.4, 6.0, 0.6), Shape.Box(80.0, 80.0, 0.6, 6.0), Shape.Box(85.4, 80.0, 0.6, 6.0)).map { ScenarioCover(CoverKind.BRICK_WALL, it) }

private fun yard(seed: Long, difficulty: Difficulty): Ground {
    val r = Random(seed * 7919)
    val side = 90.0
    fun d(a: Double, b: Double) = r.nextDouble(a, b)
    val cover = List(14 + r.nextInt(12)) {
        val (w, h) = listOf(12.0 to 0.6, 0.6 to 12.0, 5.0 to 4.0, 2.0 to 1.0, 3.0 to 0.6).random(r)
        ScenarioCover(CoverKind.entries.random(r), Shape.Box(d(2.0, side - w - 2), d(2.0, side - h - 2), w, h))
    } + SEALED_ROOM
    fun free(): Vec2 = generateSequence { Vec2(d(3.0, side - 3), d(3.0, side - 3)) }.first { p -> cover.none { val b = it.shape as Shape.Box; p.x in b.x - 0.8..b.x + b.w + 0.8 && p.y in b.y - 0.8..b.y + b.h + 0.8 } }
    val kinds = listOf(FoeKind.SARDAR, FoeKind.GOLABAAZ, FoeKind.RADIOWALA, FoeKind.GOLABAAZ, FoeKind.BANDOOKCHI, FoeKind.DHAAVA)
    val foes = List(10) { ScenarioFoe(500L + it, kinds.getOrNull(it) ?: FoeKind.entries.random(r), free(), if (r.nextInt(3) == 0) Routine.Patrol(listOf(free(), free())) else Routine.Stand) }
    val plan = SquadPlan(
        listOf(PlannedSquad(1, listOf(500, 501, 502, 504, 507, 508)), PlannedSquad(2, listOf(503, 505, 506))),
        listOf(EntryPoint(1, Vec2(1.0, 45.0), EntryKind.EDGE), EntryPoint(2, Vec2(89.0, 45.0), EntryKind.DOOR), EntryPoint(3, Vec2(83.0, 83.0), EntryKind.DOOR)).filter { e -> cover.none { val b = it.shape as Shape.Box; e.pos.x in b.x..b.x + b.w && e.pos.y in b.y..b.y + b.h } }, HELP,
    )
    val scenario = Scenario(
        "yard$seed", Size(side, side), free(), cover, foes = foes, civilians = listOf(ScenarioCivilian(700, free())), weather = Weather.entries.random(r),
        items = listOf("ak", "ammo_7.62_ball", "vest2", "bandage", "smg").mapIndexed { i, item -> ScenarioItem(800L + i, item, free(), 1) },
        zones = List(3) { Zone(Shape.Box(d(0.0, 60.0), d(0.0, 60.0), 30.0, 30.0), Surface.entries.random(r), 0.0) }, lamps = List(r.nextInt(3)) { free() }, setups = listOf(plan, Knowledge(mapOf(502L to "bridge"))),
    )
    val every = listOf(60L, 130L, 5000L)[(seed % 3).toInt()]
    return Ground("yard", scenario, { Rules.BASE.withDirector().withFalls(every) }, { scenario.world(it, Options(difficulty, autoReload = r.nextBoolean())) })
}

/** Every so often a man falls, so that the rest have a reason to lose their nerve. The world alone decides who. */
private fun Rules.withFalls(every: Long) = with(Stage.FIRE) { world ->
    if (world.tick % every == every - 1) world.foes.filter { it.hp > 0 && !it.surrendered }.minByOrNull { it.id }?.let {
        applyHit(world, Hit(it.id, 1000.0, Cause.BULLET, world.soldier.pos, world.soldier.id, Weapon.INSAS))
    }
}

/** He lies behind sandbags between two grenadiers. */
private fun siege(difficulty: Difficulty): Ground {
    val foes = listOf(FoeKind.GOLABAAZ to Vec2(45.0, 28.0), FoeKind.GOLABAAZ to Vec2(55.0, 75.0), FoeKind.BANDOOKCHI to Vec2(50.0, 26.0), FoeKind.SARDAR to Vec2(60.0, 26.0), FoeKind.RADIOWALA to Vec2(40.0, 26.0),
        FoeKind.BANDOOKCHI to Vec2(44.0, 24.0), FoeKind.BANDOOKCHI to Vec2(56.0, 24.0))
    val scenario = Scenario("siege", Size(100.0, 100.0), Vec2(50.0, 50.0), listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(10.0, 48.8, 80.0, 0.6), 1), ScenarioCover(CoverKind.CRATE, Shape.Box(47.0, 38.0, 6.0, 1.0), 2)),
        foes = foes.mapIndexed { i, (k, at) -> ScenarioFoe(500L + i, k, at) }, setups = listOf(SquadPlan(listOf(PlannedSquad(1, listOf(500, 502, 503, 504, 505, 506))), listOf(EntryPoint(1, Vec2(1.0, 20.0), EntryKind.EDGE), EntryPoint(2, Vec2(99.0, 20.0), EntryKind.EDGE)), HELP)))
    return Ground("siege", scenario, { Rules.BASE.withDirector() }, { scenario.world(it, Options(difficulty)).also { w -> for (f in w.foes) f.heading = if (f.pos.y < 50) PI else 0.0 } })
}

/** Men at their daily work. He shows himself once and is never found again. */
private fun camp(difficulty: Difficulty): Ground {
    val places = listOf(Named("bed", Vec2(20.0, 20.0)), Named("bed2", Vec2(23.0, 20.0)), Named("talk", Vec2(40.0, 20.0)), Named("a", Vec2(30.0, 40.0)), Named("b", Vec2(60.0, 40.0)), Named("work", Vec2(60.0, 20.0)))
    val duties = mapOf(500L to Duty.Sleep("bed"), 501L to Duty.Sleep("bed2"), 502L to Duty.Chat("talk", 503), 503L to Duty.Chat("talk", 502), 504L to Duty.Patrol(listOf("a", "b")), 505L to Duty.Work("work"))
    val at = listOf(Vec2(21.0, 22.0), Vec2(24.0, 22.0), Vec2(38.0, 22.0), Vec2(42.0, 22.0), Vec2(30.0, 40.0), Vec2(58.0, 22.0))
    val scenario = Scenario(
        "camp", Size(100.0, 160.0), HIDEOUT, listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 130.0, 100.0, 1.0), 1)),
        foes = at.mapIndexed { i, pos -> ScenarioFoe(500L + i, FoeKind.BANDOOKCHI, pos) }, setups = listOf(SquadPlan(listOf(PlannedSquad(1, listOf(500, 501, 502)), PlannedSquad(2, listOf(503, 504, 505))))),
    )
    return Ground("camp", scenario, { Rules.BASE.withDirector() }, { scenario.world(it, Options(difficulty)).also { w -> w.assign(Roster(places, duties)) } })
}

private val HIDEOUT = Vec2(50.0, 150.0)

private fun night(difficulty: Difficulty): Ground {
    val mission = chowki7()
    return Ground("chowki7", mission.scenario, { Rules.BASE.withDirector().withMission() }, { mission.start(it, Options(difficulty)) })
}

private fun plain(scenario: Scenario, difficulty: Difficulty) = Ground(scenario.id, scenario, { Rules.BASE.withDirector() }, { scenario.world(it, Options(difficulty)) })

/** A run that was loaded, with rules of its own. */
private class Twin(var world: World, val rules: Rules, val from: Long, val why: List<String>) {
    var saves = 1
}

/** What the player and the test do on one tick. The same is done to every copy of the run. */
private class Deed(val input: Input, val act: ((World) -> Unit)?)

private class Hand(val r: Random, val ground: Ground) {
    var mx = 0.0; var my = 0.0; var left = 0; var sprint = false; var aad = false; var tie = 0; var take: Long? = null; var hold = 0
    private var fire = true
    fun next(w: World): Deed {
        if (ground.name == "siege") return Deed(Input(aad = w.tick % 700 in 30L..620L, holdFire = r.nextInt(3) > 0, reload = w.tick % 80 == 0L, stance = if (w.tick == 5L) Stance.CROUCH else null)) { it ->
            if (it.tick % 210 == 0L) for (foe in it.foes) fireBlind(it, foe)
            if (it.tick == 640L) it.soldier.hp = 25.0
        }
        if (ground.name == "camp") return Deed(Input(holdFire = true, stance = if (w.tick == 1L) Stance.PRONE else null), when (w.tick) { 300L -> { it -> it.soldier.pos = Vec2(45.0, 48.0) }; 420L -> { it -> it.soldier.pos = HIDEOUT }; else -> null })
        if (left-- <= 0) {
            left = 5 + r.nextInt(50); val still = r.nextInt(4) == 0
            mx = if (still) 0.0 else r.nextDouble(-1.0, 1.0); my = if (still) 0.0 else r.nextDouble(-1.0, 1.0)
            sprint = r.nextInt(4) == 0; aad = r.nextInt(3) == 0; fire = r.nextInt(4) != 0
        }
        val s = w.soldier
        val calm = s.action == null && s.shelter == null && s.change == null
        fun open(p: Vec2) = p.x in 1.0..w.size.w - 1 && p.y in 1.0..w.size.h - 1 && w.cover.none { c -> when (val b = c.shape) { is Shape.Box -> p.x in b.x - 0.5..b.x + b.w + 0.5 && p.y in b.y - 0.5..b.y + b.h + 0.5; is Shape.Circle -> distance(Vec2(b.x, b.y), p) < b.r + 0.5 } }
        var act: ((World) -> Unit)? = null
        fun go(p: Vec2) { act = { it.soldier.pos = p } }
        val given = w.foes.filter { it.hp > 0 && it.surrendered }
        if (tie > 0) { tie--; return Deed(Input(tie = true, holdFire = true), null) }
        when {
            !calm -> {}
            given.isNotEmpty() && r.nextInt(120) == 0 -> { val m = given.random(r); go(Vec2(m.pos.x + 0.9, m.pos.y)); tie = 20 + r.nextInt(120); left = 0; return Deed(Input(tie = true, holdFire = true), act) }
            ground.name == "chowki7" && r.nextInt(150) == 0 -> go(listOf(Vec2(54.0, 96.0), Vec2(79.0, 118.5), Vec2(98.0, 107.0), Vec2(84.0, 101.0), Vec2(61.0, 87.0)).random(r)).also { left = 90; mx = 0.0; my = 0.0; take = listOf(1L, 2L, 3L, 303L, 304L).random(r); hold = 70 }
            r.nextInt(150) == 0 -> w.foes.filter { it.hp > 0 }.randomOrNull(r)?.let { m -> val a = m.heading + r.nextDouble(-0.6, 0.6); val dd = r.nextDouble(3.0, 22.0); Vec2(m.pos.x + kotlin.math.sin(a) * dd, m.pos.y - kotlin.math.cos(a) * dd).takeIf(::open)?.let(::go) }
            r.nextInt(150) == 0 -> w.cover.filter { it.kind.height == CoverHeight.LOW && it.shape is Shape.Box && (it.shape as Shape.Box).h < 1.3 }.randomOrNull(r)?.let { c -> val b = c.shape as Shape.Box; Vec2(b.x + b.w / 2, b.y + b.h + 0.45).takeIf { it.x in 1.0..w.size.w - 1 && it.y in 1.0..w.size.h - 1 }?.let { p -> go(p); mx = 0.0; my = -1.0; left = 40; return Deed(Input(my = -1.0), act) } }
        }
        if (w.tick % 97 == 50L && r.nextInt(3) == 0) { val before = act; val m = w.foes.filter { it.hp > 0 }.randomOrNull(r); if (m != null) { val hurt = r.nextDouble(20.0, 200.0); act = { before?.invoke(it); it.foe(m.id)!!.let { f -> f.hp = maxOf(1.0, f.hp - hurt) } } } }
        if (w.tick % 170 == 120L && r.nextInt(2) == 0 || ground.name == "yard" && w.cover.size > 8 && searching(w) && r.nextInt(12) == 0) w.cover.filter { it.kind.hp > 0 || ground.name == "yard" }.randomOrNull(r)?.let { c -> val before = act; act = { before?.invoke(it); it.removeCover(c.id) } }
        if (w.tick % 170 == 60L && r.nextInt(3) == 0) { val at = Vec2(r.nextDouble(3.0, w.size.w - 12), r.nextDouble(3.0, w.size.h - 5)); val box = Shape.Box(at.x, at.y, 8.0, 0.6); if ((w.foes.map { it.pos } + s.pos).none { it.x in box.x - 1..box.x + 9 && it.y in box.y - 1..box.y + 1.6 }) { val before = act; act = { before?.invoke(it); it.addCover(CoverKind.BRICK_WALL, box) } } }
        if (w.tick == 40L && w.civilians.isNotEmpty()) act = { free(it, 700, Vec2(4.0, 4.0)) }
        if (w.tick == 300L && ground.name == "yard") { val at = w.foes[0].pos; act = { expectSquad(it, listOf(FoeKind.SARDAR, FoeKind.BANDOOKCHI), at, listOf(Vec2(1.0, 45.0), Vec2(89.0, 45.0))) } }
        if (w.tick % 200 == 190L) { val before = act; act = { before?.invoke(it); it.soldier.ammo.add(Calibre.MM556, 60) } }
        if (hold-- <= 0) take = null
        val climb = r.nextInt(12) == 0 || my == -1.0 && r.nextInt(3) == 0
        return Deed(Input(
            mx, my, sprint, if (r.nextInt(40) == 0) Stance.entries.random(r) else null, holdFire = !fire,
            tap = if (r.nextInt(30) == 0) w.visible.randomOrNull(r) else null, mode = if (r.nextInt(100) == 0) FireMode.entries.random(r) else null,
            swap = if (r.nextInt(120) == 0) Slot.entries.random(r) else null, reload = r.nextInt(60) == 0, drop = r.nextInt(500) == 0,
            take = take ?: if (r.nextInt(60) == 0) w.items.minByOrNull { distance(it.pos, s.pos) }?.id else null, aad = aad, blind = aad && r.nextInt(3) == 0,
            roll = r.nextInt(50) == 0, climb = climb,
        ), act)
    }
}

/** Together they reached every moment in the list below. When the rules change, some of the others may have to help. */
private val SEEDS = listOf(8L, 7040L, 7042L, 9001L, 9054L, 9213L, 9222L, 9271L, 9363L)
private val MORE_SEEDS = 1L..48L
private val MOMENTS = setOf(
    "he does Reload START", "he does Reload MID", "he does Roll", "he does Climb", "he does Swap", "he uses cover", "a foe reloads", "a way is half found",
    "his shot", "a foe's shot", "a death", "a throw begins", "a grenade is in the air", "a radio report is on the air", "a call for help", "help is on its way",
    "help comes", "a man flees", "a prisoner", "he ties a man", "a tied man", "a freed man walks", "a flank", "a step is done",
    "a blind burst is ordered", "a line is split", "nobody may push", "a man sleeps", "a man stays wary", "a man turned back", "a man found no cover", "cover went away during a search",
)

/** Ticks that a loaded run plays beside the one that was never saved. */
private const val LIFE = 300L

/** These last one tick, or they do not happen often. */
private val RARE = setOf("cover went away during a search", "a death", "a man gives up", "cover breaks", "help comes", "a step is done", "a man flees", "he ties a man", "a prisoner", "a tied man")

class WildPlayTest {
    /** Why this is a moment at which a save hurts. */
    private fun moments(w: World): List<String> = buildList {
        val s = w.soldier
        s.action?.let { add("he does " + it.javaClass.simpleName + if (it is Action.Reload) " ${it.stage}" else "") }
        if (s.change != null) add("he changes stance"); if (s.shelter != null) add("he uses cover")
        val f = Fighting.of(w)
        val requests = f.peek("requests") as Collection<*>
        if (requests.isNotEmpty()) add("a way is asked for")
        if (searching(w)) {
            add("a way is half found")
            if (f.peek("seeker")!!.peek("grid") !== f.peek("grid")) add("cover went away during a search")
        }
        if ((f.peek("reloads") as Map<*, *>).isNotEmpty()) add("a foe reloads")
        val p = Pressure.of(w)
        if (p.grenades.isNotEmpty()) add("a grenade is in the air"); if (p.peek("windUp") != null) add("a throw begins")
        if ((p.peek("flanks") as Map<*, *>).isNotEmpty()) add("a flank")
        val q = Squads.of(w)
        if ((q.peek("messages") as List<*>).isNotEmpty()) add("a radio report is on the air"); if (q.due.isNotEmpty()) add("help is on its way")
        if (q.all.any { it.peek("call") != null }) add("a call for help")
        val fighters = (f.peek("fighters") as Map<*, *>).values.filterNotNull()
        if (fighters.any { it.peek("blind") == true }) add("a blind burst is ordered")
        if (fighters.any { it.peek("tried") != null }) add("a man found no cover")
        if (p.hold) add("nobody may push")
        if (q.all.any { squad -> squad.members.any { it.order == Order.MOVE } }) add("a line is split")
        val senses = w.foes.map { Senses.of(w)[it] }
        if (senses.any { it.asleep }) add("a man sleeps")
        if (senses.any { it.base > 0 }) add("a man stays wary")
        val m = Morale.of(w)
        if ((m.peek("fleeing") as Map<*, *>).values.any { it!!.peek("nextTry") != 0L }) add("a man turned back")
        if ((m.peek("fleeing") as Map<*, *>).isNotEmpty()) add("a man flees"); if (m.peek("tying") != null) add("he ties a man")
        if ((m.peek("prisoners") as Map<*, *>).isNotEmpty()) add("a prisoner"); if ((m.peek("freed") as Map<*, *>).isNotEmpty()) add("a freed man walks"); if (m.tied.isNotEmpty()) add("a tied man")
        for (e in w.events) when (e) {
            is Event.Shot -> add(if (e.who == s.id) "his shot" else "a foe's shot"); is Event.Kill -> add("a death"); is Event.Hit -> if (e.target == s.id) add("he is hit"); is Surrendered -> add("a man gives up")
            is Event.CoverBroken -> add("cover breaks"); is Arrived -> add("help comes"); is NightEvent.StepDone -> add("a step is done"); else -> {}
        }
    }.distinct()

    private val seen = sortedMapOf<String, Int>()
    private var opens = 0
    private var ends = 0

    /** Through the bytes into fresh objects. Saved again at once it gives the same bytes. */
    private fun open(ground: Ground, world: World): World {
        fun bytes(of: World) = ground.recordsFor(of).let { it.write(it.capture(of, attempt = 1, step = 1).let { got -> got as? Capture ?: fail("Refused: $got") }) }
        val bytes = bytes(world)
        val opened = assertIs<Reading.Opened>(ground.recordsFor(world).read(bytes)).world
        assertContentEquals(bytes, bytes(opened), "Saved again at once")
        // The full comparison takes long.
        if (opens++ % 5 == 0) assertSamePlay(world, opened)
        return opened
    }

    private fun play(ground: Ground, seed: Long, ticks: Int) {
        val random = Random(seed)
        val live = ground.start(seed).also { it.soldier.hp = 9000.0 }
        val rules = ground.rules()
        val hand = Hand(random, ground)
        val twins = ArrayList<Twin>()
        val chosen = HashMap<String, Int>()
        while (live.tick < ticks && live.status == Status.PLAYING) {
            val deed = hand.next(live)
            deed.act?.invoke(live)
            rules.step(live, deed.input)
            val print = live.fingerprint()
            for (twin in twins.toList()) {
                deed.act?.invoke(twin.world)
                twin.rules.step(twin.world, deed.input)
                val case = "${ground.name}, seed $seed, saved ${twin.saves} times, first after tick ${twin.from} ${twin.why}, now after tick ${live.tick}"
                assertEquals(live.events, twin.world.events, case)
                if (print != twin.world.fingerprint()) fail("$case: " + runCatching { assertSamePlay(live, twin.world) }.exceptionOrNull()?.message)
                if (live.tick - twin.from >= LIFE) {
                    assertSamePlay(live, twin.world)
                    ends++
                    twins -= twin
                } else if (live.status == Status.PLAYING && random.nextInt(60) == 0) {
                    twin.world = open(ground, twin.world)
                    twin.saves++
                }
            }
            if (live.status != Status.PLAYING) break
            val now = moments(live)
            val new = now.filter { (chosen[it] ?: 0) < 3 }
            val rare = new.any { it in RARE }
            if (twins.size < (if (rare) 14 else 7) && (rare || new.isNotEmpty() && random.nextInt(3) == 0 || random.nextInt(150) == 0)) {
                for (moment in now) {
                    chosen.merge(moment, 1, Int::plus)
                    seen.merge(moment, 1, Int::plus)
                }
                twins += Twin(open(ground, live), ground.rules(), live.tick, now)
            }
        }
    }

    @Test
    fun `Wild · whenever it is saved, a loaded run goes on as if nobody had saved it`() {
        for (seed in SEEDS + MORE_SEEDS) {
            if (seed in MORE_SEEDS && seen.keys.containsAll(MOMENTS)) break
            val level = Difficulty.entries[(seed % 3).toInt()]
            val ground = when (seed % 8) {
                0L -> night(level)
                1L -> plain(sight(), level)
                2L -> camp(level)
                3L, 4L -> siege(level)
                else -> yard(seed, level)
            }
            play(ground, seed, ticks = if (ground.name == "camp") 2400 else 1000)
        }
        assertEquals(emptySet(), MOMENTS - seen.keys, "These moments never came, so nothing is proved about them")
        assertTrue(ends > 50, "Only $ends loaded runs were played to the end")
    }
}
