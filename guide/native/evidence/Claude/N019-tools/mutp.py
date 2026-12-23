import sys,os,re,subprocess
S='/tmp/claude-0/s/074530137548/scratchpad/'; W=S+'breaker/native'; D=W+'/actors/src/main/kotlin/app/sherdil/actors/walk/'
P=[('Prone.kt',)+x for x in [
("fastest turn .4","FASTEST_TURN = 0.12","FASTEST_TURN = 0.4"),("fastest turn .03","FASTEST_TURN = 0.12","FASTEST_TURN = 0.03"),("most turn .8","MOST_TURN = 0.2","MOST_TURN = 0.8"),("most turn 0","MOST_TURN = 0.2","MOST_TURN = 0.0"),
("lying turn .3","LYING_TURN = 0.06","LYING_TURN = 0.3"),("lying turn 0","LYING_TURN = 0.06","LYING_TURN = 0.0"),("catches up 0","CATCHES_UP = 0.6","CATCHES_UP = 0.0"),("catches up 3","CATCHES_UP = 0.6","CATCHES_UP = 3.0"),("twist 2","MOST_TWIST = 0.35","MOST_TWIST = 2.0"),
("holds palm only","arms.getValue(limb.side).let { max(it.palmHeld, it.elbowHeld) }","arms.getValue(limb.side).let { it.palmHeld }"),("holds knee only","legs.getValue(limb.side).let { max(it.toeHeld, it.kneeHeld) }","legs.getValue(limb.side).let { it.kneeHeld }"),
("wanted is stance","(body as? Soldier)?.change?.to ?: body.stance","body.stance"),("crouch goal is prone","if (wanted == Stance.PRONE) DOWN else 0.0","if (wanted != Stance.STAND) DOWN else 0.0"),("never lets go","takeIf { it.down > 0 }","takeIf { true }"),
("start never forgotten","        start = null\n",""),("top never 1","else if (wanted == Stance.CROUCH) 1.0 else 0.0","else 0.0"),("top always 1","else if (wanted == Stance.CROUCH) 1.0 else 0.0","else 1.0"),("feet forgotten","if (known == null) feet = from.feet",""),
("found like entry","if (isNew && body.stance == Stance.PRONE) found(body, root) else entry(body, root, from)","entry(body, root, from)"),("always found","if (isNew && body.stance == Stance.PRONE)","if (body.stance == Stance.PRONE)"),("isNew stays","        isNew = false\n",""),
("step late","(before.down - goal) * left / (left + 1)","(before.down - goal) * (left + 0.5) / (left + 1)"),("way jumps to top","before.way.toward(up(top), 1.0 / (left + 1), down)","before.way.toward(up(top), 1.0, down)"),("way keeps old top","if (goal == 0.0) before.way.toward(up(top), 1.0 / (left + 1), down) else before.way","before.way"),
("way lets boot slide","before.way.toward(up(top), 1.0 / (left + 1), down)","before.way.toward(up(top), 1.0 / (left + 1))"),("end without speed","root + step(body) * left.toDouble()","root"),("low free after kneel","if (goal > 0 && !way.kneels(down))","if (goal > 0)"),("low never aims","if (goal > 0 && !way.kneels(down))","if (false)"),
("landed ignored",", landed = before.anchors.getValue(way.standing).takeIf { way.at(before.down).holds(way.standing) }",""),("high free while stands","if (goal == 0.0 && !way.stands(down))","if (goal == 0.0)"),("high never aims","if (goal == 0.0 && !way.stands(down))","if (false)"),("rises ignored","end, rises = true)","end)"),
("trunk at once","before.body.toward(place, way.trunkShare(before.down, down))","before.body.toward(place, 1.0)"),("trunk stays","before.body.toward(place, way.trunkShare(before.down, down))","before.body"),
("held slides","if (before.way.at(before.down).holds(limb) || way.at(down).holds(limb)) anchor else",""),("held: only now","before.way.at(before.down).holds(limb) || way.at(down).holds(limb)","way.at(down).holds(limb)"),("held: only before","before.way.at(before.down).holds(limb) || way.at(down).holds(limb)","before.way.at(before.down).holds(limb)"),
("free at once","anchor.toward(place, way.freeShare(limb, before.down, down))","place"),("glide always loaded","glides = !still || abs(turned) > 1e-6","glides = false"),("glide never loaded","glides = !still || abs(turned) > 1e-6","glides = true"),("glide no move","before.low.at + moved + missed","before.low.at + missed"),
("entry without step","val at = root - step(body)","val at = root"),("entry other boot","Side.entries.maxBy { top.legs","Side.entries.minBy { top.legs"),("entry heading of body","Placement(at, from.heading).frame","Placement(at, body.heading).frame"),("found crouched left","Way(up(1.0), Side.RIGHT)","Way(up(1.0), Side.LEFT)"),
("foe one late","StrictMath.ceil(way).toInt() - 1","StrictMath.ceil(way).toInt()"),("foe at once","max(0, StrictMath.ceil(way).toInt() - 1)","0"),("last tick ignored","if (before?.ticksLeft == 1 && before.to == body.stance) 0 else",""),("rules ignored","change?.let { return it.ticksLeft }",""),
("feet not wider","strideAt(low, Gait.STILL).width + feet.wider","strideAt(low, Gait.STILL).width"),("feet not on","forward(0.0) * feet.on(side)","forward(0.0) * 0.0"),("feet not out","side.sign * feet.out(side), 0.0, 0.0)","0.0, 0.0, 0.0)"),
("sits not","if (low == 1.0) SITS else 0.0","0.0"),("no bow","val bow = bowAt(low)","val bow = 0.0"),("arms forgotten","arms = still.arms, ",""),("elbow forgotten","elbow = still.elbow + if (low > 1) HANDS_IN * low else 0.0","elbow = 0.0"),("drift forgotten","root = root, drift = back, ",""),
("handover from body",'getValue(side).from(end.anchors.getValue(ArmOrLeg(side, arm = false)))',"getValue(side).from(end.body)"),("handover boots level","headingOf(Vec2(ahead.x, ahead.z)))","end.axis)"),
("start not shown","start?.let { if (fraction <= 0) return it }",""),("end not shown","if (to.down == 0.0 && fraction >= 1) return handover.moment",""),("way not blended","if (from.way === to.way || fraction >= 1) to.way else from.way.toward(to.way.top, fraction)","to.way"),
("knees not mended","leg.kneeling().from","leg.from"),("arms by body","arm.from(anchor(side, arm = true))","arm.from(from.body.toward(to.body, fraction))"),("legs by body","leg.kneeling().from(anchor(side, arm = false))","leg.kneeling().from(from.body.toward(to.body, fraction))"),("root straight","bend(of(from.root), of(to.root), of(from.step), of(to.step), fraction)","mix(of(from.root), of(to.root), fraction)"),
("no tall time","0.4 * tall * it","0.0 * it"),("tall time .8","0.4 * tall * it","0.8 * tall * it"),("trunk linear","let { 1 - it * it }","let { 1 - it }"),("trunk share linear","before).let { it * it }","before)"),("key slope 0","if (before * after <= 0) 0.0 else 2 * before * after / (before + after)","0.0"),("key slope mean","if (before * after <= 0) 0.0 else 2 * before * after / (before + after)","(before + after) / 2"),
("equal keys bend","if (of(start) == of(end)) of(end) else",""),("free share linear","if (left <= 0) 1.0 else (abs(time(to) - here) / left).coerceAtMost(1.0)","if (left <= 0) 1.0 else (abs(time(to) - here) / left / 2).coerceAtMost(1.0)"),("free arrives late","- abs(next - time(to))",""),("near may go anywhere","way.z.coerceIn(ahead)","way.z"),("near no turn limit by twist","-most.coerceIn(twist - MOST_TWIST, twist + MOST_TWIST)","-most"),
]]
P+=[('Descent.kt',)+x for x in [
("knee .12","KNEE = 0.08","KNEE = 0.12"),("elbow .09","ELBOW = 0.05","ELBOW = 0.09"),("wrist .06","WRIST = 0.035","WRIST = 0.06"),("gaze 30","GAZE = 5.0","GAZE = 30.0"),("gaze -15","GAZE = 5.0","GAZE = -15.0"),("kneels 3","KNEELS = 2.4","KNEELS = 3.0"),("stands 4","STANDS = 3.45","STANDS = 4.0"),
("palms together","KNEELING, KNEELING, NEAR_PALM, REACHING.copy(wrist = Vec3(0.20, 0.14, -0.34))","KNEELING, KNEELING, NEAR_PALM, NEAR_PALM"),("elbows together","KNEELING, KNEELING, ON_ELBOW, FAR_PALM.copy(elbow = ON_ELBOW.elbow + Vec3(0.02, 0.06, 0.0))","KNEELING, KNEELING, ON_ELBOW, ON_ELBOW"),
("elbow kept up","1.0) * Bone","1.0) * Bone"),("lies higher","DOWN to low(-0.050, 0.148","DOWN to low(-0.050, 0.200"),("lies head up","DOWN to low(-0.050, 0.148, 99.0, -20.0","DOWN to low(-0.050, 0.148, 99.0, 5.0"),("boots upright at the end","DOWN to low(-0.050, 0.148, 99.0, -20.0, LYING, LYING","DOWN to low(-0.050, 0.148, 99.0, -20.0, KNEELING, KNEELING"),
("knee over 0","KNEELING, LIFTED, between, over = 0.09","KNEELING, LIFTED, between, over = 0.0"),("swing low","Vec3(0.17, 0.22, 0.36), 38.0","Vec3(0.17, 0.10, 0.36), 38.0"),("second swing low","Vec3(0.17, 0.25, 0.535), 60.0","Vec3(0.17, 0.12, 0.535), 60.0"),("second swing high","Vec3(0.17, 0.25, 0.535), 60.0","Vec3(0.17, 0.50, 0.535), 60.0"),
("not taller","val tall = tallness(top)","val tall = 0.0"),("no tuck","coerceIn(0.0, 1.0)\n    val between","coerceIn(0.0, 0.0)\n    val between"),("hands not with hips","Vec3(0.0, hips - 0.5, 0.0)","Vec3.ZERO"),("sprinter arms at once","mix(of(top), of(it), 0.6)","of(it)"),("runner key gone","if (held(top.legs.getValue(first).toeHeld) && !held(top.legs.getValue(second).toeHeld))","if (false)"),
("standing not flat","if (held(it.toeHeld)) it.flat() else","if (held(it.toeHeld)) it else"),("landing far out","LowLeg(Vec3(0.12, 0.0, -0.03)","LowLeg(Vec3(0.30, 0.0, -0.03)"),("head limit","coerceIn(-29.0, 29.0)","coerceIn(-60.0, 60.0)"),("arch 0","12.1 to low(-0.01, 0.262, 100.0, -18.0","12.1 to low(-0.01, 0.262, 100.0, 0.0"),
("reaches straight","NEAR_PALM = LowArm(Vec3(0.20, WRIST, -0.36)","NEAR_PALM = LowArm(Vec3(0.20, WRIST, -0.50)"),("hands wide","NEAR_PALM = LowArm(Vec3(0.20, WRIST, -0.36)","NEAR_PALM = LowArm(Vec3(0.34, WRIST, -0.36)"),("falls outward early","14.85 to low(-0.048, 0.168, 99.0, -20.0, FALLING[1]","14.85 to low(-0.048, 0.168, 99.0, -20.0, FALLING[3]"),
]]
P+=[('Low.kt',)+x for x in [
("laid 100","LAID = 138.0","LAID = 100.0"),("toes bend 30","TOES_BEND = 65.0","TOES_BEND = 30.0"),("flat keeps heel","turn = level, heelUp = 0.0","turn = level"),("flat ignores heel strike","if (toesUp) down else print","print"),("kneeling off","if (held(kneeHeld)) ankleAt(knee + (ankle - knee).unit() * SHIN) else this","this"),
("held loose","share > 1 - 1e-9","share > 0.5"),("no rest on legs","= repeat(40) {","= repeat(0) {"),("rest on legs once","= repeat(40) {","= repeat(1) {"),("knees do not pull","* (smooth(0.0, 1.0, leg.kneeHeld) *","* (0.0 *"),("boots do not pull","* (smooth(0.0, 1.0, leg.toeHeld) *","* (0.0 *"),("arms rest once","for (round in 1..8)","for (round in 1..1)"),("elbows do not lift","rise += smooth(0.5, 1.0, arm.elbowHeld)","rise += 0.0"),
("hand not turned","    this[hand(side)] = turn()\n",""),("forearm not twisted","    this[forearm(side)] = this[forearm(side)] * turn().twistAbout(Vec3.UP)\n",""),("fingers stay bent","slerp(AT_EASE[it], Quat.IDENTITY, arm.palmHeld)","AT_EASE[it]"),("heel strike named flat","toesUp -> setOf(Sole.HEEL)","toesUp -> setOf(Sole.HEEL, Sole.BALL, Sole.TOE)"),("tiptoe named flat","else -> setOf(Sole.BALL, Sole.TOE)","else -> setOf(Sole.HEEL, Sole.BALL, Sole.TOE)"),
("knees not named","rest(Prop.KNEE, side, leg.kneeHeld, leg.knee)","Unit"),("palms not named","        rest(Prop.PALM, side, arm.palmHeld, arm.wrist + arm.hand * palm(side).local.at)\n",""),("elbows not named","        rest(Prop.ELBOW, side, arm.elbowHeld, arm.elbow)\n",""),("quats far way","if (it dot near < 0) -axis(it) else axis(it)","axis(it)"),("read back unloaded","if (loaded(side).isEmpty()) 0.0 else 1.0, 0.0)","0.0, 0.0)"),("toes straight","coerceAtMost(TOES_BEND) *","coerceAtMost(0.0) *"),
("spine read from waist","pose[Bone.SPINE], pose[Bone.NECK]","pose[Bone.NECK], pose[Bone.NECK]"),
]]
P+=[('Grounded.kt',)+x for x in [
("behind first","if (prone.owns) prone else if (behind.owns) behind else owner","if (behind.owns) behind else if (prone.owns) prone else owner"),("behind not released","if (prone.owns) behind.release(body) else","if (!prone.owns)"),("owner forgotten","behind else owner","behind else prone"),
]]
P=[p for p in P if p[1] not in("elbow kept up","trunk linear")]
T='ProneTest'.split()
ALL='BehindGuardTest BehindTest PostTest RaisedTest CrouchTest LoweringTest CrouchGuardTest AdverseTest ChangeTest BorderTest CrouchOpenTest RestTest SlopeTest TerraceTest FeetTest GunTest SeamTest WalkerTest'.split()
if __name__=='__main__':
    a=sys.argv[1:]; out=S+a[0]; ex=[x[1:] for x in a[1:] if x[0]=='+']; names=[x for x in a[1:] if x[0]!='+']
    if 'check' in ex:
        for f,n,x,y in P:
            if x not in open(D+f).read(): print('??',f,n)
        import collections; print(len(P),[k for k,v in collections.Counter(p[1] for p in P).items() if v>1]); sys.exit()
    if 'rest' in ex: T=ALL; names=[l.split('|')[1].strip().split(' ',1)[1] for l in open(S+[e[2:] for e in ex if e.startswith('f=')][0]) if l.startswith('SURV')]
    T=T+[e[2:] for e in ex if e.startswith('t=')]
    open(out,'a').close(); done=[l.split('|')[1].strip() for l in open(out) if '|' in l]
    for f,n,x,y in P:
        if (names or 'rest' in ex) and n not in names or f+' '+n in done: continue
        F=D+f; src=open(F).read()
        if x not in src: open(out,'a').write(f'?? | {f} {n} |\n'); continue
        try:
            open(F,'w').write(src.replace(x,y,1))
            r=subprocess.run(['timeout','300',W+'/rules/gradlew','-p',W+'/actors',':test']+sum([['--tests','*walk.'+t] for t in T],[]),capture_output=True,text=True,env={**os.environ,'LC_ALL':'C.UTF-8'})
        finally: open(F,'w').write(src)
        o=r.stdout+r.stderr; k=sorted(set(re.findall(r'^(\w+)Test > .* FAILED',o,re.M))); m=re.findall(r'^\w+Test > (.*)\(\) FAILED',o,re.M)
        st='SURVIVES' if r.returncode==0 else 'compile' if re.search('^e: ',o,re.M) else 'killed' if k else 'other%d'%r.returncode
        if st=='SURVIVES' and re.search(r'Task :test UP-TO-DATE',o): st='NOTRUN'
        e=re.search('^e: .*',o,re.M); open(out,'a').write(f'{st} | {f} {n} | {" ".join(k)} | {(m[0] if m else e[0][-120:] if e else "")[:90]}\n')
    open(out,'a').write('END\n')
