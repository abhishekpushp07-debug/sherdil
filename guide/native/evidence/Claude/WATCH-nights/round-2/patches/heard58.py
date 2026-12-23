# As heard.py, for a base that already holds c7ab3580 (decision 58): only the blind fire at a heard place
R='rules/src/main/kotlin/app/sherdil/rules/';H='ai/n021/src/main/kotlin/app/sherdil/ai/senses/Hearing.kt';C='ai/n023/src/main/kotlin/app/sherdil/ai/fight/Combat.kt'
def sub(f,*p):
    s=open(f).read()
    for a,b in p:
        assert s.count(a)==1,(f,a,s.count(a)); s=s.replace(a,b)
    open(f,'w').write(s)
sub(C,('    val ducks = mind.state is State.Alert\n','    val ducks = mind.state is State.Alert && !knowsPlace(world, foe)\n'),
('    val flat = ducks && now?.step','    val flat = mind.state is State.Alert && now?.step'),
('fighter.holds || lost && plan','fighter.holds || (lost || mindOf(world, foe).state is State.Alert && knowsPlace(world, foe)) && plan'),
('/** What his eyes change in his plan','''/** TRIAL: he heard a shot with blur 0, no farther away than he sees by day. */
private fun knowsPlace(world: World, foe: Foe): Boolean {
    if (!TRIAL_HEARD) return false
    val heard = Senses.of(world)[foe].heard ?: return false
    val sight = foe.kind.sight * (if (world.weather == app.sherdil.rules.Weather.NIGHT) 1.0 else world.weather.sight)
    return heard.blur == 0.0 && heard.radius >= app.sherdil.ai.senses.Hearing.ALARM_METRES && distance(foe.pos, heard.at) <= sight
}
private val TRIAL_HEARD = System.getenv("SPY_RULE") == "B"

/** What his eyes change in his plan'''))
