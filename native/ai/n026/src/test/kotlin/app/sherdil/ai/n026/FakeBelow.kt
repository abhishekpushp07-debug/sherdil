package app.sherdil.ai.n026

import app.sherdil.rules.Civilian
import app.sherdil.rules.DT
import app.sherdil.rules.Foe
import app.sherdil.rules.Gun
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.min

/** The phases below morale, as plain fields that a test sets. Everyone is in the fight unless the test says otherwise. */
class FakeBelow : Below {
    var squads = listOf<Roster>()
    var exits = listOf<Vec2>()
    val calm = mutableSetOf<Long>()

    /** Everyone morale asked about. */
    val asked = mutableSetOf<Long>()
    val stopped = mutableSetOf<Long>()
    val guns = mutableMapOf<Long, Gun>()

    /** Places no path leads to, and every wish to run anywhere. */
    val blocked = mutableSetOf<Vec2>()
    val runs = mutableListOf<Pair<Long, Vec2>>()

    override fun squads(world: World) = squads
    override fun exits(world: World) = exits
    override fun engaged(world: World, foe: Foe): Boolean {
        asked += foe.id
        return foe.id !in calm
    }


    override fun run(world: World, foe: Foe, to: Vec2): Boolean {
        runs += foe.id to to
        if (to in blocked) return false
        val before = foe.pos
        foe.heading = headingOf(to - before)
        foe.pos = before + forward(foe.heading) * min(5.0 * DT, distance(before, to))
        foe.velocity = (foe.pos - before) * (1 / DT)
        return true
    }

    override fun walk(world: World, civilian: Civilian, to: Vec2): Boolean {
        if (to in blocked) return false
        civilian.pos += forward(headingOf(to - civilian.pos)) * min(5.0 * DT, distance(civilian.pos, to))
        return true
    }

    override fun stopFighting(world: World, foe: Foe) {
        stopped += foe.id
    }

    override fun disarm(world: World, foe: Foe) = guns.remove(foe.id)

    override fun rejoin(world: World, foe: Foe, gun: Gun) {
        stopped -= foe.id
        guns[foe.id] = gun
    }
}

/** An open field of a hundred metres with an unarmed soldier in the middle, so only the test decides who is shot. */
fun field() = World(seed = 7, size = Size(100.0, 100.0), soldier = Soldier(0, Vec2(50.0, 50.0), 100.0), nextId = 1)
