package app.sherdil.rules

import app.sherdil.rules.tools.Bar
import app.sherdil.rules.tools.armourPanels
import app.sherdil.rules.scenarios.range
import org.junit.jupiter.api.DisplayName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DamageTest {
    /** The gear table keeps its numbers inside sentences, such as "absorbs 40%; durability 170". */
    private fun numberAfter(word: String, sentence: String) =
        checkNotNull(Regex("$word (\\d+)").find(sentence)) { "No $word in: $sentence" }.groupValues[1].toDouble()

    @Test
    fun `Difficulty · one table equals the design`() {
        val levels = Design.table("difficulty").asJsonArray.map { it.asJsonObject }
        val table = levels.associate { row ->
            row.need("id").asString to listOf("enemy_damage", "reaction", "skill").map { row.need(it).asDouble }
        }
        assertEquals(table, Difficulty.entries.associate { it.name.lowercase() to listOf(it.damage, it.reaction, it.skill) })
        for (kind in FoeKind.entries) for (level in Difficulty.entries) {
            val (_, reaction, skill) = table.getValue(level.name.lowercase())
            assertEquals(Tuned(kind.react * reaction, kind.skill * skill), tuned(kind, level), "$kind $level")
        }
    }

    @Test
    fun `Damage · armour numbers match the gear table`() {
        val table = Design.table("gear").asJsonObject.need("gear").asJsonArray.map { it.asJsonObject }
            .filter { it.need("id").asString.matches(Regex("(vest|helmet)\\d+")) }
            .associate { row ->
                val effect = row.need("effect").asString
                row.need("id").asString to (numberAfter("absorbs", effect) / 100 to numberAfter("durability", effect))
            }
        val ours = ArmourLevel.entries.flatMap { level ->
            val number = level.ordinal + 1
            listOf(
                "vest$number" to (level.share to level.newVest().left),
                "helmet$number" to (level.share to level.newHelmet().left),
            )
        }.toMap()
        assertEquals(table, ours)
    }

    @Test
    fun `Damage · foes wear their table vest`() {
        val table = Design.table("enemies").asJsonArray.map { it.asJsonObject }
            .associate { it.need("id").asString to it.need("vest").asInt }
        val ground = Scenario(
            id = "parade", size = Size(20.0, 20.0), soldier = Vec2(10.0, 10.0),
            foes = FoeKind.entries.mapIndexed { index, kind -> ScenarioFoe(1L + index, kind, Vec2(1.0 + index, 1.0)) },
        )
        val world = ground.world(seed = 7)
        assertEquals(table, world.foes.associate { it.kind.id to (it.vest?.level?.let { level -> level.ordinal + 1 } ?: 0) })

        fun worn(kind: FoeKind) = world.foes.first { it.kind == kind }.let { it.vest?.left to it.helmet }
        assertEquals(120.0 to null, worn(FoeKind.BANDOOKCHI))
        assertEquals(240.0 to Armour(ArmourLevel.TWO, 150.0), worn(FoeKind.BHAARI))
        assertEquals(null to null, worn(FoeKind.PEHREDAR))
        assertEquals(listOf(FoeKind.BHAARI), world.foes.filter { it.helmet != null }.map { it.kind })
        assertEquals(null to null, world.soldier.vest to world.soldier.helmet)

        val late = checkNotNull(world.foe(world.addFoe(FoeKind.SARDAR, Vec2(5.0, 5.0))))
        assertEquals(ArmourLevel.TWO.newVest(), late.vest, "A foe who arrives later is dressed too")
        late.vest = null
        assertEquals(null, late.copy().vest, "A copy must not mend a broken vest")

        val bhaari = world.foes.first { it.kind == FoeKind.BHAARI }
        bhaari.helmet = null
        assertEquals(null, bhaari.copy().helmet, "A copy must not mend a broken helmet")
        bhaari.vest = bhaari.vest?.copy(left = 1.0)
        assertEquals(240.0, ground.world(seed = 7).foes.first { it.kind == FoeKind.BHAARI }.vest?.left, "Each world has its own armour")
    }

    @Test
    fun `Damage · the scenario dresses the soldier`() {
        val plain = Scenario(id = "wardrobe", size = Size(9.0, 9.0), soldier = Vec2(4.0, 4.0))
        fun dressed(kit: Kit) = plain.copy(kit = kit).world(seed = 7).soldier.let { it.vest to it.helmet }

        assertEquals(Armour(ArmourLevel.TWO, 170.0) to Armour(ArmourLevel.ONE, 80.0), dressed(Kit(ArmourLevel.TWO, ArmourLevel.ONE)))
        for (level in ArmourLevel.entries) {
            assertEquals(level.newVest() to null, dressed(Kit(vest = level)))
            assertEquals(null to level.newHelmet(), dressed(Kit(helmet = level)))
        }
        assertEquals(null to null, plain.world(seed = 7).soldier.let { it.vest to it.helmet })
    }

    @Test
    fun `Damage · every state of armour has its own fingerprint`() {
        val plain = Scenario(id = "wardrobe", size = Size(9.0, 9.0), soldier = Vec2(4.0, 4.0))
        val piece = Armour(ArmourLevel.ONE, left = 50.0)
        val wardrobes = listOf(
            null to null, piece to null, null to piece, piece to piece,
            piece.copy(left = 49.0) to null, piece.copy(level = ArmourLevel.TWO) to null,
        )
        val prints = wardrobes.map { (vest, helmet) ->
            val world = plain.world(seed = 7)
            world.soldier.vest = vest
            world.soldier.helmet = helmet
            world.fingerprint()
        }
        assertEquals(wardrobes.size, prints.toSet().size)
    }

    /** The soldier and one bare foe with the given health, ten metres apart. */
    private fun duel(hp: Double = 1000.0): World {
        val scenario = Scenario(
            id = "duel", size = Size(20.0, 20.0), soldier = Vec2(10.0, 15.0),
            foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(10.0, 5.0))),
        )
        return scenario.world(seed = 7).also { it.foes[0].hp = hp }
    }

    /** One hit by the soldier on the foe of a duel. */
    private val shot = Hit(target = 5, damage = 100.0, cause = Cause.BULLET, from = Vec2(10.0, 15.0), by = 0, weapon = Weapon.INSAS, gun = 6)

    @Test
    fun `Damage · vest levels absorb their share`() {
        fun lost(vest: ArmourLevel?, cause: Cause = Cause.BULLET): Double {
            val world = duel()
            world.foes[0].vest = vest?.newVest()
            applyHit(world, shot.copy(cause = cause))
            return 1000.0 - world.foes[0].hp
        }
        assertEquals(listOf(70.0, 60.0, 45.0), ArmourLevel.entries.map { lost(it) })
        assertEquals(100.0, lost(vest = null))
        assertEquals(listOf(45.0, 45.0, 100.0), listOf(Cause.BLAST, Cause.BLADE, Cause.FALL).map { lost(ArmourLevel.THREE, it) }, "Only a fall passes the vest")

        val world = duel()
        world.soldier.vest = ArmourLevel.ONE.newVest()
        applyHit(world, shot.copy(target = 0, by = 5, damage = 20.0, scale = 0.5))
        assertEquals(96.5, world.soldier.hp, "The soldier's own vest works, after cover and the standard difficulty took half each")
    }

    @Test
    fun `Damage · durability drops by what it absorbs`() {
        val world = duel()
        val foe = world.foes[0]
        foe.vest = ArmourLevel.ONE.newVest()
        val seen = List(5) {
            world.events.clear()
            val before = foe.hp
            applyHit(world, shot)
            Triple(before - foe.hp, foe.vest?.left, world.events.filterIsInstance<Event.ArmourBroken>())
        }
        val broken = Event.ArmourBroken(who = 5, ArmourPiece.VEST)
        assertEquals(listOf(70.0, 70.0, 70.0, 70.0, 100.0), seen.map { it.first })
        assertEquals(listOf(90.0, 60.0, 30.0, null, null), seen.map { it.second })
        assertEquals(listOf(emptyList(), emptyList(), emptyList(), listOf(broken), emptyList()), seen.map { it.third })

        foe.vest = Armour(ArmourLevel.ONE, left = 10.0)
        foe.hp = 1000.0
        applyHit(world, shot)
        assertEquals(910.0 to null, foe.hp to foe.vest, "The last hit is softened only by what was left")

        // 25 hits of 4.8 use up 120 exactly, but in binary a speck is left over. That is not a vest.
        foe.vest = ArmourLevel.ONE.newVest()
        repeat(25) { applyHit(world, shot.copy(damage = 16.0)) }
        assertEquals(null, foe.vest)
    }

    // A function name cannot hold a full stop, so the display name carries the exact words.
    @Test
    @DisplayName("Damage · a head hit counts 2.2 before the helmet")
    fun `a head hit counts more before the helmet`() {
        val headshot = shot.copy(damage = 27.0, head = true)
        fun lost(hit: Hit, vest: ArmourLevel? = null, helmet: ArmourLevel? = null): Double {
            val world = duel()
            world.foes[0].vest = vest?.newVest()
            world.foes[0].helmet = helmet?.newHelmet()
            applyHit(world, hit)
            return 1000.0 - world.foes[0].hp
        }
        val table = listOf(null to 59.4, ArmourLevel.ONE to 41.58, ArmourLevel.TWO to 35.64, ArmourLevel.THREE to 26.73)
        for ((helmet, damage) in table) assertEquals(damage, lost(headshot, helmet = helmet), 1e-9, "Helmet $helmet")
        assertEquals(59.4, lost(headshot, vest = ArmourLevel.THREE), 1e-9, "A vest does not cover the head")
        assertEquals(27.0, lost(headshot.copy(head = false), helmet = ArmourLevel.THREE), 1e-9, "A helmet does not cover the body")

        val world = duel()
        val foe = world.foes[0]
        foe.vest = ArmourLevel.ONE.newVest()
        foe.helmet = ArmourLevel.ONE.newHelmet()
        val broken = List(5) {
            world.events.clear()
            applyHit(world, headshot)
            world.events.filterIsInstance<Event.ArmourBroken>()
        }
        // Each hit wears off 17.82, so the fifth finds only 8.72 of the 80 left.
        assertEquals(List(4) { emptyList<Event>() } + listOf(listOf(Event.ArmourBroken(5, ArmourPiece.HELMET))), broken)
        assertEquals(1000.0 - 5 * 59.4 + 80.0, foe.hp, 1e-9)
        assertEquals(ArmourLevel.ONE.newVest() to null, foe.vest to foe.helmet)
    }

    @Test
    @DisplayName("Damage · helmet three survives one .338 head hit")
    fun `helmet three survives one sniper head hit`() {
        val sniped = shot.copy(damage = 220.0, weapon = Weapon.SNIPER, head = true)
        val whole = ArmourLevel.THREE.newHelmet()
        fun after(hit: Hit, helmet: Armour?, hp: Double = 100.0): World {
            val world = duel(hp)
            world.foes[0].helmet = helmet
            applyHit(world, hit)
            return world
        }
        fun World.told() = events.map { it::class.simpleName }

        val world = after(sniped, whole)
        val foe = world.foes[0]
        assertEquals(1.0 to null, foe.hp to foe.helmet)
        assertEquals(listOf("Hit", "ArmourBroken"), world.told())
        assertEquals(99.0, world.events.filterIsInstance<Event.Hit>().single().damage)
        applyHit(world, sniped)
        assertEquals(0.0, foe.hp, "The second one kills")

        val deadly = mapOf(
            "a worn helmet" to after(sniped, whole.copy(left = 229.0)),
            "a lesser helmet" to after(sniped, ArmourLevel.TWO.newHelmet()),
            "another calibre" to after(sniped.copy(weapon = Weapon.DMR), whole),
            "a blast" to after(sniped.copy(cause = Cause.BLAST), whole),
            "a body hit" to after(sniped.copy(head = false), whole),
        )
        for ((why, end) in deadly) assertEquals(0.0 to "Kill", end.foes[0].hp to end.told().last(), why)

        // A level 3 vest worn down to 230 holds the same numbers as a new helmet, and still saves nobody.
        val vested = duel(hp = 50.0)
        vested.foes[0].vest = whole
        applyHit(vested, sniped.copy(head = false))
        assertEquals(0.0, vested.foes[0].hp)

        val weak = after(sniped, whole, hp = 0.5)
        assertEquals(0.5 to listOf("Hit", "ArmourBroken"), weak.foes[0].hp to weak.told(), "The helmet never heals")

        // 132 would kill a bare head, but only 59.4 gets through, so the helmet is worn and not spent.
        val shielded = after(sniped.copy(damage = 60.0), whole).foes[0]
        assertEquals(40.6, shielded.hp, 1e-9)
        assertEquals(157.4, shielded.helmet?.left ?: 0.0, 1e-9)

        // Half the force costs the helmet 133.1 and leaves 108.9, which this man survives without the rule.
        val strong = after(sniped.copy(scale = 0.5), whole, hp = 420.0)
        assertEquals(311.1, strong.foes[0].hp, 1e-9)
        assertEquals(96.9, strong.foes[0].helmet?.left ?: 0.0, 1e-9)
        // The same hit would kill this one, so the helmet gives all it has.
        val saved = after(sniped.copy(scale = 0.5), whole)
        assertEquals(1.0 to null, saved.foes[0].hp to saved.foes[0].helmet)
    }

    @Test
    fun `Damage · a killing hit breaks the vest before the kill`() {
        val world = duel(hp = 1.0)
        world.foes[0].vest = Armour(ArmourLevel.ONE, left = 1.0)
        applyHit(world, shot)
        assertEquals(listOf("Hit", "ArmourBroken", "Kill"), world.events.map { it::class.simpleName })
    }

    @Test
    fun `Damage · impossible armour is a problem in the world`() {
        for (left in listOf(0.0, -1.0, 120.5, Double.NaN, Double.POSITIVE_INFINITY)) {
            val world = duel()
            world.foes[0].vest = Armour(ArmourLevel.ONE, left)
            assertEquals("Foe 5 has an impossible vest", world.problem(), "$left")
        }
        val world = duel()
        world.soldier.vest = ArmourLevel.ONE.newVest()
        assertEquals(null, world.problem())
        // A helmet lasts less long than a vest of the same level.
        world.soldier.helmet = ArmourLevel.ONE.newVest()
        assertEquals("Soldier has an impossible helmet", world.problem())
    }

    @Test
    fun `Damage · a hit reports the health really lost`() {
        val world = duel(hp = 30.0)
        world.soldier.aim.target = 5
        world.visible += 5
        applyHit(world, shot)
        val at = Vec2(10.0, 5.0)
        val hit = Event.Hit(who = 0, target = 5, at, damage = 30.0, Cause.BULLET, shot.from, Weapon.INSAS, gun = 6, head = false)
        assertEquals(listOf(hit, Event.Kill(who = 0, target = 5, at, Cause.BULLET, shot.from, Weapon.INSAS, gun = 6, head = false)), world.events)
        assertEquals(10.0, hit.distance)
        assertEquals(null to emptyList(), world.soldier.aim.target to world.visible.toList(), "Nobody aims at the dead")
    }

    @Test
    fun `Damage · nobody lives on rounding dust`() {
        val world = duel(hp = 0.8)
        applyHit(world, shot.copy(damage = 0.7))
        applyHit(world, shot.copy(damage = 0.1))
        assertEquals(0.0, world.foes[0].hp)
        assertEquals(1, world.events.count { it is Event.Kill })
    }

    @Test
    fun `Damage · a hit without a victim or real damage changes nothing`() {
        val nothing = listOf(0.0, -5.0, Double.NaN, Double.POSITIVE_INFINITY)
        val hits = nothing.map { shot.copy(damage = it) } + nothing.map { shot.copy(scale = it) } +
            shot.copy(damage = -5.0, scale = -1.0) + shot.copy(target = 99)
        for (hit in hits) {
            val world = duel()
            val before = world.fingerprint()
            applyHit(world, hit)
            assertEquals(before, world.fingerprint(), "$hit")
            assertEquals(emptyList(), world.events, "$hit")
        }
        val world = duel(hp = 0.0)
        applyHit(world, shot)
        assertEquals(emptyList(), world.events, "The dead cannot be killed again")
    }

    @Test
    fun `Damage · still and scoped doubles head chance`() {
        val shots = 4000
        fun share(weapon: Weapon, gait: Gait, byFoe: Boolean = false): Double {
            val world = duel()
            val (soldier, foe) = world.soldier to world.foes[0]
            // The target always does the opposite, so only the shooter's own stillness can count.
            soldier.gait = if (!byFoe) gait else if (gait == Gait.STILL) Gait.WALK else Gait.STILL
            if ((gait != Gait.STILL) == byFoe) foe.velocity = Vec2(0.0, 1.0)
            repeat(shots) {
                soldier.hp = 1000.0
                foe.hp = 1000.0
                if (byFoe) shootAt(world, foe, weapon, soldier, chance = 1.0) else shootAt(world, soldier, weapon, foe, chance = 1.0)
            }
            val hits = world.events.filterIsInstance<Event.Hit>()
            assertEquals(shots, hits.size)
            return hits.count { it.head } / shots.toDouble()
        }
        assertEquals(0.2, share(Weapon.DMR, Gait.WALK), 0.025)
        assertEquals(0.4, share(Weapon.DMR, Gait.STILL), 0.025)
        assertEquals(0.7, share(Weapon.SNIPER, Gait.STILL), 0.025)
        assertEquals(0.1, share(Weapon.INSAS, Gait.STILL), 0.025, "A rifle without a scope gains nothing")
        assertEquals(0.0, share(Weapon.SHOTGUN, Gait.STILL))
        assertEquals(0.4, share(Weapon.DMR, Gait.STILL, byFoe = true), 0.025, "The rule is the same for foes")
        assertEquals(0.2, share(Weapon.DMR, Gait.WALK, byFoe = true), 0.025)
    }

    @Test
    fun `Damage · only a round that reaches him rolls for the head`() {
        fun draws(weapon: Weapon, chance: Double, wall: Boolean = false): Int {
            val world = duel()
            if (wall) world.addCover(CoverKind.BRICK_WALL, Shape.Box(8.0, 9.0, 4.0, 1.0))
            val fresh = world.rng.copy()
            shootAt(world, world.soldier, weapon, world.foes[0], chance)
            val next = world.rng.copy().next()
            return generateSequence { fresh.next() }.take(9).indexOf(next)
        }
        assertEquals(2, draws(Weapon.INSAS, chance = 1.0), "One for the hit and one for the head")
        assertEquals(2, draws(Weapon.SHOTGUN, chance = 1.0), "A gun that never strikes the head draws all the same")
        assertEquals(1, draws(Weapon.INSAS, chance = 1.0, wall = true))
        assertEquals(3, draws(Weapon.INSAS, chance = 0.0), "One for the miss and two for where it lands")
    }

    @Test
    fun `Damage · distance weakens damage like accuracy`() {
        assertEquals(listOf(27.0, 27.0), listOf(5.0, 45.0).map { damageAt(Weapon.INSAS, it) })
        assertEquals(9.45, damageAt(Weapon.INSAS, 110.0), 1e-9)
        assertEquals(0.0, damageAt(Weapon.INSAS, 127.0))
        assertEquals(30.3, damageAt(Weapon.AK, 45.0), 0.05)

        for (weapon in Weapon.entries) {
            assertEquals(weapon.damage, damageAt(weapon, weapon.bestRange), "$weapon at its best range")
            assertEquals(weapon.damage * 0.35, damageAt(weapon, weapon.maxRange * 1.0000001), 1e-4, "$weapon at its greatest range")
            assertEquals(0.0, damageAt(weapon, weapon.maxRange * 1.16), "$weapon beyond it")
        }
        // High ground carries a round farther. It never makes it stronger than the weapon.
        assertEquals(27.0, damageAt(Weapon.INSAS, 5.0, boost = 1.15))
        assertEquals(27.0, damageAt(Weapon.INSAS, 45.0 * 1.15, boost = 1.15), 1e-9)

        val field = Scenario("field", Size(20.0, 200.0), Vec2(10.0, 150.0), foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(10.0, 105.0)))).world(seed = 7)
        fun chanceAt(metres: Double): Double {
            field.foes[0].pos = Vec2(10.0, 150.0 - metres)
            return hitChance(field, field.soldier, field.foes[0], Weapon.INSAS)
        }
        for (metres in listOf(60.0, 80.0, 110.0, 127.0)) {
            assertEquals(damageAt(Weapon.INSAS, metres) / 27.0, chanceAt(metres) / chanceAt(45.0), 1e-9, "Both fade alike at $metres m")
        }
    }

    /** A duel with one piece of cover right in front of a foe who crouches behind it. */
    private fun behind(kind: CoverKind): World {
        val world = duel()
        world.foes[0].stance = Stance.CROUCH
        world.addCover(kind, Shape.Box(9.0, 5.5, 2.0, 0.5))
        return world
    }

    @Test
    fun `Damage · thin cover halves damage by class`() {
        /** The health one certain body hit costs the foe behind this cover. */
        fun lost(weapon: Weapon, kind: CoverKind): Double {
            val world = behind(kind)
            do {
                world.foes[0].hp = 1000.0
                world.events.clear()
                shootAt(world, world.soldier, weapon, world.foes[0], chance = 1.0)
            } while (world.events.any { it is Event.Hit && it.head })
            return 1000.0 - world.foes[0].hp
        }
        assertEquals(13.5, lost(Weapon.INSAS, CoverKind.CRATE), "Class 1 goes through wood")
        assertEquals(13.5, lost(Weapon.INSAS, CoverKind.TIN_SHEET))
        assertEquals(0.0, lost(Weapon.INSAS, CoverKind.HUT_WALL), "but not through a thin wall")
        assertEquals(17.0, lost(Weapon.AK, CoverKind.HUT_WALL), "Class 2 does")
        assertEquals(0.0, lost(Weapon.AK, CoverKind.WRECK))
        assertEquals(110.0, lost(Weapon.SNIPER, CoverKind.WRECK), "Class 3 goes through steel")
        assertEquals(0.0, lost(Weapon.SNIPER, CoverKind.STONE_WALL_LOW), "Nothing goes through stone")
        assertEquals(0.0, lost(Weapon.PISTOL, CoverKind.CRATE), "A pistol stops in wood")

        val world = behind(CoverKind.FENCE)
        world.addCover(CoverKind.FENCE, Shape.Box(9.0, 6.2, 2.0, 0.1))
        world.foes[0].vest = ArmourLevel.ONE.newVest()
        applyHit(world, shot.copy(damage = 100.0, scale = bulletPath(world, shot.from, 1.6, world.foes[0].pos, 1.0, penetration = 1).scale))
        assertEquals(982.5, world.foes[0].hp, "Two fences leave a quarter, and the vest takes its share of that")
    }

    @Test
    fun `Damage · a crate is shot to pieces`() {
        val world = behind(CoverKind.CRATE)
        val crate = world.cover.single()
        fun shoot(weapon: Weapon): Pair<Double, List<String?>> {
            world.foes[0].hp = 1000.0
            world.events.clear()
            shootAt(world, world.soldier, weapon, world.foes[0], chance = 1.0)
            assertEquals(emptyList(), world.events.filter { it is Event.Hit && it.head }, "This seed has body hits only")
            return 1000.0 - world.foes[0].hp to world.events.map { it::class.simpleName }
        }
        val through = listOf("Shot", "Noise", "Hit")

        assertEquals(0.0 to listOf("Shot", "Noise", "Miss", "Impact"), shoot(Weapon.PISTOL))
        assertEquals(96.0, crate.hp, "A round that stops in the wood wears it too")
        for (left in listOf(69.0, 42.0, 15.0)) {
            assertEquals(13.5 to through, shoot(Weapon.INSAS))
            assertEquals(left, crate.hp)
        }
        assertEquals(13.5 to listOf("Shot", "Noise", "CoverBroken", "Hit"), shoot(Weapon.INSAS), "The round that breaks it was still slowed")
        assertEquals(emptyList(), world.cover)
        assertEquals(27.0 to through, shoot(Weapon.INSAS))

        val far = behind(CoverKind.HUT_WALL)
        far.addCover(CoverKind.FENCE, Shape.Box(9.0, 9.0, 2.0, 0.1))
        far.soldier.stance = Stance.CROUCH
        shootAt(far, far.soldier, Weapon.INSAS, far.foes[0], chance = 1.0)
        assertEquals(listOf(223.0, 53.0), far.cover.map { it.hp }, "Every piece it meets takes the whole round")

        val stone = behind(CoverKind.STONE_WALL_LOW)
        shootAt(stone, stone.soldier, Weapon.SNIPER, stone.foes[0], chance = 1.0)
        assertEquals(0.0 to null, stone.cover.single().hp to stone.problem(), "Stone never changes")

        val missed = behind(CoverKind.CRATE)
        shootAt(missed, missed.soldier, Weapon.INSAS, missed.foes[0], chance = 0.0)
        assertEquals(120.0, missed.cover.single().hp, "A round that goes wide leaves it alone")
    }

    @Test
    fun `Damage · fire uses armour, range and cover`() {
        /** The soldier and one bandookchi in a vest, in the open and this far apart. */
        fun field(metres: Double, seed: Long = 7) = Scenario(
            id = "field", size = Size(20.0, 200.0), soldier = Vec2(10.0, 190.0),
            foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(10.0, 190.0 - metres))),
        ).world(seed)

        /** Plays until the soldier's own fire first hits, and gives back that hit. */
        fun firstHit(world: World): Event.Hit {
            repeat(300) {
                Rules.BASE.step(world, Input())
                world.events.filterIsInstance<Event.Hit>().firstOrNull()?.let { return it }
            }
            error("He never hit")
        }

        val fights = (1L..60L).map { seed -> field(45.0, seed).let { it to firstHit(it) } }
        val (body, wound) = fights.first { (_, hit) -> !hit.head }
        assertEquals(81.1, body.foes[0].hp, 1e-9)
        assertEquals(111.9, body.foes[0].vest?.left ?: 0.0, 1e-9)
        assertEquals(18.9, wound.damage, 1e-9)
        assertEquals(Triple(0L, Weapon.INSAS, body.soldier.gun?.serial), Triple(wound.who, wound.weapon, wound.gun))
        assertEquals(Cause.BULLET to 45.0, wound.cause to wound.distance)

        val (head, _) = fights.first { (_, hit) -> hit.head }
        assertEquals(40.6, head.foes[0].hp, 1e-9, "27 counts as 59.4 on a bare head")
        assertEquals(120.0, head.foes[0].vest?.left, "and passes the vest")

        /** What one certain round does to him, as a share of what the vest lets through. */
        fun force(world: World, weapon: Weapon = Weapon.INSAS): Double {
            shootAt(world, world.soldier, weapon, world.foes[0], chance = 1.0)
            val hit = world.events.filterIsInstance<Event.Hit>().single()
            return hit.damage / if (hit.head) HEAD_DAMAGE else 0.7
        }
        assertEquals(9.45, force(field(110.0)), 1e-9, "Far away it does less")
        val screened = field(110.0).also { it.addCover(CoverKind.TIN_SHEET, Shape.Box(8.0, 100.0, 4.0, 0.1)) }
        assertEquals(4.725, force(screened), 1e-9, "and through tin half of that")
        assertEquals(73.0, screened.cover.single().hp, "The tin takes the whole round, however far it flew")

        val spent = field(127.0)
        shootAt(spent, spent.soldier, Weapon.INSAS, spent.foes[0], chance = 1.0)
        assertEquals(listOf("Shot", "Noise", "Miss", "Impact"), spent.events.map { it::class.simpleName }, "A round with nothing left falls short")
        assertEquals(100.0, spent.foes[0].hp)

        val hill = Scenario(
            id = "hill", size = Size(20.0, 200.0), soldier = Vec2(10.0, 190.0),
            foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(10.0, 190.0 - 45.0 * 1.15))),
            zones = listOf(Zone(Shape.Box(0.0, 180.0, 20.0, 20.0), Surface.GROUND, ground = 5.0)),
        ).world(seed = 7)
        assertEquals(27.0, force(hill), 1e-9, "High ground carries full damage farther")
    }

    @Test
    fun `Damage · difficulty scales enemy hits`() {
        val table = Design.table("difficulty").asJsonArray.map { it.asJsonObject }.map { it.need("id").asString to it.number("enemy_damage") }
        assertEquals(table, Difficulty.entries.map { it.name.lowercase() to it.damage })

        /** The world after one hit on a soldier in this helmet. */
        fun after(difficulty: Difficulty, hit: Hit, helmet: Armour? = null): World {
            val world = Scenario("levels", Size(20.0, 20.0), Vec2(10.0, 15.0)).world(seed = 7, Options(difficulty))
            world.soldier.helmet = helmet
            applyHit(world, hit)
            return world
        }
        fun lost(difficulty: Difficulty, hit: Hit) = 100.0 - after(difficulty, hit).soldier.hp

        // Nobody with id 5 is in this world. A grenade can land after its thrower has died or gone.
        val shotAtHim = Hit(target = 0, damage = 34.0, cause = Cause.BULLET, from = Vec2(10.0, 5.0), by = 5, weapon = Weapon.AK)
        for ((level, damage) in Difficulty.entries.zip(listOf(11.9, 17.0, 23.8, 30.6))) {
            assertEquals(damage, lost(level, shotAtHim), 1e-9, "$level")
            assertEquals(damage, lost(level, shotAtHim.copy(cause = Cause.BLAST, weapon = null)), 1e-9, "a blast on $level")
            assertEquals(34.0, lost(level, shotAtHim.copy(cause = Cause.BLAST, by = 0)), 1e-9, "his own grenade on $level")
            assertEquals(34.0, lost(level, shotAtHim.copy(cause = Cause.FALL, by = null)), 1e-9, "a fall on $level")
        }
        val world = duel()
        applyHit(world, shot)
        applyHit(world, shot.copy(by = 9, cause = Cause.BLAST))
        assertEquals(800.0, world.foes[0].hp, "What foes suffer is never scaled")

        val sniped = shotAtHim.copy(damage = 220.0, weapon = Weapon.SNIPER, head = true)
        val easy = after(Difficulty.RANGROOT, sniped, ArmourLevel.THREE.newHelmet()).soldier
        assertEquals(23.77, easy.hp, 1e-9, "Softened first, so this one does not kill")
        assertEquals(136.83, easy.helmet?.left ?: 0.0, 1e-9)
        val standard = after(Difficulty.JAWAN, sniped, ArmourLevel.THREE.newHelmet()).soldier
        assertEquals(1.0 to null, standard.hp to standard.helmet, "This one would, so the helmet saves him")
    }

    @Test
    fun `Damage · a kill says who, with what, from where`() {
        val world = duel(hp = 50.0)
        val headshot = shot.copy(weapon = Weapon.DMR, gun = 31, head = true)
        applyHit(world, headshot)
        applyHit(world, headshot.copy(by = 8))
        val kill = world.events.filterIsInstance<Event.Kill>().single()
        assertEquals(Event.Kill(who = 0, target = 5, at = Vec2(10.0, 5.0), Cause.BULLET, from = Vec2(10.0, 15.0), Weapon.DMR, gun = 31, head = true), kill)
        assertEquals(10.0, kill.distance)
        assertEquals(null, world.death, "Only the soldier's own death is kept")

        // A grenade far from its thrower, who is no longer in the world.
        val blown = duel(hp = 50.0)
        applyHit(blown, Hit(target = 5, damage = 90.0, cause = Cause.BLAST, from = Vec2(10.0, 8.0), by = 77))
        val blast = blown.events.filterIsInstance<Event.Kill>().single()
        assertEquals(Event.Kill(who = 77, target = 5, at = Vec2(10.0, 5.0), Cause.BLAST, from = Vec2(10.0, 8.0), weapon = null, gun = null, head = false), blast)
        assertEquals(3.0, blast.distance, "From the blast, not from the thrower")
    }

    @Test
    fun `Damage · the soldier death ends the run with a cause`() {
        val world = duel()
        world.soldier.hp = 1.0
        val lethal = Hit(target = 0, damage = 34.0, cause = Cause.BULLET, from = Vec2(10.0, 5.0), by = 5, weapon = Weapon.AK, gun = 40)
        val rules = Rules.BASE.with(Stage.DAMAGE) {
            applyHit(it, lethal)
            applyHit(it, lethal.copy(by = 6, cause = Cause.BLAST))
        }
        rules.step(world, Input())

        val death = Event.Kill(who = 5, target = 0, at = Vec2(10.0, 15.0), Cause.BULLET, from = Vec2(10.0, 5.0), Weapon.AK, gun = 40, head = false)
        assertEquals(Status.LOST, world.status)
        assertEquals(Event.Lost(death), world.events.last())
        world.events.clear()
        assertEquals(death, world.death, "It outlives the events, and the first cause stays")
        assertEquals(death, world.copy().death)
    }

    @Test
    fun `Damage · every fact of a death is in the fingerprint`() {
        val lethal = Hit(target = 0, damage = 900.0, cause = Cause.BULLET, from = Vec2(10.0, 5.0), by = 5, weapon = Weapon.AK, gun = 40)
        val deaths = listOf(
            lethal, lethal.copy(cause = Cause.BLADE), lethal.copy(from = Vec2(10.0, 6.0)), lethal.copy(by = 6),
            lethal.copy(weapon = Weapon.INSAS), lethal.copy(weapon = null), lethal.copy(gun = 41), lethal.copy(gun = null), lethal.copy(head = true),
        )
        val prints = deaths.map { hit -> duel().also { applyHit(it, hit) }.fingerprint() }
        assertEquals(deaths.size, prints.toSet().size)

        // Both men lie at the same place now, but they died in different ones.
        val moved = listOf(9.0, 10.0).map { x ->
            val world = duel()
            world.soldier.pos = Vec2(x, 15.0)
            applyHit(world, lethal)
            world.soldier.pos = Vec2(10.0, 15.0)
            world.fingerprint()
        }
        assertEquals(2, moved.toSet().size)

        val byHand = duel().also { it.soldier.hp = 0.0 }
        assertEquals(deaths.size + 1, (prints + byHand.fingerprint()).toSet().size)
        Rules.BASE.step(byHand, Input())
        assertEquals(listOf<Event>(Event.Lost(death = null)), byHand.events, "Nobody is blamed when no hit did it")
    }

    /** A duel in which these civilians stand about as well. */
    private fun duelNear(vararg civilians: Vec2) = Scenario(
        id = "village", size = Size(20.0, 20.0), soldier = Vec2(10.0, 15.0),
        foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(10.0, 5.0))),
        civilians = civilians.mapIndexed { index, at -> ScenarioCivilian(20L + index, at) },
    ).world(seed = 7).also { it.foes[0].hp = 1000.0 }

    /** The shots the soldier fires in three seconds. */
    private fun World.shotsFired(input: Input = Input()) = (1..90).sumOf {
        Rules.BASE.step(this, input)
        events.count { event -> event is Event.Shot }
    }

    @Test
    fun `Damage · aim skips surrendered and civilians`() {
        val world = duelNear(Vec2(4.0, 8.0))
        assertEquals(listOf(20L to Vec2(4.0, 8.0)), world.civilians.map { it.id to it.pos })
        world.foes[0].surrendered = true
        for (tap in listOf(null, 5L, 20L)) {
            assertEquals(0 to null, world.shotsFired(Input(tap = tap)) to world.soldier.aim.target, "Tapped $tap")
        }
        world.foes[0].surrendered = false
        assertTrue(world.shotsFired(Input(tap = 5)) > 0, "The same man under arms is shot at")
        world.foes[0].surrendered = true
        assertEquals(0, world.shotsFired(Input(tap = 5)), "He stops at once when the man gives up")
    }

    @Test
    fun `Damage · a misplaced civilian is refused`() {
        val village = Scenario(
            id = "village", size = Size(20.0, 20.0), soldier = Vec2(10.0, 15.0),
            cover = listOf(ScenarioCover(CoverKind.CRATE, Shape.Box(1.0, 1.0, 2.0, 2.0), id = 1)),
            foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(10.0, 5.0))),
        )
        fun problems(id: Long, at: Vec2) = village.copy(civilians = listOf(ScenarioCivilian(id, at))).problems()
        assertEquals(emptyList(), problems(20, Vec2(4.0, 8.0)))
        assertEquals(listOf("Civilian 20 is outside the map"), problems(20, Vec2(21.0, 8.0)))
        assertEquals(listOf("Civilian 20 starts inside cover 1"), problems(20, Vec2(2.0, 2.0)))
        assertEquals(listOf("Duplicate id 5"), problems(5, Vec2(4.0, 8.0)))
        assertEquals(listOf("Id 0 belongs to the soldier"), problems(0, Vec2(4.0, 8.0)))
        assertEquals(null, village.copy(civilians = listOf(ScenarioCivilian(50, Vec2(4.0, 8.0)))).world(seed = 7).problem(), "New ids start after his")
    }

    @Test
    fun `Damage · soldier hits never hurt the protected`() {
        /** One man who gave up, close enough for a blade, and one civilian. */
        fun yard() = duelNear(Vec2(4.0, 8.0)).also {
            val prisoner = it.foes[0]
            prisoner.pos = Vec2(10.0, 13.5)
            prisoner.hp = 50.0
            prisoner.vest = ArmourLevel.ONE.newVest()
            prisoner.surrendered = true
            it.soldier.aim.target = 5
        }
        for (weapon in Weapon.entries) for (head in listOf(false, true)) for (cause in listOf(Cause.BULLET, Cause.BLADE)) {
            val world = yard()
            val before = world.fingerprint()
            applyHit(world, shot.copy(damage = 900.0, cause = cause, weapon = weapon, head = head))
            assertEquals(before to emptyList(), world.fingerprint() to world.events.toList(), "$weapon, $cause, head $head")
        }
        val (launchers, others) = Weapon.entries.partition { it.type == WeaponClass.LAUNCHER }
        for (weapon in others) {
            val world = yard()
            shootAt(world, world.soldier, weapon, world.foes[0], chance = 1.0)
            assertEquals(listOf("Shot", "Noise"), world.events.map { it::class.simpleName }, "$weapon")
            assertEquals(50.0 to ArmourLevel.ONE.newVest(), world.foes[0].hp to world.foes[0].vest, "$weapon")
        }

        // A launcher round is a blast. He never fires one at such a man by himself, but the round does not choose.
        for (weapon in launchers) {
            val world = yard()
            shootAt(world, world.soldier, weapon, world.foes[0], chance = 1.0)
            assertEquals(0L, world.events.filterIsInstance<Event.Kill>().single().who, "$weapon")
        }

        // His grenade can, and the kill names him, so the game can make him answer for it.
        val blast = Hit(target = 5, damage = 900.0, cause = Cause.BLAST, from = Vec2(10.0, 12.0), by = 0)
        val blown = yard()
        applyHit(blown, blast)
        assertEquals(listOf("Hit", "ArmourBroken", "Kill"), blown.events.map { it::class.simpleName })
        assertEquals(0L, blown.events.filterIsInstance<Event.Kill>().single().who)

        val betrayed = yard()
        applyHit(betrayed, blast.copy(by = 9))
        assertEquals(0.0, betrayed.foes[0].hp, "A grenade of his own side does not spare him")

        val village = yard()
        val before = village.fingerprint()
        for (cause in Cause.entries) for (by in listOf(0L, 9L)) applyHit(village, blast.copy(target = 20, cause = cause, by = by))
        assertEquals(before to emptyList(), village.fingerprint() to village.events.toList(), "Nothing ever hurts a civilian")
    }

    @Test
    fun `Damage · a civilian in the line holds fire`() {
        fun hold(vararg civilians: Vec2): Pair<Boolean, Holding?> {
            val world = duelNear(*civilians)
            return (world.shotsFired() == 0) to world.soldier.holding
        }
        // The soldier stands at (10, 15) and the foe at (10, 5).
        val held = true to Holding.CIVILIAN
        val free = false to null
        assertEquals(held, hold(Vec2(10.5, 10.0)), "Half a metre off the line")
        assertEquals(held, hold(Vec2(11.0, 10.0)), "Exactly one metre is too close")
        assertEquals(free, hold(Vec2(11.01, 10.0)))
        assertEquals(free, hold(Vec2(12.0, 10.0)), "Two metres aside is safe")
        assertEquals(held, hold(Vec2(10.0, 3.0)), "Two metres behind the foe")
        assertEquals(held, hold(Vec2(10.0, 1.0)), "One metre past where the line ends")
        assertEquals(free, hold(Vec2(10.0, 0.9)))
        assertEquals(free, hold(Vec2(10.0, 15.9)), "Behind the soldier, however close")
        assertEquals(held, hold(Vec2(10.0, 14.1)), "As close, but in front of him")
        assertEquals(held, hold(Vec2(3.0, 3.0), Vec2(10.5, 10.0)), "One of two is enough")

        // On this slope one metre comes out as 1.0000000000000002, and must still count as one.
        val slanted = duelNear(Vec2(8.0, 14.0))
        slanted.foes[0].pos = Vec2(4.0, 7.0)
        assertEquals(0 to Holding.CIVILIAN, slanted.shotsFired() to slanted.soldier.holding)
    }

    @Test
    fun `Damage · he fires again when the civilian is clear`() {
        val world = duelNear(Vec2(10.0, 10.0))
        val rounds = world.soldier.gun?.rounds
        assertEquals(0, world.shotsFired())
        assertEquals(rounds to Holding.CIVILIAN, world.soldier.gun?.rounds to world.soldier.holding)

        Rules.BASE.step(world, Input(holdFire = true))
        assertEquals(null, world.soldier.holding, "The player's own order is not the civilian's doing")
        Rules.BASE.step(world, Input())
        assertEquals(Holding.CIVILIAN, world.soldier.holding)
        world.soldier[world.soldier.hand] = null
        Rules.BASE.step(world, Input())
        assertEquals(null, world.soldier.holding, "Nor are empty hands")

        val cleared = duelNear(Vec2(10.0, 10.0))
        cleared.shotsFired()
        cleared.civilians[0].pos = Vec2(4.0, 10.0)
        Rules.BASE.step(cleared, Input())
        assertEquals(1 to null, cleared.events.count { it is Event.Shot } to cleared.soldier.holding, "He was ready all the time")

        // Two men on one spot leave no direction, and the civilian beside them still counts.
        val crowded = duelNear(Vec2(10.5, 15.0))
        crowded.foes[0].pos = crowded.soldier.pos
        assertEquals(0 to Holding.CIVILIAN, crowded.shotsFired() to crowded.soldier.holding)
        val alone = duelNear(Vec2(12.0, 15.0))
        alone.foes[0].pos = alone.soldier.pos
        assertTrue(alone.shotsFired() > 0)
    }

    // This stands in until N008 has its own test. The archived runs no longer reach far enough into a fight to show it.
    @Test
    fun `Aim · a nearer foe does not steal the aim`() {
        val world = Scenario(
            id = "two", size = Size(60.0, 60.0), soldier = Vec2(30.0, 30.0),
            foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(30.0, 5.0)), ScenarioFoe(6, FoeKind.PEHREDAR, Vec2(30.0, 48.0))),
        ).world(seed = 7)
        fun target(): Long? {
            Rules.BASE.step(world, Input(holdFire = true))
            return world.soldier.aim.target
        }
        assertEquals(6, target(), "The nearer of the two")
        world.foes[0].pos = Vec2(30.0, 25.0)
        assertEquals(6, target(), "The other one comes closer, and he stays with his man")
    }

    @Test
    fun `Damage · the armour picture shows what the rules left`() {
        val (before, after, broken) = armourPanels()
        assertEquals(listOf(Bar("Health", "100 of 100", 1.0), Bar("Vest 2", "170 of 170", 1.0), Bar("Helmet 1", "80 of 80", 1.0)), before.bars)
        // At the standard difficulty the body takes 20 and the head 22. The vest keeps 8 of it and the helmet 6.6.
        assertEquals(listOf("72.6 of 100", "162 of 170", "73.4 of 80"), after.bars.map { it.numbers })
        for ((share, bar) in listOf(0.726, 162.0 / 170.0, 73.4 / 80.0).zip(after.bars)) assertEquals(share, bar.share ?: 0.0, 1e-9, bar.name)
        assertEquals(Bar("Helmet", "broken", null), broken.bars[2])
        assertEquals("162 of 170", broken.bars[1].numbers)
    }

    @Test
    fun `Replay · an armoured fight replays the same`() {
        val village = range().copy(kit = Kit(ArmourLevel.TWO, ArmourLevel.ONE), civilians = listOf(ScenarioCivilian(20, Vec2(5.0, 5.0))))
        // Foes do not shoot in these rules yet, so the first one fires here once a second, and the last round is the end.
        val rules = Rules.BASE.with(Stage.DAMAGE) { world ->
            val shooter = world.foes[0]
            if (world.tick % 30 == 29L) shootAt(world, shooter, if (world.tick < 290) Weapon.PISTOL else Weapon.ROCKET, world.soldier, chance = 1.0)
        }
        val world = village.world(seed = 7)
        val log = InputLog(village.id, seed = 7)
        var hits = 0
        while (world.status == Status.PLAYING && world.tick < 600) {
            val input = Input(mx = if (world.tick / 20 % 2 == 0L) 0.5 else -0.5, tap = if (world.tick == 50L) 6 else null)
            log.record(world, input)
            rules.step(world, input)
            hits += world.events.count { it is Event.Hit && it.who == 0L }
        }
        assertEquals(Status.LOST, world.status)
        assertEquals(5L to Weapon.ROCKET, world.death?.who to world.death?.weapon)
        assertTrue(hits > 3, "Both sides fight")

        val replayed = log.play(village, rules)
        assertEquals(world.fingerprint(), replayed.fingerprint())
        assertEquals(world.death, replayed.death)

        val changes: Map<String, (World) -> Unit> = mapOf(
            "one point of the vest" to { it.soldier.vest = it.soldier.vest?.run { copy(left = left - 1) } },
            "one point of a foe's vest" to { it.foes[2].vest = it.foes[2].vest?.run { copy(left = left - 1) } },
            "the civilian's place" to { it.civilians[0].pos = Vec2(5.0, 6.0) },
            "the killer" to { it.death = it.death?.copy(who = 6) },
        )
        for ((what, change) in changes) {
            assertTrue(world.fingerprint() != log.play(village, rules).also(change).fingerprint(), what)
        }
    }

    @Test
    fun `Run · the result counts kills and health`() {
        val row = Scenario(
            id = "row", size = Size(40.0, 40.0), soldier = Vec2(20.0, 30.0),
            foes = listOf(5L to 14.0, 6L to 20.0, 7L to 26.0).map { (id, x) -> ScenarioFoe(id, FoeKind.PEHREDAR, Vec2(x, 20.0)) },
        )
        val alone = row.run(seed = 7, Rules.BASE, idle, maxTicks = 900)
        assertEquals(3 to 100.0, alone.kills to alone.hp)
        assertEquals(0, row.run(seed = 7, Rules.BASE, idle, maxTicks = 5).kills)

        // A foe's grenade takes one of his own, one takes a third of the soldier's health, and the soldier kills the rest.
        fun blast(target: Long, by: Long) = Hit(target, damage = 60.0, cause = Cause.BLAST, from = Vec2(20.0, 20.0), by = by)
        val mixed = Rules.BASE.with(Stage.DAMAGE) { world ->
            if (world.tick < 2) applyHit(world, blast(target = 6, by = 5))
            if (world.tick == 2L) applyHit(world, blast(target = 0, by = 5))
        }
        val shared = row.run(seed = 7, mixed, idle, maxTicks = 900)
        assertEquals(2 to 70.0, shared.kills to shared.hp)

        val lastTick = Rules.BASE.with(Stage.DAMAGE) { world -> for (foe in world.foes.toList()) applyHit(world, blast(foe.id, by = 0).copy(damage = 900.0)) }
        assertEquals(3, row.run(seed = 7, lastTick, script(0L to Input(holdFire = true)), maxTicks = 1).kills, "The last tick counts too")

        val careless = Rules.BASE.with(Stage.DAMAGE) { applyHit(it, blast(target = 0, by = 0)) }
        val end = row.run(seed = 7, careless, script(0L to Input(holdFire = true)), maxTicks = 900)
        assertEquals(Triple(Status.LOST, 0, 0.0), Triple(end.status, end.kills, end.hp), "His own death is no kill of his")
    }

    @Test
    fun `Damage · a man who gives up between aim and fire is not shot`() {
        val world = Scenario(
            id = "two", size = Size(20.0, 60.0), soldier = Vec2(10.0, 50.0),
            foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(10.0, 35.0)), ScenarioFoe(6, FoeKind.PEHREDAR, Vec2(4.0, 30.0))),
        ).world(seed = 7)
        world.foes.forEach { it.hp = 1e6 }
        // Stop one tick before his first shot, so that the surrender comes at the very moment he would fire.
        fun firesNext() = world.copy().also { Rules.BASE.step(it, Input(tap = 5)) }.events.any { it is Event.Shot }
        while (!firesNext()) Rules.BASE.step(world, Input(tap = 5))
        assertEquals(5, world.soldier.aim.tapped)

        val surrender = Rules.BASE.with(Stage.AIM) { it.foes[0].surrendered = true }
        repeat(60) { tick ->
            surrender.step(world, Input(tap = 5))
            assertTrue(world.events.none { it is Event.Shot && it.target == 5L }, "tick $tick")
            if (tick > 0) assertEquals(6L to null, world.soldier.aim.target to world.soldier.aim.tapped, "The tap lets go and he turns to the armed one")
        }
    }

    @Test
    fun `Damage · the gun steadies while he waits for a civilian`() {
        val world = duelNear(Vec2(4.0, 10.0))
        while (world.events.none { it is Event.Shot }) Rules.BASE.step(world, Input())
        val gun = checkNotNull(world.soldier.gun)
        assertTrue(gun.bloom > 0.0)
        world.civilians[0].pos = Vec2(10.0, 10.0)
        assertEquals(0, world.shotsFired())
        assertEquals(Triple(0.0, 0.0, 0), Triple(gun.bloom, gun.cooldown, gun.burstShots))
    }

    @Test
    fun `Damage · a civilian is no reason when the shot was too poor anyway`() {
        val world = Scenario(
            id = "far", size = Size(40.0, 200.0), soldier = Vec2(20.0, 180.0),
            foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(20.0, 105.0))), civilians = listOf(ScenarioCivilian(20, Vec2(20.0, 175.0))),
        ).world(seed = 7)
        assertEquals(0 to Holding.CIVILIAN, world.shotsFired() to world.soldier.holding, "Standing still he would shoot")
        Rules.BASE.step(world, Input(mx = 0.5))
        assertEquals(Gait.WALK to null, world.soldier.gait to world.soldier.holding, "On the move at 75 metres he would not")
        assertEquals(5, world.soldier.aim.target)
    }

    @Test
    fun `Damage · a deadly fall ends the run with its cause too`() {
        val world = duel()
        val at = world.soldier.pos
        Rules.BASE.with(Stage.DAMAGE) { applyHit(it, Hit(target = 0, damage = 150.0, cause = Cause.FALL, from = at, by = null)) }.step(world, Input())
        val death = Event.Kill(who = null, target = 0, at, Cause.FALL, from = at, weapon = null, gun = null, head = false)
        assertEquals(Event.Lost(death), world.events.last())
        assertEquals(death, world.death)
    }

    @Test
    fun `Damage · a lethal hit beats a heal in the same tick`() {
        val lethal = Hit(target = 0, damage = 80.0, cause = Cause.BULLET, from = Vec2(10.0, 5.0), by = 5, weapon = Weapon.AK)
        /** One tick for a soldier with this much health, who bandages himself and may be hit in that same tick. */
        fun tick(hp: Double, hit: Hit? = null): World {
            val world = duel()
            world.soldier.hp = hp
            Rules.BASE
                .with(Stage.ITEMS) { heal(it.soldier, amount = 15.0, limit = 75.0) }
                .with(Stage.DAMAGE) { if (hit != null) applyHit(it, hit) }
                .step(world, Input())
            return world
        }
        // At the standard difficulty the hit costs 40. The heal would have carried him through it, and comes too late.
        val dead = tick(hp = 30.0, lethal)
        assertEquals(0.0 to Status.LOST, dead.soldier.hp to dead.status)
        assertEquals(1, dead.events.count { it is Event.Lost })

        val hurt = tick(hp = 41.0, lethal)
        assertEquals(16.0 to Status.PLAYING, hurt.soldier.hp to hurt.status, "One more point and he lives to be bandaged")
        assertEquals(listOf(45.0, 75.0, 75.0, 90.0), listOf(30.0, 70.0, 75.0, 90.0).map { tick(it).soldier.hp }, "Never past the limit, and never down to it")
    }

    @Test
    fun `Damage · only a sound heal does anything`() {
        val world = duel(hp = 20.0)
        val foe = world.foes[0]
        heal(foe, amount = 30.0, limit = 80.0)
        assertEquals(50.0, foe.hp, "A foe is healed by the same rule")
        for (bad in listOf(0.0, -5.0, Double.NaN, Double.POSITIVE_INFINITY)) heal(foe, bad, limit = 80.0)
        heal(foe, amount = 5.0, limit = Double.NaN)
        assertEquals(50.0, foe.hp)
        applyHit(world, shot)
        heal(foe, amount = 30.0, limit = 80.0)
        assertEquals(0.0, foe.hp, "The dead stay dead")
    }

    @Test
    fun `Damage · armour with one point left breaks once`() {
        for (piece in ArmourPiece.entries) {
            val head = piece == ArmourPiece.HELMET
            val world = duel()
            val foe = world.foes[0]
            foe[piece] = Armour(ArmourLevel.TWO, left = 1.0)
            val force = if (head) 220.0 else 100.0

            applyHit(world, shot.copy(head = head))
            assertEquals(1000.0 - force + 1.0, foe.hp, 1e-9, "It gives its last point and no more")
            assertEquals(null, foe[piece])
            assertEquals(1, world.events.count { it == Event.ArmourBroken(5, piece) })

            applyHit(world, shot.copy(head = head))
            assertEquals(1000.0 - 2 * force + 1.0, foe.hp, 1e-9, "The next hit meets nothing")
            assertEquals(1, world.events.count { it is Event.ArmourBroken }, "and breaks nothing")
        }
        val scratched = duel()
        scratched.foes[0].vest = Armour(ArmourLevel.TWO, left = 1.0)
        applyHit(scratched, shot.copy(damage = 1.0))
        assertEquals(0.6, scratched.foes[0].vest?.left ?: 0.0, 1e-9, "A scratch does not use it up")
    }

    @Test
    fun `Damage · a soldier who gets up again leaves his old death behind`() {
        val lethal = Hit(target = 0, damage = 900.0, cause = Cause.BULLET, from = Vec2(10.0, 5.0), by = 5, weapon = Weapon.AK)
        val saved = Rules.BASE
            .with(Stage.DAMAGE) { applyHit(it, lethal) }
            .with(Stage.ITEMS) { revive(it, health = 30.0) }
        fun after(rules: Rules) = duel().also { rules.step(it, Input()) }

        val up = after(saved)
        assertEquals(Triple(30.0, Status.PLAYING, null), Triple(up.soldier.hp, up.status, up.death))
        val byHand = after(saved.with(Stage.OBJECTIVES) { it.soldier.hp = 0.0 })
        assertEquals(Event.Lost(death = null), byHand.events.last(), "The first killer has nothing to do with this death")
        val again = after(saved.with(Stage.OBJECTIVES) { applyHit(it, lethal.copy(by = 6)) })
        assertEquals(6L, (again.events.last() as Event.Lost).death?.who, "The second killer is named")
    }

    @Test
    fun `Damage · only the fallen are revived, and only with real health`() {
        val well = duel()
        well.soldier.hp = 10.0
        revive(well, health = 30.0)
        assertEquals(10.0, well.soldier.hp)

        val down = duel()
        applyHit(down, Hit(target = 0, damage = 900.0, cause = Cause.FALL, from = Vec2(10.0, 15.0), by = null))
        val death = down.death
        for (bad in listOf(0.0, -5.0, Double.NaN, Double.POSITIVE_INFINITY)) revive(down, bad)
        assertEquals(0.0 to death, down.soldier.hp to down.death, "Nothing real, so he stays down and the record stays")
        revive(down, health = 500.0)
        assertEquals(100.0 to null, down.soldier.hp to down.death, "Never above full health")
    }

    @Test
    fun `Damage · a gun traded after the shot does not take the credit`() {
        /** The world after a round that was already in the air when the soldier did this with his hands. */
        fun landing(vararg turns: Input): World {
            val world = duel(hp = 50.0)
            val gun = checkNotNull(world.soldier.gun)
            val round = Hit(target = 5, damage = 90.0, cause = Cause.BULLET, from = world.soldier.pos, by = 0, weapon = gun.weapon, gun = gun.serial)
            for (turn in turns) Rules.BASE.step(world, turn.copy(holdFire = true))
            assertTrue(world.soldier.gun?.serial != gun.serial, "Another gun is in his hand when it lands")
            applyHit(world, round)
            val credit = world.events.mapNotNull { event ->
                when (event) {
                    is Event.Hit -> event.weapon to event.gun
                    is Event.Kill -> event.weapon to event.gun
                    else -> null
                }
            }
            assertEquals(List(2) { Weapon.INSAS to gun.serial }, credit)
            return world
        }
        landing(Input(drop = true))
        val long = Array(60) { Input(swap = Slot.SIDE) }
        assertEquals(Slot.SIDE, landing(*long).soldier.hand)
    }

    @Test
    fun `Damage · an allied bullet or blade does nothing, and an allied blast does`() {
        fun pair(surrendered: Boolean = false) = duel(hp = 50.0).also {
            it.foes[0].vest = ArmourLevel.ONE.newVest()
            it.foes[0].surrendered = surrendered
        }
        for (surrendered in listOf(false, true)) for (cause in listOf(Cause.BULLET, Cause.BLADE)) {
            val world = pair(surrendered)
            val before = world.fingerprint()
            applyHit(world, shot.copy(damage = 900.0, by = 9, cause = cause))
            assertEquals(before to emptyList(), world.fingerprint() to world.events.toList(), "$cause on his own side, surrendered $surrendered")
        }
        val own = duel()
        val before = own.fingerprint()
        applyHit(own, shot.copy(target = 0, by = 0))
        assertEquals(before to emptyList(), own.fingerprint() to own.events.toList(), "Nor can the soldier shoot himself")

        for (surrendered in listOf(false, true)) {
            val world = pair(surrendered)
            applyHit(world, shot.copy(damage = 900.0, by = 9, cause = Cause.BLAST, weapon = null, gun = null))
            assertEquals(9L, world.events.filterIsInstance<Event.Kill>().single().who, "The thrower is named, surrendered $surrendered")
            val fallen = pair(surrendered)
            applyHit(fallen, Hit(target = 5, damage = 20.0, cause = Cause.FALL, from = fallen.foes[0].pos, by = null))
            assertEquals(30.0, fallen.foes[0].hp, "A fall spares nobody, surrendered $surrendered")
        }

        val crossfire = pair()
        shootAt(crossfire, crossfire.foe(crossfire.addFoe(FoeKind.PEHREDAR, Vec2(12.0, 5.0)))!!, Weapon.AK, crossfire.foes[0], chance = 1.0)
        assertEquals(listOf("Shot", "Noise"), crossfire.events.map { it::class.simpleName })

        val row = Scenario("row", Size(20.0, 20.0), Vec2(10.0, 15.0), foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(10.0, 5.0))))
        val grenade = Rules.EMPTY.with(Stage.DAMAGE) { applyHit(it, shot.copy(by = 9, cause = Cause.BLAST)) }
        val end = row.run(seed = 7, grenade, idle, maxTicks = 3)
        assertEquals(0.0 to 0, end.world.foes[0].hp to end.kills, "The soldier gets nothing for it")
    }

    @Test
    fun `Damage · healing cannot hide how low he fell`() {
        fun wound(world: World, damage: Double) =
            applyHit(world, Hit(target = 0, damage = damage, cause = Cause.FALL, from = Vec2(10.0, 15.0), by = null))
        val world = duel()
        assertEquals(100.0, world.soldier.lowestHp)
        wound(world, 65.0)
        val rules = Rules.BASE.with(Stage.ITEMS) { heal(it.soldier, amount = 50.0, limit = 100.0) }
        rules.step(world, Input())
        assertEquals(85.0 to 35.0, world.soldier.hp to world.soldier.lowestHp, "He dipped below 40 once, and that stands")
        wound(world, 20.0)
        assertEquals(65.0 to 35.0, world.soldier.hp to world.soldier.lowestHp, "A smaller dip changes nothing")
        assertEquals(35.0, world.copy().soldier.lowestHp)

        // Hurt and healed within one tick, so nobody looking at the end of the tick would know.
        val quick = duel()
        Rules.BASE.with(Stage.DAMAGE) { wound(it, 65.0) }.with(Stage.ITEMS) { heal(it.soldier, amount = 65.0, limit = 100.0) }.step(quick, Input())
        assertEquals(100.0 to 35.0, quick.soldier.hp to quick.soldier.lowestHp)

        val saved = duel()
        saved.soldier.helmet = ArmourLevel.THREE.newHelmet()
        applyHit(saved, Hit(target = 0, damage = 220.0, cause = Cause.BULLET, from = Vec2(10.0, 5.0), by = 5, weapon = Weapon.SNIPER, head = true))
        assertEquals(1.0, saved.soldier.lowestHp, "Saved by the helmet at one point")

        wound(saved, 900.0)
        revive(saved, health = 30.0)
        assertEquals(30.0 to 0.0, saved.soldier.hp to saved.soldier.lowestHp, "He was down, whatever came after")

        val other = duel()
        applyHit(other, shot)
        assertEquals(100.0, other.soldier.lowestHp, "Somebody else's wound is not his")
    }

    @Test
    fun `Damage · a blade and a blast wear down whatever they meet`() {
        // The khukri does 60, and 132 to the head. Level 3 takes 0.55 of that.
        val stab = shot.copy(damage = 60.0, cause = Cause.BLADE, weapon = Weapon.KHUKRI, gun = null)
        val blast = stab.copy(cause = Cause.BLAST, weapon = null)
        fun World.broken() = events.filterIsInstance<Event.ArmourBroken>()
        for (hit in listOf(stab, blast)) for (byFoe in listOf(false, true)) {
            /** One hit on the foe, or on the soldier, who takes half on the standard level. Both pieces are level 3. */
            fun after(head: Boolean, vest: Double = 240.0, helmet: Double = 230.0): Pair<World, Body> {
                val world = duel()
                val target = if (byFoe) world.soldier else world.foes[0]
                target.hp = 1000.0
                target.vest = Armour(ArmourLevel.THREE, vest)
                target.helmet = Armour(ArmourLevel.THREE, helmet)
                applyHit(world, if (byFoe) hit.copy(target = 0, by = 5, damage = 120.0, head = head) else hit.copy(head = head))
                return world to target
            }
            fun check(why: String, seen: Pair<World, Body>, lost: Double, vest: Double?, helmet: Double?, broken: ArmourPiece? = null) {
                val (world, target) = seen
                val name = "${hit.cause}, by a foe: $byFoe, $why"
                assertEquals(lost, 1000.0 - target.hp, 1e-9, name)
                assertEquals(vest ?: 0.0, target.vest?.left ?: 0.0, 1e-9, name)
                assertEquals(helmet ?: 0.0, target.helmet?.left ?: 0.0, 1e-9, name)
                assertEquals(listOfNotNull(broken).map { Event.ArmourBroken(target.id, it) }, world.broken(), name)
            }
            check("on the vest", after(head = false), lost = 27.0, vest = 207.0, helmet = 230.0)
            check("on the helmet", after(head = true), lost = 59.4, vest = 240.0, helmet = 157.4)
            check("on the last of the vest", after(head = false, vest = 10.0), lost = 50.0, vest = null, helmet = 230.0, ArmourPiece.VEST)
            check("on the last of the helmet", after(head = true, helmet = 10.0), lost = 122.0, vest = 240.0, helmet = null, ArmourPiece.HELMET)
        }

        // Only a round is stopped. A new helmet saves nobody from a blade or a blast, whatever weapon is named.
        for (hit in listOf(stab, blast)) for (weapon in listOf(hit.weapon, Weapon.SNIPER)) {
            val world = duel(hp = 100.0)
            world.foes[0].helmet = ArmourLevel.THREE.newHelmet()
            applyHit(world, hit.copy(damage = 220.0, head = true, weapon = weapon))
            assertEquals(0.0, world.foes[0].hp, "${hit.cause} with $weapon")
            // It takes all of its share, 266.2, but has only 230.
            assertEquals(null, world.foes[0].helmet)
            assertEquals(listOf("Hit", "ArmourBroken", "Kill"), world.events.map { it::class.simpleName })
        }
    }

    @Test
    fun `Damage · a scratched helmet stops no sniper round`() {
        /** The first sniper hit to the head that the soldier's own fire makes, on a man who wears this. */
        fun sniped(left: Double): Pair<Foe, World> = (1L..60L).firstNotNullOf { seed ->
            val world = Scenario(
                id = "field", size = Size(20.0, 200.0), soldier = Vec2(10.0, 190.0),
                foes = listOf(ScenarioFoe(5, FoeKind.BHAARI, Vec2(10.0, 150.0))),
            ).world(seed)
            val foe = world.foes[0].also { it.helmet = Armour(ArmourLevel.THREE, left) }
            foe.hp = 100.0
            world.soldier[Slot.LONG0] = world.newGun(Weapon.SNIPER)
            while (world.events.none { it is Event.Hit } && world.tick < 300) Rules.BASE.step(world, Input())
            (foe to world).takeIf { world.events.any { it is Event.Hit && it.head } }
        }
        val (whole, saved) = sniped(230.0)
        assertEquals(1.0 to null, whole.hp to whole.helmet)
        assertTrue(saved.events.none { it is Event.Kill })
        for (left in listOf(229.5, 229.999, 1.0)) {
            val (scratched, killed) = sniped(left)
            assertEquals(0.0 to null, scratched.hp to scratched.helmet, "With $left left")
            assertEquals(1, killed.events.count { it is Event.Kill }, "With $left left")
        }
    }
}
