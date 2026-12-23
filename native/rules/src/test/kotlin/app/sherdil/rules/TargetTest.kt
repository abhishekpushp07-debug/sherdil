package app.sherdil.rules

import kotlin.math.cos
import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TargetTest {
    /** A soldier with foes 1, 2 and so on this many metres north of him, side by side so that nobody hides another. */
    private fun world(vararg metres: Double) = Scenario(
        "targets", Size(60.0, 120.0), soldier = Vec2(30.0, 110.0),
        foes = metres.mapIndexed { index, away -> ScenarioFoe(1L + index, FoeKind.BANDOOKCHI, Vec2(30.0, 110.0 - away)) },
    ).world(seed = 7).apply { foes.forEach { it.hp = 1e9 } }

    private val hold = Input(holdFire = true)

    private fun World.step(input: Input = hold): Long? {
        Rules.BASE.step(this, input)
        return soldier.aim.target
    }

    /** His target once the gun has settled and the order counts again. */
    private fun World.settled(): Long? {
        repeat(12) { step() }
        return soldier.aim.target
    }

    @Test
    fun `Aim · threat rule picks the target`() {
        val world = world(15.0, 60.0, 30.0)
        val (near, far, middle) = world.foes
        assertEquals(near.id, world.step(), "The nearest when nobody aims")
        far.aiming = true
        assertEquals(far.id, world.settled(), "A man who aims comes first, however far")
        middle.aiming = true
        assertEquals(far.id, world.settled(), "He keeps the one he has while that one aims")
        far.aiming = false
        assertEquals(middle.id, world.settled(), "Another aims and his own does not")
        middle.aiming = false
        assertEquals(middle.id, world.settled(), "Then he keeps this one, although another is nearer")

        fun first(vararg metres: Double, change: (List<Foe>) -> Unit = {}) = world(*metres).also { change(it.foes) }.step()
        val peek: (List<Foe>) -> Unit = { it[0].posture = Posture.PEEK }
        assertEquals(2, first(15.0, 19.99, change = peek), "In one band the more exposed man comes first")
        assertEquals(1, first(15.0, 20.0, change = peek), "20 m starts the next band")
        assertEquals(1, first(19.99, 15.0), "Equal in one band, so the lower id")
        assertEquals(1, first(80.0), "An iron sight reaches 80 m")
        assertEquals(null, first(80.01), "and not a step further")
    }

    @Test
    fun `Aim · the order of the lists never decides between equals`() {
        // Both stand in the 15 m band and in the open. A third man farther off never matters.
        for (order in listOf(listOf(1L, 2L, 3L), listOf(3L, 2L, 1L), listOf(2L, 3L, 1L))) for (places in listOf(listOf(15.0, 19.9), listOf(19.9, 15.0))) {
            val world = world(*places.toDoubleArray(), 40.0)
            lookAround(world)
            assertEquals(setOf(1L, 2L, 3L), world.visible.toSet())
            world.visible.sortBy { order.indexOf(it) }
            assertEquals(1, bestTarget(world), "In view as $order")
            world.foes.sortBy { order.indexOf(it.id) }
            assertEquals(1, world.step(), "In the world as $order")
        }
    }

    @Test
    fun `Aim · nobody dead, surrendered or civilian is ever his target`() {
        for (tap in listOf(null, 1L)) {
            for (spare in listOf<(Foe) -> Unit>({ it.hp = 0.0 }, { it.surrendered = true })) {
                val world = world(10.0, 40.0)
                spare(world.foes[0])
                world.foes[0].aiming = true
                assertEquals(2, world.step(Input(tap = tap, holdFire = true)))
            }
            val civilian = world(40.0, 41.0).also { it.civilians += Civilian(90, Vec2(30.0, 105.0)) }
            assertEquals(1, civilian.step(Input(tap = 90, holdFire = true)))
        }
    }

    @Test
    fun `Aim · after a new magazine or a sprint he takes the best threat again`() {
        val busy = listOf(Input(reload = true, holdFire = true), Input(mx = 1.0, sprint = true, holdFire = true))
        for (input in busy) {
            val world = world(15.0, 40.0)
            world.soldier.gun?.rounds = 5
            world.foes[1].aiming = true
            assertEquals(2, world.step())
            world.foes[1].aiming = false
            assertEquals(2, world.step(), "He keeps the far man while nothing interrupts him")
            world.step(input)
            assertEquals(null, world.step(input), "$input")
            repeat(reloadTicks(Weapon.INSAS)) { world.step() }
            assertEquals(1, world.step(), "The nearest man again after $input")
        }
    }

    /** The far man is chosen, although the first man is much nearer. */
    private fun chosen() = world(15.0, 40.0).also { assertEquals(2, it.step(Input(tap = 2, holdFire = true))) }

    @Test
    fun `Aim · a tapped target holds until dead or hidden`() {
        val aimed = chosen()
        aimed.foes[0].aiming = true
        repeat(100) { assertEquals(2, aimed.step(), "Even while the near man aims at him") }

        // The wall is wide enough for the far man alone.
        fun World.hideFar() = addCover(CoverKind.BRICK_WALL, Shape.Box(29.0, 80.0, 2.0, 1.0))
        val hidden = chosen()
        repeat(2) {
            val wall = hidden.hideFar()
            repeat(59) { tick -> assertEquals(2, hidden.step(), "Hidden for ${tick + 1} ticks") }
            hidden.removeCover(wall)
            assertEquals(2, hidden.step(), "Seen again, so the two seconds start again")
        }
        hidden.hideFar()
        repeat(59) { hidden.step() }
        assertEquals(1, hidden.step(), "Hidden for two seconds")

        for (end in listOf<(Foe) -> Unit>({ it.hp = 0.0 }, { it.surrendered = true })) {
            val world = chosen()
            end(world.foes[1])
            assertEquals(1, world.step(), "At once")
        }
    }

    @Test
    fun `Aim · a tapped target survives a new magazine and a sprint`() {
        val reloading = chosen()
        reloading.soldier.gun?.rounds = 5
        for (tick in 1..reloadTicks(Weapon.INSAS)) assertEquals(2, reloading.step(Input(reload = tick == 1, holdFire = true)), "Tick $tick of the reload")
        assertEquals(21, reloading.soldier.gun?.rounds, "The new magazine and the round in the chamber")
        val running = chosen()
        repeat(30) {
            assertEquals(2, running.step(Input(mx = 1.0, sprint = true, holdFire = true)))
            assertEquals(Gait.SPRINT, running.soldier.gait)
        }
    }

    @Test
    fun `Aim · a tap is one press on a man in view`() {
        val world = world(15.0, 40.0)
        val wall = world.addCover(CoverKind.BRICK_WALL, Shape.Box(29.0, 80.0, 2.0, 1.0))
        val tap = Input(tap = 2, holdFire = true)
        repeat(5) { assertEquals(1, world.step(tap)) }
        world.removeCover(wall)
        repeat(5) { assertEquals(1, world.step(tap), "The finger went down while he was hidden") }
        world.step()
        assertEquals(2, world.step(tap), "A new press")
        assertEquals(1, world.step(Input(tap = 1, holdFire = true)), "and another man")
    }

    @Test
    fun `Aim · a tapped man past the sight limit is watched and never shot`() {
        fun shots(metres: Double, weapon: Weapon): Int {
            val world = world(metres)
            world.soldier[Slot.LONG0] = world.newGun(weapon)
            return (1..60).sumOf { tick ->
                assertEquals(1, world.step(Input(tap = if (tick == 1) 1 else null)))
                world.events.count { it is Event.Shot }
            }
        }
        val far = world(82.0)
        assertTrue(aimChance(far, far.soldier, far.foes[0], Weapon.INSAS) > Weapon.INSAS.fireAt, "Only the sight stands in the way")
        assertEquals(0, shots(82.0, Weapon.INSAS))
        assertTrue(shots(80.0, Weapon.INSAS) > 0)
        assertTrue(shots(82.0, Weapon.DMR) > 0, "A better sight reaches him")
    }

    /** Foe 1 stands 20 m north of him and foe 2 off to the side, 28 m away. */
    private fun pair(weapon: Weapon = Weapon.INSAS) = world(20.0, 28.0).apply {
        foes[1].pos += Vec2(6.0, 0.0)
        soldier[Slot.LONG0] = newGun(weapon, rounds = 1000)
        repeat(3) { assertEquals(1, step()) }
    }

    /** How many rounds he sends at each man in this time. */
    private fun World.shots(ticks: Int = 300, input: Input = Input()): Map<Long?, Int> = (1..ticks).flatMap {
        step(input)
        events.filterIsInstance<Event.Shot>().map { it.target }
    }.groupingBy { it }.eachCount()

    @Test
    fun `Aim · he leaves a man he would not shoot for one he would`() {
        val lying = pair(Weapon.SNIPER)
        lying.foes[0].stance = Stance.PRONE
        lying.foes[0].aiming = true
        assertEquals(setOf(2L), lying.shots().keys.toSet(), "Too hard to hit, although that man aims at him")

        val middle = Vec2(30.0, 100.0)
        val blocks = mapOf<String, (World) -> Unit>(
            "civilian" to { it.civilians += Civilian(90, middle) },
            "tied man" to { it.tied += middle },
            "prisoner" to { it.foes += Foe(91, FoeKind.BANDOOKCHI, middle, 100.0, Routine.Stand).also { man -> man.surrendered = true } },
        )
        for ((name, block) in blocks) {
            assertEquals(setOf(2L), pair().also(block).shots().keys.toSet(), "A $name in the line")
            val chosen = pair().also(block)
            assertEquals(1, chosen.step(Input(tap = 1)), "$name, and a tap says so")
            assertEquals(emptyMap(), chosen.shots())
            assertEquals(1, chosen.soldier.aim.target)
        }
        val alone = pair(Weapon.SNIPER).also { it.foes.forEach { man -> man.stance = Stance.PRONE } }
        assertEquals(1, alone.step(), "When he would shoot nobody the old order holds")
        alone.foes[1].aiming = true
        assertEquals(2, alone.step())
        alone.foes[0].aiming = true
        assertEquals(2, alone.step())
    }

    @Test
    fun `Aim · neither his own walk nor his own burst makes him leave a man`() {
        // At 78 m he shoots only while he stands. The man at 20 m he would shoot on the move as well.
        val world = world(78.0).also { assertEquals(1, it.step()) }
        world.foes += Foe(2, FoeKind.BANDOOKCHI, Vec2(40.0, 92.0), 1e9, Routine.Stand)
        fun walking(id: Long) = aimChance(world, world.soldier, world.foe(id)!!, Weapon.INSAS, gait = Gait.WALK) >= Weapon.INSAS.fireAt
        assertEquals(listOf(false, true), listOf(walking(1), walking(2)))
        for (tick in 1..30) assertEquals(1, world.step(Input(mx = if (tick % 10 < 5) 0.5 else -0.5, holdFire = true)), "Tick $tick")
        assertEquals(Gait.WALK, world.soldier.gait)

        val gun = world.soldier.gun!!.also { it.bloom = 0.3 }
        fun kicked(id: Long) = aimChance(world, world.soldier, world.foe(id)!!, gun.weapon, gun.bloom, Gait.STILL) >= gun.weapon.fireAt
        assertEquals(listOf(false, true), listOf(kicked(1), kicked(2)))
        assertEquals(1, world.step())
    }

    @Test
    fun `Aim · somebody who walks to and fro across the line costs one change`() {
        val world = pair()
        val walker = Civilian(90, Vec2(26.5, 100.0)).also { world.civilians += it }
        val targets = (0 until 600).map { tick ->
            walker.pos = Vec2(28.5 - 2.0 * cos(tick / 15.0), 100.0)
            world.step()
        }
        assertEquals(listOf<Long?>(1, 2), targets.fold(emptyList<Long?>()) { seen, id -> if (seen.lastOrNull() == id) seen else seen + id })
    }

    @Test
    fun `Aim · he waits half a second for somebody who walks past his man`() {
        val middle = Vec2(30.0, 100.0)
        fun settled() = pair().also { it.settled() }
        fun World.cover(byTied: Boolean = false) { if (byTied) tied += middle else civilians += Civilian(90, middle) }
        fun World.clear() { tied.clear(); civilians.clear() }
        val waits = List<Long?>(14) { 1 }
        for (tied in listOf(false, true)) {
            val world = settled()
            repeat(2) {
                world.cover(tied)
                assertEquals(waits, waits.map { world.step(Input()).also { _ -> assertTrue(world.events.none { it is Event.Shot }) } }, "Tied: $tied")
                world.clear()
                assertEquals(1, world.step(), "Clear again, so the time starts again")
            }
            world.cover(tied)
            assertEquals(waits + listOf<Long?>(2, 2), List(16) { world.step() })
        }
        fun after(change: (World) -> Unit) = settled().also { it.cover() }.also(change).step()
        assertEquals(2, after { it.foes[0].hp = 0.0 })
        assertEquals(2, after { it.foes[1].aiming = true }, "A new danger comes first as ever")
        val lying = pair(Weapon.SNIPER).also { it.cover() }
        lying.foes[0].stance = Stance.PRONE
        assertEquals(2, lying.step(), "He could not hit that man anyway")

        val new = world(20.0).also { it.cover() }
        assertEquals(1, new.step(), "Nobody else is there")
        new.foes += Foe(2, FoeKind.BANDOOKCHI, Vec2(36.0, 82.0), 1e9, Routine.Stand)
        assertEquals(2, new.step(), "He had never been able to shoot that man")

        val alone = world(20.0).also { it.cover() }
        repeat(100) { assertEquals(1, alone.step()) }
        assertEquals(15, alone.soldier.aim.coveredTicks, "The count stops, or a save would find an impossible time")
    }

    @Test
    fun `Aim · men who aim by turns do not keep a slow gun silent`() {
        for (half in listOf(10, 15, 30, 45, 60, 90)) {
            val turns = pair(Weapon.SNIPER)
            val bobbing = pair(Weapon.SNIPER)
            fun World.minute(change: World.(Boolean) -> Unit) = (0 until 1800).sumOf { tick ->
                change(tick / half % 2 == 0)
                step(Input())
                events.count { it is Event.Shot }
            }
            val byTurns = turns.minute { first -> foes[0].aiming = first; foes[1].aiming = !first }
            val upAndDown = bobbing.minute { up -> foes[0].aiming = up; foes[0].stance = if (up) Stance.STAND else Stance.PRONE }
            assertTrue(byTurns >= 15 && upAndDown >= 15, "Every $half ticks: $byTurns and $upAndDown rounds in a minute")
        }
    }

    @Test
    fun `Aim · a new danger waits until his gun has settled, unless it is very near`() {
        // The gun settles for 0.35 s, which is 11 ticks, and fires on the last of them.
        fun targets(change: (World) -> Unit, input: Input = Input()): List<Long?> {
            val world = world(20.0, 28.0).apply { foes[1].pos += Vec2(6.0, 0.0) }
            assertEquals(1, world.step(Input()))
            change(world)
            return (2..13).map { world.step(input).also { _ -> if (world.events.any { it is Event.Shot }) assertTrue(it >= 11) } }
        }
        val waits = List<Long?>(10) { 1 } + listOf<Long?>(2, 2)
        val atOnce = List<Long?>(12) { 2 }
        fun World.second(metres: Double) { foes[1].pos = soldier.pos + Vec2(metres, 0.0) }
        assertEquals(waits, targets({ it.foes[1].aiming = true }))
        assertEquals(waits, targets({ it.second(5.0); it.foes[1].aiming = true }), "At five metres he waits")
        assertEquals(atOnce, targets({ it.second(4.99); it.foes[1].aiming = true }), "but not a step nearer")
        assertEquals(List<Long?>(12) { 1 }, targets({ it.second(4.99) }), "A near man who does not come first changes nothing")
        val covered = targets({ it.second(4.99); it.foes[1].aiming = true; it.civilians += Civilian(90, it.soldier.pos + Vec2(2.0, 0.0)) })
        assertEquals(List<Long?>(12) { 1 }, covered, "nor one he may not shoot")

        // Two steps make the man clear before him, and then somebody walks past while the gun settles and the other man aims.
        val passed = pair().also { it.civilians += Civilian(90, Vec2(30.0, 100.0)); it.foes[1].aiming = true }
        assertEquals(List<Long?>(8) { 1 } + 2L, List(9) { passed.step() }, "Somebody who walks past does not end the wait")

        val losses = mapOf<String, (World) -> Unit>(
            "dead" to { it.foes[0].hp = 0.0 }, "surrendered" to { it.foes[0].surrendered = true },
            "hidden" to { it.addCover(CoverKind.BRICK_WALL, Shape.Box(29.0, 95.0, 2.0, 1.0)) },
        )
        for ((name, lose) in losses) assertEquals(atOnce, targets(lose), name)
        assertEquals(atOnce, targets({}, Input(tap = 2)), "A tap never waits")
    }

    @Test
    fun `Aim · blind fire goes first to a man it would shoot too`() {
        val blind = Input(aad = true, blind = true)
        val middle = Vec2(30.0, 100.0)
        // With a mark he aimed at the first man before he went down. Without one blind fire looks for itself.
        fun ducked(weapon: Weapon = Weapon.INSAS, marked: Boolean = true) = pair(weapon).also {
            if (!marked) it.soldier.aim.target = null
            it.addCover(CoverKind.SANDBAG_WALL, Shape.Box(28.0, 109.0, 4.0, 0.4))
        }
        for (marked in listOf(true, false)) {
            fun shot(weapon: Weapon = Weapon.INSAS, change: (World) -> Unit = {}): Set<Long?> {
                val world = ducked(weapon, marked).also(change)
                world.shots(20, blind.copy(holdFire = true))
                assertEquals(Guard.DUCKED, world.soldier.guard)
                if (!marked) world.soldier.shelter = world.soldier.shelter!!.copy(mark = null)
                return world.shots(100, blind).keys.toSet()
            }
            assertEquals(setOf<Long?>(1), shot(), "The marked man, or the nearest")
            assertEquals(setOf<Long?>(2), shot { it.civilians += Civilian(90, middle) }, "Marked: $marked, behind a civilian")
            assertEquals(setOf<Long?>(2), shot { it.tied += middle }, "Marked: $marked, behind a tied man")
            assertEquals(setOf<Long?>(2), shot(Weapon.SNIPER) { it.foes[0].stance = Stance.PRONE }, "Marked: $marked, lying down")
            assertEquals(setOf<Long?>(1), shot { world ->
                val (first, second) = world.foes
                second.pos = first.pos.also { first.pos = second.pos }
                world.civilians += Civilian(90, middle)
            }, "Marked: $marked, and the nearer man comes later in the list")
            assertEquals(emptySet(), shot { it.civilians += listOf(middle, Vec2(32.0, 100.0)).map { at -> Civilian(90, at) } }, "Nobody is clear")
        }
        val nobody = ducked().also { it.civilians += listOf(middle, Vec2(32.0, 100.0)).map { at -> Civilian(90, at) } }
        nobody.shots(20, blind)
        assertEquals(1, blindAim(nobody, nobody.soldier.gun!!)?.second?.id, "Then the old order holds")

        // Round high cover the line runs from the gun he holds out. This civilian is clear of the line from his own place.
        val high = pair()
        high.addCover(CoverKind.STONE_WALL_HIGH, Shape.Box(28.3, 109.0, 2.0, 0.4))
        high.civilians += Civilian(90, Vec2(31.3, 100.0))
        assertEquals(null, protectedInLine(high, high.soldier.pos, high.foes[0].pos))
        assertEquals(setOf<Long?>(2), high.shots(100, blind).keys)
    }

    @Test
    fun `Aim · the gun he asks about decides, and exactly good enough is enough`() {
        val pistol = pair(Weapon.SNIPER).also { it.foes[0].aiming = true; it.foes[1].pos = Vec2(40.0, 107.0) }
        val chance = aimChance(pistol, pistol.soldier, pistol.foes[0], Weapon.PISTOL)
        assertTrue(chance >= Weapon.PISTOL.fireAt && chance < Weapon.SNIPER.fireAt, "$chance")
        assertEquals(1, bestTarget(pistol, Gun(100, Weapon.PISTOL), current = null))
        pistol.foes[0].pos = Vec2(30.0, 80.0)
        assertTrue(aimChance(pistol, pistol.soldier, pistol.foes[0], Weapon.PISTOL) < Weapon.PISTOL.fireAt)
        assertEquals(2, bestTarget(pistol, Gun(100, Weapon.PISTOL), current = null))

        val edge = world(74.95726495726495, 20.0).also { it.soldier[Slot.LONG0] = it.newGun(Weapon.CARBINE) }
        edge.foes[1].pos += Vec2(10.0, 0.0)
        edge.foes[0].aiming = true
        assertEquals(Weapon.CARBINE.fireAt, aimChance(edge, edge.soldier, edge.foes[0], Weapon.CARBINE))
        assertEquals(1, edge.step())
    }

    /** The rule of docs/v2/ACCURACY.md written as one sort, with sight checked for everyone. */
    private fun World.ranked(): List<Pair<Foe, List<Double>>> {
        val gun = checkNotNull(soldier.gun)
        return foes.filter {
            it.hostile && it.id in visible && distance(soldier.pos, it.pos) <= gun.weapon.sight.limit && hitChance(this, soldier, it, gun.weapon, gun.bloom) > 0.0
        }.map {
            val worth = aimChance(this, soldier, it, gun.weapon, gait = Gait.STILL) >= gun.weapon.fireAt
            it to listOf(
                if (worth && (it.id == soldier.aim.target && soldier.aim.coveredTicks < 15 || protectedInLine(this, soldier.pos, it.pos) == null)) 0.0 else 1.0, if (it.aiming) 0.0 else 1.0, if (it.id == soldier.aim.target) 0.0 else 1.0, floor(distance(soldier.pos, it.pos) / 5),
                -targetFactor(this, soldier, it), it.id.toDouble(),
            )
        }.sortedWith { (_, a), (_, b) -> a.zip(b).map { (x, y) -> x.compareTo(y) }.firstOrNull { it != 0 } ?: 0 }
    }

    @Test
    fun `Aim · looking only at likely men gives the same target as looking at all`() {
        val rng = Rng(5)
        val decided = IntArray(6)
        var unseen = 0
        repeat(20_000) { index ->
            fun place() = Vec2(rng.between(1.0, 59.0), rng.between(20.0, 119.0))
            val soldier = Soldier(0, Vec2(30.0, 110.0), 100.0).apply {
                this[Slot.LONG0] = Gun(100, rng.pick(listOf(Weapon.INSAS, Weapon.SHOTGUN, Weapon.DMR)))
                stance = rng.pick(Stance.entries)
                gait = rng.pick(Gait.entries)
            }
            val foes = List(6) {
                val at = if (rng.next() < 0.5) place() else Vec2(30.0, 110.0 - rng.pick(listOf(5.0, 12.0, 14.99, 15.0, 20.0, 80.0)))
                Foe(1L + it, FoeKind.BANDOOKCHI, at, if (rng.next() < 0.1) 0.0 else 100.0, Routine.Stand).apply {
                    posture = rng.pick(Posture.entries)
                    stance = rng.pick(Stance.entries)
                    heading = rng.between(-3.0, 3.0)
                    aiming = rng.next() < 0.2
                    surrendered = rng.next() < 0.1
                    if (rng.next() < 0.5) velocity = Vec2(rng.between(-3.0, 3.0), rng.between(-3.0, 3.0))
                }
            }
            val cover = List(4) {
                val at = place()
                Cover(20L + it, rng.pick(CoverKind.entries), Shape.Box(at.x, at.y, rng.between(0.3, 8.0), 0.6), hp = 0.0)
            }
            val hill = if (index % 2 == 0) emptyList() else listOf(Zone(Shape.Circle(30.0, 110.0, 4.0), Surface.GROUND, ground = 3.0))
            val world = World(1, Size(60.0, 120.0), soldier, nextId = 200, foes = foes, cover = cover, zones = hill)
            repeat(2) { world.civilians += Civilian(50L + it, Vec2(rng.between(20.0, 40.0), rng.between(60.0, 109.0))) }
            lookAround(world)
            // Foes act after he looked around, so some men on his list have stepped out of sight by now.
            for (foe in foes) if (rng.next() < 0.2) foe.pos = place()
            for (last in world.visible.lastIndex downTo 1) world.visible.add(world.visible.removeAt(rng.below(last + 1)))
            soldier.aim.target = rng.pick(listOf(null, 1L, 4L))
            soldier.aim.coveredTicks = rng.pick(listOf(0, 14, 15))

            val ranked = world.ranked()
            assertEquals(ranked.firstOrNull()?.first?.id, bestTarget(world), "World $index")
            if (ranked.size > 1) decided[ranked[0].second.zip(ranked[1].second).indexOfFirst { (a, b) -> a != b }]++
            if (world.visible.any { id -> !lineOfSight(world, soldier.pos, soldier.eyes, foes[id.toInt() - 1].pos, foes[id.toInt() - 1].eyes) }) unseen++
        }
        println("Decided by whom he would shoot, aiming, current, band, exposure and id: ${decided.toList()}. Worlds with a man who stepped out of sight: $unseen")
        assertTrue(decided.all { it > 100 } && unseen > 1000, "${decided.toList()} $unseen")
    }
}
