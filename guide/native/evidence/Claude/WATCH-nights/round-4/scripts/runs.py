import sys,collections as C,statistics as T
for lev in('COMMANDO','SHERDIL'):
    R=[]
    for l in open(sys.argv[1]):
        q=l.split()
        if q and q[0]=='G' and q[1]==lev:R.append(dict(zip(q[6::2],q[7::2]),p=q[2],s=q[3],id=q[4],why=q[5]))
    print(lev,'runs',len(R),dict(C.Counter(r['why'] for r in R)))
    for p in sorted({r['p'] for r in R}):print('  ',p,dict(C.Counter(r['why'] for r in R if r['p']==p)))
    f=lambda r,k:float(r[k])
    for w in ['all']+sorted({r['why'] for r in R}):
        g=[r for r in R if w in('all',r['why'])]
        t=sum(f(r,'ticks') for r in g);m=lambda k,z=1:f"{T.median(f(r,k)/z for r in g):.1f}"
        print(f"   {w:9} {len(g):3} seconds {m('ticks',30)} way {m('way')} walked {m('walked')} togoal {m('togoal')} tosoldier {m('tosoldier')} | line {100*sum(f(r,'line') for r in g)/t:.0f}% range40 {100*sum(f(r,'range') for r in g)/t:.0f}% visible {100*sum(f(r,'visible') for r in g)/t:.0f}% | walked<1m {sum(f(r,'walked')<1 for r in g)} walked>=half {sum(f(r,'togoal')<=f(r,'way')/2 for r in g)} replanned {sum(f(r,'replans')>0 for r in g)} he faces him at the end {sum(r['front']=='true' for r in g)}")
