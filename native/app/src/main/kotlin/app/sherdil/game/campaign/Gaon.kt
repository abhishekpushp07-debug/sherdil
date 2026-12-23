package app.sherdil.game.campaign

import app.sherdil.game.words.Words
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.between
import app.sherdil.rules.contains
import app.sherdil.rules.crossing
import app.sherdil.rules.distance
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.sin

/** The village encounter shares the campaign clock and scene without owning the Android surface. */
internal class Gaon : Chapter {
    private class Villager(var x: Double, var y: Double) {
        var health = 100.0
        var free = false
        var aboard = false
    }

    private data class GatePush(
        val post: Double,
        val approachX: Double,
        val approachNorth: Double,
        val warning: Int,
        val attackers: Int,
        val hold: Int,
    ) {
        val side get() = if (post < 0.0) -1 else 1
        val lane get() = (if (side < 0) "west" else "east") + if (abs(post) > 5.0) " yard" else " lane"
        val tell get() = "${lane.replaceFirstChar(Char::uppercaseChar)}. Brace at the marked post."
    }

    private val houses = listOf(Vec2(-9.0, 18.0), Vec2(8.0, 26.0), Vec2(-7.0, 34.0))
    private val spool = Vec2(-10.0, 5.0)
    private val school = Vec2(.0, 52.0)
    private val laneCorner = Vec2(-10.4, 33.5)
    private val laneExit = Vec2(-10.4, 40.0)
    private val laneBend = Vec2(-8.0, 43.0)
    private val escortGoal: Vec2 get() = when {
        y >= 42.5 -> school
        y >= 39.65 -> laneBend
        x <= -10.0 -> laneExit
        x >= -4.0 && y > 34.0 -> school
        else -> laneCorner
    }
    private val truck = Vec2(8.0, 60.0)
    private val walls = houses.map { home ->
        Shape.Box(home.x - HOUSE_WIDTH / 2, home.y + HOUSE_OFFSET - HOUSE_DEPTH / 2, HOUSE_WIDTH, HOUSE_DEPTH)
    }
    private val paths = walls.map { it.expanded(WALK_CLEARANCE) }
    private val corners = paths.flatMap { obstacle ->
        val outside = obstacle.expanded(.12)
        listOf(
            Vec2(outside.x, outside.y), Vec2(outside.x + outside.w, outside.y),
            Vec2(outside.x, outside.y + outside.h), Vec2(outside.x + outside.w, outside.y + outside.h),
        )
    }
    // A fixed visibility graph gives followers a route around a house or across several yards.
    private val cornerDistances = Array(corners.size) { a ->
        DoubleArray(corners.size) { b ->
            if (clearPath(corners[a], corners[b])) distance(corners[a], corners[b]) else Double.POSITIVE_INFINITY
        }
    }.also { distances ->
        for (via in corners.indices) for (from in corners.indices) for (to in corners.indices) {
            distances[from][to] = minOf(distances[from][to], distances[from][via] + distances[via][to])
        }
    }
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
    private var braceTicks = 0
    private var withdrawal = -1
    private var radioLine = GaonRadio.FAIR
    private var radioUntil = GaonRadio.TICKS
    private var radioBraceWave = -1
    val radio: Words?
        get() = radioLine.takeIf { result == Result.LIVE && clock < radioUntil }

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
    private val pushIndex get() = defenseTick / WAVE_TICKS
    private val push get() = GATE_PUSHES[pushIndex]
    private val waveTick get() = defenseTick % WAVE_TICKS
    override val goalX get() = when (step) {
        0, 1 -> houses[houseIndex].x
        2 -> escortGoal.x
        3 -> push.post
        else -> truck.x
    }
    override val goalY get() = when (step) {
        0, 1 -> houses[houseIndex].y
        2 -> escortGoal.y
        3 -> school.y
        else -> truck.y
    }
    override val objective get() = when (step) {
        0 -> "Cross the fair to the first house"
        1 -> if (guardCleared) "Hold to free the family" else "Get close and stop the guard"
        2 -> if (escortGoal == school) "Lead all six to the school" else "Take the back lane around the house"
        3 -> when {
            withdrawal >= 0 -> "Hold until the next approach"
            waveTick < push.warning -> "Move to the ${push.lane} post"
            else -> "Hold the ${push.lane} post"
        }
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
        val slid = slide(Vec2(x, y), Vec2(
            (x + input.east * speed / (30 * magnitude)).coerceIn(-17.0, 17.0),
            (y + input.north * speed / (30 * magnitude)).coerceIn(.0, 64.0),
        ))
        x = slid.x
        y = slid.y

        when (step) {
            0 -> {
                if (input.act && near(spool, 1.8) && !foundSpool) {
                    foundSpool = true
                    cue = "Chhotu's kite spool is tucked away."
                    transmit(GaonRadio.SPOOL)
                }
                watch(fairPatrol(), input.low)
                if (near(houses.first(), 3.0) && result == Result.LIVE) enter(1)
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
            if (!input.low) raiseAlarm()
            if (progress >= if (input.low) 30 else 15) {
                guardCleared = true
                progress = 0
                cue = "The door is clear. Hold to free them."
                transmit(GaonRadio.DOOR)
            }
        } else if (progress >= 60) {
            villagers[2 * houseIndex].free = true
            villagers[2 * houseIndex + 1].free = true
            houseIndex++
            progress = 0
            guardCleared = false
            if (houseIndex == houses.size) {
                enter(2)
                cue = "Stay with the families in the back lane."
            } else {
                transmit(GaonRadio.PAIR)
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
            val at = Vec2(it.x, it.y)
            distance(at, patrol) < (if (alarm) 4.8 else 2.5) && visible(at, patrol)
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
            enter(3)
            cue = "The bell rings. ${push.tell}"
        }
    }

    private fun defend(input: Orders) {
        val braced = input.act && hypot(x - push.post, y - school.y) <= 2.7
        val contact = waveTick >= push.warning
        if (braced && withdrawal < 0 && radioBraceWave != pushIndex) {
            radioBraceWave = pushIndex
            transmit(GaonRadio.POST)
        }
        when {
            withdrawal >= 0 -> cue = "They fell back. Watch for the next approach."
            !contact -> {
                // A ready defender can settle in before contact, but must still hold through the push.
                braceTicks = (braceTicks + if (braced) 1 else -2).coerceIn(0, EARLY_BRACE)
                cue = if (braced) "Set at the ${push.lane} post. Stay ready." else push.tell
            }
            else -> {
                braceTicks = (braceTicks + if (braced) 1 else -2).coerceAtLeast(0)
                pressure = (pressure + if (braced) -.041 else .014 + .001 * pushIndex).coerceIn(.0, 1.0)
                risk = pressure.toFloat()
                if (pressure >= 1.0) gate = (gate - .59 - .043 * pushIndex).coerceAtLeast(.0)
                when {
                    gate == .0 -> {
                        lose("The gate fell. Hold the marked side through each wave.")
                        return
                    }
                    braceTicks >= push.hold -> {
                        withdrawal = waveTick
                        pressure = .0
                        risk = 0f
                        cue = "They fell back. Watch for the next approach."
                        transmit(GaonRadio.REPELLED)
                    }
                    braced -> cue = "Keep bracing. The ${push.lane} is holding."
                    pressure >= 1.0 -> cue = "They reached the gate. Brace the ${push.lane}."
                    else -> cue = "Pressure from the ${push.lane}. Brace at the marker."
                }
            }
        }
        defenseTick++
        if (defenseTick >= DEFENSE_TICKS) {
            enter(4)
            cue = "The truck is here. Bring everyone aboard."
        } else if (waveTick == 0) {
            braceTicks = 0
            withdrawal = -1
            pressure = .0
            risk = 0f
            cue = push.tell
        }
    }

    private fun board(input: Orders) {
        follow()
        if (!input.act || !near(truck, 2.8)) return
        var boardedNow = false
        for (villager in villagers) if (!villager.aboard && hypot(villager.x - truck.x, villager.y - truck.y) <= 3.2) {
            villager.aboard = true
            boardedNow = true
        }
        if (villagers.all { it.aboard }) {
            result = Result.WON
            cue = "An old woman says they knew which homes had phones."
        } else if (boardedNow) {
            transmit(GaonRadio.BOARDING)
        }
    }

    private fun follow(speed: Double = 4.5) {
        val hero = Vec2(x, y)
        for ((i, villager) in villagers.withIndex()) {
            if (!villager.free || villager.aboard) continue
            // Stagger the three pairs outside the sight line instead of stacking six bodies.
            val row = i / 2
            val shoulder = (1.08 + .30 * row) * if (i % 2 == 0) -1 else 1
            val formation = Vec2((x + shoulder).coerceIn(-17.9, 17.9), y - .42 - .80 * row - .16 * (i % 2))
            var wall: Double? = null
            for (obstacle in paths) {
                val entry = crossing(hero, formation, obstacle) ?: continue
                if (wall == null || entry < wall) wall = entry
            }
            val target = if (wall == null) formation else between(hero, formation, (wall - .035).coerceAtLeast(.0))
            val here = Vec2(villager.x, villager.y)
            val next = waypoint(here, target)
            val gap = distance(here, next)
            if (gap < .001 || next == target && gap < .12) continue
            val advance = between(here, next, minOf(1.0, speed / (30 * gap)))
            villager.x = advance.x
            villager.y = advance.y
        }
    }

    private fun slide(from: Vec2, to: Vec2): Vec2 {
        val east = Vec2(to.x, from.y).takeIf { clearPath(from, it) } ?: from
        val north = Vec2(east.x, to.y)
        return if (clearPath(east, north)) north else east
    }

    private fun waypoint(from: Vec2, target: Vec2): Vec2 {
        if (clearPath(from, target)) return target
        val onward = DoubleArray(corners.size) { exit ->
            if (clearPath(corners[exit], target)) distance(corners[exit], target) else Double.POSITIVE_INFINITY
        }
        var next = from
        var shortest = Double.POSITIVE_INFINITY
        for ((entry, corner) in corners.withIndex()) {
            if (!clearPath(from, corner)) continue
            val approach = distance(from, corner)
            if (approach < .001) continue
            for (exit in corners.indices) {
                val travel = approach + cornerDistances[entry][exit] + onward[exit]
                if (travel < shortest) {
                    next = corner
                    shortest = travel
                }
            }
        }
        return next
    }

    private fun clearPath(from: Vec2, to: Vec2) = paths.none { crossing(from, to, it) != null }

    private fun visible(from: Vec2, to: Vec2) = walls.none { crossing(from, to, it) != null }

    private fun Shape.Box.expanded(by: Double) = Shape.Box(x - by, y - by, w + 2 * by, h + 2 * by)

    private fun watch(patrol: Vec2, low: Boolean) {
        val observed = near(patrol, if (low) 2.7 else if (alarm) 6.3 else 5.4) && visible(Vec2(x, y), patrol)
        exposure = (exposure + if (observed) .055 else -.085).coerceIn(.0, 1.0)
        risk = exposure.toFloat()
        if (exposure > .32) cue = "A guard is watching. Crouch and move away."
        if (exposure >= 1.0) {
            raiseAlarm()
            health = (health - 1.25).coerceAtLeast(.0)
            cue = "The alarm is up. Break contact."
            if (health == .0) lose("You fell. Use the outer lane and watch the patrol.")
        }
    }

    private fun lose(reason: String) {
        result = Result.LOST
        cue = reason
    }

    private fun enter(step: Int) {
        this.step = step
        transmit(GaonRadio.STEPS[step])
    }

    private fun raiseAlarm() {
        if (!alarm) transmit(GaonRadio.ALARM)
        alarm = true
    }

    private fun transmit(line: Words) {
        radioLine = line
        radioUntil = clock + GaonRadio.TICKS
    }

    private fun near(place: Vec2, metres: Double) = hypot(x - place.x, y - place.y) <= metres
    private fun atSchool(villager: Villager) = hypot(villager.x - school.x, villager.y - school.y) <= 3.4
    private fun fairPatrol() = Vec2(5.3 * sin(clock / 71.0), 10.5)
    private fun houseGuard(home: Vec2): Vec2 {
        val side = if (houseIndex == 2) -1 else 1
        return Vec2(home.x + side * (HOUSE_WIDTH / 2 + .6), home.y + 1.9 + 1.8 * sin(clock / 63.0))
    }
    private fun lanePatrol() = Vec2(3.8 * sin(clock / 63.0) + 1.0, 42.0)

    override fun companions(out: SceneSink) {
        for (index in villagers.indices) {
            val villager = villagers[index]
            if (!villager.free || villager.aboard) continue
            out.put(Feature.entries[Feature.FAMILY.ordinal + index], villager.x, villager.y)
        }
    }

    override fun scene(out: SceneSink) {
        out.put(Feature.WALL, -4.5, 8.5)
        out.put(Feature.TREE, 10.0, 10.0)
        out.put(Feature.TREE, -13.5, 40.0)
        out.put(Feature.WALL, 6.5, 43.0)
        for (house in houses) out.put(Feature.HOUSE, house.x, house.y + HOUSE_OFFSET)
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
        companions(out)
        if (step == 3) gateScene(out)
        if (step == 4) out.put(Feature.TRUCK, truck.x, truck.y + 2.1)
    }

    private fun gateScene(out: SceneSink) {
        out.put(Feature.SAFE, push.post, school.y, 2.7)
        if (withdrawal >= 0 && waveTick - withdrawal >= FALL_BACK_TICKS) return
        for (i in 0 until push.attackers) {
            val advance = if (withdrawal < 0) {
                ((waveTick - 8.0 * i) / (push.warning - 8.0 * i)).coerceIn(.0, 1.0)
            } else 1.0 - (waveTick - withdrawal).toDouble() / FALL_BACK_TICKS
            // The attackers approach from outside the school walls and bunch beside the post on contact.
            val startX = push.approachX + push.side * i * .7
            val endX = push.post + push.side * (2.1 + .72 * i)
            val startY = school.y + push.approachNorth + 1.35 * i
            val endY = school.y + .95 + .83 * i
            val attackerX = startX + (endX - startX) * advance
            val attackerY = startY + (endY - startY) * advance
            out.put(Feature.GUARD, attackerX, attackerY)
            if (i == 0 && pressure > .0 && withdrawal < 0) {
                out.put(Feature.DANGER, attackerX, attackerY, 1.3 + pressure * .6)
            }
        }
    }

    private companion object {
        // Matches the house body in RouteProps. Door actions happen from the front step.
        const val HOUSE_WIDTH = 5.3
        const val HOUSE_DEPTH = 4.8
        const val HOUSE_OFFSET = 2.8
        const val WALK_CLEARANCE = .22
        const val WAVE_TICKS = 450
        const val DEFENSE_TICKS = 90 * 30
        const val EARLY_BRACE = 36
        const val FALL_BACK_TICKS = 48
        val GATE_PUSHES = listOf(
            GatePush(-4.0, -10.5, 7.7, 178, 2, 86),
            GatePush(3.6, 11.2, 9.4, 163, 2, 100),
            GatePush(6.2, 14.0, 5.6, 148, 3, 115),
            GatePush(-5.8, -12.8, 8.5, 155, 3, 131),
            GatePush(4.4, 12.9, 6.7, 141, 4, 150),
            GatePush(-3.5, -14.6, 9.6, 133, 4, 163),
        )
    }
}
