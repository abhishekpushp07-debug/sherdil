package app.sherdil.firstnight

import app.sherdil.ai.n026.izzatAfter
import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.n026.izzatAfter
import app.sherdil.rules.Calibre
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.DropPack
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.addToBag
import app.sherdil.rules.applyHit
import app.sherdil.rules.carriedWeight
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The whole real enemy, but a test decides who lives. Everyone who is not spared falls as soon as he comes. */
internal class RealEnemy {
    var spared = setOf(ChowkiId.SCOUT)

    /** What else happens before anyone acts, on every tick. */
    var before: (World) -> Unit = {}

    /** One blow at the soldier in the next tick, where a real hit would land. */
    var damage: Double? = null

    val rules: Rules = NIGHT_RULES.with(Stage.INPUT) { world ->
        for (foe in world.foes) if (foe.id !in spared) foe.hp = 0.0
        before(world)
    }.with(Stage.DAMAGE) { world ->
        damage?.let { applyHit(world, Hit(world.soldier.id, it, Cause.BULLET, world.soldier.pos, by = null, weapon = Weapon.AK)) }
        damage = null
    }
}

/** He stands somewhere else from now on. */
internal fun Played.stand(at: Vec2) {
    man.pos = at
    step()
}

/** The radio is his and he stands on the roof, this far from the fire. */
internal fun Played.onTheRoof(aside: Vec2 = Vec2(0.0, 0.0)) = apply {
    take(ChowkiId.RADIO)
    toTheFire()
    stand(night.mark.at + aside)
    check(night.floor == Floor.ROOF && man.pos == night.mark.at + aside)
}

private const val DEADLY = 1e6

/** The last steps against the real enemy, through the same door as the game. The other tests of these steps have an enemy who does nothing. */
class RealNightTest {
    private val enemy = RealEnemy()
    private fun night(difficulty: Difficulty = Difficulty.JAWAN, slot: SaveSlot = SaveSlot.CAMPAIGN) =
        Played(rules = enemy.rules, options = Options(difficulty), slot = slot)

    private fun Played.button() = attempt.view().button
    private fun Played.times(step: Step) = ticksOf(NightEvent.StepDone(step.id)).size
    private fun Played.cache() = night.mission.run { scenario.items.first { it.id == cache } }

    /** A place within reach of this one to which he can walk without the stair. The path finder does not know the door, so in the room he begins inside. */
    private fun Played.placeBeside(at: Vec2): Vec2? {
        val hut = night.defend.hut
        val grid = gridOf(world)
        val inside = hut.floor.middle()
        val places = (-7..7).flatMap { x -> (-7..7).map { y -> at + Vec2(x * 0.25, y * 0.25) } }
        return places.filter { it in world.size && distance(it, at) < 1.9 }.sortedBy { distance(it, at) }.firstOrNull { place ->
            when (place) {
                in hut.floor -> findPath(grid, inside, place) != null
                in hut.walls -> false
                else -> findPath(grid, STAIR_FOOT, place) != null
            }
        }
    }

    private fun Shape.Box.middle() = Vec2(x + w / 2, y + h / 2)

    @Test
    fun `Real night · wherever the scout falls the radio lies there, and he can walk to it and take it`() {
        val mission = chowki7()
        val size = mission.scenario.size
        val defend = mission.steps[2] as Step.Defend
        val west = defend.probes.first { probe -> probe.men.any { it.id == ChowkiId.SCOUT } }
        val places = mapOf(
            "the stair" to defend.hut.stair.middle(), "the room" to defend.hut.floor.middle(),
            "a wall of the hut" to Vec2(defend.hut.floor.middle().x, defend.hut.walls.y + defend.hut.walls.h - 0.1),
            "a corner of the map" to Vec2(0.35, 0.35), "the corner across" to Vec2(size.w - 0.35, size.h - 0.35),
            "his way in" to mission.roster.first { it.id == ChowkiId.SCOUT }.pos, "his hiding place" to west.hide, "the fence" to west.wait,
            "the side of the tank" to (mission.scenario.cover.first { it.id == ChowkiId.TANK }.shape as Shape.Circle).let { Vec2(it.x - it.r, it.y) }, "the armoury" to mission.scenario.items.first { it.id == 301L }.pos,
        )
        val wrong = mutableListOf<String>()
        for ((name, at) in places) {
            var decoy = 0L
            val night = night().collecting(scout = {
                it.pos = at
                it.hp = 0.0
            }) { decoy = it.world.addItem("radio", at) }
            night.step()
            if (night.night.radioAt != at) wrong += "$name: it lies at ${night.night.radioAt}"
            val place = night.placeBeside(at)
            if (place == null) {
                wrong += "$name: nobody can walk there"
                continue
            }
            night.stand(place)
            if (night.button() != ChowkiId.RADIO) wrong += "$name: the button offers ${night.button()}"
            night.take(decoy)
            if (night.night.radioHeld) wrong += "$name: the ordinary radio counts"
            night.take(ChowkiId.RADIO)
            if (!night.night.radioHeld) wrong += "$name: he cannot take it"
        }
        assertEquals(emptyList(), wrong)
    }

    @Test
    fun `Real night · a scout who gives up during the defence keeps the radio until the post is safe`() {
        val later = beside + Vec2(1.0, 0.0)
        val night = night().collecting(scout = {
            it.pos = beside
            it.surrendered = true
        }) { early ->
            assertNull(early.night.radioAt, "He neither fell nor is the post safe")
            assertNull(early.button())
            early.take(ChowkiId.RADIO)
            assertEquals(emptyList(), early.ticksOf(NightEvent.ClueSeen))
            early.world.foe(ChowkiId.SCOUT)!!.pos = later
        }
        night.step()
        assertTrue(night.world.foe(ChowkiId.SCOUT)!!.let { it.surrendered && it.hp > 0.0 })
        assertEquals(later, night.night.radioAt, "Where he stands when the post is safe")
        assertEquals(ChowkiId.RADIO, night.button())
        night.take(ChowkiId.RADIO)
        assertTrue(night.night.radioHeld)
    }

    @Test
    fun `Real night · the button and the radio need two metres and no more`() {
        val night = night().collecting()
        night.stand(beside + Vec2(2.01, 0.0))
        assertNull(night.button())
        night.take(ChowkiId.RADIO)
        assertFalse(night.night.radioHeld)
        night.stand(beside + Vec2(2.0, 0.0))
        assertEquals(ChowkiId.RADIO, night.button())
        night.take(ChowkiId.RADIO)
        assertTrue(night.night.radioHeld)
    }

    @Test
    fun `Real night · the radio is taken during a roll, a reload and a swap, and each goes on`() {
        val ready = night().collecting().attempt
        val busy = mapOf("roll" to Input(mx = 1.0, roll = true), "reload" to Input(reload = true), "swap" to Input(swap = Slot.SIDE))
        for ((name, press) in busy) {
            // Each begins again at the same step.
            ready.world.soldier.hp = 0.0
            ready.step(Input())
            ready.retry()
            val man = ready.world.soldier
            man.gun!!.rounds = 3
            man[Slot.SIDE] = ready.world.newGun(Weapon.PISTOL)
            ready.step(Input(holdFire = true))
            ready.step(press.copy(take = ChowkiId.RADIO, holdFire = true))
            val action = assertNotNull(man.action, name)
            ready.step(Input(holdFire = true))
            assertTrue(Night.of(ready.world).radioHeld, name)
            assertEquals(action::class, man.action?.let { it::class }, "The $name goes on")
        }
    }

    @Test
    fun `Real night · letting go on the tick he dies takes nothing, and after a retry the radio lies there again`() {
        for (difficulty in Difficulty.entries) {
            val night = night(difficulty).collecting()
            night.hold(ChowkiId.RADIO, 5)
            enemy.damage = DEADLY
            night.hold(null, 1)
            assertEquals(Status.LOST, night.world.status)
            assertFalse(night.night.radioHeld)
            night.attempt.retry()
            val hardest = difficulty == Difficulty.SHERDIL
            assertEquals(if (hardest) night.night.reach else night.night.collect, night.night.step, "$difficulty")
            if (hardest) night.collecting()
            night.step()
            assertEquals(beside, night.night.radioAt, "$difficulty")
            night.take(ChowkiId.RADIO)
            assertTrue(night.night.radioHeld, "$difficulty")
            assertEquals(1, night.times(night.night.collect), "$difficulty")
        }
    }

    @Test
    fun `Real night · after a death on the roof he keeps the radio and the crate, but on Sherdil nothing`() {
        for (difficulty in Difficulty.entries) {
            val night = night(difficulty)
            val start = night.man.pos
            val hidden = night.cache()
            night.stand(hidden.pos)
            night.take(hidden.id)
            assertTrue(night.attempt.view().goals.cacheFound)
            night.stand(start)
            night.collecting().onTheRoof()
            night.hold(ChowkiId.FIRE, 50)
            enemy.damage = DEADLY
            night.step()
            assertEquals(Status.LOST, night.world.status)
            night.attempt.retry()
            val kept = difficulty != Difficulty.SHERDIL
            assertEquals(kept, night.night.radioHeld, "$difficulty")
            assertEquals(kept, night.attempt.view().goals.cacheFound, "$difficulty")
            assertEquals(kept, night.world.items.none { it.id == hidden.id }, "$difficulty")
            assertEquals(kept, night.man.bag.any { it.itemId == hidden.itemId }, "$difficulty")
            if (!kept) continue
            night.take(ChowkiId.RADIO)
            assertEquals(1, night.times(night.night.collect))
            night.toTheFire()
            night.hold(ChowkiId.FIRE, 89)
            assertEquals(Status.PLAYING, night.world.status, "Nothing is left of the hold before his death")
            night.hold(ChowkiId.FIRE, 1)
            assertEquals(Status.WON, night.world.status)
            assertEquals(1, night.times(night.night.mark))
        }
    }

    @Test
    fun `Real night · everything he carries is full or falls to the ground, and the radio stays his`() {
        val night = night().collecting()
        val man = night.man
        for (slot in listOf(Slot.LONG0, Slot.LONG1)) if (man[slot] == null) man[slot] = night.world.newGun(Weapon.AK)
        if (man[Slot.SIDE] == null) man[Slot.SIDE] = night.world.newGun(Weapon.PISTOL)
        for (id in listOf("radio", "bandage", "chai", "frag", "smoke")) repeat(60) { addToBag(man, id, 1) }
        for (calibre in Calibre.entries) man.ammo.add(calibre, calibre.carry)
        val full = man.carriedWeight
        night.take(ChowkiId.RADIO)
        assertTrue(night.night.radioHeld)
        assertEquals(full, man.carriedWeight)
        for (id in man.bag.map { it.itemId }.distinct()) {
            night.step(Input(dropPack = DropPack(id, 999)))
            night.step()
        }
        val guns = listOf(Slot.LONG0, Slot.LONG1, Slot.SIDE)
        for (slot in guns) {
            night.step(Input(swap = slot))
            repeat(60) { night.step() }
            night.step(Input(drop = true))
            repeat(60) { night.step() }
        }
        assertEquals(emptyList(), man.bag.map { it.itemId })
        assertEquals(emptyList(), guns.filter { man[it] != null })
        night.take(night.world.items.last { it.itemId == "radio" }.id)
        assertEquals(night.night.mark, night.night.step)
        assertEquals(1, night.times(night.night.collect))
    }

    @Test
    fun `Real night · the fire needs two metres and ninety ticks without a wound`() {
        val night = night().collecting().onTheRoof(aside = Vec2(0.0, 2.01))
        assertNull(night.button())
        night.hold(ChowkiId.FIRE, 100)
        assertEquals(0, night.night.heldTicks)

        night.stand(night.night.mark.at + Vec2(0.0, 2.0))
        assertEquals(ChowkiId.FIRE, night.button())
        night.hold(ChowkiId.FIRE, 86)
        enemy.damage = 1.0
        night.hold(ChowkiId.FIRE, 1)
        assertEquals(0, night.night.heldTicks, "Hurt at 2.9 seconds")
        night.hold(ChowkiId.FIRE, 89)
        night.hold(null, 1)
        assertEquals(0, night.night.heldTicks, "He let go one tick too early")
        night.hold(ChowkiId.FIRE, 89)
        assertEquals(Status.PLAYING, night.world.status)
        night.hold(ChowkiId.FIRE, 1)
        assertEquals(Status.WON, night.world.status)
        assertEquals(1, night.times(night.night.mark))
    }

    @Test
    fun `Real night · a deadly hit on the last tick of the fire is a loss`() {
        val night = night().collecting().onTheRoof()
        night.hold(ChowkiId.FIRE, 89)
        enemy.damage = DEADLY
        night.hold(ChowkiId.FIRE, 1)
        assertEquals(Status.LOST, night.world.status)
        assertFalse(night.night.lit)
        assertEquals(0, night.times(night.night.mark))
    }

    @Test
    fun `Real night · the radio and the fire do not wait for the last enemy`() {
        enemy.spared = chowki7().steps.filterIsInstance<Step.Defend>().single().probes.flatMap { it.men }.map { it.id }.toSet()
        // Whoever comes near goes back to his way in, because men beside the hut burn it and hit him before any hold ends.
        enemy.before = { world ->
            for (foe in world.foes) if (foe.hp > 0.0 && distance(foe.pos, world.soldier.pos) < 60.0) foe.pos = Night.of(world).mission.roster.first { it.id == foe.id }.pos
        }
        val night = night().collecting()
        fun living() = night.world.foes.count { it.hostile }
        assertTrue(living() >= 8, "Only ${living()} live")
        night.take(ChowkiId.RADIO)
        assertTrue(night.night.radioHeld)
        night.toTheFire()
        for (tick in 1..600) if (night.world.status == Status.PLAYING) night.hold(ChowkiId.FIRE, 1)
        assertEquals(Status.WON, night.world.status)
        assertTrue(living() >= 8, "Only ${living()} live")
    }

    /** From behind the first sandbags his own gun kills so many men who walk into its sight. */
    private fun Played.killsFromCover(count: Int) {
        val wall = world.cover.first { it.kind == CoverKind.SANDBAG_WALL }.shape as Shape.Box
        stand(Vec2(wall.x + wall.w / 2, wall.y - 0.4))
        repeat(20) { attempt.step(Input(aad = true)) }
        for (number in 1..count) {
            val foe = world.foe(world.addFoe(FoeKind.BANDOOKCHI, man.pos + Vec2(0.0, 12.0)))!!
            foe.hp = 1.0
            enemy.spared += foe.id
            for (tick in 1..600) if (foe.hp > 0.0) attempt.step(Input(aad = tick < 5))
            assertEquals(0.0, foe.hp, "Man $number lives")
            with(attempt.view().goals) {
                assertEquals(number, coverKills)
                assertEquals(number >= 5, coverKillsDone)
                assertFalse(cacheFound)
            }
        }
    }

    @Test
    fun `Real night · the hidden crate needs two metres and no more`() {
        val night = night()
        val hidden = night.cache()
        night.stand(hidden.pos + Vec2(0.0, 2.01))
        assertNull(night.button())
        night.take(hidden.id)
        assertFalse(night.attempt.view().goals.cacheFound)
        assertTrue(night.world.items.any { it.id == hidden.id })
        night.stand(hidden.pos + Vec2(0.0, 2.0))
        assertEquals(hidden.id, night.button())
        night.take(hidden.id)
        assertTrue(night.attempt.view().goals.cacheFound)
        assertTrue(night.world.items.none { it.id == hidden.id })
    }

    /** A night with all goals and one tied man. Answers with its result and with what becomes of his izzat. */
    private fun whole(slot: SaveSlot): Pair<NightResult, Int> {
        val night = night(slot = slot)
        val start = night.man.pos
        night.killsFromCover(5)
        night.stand(night.cache().pos)
        night.take(night.cache().id)
        // The five wounded him, and that is not what this is about.
        night.man.hp = 100.0
        night.stand(start)
        night.collecting { early ->
            val man = early.world.addFoe(FoeKind.BANDOOKCHI, early.man.pos + Vec2(0.0, 1.2))
            enemy.spared += man
            early.world.foe(man)!!.surrendered = true
            repeat(70) { early.step(Input(tie = true)) }
            assertNull(early.world.foe(man), "He is tied")
        }
        night.take(ChowkiId.RADIO)
        assertTrue(night.night.radioHeld)
        night.toTheFire()
        night.hold(ChowkiId.FIRE, 90)
        assertEquals(Status.WON, night.world.status)
        return checkNotNull(night.attempt.result()) to izzatAfter(75, night.attempt.deeds)
    }

    @Test
    fun `Real night · five men fall to his gun from cover, and a practice night is the same night but leaves izzat alone`() {
        val (campaign, paid) = whole(SaveSlot.CAMPAIGN)
        val (practice, unpaid) = whole(SaveSlot.PRACTICE)
        assertTrue(campaign.goals.cacheFound && campaign.goals.coverKillsDone)
        assertEquals(1, campaign.deeds.size)
        assertEquals(campaign, practice)
        assertEquals(77, paid)
        assertEquals(75, unpaid)
    }
}
