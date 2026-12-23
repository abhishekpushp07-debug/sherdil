package app.sherdil.ai.minds

import app.sherdil.save.PartCodec
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter

/** Saves everything the foes have in mind, so they go on in the middle of a step or a look. */
object MindsCodec : PartCodec<Minds> {
    override val name = Minds.KEY

    /** Raise it when anything below is added, removed or moved. */
    override val version = 1

    override fun write(part: Minds, to: SaveWriter) = to.list(part.byFoe.toSortedMap().entries) { (id, mind) ->
        long(id)
        mind(mind)
    }

    override fun read(from: SaveReader, version: Int) = Minds().also { minds ->
        from.list { minds.byFoe[long()] = mind() }
    }
}

private fun SaveWriter.mind(mind: Mind) {
    state(mind.state)
    choice(mind.pose)
    flag(mind.taken)
    flag(mind.pinned)
    flag(mind.slowed)
    flag(mind.busy)
    flag(mind.out)
    optional(mind.duty) { duty(it) }
    list(mind.route) { point(it) }
    int(mind.leg)
    optional(mind.entry) { point(it) }
    double(mind.facing)
    flag(mind.balked)
    int(mind.rise)
    int(mind.point)
    optional(mind.setOff) { point(it) }
    optional(mind.partner) { long(it) }
    flag(mind.covers)
    int(mind.still)
    flag(mind.runs)
    optional(mind.way) { point(it) }
    optional(mind.guard) { double(it) }
    double(mind.look)
    int(mind.looked)
    optional(mind.ticksLeft) { int(it) }
    flag(mind.there)
    optional(mind.pending) {
        choice(it.act)
        int(it.ticksLeft)
    }
    optional(mind.progress) {
        point(it.to)
        point(it.at)
        double(it.gained)
        int(it.ticks)
        optional(it.around) { around -> point(around) }
        flag(it.arrived)
    }
    long(mind.thoughtTick)
    long(mind.noiseTick)
    long(mind.newsTick)
    double(mind.began)
    optional(mind.alarmTick) { long(it) }
}

private fun SaveReader.mind() = Mind().also {
    it.state = state()
    it.pose = choice(Pose.entries)
    it.taken = flag()
    it.pinned = flag()
    it.slowed = flag()
    it.busy = flag()
    it.out = flag()
    it.duty = optional { duty() }
    it.route = list { point() }
    it.leg = int()
    it.entry = optional { point() }
    it.facing = double()
    it.balked = flag()
    it.rise = int()
    it.point = int()
    it.setOff = optional { point() }
    it.partner = optional { long() }
    it.covers = flag()
    it.still = int()
    it.runs = flag()
    it.way = optional { point() }
    it.guard = optional { double() }
    it.look = double()
    it.looked = int()
    it.ticksLeft = optional { int() }
    it.there = flag()
    it.pending = optional { Pending(choice(Act.entries), int()) }
    it.progress = optional { Progress(point(), point(), double(), int(), optional { point() }, flag()) }
    it.thoughtTick = long()
    it.noiseTick = long()
    it.newsTick = long()
    it.began = double()
    it.alarmTick = optional { long() }
}

private fun SaveWriter.state(state: State) = when (state) {
    State.Routine -> int(0)
    is State.Suspicious -> {
        int(1)
        point(state.spot)
        double(state.blur)
    }
    is State.Alert -> {
        int(2)
        point(state.lastKnown)
        list(state.points) { point(it) }
    }
    is State.Combat -> {
        int(3)
        point(state.lastKnown)
    }
    is State.Lost -> {
        int(4)
        point(state.lastKnown)
    }
}

private fun SaveReader.state(): State = when (val tag = int()) {
    0 -> State.Routine
    1 -> State.Suspicious(point(), double())
    2 -> State.Alert(point(), list { point() })
    3 -> State.Combat(point())
    4 -> State.Lost(point())
    else -> throw IllegalArgumentException("$tag is not a state")
}

private fun SaveWriter.duty(duty: Duty) = when (duty) {
    Duty.Stand -> int(0)
    is Duty.Patrol -> {
        int(1)
        list(duty.points) { text(it) }
        optional(duty.pause) { double(it) }
    }
    is Duty.Post -> {
        int(2)
        text(duty.place)
        double(duty.facing)
    }
    is Duty.Fire -> {
        int(3)
        text(duty.place)
    }
    is Duty.Sleep -> {
        int(4)
        text(duty.place)
    }
    is Duty.Work -> {
        int(5)
        text(duty.place)
    }
    is Duty.Chat -> {
        int(6)
        text(duty.place)
        long(duty.with)
    }
}

private fun SaveReader.duty(): Duty = when (val tag = int()) {
    0 -> Duty.Stand
    1 -> Duty.Patrol(list { text() }, optional { double() })
    2 -> Duty.Post(text(), double())
    3 -> Duty.Fire(text())
    4 -> Duty.Sleep(text())
    5 -> Duty.Work(text())
    6 -> Duty.Chat(text(), long())
    else -> throw IllegalArgumentException("$tag is not a duty")
}
