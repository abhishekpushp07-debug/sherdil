import sys,os
for t in sys.argv[1:]:
    p=f'/tmp/claude-0/s/823205661381/scratchpad/breaker-cases/{t}/native/firstnight/n039/src/test/kotlin/app/sherdil/firstnight/Spy.kt'
    s=open(p).read()
    if '"ducks"' in s: continue
    def r(a,b):
        global s
        assert s.count(a)==1,(t,a,s.count(a)); s=s.replace(a,b)
    r('"openHut" to 17)','"openHut" to 17, "ducks" to 18)')
    r('/** He moves after so many rounds','''/** Ducks at every warning he sees and at every round, each after his reaction time, and rises his reaction time after the last round he hears. */
private suspend fun SequenceScope<Input>.ducks(me: Player, a: Attempt, rng: Rng, start: Start) {
    go(me, start.place)
    val begin = a.world.tick
    fun react() = 6 + (rng.next() * 24).toInt()
    var downAt = Long.MAX_VALUE; var upAt = 0L; var down = false
    while (me.playing && me.screen.step is Step.Defend) {
        val w = a.world
        val warned = w.events.any { it is Tell && it.act == Act.SHOT && it.who in w.visible }
        val rounds = w.events.any { it is Event.Shot && it.who != w.soldier.id }
        if (!down && (warned || rounds) && downAt == Long.MAX_VALUE) downAt = w.tick + react()
        if (!down && w.tick >= downAt) { down = true; downAt = Long.MAX_VALUE; upAt = w.tick + 15 + react() }
        else if (down && rounds) upAt = maxOf(upAt, w.tick + react())
        else if (down && w.tick >= upAt) down = false
        val empty = me.rounds == 0
        val closed = w.tick - begin < start.silent
        if (empty && me.spare == 0 && !me.reloading) yield(Input(holdFire = closed, aad = true, swap = me.other))
        else yield(Input(holdFire = closed, aad = me.reloading || empty || down, reload = empty && !me.reloading && me.spare > 0))
    }
}
/** He moves after so many rounds''')
    r('else if (kind == 9) bursts(','else if (kind == 18) ducks(me, a, rng, start) else if (kind == 9) bursts(')
    r('else if (kind != 8 && kind < 16) plan else','else if (kind != 8 && kind !in 16..17) plan else')
    open(p+'.tmp','w').write(s);os.replace(p+'.tmp',p)
