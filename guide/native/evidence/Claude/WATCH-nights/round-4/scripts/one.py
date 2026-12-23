# one.py LEVEL file : one column. Table, ends, prone, flank/rush/grenade chain, devices
import sys,collections as C,statistics as T
lev,f=sys.argv[1:3]
P=['open','follows','shelf','tank','yard','staysUp','shelfPlayer','varies','waits','bursts','moves','rises','marks','hut','begYard','ducks']
D=C.defaultdict(list);R=C.defaultdict(list);E=C.defaultdict(list);F=C.defaultdict(dict);K=C.defaultdict(C.Counter);V=C.defaultdict(list)
for l in open(f):
    q=l.split()
    if not q:continue
    if q[0]==lev:D[q[1]].append(q)
    elif len(q)>2 and q[1]==lev:
        if q[0]=='R':R[q[2]].append(q)
        elif q[0]=='E':E[q[2]].append(q)
        elif q[0]=='F':F[q[2]][q[3]]=q[4]
        elif q[0]=='D':
            for x in q[4].split(';'):a,b=x.split('=');V[q[2],a].append(list(map(int,b.split(','))))
        elif q[0]=='N':
            for x in (q[4:]or[''])[0].split(';'):
                if x:a,b=x.split('=');K[q[2]][a]+=float(b)
    elif q[0] not in 'HMTWLNDVCZIJOYUBXP':print('?',l[:200].strip())
for p in P:
    r=D[p]
    if not r:continue
    n=len(r);rr=R[p];a=[q for q in rr if q[-2]!='true'];b=[q for q in rr if q[-2]=='true'];h=lambda x:sum(q[-1]=='true' for q in x);g=lambda i:sum(float(q[i]) for q in r)
    pr=[tuple(map(int,x.split('=')[1].split(','))) for v in F[p].values() if v!='-' for x in v.split(';')];p1=[x for x in pr if x[0]>=30]
    print(f"{p} n{n} {dict(C.Counter(q[3] for q in r))} {dict(C.Counter(q[5] for q in E[p] if q[4]=='DEAD'))} lost {g(7)/n:.0f} aimed {len(a)/n:.1f}({h(a)}) blind {len(b)/n:.1f}({h(b)}) nofire {100*g(10)/max(1,g(9)):.0f}% of {g(9):.0f} silent {sum(q[5]=='0' for q in r)} own rounds {g(12)/n:.0f} prone {len(p1)/n:.1f} men med {T.median(x[0] for x in p1)/30 if p1 else 0:.0f}s max {max([x[0] for x in pr]or[0])/30:.0f}s spell max {max([x[1] for x in pr]or[0])/30:.0f}s")
for p in P:
    if D[p]:
        k=K[p];print(p,{a:round(b) for a,b in sorted(k.items()) if not a.startswith('ticks')and not a.endswith('icks')and a[:7]not in('G_quarr','L_quarr','F_quarr')})
        for s in'01':
            v=V[p,s]
            if v:print('   device',s,'planted',sum(x[0] for x in v),'fired',sum(x[6] for x in v),'nights near12',sum(x[2]>0 for x in v),'outOfCone',sum(x[3]>0 for x in v),'closest',sorted(x[1]/10 for x in v if x[0])[:3])
