package app.sherdil.game.campaign

import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.sin

/** The village encounter shares the campaign clock and scene without owning the Android surface. */
internal class Gaon : Chapter {
    private data class Place(val x: Double, val y: Double)

    private class Villager(var x: Double, var y: Double) {
        var health = 100.0
        var free = false
        var aboard = false
    }

    private val houses = listOf(Place(-9.0, 18.0), Place(8.0, 26.0), Place(-7.0, 34.0))
    private val spool = Place(-10.0, 5.0)
    private val school = Place(.0, 52.0)
    private val truck = Place(8.0, 60.0)
    private val villagers = houses.flatMap { house ->
        listOf(Villager(house.x - .55, house.y - .7), Villager(house.x + .55, house.y - .7))
    }

    private var clock = 0
    private var houseIndex = 0
    private var guardCleared = false
    private var progress = 0
    private var exposure = .0
    private var health = 100.0
    private var alarm = false
    private var foundSpool = false
    private var gate = 100.0
    private var defenseTick = 0
    private var pressure = .0

    override var step = 0
        private set
    override var x = .0
        private set
    override var y = .0
        private set
    override var result = Result.LIVE
        private set
    override var cue = ""
        private set
    override var risk = 0f
        private set

    override val hp get() = ceil(health).toInt()
    override val stars get() = (if (alarm) 0 else 1) + (if (foundSpool) 1 else 0) +
        (if (villagers.all { it.health == 100.0 }) 1 else 0)
    private val gateSide get() = if (defenseTick / WAVE_TICKS % 2 == 0) -4.0 else 4.0
    override val goalX get() = when (step) {
        0, 1 -> houses[houseIndex].x
        2 -> school.x
        3 -> gateSide
        else -> truck.x
    }
    override val goalY get() = when (step) {
        0, 1 -> houses[houseIndex].y
        2, 3 -> school.y
        else -> truck.y
    }
    override val objective get() = when (step) {
        0 -> "Cross the fair to the first house"
        1 -> if (guardCleared) "Hold to free the family" else "Get close and stop the guard"
        2 -> "Lead all six to the school"
        3 -> "Hold the marked side of the gate"
        else -> "Gather all six at the truck"
    }
    override val status get() = when (step) {
        0 -> if (foundSpool) "Kite spool found" else "Morning fog"
        1 -> "${houseIndex * 2}/6 villagers freed"
        2 -> "${villagers.count { atSchool(it) }}/6 at school"
        3 -> "Gate ${ceil(gate).toInt()}% · Truck ${(DEFENSE_TICKS - defenseTick + 29) / 30}s"
        else -> "${villagers.count { it.aboard }}/6 aboard"
    }
    override val action get() = when (step) {
        0 -> "Pick up"
        1 -> if (guardCleared) "Free" else "Stop guard"
        2 -> "Regroup"
        3 -> "Hold gate"
        else -> "Board"
    }

    override fun tick(input: Orders) {
        if (result != Result.LIVE) return
        clock++
        cue = ""
        risk = 0f
        val speed = if (input.low) 3.6 else 5.4
        val magnitude = hypot(input.east, input.north).coerceAtLeast(1.0)
        x = (x + input.east * speed / (30 * magnitude)).coerceIn(-17.0, 17.0)
        y = (y + input.north * speed / (30 * magnitude)).coerceIn(.0, 64.0)

        when (step) {
            0 -> {
                if (input.act && near(spool, 1.8) && !foundSpool) {
                    foundSpool = true
                    cue = "Chhotu's kite spool is tucked away."
                }
                watch(fairPatrol(), input.low)
                if (near(houses.first(), 3.0) && result == Result.LIVE) step = 1
            }
            1 -> rescue(input)
            2 -> escort(input)
            3 -> defend(input)
            4 -> board(input)
        }
    }

    private fun rescue(input: Orders) {
        val home = houses[houseIndex]
        if (!guardCleared) watch(houseGuard(home), input.low)
        if (result != Result.LIVE) return
        if (!input.act || !near(home, 2.1)) {
            progress = 0
            follow()
            return
        }
        progress++
        if (!guardCleared) {
            if (!input.low) alarm = true
            if (progress >= if (input.low) 30 else 15) {
                guardCleared = true
                progress = 0
                cue = "The door is clear. Hold to free them."
            }
        } else if (progress >= 60) {
            villagers[2 * houseIndex].free = true
            villagers[2 * houseIndex + 1].free = true
            houseIndex++
            progress = 0
            guardCleared = false
            if (houseIndex == houses.size) {
                step = 2
                cue = "Stay with the families in the back lane."
            }
        }
        follow()
    }

    private fun escort(input: Orders) {
        val patrol = lanePatrol()
        watch(patrol, input.low)
        if (result != Result.LIVE) return
        follow(if (input.act) 5.8 else 4.5)
        val exposed = villagers.firstOrNull {
            hypot(it.x - patrol.x, it.y - patrol.y) < if (alarm) 4.8 else 2.5
        }
        if (exposed != null) {
            risk = maxOf(risk, .75f)
            cue = "A family is exposed. Use the outer lane."
            exposed.health = (exposed.health - if (alarm) 1.3 else .42).coerceAtLeast(.0)
            if (exposed.health == .0) {
                lose("A villager fell. Keep the families in the back lane.")
                return
            }
        }
        if (near(school, 2.8) && villagers.all(::atSchool)) {
            step = 3
            cue = "The school bell rings. The fog lifts."
        }
    }

    private fun defend(input: Orders) {
        val active = defenseTick % WAVE_TICKS >= WARNING_TICKS
        val braced = input.act && hypot(x - gateSide, y - school.y) <= 2.7
        if (active) {
            pressure = (pressure + if (braced) -.039 else .014).coerceIn(.0, 1.0)
            risk = pressure.toFloat()
            cue = if (braced) "The marked side is holding." else "Pressure on the marked side of the gate."
            if (pressure >= 1.0) gate = (gate - .62).coerceAtLeast(.0)
            if (gate == .0) {
                lose("The gate fell. Hold the marked side through each wave.")
                return
            }
        } else {
            pressure = .0
            if (defenseTick % WAVE_TICKS >= WARNING_TICKS - 60) cue = "Movement near the marked gatepost."
        }
        defenseTick++
        if (defenseTick >= DEFENSE_TICKS) {
            step = 4
            cue = "The truck is here. Bring everyone aboard."
        }
    }

    private fun board(input: Orders) {
        follow()
        if (!input.act || !near(truck, 2.8)) return
        for (villager in villagers) if (hypot(villager.x - truck.x, villager.y - truck.y) <= 3.2) {
            villager.aboard = true
        }
        if (villagers.all { it.aboard }) {
            result = Result.WON
            cue = "An old woman says they knew which homes had phones."
        }
    }

    private fun follow(speed: Double = 4.5) {
        for ((i, villager) in villagers.withIndex()) {
            if (!villager.free || villager.aboard) continue
            val dx = x + (if (i % 2 == 0) -.62 else .62) - villager.x
            val dy = y - .72 - .19 * i - villager.y
            val gap = hypot(dx, dy)
            if (gap < .12) continue
            val travel = minOf(1.0, speed / (30 * gap))
            villager.x += dx * travel
            villager.y += dy * travel
        }
    }

    private fun watch(patrol: Place, low: Boolean) {
        val observed = near(patrol, if (low) 2.7 else if (alarm) 6.3 else 5.4)
        exposure = (exposure + if (observed) .055 else -.085).coerceIn(.0, 1.0)
        risk = exposure.toFloat()
        if (exposure > .32) cue = "A guard is watching. Crouch and move away."
        if (exposure >= 1.0) {
            alarm = true
            health = (health - 1.25).coerceAtLeast(.0)
            cue = "The alarm is up. Break contact."
            if (health == .0) lose("You fell. Use the outer lane and watch the patrol.")
        }
    }

    private fun lose(reason: String) {
        result = Result.LOST
        cue = reason
    }

    private fun near(place: Place, metres: Double) = hypot(x - place.x, y - place.y) <= metres
    private fun atSchool(villager: Villager) = hypot(villager.x - school.x, villager.y - school.y) <= 3.4
    private fun fairPatrol() = Place(5.3 * sin(clock / 71.0), 10.5)
    private fun houseGuard(home: Place) = Place(home.x + 2.2 * sin(clock / 63.0), home.y + 2.55)
    private fun lanePatrol() = Place(3.8 * sin(clock / 63.0) + 1.0, 42.0)

    override fun scene(out: SceneSink) {
        out.put(Feature.WALL, -4.5, 8.5)
        out.put(Feature.TREE, 10.0, 10.0)
        out.put(Feature.TREE, -13.5, 40.0)
        out.put(Feature.WALL, 6.5, 43.0)
        for (house in houses) out.put(Feature.HOUSE, house.x, house.y + 2.8)
        out.put(Feature.SCHOOL, school.x, school.y + 3.8)
        if (!foundSpool) out.put(Feature.LOOT, spool.x, spool.y)
        if (step == 2) {
            out.put(Feature.TRACK, -8.0, 43.0, 2.0)
            out.put(Feature.TRACK, -5.0, 47.0, 2.0)
        }
        if (step < 3 && (step != 1 || !guardCleared)) {
            val patrol = when (step) {
                0 -> fairPatrol()
                1 -> houseGuard(houses[houseIndex])
                else -> lanePatrol()
            }
            out.put(Feature.GUARD, patrol.x, patrol.y)
            out.put(Feature.DANGER, patrol.x, patrol.y, 2.7 + 2.7 * risk)
        }
        for (villager in villagers) if (villager.free && !villager.aboard) {
            out.put(Feature.FAMILY, villager.x, villager.y)
        }
        if (step == 3) {
            val approach = 9.5 - 5.8 * (defenseTick % WAVE_TICKS).toDouble() / WAVE_TICKS
            out.put(Feature.SAFE, gateSide, school.y, 2.7)
            out.put(Feature.GUARD, gateSide, school.y + approach)
            out.put(Feature.GUARD, gateSide + if (gateSide < .0) -1.6 else 1.6, school.y + approach + 1.25)
        }
        if (step == 4) out.put(Feature.TRUCK, truck.x, truck.y + 2.1)
    }

    private companion object {
        const val WAVE_TICKS = 450
        const val WARNING_TICKS = 180
        const val DEFENSE_TICKS = 90 * 30
    }
}
